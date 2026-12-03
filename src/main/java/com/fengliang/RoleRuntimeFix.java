package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameInitialized;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.events.GameInitializeEvent;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * 运行时角色字段校正 + 刷新拦截清理。
 *
 * <p>背景：{@code RoleDefinition} 里的阵营与 {@code occupiedRoleCount} 会经过
 * habitrain_core 的编译折叠再写到 SRERole 上；一旦某个字段没有落到运行时对象，
 * 就会出现两类实机症状：
 * <ul>
 *   <li>平民角色 {@code isInnocent/canUseKiller} 不对 → 既进不了 Civilian 池
 *       （要求 isInnocent 且 !canUseKiller 且 !isVigilanteTeam），也进不了 Killer 池 → 整局不刷新。</li>
 *   <li>King 若运行时丢了 {@code isVigilanteTeam} → 会掉进 Civilian 池，
 *       补抽机制不生效，警长数量不再比杀手多 1。</li>
 * </ul>
 *
 * <p>除字段写回外，这里只处理「被算成 0 的全局 roleMaximum」这一项旁路拦截。
 * <b>不再清理配置禁用列表（{@code HarpyModLoaderConfig.disabled}）与区域禁用集合
 * （{@code AreasWorldComponent.disabledRoles}）</b>：十个角色的启用/禁用完全交回上游，
 * 在服务器配置界面或 {@code /role} 命令里禁用后立即生效，且不会被开局逻辑撤销。
 *
 * <p>时机很重要：上游 {@code InitModRolesMax} 在 GameInitializeEvent 里先执行
 * {@code applyRoleChanceFromConfig()}（用配置对象整体替换角色 spawnInfo）与
 * {@code autoRoleMaxCount()}（算本局 ROLE_MAX），之后才轮到角色分配。
 * 因此必须在更早的 {@code OnGameInitialized} 把配置对象与运行时字段都修好。
 */
public final class RoleRuntimeFix {

    private static final String NS = NunProvider.MOD_ID;

    private record Spec(ResourceLocation id, boolean innocent, boolean killer,
                        boolean neutralForKiller, boolean neutrals, boolean vigilanteTeam,
                        int occupiedRoleCount, int chance) {
    }

    private static final List<Spec> SPECS = List.of(
            new Spec(id("nun"), true, false, false, false, false, 1, 8000),
            // King：警长阵营、不占栏位。上游 getAllRoles 统计 occupiedRoleCount<=0
            // 的已抽警长后额外补抽，使有 King 的对局警长总数 = 杀手数 + 1。
            new Spec(id("king"), true, false, false, false, true, 0, 8000),
            new Spec(id("ice_cream_li"), true, false, false, false, false, 1, 8000),
            new Spec(id("cotton_admin"), true, false, false, false, false, 1, 8000),
            new Spec(id("silent_hunter"), true, false, false, false, true, 1, 4000),
            new Spec(id("better_dream"), false, true, false, false, false, 1, -1),
            new Spec(id("cotton_carrier"), true, false, false, false, false, 1, 8000),
            // 表演者：杀手阵营、正常进杀手池；胆小鬼：平民阵营。
            new Spec(id("performer"), false, true, false, false, false, 1, 8000),
            new Spec(id("coward"), true, false, false, false, false, 1, 8000),
            // 清洁工：杀手中立，字段组合与上游嬉命人 embalmer / 爱慕者 admirer 完全一致 ——
            // innocent=false + killer=false + neutralForKiller=true + neutrals=true + FAKE。
            // isKiller() 因 neutralForKiller / neutrals 为真而恒 false（不拿刀）；
            // isKillerTeam() 只看 neutralForKiller，仍为 true；进中立池而非杀手池
            // （getAllRoles 的杀手池谓词同时排除 neutrals 与 neutralForKiller）。
            // 心情色由 forceNeutralMood 写成浅粉 (255,192,203)；图标按
            // 「isNeutrals && isNeutralForKiller」走 MOOD_JESTER（小丑），不是 MOOD_KILLER。
            new Spec(id("corpse_cleaner"), false, false, true, false, false, 1, 4000),
            // 旱冰运动员：平民，用户 2026-11-30 选定 60%（6000）/ 最多 1 个。
            new Spec(id("roller_skater"), true, false, false, false, false, 1, 6000),
            // 养菇人：杀手中立，字段与清洁工一致；用户 2026-12-01 选定 60%（6000）/ 最多 1 个。
            new Spec(id("mushroom_grower"), false, false, true, false, false, 1, 6000));

    /** 注册期由各 Provider 通过 {@link #track(SRERole)} 收集。 */
    private static final List<SRERole> TRACKED = new ArrayList<>();

    private RoleRuntimeFix() {
    }

