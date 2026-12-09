package com.fengliang;

import com.fengliang.network.NunPrayerTargetS2CPayload;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleHookContext;
import com.habitrain.core.api.role.v2.behavior.RoleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleScope;
import com.habitrain.core.api.role.v2.behavior.RoleTickHooks;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.skill.RoleSkillSpec;
import com.habitrain.core.api.role.v2.state.Persistence;
import com.habitrain.core.api.role.v2.state.ResetCause;
import com.habitrain.core.api.role.v2.state.RoleStateApi;
import com.habitrain.core.api.role.v2.state.RoleStateKey;
import com.habitrain.core.api.role.v2.state.RoleStateSpec;
import com.habitrain.core.api.role.v2.state.StateScope;
import com.habitrain.core.api.role.v2.state.SyncPolicy;
import com.mojang.serialization.Codec;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.event.OnPlayerDeathWithKiller;
import io.wifi.starrailexpress.event.ShouldGiveKillerBalance;
import io.wifi.starrailexpress.util.ShopEntry;
import io.wifi.starrailexpress.util.TrueFalseResult;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 修女（Nun）。
 *
 * <p>核心修复：
 * <ul>
 *   <li>改用上游 {@link OnPlayerDeathWithKiller#EVENT} 处理死亡掉落与 100/150 金币奖励（修复 {@code RoleCombatHooks.onDeath} 恒传 {@code killer == null} 致 0 金币缺陷）；</li>
 *   <li>同时监听目标死亡，即时终止祷告关闭死后转赠窗口；</li>
 *   <li>每 20 tick 施加 {@code +0.02F} 心情恢复并主动 {@code sync()}（突破上游 {@code 0.01F} 同步阈值）；</li>
 *   <li>移除 {@code EnvType.SERVER} 守卫并直接注册全局 {@code OnGameStarted/OnGameEnd/SERVER_STOPPING} 清理静态表与 HUD。</li>
 * </ul>
 */
public final class NunProvider {

    public static final String MOD_ID = "noellesroles";
    public static final RoleKey NUN_KEY = RoleKey.of(MOD_ID, "nun");
    public static final ResourceLocation NUN_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "nun");
    public static final ResourceLocation WREATH_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "wreath");
    public static final ResourceLocation SKILL_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "nun_pray");

    private static final int SKILL_COOLDOWN_TICKS = 30 * 20;
    private static final int INITIAL_COOLDOWN_TICKS = 30 * 20;

    /** 每秒 +2%（0.02F > 上游 setMood 同步阈值 0.01F）。 */
    private static final float MOOD_REGEN_PER_SECOND = 0.02F;
    public static final float NUN_SAN_DRAIN_MULTIPLIER = 2.0F;

    private static final int TASK_GIFT_COINS = 50;
    private static final int KILL_BASE_REWARD = 100;
    private static final int KILL_PRAYER_BONUS = 50;

    private static final double MAX_DISTANCE_SQR = 16.0D;

    private static RoleStateKey<String> targetState;
    /** 仅对 2 tick 内的重复死亡事件去重，允许被复活的修女再次死亡时正常掉落花环与结算赏金。 */
    private static final Map<UUID, Long> LAST_DEATH_TICK = new ConcurrentHashMap<>();
    private static int moodPulseSubTicks;

    public static void register(RoleExtensionRegistrar registrar) {
        RoleSkill.Definition prayer = RoleSkill.skill(
                        SKILL_ID,
                        "skill.fengliang.nun_pray",
                        NunProvider::castPrayer)
                .withTarget()
                .cooldownSeconds(0)
                .showOnHud(true)
                .announceToSelf(false)
                .build();

        RoleDefinition definition = RoleDefinition.builder(NUN_KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF36E51B)
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.nun")
                        .descriptionKey("role.fengliang.nun.description")
                        .simpleDescriptionKey("role.fengliang.nun.simple")
                        .objectivesKey("role.fengliang.nun.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().innocent().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .occupiedRoleCount(1)
                        .build())
                .book(RoleBookContent.of(RoleBookPage.of(
                        Component.translatable("book.fengliang.nun.title"),
                        Component.translatable("book.fengliang.nun.body"))))
                .economy(RoleEconomyProfile.builder()
                        .live(() -> {
                            Item wreath = wreathItem();
                            if (wreath == Items.AIR) {
                                return List.of();
                            }
                            return List.of(new ShopEntry(new ItemStack(wreath), 350, ShopEntry.Type.TOOL));
                        })
                        .build())
                .skill(RoleSkillSpec.of(prayer))
                .maxSprintTime(200)
                .canSeeTime(false)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        targetState = registrar.state(RoleStateSpec.of(MOD_ID, "nun_target", String.class)
                .role(NUN_KEY)
                .scope(StateScope.PLAYER)
                .persistence(Persistence.ROUND)
                .sync(SyncPolicy.NONE)
                .resetOn(ResetCause.ROLE_ASSIGNED, ResetCause.ROLE_LOST, ResetCause.ROUND_END)
                .defaultValue(() -> "")
                .codec(Codec.STRING)
                .dataVersion(1)
                .maxSerializedBytes(64)
                .build());

        registrar.hooks(NUN_KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        handleAssigned(player);
                    }

                    @Override
                    public void onLost(ServerPlayer player, RoleHookContext ctx) {
                        endPrayer(player, false);
                    }

                    @Override
                    public void onGameTrueStart(ServerLevel level, RoleHookContext ctx) {
                        handleGameStart(level);
                    }
                })
                .tick(new RoleTickHooks() {
                    @Override
                    public void onServerTick(MinecraftServer server, RoleHookContext ctx) {
                        tickNuns(server);
                    }

                    @Override
                    public int tickInterval() {
                        return 5;
                    }
                })
                .build());

        // 全局生命周期无条件清理（绝不依赖 RoleScope.HOLDER，防止持有人提前离场/换角导致跨局残留）。
        OnGameStarted.EVENT.register(level -> resetGlobalState(level.getServer()));
        OnGameEnd.EVENT.register((level, game) -> resetGlobalState(level.getServer()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            NunPrayerManager.clear();
            LAST_DEATH_TICK.clear();
            moodPulseSubTicks = 0;
        });

        // 兜底巡检活跃祷告记录：即使经由 /changeRole 等途径绕过 onLost 换角，也能即时解除保护并清空 HUD。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 5 != 0) {
                return;
            }
            cleanupStalePrayers(server);
        });

        // 修女被击杀时压制默认击杀奖励，改由 OnPlayerDeathWithKiller 统一发放 100 / 150 金币。
        ShouldGiveKillerBalance.EVENT.register((victim, killer, deathReason) -> {
            if (victim != null && isNun(victim)) {
                return TrueFalseResult.FALSE;
            }
            return TrueFalseResult.PASS;
        });

        // 统一监听带真实 killer 的死亡事件：同时处理修女死亡结算与被祷告目标死亡即时终止。
        OnPlayerDeathWithKiller.EVENT.register((victim, killer, deathReason) -> {
            if (!(victim instanceof ServerPlayer serverVictim)) {
                return;
            }
            if (isNun(serverVictim)) {
                handleDeath(serverVictim, killer instanceof ServerPlayer sp ? sp : null);
            }
            UUID nunId = NunPrayerManager.nunOf(serverVictim.getUUID());
            if (nunId != null) {
                MinecraftServer server = serverVictim.getServer();
                ServerPlayer nun = server == null ? null : server.getPlayerList().getPlayer(nunId);
                if (nun != null) {
                    endPrayer(nun, true);
                } else {
                    NunPrayerManager.unlink(nunId);
                }
            }
        });

        // 逻辑服务端统一处理断线（不加 EnvType.SERVER 守卫，保证单人/局域网同样生效）。
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (player == null) {
                return;
            }
            if (NunPrayerManager.isPrayingNun(player.getUUID()) || isNun(player)) {
                endPrayer(player, false);
            }
            UUID nunId = NunPrayerManager.nunOf(player.getUUID());
            if (nunId != null) {
                ServerPlayer nun = server.getPlayerList().getPlayer(nunId);
                if (nun != null && !nun.hasDisconnected()) {
                    endPrayer(nun, true);
                } else {
                    NunPrayerManager.unlink(nunId);
                }
            }
        });
    }

    private static void resetGlobalState(@Nullable MinecraftServer server) {
        NunPrayerManager.clear();
        LAST_DEATH_TICK.clear();
        moodPulseSubTicks = 0;
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                pushHud(player, "");
            }
        }
    }

    private static void cleanupStalePrayers(MinecraftServer server) {
        Set<UUID> praying = NunPrayerManager.prayingNuns();
        if (praying.isEmpty()) {
            return;
        }
        for (UUID nunId : praying) {
            ServerPlayer nun = server.getPlayerList().getPlayer(nunId);
            if (nun == null || nun.hasDisconnected()) {
                NunPrayerManager.unlink(nunId);
                continue;
            }
            if (!isNun(nun) || !isAdventure(nun) || !isGameRunning(nun)) {
                endPrayer(nun, false);
            }
        }
    }

    // ------------------------------------------------------------------ 施放

    private static boolean castPrayer(RoleSkill.RoleSkillContext ctx) {
        ServerPlayer nun = ctx.player();
        if (nun == null || !isGameRunning(nun) || !isNun(nun)) {
            return false;
        }
        if (NunPrayerManager.isPrayingNun(nun.getUUID())) {
            return false;
        }
        if (!isAdventure(nun)) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }

        UUID targetId = ctx.target();
        if (targetId == null) {
            return fail(nun, "message.fengliang.nun.pray_no_target");
        }
        MinecraftServer server = nun.getServer();
        if (server == null) {
            return false;
        }
        ServerPlayer target = server.getPlayerList().getPlayer(targetId);
        if (target == null || target == nun || !isAdventure(target)) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }
        // 拒绝已被其他修女祷告保护的目标，防止双修女互抢陷入乒乓。
        if (NunPrayerManager.isProtected(target.getUUID())) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }
        if (nun.level() != target.level() || nun.distanceToSqr(target) > MAX_DISTANCE_SQR) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }
        if (!nun.hasLineOfSight(target)) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }

        RoleStateApi.instance().set(targetState, nun, target.getUUID().toString());
        NunPrayerManager.link(nun.getUUID(), target.getUUID());

        nun.displayClientMessage(Component.translatable(
                "message.fengliang.nun.pray_success", target.getDisplayName()), true);
        target.displayClientMessage(Component.translatable(
                "message.fengliang.nun.target_hint", nun.getDisplayName()), false);
        pushHud(nun, target.getDisplayName().getString());
        return true;
    }

    private static boolean fail(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        return false;
    }

    // ------------------------------------------------------------------ 心跳

    private static void tickNuns(MinecraftServer server) {
        // 每 4 次（20 tick = 1 秒）触发一次 +0.02F 恢复并同步，避免 0.005F 永远达不到上游 0.01F 同步阈值。
        boolean applyMoodPulse = (++moodPulseSubTicks >= 4);
        if (applyMoodPulse) {
            moodPulseSubTicks = 0;
        }
        for (ServerPlayer nun : server.getPlayerList().getPlayers()) {
            if (!isNun(nun)) {
                continue;
            }
            tickNun(server, nun, applyMoodPulse);
        }
    }

    private static void tickNun(MinecraftServer server, ServerPlayer nun, boolean applyMoodPulse) {
        String targetId = RoleStateApi.instance().get(targetState, nun);
        if (targetId == null || targetId.isBlank()) {
            NunPrayerManager.unlink(nun.getUUID());
            return;
        }
        if (!isAdventure(nun) || !isGameRunning(nun)) {
            endPrayer(nun, false);
            return;
        }

        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(targetId);
        } catch (IllegalArgumentException ex) {
            endPrayer(nun, false);
            return;
        }

        ServerPlayer target = server.getPlayerList().getPlayer(targetUuid);
        if (target == null || target.hasDisconnected() || !isAdventure(target)) {
            endPrayer(nun, true);
            return;
        }

        if (applyMoodPulse) {
            SREPlayerMoodComponent mood = SREPlayerMoodComponent.KEY.getNullable(target);
            if (mood != null) {
                mood.addMood(MOOD_REGEN_PER_SECOND);
                mood.sync();
            }
        }
    }

    // ------------------------------------------------------------------ 任务完成

    /** 检查该玩家是否为当前正在祷告且存活的修女。 */
    public static boolean isActivePrayingNun(@Nullable ServerPlayer player) {
        return player != null && isNun(player) && NunPrayerManager.isPrayingNun(player.getUUID());
    }

    /**
     * 修女完成下一个任务时调用（由 {@code RoleMethodDispatcherMixin} 外层包裹调用）。
     *
     * @return true 表示本次任务奖励已转为给被祷告者 50 金币，调用方应撤销修女自身本次任务入账
     */
    public static boolean onNunTaskFinished(ServerPlayer nun) {
        if (nun == null || !isNun(nun)) {
            return false;
        }
        UUID targetUuid = NunPrayerManager.targetOf(nun.getUUID());
        if (targetUuid == null) {
            return false;
        }
        MinecraftServer server = nun.getServer();
        ServerPlayer target = server == null ? null : server.getPlayerList().getPlayer(targetUuid);

        endPrayer(nun, true);

        if (target != null && !target.hasDisconnected() && isAdventure(target)) {
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(target);
            if (shop != null) {
                shop.addToBalance(TASK_GIFT_COINS);
            }
            target.displayClientMessage(Component.translatable(
                    "message.fengliang.nun.task_gift", TASK_GIFT_COINS), false);
        }
        nun.displayClientMessage(Component.translatable("message.fengliang.nun.pray_finished"), true);
        return true;
    }

    // ------------------------------------------------------------------ 生命周期

    private static void handleAssigned(ServerPlayer player) {
        endPrayer(player, false);
        LAST_DEATH_TICK.remove(player.getUUID());
        applyInitialCooldown(player);

        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(player);
        if (shop != null) {
            shop.setBalance(100);
        }

        Item wreath = wreathItem();
        if (wreath != Items.AIR) {
            ItemStack stack = new ItemStack(wreath);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            player.containerMenu.broadcastChanges();
        }
    }

    private static void handleGameStart(ServerLevel level) {
        LAST_DEATH_TICK.clear();
        for (ServerPlayer player : level.players()) {
            if (!isNun(player)) {
                continue;
            }
            endPrayer(player, false);
            applyInitialCooldown(player);
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(player);
            if (shop != null) {
                shop.setBalance(100);
            }
        }
    }

    private static void applyInitialCooldown(ServerPlayer player) {
        SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.getNullable(player);
        if (ability == null) {
            return;
        }
        ability.setSkillCooldown(SKILL_ID, INITIAL_COOLDOWN_TICKS);
        ability.setCooldown(INITIAL_COOLDOWN_TICKS);
    }

    private static void handleDeath(ServerPlayer victim, @Nullable ServerPlayer killer) {
        long now = victim.level().getGameTime();
        Long lastTick = LAST_DEATH_TICK.get(victim.getUUID());
        if (lastTick != null && Math.abs(now - lastTick) <= 2L) {
            return;
        }
        LAST_DEATH_TICK.put(victim.getUUID(), now);
        UUID protectedUuid = NunPrayerManager.targetOf(victim.getUUID());
        boolean prayingWhenKilled = protectedUuid != null;

        endPrayer(victim, false);

        if (prayingWhenKilled && victim.getServer() != null) {
            ServerPlayer protectedPlayer = victim.getServer().getPlayerList().getPlayer(protectedUuid);
            if (protectedPlayer != null && !protectedPlayer.hasDisconnected()) {
                protectedPlayer.displayClientMessage(
                        Component.translatable("message.fengliang.nun.heart_empty"), false);
            }
        }

        if (isGameRunning(victim)) {
            Item wreath = wreathItem();
            if (wreath != Items.AIR) {
                victim.drop(new ItemStack(wreath), false);
            }
        }

        if (killer != null && killer != victim) {
            SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(killer.level());
            SRERole killerRole = game == null ? null : game.getRole(killer);
            if (killerRole != null && killerRole.canEarnKillerCoinAwardsFromKills()) {
                SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(killer);
                if (shop != null) {
                    shop.addToBalance(KILL_BASE_REWARD + (prayingWhenKilled ? KILL_PRAYER_BONUS : 0));
                }
            }
        }
    }

    private static void endPrayer(ServerPlayer nun, boolean writeCooldown) {
        if (nun == null) {
            return;
        }
        if (targetState != null) {
            RoleStateApi.instance().set(targetState, nun, "");
        }
        NunPrayerManager.unlink(nun.getUUID());
        pushHud(nun, "");

        if (writeCooldown && !nun.hasDisconnected()) {
            SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.getNullable(nun);
            if (ability != null) {
                ability.setSkillCooldown(SKILL_ID, SKILL_COOLDOWN_TICKS);
                ability.setCooldown(SKILL_COOLDOWN_TICKS);
            }
        }
    }

    private static void pushHud(@Nullable ServerPlayer nun, String targetName) {
        if (nun != null && !nun.hasDisconnected()) {
            ServerPlayNetworking.send(nun, new NunPrayerTargetS2CPayload(targetName == null ? "" : targetName));
        }
    }

    public static boolean isNun(@Nullable Player player) {
        if (player == null || player.level() == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && NUN_ID.equals(role.identifier());
    }

    private static boolean isGameRunning(Player player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRunning();
    }

    private static boolean isAdventure(ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE;
    }

    private static Item wreathItem() {
        return BuiltInRegistries.ITEM.get(WREATH_ID);
    }
}
