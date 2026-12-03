package com.fengliang;

import com.fengliang.network.MushroomPlantCountS2CPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「谁种下了哪些蘑菇」的服务端权威计数。
 *
 * <p>用户 2026-12-02 口径：<b>按人分开计数、各 3 株</b> —— 每个养菇人名下
 * 孢子种下的成长蘑菇最多 3 株、孢子菇地雷最多 3 朵，两者互不占名额；
 * 右下角 HUD 分两行显示 {@code x/3}。
 *
 * <p>为什么不在客户端数实体：{@link GrowingMushroomEntity} 与 {@link SporeBombEntity}
 * 都是自定义实体，客户端只认识「追踪范围内」的那些，远处的会漏数；
 * 而且客户端根本看不到别人种在别处的蘑菇。所以计数只在服务端做，
 * 变化时通过 {@link MushroomPlantCountS2CPayload} 推给本人。
 *
 * <p>登记 / 注销时机：
 * <ul>
 *   <li>种下：{@link MushroomPlanting#plant} 里登记；</li>
 *   <li>采完消失 / 被左键打掉 / 地雷自爆：实体 {@code remove()} 里注销；</li>
 *   <li>整局结束：{@link #clearAll()}。</li>
 * </ul>
 * 区块卸载不会走 {@code remove()}，所以蘑菇所在区块被卸载不会把名额「退」回来。
 */
public final class MushroomPlantTracker {

    /** 两种独立的种植类别。 */
    public enum Category {
        /** 孢子种下的成长蘑菇（三阶段、可采 3 次）。 */
        SPORE(MushroomConstants.MAX_SPORE_PLANTS),
        /** 孢子菇埋下的棕蘑菇地雷（靠近自动爆）。 */
        BOMB(MushroomConstants.MAX_BOMB_PLANTS);

        private final int limit;

        Category(int limit) {
            this.limit = limit;
        }

        public int limit() {
            return this.limit;
        }
    }

    // 2026-12-03：HashMap/LinkedHashSet → ConcurrentHashMap/newKeySet。
    // 这里只用到 add / remove / size，不依赖插入顺序；换并发容器是为了避免
    // 「网络包线程读、服务器主线程写」时出现 ConcurrentModificationException / 读到半更新状态。
    private static final Map<UUID, Set<UUID>> SPORE_PLANTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<UUID>> BOMB_PLANTS = new ConcurrentHashMap<>();

    private MushroomPlantTracker() {
    }

    private static Map<UUID, Set<UUID>> map(Category category) {
        return category == Category.SPORE ? SPORE_PLANTS : BOMB_PLANTS;
    }

    /** 只在写入路径创建的桶；读路径一律用 {@link #existing}，避免查询也造出空桶。 */
    private static Set<UUID> bucket(UUID planter, Category category) {
        return map(category).computeIfAbsent(planter, key -> ConcurrentHashMap.newKeySet());
    }

    /** 只读获取，不存在返回 null，不产生任何写入副作用。 */
    private static Set<UUID> existing(UUID planter, Category category) {
        return map(category).get(planter);
    }

    /** 还能不能再种一株：未达上限才放行，达到上限时调用方应提示且不消耗物品。 */
    public static boolean canPlant(Player planter, Category category) {
        if (planter == null) {
            return false;
        }
        Set<UUID> plants = existing(planter.getUUID(), category);
        return plants == null ? true : plants.size() < category.limit();
    }

    public static void register(Player planter, UUID plantId, Category category) {
        if (planter == null || plantId == null) {
            return;
        }
        bucket(planter.getUUID(), category).add(plantId);
    }

    public static void unregister(UUID planter, UUID plantId, Category category) {
        if (planter == null || plantId == null) {
            return;
        }
        Map<UUID, Set<UUID>> map = map(category);
        Set<UUID> plants = existing(planter, category);
        if (plants == null || !plants.remove(plantId)) {
            return;
        }
        // 名额已清空就移除整个桶，避免只增不减的空条目长期滞留。
        if (plants.isEmpty()) {
            map.remove(planter, plants);
        }
    }

    public static int count(Player planter, Category category) {
        if (planter == null) {
            return 0;
        }
        Set<UUID> plants = existing(planter.getUUID(), category);
        return plants == null ? 0 : plants.size();
    }

    /** 整局开始 / 结束各清一次，避免上一局的残留名额带到下一局。 */
    public static void clearAll() {
        SPORE_PLANTS.clear();
        BOMB_PLANTS.clear();
    }

    /** 把本人当前的两项计数推给客户端（HUD 用）。 */
    public static void sync(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Set<UUID> spores = existing(player.getUUID(), Category.SPORE);
        Set<UUID> bombs = existing(player.getUUID(), Category.BOMB);
        ServerPlayNetworking.send(player, new MushroomPlantCountS2CPayload(
                spores == null ? 0 : spores.size(),
                bombs == null ? 0 : bombs.size()));
    }
}
