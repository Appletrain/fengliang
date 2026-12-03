package com.fengliang.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * 修女右下角「正在为 XXX 祷告」。
 *
 * <p>用户 2026-12-02 选定：修女自己常驻显示当前祷告对象。
 * 位置与 {@link RollerSkaterHud} / {@link MushroomGrowerHud} 同口径
 * （默认字体 + 阴影、右边缘距屏幕右 6px、文字底边距屏幕底 20px）。
 *
 * <p>只依赖服务端下发的目标名（{@link NunClientState}），客户端不做任何推断；
 * 目标名一变（施放 / 结束 / 死亡）HUD 立即跟随。
 */
public final class NunHud {

    /** 上游 {@code UnifiedSkillHud.TEXT}：正文米白。 */
    private static final int COLOR_TEXT = 0xFFFFF4DC;

    private static final int RIGHT_MARGIN = 6;
    private static final int BOTTOM_MARGIN = 20;

    private NunHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        if (!NunClientState.hasTarget()) {
            return;
        }
        String line = Component.translatable(
                "hud.fengliang.nun.praying", NunClientState.targetName()).getString();
        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - BOTTOM_MARGIN;
        int y = bottom - mc.font.lineHeight;
        graphics.drawString(mc.font, line, right - mc.font.width(line), y, COLOR_TEXT, true);
    }
}
