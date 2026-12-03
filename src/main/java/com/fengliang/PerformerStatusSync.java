package com.fengliang;

import com.fengliang.network.PerformerStatusS2CPayload;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * 表演者状态栏与背包头像名单的服务端权威下发。
 *
 * <p>由 {@code FengLiangRoleTicker} 每 10 tick 给所有在线玩家发一次（含非表演者，
 * 这样角色结束时客户端能立刻把状态清掉）。服务端直接读 SRE 的冷却与组件阶段，
 * 不依赖 CCA 的 {@code AutoSyncedComponent} 同步包是否及时到达。
 */
public final class PerformerStatusSync {

    private PerformerStatusSync() {
    }

    public static void broadcast(MinecraftServer server) {
        List<String> names = new ArrayList<>();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (GameUtils.isPlayerAliveAndSurvival(other)) {
                names.add(other.getGameProfile().getName());
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player, names);
        }
    }

    public static void send(ServerPlayer player, List<String> names) {
        boolean performer = PerformerProvider.isActive(player);
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.getNullable(player);
        SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.getNullable(player);
        int cooldownSeconds = ability == null ? 0 : (ability.cooldown + 19) / 20;
        int recordSeconds = 0;
        int playbackSeconds = 0;
        boolean hasReady = false;
        String targetName = "";
        if (performer && component != null) {
            targetName = component.getSelectedTargetName();
            if (component.isRecording()) {
                recordSeconds = (component.stageTicksRemaining + 19) / 20;
            } else if (component.isPlaying()) {
                playbackSeconds = (component.stageTicksRemaining + 19) / 20;
            }
            hasReady = component.isReadyPlayback()
                    || PerformerPlaybackManager.hasCachedRecording(player)
                    || component.hasUnplayedFrames();
        }
        String data = PerformerStatusS2CPayload.encode(
                performer, targetName, cooldownSeconds, recordSeconds, playbackSeconds, hasReady, names);
        ServerPlayNetworking.send(player, new PerformerStatusS2CPayload(data));
    }
}
