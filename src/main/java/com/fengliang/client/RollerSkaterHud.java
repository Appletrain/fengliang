package com.fengliang.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.agmas.noellesroles.client.NoellesrolesClient;

/**
 * 旱冰运动员右下角技能状态块（与表演者 HUD 同一像素口径）：
 * <ol>
 *     <li>第一行：技能名「快速滑行」</li>
 *     <li>第二行：就绪（绿色，提示按键）/ 冷却剩余秒数（蓝色）</li>
 * </ol>
 *
 * <p>位置取自上游 {@code UnifiedSkillHud}：默认字体 + 阴影、行距 13px、右边缘距屏幕右 6px、
 * 最后一行文字底边距屏幕底 20px，整块底部锚定。
 *
 * <p>为什么用 HUD 而不是 actionbar：actionbar 只有一行、会被其它提示顶掉，
 * 而冷却倒计时需要持续可见。数据由 {@link RollerSkaterClient} 按客户端 tick 维护。
 */
public final class RollerSkaterHud {

    /** 上游 {@code UnifiedSkillHud.TEXT}：正文米白。 */
    private static final int COLOR_TEXT = 0xFFFFF4DC;
    /** 上游 {@code UnifiedSkillHud.GREEN}：就绪绿。 */
    private static final int COLOR_GREEN = 0xFF72C17B;
    /** 上游 {@code UnifiedSkillHud.BLUE}：冷却蓝。 */
    private static final int COLOR_BLUE = 0xFF5EB7D8;

    /** 文本块右边缘到屏幕右边缘的距离（同上游 6px）。 */
    private static final int RIGHT_MARGIN = 6;
    /** 最后一行文字底边到屏幕底边的距离（同上游 20px）。 */
    private static final int BOTTOM_MARGIN = 20;
    /** 行距（同上游 ROW_H = 13）。 */
    private static final int LINE_HEIGHT = 13;

    private RollerSkaterHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        if (mc.player.isSpectator() || !RollerSkaterClient.isLocalActive(mc.player)) {
            return;
        }

        int remain = RollerSkaterClient.cooldownRemainingSeconds();
        String[] lines = new String[2];
        int[] colors = new int[2];
        lines[0] = "快速滑行";
        colors[0] = COLOR_TEXT;
        if (remain > 0) {
            lines[1] = "冷却中：" + remain + " 秒";
            colors[1] = COLOR_BLUE;
        } else {
            lines[1] = "就绪：按 " + abilityKeyLabel() + " 滑行";
            colors[1] = COLOR_GREEN;
        }

        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - BOTTOM_MARGIN;
        int textHeight = mc.font.lineHeight;
        for (int i = 0; i < lines.length; i++) {
            // 底部锚定：最后一行文字底边压在 bottom 上，上面的行按行距往上排。
            int y = bottom - textHeight - (lines.length - 1 - i) * LINE_HEIGHT;
            graphics.drawString(mc.font, lines[i], right - mc.font.width(lines[i]), y, colors[i], true);
        }
    }

    /** 能力键显示名：沿用上游默认能力键（G），取不到时退回字面 "G"。 */
    private static String abilityKeyLabel() {
        KeyMapping ability = NoellesrolesClient.abilityBind;
        if (ability == null) {
            return "G";
        }
        String label = ability.getTranslatedKeyMessage().getString();
        return label == null || label.isBlank() ? "G" : label;
    }
}
