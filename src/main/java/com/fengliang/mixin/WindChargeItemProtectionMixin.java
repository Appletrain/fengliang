package com.fengliang.mixin;

import com.fengliang.WindChargeExplosionFlag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 风弹爆炸不会伤害/摧毁地上的掉落物。
 *
 * <p>只拦截来源为 WindCharge 的伤害，其他爆炸仍然可以正常摧毁掉落物。
 */
@Mixin(ItemEntity.class)
public abstract class WindChargeItemProtectionMixin {

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void fengliang$protectItemFromWindCharge(
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (WindChargeExplosionFlag.isActive()
                || source.is(DamageTypes.WIND_CHARGE)
                || source.getDirectEntity() instanceof WindCharge
                || source.getEntity() instanceof WindCharge) {
            cir.setReturnValue(false);
        }
    }
}
