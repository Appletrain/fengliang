package com.fengliang.client;

import com.fengliang.MushroomConstants;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.client.SREClient;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.hud.CommonClientHudRenderer;

/**
 * 养菇人右下角「已种植」计数（对齐 SRE 5.0.0 {@link CommonClientHudRenderer#BOTTOM_RIGHT_HUD_LIFT}）。
 */
public final class MushroomGrowerHud {

    /** 上游 {@code UnifiedSkillHud.TEXT}：正文米白。 */
    private static final int COLOR_TEXT = 0xFFFFF4DC;
    /** 已满：橙红，提示「再种也种不下了」。 */
    private static final int COLOR_FULL = 0xFFD86A6A;

    private static final int RIGHT_MARGIN = 6;
    public static final int BOTTOM_MARGIN = 20 + CommonClientHudRenderer.BOTTOM_RIGHT_HUD_LIFT;
    private static final int LINE_HEIGHT = 13;

    private MushroomGrowerHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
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
