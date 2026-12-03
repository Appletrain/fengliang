package com.fengliang;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.agmas.noellesroles.init.ModEffects;

/**
 * 胆小鬼附近威胁快照：按距离分层算出「危险」与「平静」两路贡献。
 *
 * <p>参考源码按 Wathe 的 {@code Faction.CIVILIAN} 判「不是平民就害怕」；
 * 本实现的威胁口径已于 2026-11-30 改成<b>只看装备</b>（刀 / 枪 / 球棒 / 弓弩），
 * 不再使用 {@code SREGameWorldComponent.isInnocent}。详见 {@link CowardWeaponIndex}。
 */
public record CowardThreatSnapshot(float dangerPulse, float calmPulse, float dangerSan, float calmSan) {

    public static final CowardThreatSnapshot EMPTY = new CowardThreatSnapshot(0, 0, 0, 0);

    public static CowardThreatSnapshot collect(Player player) {
        if (player == null || player.level() == null) {
            return EMPTY;
        }
        // 安全时间内不检测恐惧：玩家处于 ModEffects.SAFE_TIME 状态。
        if (player.hasEffect(ModEffects.SAFE_TIME)) {
            return EMPTY;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null) {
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
            if (!GameUtils.isPlayerAliveAndSurvival(other)) {
                continue;
            }
            double distance = player.distanceTo(other);
            if (distance > CowardConstants.SENSE_RADIUS) {
                continue;
            }
            float pulse = pulseContribution(distance);
            float san = sanContribution(distance);
            // 威胁判定（用户 2026-11-30 改定）：只看<b>装备</b>，不看阵营。
            // 之前的口径是「非平民即危险」，导致清洁工（杀手中立、只有扫帚）、空手杀手
            // 也会吓人，而捡到左轮、拿刀拿球棒的平民反而不吓人 —— 与「胆小鬼怕的是武器」相悖。
            // 现在：带刀 / 带枪 / 带球棒 / 带弓弩（背包任意格）才算威胁；
            // 空手的人一律进 calm 分支，**不论身份职业**（用户确认：空手都能安抚）。
            boolean threat = carriesWeapon(other);
            if (threat) {
                dangerPulse += pulse;
                dangerSan += san;
            } else {
                calmPulse += pulse;
                calmSan += san;
            }
        }
        return new CowardThreatSnapshot(dangerPulse, calmPulse, dangerSan, calmSan);
    }

    /**
     * 该玩家身上（主手 / 副手 / 背包 / 护甲格）任意位置是否带着威胁性武器。
     *
     * <p>主手就是 {@code items[selected]}，所以遍历 {@code items} 已经覆盖主手。
     * 判定细节全部收在 {@link CowardWeaponIndex}：刀走白名单（含假刀）、
     * 枪走标签 + 关键字、球棒与弓弩走上游标签。
     */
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

    private static float pulseContribution(double distance) {
        if (distance <= CowardConstants.BAND_1_RADIUS) {
            return CowardConstants.BAND_1_PULSE;
        }
        if (distance <= CowardConstants.BAND_2_RADIUS) {
            return CowardConstants.BAND_2_PULSE;
        }
        if (distance <= CowardConstants.BAND_3_RADIUS) {
            return CowardConstants.BAND_3_PULSE;
        }
        return CowardConstants.BAND_4_PULSE;
    }

    private static float sanContribution(double distance) {
        if (distance <= CowardConstants.BAND_1_RADIUS) {
            return CowardConstants.BAND_1_SAN;
        }
        if (distance <= CowardConstants.BAND_2_RADIUS) {
            return CowardConstants.BAND_2_SAN;
        }
        if (distance <= CowardConstants.BAND_3_RADIUS) {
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

    /** 1 + 危险 − 平静，再 clamp 到 [0.5, 2.0]。 */
    public float sanMultiplier() {
        return Mth.clamp(1.0F + this.dangerSan - this.calmSan,
                CowardConstants.MIN_SAN_MULTIPLIER, CowardConstants.MAX_SAN_MULTIPLIER);
    }

    public int pulseIntervalTicks() {
        float seconds = Mth.clamp(5.0F - 4.0F * netPulse(), 0.8F, 4.0F);
        return Math.max(CowardConstants.MIN_PULSE_INTERVAL_TICKS, Math.round(seconds * 20.0F));
    }

    public float revolverShakeStrength() {
        float strength = CowardConstants.REVOLVER_BASE_SHAKE
                + (this.dangerPulse - this.calmPulse) * CowardConstants.REVOLVER_SHAKE_SCALAR;
        return Mth.clamp(strength, CowardConstants.REVOLVER_MIN_SHAKE, CowardConstants.REVOLVER_MAX_SHAKE);
    }
}
