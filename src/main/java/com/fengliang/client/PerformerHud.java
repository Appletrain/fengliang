package com.fengliang.client;

import com.fengliang.PerformerConstants;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.client.NoellesrolesClient;
import org.agmas.noellesroles.client.hud.CommonClientHudRenderer;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * 表演者右下角状态块与旁观/创造视角「[皮套]」标签（国际化、插值、真实 FOV、对齐 SRE 5.0.0 右下角抬升）。
 */
public final class PerformerHud {

    private static final int COLOR_TEXT = 0xFFFFF4DC;
    private static final int COLOR_MUTED = 0xFF9E8B6E;
    private static final int COLOR_GOLD = 0xFFD4AF37;
    private static final int COLOR_GREEN = 0xFF72C17B;
    private static final int COLOR_BLUE = 0xFF5EB7D8;

    private static final int RIGHT_MARGIN = 6;
    public static final int BOTTOM_MARGIN = 20 + CommonClientHudRenderer.BOTTOM_RIGHT_HUD_LIFT;
    private static final int LINE_HEIGHT = 13;

    private PerformerHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((graphics, deltaTracker) -> {
            render(graphics);
            renderPuppetLabels(graphics, deltaTracker);
        });
    }

    private static void render(GuiGraphics graphics) {
        if (!PerformerClientState.performer) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }

        String key = abilityKeyLabel();
        List<Component> lines = new ArrayList<>(3);
        List<Integer> colors = new ArrayList<>(3);

        String target = PerformerClientState.targetName;
        Component targetLabel = (target == null || target.isBlank())
                ? Component.translatable("hud.fengliang.performer.target_none")
                : Component.literal(target);
        lines.add(Component.translatable("hud.fengliang.performer.target", targetLabel));
        colors.add(COLOR_TEXT);

        int recordSeconds = PerformerClientState.recordSeconds;
        int playbackSeconds = PerformerClientState.playbackSeconds;
        if (recordSeconds > 0) {
            lines.add(Component.translatable("hud.fengliang.performer.recording", recordSeconds));
            colors.add(COLOR_GOLD);
        } else if (playbackSeconds > 0) {
            lines.add(Component.translatable("hud.fengliang.performer.playing", playbackSeconds));
            colors.add(COLOR_GOLD);
        } else if (PerformerClientState.hasReadyRecording) {
            lines.add(Component.translatable("hud.fengliang.performer.ready_play", key));
            colors.add(COLOR_GREEN);
        } else if (PerformerClientState.cooldownSeconds > 0) {
            lines.add(Component.translatable("hud.fengliang.performer.cooldown", PerformerClientState.cooldownSeconds));
            colors.add(COLOR_BLUE);
        } else {
            lines.add(Component.translatable("hud.fengliang.performer.ready_record", key));
            colors.add(COLOR_GREEN);
        }

        if (recordSeconds > 0) {
            lines.add(Component.translatable("hud.fengliang.performer.stop_record", key));
            colors.add(COLOR_MUTED);
        } else if (playbackSeconds > 0) {
            lines.add(Component.translatable("hud.fengliang.performer.stop_play", key));
            colors.add(COLOR_MUTED);
        }

        int right = mc.getWindow().getGuiScaledWidth() - RIGHT_MARGIN;
        int bottom = mc.getWindow().getGuiScaledHeight() - BOTTOM_MARGIN;
        int textHeight = mc.font.lineHeight;
        int count = lines.size();
        for (int i = 0; i < count; i++) {
            Component line = lines.get(i);
            int y = bottom - textHeight - (count - 1 - i) * LINE_HEIGHT;
            graphics.drawString(mc.font, line, right - mc.font.width(line), y, colors.get(i), true);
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

    private static void renderPuppetLabels(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer viewer = mc.player;
        if (viewer == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        if (!viewer.isSpectator() && !viewer.isCreative()) {
            return;
        }
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.getPosition();
        Quaternionf rot = new Quaternionf(camera.rotation());
        rot.conjugate();
        double fovDeg = Math.max(30.0D, Math.min(110.0D, mc.options.fov().get()));
        double tanHalf = Math.tan(Math.toRadians(fovDeg) / 2.0D);
        float aspect = (float) w / (float) h;
        Component label = Component.translatable("hud.fengliang.performer.puppet_label");
        int color = 0xFF000000 | PerformerConstants.ROLE_COLOR;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof PuppeteerBodyEntity puppet)
                    || !PerformerConstants.isFengLiangPuppet(puppet)) {
                continue;
            }
            Vec3 head = entity.getPosition(partialTick).add(0.0D, entity.getBbHeight() + 0.9D, 0.0D);
            Vector3f rel = new Vector3f(
                    (float) (head.x - camPos.x),
                    (float) (head.y - camPos.y),
                    (float) (head.z - camPos.z));
            rel.rotate(rot);
            if (rel.z >= -0.05F) {
                continue;
            }
            float dist = -rel.z;
            double ndcX = (rel.x / dist) / (tanHalf * aspect);
            double ndcY = (rel.y / dist) / tanHalf;
            if (ndcX < -1.0D || ndcX > 1.0D || ndcY < -1.0D || ndcY > 1.0D) {
                continue;
            }
            int sx = (int) ((ndcX * 0.5D + 0.5D) * w);
            int sy = (int) ((0.5D - ndcY * 0.5D) * h);
            graphics.drawCenteredString(mc.font, label, sx, sy, color);
        }
    }
}
