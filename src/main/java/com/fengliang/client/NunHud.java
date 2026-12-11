package com.fengliang.client;

import com.fengliang.NunProvider;
import io.wifi.starrailexpress.api.RolePassive;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.client.SREClient;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.hud.CommonClientHudRenderer;

/**
 * 修女右下角「正在为 XXX 祷告」（对齐 SRE 5.0.0 {@link CommonClientHudRenderer#BOTTOM_RIGHT_HUD_LIFT}，避免与技能面板重叠）。
 */
public final class NunHud {

    private static final int COLOR_TEXT = 0xFFFFF4DC;
    /** 与上游 UnifiedSkillHud 右侧文字边缘对齐（外边距 6px + 内边距 5px）。 */
    private static final int RIGHT_MARGIN = 11;
    public static final int BASE_BOTTOM_MARGIN = 20 + CommonClientHudRenderer.BOTTOM_RIGHT_HUD_LIFT;
    private static final int SKILL_ROW_HEIGHT = 13;
    private static final int SKILL_PANEL_PAD = 5;
    private static final int SKILL_PANEL_GAP = 4;

    private NunHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
    }

    /**
     * 纯逻辑辅助：根据当前角色在 {@code UnifiedSkillHud} 中可见的技能/被动行数计算安全底边距，
     * 使「祷告中：XXX」紧贴技能面板上方显示而不发生垂直重叠。
     */
    public static int computeBottomMargin(int visibleSkillCount, int passiveCount) {
        int rowCount = Math.max(0, visibleSkillCount) + (passiveCount > 0 ? 1 : 0);
        if (rowCount <= 0) {
            return BASE_BOTTOM_MARGIN;
        }
        int skillPanelHeight = rowCount * SKILL_ROW_HEIGHT + SKILL_PANEL_PAD * 2 + (passiveCount > 0 ? 2 : 0);
        return BASE_BOTTOM_MARGIN + skillPanelHeight + SKILL_PANEL_GAP;
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        if (SREClient.gameComponent == null || !SREClient.gameComponent.isRunning()) {
            if (NunClientState.hasTarget()) {
                NunClientState.reset();
            }
            return;
        }
        SRERole role = SREClient.gameComponent.getRole(mc.player);
        if (role == null || !NunProvider.NUN_ID.equals(role.identifier())) {
            if (NunClientState.hasTarget()) {
                NunClientState.reset();
            }
            return;
        }
        if (mc.player.isSpectator() || !NunClientState.hasTarget()) {
            return;
        }
        int visibleSkills = (int) RoleSkill.getDefinitions(role).stream()
                .filter(RoleSkill.Definition::showOnHud)
                .count();
        int passives = RolePassive.getDefinitions(role).size();
        int bottomMargin = computeBottomMargin(visibleSkills, passives);

        Component line = Component.translatable("hud.fengliang.nun.praying", NunClientState.targetName());
        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - bottomMargin;
        int y = bottom - mc.font.lineHeight;
        graphics.drawString(mc.font, line, right - mc.font.width(line), y, COLOR_TEXT, true);
    }
}
