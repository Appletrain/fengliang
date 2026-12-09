package com.fengliang;

import com.fengliang.network.PerformerStatusS2CPayload;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 表演者状态栏的服务端权威定向推送。
 *
 * <p>仅向当前为表演者的玩家发送个人状态，并在其失去表演者身份时补发一次空状态清理客户端 HUD；
 * 绝不向全服玩家广播存活名单，避免泄露谋杀悬疑模式下的核心隐藏信息。
 */
public final class PerformerStatusSync {

    /** 上一次曾下发过表演者状态的玩家集合，用于角色结束/换角时补发一次清空包。 */
    private static final Set<UUID> ACTIVE_RECEIVERS = ConcurrentHashMap.newKeySet();

    private PerformerStatusSync() {
    }

    public static void broadcast(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasDisconnected()) {
                ACTIVE_RECEIVERS.remove(player.getUUID());
                continue;
            }
            boolean performer = PerformerProvider.isActive(player);
            if (performer) {
                ACTIVE_RECEIVERS.add(player.getUUID());
                sendPerformerState(player);
            } else if (ACTIVE_RECEIVERS.remove(player.getUUID())) {
                ServerPlayNetworking.send(player, PerformerStatusS2CPayload.EMPTY);
            }
        }
    }

    private static void sendPerformerState(ServerPlayer player) {
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.getNullable(player);
        SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.getNullable(player);
        int cooldownSeconds = ability == null ? 0 : Math.max(0, (ability.cooldown + 19) / 20);
        int recordSeconds = 0;
        int playbackSeconds = 0;
        boolean hasReady = false;
        String targetName = "";
        if (component != null) {
            targetName = component.getSelectedTargetName();
            if (component.isRecording()) {
                recordSeconds = Math.max(0, (component.stageTicksRemaining + 19) / 20);
            } else if (component.isPlaying()) {
                playbackSeconds = Math.max(0, (component.stageTicksRemaining + 19) / 20);
            }
            hasReady = component.isReadyPlayback()
                    || PerformerPlaybackManager.hasCachedRecording(player)
                    || component.hasUnplayedFrames();
        }
        ServerPlayNetworking.send(player, new PerformerStatusS2CPayload(
                true, targetName, cooldownSeconds, recordSeconds, playbackSeconds, hasReady));
    }

    public static void clearPlayer(UUID uuid) {
        ACTIVE_RECEIVERS.remove(uuid);
    }

    /** 停服清理：仅清内存表。 */
    public static void clearAll() {
        ACTIVE_RECEIVERS.clear();
    }

    /** 对局结束/开局清理：先向所有在线原接收者下发 {@link PerformerStatusS2CPayload#EMPTY} 清除大厅残留 HUD。 */
    public static void clearAll(MinecraftServer server) {
        if (server != null) {
            for (UUID uuid : ACTIVE_RECEIVERS) {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null && !player.hasDisconnected()) {
                    ServerPlayNetworking.send(player, PerformerStatusS2CPayload.EMPTY);
                }
            }
        }
        ACTIVE_RECEIVERS.clear();
    }
}
