package com.fengliang.mixin;

import com.fengliang.WindChargeExplosionFlag;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 风弹可以伤害玩家，但不能把玩家打死：
 * 玩家生命值最低保留 1 点；同时校验爆炸线程标记与伤害来源。
 */
@Mixin(Player.class)
public abstract class WindChargePlayerDamageMixin {

    @WrapMethod(method = "hurt")
    private boolean fengliang$capWindChargePlayerDamage(
            DamageSource source,
            float amount,
            Operation<Boolean> original) {
        if (amount > 0.0F
                && (WindChargeExplosionFlag.isActive()
                        || source.is(DamageTypes.WIND_CHARGE)
                        || source.getDirectEntity() instanceof AbstractWindCharge)) {
            Player self = (Player) (Object) this;
            float health = self.getHealth();
            amount = health <= 1.0F ? 0.0F : Math.min(amount, health - 1.0F);
        }
        return original.call(source, amount);
    }
}
