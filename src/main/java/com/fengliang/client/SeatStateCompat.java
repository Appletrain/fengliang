package com.fengliang.client;

import com.habitrain.core.api.client.menu.InventoryShopLayoutAccess;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class SeatStateCompat {
    private SeatStateCompat() {}

    public static void setCustomSeatState(Button widget, Component badge, boolean selected) {
        InventoryShopLayoutAccess.setCustomSeatState(widget, selected
                ? new InventoryShopLayoutAccess.CustomSeatState(
                        InventoryShopLayoutAccess.SeatBadgeKind.SELECTED, badge, badge, false)
                : null);
    }
}
