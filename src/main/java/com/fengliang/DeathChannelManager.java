package com.fengliang;

import com.fengliang.network.ToggleDeathChannelPayload;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import io.wifi.starrailexpress.api.role.RoleVoiceService;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * “额外简单语音设置”：让死亡/旁观玩家可以退出死亡语音频道，并在本局内不再被自动拉回。
 */
public final class DeathChannelManager {

    /** 旁观者快照刷新间隔（tick）：每 1 秒一次。 */
    private static final int SPECTATOR_REFRESH_INTERVAL_TICKS = 20;
    /** 切换死亡频道的最小发包间隔（tick）：0.5 秒防刷包。 */
    private static final int TOGGLE_COOLDOWN_TICKS = 10;

    private static final Set<UUID> OPT_OUT = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> LAST_TOGGLE_TICK = new ConcurrentHashMap<>();

    /** 语音事件在 SVC 语音线程读取；用不可变快照避免跨线程读取 ServerPlayer 状态。 */
    private static volatile Set<UUID> SPECTATORS = Set.of();
    private DeathChannelManager() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(
                ToggleDeathChannelPayload.ID, ToggleDeathChannelPayload.CODEC);

        // 同时支持独立服务端与单人/局域网集成服务端。
        ServerPlayNetworking.registerGlobalReceiver(
                ToggleDeathChannelPayload.ID,
                (payload, context) -> toggle(context.player()));

        OnGameStarted.EVENT.register(level -> {
            OPT_OUT.clear();
            LAST_TOGGLE_TICK.clear();
            refreshSpectators(level.getServer());
        });
        OnGameEnd.EVENT.register((level, game) -> {
            OPT_OUT.clear();
            LAST_TOGGLE_TICK.clear();
            SPECTATORS = Set.of();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            OPT_OUT.remove(id);
            LAST_TOGGLE_TICK.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            OPT_OUT.clear();
            LAST_TOGGLE_TICK.clear();
            SPECTATORS = Set.of();
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % SPECTATOR_REFRESH_INTERVAL_TICKS != 0) {
                return;
            }
            refreshSpectators(server);
            enforceOptOutChannel();
        });
    }

    private static void enforceOptOutChannel() {
        OPT_OUT.forEach(RoleVoiceService::leaveSpectators);
    }

    private static void refreshSpectators(MinecraftServer server) {
        if (server == null) {
            return;
        }
        Set<UUID> spectators = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) {
                spectators.add(player.getUUID());
            }
        }
        SPECTATORS = Set.copyOf(spectators);
    }

    public static boolean isOptedOut(UUID playerId) {
        return OPT_OUT.contains(playerId);
    }

    public static boolean isSpectator(UUID playerId) {
        return SPECTATORS.contains(playerId);
    }

    private static void toggle(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server != null) {
            int now = server.getTickCount();
            Integer last = LAST_TOGGLE_TICK.get(player.getUUID());
            if (last != null && now >= last && now - last < TOGGLE_COOLDOWN_TICKS) {
                return;
            }
            LAST_TOGGLE_TICK.put(player.getUUID(), now);
        }

        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null || !game.isRunning() || !GameUtils.isPlayerSpectator(player)) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.death_channel.spectator_only"), true);
            return;
        }

        UUID id = player.getUUID();
        if (OPT_OUT.remove(id)) {
            RoleVoiceService.joinSpectators(id);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.death_channel.joined"), true);
        } else {
            OPT_OUT.add(id);
            RoleVoiceService.leaveSpectators(id);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.death_channel.left"), true);
        }
        refreshSpectators(server);
    }
}
