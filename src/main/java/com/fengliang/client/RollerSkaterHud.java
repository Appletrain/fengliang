package com.fengliang.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.NoellesrolesClient;
import org.agmas.noellesroles.client.hud.CommonClientHudRenderer;

/**
 * 旱冰运动员右下角技能状态块（对齐 SRE 5.0.0 {@link CommonClientHudRenderer#BOTTOM_RIGHT_HUD_LIFT}）。
 */
public final class RollerSkaterHud {

    private static final int COLOR_TEXT = 0xFFFFF4DC;
    private static final int COLOR_GREEN = 0xFF72C17B;
    private static final int COLOR_BLUE = 0xFF5EB7D8;

    private static final int RIGHT_MARGIN = 6;
    public static final int BOTTOM_MARGIN = 20 + CommonClientHudRenderer.BOTTOM_RIGHT_HUD_LIFT;
    private static final int LINE_HEIGHT = 13;

    private RollerSkaterHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        if (!RollerSkaterClient.isLocalActive(mc.player)) {
            return;
        }

        int remain = RollerSkaterClient.cooldownRemainingSeconds();
        Component[] lines = new Component[2];
        int[] colors = new int[2];
        lines[0] = Component.translatable("hud.fengliang.roller_skater.skill_name");
        colors[0] = COLOR_TEXT;
        if (remain > 0) {
            lines[1] = Component.translatable("hud.fengliang.roller_skater.cooldown", remain);
            colors[1] = COLOR_BLUE;
        } else {
            lines[1] = Component.translatable("hud.fengliang.roller_skater.ready", abilityKeyLabel());
            colors[1] = COLOR_GREEN;
        }

        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - BOTTOM_MARGIN;
        int textHeight = mc.font.lineHeight;
        for (int i = 0; i < lines.length; i++) {
            int y = bottom - textHeight - (lines.length - 1 - i) * LINE_HEIGHT;
            graphics.drawString(mc.font, lines[i], right - mc.font.width(lines[i]), y, colors[i], true);
        }
    }

    private static String abilityKeyLabel() {
        KeyMapping ability = NoellesrolesClient.abilityBind;
        if (ability == null) {
            return "G";
        }
        String label = ability.getTranslatedKeyMessage().getString();
        return label == null || label.isBlank() ? "G" : label;
    }
}
