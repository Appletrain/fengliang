package com.fengliang.mixin.client;

import com.fengliang.client.CowardClientEffects;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** 胆小鬼危险脉冲时给 FOV 叠一层双峰缩放，保留上游原本的 FOV 计算。 */
@Mixin(GameRenderer.class)
public abstract class CowardFovMixin {

    @WrapMethod(method = "getFov(Lnet/minecraft/client/Camera;FZ)D")
    private double fengliang$cowardFovPulse(Camera camera, float partialTick, boolean useFovSetting,
            Operation<Double> original) {
        double base = original.call(camera, partialTick, useFovSetting);
        return base * CowardClientEffects.getFovPulseMultiplier(partialTick);
    }
}
