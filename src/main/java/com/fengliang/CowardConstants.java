package com.fengliang;

import io.wifi.starrailexpress.game.GameConstants;

/** 胆小鬼全部可调常量。 */
public final class CowardConstants {

    public static final int SENSE_START_DELAY_TICKS = GameConstants.getInTicks(0, 30);
    public static final int SENSE_LEAVE_GRACE_TICKS = GameConstants.getInTicks(0, 4);
    /** 镇静试剂持续时间：20 秒。 */
    public static final int SEDATIVE_DURATION_TICKS = GameConstants.getInTicks(0, 20);

    public static final float SENSE_RADIUS = 15.0F;
    /** 威胁快照采样间隔（tick）：5Hz（每 4 tick）一次。 */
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

    public static final float MIN_SAN_MULTIPLIER = 0.5F;
    public static final float MAX_SAN_MULTIPLIER = 2.0F;

    public static final int MIN_PULSE_INTERVAL_TICKS = 16;
    public static final int MAX_PULSE_INTERVAL_TICKS = 80;

    /** 胆小鬼商店内镇静试剂的金币售价：150 金币。 */
    public static final int SEDATIVE_PRICE = 150;
    /** 每次购买镇静试剂后的个人冷却：240 秒（4800 tick）。 */
    public static final int SEDATIVE_PURCHASE_COOLDOWN_TICKS = GameConstants.getInTicks(4, 0);

    public static final float REVOLVER_BASE_SHAKE = 0.20F;
    public static final float REVOLVER_MIN_SHAKE = 0.08F;
    public static final float REVOLVER_MAX_SHAKE = 0.62F;
    public static final float REVOLVER_SHAKE_SCALAR = 0.26F;

    public static final float FOV_PULSE_MIN = 0.0125F;
    public static final float FOV_PULSE_MAX = 0.05F;
    /** 20Hz 客户端 tick 下的心跳脉冲推进速度（每 tick 进度增量，约 0.55 秒完成一次双峰）。 */
    public static final float FOV_PULSE_STEP_PER_TICK = 0.09F;
    public static final float FOV_PULSE_PRIMARY_END = 0.32F;
    public static final float FOV_PULSE_SECONDARY_START = 0.42F;
    public static final float FOV_PULSE_SECONDARY_END = 0.62F;
    public static final float HEARTBEAT_MIN_VOLUME = 0.45F;
    public static final float HEARTBEAT_MAX_VOLUME = 1.0F;

    /** 胆小鬼本职：所有枪冷却 = 正常冷却 × 0.5。 */
    public static final float GUN_COOLDOWN_FACTOR = 0.5F;
    /** 非胆小鬼饮用镇静试剂时的枪冷却倍率（与胆小鬼本职互斥，不叠乘）。 */
    public static final float SEDATIVE_GUN_COOLDOWN_FACTOR = 0.5F;

    private CowardConstants() {
    }
}
