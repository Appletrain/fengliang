package com.fengliang.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.fengliang.PerformerConstants;
import org.agmas.noellesroles.client.NoellesrolesClient;

import java.util.ArrayList;
import java.util.List;

/**
 * 表演者右下角状态块（位置、字体、颜色与上游「更好的 Dream」技能 HUD 同一口径）：
 * <ol>
 *     <li>当前选择玩家：伪装身份的玩家名</li>
 *     <li>按状态切换：冷却剩余秒数 / 按下能力键开始录制 / 录制倒计时 /
 *         按下能力键开始播放 / 播放倒计时</li>
 *     <li>仅在录制或播放中出现的「按能力键提前结束」提示</li>
 * </ol>
 *
 * <p>取自上游 {@code UnifiedSkillHud} 的像素口径：默认字体 + 阴影、行距 13px、
 * 右边缘距屏幕右 6px、最后一行文字底边距屏幕底 20px，整块底部锚定
 * （多出第三行时整体向上长，最底行位置不变）。
 *
 * <p>用 HUD 覆盖层画而不是 actionbar：actionbar 只有一行且会被其它消息顶掉，
 * 多行文字需要稳定的位置。数据由 {@link PerformerClientState} 提供。
 */
public final class PerformerHud {

    /** 上游 {@code UnifiedSkillHud.TEXT}：正文米白。 */
    private static final int COLOR_TEXT = 0xFFFFF4DC;
    /** 上游 {@code UnifiedSkillHud.MUTED}：次要提示灰。 */
    private static final int COLOR_MUTED = 0xFF9E8B6E;
    /** 上游 {@code UnifiedSkillHud.GOLD}：强调金（录制中 / 播放中）。 */
    private static final int COLOR_GOLD = 0xFFD4AF37;
    /** 上游 {@code UnifiedSkillHud.GREEN}：就绪绿（可录制 / 可播放）。 */
    private static final int COLOR_GREEN = 0xFF72C17B;
    /** 上游 {@code UnifiedSkillHud.BLUE}：冷却蓝。 */
    private static final int COLOR_BLUE = 0xFF5EB7D8;

    /** 文本块右边缘到屏幕右边缘的距离（同上游 6px）。 */
    private static final int RIGHT_MARGIN = 6;
    /** 最后一行文字底边到屏幕底边的距离（同上游 20px）。 */
    private static final int BOTTOM_MARGIN = 20;
    /** 行距（同上游 ROW_H = 13）。 */
    private static final int LINE_HEIGHT = 13;

