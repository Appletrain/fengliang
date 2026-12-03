package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleCombatHooks;
import com.habitrain.core.api.role.v2.behavior.RoleHookContext;
import com.habitrain.core.api.role.v2.behavior.RoleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleScope;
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
import io.wifi.starrailexpress.event.OnPlayerDeath;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * King —— 警长阵营角色，被动“帝王引擎”。
 *
 * <p>King 带 {@code vigilanteTeam} 从 Vigilante 池刷新，但
 * {@code occupiedRoleCount(0)} 表示他不占用警长栏位：上游
 * {@code SREMurderGameMode.getAllRoles} 会统计 {@code occupiedRoleCount <= 0}
 * 的已抽警长并额外补抽同等数量，因此有 King 的对局警长总数恰好比杀手多 1
 * （两者的基础配额都是 {@code 玩家数 / 6}）。
 */
public final class KingProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KING_KEY = RoleKey.of(MOD_ID, "king");
    public static final ResourceLocation KING_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "king");

    private static final int ENGINE_TICKS = 3 * 20;
    private static final int ENGINE_AMPLIFIER = 2; // 缓慢 III
    private static final int SECOND_TICKS = 7 * 20;
    private static final int SECOND_AMPLIFIER = 0; // 缓慢 I
    private static final double ENGINE_RADIUS_SQR = 8.0D * 8.0D;

    private record ScheduledTask(long executeAt, Runnable action) {
    }

    private static final List<ScheduledTask> SCHEDULED_TASKS = new ArrayList<>();

    private static SRERole kingRole;

    /**
     * 某个玩家身上「由帝王引擎施加的那一层缓慢」的快照。
     *
     * <p>Minecraft 的 {@link MobEffectInstance} 不记录来源，直接 {@code removeEffect} 会连别人
     * （猎手、其它角色、词条）施加的缓慢一起清掉。这里记下引擎施加的等级与到期时刻，
     * 清理时只有「等级一致、剩余时长不超过记录值」才移除 —— 别人叠加的更强 / 更久的缓慢原样保留。
     */
    private record EngineMark(int amplifier, long expireAt) {
    }

    private static final Map<UUID, EngineMark> ENGINE_MARKS = new ConcurrentHashMap<>();
    private static final Set<UUID> HANDLED_KING_DEATHS = ConcurrentHashMap.newKeySet();
    /** 本局 King UUID；即使死亡后角色查询失效，也能兜底掉落。 */
    private static final Set<UUID> KING_UUIDS = ConcurrentHashMap.newKeySet();

    public static void register(RoleExtensionRegistrar registrar) {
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
                        // 警长阵营：从 Vigilante 池刷新。
                        .vigilanteTeam()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000)
                        // 与其余附属包角色完全一致：无人数门槛、无地图白名单。
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canPickUpRevolver()
                        // 不占警长栏位：上游 getAllRoles 统计 <=0 的已抽警长后额外补抽，
                        // 因此有 King 的对局警长总数 = 杀手数 + 1。
                        .occupiedRoleCount(0)
                        .build())
                .book(RoleBookContent.of(RoleBookPage.of(
                        Component.translatable("book.fengliang.king.title"),
                        Component.translatable("book.fengliang.king.body"))))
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

        kingRole = RoleRuntimeFix.track(registrar.add(definition));

        registrar.hooks(KING_KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        KING_UUIDS.add(player.getUUID());
                        giveFakeGun(player);
                        HANDLED_KING_DEATHS.remove(player.getUUID());
                    }

                    @Override
                    public void onLost(ServerPlayer player, RoleHookContext ctx) {
                        removeEngineEffects(player.getServer());
                    }

                    @Override
                    public void onGameEnd(ServerLevel level, RoleHookContext ctx) {
                        ENGINE_MARKS.clear();
                        HANDLED_KING_DEATHS.clear();
                        KING_UUIDS.clear();
                        SCHEDULED_TASKS.clear();
                    }
                })
                .combat(new RoleCombatHooks() {
                    @Override
                    public void onDeath(ServerPlayer victim, ResourceLocation deathReason, RoleHookContext ctx) {
                        handleKingDeath(victim, ctx.server());
                    }
                })
                .build());

        // 其他玩家死亡：检查 8 格内的 King。
        // King 自己的死亡由 onDeath 处理；这里再兜底一次，靠 HANDLED_KING_DEATHS 去重。
        OnPlayerDeath.EVENT.register((victim, deathReason) -> {
            if (!(victim instanceof ServerPlayer serverVictim)) {
                return;
            }
            // 死亡后玩家已被切到旁观者，isKing 可能查不到；用本局 UUID 兜底。
            if (isKing(serverVictim) || KING_UUIDS.contains(serverVictim.getUUID())) {
                handleKingDeath(serverVictim, serverVictim.getServer());
            } else {
                handleOtherDeath(serverVictim);
            }
        });

        // 最后兜底：某些死亡流程不一定触发 OnPlayerDeath；UUID 仍在即可处理。
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer player && KING_UUIDS.contains(player.getUUID())) {
                handleKingDeath(player, player.getServer());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(KingProvider::runScheduledTasks);

        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
                ServerPlayer player = handler.getPlayer();
                if (player != null && isKing(player)) {
                    removeEngineEffects(server);
                }
            });
        }
    }

    private static void handleOtherDeath(ServerPlayer victim) {
        MinecraftServer server = victim.getServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer king : server.getPlayerList().getPlayers()) {
            if (!isKing(king)) {
                continue;
            }
            if (!isAdventure(king) || !isGameRunning(king)) {
                continue;
            }
            if (king.level() != victim.level()) {
                continue;
            }
            if (king.distanceToSqr(victim) > ENGINE_RADIUS_SQR) {
                continue;
            }
            triggerEngine(server, king);
        }
    }

    private static void triggerEngine(MinecraftServer server, ServerPlayer king) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(king.level());
        if (game == null) {
            return;
        }

        // 音效：0~7 秒各播放 1 次，共 8 次。
        playEngineSound(server);
        for (int i = 1; i < 8; i++) {
            int delay = i * 20;
            schedule(server, delay, () -> playEngineSound(server));
        }

        // 第一阶段：全场缓慢 III 3 秒；包含 King 自己。
        List<UUID> affected = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isAdventure(player)) {
                continue;
            }
            // 只影响本局参与者，不影响大厅/观战玩家。
            if (!game.getRoles().containsKey(player.getUUID())) {
                continue;
            }
            MobEffectInstance effect = new MobEffectInstance(
                    MobEffects.MOVEMENT_SLOWDOWN, ENGINE_TICKS, ENGINE_AMPLIFIER, false, false, true);
            if (player.addEffect(effect)) {
                affected.add(player.getUUID());
                ENGINE_MARKS.put(player.getUUID(), new EngineMark(
                        ENGINE_AMPLIFIER, player.level().getGameTime() + ENGINE_TICKS));
                player.displayClientMessage(Component.translatable("message.fengliang.king.engine"), true);
            }
        }

        // 第二阶段：3 秒后对同一批玩家追加缓慢 I 7 秒。
        if (!affected.isEmpty()) {
            UUID kingId = king.getUUID();
            schedule(server, ENGINE_TICKS, () -> applySecondSlow(server, kingId, affected));
        }
    }

    private static void playEngineSound(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.NEUTRAL, 8.0F, 1.0F);
        }
    }

    private static void applySecondSlow(MinecraftServer server, UUID kingId, List<UUID> targets) {
        ServerPlayer king = server.getPlayerList().getPlayer(kingId);
        if (king == null || !isKing(king) || !isGameRunning(king)) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(king.level());
        if (game == null) {
            return;
        }

        for (UUID id : targets) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !isAdventure(player) || !game.getRoles().containsKey(id)) {
                continue;
            }
            MobEffectInstance effect = new MobEffectInstance(
                    MobEffects.MOVEMENT_SLOWDOWN, SECOND_TICKS, 0, false, false, true);
            if (player.addEffect(effect)) {
                ENGINE_MARKS.put(id, new EngineMark(
                        SECOND_AMPLIFIER, player.level().getGameTime() + SECOND_TICKS));
            }
        }
    }

    private static void schedule(MinecraftServer server, int delayTicks, Runnable action) {
        long executeAt = server.overworld().getGameTime() + delayTicks;
        synchronized (SCHEDULED_TASKS) {
            SCHEDULED_TASKS.add(new ScheduledTask(executeAt, action));
        }
    }

    private static void runScheduledTasks(MinecraftServer server) {
        // 任务为空时立即返回，避免每 tick 加锁和分配 ArrayList；
        // 有任务时也只每 2 tick 检查一次（延迟都是整秒，精度足够）。
        if (server.getTickCount() % 2 != 0 || SCHEDULED_TASKS.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        List<Runnable> due = new ArrayList<>();
        synchronized (SCHEDULED_TASKS) {
            Iterator<ScheduledTask> iterator = SCHEDULED_TASKS.iterator();
            while (iterator.hasNext()) {
                ScheduledTask task = iterator.next();
                if (task.executeAt() <= now) {
                    due.add(task.action());
                    iterator.remove();
                }
            }
        }
        for (Runnable action : due) {
            action.run();
        }
    }

    private static void handleKingDeath(ServerPlayer king, MinecraftServer server) {
        if (!HANDLED_KING_DEATHS.add(king.getUUID())) {
            return;
        }
        MinecraftServer actualServer = server != null ? server : king.getServer();
        removeEngineEffects(actualServer);

        // 本局 UUID 仍在就掉落；onGameEnd 会清空 UUID，因此结束后死亡不掉。
        if (actualServer != null) {
            dropFakeGun(king);
        }
        KING_UUIDS.remove(king.getUUID());
    }

    /** 直接生成 ItemEntity，避免玩家已切旁观者/背包清空导致 drop 不生效。 */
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

    /**
     * 提前结束帝王引擎的减速（King 死亡 / 失去角色 / 断线）。
     *
     * <p>2026-12-02 用户口径：<b>只清「关于 King 的」那一层缓慢</b>。Minecraft 的效果没有来源标记，
     * 所以这里按 {@link EngineMark} 做特征匹配：
     * <ul>
     *   <li>等级必须等于引擎施加时记录的等级 —— 别人叠加了更强（等级更高）的缓慢时不动；</li>
     *   <li>剩余时长不得超过记录值（引擎效果只随时间递减，允许 1 tick 误差）—— 别人叠加了更久的缓慢时不动。</li>
     * </ul>
     * 两条都满足才 {@code removeEffect}，其余情况一律保留。
     *
     * <p>2026-12-03：第一阶段 mark 只记 {@link #ENGINE_TICKS}（3 秒，即实际施加的时长），
     * 不再记 3+7 秒。此前记 10 秒会让「剩余时长」的容差窗口放到 200 tick，
     * 别人在同一时刻施加的 9 秒缓慢会被误判成引擎效果清掉。第二阶段
     * {@link #applySecondSlow} 会用 7 秒的 mark 覆盖同一条目。
     */
    private static void removeEngineEffects(MinecraftServer server) {
        if (server == null) {
            ENGINE_MARKS.clear();
            return;
        }
        for (Map.Entry<UUID, EngineMark> entry : ENGINE_MARKS.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            EngineMark mark = entry.getValue();
            MobEffectInstance current = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (current == null || current.getAmplifier() != mark.amplifier()) {
                continue;
            }
            long now = player.level().getGameTime();
            if (now > mark.expireAt()) {
                // 引擎效果已自然过期，此刻身上若还有缓慢，必然是别的来源。
                continue;
            }
            int expected = (int) Math.max(0L, mark.expireAt() - now);
            if (current.getDuration() > expected + 1) {
                continue;
            }
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        ENGINE_MARKS.clear();
    }

    private static void giveFakeGun(ServerPlayer player) {
        Item fakeGun = fakeGunItem();
        if (fakeGun == Items.AIR) {
            return;
        }
        ItemStack stack = new ItemStack(fakeGun);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.containerMenu.broadcastChanges();
    }

    public static boolean isKing(Player player) {
        if (kingRole == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRole(player, kingRole);
    }

    private static boolean isAdventure(ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE;
    }

    private static boolean isGameRunning(Player player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRunning();
    }

    private static Item fakeGunItem() {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MOD_ID, "fake_revolver"));
    }
}
