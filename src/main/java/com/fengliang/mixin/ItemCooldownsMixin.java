package com.fengliang.mixin;

import com.fengliang.CowardGunCooldown;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 胆小鬼「所有枪冷却 = 正常冷却 × 0.5」的收口点。
 *
 * <p>上游枪击在 {@code GunShootPayload$Receiver} 里统一写
 * {@code player.getCooldowns().addCooldown(item, GameConstants.ITEM_COOLDOWNS...)}；
 * {@code GunShootPayloadMixin} 在包处理期间把当前射手放进 ThreadLocal，
 * 这里在冷却真正写入的那一刻缩放 tick，因此能覆盖全部枪械而不必逐个改包接收器。
 * 镇静试剂生效时再叠乘一次 0.5（参考源码行为）。
 */
@Mixin(ItemCooldowns.class)
public abstract class ItemCooldownsMixin {

    @WrapMethod(method = "addCooldown(Lnet/minecraft/world/item/Item;I)V")
    private void fengliang$scaleCowardGunCooldown(Item item, int ticks, Operation<Void> original) {
        original.call(item, CowardGunCooldown.scale(ticks, item));
    }
}
