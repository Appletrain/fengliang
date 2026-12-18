package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.rules.DropRules;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.agmas.noellesroles.role.ModRoles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 模组主入口：物品/实体/词条/网络与跨局生命周期收口。
 */
public final class FengLiangMod implements ModInitializer {

    public static final String MOD_ID = "fengliang";
    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang");
    private static final int SPAWN_ENABLE_CHANCE = 8000;

    @Override
    public void onInitialize() {
        ModItems.register();
        MushroomItems.register();
        MushroomPlanting.register();
        FengLiangEntities.register();
        PlatterEffects.register();
        RoleRules.register();
        IceCreamTracker.register();
        AlcoholismModifier.register();
        AmnesiaModifier.register();
        FengLiangSounds.register();
        YuaiModifier.register();
        DeathChannelManager.register();
        BetterDreamGearTracker.register();
        FengLiangNetwork.register();
        PerformerPlaybackManager.register();
        FengLiangRoleTicker.register();
        BaseSpeedReset.register();
        RoleRuntimeFix.registerEarly();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            boolean repaired = applySpawnFix();
            RoleRuntimeFix.apply();
            if (repaired) {
                saveSpawnConfig();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            TrayRoundState.advanceRound();
            MushroomPlantTracker.clearAll();
        });
        OnGameStarted.EVENT.register(level -> {
            TrayRoundState.advanceRound();
            RoleRuntimeFix.apply();
            MushroomPlantTracker.clearAll();
        });
        OnGameEnd.EVENT.register((level, game) -> {
            TrayRoundState.advanceRound();
            cleanupMushroomPlants(level);
            MushroomPlantTracker.clearAll();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (MushroomConstants.isMushroomGrower(player)) {
                    MushroomPlantTracker.sync(player);
                }
            }
        });
        DropRules.canDrop.add(FengLiangMod::canNunDropWreath);
    }

    private static void cleanupMushroomPlants(ServerLevel level) {
        List<Entity> doomed = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof GrowingMushroomEntity || entity instanceof SporeBombEntity) {
                doomed.add(entity);
            }
        }
        for (Entity entity : doomed) {
            entity.discard();
        }
    }

    /**
     * 为缺失或存在旧版非法字段（如 {@code maxEnabledPlayer == 0}）的 12 个角色条目补齐默认出生配置，
     * 同时保留服主在配置文件中主动调整过的有效概率、人数范围与地图白名单。
     *
     * @return 是否修改了任意配置条目（用于决定启动时是否落盘）
     */
    public static boolean applySpawnFix() {
        boolean changed = false;
        try {
            Class<?> configType = Class.forName("org.agmas.noellesroles.config.SpawnInfoConfig");
            Object config = configType.getMethod("instance").invoke(null);
            Object roleDetails = configType.getField("roleDetails").get(config);
            Object maps = roleDetails.getClass().getField("maps").get(roleDetails);
            if (maps instanceof Map<?, ?> entries) {
                changed |= initOrRepairConfigEntry(entries, NunProvider.NUN_ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, KingProvider.KING_ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, IceCreamLiProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, CottonAdminProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, SilentHunterProvider.ID, 4000, 1);
                changed |= initOrRepairConfigEntry(entries, BetterDreamProvider.ID,
                        ModRoles.DREAM.defaultEnableChance,
                        Math.max(1, ModRoles.DREAM.defaultMaxCount));
                changed |= initOrRepairConfigEntry(entries, CottonCarrierProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, PerformerProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, CowardProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                changed |= initOrRepairConfigEntry(entries, CleanerProvider.ID, 4000, 1);
                changed |= initOrRepairConfigEntry(entries, RollerSkaterProvider.ID, 6000, 1);
                changed |= initOrRepairConfigEntry(entries, MushroomConstants.ROLE_ID, 6000, 1);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // 上游 SpawnInfoConfig 结构变更时必须能看见，否则角色刷新会静默失效。
            LOGGER.warn("SpawnInfoConfig unavailable, spawn config left untouched: {}", e.toString());
        }
        return changed;
    }

    @SuppressWarnings("unchecked")
    private static boolean initOrRepairConfigEntry(
            Map<?, ?> entries,
            ResourceLocation id,
            int defaultChance,
            int defaultMaxSpawn) {
        try {
            Object info = entries.get(id);
            if (info == null) {
                Class<?> type = Class.forName("org.agmas.noellesroles.config.SpawnInfoConfig$SpawnInfo");
                info = type.getConstructor().newInstance();
                type.getField("maxSpawn").setInt(info, defaultMaxSpawn);
                type.getField("enableChance").setInt(info, defaultChance);
                type.getField("minEnabledPlayer").setInt(info, -1);
                type.getField("maxEnabledPlayer").setInt(info, -1);
                Object whitelist = type.getField("map").get(info);
                if (whitelist instanceof Collection<?> list) {
                    list.clear();
                }
                ((Map<Object, Object>) entries).put(id, info);
                return true;
            }
            // 仅修复非法边界值（旧版残留 maxEnabledPlayer==0 会导致整局无法刷新），不覆盖服主合法定制。
            Class<?> type = info.getClass();
            boolean repaired = false;
            int maxEnabled = type.getField("maxEnabledPlayer").getInt(info);
            if (maxEnabled == 0) {
                type.getField("maxEnabledPlayer").setInt(info, -1);
                repaired = true;
            }
            int minEnabled = type.getField("minEnabledPlayer").getInt(info);
            if (minEnabled == 0) {
                type.getField("minEnabledPlayer").setInt(info, -1);
                repaired = true;
            }
            return repaired;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOGGER.debug("Failed to inspect SpawnInfoConfig entry {}: {}", id, e.getMessage());
            return false;
        }
    }

    private static void saveSpawnConfig() {
        try {
            Class<?> configType = Class.forName("org.agmas.noellesroles.config.SpawnInfoConfig");
            Object handler = configType.getField("HANDLER").get(null);
            handler.getClass().getMethod("save").invoke(handler);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOGGER.warn("SpawnInfoConfig repair succeeded in memory but save failed: {}", e.toString());
        }
    }

    private static boolean canNunDropWreath(Player player) {
        Item wreath = NunProvider.wreathItem();
        if (wreath == Items.AIR) {
            return false;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.is(wreath)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && NunProvider.NUN_ID.equals(role.getIdentifier());
    }
}
