package com.fengliang.mixin.client;

import com.fengliang.client.CowardClientEffects;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 胆小鬼持枪时的第一人称相机抖动（钳制俯仰角防止倒转）。 */
@Mixin(Camera.class)
public abstract class CowardCameraMixin {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract float getXRot();

    @Shadow
    public abstract Vec3 getPosition();

    @Inject(
            method = "setup(Lnet/minecraft/world/level/BlockGetter;"
                    + "Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("RETURN"))
    private void fengliang$applyCowardShake(BlockGetter area, Entity focusedEntity,
            boolean thirdPerson, boolean inverseView, float partialTick, CallbackInfo ci) {
        if (thirdPerson) {
            return;
        }
        CowardClientEffects.CameraOffset offset =
                CowardClientEffects.getCameraOffset(focusedEntity);
        if (offset.isZero()) {
            return;
        }
        float clampedPitch = Mth.clamp(this.getXRot() + offset.pitchDegrees(), -90.0F, 90.0F);
        this.setRotation(this.getYRot() + offset.yawDegrees(), clampedPitch);
        this.setPosition(this.getPosition().add(offset.positionOffset()));
    }
}
