package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleCombatHooks;
import com.habitrain.core.api.role.v2.behavior.RoleHookContext;
import com.habitrain.core.api.role.v2.behavior.RoleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleScope;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RoleInventoryProfile;
import com.habitrain.core.api.role.v2.definition.RolePatch;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameInitialized;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.event.OnPlayerDeath;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * King —— 警长阵营角色，被动「帝王引擎」，不占用警长栏位（occupiedRoleCount = 0）。
 */
public final class KingProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KING_KEY = RoleKey.of(MOD_ID, "king");
    public static final ResourceLocation KING_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "king");

    private static final int ENGINE_TICKS = 3 * 20;
    private static final int ENGINE_AMPLIFIER = 2; // 缓慢 III
    private static final int SECOND_TICKS = 7 * 20;
    private static final int ENGINE_TOTAL_TICKS = ENGINE_TICKS + SECOND_TICKS;
    private static final int HEARTBEAT_INTERVAL_TICKS = 20;
    private static final double ENGINE_RADIUS_SQR = 8.0D * 8.0D;

    /** 记录帝王引擎为每名受影响玩家施加的预期结束 tick 与缓慢等级，避免误清不匹配等级或更长来源的外部减速。 */
    private record EngineSlowEntry(long expireTick, int amplifier) {
    }

    /** 单一受控帝王引擎状态（仅在服务端主线程读写），刷新原地覆写、停用置空。 */
    private static final class ActiveEngineState {
        final UUID kingId;
        final ResourceKey<Level> dimension;
        final List<UUID> targets;
        int heartbeatsRemaining;
        long nextHeartbeatTick;
        final long secondSlowTick;
        final long engineEndTick;
        boolean secondSlowApplied;

        ActiveEngineState(UUID kingId, ResourceKey<Level> dimension, List<UUID> targets, long startTick) {
            this.kingId = kingId;
            this.dimension = dimension;
            this.targets = targets;
            this.heartbeatsRemaining = 7;
            this.nextHeartbeatTick = startTick + HEARTBEAT_INTERVAL_TICKS;
            this.secondSlowTick = startTick + ENGINE_TICKS;
            this.engineEndTick = startTick + ENGINE_TOTAL_TICKS;
        }
    }

    private static @Nullable ActiveEngineState activeEngine;
    private static final Map<UUID, EngineSlowEntry> ENGINE_UNTIL = new ConcurrentHashMap<>();
    /** 仅对 2 tick 内的重复死亡事件去重，允许原地复活的 King 再次死亡时正常掉落假枪。 */
    private static final Map<UUID, Long> LAST_KING_DEATH_TICK = new ConcurrentHashMap<>();
    private static final Set<UUID> KING_UUIDS = ConcurrentHashMap.newKeySet();

    public static void register(RoleExtensionRegistrar registrar) {
        RoleInventoryProfile.Builder inventoryBuilder = RoleInventoryProfile.builder();
        Item initialFakeGun = fakeGunItem();
        if (initialFakeGun != Items.AIR) {
            inventoryBuilder.item(new ItemStack(initialFakeGun));
        }

        RoleDefinition definition = RoleDefinition.builder(KING_KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFD700)
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.king")
                        .descriptionKey("role.fengliang.king.description")
                        .simpleDescriptionKey("role.fengliang.king.simple")
                        .objectivesKey("role.fengliang.king.objectives")
                        .build())
                .faction(RoleFactionProfile.builder()
                        .innocent()
                        .vigilanteTeam()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canPickUpRevolver()
                        .occupiedRoleCount(0)
                        .build())
                .inventory(inventoryBuilder.build())
                .economy(RoleEconomyProfile.builder()
                        .live(() -> {
                            Item fakeGun = fakeGunItem();
                            if (fakeGun == Items.AIR) {
                                return List.of();
                            }
                            return List.of(new ShopEntry(new ItemStack(fakeGun), 50, ShopEntry.Type.WEAPON));
                        })
                        .build())
                .maxSprintTime(200)
                .canSeeTime(false)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));
        // RoleCompatibilityProfile 默认将 <=0 夹到 1；通过 MODIFY 补丁显式声明 occupiedRoleCount=0，
        // 确保 habitrain_core 的 RoleRuntimeOverlayApplier 在开局编译快照时保持 0 而不写回 1。
        registrar.modify(RolePatch.builder(KING_KEY)
                .occupiedRoleCount(RolePatch.IntPatch.set(0))
                .build());

        registrar.hooks(KING_KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        KING_UUIDS.add(player.getUUID());
                        LAST_KING_DEATH_TICK.remove(player.getUUID());
                    }

                    @Override
                    public void onLost(ServerPlayer player, RoleHookContext ctx) {
                        KING_UUIDS.remove(player.getUUID());
                        if (activeEngine != null && activeEngine.kingId.equals(player.getUUID())) {
                            removeEngineEffects(player.getServer());
                        }
                    }
                })
                .combat(new RoleCombatHooks() {
                    @Override
                    public void onDeath(ServerPlayer victim, ResourceLocation deathReason, RoleHookContext ctx) {
                        handleKingDeath(victim, ctx.server());
                    }
                })
                .build());

        // OnGameInitialized 早于角色分配，全量清表；OnGameStarted 晚于 onAssigned，仅清暂态不抹空 KING_UUIDS。
        OnGameInitialized.EVENT.register(level -> clearAllState());
        OnGameStarted.EVENT.register(level -> clearTransientRoundState());
        OnGameEnd.EVENT.register((level, game) -> clearAllState());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearAllState());

        OnPlayerDeath.EVENT.register((victim, deathReason) -> {
            if (!(victim instanceof ServerPlayer serverVictim)) {
                return;
            }
            if (isKing(serverVictim) || KING_UUIDS.contains(serverVictim.getUUID())) {
                handleKingDeath(serverVictim, serverVictim.getServer());
            } else {
                handleOtherDeath(serverVictim);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer player
                    && (isKing(player) || KING_UUIDS.contains(player.getUUID()))) {
                handleKingDeath(player, player.getServer());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(KingProvider::tickActiveEngine);

        // 逻辑服务端断线清理（移除 EnvType.SERVER 守卫以兼容单人/局域网）。
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (player == null) {
                return;
            }
            UUID id = player.getUUID();
            LAST_KING_DEATH_TICK.remove(id);
            boolean wasKing = KING_UUIDS.remove(id) || isKing(player);
            if (wasKing && activeEngine != null && activeEngine.kingId.equals(id)) {
                removeEngineEffects(server);
            }
        });
    }

    private static void clearTransientRoundState() {
        activeEngine = null;
        ENGINE_UNTIL.clear();
        LAST_KING_DEATH_TICK.clear();
    }

    private static void clearAllState() {
        clearTransientRoundState();
        KING_UUIDS.clear();
    }

    private static void handleOtherDeath(ServerPlayer victim) {
        MinecraftServer server = victim.getServer();
        if (server == null) {
            return;
        }
        ServerLevel level = victim.serverLevel();
        for (ServerPlayer king : level.players()) {
            if (!isKing(king) || !isAdventure(king) || !isGameRunning(king)) {
                continue;
            }
            if (king.distanceToSqr(victim) > ENGINE_RADIUS_SQR) {
                continue;
            }
            triggerEngine(king);
        }
    }

    private static void triggerEngine(ServerPlayer king) {
        ServerLevel level = king.serverLevel();
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(level);
        if (game == null || !game.isRunning()) {
            return;
        }
        long now = level.getGameTime();
        playEngineSound(level);

        List<UUID> affected = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!isAdventure(player) || !game.getRoles().containsKey(player.getUUID())) {
                continue;
            }
            MobEffectInstance effect = new MobEffectInstance(
                    MobEffects.MOVEMENT_SLOWDOWN, ENGINE_TICKS, ENGINE_AMPLIFIER, false, false, true);
            if (player.addEffect(effect)) {
                affected.add(player.getUUID());
                ENGINE_UNTIL.put(player.getUUID(), new EngineSlowEntry(now + ENGINE_TICKS, ENGINE_AMPLIFIER));
                player.displayClientMessage(Component.translatable("message.fengliang.king.engine"), true);
            }
        }
        // 原地覆写单一状态对象：短时间多次触发不会叠加心跳或令旧二段缓慢覆盖新计时。
        activeEngine = new ActiveEngineState(king.getUUID(), level.dimension(), affected, now);
    }

    private static void tickActiveEngine(MinecraftServer server) {
        ActiveEngineState state = activeEngine;
        if (state == null) {
            return;
        }
        ServerLevel level = server.getLevel(state.dimension);
        ServerPlayer king = server.getPlayerList().getPlayer(state.kingId);
        if (level == null || king == null || king.hasDisconnected()
                || !isKing(king) || !isAdventure(king) || !isGameRunning(king)) {
            removeEngineEffects(server);
            return;
        }
        long now = level.getGameTime();
        if (state.heartbeatsRemaining > 0 && now >= state.nextHeartbeatTick) {
            playEngineSound(level);
            state.heartbeatsRemaining--;
            state.nextHeartbeatTick = now + HEARTBEAT_INTERVAL_TICKS;
        }
        if (!state.secondSlowApplied && now >= state.secondSlowTick) {
            state.secondSlowApplied = true;
            applySecondSlow(level, state.targets, now);
        }
        // 保持 activeEngine 存活直至 10 秒二段缓慢完全结束，确保第 7~10 秒死亡/断线/换角同样立即解除缓慢。
        if (!isEngineStillActive(state.heartbeatsRemaining, state.secondSlowApplied, now, state.engineEndTick)) {
            activeEngine = null;
            ENGINE_UNTIL.clear();
        }
    }

    /** 纯逻辑辅助：判定帝王引擎是否仍在生效期内（涵盖全部 8 次心跳及 10 秒完整二段缓慢）。 */
    public static boolean isEngineStillActive(int heartbeatsRemaining, boolean secondSlowApplied,
            long now, long engineEndTick) {
        return heartbeatsRemaining > 0 || !secondSlowApplied || now < engineEndTick;
    }

    /** 纯逻辑辅助：判断目标当前缓慢效果是否匹配帝王引擎施加的阶段等级与剩余时长。 */
    public static boolean shouldRemoveEngineSlow(int actualAmplifier, int actualDuration,
            int expectedAmplifier, long remainingTicks) {
        return remainingTicks >= 0L
                && actualAmplifier == expectedAmplifier
                && actualDuration <= remainingTicks + 5L;
    }

    private static void playEngineSound(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.NEUTRAL, 8.0F, 1.0F);
        }
    }

    private static void applySecondSlow(ServerLevel level, List<UUID> targets, long now) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(level);
        if (game == null || !game.isRunning()) {
            return;
        }
        MinecraftServer server = level.getServer();
        for (UUID id : targets) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || player.level() != level
                    || !isAdventure(player) || !game.getRoles().containsKey(id)) {
                continue;
            }
            MobEffectInstance effect = new MobEffectInstance(
                    MobEffects.MOVEMENT_SLOWDOWN, SECOND_TICKS, 0, false, false, true);
            if (player.addEffect(effect)) {
                ENGINE_UNTIL.put(id, new EngineSlowEntry(now + SECOND_TICKS, 0));
            }
        }
    }

    /** 纯逻辑辅助：仅对 2 tick 内的重复死亡回调去重，不阻断原地复活后的再次死亡结算。 */
    public static boolean isDuplicateDeathTick(@Nullable Long lastDeathTick, long nowTick) {
        return lastDeathTick != null && Math.abs(nowTick - lastDeathTick) <= 2L;
    }

    private static void handleKingDeath(ServerPlayer king, MinecraftServer server) {
        long now = king.level().getGameTime();
        Long lastTick = LAST_KING_DEATH_TICK.get(king.getUUID());
        if (isDuplicateDeathTick(lastTick, now)) {
            return;
        }
        LAST_KING_DEATH_TICK.put(king.getUUID(), now);
        MinecraftServer actualServer = server != null ? server : king.getServer();
        if (activeEngine != null && activeEngine.kingId.equals(king.getUUID())) {
            removeEngineEffects(actualServer);
        }
        if (actualServer != null && isGameRunning(king)) {
            dropFakeGun(king);
        }
        KING_UUIDS.remove(king.getUUID());
    }

    private static void dropFakeGun(ServerPlayer king) {
        Item fakeGun = fakeGunItem();
        if (fakeGun == Items.AIR) {
            return;
        }
        ServerLevel level = king.serverLevel();
        ItemEntity item = new ItemEntity(
                level,
                king.getX(),
                king.getY(),
                king.getZ(),
                new ItemStack(fakeGun));
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private static void removeEngineEffects(@Nullable MinecraftServer server) {
        activeEngine = null;
        if (server == null) {
            ENGINE_UNTIL.clear();
            return;
        }
        for (Map.Entry<UUID, EngineSlowEntry> entry : ENGINE_UNTIL.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.hasDisconnected()) {
                continue;
            }
            EngineSlowEntry slowEntry = entry.getValue();
            long remain = slowEntry.expireTick() - player.level().getGameTime();
            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            // 仅移除等级匹配且时长不超过帝王引擎当前阶段剩余时间的缓慢效果，避免误清酗酒/孢子菇/旱冰等外部减速。
            if (slow != null && shouldRemoveEngineSlow(
                    slow.getAmplifier(), slow.getDuration(), slowEntry.amplifier(), remain)) {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
        }
        ENGINE_UNTIL.clear();
    }

    public static boolean isKing(@Nullable Player player) {
        if (player == null || player.level() == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && KING_ID.equals(role.identifier());
    }

    private static boolean isAdventure(ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE
                && PlayerParticipation.isActive(player);
    }

    private static boolean isGameRunning(Player player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRunning();
    }

    public static Item fakeGunItem() {
        Item direct = org.agmas.noellesroles.init.ModItems.FAKE_REVOLVER;
        if (direct != null && direct != Items.AIR) {
            return direct;
        }
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("noellesroles", "fake_revolver"));
    }
}
