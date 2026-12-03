package com.fengliang.client;

import com.fengliang.CowardConstants;
import com.fengliang.CowardPlayerComponent;
import com.fengliang.CowardThreatSnapshot;
import com.fengliang.FengLiangComponents;
import com.fengliang.SedativePlayerComponent;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 胆小鬼客户端表现：FOV 双峰脉冲 + 持枪时相机抖动。
 *
 * <p>服务端已经用 {@code ModEffects.TREMBLE} + WARDEN_HEARTBEAT 复刻了
 * 「更好的 Dream 狂暴恐吓」式的主抖动；这里补上参考源码里的 FOV / 相机层。
 * 威胁强度直接读 CCA 自动同步给本人的组件，不在客户端重复遍历实体。
 */
public final class CowardClientEffects {

    private static final float SHAKE_TIME_SCALE = 0.11F;
    private static final float YAW_SHAKE_DEGREES = 2.2F;
    private static final float PITCH_SHAKE_DEGREES = 1.6F;
    private static final double POSITION_SHAKE = 0.018D;

    private static boolean pulsing;
    private static float pulseProgress;
    private static float currentNetPulse;
    private static boolean dangerActiveLastTick;
    private static int ticksSinceLastPulse;

    private CowardClientEffects() {
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            resetSense();
            return;
        }
        CowardPlayerComponent coward = FengLiangComponents.COWARD.getNullable(player);
        SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(player);
        boolean suppressed = sedative != null && sedative.isActive();
        boolean danger = coward != null && coward.isSenseUnlocked()
                && coward.isDangerActive() && !suppressed;
        if (!danger) {
            resetSense();
            return;
        }

        currentNetPulse = Mth.clamp(coward.getNetPulse(), 0.0F, 1.5F);
        int interval = Math.max(CowardConstants.MIN_PULSE_INTERVAL_TICKS,
                coward.getPulseIntervalTicks());
        if (!dangerActiveLastTick) {
            dangerActiveLastTick = true;
            triggerPulse();
            return;
        }
        dangerActiveLastTick = true;
        ticksSinceLastPulse++;
        if (ticksSinceLastPulse >= interval) {
            triggerPulse();
        }
    }

    private static void triggerPulse() {
        pulsing = true;
        pulseProgress = 0.0F;
        ticksSinceLastPulse = 0;
    }

    private static void resetSense() {
        pulsing = false;
        pulseProgress = 0.0F;
        currentNetPulse = 0.0F;
        dangerActiveLastTick = false;
        ticksSinceLastPulse = 0;
    }

    public static void reset() {
        resetSense();
    }

    /** 双峰脉冲：主峰 0～0.32，次峰 0.42～0.62，其余时间回到 1.0。 */
    public static float getFovPulseMultiplier(float tickDelta) {
        if (!pulsing) {
            return 1.0F;
        }
        pulseProgress += tickDelta * CowardConstants.FOV_PULSE_SPEED;
        if (pulseProgress >= 1.0F) {
            pulsing = false;
            pulseProgress = 0.0F;
            return 1.0F;
        }
        float amplitude = Mth.lerp(Mth.clamp(currentNetPulse, 0.0F, 1.0F),
                CowardConstants.FOV_PULSE_MIN, CowardConstants.FOV_PULSE_MAX);
        float t = pulseProgress;
        float shape;
        if (t <= CowardConstants.FOV_PULSE_PRIMARY_END) {
            shape = (float) Math.sin(Math.PI * t / CowardConstants.FOV_PULSE_PRIMARY_END);
        } else if (t >= CowardConstants.FOV_PULSE_SECONDARY_START
                && t <= CowardConstants.FOV_PULSE_SECONDARY_END) {
            float local = (t - CowardConstants.FOV_PULSE_SECONDARY_START)
                    / (CowardConstants.FOV_PULSE_SECONDARY_END
                    - CowardConstants.FOV_PULSE_SECONDARY_START);
            shape = 0.55F * (float) Math.sin(Math.PI * local);
        } else {
            shape = 0.0F;
        }
        return 1.0F + shape * amplitude;
    }

    /** 仅在本人、第一人称、手持枪械且威胁未抑制时给相机加偏移。 */
    public static CameraOffset getCameraOffset(Entity focused) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || focused != player || !player.getMainHandItem().is(TMMItemTags.GUNS)) {
            return CameraOffset.ZERO;
        }
        CowardPlayerComponent coward = FengLiangComponents.COWARD.getNullable(player);
        SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(player);
        if (coward == null || !coward.isSenseUnlocked() || !coward.isDangerActive()
                || (sedative != null && sedative.isActive())) {
            return CameraOffset.ZERO;
        }
        float strength = new CowardThreatSnapshot(currentNetPulse, 0, 0, 0).revolverShakeStrength();
        double time = (player.tickCount + client.getTimer().getGameTimeDeltaPartialTick(true))
                * SHAKE_TIME_SCALE;
        float yaw = (float) (Math.sin(time * 2.1D) + Math.sin(time * 4.0D + 0.9D) * 0.38D)
                * YAW_SHAKE_DEGREES * strength;
        float pitch = (float) (Math.cos(time * 2.5D + 0.4D) + Math.sin(time * 3.3D + 1.7D) * 0.28D)
                * PITCH_SHAKE_DEGREES * strength;
        double side = Math.sin(time * 2.2D + 0.25D) * POSITION_SHAKE * strength;
        double vertical = Math.cos(time * 2.9D + 1.1D) * POSITION_SHAKE * strength;
        Vec3 right = Vec3.directionFromRotation(0.0F, player.getYRot() + yaw + 90.0F).normalize();
        Vec3 forward = Vec3.directionFromRotation(player.getXRot() + pitch, player.getYRot() + yaw)
                .normalize();
        Vec3 offset = right.scale(side)
                .add(0.0D, vertical, 0.0D)
                .add(forward.scale(Math.sin(time * 1.8D) * POSITION_SHAKE * strength));
        return new CameraOffset(yaw, pitch, offset);
    }

    public record CameraOffset(float yawDegrees, float pitchDegrees, Vec3 positionOffset) {
        public static final CameraOffset ZERO = new CameraOffset(0, 0, Vec3.ZERO);

        public boolean isZero() {
            return this.yawDegrees == 0.0F && this.pitchDegrees == 0.0F
                    && this.positionOffset.lengthSqr() < 1.0E-8D;
        }
    }
}
