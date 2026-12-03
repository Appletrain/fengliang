package com.fengliang.client;

import com.fengliang.network.PerformerPickTargetC2SPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 表演者背包里的「玩家头像」控件，仿上游 {@code VoodooPlayerWidget}：
 * 用客户端 {@link PlayerInfo#getSkin()} 的皮肤贴图画头颅（脸层 + 帽子层）与玩家名，
 * 当前录像目标画绿色边框，点击发送 {@link PerformerPickTargetC2SPayload}。
 */
public final class PerformerPlayerWidget extends Button {

    private final UUID uuid;
    private final String name;
    private final PlayerInfo info;

    public PerformerPlayerWidget(int x, int y, int width, int height, UUID uuid, PlayerInfo info) {
        super(x, y, width, height, Component.literal(info.getProfile().getName()),
                press(info.getProfile().getName()), DEFAULT_NARRATION);
        this.uuid = uuid;
        this.name = info.getProfile().getName();
        this.info = info;
    }

    private static OnPress press(String name) {
        return button -> {
            ClientPlayNetworking.send(new PerformerPickTargetC2SPayload(name));
            PerformerClientState.targetName = name;
        };
    }

    public UUID getTargetUuid() {
        return this.uuid;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean selected = this.name.equals(PerformerClientState.targetName);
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
        // 仅显示人头像，不显示 ID（名字）文本；选中态仍用绿框区分当前录像目标。
        if (selected) {
            graphics.renderOutline(px, py, w, h, 0xFF55FF55);
        }
    }
}