    /** 收集 registrar.add 返回的运行时角色，返回原对象以便直接替换原有赋值。 */
    public static <T extends SRERole> T track(T role) {
        if (role != null) {
            TRACKED.add(role);
            // 注册即写一次心情样式：客户端与服务端都会执行到注册，保证两边的
            // HUD 都拿到同一套阵营色，而不是只在服务端的开局修正里生效。
            Spec spec = find(role.identifier());
            if (spec != null) {
                applyMood(role, spec);
            }
        }
        return role;
    }

    /**
     * 注册两个层次的开局修正：
     * <ul>
     *   <li>{@code OnGameInitialized} 在 GameUtils.initializeGame() 最开头触发，
     *       早于上游 GameInitializeEvent 里的 applyRoleChanceFromConfig() /
     *       autoRoleMaxCount()，保证本局上限是用修正后的配置算出来的。</li>
     *   <li>{@code GameInitializeEvent} 再兜一次，防止上游在该事件里把字段改回去；
     *       它仍早于真正的角色分配。</li>
     * </ul>
     */
    public static void registerEarly() {
        // 早于上游 autoRoleMaxCount()：此时 ROLE_MAX 还是上一局残留，抬回 1 作为
        // 基线是安全的，随后上游会用修正后的配置按概率重新计算并覆盖。
        OnGameInitialized.EVENT.register(level -> {
            FengLiangMod.applySpawnFix();
            apply();
            resetRoleMaximumBaseline();
        });
        // 上游 applyRoleChanceFromConfig()/autoRoleMaxCount() 之后再兜一次字段，
        // 但绝不碰 ROLE_MAX —— 那会把本局 80% 概率判定出的 0 强行改成必刷。
        GameInitializeEvent.EVENT.register((level, game, players) -> {
            FengLiangMod.applySpawnFix();
            apply();
        });
        // 运行期持续校正：注册期写进去的心情字段会被 habitrain_core 的 baseline / overlay
        // 回写覆盖。清洁工按用户选定口径必须与上游嬉命人 / 爱慕者一致：FAKE + 浅粉。
        // 每 tick 只做一次字段比较，角色正确时立即 return，开销可忽略。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
                if (game == null) {
                    continue;
                }
                SRERole role = game.getRole(player);
                if (role != null && wantsNeutralMood(role.identifier())
                        && (role.getMoodType() != MoodType.FAKE
                                || role.getMoodColor() != NEUTRAL_MOOD_PINK)) {
                    forceNeutralMood(role);
                }
            }
        });
    }

    /**
     * 杀手中立（清洁工）的心情色：浅粉 {@code (255,192,203)}，即上游爱慕者 {@code admirer}
     * 的角色色；用户 2026-12-01 指定「左上角心情颜色和嬉命人、爱慕者一样」。
     */
    public static final int NEUTRAL_MOOD_PINK = 0xFFFFC0CB;

    /**
     * 该角色是否走「杀手中立心情」口径（{@code FAKE} + 浅粉）。
     *
     * <p>目前只有清洁工：上游嬉命人 {@code embalmer} 与爱慕者 {@code admirer} 都是
     * {@code isNeutralForKiller=true}、{@code isNeutrals=true}、{@code MoodType.FAKE}，
     * 走 {@code renderKiller} 分支且两者皆真 → 图标用 {@code MOOD_JESTER}（小丑）。
     */
    public static boolean wantsNeutralMood(ResourceLocation roleId) {
        Spec spec = find(roleId);
        return spec != null && !spec.killer() && (spec.neutralForKiller() || spec.neutrals());
    }

    /** 把角色写成杀手中立心情：{@code FAKE} + 浅粉（{@link #applyMood} 的同一口径）。 */
    public static void forceNeutralMood(SRERole role) {
        role.setMoodType(MoodType.FAKE).setMoodColor(new Color(255, 192, 203));
    }

    /** 在 SERVER_STARTED、OnGameInitialized / GameInitializeEvent 与 OnGameStarted 调用；只写本附属包的角色。 */
    public static void apply() {
        for (SRERole role : TRACKED) {
            Spec spec = find(role.identifier());
            if (spec == null) {
                continue;
            }
            // 角色必须存在于全局池，否则 RoleAssignmentPool.createInternal 看不到它。
            TMMRoles.ROLES.putIfAbsent(role.identifier(), role);

            // 顺序不能改：上游 {@code SRERole.setNeutralForKiller(boolean)} 内部
            // 无条件执行 {@code isNeutrals = true}（与入参无关），
            // {@code setNeutralForInnocent} 同理。所以「中立」必须最后写，
            // 否则前一句 {@code setNeutrals(false)} 会被后一句翻回 true
            // —— 用户 2026-12-02 21:03 反馈的整串症状（杀手/平民被抽进中立池、
            // 任务卡与任务金币按中立结算、击杀违规豁免、心情图标变黄）都源于此。
            // 上位参照：habitrain_core 的 RoleBaselineStore / RoleRuntimeOverlayApplier
            // 也是「先 neutralForKiller、最后 neutral」的同一顺序。
            role.setInnocent(spec.innocent())
                    .setCanUseKiller(spec.killer())
                    .setNeutralForKiller(spec.neutralForKiller())
                    // 清洁工 / 养菇人需要 isNeutrals=true（与上游嬉命人、爱慕者一致），
                    // 而 neutralForKiller=true 时上游 setter 已把它置真，这里显式写一遍。
                    .setNeutrals(spec.neutrals() || spec.neutralForKiller())
                    .setVigilanteTeam(spec.vigilanteTeam())
                    .setOccupiedRoleCount(spec.occupiedRoleCount());
            applyMood(role, spec);

            // 旧配置残留的 minEnabledPlayer / maxEnabledPlayer=0 / 地图白名单
            // 都会让 getRoundMaxCount 直接返回 0。十个角色统一写成与 v2 定义
            // 一致的干净值，不再针对个别角色做条件修补。
            // 注意 enableChance == 0 也是致命的：getRoundMaxCount() 里
            // chance >= 0 时 random.nextInt(0, 10000) > 0 几乎必然成立，
            // 角色会被整局判为 0；所以不能只在 < 0 时才恢复。
            var info = role.spawnInfo;
            if (info != null) {
                info.minEnabledPlayer = -1;
                info.maxEnabledPlayer = -1;
                if (spec.chance() > 0) {
                    // 与 v2 定义一致：maxSpawn=1，概率取角色默认值。
                    info.maxSpawn = 1;
                    info.enableChance = spec.chance();
                } else if (info.maxSpawn <= 0) {
                    // better_dream 沿用上游 DREAM 的上限，仅在被禁用时抬回 1。
                    info.maxSpawn = 1;
                }
                if (info.map != null && !info.map.isEmpty()) {
                    info.map.clear();
                }
            }
        }
    }

    /**
     * 按阵营重写左上角心情样式（用户 2026-11-30 选定「全部角色按阵营重写」）。
     *
     * <p>上游 {@code HudMoodRenderer} 的分支规则：{@code MoodType.FAKE} 走杀手渲染
     * （图标按 {@code isNeutrals} / {@code isNeutralForKiller} 选 MOOD_NEU / MOOD_JESTER /
     * MOOD_KILLER，颜色取 {@code getMoodColor()}），{@code REAL} 走平民渲染。
     * 这里不依赖默认值，一律显式写：
     * <ul>
     *   <li>杀手 → {@code FAKE} + 红；</li>
     *   <li>杀手中立（清洁工）→ {@code FAKE} + 浅粉，与上游嬉命人 / 爱慕者同口径；</li>
     *   <li>平民与警长 → {@code REAL} + 平民绿。</li>
     * </ul>
     *
     * <p>只写角色字段还不够：上游两处图标都是不带 tint 的 {@code blitSprite}，
     * 真正的阵营色由客户端 {@code HudMoodTintMixin} 按 {@code getMoodColor()} 补上染色。
     */
    private static void applyMood(SRERole role, Spec spec) {
        if (spec.killer()) {
            role.setMoodType(MoodType.FAKE);
            role.setMoodColor(Color.red);
        } else if (spec.neutralForKiller() || spec.neutrals()) {
            forceNeutralMood(role);
        } else {
            role.setMoodType(MoodType.REAL);
            role.setMoodColor(new Color(0x55FF55));
        }
    }

    /**
     * 仅在 OnGameInitialized（上游算本局上限之前）把上一局残留的 0 上限抬回 1。
     * 上游 autoRoleMaxCount() 随后会按配置概率重新写入，因此不会绕过 80% 判定。
     */
    private static void resetRoleMaximumBaseline() {
        try {
            for (Spec spec : SPECS) {
                Integer max = Harpymodloader.ROLE_MAX.get(spec.id());
                if (max == null || max <= 0) {
                    Harpymodloader.ROLE_MAX.put(spec.id(), 1);
                }
            }
        } catch (Throwable ignored) {
            // 上游结构变化时跳过。
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NS, path);
    }

    /**
     * 该角色是否由本模组注册（用于客户端 HUD 只给自家角色染色，
     * 不碰上游「清道夫」等同名命名空间下的角色）。
     */
    public static boolean isFengLiangRole(ResourceLocation roleId) {
        return roleId != null && find(roleId) != null;
    }

    private static Spec find(ResourceLocation id) {
        for (Spec spec : SPECS) {
            if (spec.id().equals(id)) {
                return spec;
            }
        }
        return null;
    }
}
