package com.fengliang;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 表演者录制与回放的纯逻辑规则工具（零 Minecraft 运行时依赖，可直接进行单元测试）。
 */
public final class PerformerRules {

    /** 常规视角下匕首触发致死刺杀所需的最低蓄力 tick（对齐上游 KnifeItem: charge > 8）。 */
    public static final int KNIFE_MIN_CHARGE_NORMAL = 9;
    /** 2D 视角效果下匕首触发致死刺杀所需的最低蓄力 tick（对齐上游 KnifeItem: charge > 4）。 */
    public static final int KNIFE_MIN_CHARGE_2D = 5;
    /** 球棒达到满蓄力击杀阈值所需的百分比。 */
    public static final int BAT_MIN_KILL_STRENGTH = 100;

    private PerformerRules() {
    }

    /** 根据是否处于 2D 视角返回匕首所需的最低蓄力 tick。 */
    public static int requiredKnifeChargeTicks(boolean hasTwoDimensionalCamera) {
        return hasTwoDimensionalCamera ? KNIFE_MIN_CHARGE_2D : KNIFE_MIN_CHARGE_NORMAL;
    }

    /**
     * 计算球棒挥击的有效蓄力百分比。
     *
     * <p>原版服务端处理空挥包 {@code handleAnimate} 不会重置 {@code attackStrengthTicker}，
     * 因此需要结合录制端记录的上次球棒挥击 tick 与物品攻击间隔取较小值，杜绝空挥连点秒杀漏洞。
     */
    public static int computeBatSwingStrength(float vanillaScale, int currentTick,
            int lastBatSwingTick, float attackDelayTicks) {
        int vanillaPct = Math.max(0, Math.min(100, Math.round(vanillaScale * 100.0F)));
        if (lastBatSwingTick == Integer.MIN_VALUE) {
            return vanillaPct;
        }
        int elapsed = Math.max(0, currentTick - lastBatSwingTick);
        float delay = Math.max(1.0F, attackDelayTicks);
        float trackedScale = Math.min(1.0F, elapsed / delay);
        int trackedPct = Math.max(0, Math.min(100, Math.round(trackedScale * 100.0F)));
        return Math.min(vanillaPct, trackedPct);
    }

    /** 回放端校验球棒两次挥击间隔是否已满足完整攻速冷却。 */
    public static boolean isBatIntervalReady(int currentTick, int lastBatSwingTick, float attackDelayTicks) {
        if (lastBatSwingTick == Integer.MIN_VALUE) {
            return true;
        }
        int required = Math.max(1, (int) Math.ceil(Math.max(1.0F, attackDelayTicks)));
        return currentTick - lastBatSwingTick >= required;
    }

    /**
     * 为表演者派生稳定且与本体不同的代理 UUID：
     * 既绝不与本体 UUID 冲突（不劫持真身 {@code PlayerAdvancements}），
     * 又把每名表演者在 {@code PlayerList.advancements/stats} 中的占用上限封顶为 1 条。
     */
    public static UUID deriveProxyUuid(UUID ownerUuid) {
        String key = "fengliang:performer_proxy:" + (ownerUuid == null ? "anonymous" : ownerUuid);
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    /** 生成符合原版 16 字符长度上限的代理玩家名称。 */
    public static String deriveProxyName(UUID proxyUuid) {
        String hex = proxyUuid.toString().replace("-", "");
        return "FL_" + hex.substring(0, 12);
    }
}
