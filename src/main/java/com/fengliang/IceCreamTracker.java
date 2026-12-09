package com.fengliang;

import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 记录每名玩家本局吃冰淇淋的次数；每满 2 次，下一个普通任务强制为“上厕所”。
 */
public final class IceCreamTracker {

    private static final Map<UUID, Integer> EATEN = new ConcurrentHashMap<>();
    private static final Set<UUID> PENDING_TOILET = ConcurrentHashMap.newKeySet();

    private IceCreamTracker() {
    }

    public static void register() {
        OnGameStarted.EVENT.register(level -> clear());
        OnGameEnd.EVENT.register((level, game) -> clear());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            EATEN.remove(id);
            PENDING_TOILET.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clear());
    }

    public static void onEat(ServerPlayer player) {
        int count = EATEN.merge(player.getUUID(), 1, Integer::sum);
        if (count % 2 == 0) {
            PENDING_TOILET.add(player.getUUID());
        }
    }

    public static boolean hasPendingToilet(ServerPlayer player) {
        return PENDING_TOILET.contains(player.getUUID());
    }

    public static boolean consumeToilet(ServerPlayer player) {
        return PENDING_TOILET.remove(player.getUUID());
    }

    private static void clear() {
        EATEN.clear();
        PENDING_TOILET.clear();
    }
}
