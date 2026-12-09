package com.fengliang.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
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
 * 让 Dream 重锤真正吃到原版「风暴」附魔（含最后一击碎裂时）。
 *
 * <p>先在 {@code hurtAndBreak} 扣耐久前对重锤做一次浅拷贝快照，
 * 再在坠击命中清空摔落高度前用该快照调用原版 {@code post_attack}，
 * 避免最后 1 点耐久打碎后因 {@code mainhandItem.isEmpty()} 丢失风暴附魔效果。
 */
@Mixin(DreamMaceItem.class)
public abstract class DreamMaceWindBurstMixin {

    @Inject(
            method = "onServerAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
                    shift = At.Shift.BEFORE))
    private void fengliang$snapshotMaceBeforeBreak(
            ServerPlayer attacker,
            ServerPlayer target,
            ItemStack mainhandItem,
            CallbackInfoReturnable<Boolean> cir,
            @Share("maceSnapshot") LocalRef<ItemStack> maceSnapshot) {
        maceSnapshot.set(mainhandItem.copy());
    }

    @Inject(
            method = "onServerAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;resetFallDistance()V",
                    shift = At.Shift.BEFORE))
    private void fengliang$triggerWindBurst(
            ServerPlayer attacker,
            ServerPlayer target,
            ItemStack mainhandItem,
            CallbackInfoReturnable<Boolean> cir,
            @Share("maceSnapshot") LocalRef<ItemStack> maceSnapshot) {
        if (!(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack weapon = maceSnapshot.get();
        if (weapon == null || weapon.isEmpty()) {
            weapon = mainhandItem;
        }
        if (weapon.isEmpty()) {
            return;
        }
        // 此时 attacker.fallDistance 仍是坠击高度，风暴的原版触发条件才能通过。
        EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, target,
                attacker.damageSources().playerAttack(attacker), weapon);
    }
}
