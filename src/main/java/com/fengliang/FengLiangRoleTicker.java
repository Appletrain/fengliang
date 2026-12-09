package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameTrueStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.harpymodloader.events.ModdedRoleAssigned;
import org.agmas.harpymodloader.events.ResetPlayerEvent;

/**
 * 表演者 / 胆小鬼 / 镇静试剂的统一服务端 tick 与生命周期收口。
 */
public final class FengLiangRoleTicker {

    private FengLiangRoleTicker() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FengLiangRoleTicker::onServerTick);

        ModdedRoleAssigned.EVENT.register(FengLiangRoleTicker::onRoleAssigned);
        ResetPlayerEvent.EVENT.register(FengLiangRoleTicker::onPlayerReset);

        OnGameTrueStarted.EVENT.register(level -> {
            PerformerPlaybackManager.cleanupAll();
            PerformerProvider.clearDebounce();
            PerformerStatusSync.clearAll(level.getServer());
        });
        OnGameEnd.EVENT.register((level, game) -> {
            PerformerPlaybackManager.cleanupAll();
            PerformerProvider.clearDebounce();
            PerformerStatusSync.clearAll(level.getServer());
            MinecraftServer server = level.getServer();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                resetAll(player);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            PerformerPlaybackManager.cleanupAll();
            PerformerProvider.clearDebounce();
            PerformerStatusSync.clearAll();
        });
    }

    private static void onServerTick(MinecraftServer server) {
        PerformerPlaybackManager.tickServer(server);

        int tick = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PerformerPlayerComponent performer = FengLiangComponents.PERFORMER.getNullable(player);
            if (performer != null) {
                performer.tick(player);
            }
            CowardPlayerComponent coward = FengLiangComponents.COWARD.getNullable(player);
            if (coward != null) {
                coward.tick(player);
            }
            SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(player);
            if (sedative != null) {
                sedative.tick(player);
            }
        }
        if (tick % 10 == 0) {
            PerformerStatusSync.broadcast(server);
        }
    }

    private static void onRoleAssigned(ServerPlayer player, SRERole role) {
        if (PerformerProvider.isAssigned(role)) {
            PerformerProvider.onRoleAssigned(player);
        } else if (CowardProvider.isAssigned(role)) {
            CowardProvider.onRoleAssigned(player);
        } else if (RollerSkaterProvider.isAssigned(role)) {
            RollerSkaterProvider.onRoleAssigned(player);
        }
    }

    private static void onPlayerReset(Player player) {
        resetAll(player);
    }

    private static void resetAll(Player player) {
        PerformerProvider.resetPlayer(player);
        CowardProvider.resetPlayer(player);
        SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(player);
        if (sedative != null) {
            sedative.reset();
        }
    }
}
