package com.fengliang.mixin.client;

import com.fengliang.RoleRuntimeFix;
import com.fengliang.RollerSkaterProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.client.gui.HudMoodRenderer;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.utils.client.betterrender.FakeGuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 本模组角色的左上角心情样式渲染适配。
 *
 * <p>使用 MixinExtras {@link WrapOperation} 在渲染读取点动态覆盖返回值，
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

    @Inject(method = "renderCivilian(Lnet/minecraft/client/gui/Font;Lio/wifi/utils/client/betterrender/FakeGuiGraphics;"
            + "FILio/wifi/starrailexpress/api/SRERole;)V", at = @At("TAIL"))
    private static void fengliang$civilianMoodIcon(Font font, FakeGuiGraphics graphics, float prevMood,
            int color, SRERole role, CallbackInfo ci) {
        if (role == null || !RollerSkaterProvider.ID.equals(role.identifier())) {
            return;
        }
        float mood = HudMoodRenderer.moodRender;
        ResourceLocation sprite = mood < GameConstants.DEPRESSIVE_MOOD_THRESHOLD ? HudMoodRenderer.MOOD_DEPRESSIVE
                : mood < GameConstants.MID_MOOD_THRESHOLD ? HudMoodRenderer.MOOD_MID : HudMoodRenderer.MOOD_HAPPY;
        int left = HudMoodRenderer.BASE_LEFT_X + 4;
        int top = HudMoodRenderer.BASE_TOP_Y + 4;
        graphics.fill(left, top, left + 14, top + 14, 0xFF060A14);
        graphics.blitSprite(sprite, left, top, 14, 14);
    }
}
