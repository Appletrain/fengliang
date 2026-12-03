package com.fengliang;

import com.fengliang.network.ToggleDeathChannelPayload;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * “额外简单语音设置”：让死亡/旁观玩家可以退出死亡语音频道，并在本局内不再被自动拉回。
 *
 * <p>死亡频道由 SRE 的 TrainVoicePlugin 管理；客户端会每 30 秒尝试重新加入，
 * 因此除了立即退出外，还必须在服务端拦截 TrainVoicePlugin.addPlayer。
 */
public final class DeathChannelManager {

    /** 旁观者快照刷新间隔（tick）：每 1 秒一次，不再每 tick 全服遍历。 */
    private static final int SPECTATOR_REFRESH_INTERVAL_TICKS = 20;

    private static final Set<UUID> OPT_OUT = ConcurrentHashMap.newKeySet();

    /**
     * 语音事件在 SVC 语音线程读取；用不可变快照避免跨线程读取 ServerPlayer 状态。
     */
    private static volatile Set<UUID> SPECTATORS = Set.of();

    /** 反射桥，懒加载；为 null 表示还没解析成功（SVC 未就绪）。 */
    private static volatile VoiceBridge BRIDGE;

    private DeathChannelManager() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(
                ToggleDeathChannelPayload.ID, ToggleDeathChannelPayload.CODEC);

        // 无条件注册（用户 2026-12-03 口径）：EnvType.SERVER 只对专用服务器为真，
        // 单人 / 对局域网开放的集成服务器判定是 CLIENT —— 之前用环境判断包住，
        // 单人环境里根本没有接收器，按键发包后被直接丢弃。
        ServerPlayNetworking.registerGlobalReceiver(
                ToggleDeathChannelPayload.ID,
                (payload, context) -> toggle(context.player()));

        OnGameStarted.EVENT.register(level -> {
            OPT_OUT.clear();
            refreshSpectators(level.getServer());
        });
        OnGameEnd.EVENT.register((level, game) -> {
            OPT_OUT.clear();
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

    /**
     * 自愈：只要 opt-out 玩家重新出现在 “Train Spectators” 组里，立刻再踢出去。
     *
     * <p>只拦截 {@code TrainVoicePlugin.addPlayer} 是不够的 —— SRE 自身、会议语音、
     * 复活选择等模块有多处直接调用 {@code VoicechatConnection.setGroup}，
     * 会绕过 mixin 把退出者静默拉回。这里按 1 秒一次的低频轮询兜底，
     * 只针对 id 等于死亡组 id 的组，其他组一律不干预。
     */
    private static void enforceOptOutChannel() {
        if (OPT_OUT.isEmpty()) {
            return;
        }
        VoiceBridge bridge = BRIDGE;
        if (bridge == null) {
            bridge = VoiceBridge.tryCreate();
            if (bridge == null) {
                // SVC 尚未就绪（SERVER_API / 死亡组还没建），下一轮再试。
                return;
            }
            BRIDGE = bridge;
        }
        bridge.kickOutOfDeathGroup(OPT_OUT);
    }

    /** 只在低频刷新或玩家主动切换时重建快照，避免每 tick 分配 HashSet。 */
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
        // 主动切换后立刻刷新快照，不等下一次低频轮询。
        refreshSpectators(player.getServer());
    }

    /**
     * 避免直接引用 SVC API：TrainVoicePlugin 所在类实现了 SVC 的 VoicechatPlugin，
     * 编译期直接调用会要求 SVC API 依赖。这里只反射调用两个静态方法。
     */
    private static void invokeTrainVoice(String method, UUID playerId) {
        try {
            Class<?> type = Class.forName("io.wifi.starrailexpress.compat.TrainVoicePlugin");
            type.getMethod(method, UUID.class).invoke(null, playerId);
        } catch (Throwable ignored) {
            // SVC 未安装或方法不可用时，仅保留本 mod 的“退出”状态。
        }
    }

    /**
     * SVC 语音 API 的反射桥：只做一件事 —— 判断某人是否在死亡组里，在就踢出去。
     *
     * <p>全程走接口 Method（{@code VoicechatServerApi} / {@code VoicechatConnection} / {@code Group}），
     * 因为 SVC 的实现类不是 public，对着实现类反射会被模块访问检查挡下。
     */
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

        /** SVC 未装 / 死亡组尚未建立时返回 null，调用方下一轮重试。 */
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
            } catch (Throwable ignored) {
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
                    } catch (InvocationTargetException ignored) {
                        // 单个玩家身上出问题（连接正在销毁等）只跳过这个人。
                    }
                }
            } catch (Throwable ignored) {
                // Method 本身不可用（反射链失效）就整段停用，不再产生开销。
                broken = true;
            }
        }
    }
}
