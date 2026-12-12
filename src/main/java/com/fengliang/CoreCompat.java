package com.fengliang;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 上游新 API 的反射兼容层（服务端安全：不引用任何 {@code net.minecraft.client} 类）。
 *
 * <p>2026-12-12 用户口径：用 {@code star_rail_express 4.3.0} + {@code habitrain_core 2.0.25}
 * 作为编译基线。但源码里有只存在于 5.0.0 / 2.1.2 的 API：
 * <ul>
 *   <li>{@code org.agmas.noellesroles.client.hud.CommonClientHudRenderer#BOTTOM_RIGHT_HUD_LIFT}（SRE 5.0.0）</li>
 *   <li>{@code RoleCompatibilityProfile.Builder#sparseSlotKey}（core 2.1.2，2.0.x 名为 {@code componentKey}）</li>
 * </ul>
 * 这里统一改成反射：运行环境有就照常生效，没有就静默降级，因此同一个 jar 在新旧上游都能加载。
 *
 * <p>HUD 抬升量是**懒解析**的：专用服加载本类时不会主动去碰客户端类。
 */
public final class CoreCompat {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang");

    private static final String SRE_HUD = "org.agmas.noellesroles.client.hud.CommonClientHudRenderer";
    private static final String[] SLOT_KEY_METHODS = {"sparseSlotKey", "componentKey"};

    /** {@code null} 表示尚未解析；解析结果缓存（旧版无该字段时为 0）。 */
    private static volatile Integer hudLift;
    private static boolean hudLiftWarned;

    private CoreCompat() {
    }

    /**
     * 右下角自定义 HUD 的基础抬升量，避免与技能面板重叠。
     *
     * @return SRE 5.0.0 为 34（20 + 34 = 54px）；旧版没有该字段时返回 0
     */
    public static int bottomRightHudLift() {
        Integer cached = hudLift;
        if (cached != null) {
            return cached;
        }
        synchronized (CoreCompat.class) {
            if (hudLift == null) {
                hudLift = resolveHudLift();
            }
            return hudLift;
        }
    }

    private static int resolveHudLift() {
        try {
            // initialize=false：旧版 / 专用服上即使类不可用，也不会触发它的静态初始化。
            Class<?> hud = Class.forName(SRE_HUD, false, CoreCompat.class.getClassLoader());
            Field field = hud.getField("BOTTOM_RIGHT_HUD_LIFT");
            return field.getInt(null);
        } catch (Throwable throwable) {
            if (!hudLiftWarned) {
                hudLiftWarned = true;
                LOGGER.debug("[CoreCompat] 上游没有 BOTTOM_RIGHT_HUD_LIFT，右下角 HUD 退回 20px: {}",
                        throwable.toString());
            }
            return 0;
        }
    }

    /**
     * 不占位槽位键：core 2.1.2 叫 {@code sparseSlotKey}，2.0.x 叫 {@code componentKey}，两个名字都试。
     *
     * @return 可继续链式调用的 builder（上游若返回新实例则用新的，返回 {@code this} 则原样返回）
     */
    public static Object sparseSlotKey(Object builder, Object key) {
        if (builder == null || key == null) {
            return builder;
        }
        for (String name : SLOT_KEY_METHODS) {
            try {
                for (Method method : builder.getClass().getMethods()) {
                    if (!name.equals(method.getName()) || method.getParameterCount() != 1) {
                        continue;
                    }
                    if (!method.getParameterTypes()[0].isInstance(key)) {
                        continue;
                    }
                    Object result = method.invoke(builder, key);
                    return result == null ? builder : result;
                }
            } catch (Throwable ignored) {
                // 继续尝试下一个名字。
            }
        }
        return builder;
    }

    /**
     * {@code canBeRandomed(boolean)}：2.1.2 才有带参重载，2.0.x 只有无参版本（语义为「允许」）。
     *
     * <p>旧核心没有带参重载时保持 builder 默认值，不会退化成「允许随机」。
     *
     * @return 可继续链式调用的 builder
     */
    public static Object canBeRandomed(Object builder, boolean value) {
        if (builder == null) {
            return null;
        }
        try {
            Method method = builder.getClass().getMethod("canBeRandomed", boolean.class);
            Object result = method.invoke(builder, value);
            return result == null ? builder : result;
        } catch (Throwable ignored) {
            return builder;
        }
    }
}
