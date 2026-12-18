package com.fengliang.mixin;

import com.fengliang.CowardGunCooldown;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ServerItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 胆小鬼与镇静试剂「所有枪冷却 × 0.5」的统一收口点（两者互斥、不叠乘）。
 *
 * <p>直接通过 {@link ServerItemCooldowns#player} 读取真实 {@code ServerPlayer}，
 * 无需 {@code ThreadLocal}，既零泄漏又能自动覆盖不走 {@code GunShootPayload} 的全部枪械
 * （如狙击枪、匪徒左轮、处刑枪、015 枪等）。
 */
@Mixin(ItemCooldowns.class)
public abstract class ItemCooldownsMixin {

    @WrapMethod(method = "addCooldown(Lnet/minecraft/world/item/Item;I)V")
    private void fengliang$scaleCowardGunCooldown(Item item, int ticks, Operation<Void> original) {
        int scaled = ticks;
        if ((Object) this instanceof ServerItemCooldowns cooldowns) {
            scaled = CowardGunCooldown.scale(cooldowns.player, ticks, item);
        }
        original.call(item, scaled);
    }
}
