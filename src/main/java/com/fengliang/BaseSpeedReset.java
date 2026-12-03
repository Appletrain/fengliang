package com.fengliang;

import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 每局开始 / 结束时把所有在线玩家的基础移速复位为 0.1（1.21.1 玩家默认值）。
 *
 * <p>只有 {@code OnGameStarted} 与 {@code OnGameEnd} 两个事件回调，各执行一次；
 * 没有 tick 轮询，没有服务器启动 / 玩家加入 / 重连 / 换维度的补设，也没有任何定时守护。
 * 基础值会写入玩家 NBT 并自动同步客户端，属于持久属性，因此设一遍即可长期生效。
 * 速度 / 缓慢药水是 transient modifier，不受基础值影响。
 */
public final class BaseSpeedReset {

    /** 与 Player.createAttributes() 中 Attributes.MOVEMENT_SPEED 的默认值一致。 */
    private static final double BASE_MOVEMENT_SPEED = 0.1D;

    private BaseSpeedReset() {
    }

    public static void register() {
        OnGameStarted.EVENT.register(BaseSpeedReset::resetAll);
        OnGameEnd.EVENT.register((level, game) -> resetAll(level));
    }

    private static void resetAll(ServerLevel level) {
        if (level == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(BASE_MOVEMENT_SPEED);
            }
        }
    }
}
