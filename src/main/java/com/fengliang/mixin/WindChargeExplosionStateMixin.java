package com.fengliang.mixin;

import com.fengliang.WindChargeExplosionFlag;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 在风弹爆炸的整个实体伤害阶段以可重入 {@code try/finally} 维护线程标记，
 * 杜绝异常或嵌套爆炸导致的标记泄漏。
 */
@Mixin(Explosion.class)
public abstract class WindChargeExplosionStateMixin {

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
}