    private PerformerHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> render(graphics));
        // §9.4 旁观标签：旁观/创造视角的「[皮套]」附加行（伪装名由上游 RoleNameRenderer 画）。
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> renderPuppetLabels(graphics));
    }

    /**
     * 右下角状态块。行数随状态在 2~3 之间变化，整块底部锚定：
     * 最后一行永远贴在「屏幕底 − 20px」，多出第三行时上面的行整体上移。
     *
     * <p>状态优先级与服务端 {@code PerformerProvider.handleAbility} 完全一致：
     * 播放中 → 录制中 → 有录像可播 → 冷却 → 可录制。否则会出现「明明按了键却在播录像，
     * HUD 却提示去录制」的错位。
     */
    private static void render(GuiGraphics graphics) {
        if (!PerformerClientState.performer) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        String key = abilityKeyLabel();
        List<String> lines = new ArrayList<>(3);
        List<Integer> colors = new ArrayList<>(3);

        // 第一行：当前伪装目标。
        String target = PerformerClientState.targetName;
        lines.add("当前选择玩家:" + (target == null || target.isBlank() ? "未选择" : target));
        colors.add(COLOR_TEXT);

        // 第二行：状态说明。
        int recordSeconds = PerformerClientState.recordSeconds;
        int playbackSeconds = PerformerClientState.playbackSeconds;
        if (recordSeconds > 0) {
            lines.add("录制中，剩余 " + recordSeconds + " 秒后结束");
            colors.add(COLOR_GOLD);
        } else if (playbackSeconds > 0) {
            lines.add("播放中，剩余 " + playbackSeconds + " 秒后结束");
            colors.add(COLOR_GOLD);
        } else if (PerformerClientState.hasReadyRecording) {
            lines.add("按下 " + key + " 键以进行播放");
            colors.add(COLOR_GREEN);
        } else if (PerformerClientState.cooldownSeconds > 0) {
            lines.add("能力在 " + PerformerClientState.cooldownSeconds + " 秒后可用");
            colors.add(COLOR_BLUE);
        } else {
            lines.add("按下 " + key + " 键以进行录制");
            colors.add(COLOR_GREEN);
        }

        // 第三行：只在录制 / 播放中出现的「提前结束」提示。
        if (recordSeconds > 0) {
            lines.add("按下 " + key + " 键以提前结束录制");
            colors.add(COLOR_MUTED);
        } else if (playbackSeconds > 0) {
            lines.add("按下 " + key + " 键以提前结束播放");
            colors.add(COLOR_MUTED);
        }

        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - BOTTOM_MARGIN;
        int lineHeight = LINE_HEIGHT;
        int textHeight = mc.font.lineHeight;
        int count = lines.size();
        for (int i = 0; i < count; i++) {
            String line = lines.get(i);
            // 底部锚定：最后一行文字底边压在 bottom 上，其余行按行距往上排。
            int y = bottom - textHeight - (count - 1 - i) * lineHeight;
            graphics.drawString(mc.font, line, right - mc.font.width(line), y, colors.get(i), true);
        }
    }

    /**
     * 能力键显示名。表演者不新增按键，直接用上游默认能力键（G）；
     * 客户端入口初始化时序不确定，取不到时退回字面 "G"，避免 HUD 出现空字符串。
     */
    private static String abilityKeyLabel() {
        KeyMapping ability = NoellesrolesClient.abilityBind;
        if (ability == null) {
            return "G";
        }
        String label = ability.getTranslatedKeyMessage().getString();
        return label == null || label.isBlank() ? "G" : label;
    }

    /**
     * §9.4 旁观标签：仅当本地玩家处于旁观 / 创造模式时，在本模组的皮套头顶上方绘制职业色的
     * 「[皮套]」标签，供观战与回放调试识别。伪装名本身由上游 {@code RoleNameRenderer} 绘制
     * （{@code RENDER_PUPPETEER} 已放行给所有视角）。
     *
     * <p>投影用相机位姿把皮套头顶的世界坐标换算到屏幕坐标；在相机背后或超出视锥时跳过。
     * 本方法只读，每帧运行，对普通生存玩家（含表演者本人）无副作用。</p>
     */
    private static void renderPuppetLabels(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.player.LocalPlayer viewer = mc.player;
        if (viewer == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        // 仅旁观 / 创造视角显示 [皮套] 标签；普通生存玩家（含表演者本人）看不到。
        if (!viewer.isSpectator() && !viewer.isCreative()) {
            return;
        }
        net.minecraft.client.Camera camera = mc.gameRenderer.getMainCamera();
        net.minecraft.world.phys.Vec3 camPos = camera.getPosition();
        org.joml.Quaternionf rot = new org.joml.Quaternionf(camera.rotation());
        rot.conjugate();
        // 用固定默认 FOV 近似投影（GameRenderer.getFov / Options.fov 均非公开，且本标签为旁观/调试用途，位置近似即可）。
        double fovY = Math.toRadians(70.0);
        double tanHalf = Math.tan(fovY / 2.0);
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        float aspect = (float) w / (float) h;
        String label = "[皮套]";
        for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof org.agmas.noellesroles.content.entity.PuppeteerBodyEntity puppet)
                    || !PerformerConstants.isFengLiangPuppet(puppet)) {
                continue;
            }
            net.minecraft.world.phys.Vec3 head = entity.position().add(0.0D, entity.getBbHeight() + 0.9D, 0.0D);
            org.joml.Vector3f rel = new org.joml.Vector3f(
                    (float) (head.x - camPos.x),
                    (float) (head.y - camPos.y),
                    (float) (head.z - camPos.z));
            rel.rotate(rot);
            if (rel.z >= -0.05F) {
                continue; // 在相机背后或过于贴近
            }
            float dist = -rel.z;
            double ndcX = (rel.x / dist) / (tanHalf * aspect);
            double ndcY = (rel.y / dist) / tanHalf;
            if (ndcX < -1.0 || ndcX > 1.0 || ndcY < -1.0 || ndcY > 1.0) {
                continue; // 超出视锥
            }
            int sx = (int) ((ndcX * 0.5 + 0.5) * w);
            int sy = (int) ((0.5 - ndcY * 0.5) * h);
            graphics.drawCenteredString(mc.font, label, sx, sy, PerformerConstants.ROLE_COLOR);
        }
    }
}
