package com.fengliang.mixin;

import com.fengliang.WindChargeExplosionFlag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在风弹爆炸的整个实体伤害阶段设置线程标记。
 */
@Mixin(Explosion.class)
public abstract class WindChargeExplosionStateMixin {

    @Inject(method = "explode", at = @At("HEAD"))
    private void fengliang$beginWindChargeExplosion(CallbackInfo ci) {
        // 先无条件复位：若上一次 explode 因异常没走到 RETURN，这里清掉残留，
        // 避免本次普通爆炸被误判成风弹爆炸。
        WindChargeExplosionFlag.reset();
        Explosion self = (Explosion) (Object) this;
        Entity source = self.getDirectSourceEntity();
        if (source instanceof WindCharge) {
            WindChargeExplosionFlag.setActive(true);
        }
    }

    @Inject(method = "explode", at = @At("RETURN"))
    private void fengliang$endWindChargeExplosion(CallbackInfo ci) {
        WindChargeExplosionFlag.setActive(false);
    }
}
