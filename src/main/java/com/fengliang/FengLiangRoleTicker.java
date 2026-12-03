package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameTrueStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.harpymodloader.events.ModdedRoleAssigned;
import org.agmas.harpymodloader.events.ResetPlayerEvent;

/**
 * 表演者 / 胆小鬼的统一服务端 tick 与生命周期收口。
 *
 * <p>参考源码用 {@code ClientTickingComponent} / {@code ServerTickingComponent} 自动驱动；
 * 本工程的两个组件是纯 {@code AutoSyncedComponent}，因此由一个
 * {@code END_SERVER_TICK} 统一驱动，避免给每个玩家组件再挂一遍 tick 回调。
 */
public final class FengLiangRoleTicker {

    private FengLiangRoleTicker() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FengLiangRoleTicker::onServerTick);

        ModdedRoleAssigned.EVENT.register((player, role) -> onRoleAssigned(player, role));
        ResetPlayerEvent.EVENT.register(FengLiangRoleTicker::onPlayerReset);

        OnGameTrueStarted.EVENT.register(level -> {
            PerformerPlaybackManager.cleanupAll();
            PerformerProvider.clearDebounce();
        });
        OnGameEnd.EVENT.register((level, game) -> {
            PerformerPlaybackManager.cleanupAll();
            PerformerProvider.clearDebounce();
            MinecraftServer server = level.getServer();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                resetAll(player);
            }
        });
    }

    private static void onServerTick(MinecraftServer server) {
        // 播放推进先跑：自然结束会先把组件阶段收束，再让各组件读到的状态一致。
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
        // 每 0.5 秒给所有在线玩家下发一次表演者状态（含非表演者，用于及时清除客户端状态）。
        // 取代原先每秒一次的 actionbar 单行状态，客户端改为屏幕下方三行 HUD。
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
            // 旱冰运动员：清残留冲刺状态，并按 15% 概率附带「轻灵」。
            RollerSkaterProvider.onRoleAssigned(player);
        }
    }

    private static void onPlayerReset(Player player) {
        resetAll(player);
    }

    private static void resetAll(Player player) {
        PerformerProvider.resetPlayer(player);
        CowardProvider.resetPlayer(player);
    }
}
