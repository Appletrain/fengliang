package com.fengliang;

import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 托盘下药的回合隔离与全局互斥工具。
 *
 * <p>每次开局、结束与停服都会刷新 {@code roundToken}（随机 UUID）。
 * 托盘写入镇静试剂或蘑菇下药时附带当前令牌；服务端读取或序列化时若令牌不匹配，
 * 立即视作未下药并忽略写盘，O(1) 彻底消除已加载/未加载区块与重启后的跨局残留。
 */
public final class TrayRoundState {

    private static volatile String currentToken = UUID.randomUUID().toString();

    private TrayRoundState() {
    }

    public static String currentToken() {
        return currentToken;
    }

    public static void advanceRound() {
        currentToken = UUID.randomUUID().toString();
    }

    public static boolean isCurrentRound(@Nullable String token) {
        return token != null && token.equals(currentToken);
    }

    /**
     * 计算毒蘑菇中毒剩余 tick：若目标已真实中毒，则缩短剩余时间且绝不反向延长（即便不足 20 tick）。
     */
    public static int computePoisonTicks(int existingPoisonTicks, boolean existingFake, int defaultPoisonTicks) {
        if (existingPoisonTicks > 0 && !existingFake) {
            int halved = Math.max(20, Math.min(existingPoisonTicks, defaultPoisonTicks) / 2);
            return Math.min(existingPoisonTicks, halved);
        }
        return defaultPoisonTicks;
    }

    /** 检查托盘是否带有本模组当前有效下药（镇静试剂或未过期蘑菇），用于与上游药水双向互斥。 */
    public static boolean hasFengLiangLacing(PlateTrayBlockEntity tray, long gameTime) {
        if (tray == null) {
            return false;
        }
        if (tray instanceof SedativeTrayAccess sedative && sedative.fengliang$getSedativeBy() != null) {
            return true;
        }
        return tray instanceof MushroomTrayAccess mushroom
                && MushroomLacing.hasActiveMushroomLace(mushroom, gameTime);
    }

    /**
     * 检查托盘是否干净、允许下药：完整互斥上游毒药、护盾、弱护盾，以及本模组镇静试剂与未过期蘑菇。
     */
    public static boolean isTrayCleanForLacing(PlateTrayBlockEntity tray, long gameTime) {
        if (tray == null) {
            return false;
        }
        if (tray.getPoisoner() != null || tray.getArmorer() != null || tray.getWeakArmorer() != null) {
            return false;
        }
        return !hasFengLiangLacing(tray, gameTime);
    }
}
