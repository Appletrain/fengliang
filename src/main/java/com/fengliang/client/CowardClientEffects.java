package com.fengliang.client;

import com.fengliang.CowardConstants;
import com.fengliang.CowardGunCooldown;
import com.fengliang.CowardPlayerComponent;
import com.fengliang.CowardThreatSnapshot;
import com.fengliang.FengLiangComponents;
import com.fengliang.SedativePlayerComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 胆小鬼客户端表现：20Hz 推进的 FOV 双峰脉冲 + 全枪械持枪相机抖动。
 *
 * <p>脉冲进度仅在 {@link #tick(Minecraft)} 中以固定 20Hz 推进，
 * {@link #getFovPulseMultiplier(float)} 为无副作用纯函数，彻底消除高刷下瞬间耗尽的问题。
 */
public final class CowardClientEffects {

    private static final float SHAKE_TIME_SCALE = 0.11F;
    private static final float YAW_SHAKE_DEGREES = 2.2F;
    private static final float PITCH_SHAKE_DEGREES = 1.6F;
    private static final double POSITION_SHAKE = 0.018D;

    private static boolean pulsing;
    private static float prevPulseProgress;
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

        if (pulsing) {
            prevPulseProgress = pulseProgress;
            pulseProgress += CowardConstants.FOV_PULSE_STEP_PER_TICK;
            if (pulseProgress >= 1.0F) {
                pulsing = false;
                prevPulseProgress = 0.0F;
                pulseProgress = 0.0F;
            }
        }

        if (!dangerActiveLastTick) {
            dangerActiveLastTick = true;
            triggerPulse();
            return;
        }
        ticksSinceLastPulse++;
        if (ticksSinceLastPulse >= interval) {
            triggerPulse();
        }
    }

    private static void triggerPulse() {
        pulsing = true;
        prevPulseProgress = 0.0F;
        pulseProgress = 0.0F;
        ticksSinceLastPulse = 0;
    }

    private static void resetSense() {
        pulsing = false;
        prevPulseProgress = 0.0F;
        pulseProgress = 0.0F;
        currentNetPulse = 0.0F;
        dangerActiveLastTick = false;
        ticksSinceLastPulse = 0;
    }

    public static void reset() {
        resetSense();
    }

    /** 无副作用纯函数：用上一 tick 与当前 tick 进度按 {@code partialTick} 插值计算双峰 FOV 倍率。 */
    public static float getFovPulseMultiplier(float partialTick) {
        if (!pulsing) {
            return 1.0F;
        }
        float t = Mth.clamp(Mth.lerp(Mth.clamp(partialTick, 0.0F, 1.0F), prevPulseProgress, pulseProgress),
                0.0F, 1.0F);
        return evaluatePulseMultiplier(t, currentNetPulse);
    }

    /** 纯计算公式（供单元测试直接验证）。 */
    public static float evaluatePulseMultiplier(float t, float netPulse) {
        if (t <= 0.0F || t >= 1.0F) {
            return 1.0F;
        }
        float amplitude = Mth.lerp(Mth.clamp(netPulse, 0.0F, 1.0F),
                CowardConstants.FOV_PULSE_MIN, CowardConstants.FOV_PULSE_MAX);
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

    /** 仅在本人、第一人称、手持任意枪械且威胁未抑制时给相机加偏移。 */
    public static CameraOffset getCameraOffset(Entity focused) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || focused != player
                || !CowardGunCooldown.isGunStack(player.getMainHandItem())) {
            return CameraOffset.ZERO;
        }
        CowardPlayerComponent coward = FengLiangComponents.COWARD.getNullable(player);
        SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(player);
        if (coward == null || !coward.isSenseUnlocked() || !coward.isDangerActive()
                || (sedative != null && sedative.isActive())) {
            return CameraOffset.ZERO;
        }
        float strength = CowardThreatSnapshot.revolverShakeStrength(currentNetPulse);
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
