package com.fengliang;

/**
 * 标记“当前线程正在执行风弹爆炸”。
 *
 * <p>不同来源的风弹可能使用 wind_charge 或 explosion 伤害类型，甚至没有 direct entity；
 * 单靠 DamageSource 判断不可靠，因此在 Explosion.explode 期间额外设置这个标记。
 *
 * <p><b>异常健壮性：</b>置位/复位由 {@code WindChargeExplosionStateMixin} 在 explode 的
 * HEAD / RETURN 完成。若 explode 中途抛异常，RETURN 注入不会执行，标记会永久残留，
 * 导致之后所有非风弹爆炸被误判。这里加两道保险：
 * <ol>
 *   <li>标记带时间戳，超过 {@link #STALE_MAX_MS} 自动失效（异常路径兜底）；</li>
 *   <li>每次进入 {@code explode} 一律先 {@link #reset()} 清掉上次的残留，再按来源决定是否置位。</li>
 * </ol>
 */
public final class WindChargeExplosionFlag {

    /** 单次爆炸伤害阶段远短于此值；超过即视为上次异常遗留的失效标记。 */
    private static final long STALE_MAX_MS = 2000L;

    private static final ThreadLocal<Long> ACTIVATED_AT = ThreadLocal.withInitial(() -> 0L);

    private WindChargeExplosionFlag() {
    }

    public static boolean isActive() {
        long at = ACTIVATED_AT.get();
        if (at <= 0L) {
            return false;
        }
        if (System.currentTimeMillis() - at > STALE_MAX_MS) {
            ACTIVATED_AT.set(0L);
            return false;
        }
        return true;
    }

    public static void setActive(boolean active) {
        ACTIVATED_AT.set(active ? System.currentTimeMillis() : 0L);
    }

    /** 在进入任意一次 {@code Explosion.explode} 时无条件清掉上一次的残留标记。 */
    public static void reset() {
        ACTIVATED_AT.set(0L);
    }
}
