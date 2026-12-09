package com.fengliang.mixin.client;

import com.fengliang.RoleRuntimeFix;
import com.fengliang.RollerSkaterProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.client.gui.HudMoodRenderer;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.utils.client.betterrender.FakeGuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 本模组角色的左上角心情样式渲染适配。
 *
 * <p>全部使用 MixinExtras {@link WrapOperation} 在渲染读取点动态覆盖返回值，
 * <b>绝不在渲染线程修改全局共享 {@link SRERole} 单例</b>（避免与集成服线程数据竞争），
 * 同时消除 {@code @Redirect} 冲突风险。
 */
@Mixin(HudMoodRenderer.class)
public abstract class HudMoodTintMixin {

    @WrapOperation(
            method = "renderHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/api/SRERole;getMoodType()Lio/wifi/starrailexpress/api/SRERole$MoodType;"))
    private static MoodType fengliang$resolveMoodType(SRERole role, Operation<MoodType> original) {
        MoodType base = original.call(role);
        if (role == null || !RoleRuntimeFix.isFengLiangRole(role.identifier())) {
            return base;
        }
        if (RollerSkaterProvider.ID.equals(role.identifier())) {
            return MoodType.REAL;
        }
        if (RoleRuntimeFix.wantsNeutralMood(role.identifier())) {
            return MoodType.FAKE;
        }
        if (base != MoodType.FAKE && base != MoodType.REAL) {
            return MoodType.REAL;
        }
        return base;
    }

    @WrapOperation(
            method = "renderHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/api/SRERole;getMoodColor()I"))
    private static int fengliang$resolveMoodColor(SRERole role, Operation<Integer> original) {
        if (role != null && RoleRuntimeFix.wantsNeutralMood(role.identifier())) {
            return RoleRuntimeFix.NEUTRAL_MOOD_PINK;
        }
        return original.call(role);
    }

    @WrapOperation(
            method = "renderCivilian",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/utils/client/betterrender/FakeGuiGraphics;blitSprite"
                            + "(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private static void fengliang$civilianMoodIcon(FakeGuiGraphics graphics, ResourceLocation sprite,
            int x, int y, int width, int height, Operation<Void> original) {
        ResourceLocation actual = sprite;
        SRERole role = fengliang$localRole();
        if (role != null && RollerSkaterProvider.ID.equals(role.identifier())) {
            float mood = HudMoodRenderer.moodRender;
            if (mood < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) {
                actual = HudMoodRenderer.MOOD_DEPRESSIVE;
            } else if (mood < GameConstants.MID_MOOD_THRESHOLD) {
                actual = HudMoodRenderer.MOOD_MID;
            } else {
                actual = HudMoodRenderer.MOOD_HAPPY;
            }
        }
        original.call(graphics, actual, x, y, width, height);
    }

    @Unique
    private static SRERole fengliang$localRole() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || SREClient.gameComponent == null) {
            return null;
        }
        SRERole role = SREClient.gameComponent.getRole(player);
        if (role == null || !RoleRuntimeFix.isFengLiangRole(role.identifier())) {
            return null;
        }
        return role;
    }
}
