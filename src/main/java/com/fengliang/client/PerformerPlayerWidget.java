package com.fengliang.client;

import io.wifi.starrailexpress.contract.client.PlayerSeat;
import com.fengliang.network.PerformerPickTargetC2SPayload;
import com.fengliang.PerformerProvider;
import com.habitrain.core.api.role.v2.client.RoleInventoryPanelSpec;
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
public final class PerformerPlayerWidget extends Button implements RoleInventoryPanelSpec.LiveAvatar, PlayerSeat {
    static void registerPanel() {
        var panel = new RoleInventoryPanelSpec.PlayerAvatarGridSpec(PerformerProvider.ID, 0,
                Component.translatable("gui.fengliang.performer.tip"), PerformerProvider::isActive,
                (self, candidate, alive) -> !candidate.equals(self.getUUID()) || self.connection.getOnlinePlayers().size() == 1,
                RoleInventoryPanelSpec.AvatarBadgeRenderer.NONE, (self, candidate) -> {
                    PlayerInfo info = self.connection.getPlayerInfo(candidate);
                    if (info != null) select(safeName(info));
                });
        RoleInventoryPanelSpec.Registry.register(panel, (screen, x, y, info) -> new PerformerPlayerWidget(x, y, 20, 20, info));
    }

    @Override public void syncCustomSeatState() { refreshSeatState(); }

    private final String name;
    private final PlayerInfo info;
    @SuppressWarnings("unused")
    private Component displayText = Component.empty();
    /** 上一次同步给上游的选中态；避免每帧重复设置席位徽标。 */
    private boolean appliedSeatState;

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

    private static void select(String name) {
        if (name.isBlank()) return;
        ClientPlayNetworking.send(new PerformerPickTargetC2SPayload(name));
        PerformerClientState.targetName = name;
    }

    private static OnPress press(String name) {
        return button -> {
            if (!name.isBlank()) {
                select(name);
                if (button instanceof PerformerPlayerWidget widget) {
                    widget.refreshSeatState();
                }
            }
        };
    }

    public void refreshSeatState() {
        boolean selected = isSelected();
        // 每帧都会调用：状态没变就不重复走上游反射。
        if (selected == appliedSeatState) {
            return;
        }
        appliedSeatState = selected;
        Component badge = selected
                ? Component.translatable("inventory.habitrain_core.player_strip.badge.selected")
                : Component.empty();
        this.displayText = badge;
        SeatStateCompat.setCustomSeatState(this, badge, selected);
    }

    private boolean isSelected() {
        return !this.name.isEmpty() && Objects.equals(this.name, PerformerClientState.targetName);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshSeatState();
        boolean selected = isSelected();
        int px = getX();
        int py = getY();
        int w = getWidth();
        int h = getHeight();
        graphics.fill(px, py, px + w, py + h,
                selected ? 0xC0307030 : (isHoveredOrFocused() ? 0xC0505050 : 0xA0202020));
        ResourceLocation skin = this.info == null || this.info.getSkin() == null
                ? null
                : this.info.getSkin().texture();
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

    @Override public PlayerInfo seatInfo() { return info; }
    @Override public Component seatLabel() { return displayText; }
}
