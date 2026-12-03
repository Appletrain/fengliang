package com.fengliang.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.agmas.noellesroles.content.item.DreamMaceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 Dream 重锤真正吃到原版「风暴」附魔。
 *
 * <p>原版风暴是数据驱动的 {@code post_attack} 效果，由 {@code Player.attack} 在命中后触发；
 * 但 SRE 的 {@code ServerPlayerEntityMixin.attack} 会把持 {@code LeftClickHurtable} 武器的
 * 攻击整体接管并取消原版流程，因此只挂附魔不会产生击飞。这里在 Dream 重锤坠击命中、
 * 清空摔落高度之前手动走一遍原版 {@code post_attack}，触发条件（下落 ≥ 1.5 格）与原版一致。
 *
 * <p>伤害本身仍由 {@link DreamMaceItem#onServerAttack} 扣虚拟血量，这里不参与伤害计算。
 */
@Mixin(DreamMaceItem.class)
public abstract class DreamMaceWindBurstMixin {

    @Inject(
            method = "onServerAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;resetFallDistance()V",
                    shift = At.Shift.BEFORE))
    private void fengliang$triggerWindBurst(ServerPlayer attacker, ServerPlayer target,
            ItemStack mainhandItem, CallbackInfoReturnable<Boolean> cir) {
        if (!(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        // 此时 attacker.fallDistance 仍是坠击高度，风暴的原版触发条件才能通过。
        EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, target,
                attacker.damageSources().playerAttack(attacker), mainhandItem);
    }
}
