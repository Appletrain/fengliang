package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.rules.DropRules;
import net.fabricmc.api.ModInitializer;
import org.agmas.noellesroles.role.ModRoles;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 词条注册入口。
 *
 * <p>角色仍由 {@link FengLiangProvider} 注册；词条走 SRE 原生 SREModifier 系统，
 * 因此单独放在 Fabric main 入口，不和 v2 角色 provider 混在一起。
 */
public final class FengLiangMod implements ModInitializer {

    /**
     * 七个附属角色的统一出生概率（8000/10000 = 80%）。
     *
     * <p>2026-11-17 用户确认：七个角色统一 80%；静默猎手保持 40%、更好的 Dream 保持
     * 「无条件进池（enableChance = -1）」不在此列，它们走各自的字面量 / 上游默认值。
     */
    private static final int SPAWN_ENABLE_CHANCE = 8000;

    /** 养菇人 HUD 计数重发的节流计数（每 20 tick 一次）。 */
    private static int mushroomHudTick;

    @Override
    public void onInitialize() {
        ModItems.register();
        // 养菇人的五件蘑菇物品（孢子 / 见手青 / 孢子菇 / 未知 / 毒）。
        MushroomItems.register();
        // 孢子 / 孢子菇的右键种植：正常模式走物品 useOn，冒险模式由这里在
        // interactBlock 的 HEAD 接住（用户 2026-12-02「冒险模式也要能种」）。
        MushroomPlanting.register();
        // 回放皮套的专属实体类型：必须早于任何一次皮套生成，故放在入口最先注册。
        FengLiangEntities.register();
        // 镇静试剂：只能对食物拼盘 / 饮料托盘右键下药，不能直接饮用。
        SedativePlacer.register();
        IceCreamTracker.register();
        AlcoholismModifier.register();
        AmnesiaModifier.register();
        // 词条「雨爱」：自带自定义音效（全场播放），触发判定走服务端 tick。
        FengLiangSounds.register();
        YuaiModifier.register();
        DeathChannelManager.register();
        BetterDreamGearTracker.register();
        // 表演者 / 胆小鬼的自建 C2S 包与统一服务端 tick 驱动。
        FengLiangNetwork.register();
        FengLiangRoleTicker.register();
        // 每局开始 / 结束各一次，把所有在线玩家的基础移速复位为 0.1；无 tick 轮询。
        BaseSpeedReset.register();
        // GameInitializeEvent 早于角色分配：在这里再兜一次，避免 OnGameStarted 太晚。
        RoleRuntimeFix.registerEarly();
        // 出生配置修正改为事件驱动，不再每 tick 轮询。
        // SpawnInfoConfig 可能保留旧版 maxEnabledPlayer=0，且每局初始化会用配置对象里的
        // SpawnInfo 覆盖角色运行时 spawnInfo，所以启动时把正确值写回配置并落盘，
        // 每局开始时再校正一次运行时值。
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            applySpawnFix();
            // v2 定义折叠后可能没落到运行时 SRERole：每局前强制写回阵营/占位数/全局池。
            RoleRuntimeFix.apply();
            saveSpawnConfig();
        });
        OnGameStarted.EVENT.register(level -> {
            applySpawnFix();
            RoleRuntimeFix.apply();
            // 上一局的名额登记清零（蘑菇实体本身在开局时已不存在，见 OnGameEnd 清理）。
            MushroomPlantTracker.clearAll();
        });
        // 养菇人：每局结束时清掉场上所有「养菇人蘑菇」——只清这两种自定义实体，
        // 不碰原版蘑菇方块、掉落物、尸体等任何其它东西（用户 2026-12-02）。
        OnGameEnd.EVENT.register((level, game) -> {
            cleanupMushroomPlants(level);
            MushroomPlantTracker.clearAll();
        });
        // 右下角 HUD 的计数兜底：每 20 tick 给在场的养菇人重发一次。
        // 种植 / 采完 / 打掉 / 地雷自爆时也会即时发，这里只防止丢包与中途换人。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++mushroomHudTick < 20) {
                return;
            }
            mushroomHudTick = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (MushroomConstants.isMushroomGrower(player)) {
                    MushroomPlantTracker.sync(player);
                }
            }
        });
        // 只放行“修女 + 主手花环”的丢弃；不把花环加进全局白名单。
        DropRules.canDrop.add(FengLiangMod::canNunDropWreath);
    }

    /**
     * 清掉场上所有「养菇人蘑菇」：成长中的蘑菇 + 孢子菇地雷。
     *
     * <p>用户 2026-12-02：每局结束时只清理这两种自定义实体，<b>不动</b>原版蘑菇方块、
     * 掉落物、尸体或任何其它实体。先收集再删 —— {@code discard()} 会改动实体表，
     * 边遍历边删会抛 {@code ConcurrentModificationException}。
     */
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
     * 把十个角色的出生参数写回配置对象，避免每局 applyRoleChanceFromConfig()
     * 用旧条目整体替换运行时 spawnInfo。
     *
     * <p>十个角色走完全相同的路径，不再对 King / 修女做单独修正 —— 这两者此前
     * 独有的 forceSpawnSettings() 与每局单独调用，正是它们与其他角色刷新行为
     * 不一致的来源。
     *
     * <p>SpawnInfoConfig.createDefaultRoleInfo() 只在配置首次创建时执行，可能早于
     * v2 角色注册，所以本附属包角色在配置文件里可能根本没有条目；缺条目就创建
     * 一份正确的。
     */
    public static void applySpawnFix() {
        // 反射访问 SpawnInfoConfig：项目编译期不依赖 Cloth Config API，
        // 直接调用 instance() 会因为返回类型链上的 ConfigData 缺类而编译失败。
        try {
            Class<?> configType = Class.forName("org.agmas.noellesroles.config.SpawnInfoConfig");
            Object config = configType.getMethod("instance").invoke(null);
            Object roleDetails = configType.getField("roleDetails").get(config);
            Object maps = roleDetails.getClass().getField("maps").get(roleDetails);
            if (maps instanceof Map<?, ?> entries) {
                fixConfigEntry(entries, NunProvider.NUN_ID, SPAWN_ENABLE_CHANCE, 1);
                fixConfigEntry(entries, KingProvider.KING_ID, SPAWN_ENABLE_CHANCE, 1);
                fixConfigEntry(entries, IceCreamLiProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                fixConfigEntry(entries, CottonAdminProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                fixConfigEntry(entries, SilentHunterProvider.ID, 4000, 1);
                fixConfigEntry(entries,
                        ResourceLocation.fromNamespaceAndPath(NunProvider.MOD_ID, "better_dream"),
                        ModRoles.DREAM.defaultEnableChance,
                        Math.max(1, ModRoles.DREAM.defaultMaxCount));
                fixConfigEntry(entries, CottonCarrierProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                fixConfigEntry(entries, PerformerProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                fixConfigEntry(entries, CowardProvider.ID, SPAWN_ENABLE_CHANCE, 1);
                // 清洁工：40%，同静默猎手。
                fixConfigEntry(entries, CleanerProvider.ID, 4000, 1);
                // 旱冰运动员：60%，最多 1 个。
                fixConfigEntry(entries, RollerSkaterProvider.ID, 6000, 1);
                // 养菇人：杀手中立，60%，最多 1 个。
                fixConfigEntry(entries, MushroomConstants.ROLE_ID, 6000, 1);
            }
        } catch (Throwable ignored) {
            // 配置尚未加载时只保留运行时修正，下一局开始时再试。
        }
    }

    /**
     * 统一把一个角色的配置条目写成与 v2 注册定义完全一致的干净值。
     *
     * <p>必须无条件写回，不能只修补「明显非法」的值：getRoundMaxCount() 里
     * enableChance 为 0 时属于合法值，但 random.nextInt(0, 10000) &gt; 0 几乎必然
     * 成立，角色会被整局判为 0。King / 修女是最早加入的角色，服务器配置里
     * 留有旧条目（0 概率、人数门槛、地图白名单），正是它们不刷新而较晚加入的
     * 冰淇莉能刷新的原因。
     */
    @SuppressWarnings("unchecked")
    private static void fixConfigEntry(Map<?, ?> entries, ResourceLocation id, int defaultChance, int maxSpawn) {
        try {
            Object info = entries.get(id);
            if (info == null) {
                Class<?> type = Class.forName("org.agmas.noellesroles.config.SpawnInfoConfig$SpawnInfo");
                info = type.getConstructor().newInstance();
                ((Map<Object, Object>) entries).put(id, info);
            }
            Class<?> type = info.getClass();
            type.getField("maxSpawn").setInt(info, maxSpawn);
            type.getField("enableChance").setInt(info, defaultChance);
            type.getField("minEnabledPlayer").setInt(info, -1);
            type.getField("maxEnabledPlayer").setInt(info, -1);
            Object whitelist = type.getField("map").get(info);
            if (whitelist instanceof Collection<?> list) {
                list.clear();
            }
        } catch (Throwable ignored) {
            // 配置结构变化时跳过，仍有运行时修正兜底。
        }
    }

    private static void saveSpawnConfig() {
        try {
            Class<?> configType = Class.forName("org.agmas.noellesroles.config.SpawnInfoConfig");
            Object handler = configType.getField("HANDLER").get(null);
            handler.getClass().getMethod("save").invoke(handler);
        } catch (Throwable ignored) {
            // 配置系统未就绪时跳过落盘；运行时修正仍然生效。
        }
    }

    private static boolean canNunDropWreath(Player player) {
        Item wreath = BuiltInRegistries.ITEM.get(NunProvider.WREATH_ID);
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
