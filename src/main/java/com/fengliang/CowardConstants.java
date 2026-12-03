package com.fengliang;

import io.wifi.starrailexpress.game.GameConstants;

/** 胆小鬼全部可调常量，与参考源码 CowardConstants 一一对应。 */
public final class CowardConstants {

    public static final int SENSE_START_DELAY_TICKS = GameConstants.getInTicks(0, 30);
    public static final int SENSE_LEAVE_GRACE_TICKS = GameConstants.getInTicks(0, 4);
    /** 镇静试剂持续时间（用户 2026-11-14 确认：45 秒 → 20 秒）。 */
    public static final int SEDATIVE_DURATION_TICKS = GameConstants.getInTicks(0, 20);

    public static final float SENSE_RADIUS = 15.0F;
    /** 威胁快照采样间隔（tick）：san 倍率/心跳间隔均为秒级概念，5Hz（每 4 tick）足够，
     *  避免每 tick 扫描半径内所有玩家。改 1 即恢复每 tick。 */
    public static final int THREAT_SAMPLE_INTERVAL_TICKS = 4;
    public static final float BAND_1_RADIUS = 3.0F;
    public static final float BAND_2_RADIUS = 7.0F;
    public static final float BAND_3_RADIUS = 11.0F;
    public static final float BAND_4_RADIUS = 15.0F;

    public static final float BAND_1_PULSE = 1.00F;
    public static final float BAND_2_PULSE = 0.75F;
    public static final float BAND_3_PULSE = 0.50F;
    public static final float BAND_4_PULSE = 0.25F;

    public static final float BAND_1_SAN = 0.30F;
    public static final float BAND_2_SAN = 0.25F;
    public static final float BAND_3_SAN = 0.20F;
    public static final float BAND_4_SAN = 0.10F;

    /** 方案 ① + 边界 a：叠乘后 clamp 到 [0.5, 2.0]。 */
    public static final float MIN_SAN_MULTIPLIER = 0.5F;
    public static final float MAX_SAN_MULTIPLIER = 2.0F;

    public static final int MIN_PULSE_INTERVAL_TICKS = 16;
    public static final int MAX_PULSE_INTERVAL_TICKS = 80;
    public static final int SEDATIVE_TRAY_PARTICLE_INTERVAL_TICKS = 3;

    /** 胆小鬼商店内镇静试剂的金币售价（用户 2026-11-14 确认：100 → 150）。 */
    public static final int SEDATIVE_PRICE = 150;
    /** 每次购买镇静试剂后的个人冷却（用户 2026-11-14 确认：240 秒即可再次购买）。 */
    public static final long SEDATIVE_PURCHASE_COOLDOWN_MILLIS = 240_000L;

    public static final float REVOLVER_BASE_SHAKE = 0.20F;
    public static final float REVOLVER_MIN_SHAKE = 0.08F;
    public static final float REVOLVER_MAX_SHAKE = 0.62F;
    public static final float REVOLVER_SHAKE_SCALAR = 0.26F;

    public static final float FOV_PULSE_MIN = 0.0125F;
    public static final float FOV_PULSE_MAX = 0.05F;
    public static final float FOV_PULSE_SPEED = 0.18F;
    public static final float FOV_PULSE_PRIMARY_END = 0.32F;
    public static final float FOV_PULSE_SECONDARY_START = 0.42F;
    public static final float FOV_PULSE_SECONDARY_END = 0.62F;
    public static final float HEARTBEAT_MIN_VOLUME = 0.45F;
    public static final float HEARTBEAT_MAX_VOLUME = 1.0F;

    /** 胆小鬼本职：所有枪冷却 = 正常冷却 × 0.5。 */
    public static final float GUN_COOLDOWN_FACTOR = 0.5F;
    /** 镇静试剂额外的 0.5 倍，与本职叠乘（参考源码行为）。 */
    public static final float SEDATIVE_GUN_COOLDOWN_FACTOR = 0.5F;

    private CowardConstants() {
    }
}
