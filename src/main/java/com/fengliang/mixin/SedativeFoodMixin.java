package com.fengliang.mixin;

import com.fengliang.FengLiangComponents;
import com.fengliang.SedativePlacer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.UUID;

/**
 * 进食 / 饮用「被下过镇静试剂的食物或饮料」时结算效果。
 *
 * <p>使用 {@link WrapOperation} 包裹 {@link LivingEntity#completeUsingItem} 中的
 * {@code ItemStack#finishUsingItem}：在原调用前读取并清除食物 NBT，在原调用结束后再施加镇静效果，
 * 既完整覆盖 {@code PotionItem} 与 {@code MilkBucketItem}，又避免牛奶桶的 {@code removeAllEffects()}
 * 立刻清除刚施加的 20 秒免疫心情掉落效果。
 */
@Mixin(LivingEntity.class)
public abstract class SedativeFoodMixin {

    @WrapOperation(
            method = "completeUsingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack fengliang$applyLacedSedative(ItemStack stack, Level level, LivingEntity entity,
            Operation<ItemStack> original) {
        UUID applierUuid = null;
        boolean laced = false;
        if (!level.isClientSide && entity instanceof ServerPlayer
                && stack != null && !stack.isEmpty() && SedativePlacer.isLaced(stack)) {
            applierUuid = SedativePlacer.applierUuidOf(stack);
            SedativePlacer.clearLace(stack);
            laced = true;
        }
        ItemStack result = original.call(stack, level, entity);
        if (laced && entity instanceof ServerPlayer player
                && player.isAlive() && !player.isSpectator()) {
            FengLiangComponents.SEDATIVE.get(player).start(player, applierUuid);
        }
        return result;
    }
}
