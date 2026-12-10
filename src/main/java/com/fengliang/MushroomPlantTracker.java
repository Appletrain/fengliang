package com.fengliang;

import com.fengliang.network.MushroomPlantCountS2CPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「谁种下了哪些蘑菇」的服务端权威计数（只读查询不分配空集合，销毁即刻推送计数）。
 */
public final class MushroomPlantTracker {

    public enum Category {
        SPORE(MushroomConstants.MAX_SPORE_PLANTS),
        BOMB(MushroomConstants.MAX_BOMB_PLANTS);

        private final int limit;

        Category(int limit) {
            this.limit = limit;
        }

        public int limit() {
            return this.limit;
        }
    }

    /**
     * 名额表：玩家 UUID → 其名下存活蘑菇实体 UUID。
     *
     * <p>用 {@link ConcurrentHashMap} 是因为实体的 {@code remove()}（含区块卸载、
     * 对局结束清场、停服）与断线/切图回调可能不总在同一线程；换成并发容器后，
     * 这些路径并发读写也不会产生结构性破坏。
     *
     * <p>**玩家断线时有意不清表**：场上蘑菇仍然存在，若断线即释放名额，
     * 玩家重连后就能凭「重新种一轮」突破每人 3 个的上限。真正的释放点是
     * {@code GrowingMushroomEntity#remove} / {@code SporeBombEntity#remove}，
     * 以及开局 / 对局结束 / 停服的 {@link #clearAll()}。
     */
    private static final Map<UUID, Set<UUID>> SPORE_PLANTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<UUID>> BOMB_PLANTS = new ConcurrentHashMap<>();

    private MushroomPlantTracker() {
    }

    private static Map<UUID, Set<UUID>> mapFor(Category category) {
        return category == Category.SPORE ? SPORE_PLANTS : BOMB_PLANTS;
    }

    private static int sizeOf(@Nullable UUID planter, Category category) {
        if (planter == null) {
            return 0;
        }
        Set<UUID> set = mapFor(category).get(planter);
        return set == null ? 0 : set.size();
    }

    public static boolean canPlant(Player planter, Category category) {
        return planter != null && sizeOf(planter.getUUID(), category) < category.limit();
    }

    public static void register(Player planter, UUID plantId, Category category) {
        if (planter == null || plantId == null) {
            return;
        }
        mapFor(category).computeIfAbsent(planter.getUUID(), key -> new LinkedHashSet<>()).add(plantId);
    }

    public static void unregister(@Nullable UUID planter, @Nullable UUID plantId, Category category) {
        if (planter == null || plantId == null) {
            return;
        }
        Map<UUID, Set<UUID>> map = mapFor(category);
        Set<UUID> set = map.get(planter);
        if (set == null) {
            return;
        }
        set.remove(plantId);
        if (set.isEmpty()) {
            map.remove(planter);
        }
    }

    public static void unregisterAndSync(@Nullable Level level, @Nullable UUID planter,
            @Nullable UUID plantId, Category category) {
        unregister(planter, plantId, category);
        if (planter != null && level instanceof ServerLevel serverLevel) {
            MinecraftServer server = serverLevel.getServer();
            ServerPlayer owner = server.getPlayerList().getPlayer(planter);
            if (owner != null && !owner.hasDisconnected()) {
                sync(owner);
            }
        }
    }

    public static int count(Player planter, Category category) {
        return planter == null ? 0 : sizeOf(planter.getUUID(), category);
    }

    public static void clearAll() {
        SPORE_PLANTS.clear();
        BOMB_PLANTS.clear();
    }

    public static void sync(@Nullable ServerPlayer player) {
        if (player == null || player.hasDisconnected()) {
            return;
        }
        ServerPlayNetworking.send(player, new MushroomPlantCountS2CPayload(
                sizeOf(player.getUUID(), Category.SPORE),
                sizeOf(player.getUUID(), Category.BOMB)));
    }
}
