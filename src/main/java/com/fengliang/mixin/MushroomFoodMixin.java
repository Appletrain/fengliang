package com.fengliang.mixin;

import com.fengliang.MushroomLacing;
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
 * 进食 / 饮用「被混入蘑菇的食物或饮料」时结算效果（养菇人）。
 *
 * <p>使用 {@link WrapOperation} 包裹 {@link LivingEntity#completeUsingItem} 中的
 * {@code ItemStack#finishUsingItem}：在原调用前读取并清除下药 NBT，在原调用结束后再施加效果，
 * 避免 {@code MilkBucketItem#finishUsingItem} 的 {@code removeAllEffects()} 清空未知蘑菇的随机药水效果。
 */
@Mixin(LivingEntity.class)
public abstract class MushroomFoodMixin {

    @WrapOperation(
            method = "completeUsingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack fengliang$applyLacedMushroom(ItemStack stack, Level level, LivingEntity entity,
            Operation<ItemStack> original) {
        MushroomLacing.Kind kind = null;
        UUID applier = null;
        if (!level.isClientSide && entity instanceof ServerPlayer && stack != null && !stack.isEmpty()) {
            MushroomLacing.Kind detected = MushroomLacing.kindOf(stack);
            if (detected != null) {
                if (MushroomLacing.isExpired(stack, level.getGameTime())) {
                    MushroomLacing.clearLace(stack);
                } else {
                    kind = detected;
                    applier = MushroomLacing.applierOf(stack);
                    MushroomLacing.clearLace(stack);
                }
            }
        }
        ItemStack result = original.call(stack, level, entity);
        if (kind != null && entity instanceof ServerPlayer player
                && player.isAlive() && !player.isSpectator()) {
            MushroomLacing.apply(player, kind, applier);
        }
        return result;
    }
}
