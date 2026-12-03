package com.fengliang;

import com.fengliang.network.RollerSkaterDashResultS2CPayload;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.content.command.StaminaCommand;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.PlayerStaminaGetter;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;
import org.agmas.noellesroles.init.ModEffects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 旱冰运动员（{@code noellesroles:roller_skater}，平民阵营）。
 *
 * <p>用户 2026-11-30 确定的全部口径：
 * <ul>
 *   <li>被动「旱冰」：体力上限 ×2（平民基线 200 → {@code maxSprintTime = 400}），
 *       且所有地面摩擦都按 {@link #GLIDE_FRICTION}（≈1.0879，使「摩擦 × 0.91」正好 = 0.99）
 *       处理，地面衰减每 tick 只保留 99%
 *       （客户端 {@code RollerSkaterFrictionMixin}，玩家移动是客户端权威，服务端改不了）；</li>
 *   <li>主动「快速滑行」：站在地面按 G，向视线水平方向以 {@link #DASH_SPEED} 格/tick
 *       推进 {@link #DASH_TICKS} tick（1.2 × 3 ≈ 3.6 格），结束时保留 {@link #INERTIA_RATIO} 惯性，
 *       之后按每 tick ×0.99 缓慢滑停（约 113 tick 才跌到撞击门限）；冷却
 *       {@link #DASH_COOLDOWN_TICKS}（25 秒），消耗 {@link #STAMINA_COST} 体力（上限的 1/4）；</li>
 *   <li>撞人只在<b>实际水平速度 ≥ {@link #IMPACT_SPEED}</b>（疾跑 0.28 格/tick 的 1.2 倍）时生效：
 *       推进段必然满足，惯性段速度衰减到门限以下后再蹭到人不会眩晕；命中即双方滑停、
 *       各眩晕 {@link #STUN_TICKS}（移动 / 转向 / 攻击使用全部封锁），同时清空速度药水与
 *       速度属性修改器并附加 2 秒缓慢，同一次滑行对同一目标只生效一次；
 *       判定用身体碰撞箱重叠，不接受擦边；</li>
 *   <li>体力不足或冷却中一律发不出，并给 actionbar 提示；右下角 HUD 常显冷却剩余秒数
 *       （客户端 {@code RollerSkaterHud}）。</li>
 * </ul>
 *
 * <p>体力口径说明：上游 SRE 的耐力就是 {@code PlayerEntityMixin.sprintingTicks}，
 * 客户端与服务端各自本地推进、<b>没有同步包</b>。所以扣体力必须两边各扣：
 * 服务端用 {@link StaminaCommand#setStamina} 扣自己的副本，客户端收到
 * {@code RollerSkaterDashResultS2CPayload} 后写自己的副本，HUD 才会即时变化。
 */
public final class RollerSkaterProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "roller_skater");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "roller_skater");

    /** 平民基线 200 tick 的两倍。 */
    private static final int MAX_SPRINT_TICKS = 400;
    /** 滑行推进的 tick 数。 */
    private static final int DASH_TICKS = 3;
    /** 滑行速度（格 / tick）：1.2 × 3 tick ≈ 3.6 格。 */
    private static final double DASH_SPEED = 1.2D;
    /** 滑行结束后保留的速度比例（相对 {@link #DASH_SPEED}）：1.0 = 推进结束不减速，直接接惯性。 */
    private static final double INERTIA_RATIO = 1.0D;
    /** 技能冷却：25 秒。 */
    public static final int DASH_COOLDOWN_TICKS = 25 * 20;
    /** 每次发动消耗的体力（上限 400 的 1/4）。 */
    private static final float STAMINA_COST = 100.0F;
    /** 眩晕时长：双方各 2 秒。 */
    private static final int STUN_TICKS = 2 * 20;
    /** 撞击门限：疾跑 ≈0.28 格/tick 的 1.2 倍，低于此速度蹭到人不算撞击。 */
    private static final double IMPACT_SPEED = 0.34D;
    /**
     * 惯性段的检测上限，防止一直低速滑行时状态永不结束。
     *
     * <p>用户 2026-12-01 把地面衰减定为每 tick 掉 1%：1.2 格/tick 起滑要约 113 tick
     * 才衰减到撞击门限 {@link #IMPACT_SPEED}，所以上限从 70 抬到 120，
     * 否则后半段（速度仍高于门限）撞人不会眩晕，与「速度够快就晕」的规则自相矛盾。
     */
    private static final int INERTIA_MAX_TICKS = 120;
    /** 角色分配时额外获得「轻灵」词条的概率：15%。 */
    private static final double FEATHER_CHANCE = 0.15D;
    /**
     * 地面摩擦的等效值：{@code 0.99 ÷ 0.91 ≈ 1.0879}。
     *
     * <p>1.21.1 的 {@code travel} 里地面分支最终乘数是「方块摩擦 × 0.91」。那个 0.91 常量
     * <b>不能</b>再注册 {@code @ModifyConstant}：carpet 的 {@code LivingEntity_creativeFlyMixin}
     * 已经用 {@code expect = 2} 占住了它，抢优先级会让 carpet 一条都扫不到而 InjectionError 崩服。
     *
     * <p>所以反过来抬摩擦来反推：{@code 1.0879 × 0.91 = 0.99}，每 tick 正好保留 99%
     * （用户 2026-12-01 的「20%/20 tick」口径）。只替换 {@code travel} 里那一次
     * {@code Block#getFriction()} 的返回值，不碰任何常量，与其它模组零冲突。
     *
     * <p>副作用：{@code getFrictionInfluencedSpeed} 用的是乘完 0.91 的 {@code f1}（此处 = 0.99），
     * 公式 {@code 0.216 / f1³} 使起步加速比原来再慢约 25% —— 与「冰面起步慢半拍」一致。
     */
    public static final float GLIDE_FRICTION = 0.99F / 0.91F;

    private static SRERole rollerRole;
    /** 上游「轻灵」词条缓存（{@code stupid_express:feather}）；取不到时为 null，一律按「没有轻灵」处理。 */
    private static SREModifier FEATHER;

    /** 正在滑行的玩家。 */
    private static final Map<UUID, DashState> DASHES = new ConcurrentHashMap<>();
    /** 冷却结束的服务器 tick。 */
    private static final Map<UUID, Integer> COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    /** 轻灵掷骰用；只需近似随机，不参与任何存档。 */
    private static final Random RANDOM = new Random();

    private RollerSkaterProvider() {
    }

    /**
     * 一次滑行：推进段何时结束、何时强制收尾、朝哪滑、上一 tick 的位置（用来量真实速度）、
     * 已经撞过谁。{@code lastPos} 每 tick 更新，所以不能做成 record。
     */
    private static final class DashState {
        final int pushEndTick;
        final int expireTick;
        final Vec3 direction;
        final Set<UUID> hitTargets = new HashSet<>();
        Vec3 lastPos;
        boolean inertiaApplied;

        DashState(int pushEndTick, Vec3 direction, Vec3 startPos) {
            this.pushEndTick = pushEndTick;
            this.expireTick = pushEndTick + INERTIA_MAX_TICKS;
            this.direction = direction;
            this.lastPos = startPos;
        }
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF7FD8F0) // 冰蓝：冰面主题
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.roller_skater")
                        .descriptionKey("role.fengliang.roller_skater.description")
                        .simpleDescriptionKey("role.fengliang.roller_skater.simple")
                        .objectivesKey("role.fengliang.roller_skater.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().innocent().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(6000) // 用户选定 60%
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                // 无专属商品：空经济档位即可，商店页仍按上游原生页签显示（可买通用货物）。
                .economy(RoleEconomyProfile.builder().build())
                .book(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.intro.title"),
                                Component.translatable("role.fengliang.roller_skater.simple")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.detail.title"),
                                Component.translatable("role.fengliang.roller_skater.description")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.story.title"),
                                Component.translatable("book.fengliang.roller_skater.story.body")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.collab.title"),
                                Component.translatable("book.fengliang.roller_skater.collab.body"))))
                .maxSprintTime(MAX_SPRINT_TICKS)
                .build();

        rollerRole = RoleRuntimeFix.track(registrar.add(definition));

        ServerTickEvents.END_SERVER_TICK.register(RollerSkaterProvider::onServerTick);
        OnGameStarted.EVENT.register(level -> resetState());
        OnGameEnd.EVENT.register((level, game) -> resetState());
    }

    private static void resetState() {
        DASHES.clear();
        COOLDOWN_UNTIL.clear();
    }

    /**
     * 角色分配回调（由 {@code FengLiangRoleTicker} 的 {@code ModdedRoleAssigned} 分派）。
     *
     * <p>清掉本人可能残留的冲刺 / 冷却，然后按 15% 概率额外授予「轻灵」词条。
     * 词条与其它全局词条<b>互不冲突</b>（上游 feather 默认随机概率为 0，不会被重复分配）。
     */
    public static void onRoleAssigned(ServerPlayer player) {
        DASHES.remove(player.getUUID());
        COOLDOWN_UNTIL.remove(player.getUUID());
        assignFeather(player);
    }

    /** 15% 概率附带「轻灵」：没有碰撞体积，冲刺撞人整段失效，双方都不眩晕。 */
    private static void assignFeather(ServerPlayer player) {
        if (RANDOM.nextDouble() >= FEATHER_CHANCE) {
            return;
        }
        SREModifier feather = featherModifier();
        if (feather == null) {
            return;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(player.level());
        if (modifiers == null || modifiers.isModifier(player, feather)) {
            return;
        }
        modifiers.addModifier(player.getUUID(), feather);
    }

    /** 客户端发来的「按下技能键」请求；所有校验都在服务端做。 */
    public static void handleDashRequest(ServerPlayer player) {
        if (!isActive(player)) {
            return;
        }
        int now = player.serverLevel().getServer().getTickCount();
        UUID id = player.getUUID();

        Integer until = COOLDOWN_UNTIL.get(id);
        if (until != null && now < until) {
            int remainSeconds = (until - now + 19) / 20;
            player.displayClientMessage(Component.translatable(
                    "message.fengliang.roller_skater.cooldown", remainSeconds), true);
            reply(player, staminaOf(player), until - now, false);
            return;
        }
        if (DASHES.containsKey(id)) {
            return;
        }
        if (!player.onGround() || player.isInWater() || player.isInLava()
                || player.isPassenger() || player.isFallFlying()) {
            player.displayClientMessage(Component.translatable(
                    "message.fengliang.roller_skater.not_on_ground"), true);
            reply(player, staminaOf(player), 0, false);
            return;
        }

        float stamina = staminaOf(player);
        if (stamina < STAMINA_COST) {
            player.displayClientMessage(Component.translatable(
                    "message.fengliang.roller_skater.no_stamina"), true);
            reply(player, stamina, 0, false);
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            // 视线完全垂直（抬头看天）时没有水平方向可滑，直接退回。
            reply(player, stamina, 0, false);
            return;
        }
        flat = flat.normalize();

        StaminaCommand.setStamina(player, stamina - STAMINA_COST);
        COOLDOWN_UNTIL.put(id, now + DASH_COOLDOWN_TICKS);
        DASHES.put(id, new DashState(now + DASH_TICKS, flat, player.position()));
        player.setDeltaMovement(flat.x * DASH_SPEED, player.getDeltaMovement().y,
                flat.z * DASH_SPEED);
        player.hurtMarked = true;
        reply(player, stamina - STAMINA_COST, DASH_COOLDOWN_TICKS, true);
    }

    private static void onServerTick(MinecraftServer server) {
        if (DASHES.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        for (Map.Entry<UUID, DashState> entry : new ArrayList<>(DASHES.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                DASHES.remove(entry.getKey());
                continue;
            }
            // 用户 2026-11-30 要求「在水中不能积累速度」：一旦进水（推进段或惯性段），
            // 立刻结束本次滑行并清掉水平动量，之后完全交给原版游泳。
            // 不加这一条时，推进段的 setDeltaMovement 会把玩家在水里硬推 3 tick，
            // 惯性也会带着冲刺速度入水。
            if (player.isInWater() || player.isInLava()) {
                Vec3 wet = player.getDeltaMovement();
                player.setDeltaMovement(0.0D, wet.y, 0.0D);
                player.hurtMarked = true;
                player.displayClientMessage(Component.translatable(
                        "message.fengliang.roller_skater.water_stop"), true);
                DASHES.remove(entry.getKey());
                continue;
            }
            DashState state = entry.getValue();
            Vec3 pos = player.position();
            double speed = Math.max(
                    horizontalLength(pos.subtract(state.lastPos)),
                    horizontalLength(player.getDeltaMovement()));
            state.lastPos = pos;

            Vec3 velocity = player.getDeltaMovement();
            if (now < state.pushEndTick) {
                // 推进段：强行维持 1.2 格/tick。
                player.setDeltaMovement(state.direction.x * DASH_SPEED, velocity.y,
                        state.direction.z * DASH_SPEED);
                player.hurtMarked = true;
            } else if (!state.inertiaApplied) {
                // 推进刚结束：惯性拉满（100%），1.2 格/tick 直接续滑，之后按每 tick ×0.99 缓慢衰减。
                state.inertiaApplied = true;
                player.setDeltaMovement(state.direction.x * DASH_SPEED * INERTIA_RATIO,
                        velocity.y,
                        state.direction.z * DASH_SPEED * INERTIA_RATIO);
                player.hurtMarked = true;
            }

            // 撞击判定：只有实际速度 ≥ 疾跑 1.2 倍才算撞人。推进段必然满足；
            // 惯性段速度衰减到门限以下后再蹭到人不会眩晕（撞墙被削速同理）。
            if (speed >= IMPACT_SPEED && hitSomeone(server, player, state)) {
                DASHES.remove(entry.getKey());
                continue;
            }

            // 收尾：超过保险时限，或已进入惯性段且速度掉到门限以下。
            if (now >= state.expireTick || (now > state.pushEndTick && speed < IMPACT_SPEED)) {
                DASHES.remove(entry.getKey());
            }
        }
    }

    private static double horizontalLength(Vec3 vec) {
        return Math.sqrt(vec.x * vec.x + vec.z * vec.z);
    }

    /**
     * 身体碰撞箱重叠才算撞上；命中即双方眩晕并结束本次滑行。
     *
     * <p>「轻灵」词条（上游 {@code stupid_express:feather}，效果是<b>没有碰撞体积</b>）在场时整段豁免：
     * 撞击者带轻灵就根本撞不到人；被撞者带轻灵同样不算（他从物理上穿不过去）。
     */
    private static boolean hitSomeone(MinecraftServer server, ServerPlayer dasher, DashState state) {
        if (hasFeather(dasher)) {
            return false;
        }
        AABB box = dasher.getBoundingBox();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other == dasher || other.isSpectator() || !other.isAlive()) {
                continue;
            }
            if (state.hitTargets.contains(other.getUUID())) {
                continue;
            }
            if (hasFeather(other)) {
                continue;
            }
            if (!box.intersects(other.getBoundingBox())) {
                continue;
            }
            state.hitTargets.add(other.getUUID());
            stun(dasher);
            stun(other);
            return true;
        }
        return false;
    }

    /** 轻灵词条：没有碰撞体积，冲刺撞人整段失效。按 id 反查，避免依赖上游初始化时序。 */
    public static boolean hasFeather(Player player) {
        SREModifier feather = featherModifier();
        if (feather == null) {
            return false;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(player.level());
        return modifiers != null && modifiers.isModifier(player, feather);
    }

    private static SREModifier featherModifier() {
        if (FEATHER == null) {
            FEATHER = HMLModifiers.getModifier(
                    ResourceLocation.fromNamespaceAndPath("stupid_express", "feather"));
        }
        return FEATHER;
    }

    /**
     * 眩晕：禁移动 + 禁转向 + 禁攻击/使用，并立刻刹停。
     *
     * <p>2026-12-02 用户口径：只清 Speed <b>药水效果</b>，<b>不动</b> MOVEMENT_SPEED 属性上的
     * 修改器 —— 旧版 {@code removeModifiers()} 会把词条 / 永久加成一起清空，被撞一次就永久掉速。
     * 现在流程：动量清零 → 移除 Speed 药水 → 附加 2 秒缓慢 I，防止眩晕结束立刻又冲起来。
     */
    private static void stun(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(ModEffects.MOVE_BANED, STUN_TICKS, 0, false, false, false));
        player.addEffect(new MobEffectInstance(ModEffects.TURN_BANED, STUN_TICKS, 0, false, false, false));
        player.addEffect(new MobEffectInstance(ModEffects.USED_BANED, STUN_TICKS, 0, false, false, false));

        player.removeEffect(MobEffects.MOVEMENT_SPEED);
        player.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SLOWDOWN, STUN_TICKS, 0, false, false, false));

        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(0.0D, velocity.y, 0.0D);
        player.hurtMarked = true;
        player.displayClientMessage(Component.translatable(
                "message.fengliang.roller_skater.crash"), true);
    }

    private static void reply(ServerPlayer player, float stamina, int cooldownTicks, boolean success) {
        ServerPlayNetworking.send(player,
                new RollerSkaterDashResultS2CPayload(stamina, cooldownTicks, success));
    }

    private static float staminaOf(Player player) {
        return player instanceof PlayerStaminaGetter getter
                ? getter.starrailexpress$getStamina()
                : 0.0F;
    }

    public static boolean isActive(ServerPlayer player) {
        if (rollerRole == null || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRole(player, rollerRole);
    }

    public static boolean isAssigned(SRERole role) {
        return rollerRole != null && rollerRole == role;
    }
}
