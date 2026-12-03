package com.fengliang;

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
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.game.ShopContent;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 表演者（参考源码「新魔术师」改名，英文 ID {@code noellesroles:performer}）。
 *
 * <p>杀手阵营、按普通杀手进池、拥有默认杀手商店。G 键状态机与选人都走自建 C2S 包，
 * 不新增按键；皮套录像/回放由 {@link PerformerPlayerComponent} 与
 * {@link PerformerPlaybackManager} 承担。
 *
 * <p>注意：上游 SRE 已经占用 {@code noellesroles:magician} 组件与角色 ID，
 * 因此本角色的组件 ID 是 {@code noellesroles:performer}，且完全不修改上游文件。
 */
public final class PerformerProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "performer");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "performer");

    /** 服务端 G 键去抖：避免键盘重复/重发把刚开始的播放立刻关掉。 */
    private static final Map<UUID, Long> LAST_ACCEPTED_ABILITY_TICK = new ConcurrentHashMap<>();

    private static SRERole performerRole;

    private PerformerProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(PerformerConstants.ROLE_COLOR)
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.performer")
                        .descriptionKey("role.fengliang.performer.description")
                        .simpleDescriptionKey("role.fengliang.performer.simple")
                        .objectivesKey("role.fengliang.performer.objectives")
                        .build())
                // 用户确认：表演者杀手阵营，按正常杀手进入杀手池。
                .faction(RoleFactionProfile.builder().killer().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                // 用户确认：拥有默认杀手商店（刀/左轮/手雷等上游默认条目）。
                .economy(RoleEconomyProfile.builder()
                        .live(PerformerProvider::shopEntries)
                        .build())
                // 用户 2026-11-18 确认：照乘务员的界面做成「简介 / 详细介绍 / 故事 / 联动」
                // 四页，商店页由 RoleIntroduceScreenShopTabsMixin 补回上游原生页签
                // （表演者是杀手阵营，商店页自动展示默认杀手商店：刀 / 左轮 / 手雷 / 短霰弹）。
                // 正文直接复用 presentation 里的两个键，避免两处维护。
                .book(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.performer.intro.title"),
                                Component.translatable("role.fengliang.performer.simple")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.performer.detail.title"),
                                Component.translatable("role.fengliang.performer.description")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.performer.story.title"),
                                Component.translatable("book.fengliang.performer.story.body")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.performer.collab.title"),
                                Component.translatable("book.fengliang.performer.collab.body"))))
                // 用户确认：表演者体力无限（可无限冲刺）。
                // 上游 PlayerEntityMixin#tmm$limitSprint 见到 maxSprintTime == Integer.MAX_VALUE
                // 直接 return，sprintingTicks 永不递减；客户端 StaminaProvider#getStaminaPercentage
                // 对 MAX_VALUE 固定返回 1.0F，体力条恒定满格。与 BetterDreamProvider 同范式。
                .maxSprintTime(Integer.MAX_VALUE)
                .build();

        performerRole = RoleRuntimeFix.track(registrar.add(definition));
        /*
         * 用户 2026-11-15 确认：表演者要能看到对局倒计时。
         *
         * 上游 TimeRenderer.renderHud 的过滤条件是
         * 「role != null && !role.isCanSeeTime() && 不是旁观/创造 && !cachedCanSeeTime → 不画」，
         * 而杀手阵营默认 canSeeTime=false，所以表演者一直看不到时间。
         * v2 的 RoleCompatibilityProfile 没有 canSeeTime 项，只能在拿到 SRERole 后直接置位。
         */
        performerRole.setCanSeeTime(true);
    }

    /** 默认杀手商店；用 live 供应，避免物品注册顺序问题。 */
    public static List<ShopEntry> shopEntries() {
        return new ArrayList<>(ShopContent.getDefaultKnifeEntries());
    }

    public static boolean isActive(Player player) {
        if (player == null || performerRole == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRole(player, performerRole);
    }

    public static boolean isAssigned(SRERole role) {
        return performerRole != null && performerRole == role;
    }

    /** 供客户端 {@code RoleScreenHelper} 做角色判定（与上游巫毒师同一口径）。 */
    public static SRERole role() {
        return performerRole;
    }

    /** 角色分配时：清空上一局残留，并写入 30 秒开局冷却。 */
    public static void onRoleAssigned(ServerPlayer player) {
        FengLiangComponents.PERFORMER.get(player).reset();
        FengLiangComponents.PERFORMER.get(player).isPerformer = true;
        FengLiangComponents.PERFORMER.get(player).sync();
        SREAbilityPlayerComponent.KEY.get(player)
                .setCooldown(PerformerConstants.INITIAL_COOLDOWN_TICKS);
        LAST_ACCEPTED_ABILITY_TICK.remove(player.getUUID());
    }

    public static void resetPlayer(Player player) {
        PerformerPlaybackManager.stopPlaybackSilently(player);
        FengLiangComponents.PERFORMER.get(player).reset();
        if (player instanceof ServerPlayer serverPlayer) {
            LAST_ACCEPTED_ABILITY_TICK.remove(serverPlayer.getUUID());
        }
    }

    public static void clearDebounce() {
        LAST_ACCEPTED_ABILITY_TICK.clear();
    }

    /**
     * G 键状态机：录制 -&gt; 结束录制 -&gt; 播放 -&gt; 结束播放；空闲且有冷却时不响应。
     */
    public static void handleAbility(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null || !game.isRunning() || !isActive(player)
                || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST_ACCEPTED_ABILITY_TICK.get(player.getUUID());
        if (last != null && now - last < PerformerConstants.ABILITY_KEY_DEBOUNCE_TICKS) {
            return;
        }
        LAST_ACCEPTED_ABILITY_TICK.put(player.getUUID(), now);

        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(player);
        if (component.isRecording()) {
            component.finishRecording(true);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.performer.record_done"), true);
            return;
        }
        if (component.isPlaying()) {
            PerformerPlaybackManager.stopPlaybackEarly(player);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.performer.playback_stopped"), true);
            return;
        }
        // 录像已经准备好且尚未播放：第一次按技能键先播放。
        // 一份录像只能播一次——startPlayback 成功后会立刻清掉组件里的帧数据。
        if (component.isReadyPlayback() || component.hasUnplayedFrames()
                || PerformerPlaybackManager.hasCachedRecording(player)) {
            if (PerformerPlaybackManager.startPlayback(player)) {
                player.displayClientMessage(Component.translatable(
                        "message.fengliang.performer.playback_started",
                        component.getSelectedTargetName()), true);
                return;
            }
        }
        // 没有可播放的录像：冷却好了才开始新一轮录制。
        if (SREAbilityPlayerComponent.KEY.get(player).cooldown > 0) {
            return;
        }
        component.startRecording();
        player.displayClientMessage(
                Component.translatable("message.fengliang.performer.record_started"), true);
    }

    /**
     * Shift + G：在存活在线玩家中循环切换回放皮套的身份。
     *
     * <p>参考源码的头像选人界面依赖上游不存在的 {@code LimitedInventoryScreen}；
     * 这里按「不新增按钮」的口径改成复用默认 G 键 + 潜行循环，服务端权威解析。
     */
    public static void cycleTarget(ServerPlayer player) {
        if (!isActive(player)) {
            return;
        }
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(player);
        MinecraftServer server = player.getServer();
        List<ServerPlayer> candidates = new ArrayList<>();
        if (server != null) {
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                // 已死亡（旁观）的玩家同样可以伪装：录像里的伪装身份只是外观，
                // 与对方是否存活无关。唯一排除的是表演者本人。
                if (!other.getUUID().equals(player.getUUID())) {
                    candidates.add(other);
                }
            }
        }
        if (candidates.isEmpty()) {
            component.setSelectedTarget(player.getUUID(), player.getGameProfile().getName());
        } else {
            UUID current = component.getSelectedTarget();
            int index = 0;
            for (int i = 0; i < candidates.size(); i++) {
                if (candidates.get(i).getUUID().equals(current)) {
                    index = i + 1;
                    break;
                }
            }
            ServerPlayer next = candidates.get(index % candidates.size());
            component.setSelectedTarget(next.getUUID(), next.getGameProfile().getName());
        }
        player.displayClientMessage(Component.translatable(
                "message.fengliang.performer.target_changed",
                component.getSelectedTargetName()), true);
    }

    /** 背包界面点选头像后，把回放皮套伪装成指定在线玩家。 */
    public static void pickTarget(ServerPlayer player, String targetName) {
        if (!isActive(player) || targetName == null || targetName.isBlank()) {
            return;
        }
        ServerPlayer target = player.getServer() != null
                ? player.getServer().getPlayerList().getPlayerByName(targetName) : null;
        // 只要求「这个人还在服务器玩家列表里」。已死亡后转为旁观者的玩家仍然在列表里，
        // 所以可以被选中 —— 旧版在这里加了 isPlayerAliveAndSurvival，直接静默 return，
        // 表现就是「点头像没反应」。
        if (target == null) {
            return;
        }
        FengLiangComponents.PERFORMER.get(player)
                .setSelectedTarget(target.getUUID(), target.getGameProfile().getName());
        player.displayClientMessage(Component.translatable(
                "message.fengliang.performer.target_changed",
                target.getGameProfile().getName()), true);
    }
}
