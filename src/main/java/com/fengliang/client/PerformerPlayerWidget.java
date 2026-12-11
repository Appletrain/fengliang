package com.fengliang.client;

import com.fengliang.network.PerformerPickTargetC2SPayload;
import com.habitrain.core.client.gui.InventoryShopLayoutAccess;
import com.habitrain.core.client.gui.InventoryShopLayoutAccess.CustomSeatState;
import com.habitrain.core.client.gui.InventoryShopLayoutAccess.SeatBadgeKind;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/**
 * 表演者背包里的「玩家头像」控件：对接 {@code habitrain_core 2.1.2} 的 {@code AppleInventoryPlayerStrip} 席位滑轨选中态。
 */
public final class PerformerPlayerWidget extends Button {

    private final String name;
    private final PlayerInfo info;
    @SuppressWarnings("unused")
    private Component displayText = Component.empty();

    public PerformerPlayerWidget(int x, int y, int width, int height, PlayerInfo info) {
        super(x, y, width, height, Component.literal(safeName(info)),
                press(safeName(info)), DEFAULT_NARRATION);
        this.name = safeName(info);
        this.info = info;
        refreshSeatState();
    }

    private static String safeName(PlayerInfo info) {
        String n = info != null && info.getProfile() != null ? info.getProfile().getName() : null;
        return n == null ? "" : n;
    }

    private static OnPress press(String name) {
        return button -> {
            if (!name.isBlank()) {
                ClientPlayNetworking.send(new PerformerPickTargetC2SPayload(name));
                PerformerClientState.targetName = name;
                if (button instanceof PerformerPlayerWidget widget) {
                    widget.refreshSeatState();
                }
            }
        };
    }

    public void refreshSeatState() {
        boolean selected = !this.name.isEmpty() && Objects.equals(this.name, PerformerClientState.targetName);
        if (selected) {
            Component badge = Component.translatable("inventory.habitrain_core.player_strip.badge.selected");
            this.displayText = badge;
            InventoryShopLayoutAccess.setCustomSeatState(
                    this,
                    new CustomSeatState(SeatBadgeKind.SELECTED, badge, badge, false));
        } else {
            this.displayText = Component.empty();
            InventoryShopLayoutAccess.setCustomSeatState(this, null);
        }
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshSeatState();
        boolean selected = !this.name.isEmpty() && Objects.equals(this.name, PerformerClientState.targetName);
        int px = getX();
        int py = getY();
        int w = getWidth();
        int h = getHeight();
        graphics.fill(px, py, px + w, py + h,
                selected ? 0xC0307030 : (isHoveredOrFocused() ? 0xC0505050 : 0xA0202020));
        ResourceLocation skin = this.info.getSkin() == null ? null : this.info.getSkin().texture();
        int head = h - 4;
        if (skin != null) {
            graphics.blit(skin, px + 2, py + 2, head, head, 8.0F, 8.0F, 8, 8, 64, 64);
            graphics.blit(skin, px + 2, py + 2, head, head, 40.0F, 8.0F, 8, 8, 64, 64);
        } else {
            graphics.fill(px + 2, py + 2, px + 2 + head, py + 2 + head, 0xFF555555);
        }
        if (selected) {
            graphics.renderOutline(px, py, w, h, 0xFF55FF55);
        }
    }
}
