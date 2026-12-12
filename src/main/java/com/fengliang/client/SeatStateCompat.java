package com.fengliang.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * 表演者头像「已选中」席位徽标的反射桥（core 2.1.2 的 {@code InventoryShopLayoutAccess}）。
 *
 * <p>放在 client 包内，避免公共类 {@link com.fengliang.CoreCompat} 把客户端类带进服务端
 * （回归测试 {@code serverAndCommonClassesDoNotReferenceClientOnlyPackages} 会拦）。
 */
public final class SeatStateCompat {

    private static final String SEAT_ACCESS = "com.habitrain.core.client.gui.InventoryShopLayoutAccess";

    private SeatStateCompat() {
    }

    /**
     * 给头像控件设置/清除席位徽标；核心没有该 API（2.0.x）时静默跳过，只失去徽标渲染。
     *
     * @param selected 为 {@code false} 时给上游传 {@code null}，清除徽标
     */
    public static void setCustomSeatState(Button widget, Component badge, boolean selected) {
        try {
            Class<?> access = Class.forName(SEAT_ACCESS);
            Class<?> stateClass = Class.forName(SEAT_ACCESS + "$CustomSeatState");
            Class<?> kindClass = Class.forName(SEAT_ACCESS + "$SeatBadgeKind");
            Object state = null;
            if (selected) {
                @SuppressWarnings({"rawtypes", "unchecked"})
                Object kind = Enum.valueOf((Class) kindClass, "SELECTED");
                state = stateClass
                        .getConstructor(kindClass, Component.class, Component.class, boolean.class)
                        .newInstance(kind, badge, badge, false);
            }
            for (var method : access.getMethods()) {
                if (!"setCustomSeatState".equals(method.getName()) || method.getParameterCount() != 2) {
                    continue;
                }
                method.invoke(null, widget, state);
                return;
            }
        } catch (Throwable ignored) {
            // 旧版 core 缺这套 API：静默跳过。
        }
    }
}
