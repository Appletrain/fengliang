package com.fengliang;

import com.fengliang.network.NunPrayerTargetS2CPayload;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleCombatHooks;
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
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 修女（Nun）—— habitrain_core 角色扩展 API v2 的 ADD 角色。
 *
 * <p>用户 2026-12-02 重做口径：
 * <ul>
 *   <li>平民阵营；技能键祷告，选定一名玩家；</li>
 *   <li>被祷告者在「修女完成下一个任务」之前心情不会下降并持续恢复（每秒 +2%）；</li>
 *   <li>修女祷告期间自身 san 消耗翻倍；</li>
 *   <li>技能不可主动终止；祷告中再按技能键静默无反应；</li>
 *   <li>修女完成下一个任务时终止祷告，本次任务金币不给修女，改给被祷告者 50；</li>
 *   <li>修女被击杀：<b>不改写</b>上游击杀奖励（{@code ShouldGiveKillerBalance} 走 {@code PASS}）；
 *       仅当修女处于祷告中时，击杀者在「上游基础奖励」之外额外 +50（用户 2026-12-03）；</li>
 *   <li>场上没有修女（死亡 / 断线 / 失角色）时效果立刻终止；</li>
 *   <li>技能 CD 30 秒，<b>从祷告结束时起算</b>，所以 Definition 的冷却设为 0，由 {@link #endPrayer} 手写。</li>
 * </ul>
 *
 * <p>Provider ID / mod id 按服务器要求使用 {@code noellesroles}；
 * 资源与语言键放在 {@code assets/fengliang}，避免覆盖上游的 noellesroles 语言文件。
 */
public final class NunProvider {

    public static final String MOD_ID = "noellesroles";
    public static final RoleKey NUN_KEY = RoleKey.of(MOD_ID, "nun");
    public static final ResourceLocation NUN_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "nun");
    public static final ResourceLocation WREATH_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "wreath");
    public static final ResourceLocation SKILL_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "nun_pray");

    /** 技能冷却：30 秒，从祷告结束起算（用户 2026-12-02）。 */
    private static final int SKILL_COOLDOWN_TICKS = 30 * 20;
    /** 开局冷却：修女一进局就处于冷却中，第一次祷告要等 30 秒（保留原机制）。 */
    private static final int INITIAL_COOLDOWN_TICKS = 30 * 20;

    /** 被祷告者心情恢复：每秒 +2%（mood 是 0..1），即每 tick +0.001。 */
    private static final float MOOD_REGEN_PER_TICK = 0.001F;
    /** 祷告期间修女自身 san 消耗的倍率。 */
    public static final float NUN_SAN_DRAIN_MULTIPLIER = 2.0F;

    /** 修女完成任务时转给被祷告者的金币。 */
    private static final int TASK_GIFT_COINS = 50;
    /** 祷告中被击杀时，击杀者在上游基础奖励之外额外获得的金币（普通击杀不补）。 */
    private static final int KILL_PRAYER_BONUS = 50;

    private static final double MAX_DISTANCE_SQR = 16.0D;

    private static SRERole nunRole;
    private static RoleStateKey<String> targetState;

    private static final Set<UUID> HANDLED_DEATHS = ConcurrentHashMap.newKeySet();

    public static void register(RoleExtensionRegistrar registrar) {
        RoleSkill.Definition prayer = RoleSkill.skill(
                        SKILL_ID,
                        "skill.fengliang.nun_pray",
                        ctx -> castPrayer(ctx))
                .withTarget()
                // 冷却由 endPrayer 手写：装备层的冷却从「施放」算，而我们要的是从「祷告结束」算。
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
                        // 不设人数门槛：人数判定由 spawnInfo.minEnabledPlayer 控制，
                        // 旧配置残留的 12 会让本角色在人数统计口径不同时整局不刷新。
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

        nunRole = RoleRuntimeFix.track(registrar.add(definition));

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
                        // 失去角色 = 场上不再有这个修女，效果立刻终止。
                        endPrayer(player, null, false, false);
                    }

                    @Override
                    public void onGameTrueStart(ServerLevel level, RoleHookContext ctx) {
                        handleGameStart(level);
                    }

                    @Override
                    public void onGameEnd(ServerLevel level, RoleHookContext ctx) {
                        NunPrayerManager.clear();
                        HANDLED_DEATHS.clear();
                    }
                })
                .combat(new RoleCombatHooks() {
                    @Override
                    public void onDeath(ServerPlayer victim, ResourceLocation deathReason, RoleHookContext ctx) {
                        handleDeath(victim, ctx.killer());
                    }
                })
                .tick(new RoleTickHooks() {
                    @Override
                    public void onServerTick(MinecraftServer server, RoleHookContext ctx) {
                        tickNuns(server);
                    }

                    @Override
                    public int tickInterval() {
                        // 每 0.25 秒同步一次祷告状态与心情恢复即可。
                        return 5;
                    }
                })
                .build());

        // 不再改写上游击杀奖励：ShouldGiveKillerBalance 保持默认 PASS，
        // 由上游按「击杀者角色 + OnGiveKillerBalance 事件」照常结算（用户 2026-12-03）。

        // 断线立即结束祷告；目标断线也要清掉对应修女。
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
                ServerPlayer player = handler.getPlayer();
                if (player == null) {
                    return;
                }
                if (isNun(player)) {
                    endPrayer(player, null, false, false);
                }
                UUID nunId = NunPrayerManager.nunOf(player.getUUID());
                if (nunId != null) {
                    ServerPlayer nun = server.getPlayerList().getPlayer(nunId);
                    if (nun != null) {
                        endPrayer(nun, null, true, false);
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------------ 施放

    private static boolean castPrayer(RoleSkill.RoleSkillContext ctx) {
        ServerPlayer nun = ctx.player();
        if (nun == null) {
            return false;
        }
        // 用户 2026-12-02：技能不能主动终止，祷告中再按只能静默无反应。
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
        if (target == null || target == nun) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }
        if (!isAdventure(target)) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }
        // 用户 2026-12-02：「保留现有全部限制」——距离与视线仍在施放时校验一次，
        // 祷告持续期间不要求跟着目标走。
        if (nun.distanceToSqr(target) > MAX_DISTANCE_SQR) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }
        if (!nun.hasLineOfSight(target)) {
            return fail(nun, "message.fengliang.nun.pray_invalid");
        }

        RoleStateApi.instance().set(targetState, nun, target.getUUID().toString());
        NunPrayerManager.link(nun.getUUID(), target.getUUID());

        nun.displayClientMessage(Component.translatable(
                "message.fengliang.nun.pray_success", target.getDisplayName()), true);
        // 用户 2026-12-02：「只发一次聊天提示」。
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
        for (ServerPlayer nun : server.getPlayerList().getPlayers()) {
            if (!isNun(nun)) {
                continue;
            }
            tickNun(server, nun);
        }
    }

    private static void tickNun(MinecraftServer server, ServerPlayer nun) {
        String targetId = RoleStateApi.instance().get(targetState, nun);
        if (targetId == null || targetId.isBlank()) {
            // 状态已被清空，但运行表里可能还有残留。
            NunPrayerManager.unlink(nun.getUUID());
            return;
        }
        // 场上没有这个修女了（死亡 / 失角色 / 非冒险模式）→ 立刻终止，不写 CD。
        if (!isAdventure(nun)) {
            endPrayer(nun, null, false, false);
            return;
        }

        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(targetId);
        } catch (IllegalArgumentException ex) {
            endPrayer(nun, null, false, false);
            return;
        }

        ServerPlayer target = server.getPlayerList().getPlayer(targetUuid);
        // 目标死亡 / 断线 / 离开对局 → 立刻终止（用户 2026-12-02 选定）。
        if (target == null || !isAdventure(target)) {
            endPrayer(nun, target, true, false);
            return;
        }

        // 用户 2026-12-02：心情不会下降（由 mixin 拦）并持续恢复，每秒 +2%。
        SREPlayerMoodComponent mood = SREPlayerMoodComponent.KEY.get(target);
        if (mood != null) {
            mood.addMood(MOOD_REGEN_PER_TICK * 5);
        }
        NunPrayerManager.link(nun.getUUID(), target.getUUID());
    }

    // ------------------------------------------------------------------ 任务完成

    /**
     * 修女完成下一个任务时调用（由 {@code RoleMethodDispatcherMixin} 在 HEAD 拦截）。
     *
     * @return true 表示本次任务金币已被接管，调用方应取消原 {@code callOnFinishQuest}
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

        // 终止祷告并开始 30 秒冷却。
        endPrayer(nun, target, true, false);

        if (target != null) {
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.get(target);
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
        endPrayer(player, null, false, false);
        HANDLED_DEATHS.remove(player.getUUID());
        applyInitialCooldown(player);

        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.get(player);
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
        HANDLED_DEATHS.clear();
        for (ServerPlayer player : level.players()) {
            if (!isNun(player)) {
                continue;
            }
            endPrayer(player, null, false, false);
            applyInitialCooldown(player);
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.get(player);
            if (shop != null) {
                shop.setBalance(100);
            }
        }
    }

    /**
     * 开局即进入技能冷却：写入整段 {@link #INITIAL_COOLDOWN_TICKS}。
     *
     * <p>冷却读数在准备阶段也会走，所以 {@code onGameTrueStart} 会再写一次，
     * 保证正式开局那一刻一定是满 CD。技能级冷却与全局冷却都写，和静默猎手口径一致。
     */
    private static void applyInitialCooldown(ServerPlayer player) {
        SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.get(player);
        if (ability == null) {
            return;
        }
        ability.setSkillCooldown(SKILL_ID, INITIAL_COOLDOWN_TICKS);
        ability.setCooldown(INITIAL_COOLDOWN_TICKS);
    }

    private static void handleDeath(ServerPlayer victim, ServerPlayer killer) {
        if (!HANDLED_DEATHS.add(victim.getUUID())) {
            return;
        }
        // 先记住被祷告者：endPrayer 会把运行表里的对应关系清掉。
        UUID protectedUuid = NunPrayerManager.targetOf(victim.getUUID());
        boolean prayingWhenKilled = protectedUuid != null;

        endPrayer(victim, null, false, false);

        // 用户 2026-12-02：修女祷告时被击杀，被祷告者收到「你感觉心中空落落的」。
        if (prayingWhenKilled && victim.getServer() != null) {
            ServerPlayer protectedPlayer = victim.getServer().getPlayerList().getPlayer(protectedUuid);
            if (protectedPlayer != null) {
                protectedPlayer.displayClientMessage(
                        Component.translatable("message.fengliang.nun.heart_empty"), false);
            }
        }

        Item wreath = wreathItem();
        if (wreath != Items.AIR) {
            victim.drop(new ItemStack(wreath), false);
        }

        // 普通击杀：上游照常发基础奖励，本模组不碰。
        // 祷告中被击杀：在上游基础奖励之外再补 50（用户 2026-12-03）。
        if (killer != null && prayingWhenKilled) {
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.get(killer);
            if (shop != null) {
                shop.addToBalance(KILL_PRAYER_BONUS);
            }
        }
    }

    /**
     * 结束祷告。
     *
     * @param writeCooldown 是否写入 30 秒技能冷却（修女死亡 / 失角色 / 断线时不写）
     */
    private static void endPrayer(ServerPlayer nun, ServerPlayer target,
                                  boolean writeCooldown, boolean notifyTarget) {
        if (targetState == null || nun == null) {
            return;
        }
        RoleStateApi.instance().set(targetState, nun, "");
        NunPrayerManager.unlink(nun.getUUID());
        pushHud(nun, "");

        if (notifyTarget && target != null) {
            target.displayClientMessage(Component.translatable("message.fengliang.nun.pray_ended"), true);
        }
        if (writeCooldown) {
            SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.get(nun);
            if (ability != null) {
                ability.setSkillCooldown(SKILL_ID, SKILL_COOLDOWN_TICKS);
                ability.setCooldown(SKILL_COOLDOWN_TICKS);
            }
        }
    }

    private static void pushHud(ServerPlayer nun, String targetName) {
        if (nun != null) {
            ServerPlayNetworking.send(nun, new NunPrayerTargetS2CPayload(targetName == null ? "" : targetName));
        }
    }

    // ------------------------------------------------------------------ 工具

    public static boolean isNun(Player player) {
        if (nunRole == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRole(player, nunRole);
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
