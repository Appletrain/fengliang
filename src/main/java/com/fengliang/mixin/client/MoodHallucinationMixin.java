package com.fengliang.mixin.client;

import com.fengliang.client.MushroomClientState;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 见手青 / 孢子菇的「强制低 san 视觉」。
 *
 * <p>用户 2026-12-02 口径：不要镜头扰动或反胃，要的是上游<b>低 san 时玩家皮肤与手持物品
 * 闪烁</b>的效果。上游那套视觉只在 {@code isLowerThanMid()} 为真时才启动
 * （{@code clientTick} 填 {@code psychosisItems}，渲染侧三个 mixin 据此替换贴图），
 * 所以这里直接把这个判定短路成 true，等 payload 计时结束自然恢复。
 *
 * <p>只影响本客户端自己的判定，不改任何服务端数值；目标 san 数值本身仍按
 * {@code addMood(-0.25)} 正常下降。
 */
@Mixin(SREPlayerMoodComponent.class)
public abstract class MoodHallucinationMixin {

    @Inject(method = "isLowerThanMid", at = @At("HEAD"), cancellable = true)
    private void fengliang$forceLowSanVisual(CallbackInfoReturnable<Boolean> cir) {
        if (MushroomClientState.isHallucinating()) {
            cir.setReturnValue(true);
        }
    }
}
