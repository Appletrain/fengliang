package com.fengliang.mixin;

import net.minecraft.world.entity.Entity;
import com.fengliang.WindChargeExplosionFlag;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 风弹中心处的掉落物原本方向为零、不会被弹开。
 * 这里只在“水平速度仍为零且可见”时补一个随机水平方向 + 轻微上抛，
 * 力度沿用原版爆炸在该位置的距离衰减强度。
 */
@Mixin(Explosion.class)
public abstract class WindChargeCenterKnockbackMixin {

    @WrapMethod(method = "explode")
    private void fengliang$wrapWindChargeExplosion(Operation<Void> original) {
        Explosion self = (Explosion) (Object) this;
        boolean windCharge = self.getDirectSourceEntity() instanceof AbstractWindCharge;
        if (windCharge) {
            WindChargeExplosionFlag.push();
        }
        try {
            original.call();
        } finally {
            if (windCharge) {
                WindChargeExplosionFlag.pop();
            }
        }
    }

    @Inject(method = "finalizeExplosion", at = @At("TAIL"))
    private void fengliang$randomizeCenterItemPush(boolean spawnParticles, CallbackInfo ci) {
        Explosion self = (Explosion) (Object) this;
        Entity source = self.getDirectSourceEntity();
        if (!(source instanceof AbstractWindCharge) || source.level().isClientSide) {
            return;
        }

        double radius = self.radius();
        if (radius <= 0.0D) {
            return;
        }
        Vec3 center = self.center();
        AABB area = new AABB(center, center).inflate(radius + 0.5D);

        for (ItemEntity item : source.level().getEntitiesOfClass(ItemEntity.class, area)) {
            if (item.isRemoved()
                    || item.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D) {
                continue;
            }

            double distance = Math.sqrt(item.distanceToSqr(center));
            if (distance > radius) {
                continue;
            }

            float seen = Explosion.getSeenPercent(center, item);
            if (seen <= 0.0F) {
                continue;
            }

            double strength = Math.max(0.0D, 1.0D - distance / radius) * seen;
            if (strength <= 0.0D) {
                continue;
            }

            double angle = item.getRandom().nextDouble() * Math.PI * 2.0D;
            item.push(Math.cos(angle) * strength, 0.1D, Math.sin(angle) * strength);
        }
    }
}
