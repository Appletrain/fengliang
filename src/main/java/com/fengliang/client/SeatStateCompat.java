package com.fengliang.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * 表演者头像「已选中」席位徽标的反射桥（core 2.1.2 的 {@code InventoryShopLayoutAccess}）。
 *
 * <p>放在 client 包内，避免公共类 {@link com.fengliang.CoreCompat} 把客户端类带进服务端
 * （回归测试 {@code serverAndCommonClassesDoNotReferenceClientOnlyPackages} 会拦）。
 *
 * <p>反射成员只解析一次并缓存：{@code PerformerPlayerWidget.renderWidget} 每帧都会调用本类，
 * 不能每帧做 {@code Class.forName} / {@code getMethods}。
 */
public final class SeatStateCompat {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang");
    private static final String SEAT_ACCESS = "com.habitrain.core.client.gui.InventoryShopLayoutAccess";

    private static boolean resolved;
    private static Method setCustomSeatState;
    private static Constructor<?> stateConstructor;
    private static Object selectedKind;
    private static boolean failedOnce;

    private SeatStateCompat() {
    }

    /**
     * 给头像控件设置/清除席位徽标；核心没有该 API（2.0.x）时静默跳过，只失去徽标渲染。
     *
     * @param selected 为 {@code false} 时给上游传 {@code null}，清除徽标
     */
    public static void setCustomSeatState(Button widget, Component badge, boolean selected) {
        if (widget == null || !resolve()) {
            return;
        }
        try {
            Object state = selected
                    ? stateConstructor.newInstance(selectedKind, badge, badge, false)
                    : null;
            setCustomSeatState.invoke(null, widget, state);
        } catch (Throwable throwable) {
            reportOnce(throwable);
        }
    }

    private static synchronized boolean resolve() {
        if (resolved) {
            return setCustomSeatState != null;
        }
        resolved = true;
        try {
            Class<?> access = Class.forName(SEAT_ACCESS, false, SeatStateCompat.class.getClassLoader());
            Class<?> stateClass = Class.forName(
                    SEAT_ACCESS + "$CustomSeatState", false, SeatStateCompat.class.getClassLoader());
            Class<?> kindClass = Class.forName(
                    SEAT_ACCESS + "$SeatBadgeKind", false, SeatStateCompat.class.getClassLoader());
            @SuppressWarnings({"rawtypes", "unchecked"})
            Object kind = Enum.valueOf((Class) kindClass, "SELECTED");
            Constructor<?> constructor = stateClass.getConstructor(
                    kindClass, Component.class, Component.class, boolean.class);
            for (Method method : access.getMethods()) {
                if ("setCustomSeatState".equals(method.getName()) && method.getParameterCount() == 2) {
                    stateConstructor = constructor;
                    selectedKind = kind;
                    setCustomSeatState = method;
                    return true;
                }
            }
            reportOnce(new IllegalStateException("InventoryShopLayoutAccess 缺少 setCustomSeatState(..)"));
        } catch (Throwable throwable) {
            reportOnce(throwable);
        }
        return false;
    }

    /** 只在首次失败时打一条 debug 日志，避免每帧刷屏。 */
    private static void reportOnce(Throwable throwable) {
        if (failedOnce) {
            return;
        }
        failedOnce = true;
        LOGGER.debug("[SeatStateCompat] 上游没有席位徽标 API，表演者头像徽标已跳过: {}",
                throwable.toString());
    }
}
