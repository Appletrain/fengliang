package com.fengliang;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.agmas.noellesroles.init.ModEffects;

/**
 * 胆小鬼附近威胁快照：使用平方距离分档计算「危险」与「平静」两路贡献，消除热路径 {@code Math.sqrt}。
 */
public record CowardThreatSnapshot(float dangerPulse, float calmPulse, float dangerSan, float calmSan) {

    public static final CowardThreatSnapshot EMPTY = new CowardThreatSnapshot(0, 0, 0, 0);

    private static final double SENSE_RADIUS_SQR = CowardConstants.SENSE_RADIUS * CowardConstants.SENSE_RADIUS;
    private static final double BAND_1_SQR = CowardConstants.BAND_1_RADIUS * CowardConstants.BAND_1_RADIUS;
    private static final double BAND_2_SQR = CowardConstants.BAND_2_RADIUS * CowardConstants.BAND_2_RADIUS;
    private static final double BAND_3_SQR = CowardConstants.BAND_3_RADIUS * CowardConstants.BAND_3_RADIUS;

    public static CowardThreatSnapshot collect(Player player) {
        if (player == null || player.level() == null) {
            return EMPTY;
        }
        if (player.hasEffect(ModEffects.SAFE_TIME)) {
            return EMPTY;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null || !game.isRunning()) {
            return EMPTY;
        }

        float dangerPulse = 0;
        float calmPulse = 0;
        float dangerSan = 0;
        float calmSan = 0;
        AABB area = new AABB(player.blockPosition()).inflate(CowardConstants.SENSE_RADIUS);
        for (Player other : player.level().getEntitiesOfClass(Player.class, area)) {
            if (other == player || other.getUUID().equals(player.getUUID())) {
                continue;
            }
            if (!PlayerParticipation.isActive(other)) {
                continue;
            }
            double distSqr = player.distanceToSqr(other);
            if (distSqr > SENSE_RADIUS_SQR) {
                continue;
            }
            float pulse = pulseContributionSqr(distSqr);
            float san = sanContributionSqr(distSqr);
            if (carriesWeapon(other)) {
                dangerPulse += pulse;
                dangerSan += san;
            } else {
                calmPulse += pulse;
                calmSan += san;
            }
        }
        return new CowardThreatSnapshot(dangerPulse, calmPulse, dangerSan, calmSan);
    }

    private static boolean carriesWeapon(Player player) {
        Inventory inv = player.getInventory();
        for (ItemStack stack : inv.items) {
            if (CowardWeaponIndex.isWeapon(stack)) {
                return true;
            }
        }
        for (ItemStack stack : inv.offhand) {
            if (CowardWeaponIndex.isWeapon(stack)) {
                return true;
            }
        }
        for (ItemStack stack : inv.armor) {
            if (CowardWeaponIndex.isWeapon(stack)) {
                return true;
            }
        }
        return false;
    }

    public static float pulseContributionSqr(double distSqr) {
        if (distSqr <= BAND_1_SQR) {
            return CowardConstants.BAND_1_PULSE;
        }
        if (distSqr <= BAND_2_SQR) {
            return CowardConstants.BAND_2_PULSE;
        }
        if (distSqr <= BAND_3_SQR) {
            return CowardConstants.BAND_3_PULSE;
        }
        return CowardConstants.BAND_4_PULSE;
    }

    public static float sanContributionSqr(double distSqr) {
        if (distSqr <= BAND_1_SQR) {
            return CowardConstants.BAND_1_SAN;
        }
        if (distSqr <= BAND_2_SQR) {
            return CowardConstants.BAND_2_SAN;
        }
        if (distSqr <= BAND_3_SQR) {
            return CowardConstants.BAND_3_SAN;
        }
        return CowardConstants.BAND_4_SAN;
    }

    public float netPulse() {
        return Math.max(0.0F, this.dangerPulse - this.calmPulse);
    }

    public boolean hasEffectiveDanger() {
        return netPulse() > 0.0F;
    }

    public float sanMultiplier() {
        return Mth.clamp(1.0F + this.dangerSan - this.calmSan,
                CowardConstants.MIN_SAN_MULTIPLIER, CowardConstants.MAX_SAN_MULTIPLIER);
    }

    public int pulseIntervalTicks() {
        float seconds = Mth.clamp(5.0F - 4.0F * netPulse(), 0.8F, 4.0F);
        return Math.max(CowardConstants.MIN_PULSE_INTERVAL_TICKS, Math.round(seconds * 20.0F));
    }

    /** 无对象分配的抖动强度计算，供客户端每帧渲染直接调用。 */
    public static float revolverShakeStrength(float netPulseDelta) {
        float strength = CowardConstants.REVOLVER_BASE_SHAKE
                + netPulseDelta * CowardConstants.REVOLVER_SHAKE_SCALAR;
        return Mth.clamp(strength, CowardConstants.REVOLVER_MIN_SHAKE, CowardConstants.REVOLVER_MAX_SHAKE);
    }

    public float revolverShakeStrength() {
        return revolverShakeStrength(this.dangerPulse - this.calmPulse);
    }
}
