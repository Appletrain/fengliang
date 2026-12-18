package com.fengliang;

/**
 * 可重入线程深度计数：标记“当前线程正在执行风弹爆炸”。
 *
 * <p>配合 {@code try / finally} 使用，确保异常或嵌套爆炸时计数总能归零并清理 ThreadLocal。
 */
public final class WindChargeExplosionFlag {

    private static final ThreadLocal<Integer> DEPTH = new ThreadLocal<>();

    private WindChargeExplosionFlag() {
    }

    /** Wind charges may reduce a player's health to one, but cannot finish them. */
    static float limitDamage(float health, float amount) {
        return amount <= 0f ? amount : Math.max(0f, Math.min(amount, health - 1f));
    }

    public static boolean isActive() {
        Integer depth = DEPTH.get();
        return depth != null && depth > 0;
    }

    public static void push() {
        Integer depth = DEPTH.get();
        DEPTH.set(depth == null ? 1 : depth + 1);
    }

    public static void pop() {
        Integer depth = DEPTH.get();
        if (depth == null || depth <= 1) {
            DEPTH.remove();
        } else {
            DEPTH.set(depth - 1);
        }
    }
}
