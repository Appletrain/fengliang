package com.fengliang.client;

import com.fengliang.MushroomConstants;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.client.SREClient;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * 养菇人右下角「已种植」计数。
 *
 * <p>用户 2026-12-02 口径：右下角分两行显示<b>已种下的蘑菇孢子</b>与<b>已种下的孢子菇</b>，
 * 形式为 {@code 0/3}；两者按人分开计，各 3 上限。
 *
 * <p>位置与 {@link RollerSkaterHud} 完全同口径（上游 {@code UnifiedSkillHud} 的像素规范）：
 * 默认字体 + 阴影、行距 13px、右边缘距屏幕右 6px、最后一行文字底边距屏幕底 20px。
 * 两个角色互斥，不会同时出现，所以共用同一块右下角。
 *
 * <p>数值来自服务端 {@code MushroomPlantCountS2CPayload}（见 {@link MushroomClientState}），
 * 不在客户端数实体 —— 客户端只认识追踪范围内的蘑菇，远处的会漏数。
 */
public final class MushroomGrowerHud {

    /** 上游 {@code UnifiedSkillHud.TEXT}：正文米白。 */
    private static final int COLOR_TEXT = 0xFFFFF4DC;
    /** 已满：橙红，提示「再种也种不下了」。 */
    private static final int COLOR_FULL = 0xFFD86A6A;

    private static final int RIGHT_MARGIN = 6;
    private static final int BOTTOM_MARGIN = 20;
    private static final int LINE_HEIGHT = 13;

    private MushroomGrowerHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        if (mc.player.isSpectator() || !isLocalGrower(mc.player)) {
            return;
        }

        int spores = MushroomClientState.sporePlants();
        int bombs = MushroomClientState.bombPlants();
        int sporeLimit = MushroomConstants.MAX_SPORE_PLANTS;
        int bombLimit = MushroomConstants.MAX_BOMB_PLANTS;

        String[] lines = {
                Component.translatable("hud.fengliang.mushroom.spore", spores, sporeLimit).getString(),
                Component.translatable("hud.fengliang.mushroom.bomb", bombs, bombLimit).getString()
        };
        int[] colors = {
                spores >= sporeLimit ? COLOR_FULL : COLOR_TEXT,
                bombs >= bombLimit ? COLOR_FULL : COLOR_TEXT
        };

        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - BOTTOM_MARGIN;
        int textHeight = mc.font.lineHeight;
        for (int i = 0; i < lines.length; i++) {
            // 底部锚定：最后一行文字底边压在 bottom 上，上面的行按行距往上排。
            int y = bottom - textHeight - (lines.length - 1 - i) * LINE_HEIGHT;
            graphics.drawString(mc.font, lines[i], right - mc.font.width(lines[i]), y, colors[i], true);
        }
    }

    private static boolean isLocalGrower(LocalPlayer player) {
        if (SREClient.gameComponent == null) {
            return false;
        }
        SRERole role = SREClient.gameComponent.getRole(player);
        return role != null && MushroomConstants.ROLE_ID.equals(role.identifier());
    }
}
