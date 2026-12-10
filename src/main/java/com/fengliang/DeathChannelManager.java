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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * “额外简单语音设置”：让死亡/旁观玩家可以退出死亡语音频道，并在本局内不再被自动拉回。
 */
public final class DeathChannelManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-voice");
    /** 旁观者快照刷新间隔（tick）：每 1 秒一次。 */
    private static final int SPECTATOR_REFRESH_INTERVAL_TICKS = 20;
    /** 切换死亡频道的最小发包间隔（tick）：0.5 秒防刷包。 */
    private static final int TOGGLE_COOLDOWN_TICKS = 10;

    private static final Set<UUID> OPT_OUT = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> LAST_TOGGLE_TICK = new ConcurrentHashMap<>();

    /** 语音事件在 SVC 语音线程读取；用不可变快照避免跨线程读取 ServerPlayer 状态。 */
    private static volatile Set<UUID> SPECTATORS = Set.of();
    /** 反射桥，懒加载；停服时重置，避免单人/局域网重进世界持有失效 API。 */
    private static volatile VoiceBridge BRIDGE;
    /** 桥接解析失败只告警一次，避免每秒重试刷满日志。 */
    private static volatile boolean BRIDGE_WARNED;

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
            BRIDGE = null;
            BRIDGE_WARNED = false;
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
        if (OPT_OUT.isEmpty()) {
            return;
        }
        VoiceBridge bridge = BRIDGE;
        if (bridge == null) {
            bridge = VoiceBridge.tryCreate();
            if (bridge == null) {
                return;
            }
            BRIDGE = bridge;
        }
        bridge.kickOutOfDeathGroup(OPT_OUT);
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
            invokeTrainVoice("addPlayer", id);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.death_channel.joined"), true);
        } else {
            OPT_OUT.add(id);
            invokeTrainVoice("resetPlayer", id);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.death_channel.left"), true);
        }
        refreshSpectators(server);
    }

    private static void invokeTrainVoice(String method, UUID playerId) {
        try {
            Class<?> type = Class.forName("io.wifi.starrailexpress.compat.TrainVoicePlugin");
            type.getMethod(method, UUID.class).invoke(null, playerId);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOGGER.debug("TrainVoicePlugin.{} unavailable for {}: {}", method, playerId, e.getMessage());
        }
    }

    private static final class VoiceBridge {

        private final Method getConnectionOf;
        private final Method getGroup;
        private final Method getGroupId;
        private final Method resetPlayer;
        private final Object serverApi;
        private final UUID deathGroupId;

        private volatile boolean broken;

        private VoiceBridge(Method getConnectionOf, Method getGroup, Method getGroupId,
                Method resetPlayer, Object serverApi, UUID deathGroupId) {
            this.getConnectionOf = getConnectionOf;
            this.getGroup = getGroup;
            this.getGroupId = getGroupId;
            this.resetPlayer = resetPlayer;
            this.serverApi = serverApi;
            this.deathGroupId = deathGroupId;
        }

        static VoiceBridge tryCreate() {
            try {
                Class<?> plugin = Class.forName("io.wifi.starrailexpress.compat.TrainVoicePlugin");
                Object api = plugin.getField("SERVER_API").get(null);
                Object group = plugin.getField("GROUP").get(null);
                if (api == null || group == null) {
                    return null;
                }
                Class<?> serverApiType = Class.forName("de.maxhenkel.voicechat.api.VoicechatServerApi");
                Class<?> connectionType = Class.forName("de.maxhenkel.voicechat.api.VoicechatConnection");
                Class<?> groupType = Class.forName("de.maxhenkel.voicechat.api.Group");
                UUID groupId = (UUID) groupType.getMethod("getId").invoke(group);
                if (groupId == null) {
                    return null;
                }
                return new VoiceBridge(
                        serverApiType.getMethod("getConnectionOf", UUID.class),
                        connectionType.getMethod("getGroup"),
                        groupType.getMethod("getId"),
                        plugin.getMethod("resetPlayer", UUID.class),
                        api,
                        groupId);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                if (!BRIDGE_WARNED) {
                    BRIDGE_WARNED = true;
                    LOGGER.warn("Simple Voice Chat / TrainVoicePlugin unavailable, "
                            + "death-channel opt-out disabled: {}", e.toString());
                } else {
                    LOGGER.debug("Simple Voice Chat bridge still unavailable: {}", e.getMessage());
                }
                return null;
            }
        }

        void kickOutOfDeathGroup(Set<UUID> optedOut) {
            if (broken) {
                return;
            }
            try {
                for (UUID id : optedOut) {
                    try {
                        Object connection = getConnectionOf.invoke(serverApi, id);
                        if (connection == null) {
                            continue;
                        }
                        Object group = getGroup.invoke(connection);
                        if (group == null) {
                            continue;
                        }
                        Object groupId = getGroupId.invoke(group);
                        if (deathGroupId.equals(groupId)) {
                            resetPlayer.invoke(null, id);
                        }
                    } catch (InvocationTargetException e) {
                        LOGGER.debug("Skipped voice group check for {}: {}", id, e.getMessage());
                    }
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOGGER.warn("Disabling death channel voice bridge due to reflection error", e);
                broken = true;
            }
        }
    }
}
