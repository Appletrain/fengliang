package com.fengliang.mixin;

import com.fengliang.WindChargeExplosionFlag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 风弹可以伤害玩家，但不能把玩家打死：
 * 玩家生命值最低保留 1 点；只影响 Player，不影响其他生物。
 */
@Mixin(Player.class)
public abstract class WindChargePlayerDamageMixin {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float fengliang$capWindChargePlayerDamage(float amount) {
        if (!WindChargeExplosionFlag.isActive() || amount <= 0.0F) {
            return amount;
        }
        Player self = (Player) (Object) this;
        float health = self.getHealth();
        if (health <= 1.0F) {
            return 0.0F;
        }
        return Math.min(amount, health - 1.0F);
    }
}
