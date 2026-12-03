package com.fengliang;

/**
 * 标记“当前线程正在执行风弹爆炸”。
 *
 * <p>不同来源的风弹可能使用 wind_charge 或 explosion 伤害类型，甚至没有 direct entity；
 * 单靠 DamageSource 判断不可靠，因此在 Explosion.explode 期间额外设置这个标记。
 */
public final class WindChargeExplosionFlag {

    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private WindChargeExplosionFlag() {
    }

    public static boolean isActive() {
        return ACTIVE.get();
    }

    public static void setActive(boolean active) {
        ACTIVE.set(active);
    }
}
