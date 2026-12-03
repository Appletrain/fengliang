package com.fengliang.mixin;

import com.fengliang.FengLiangComponents;
import com.fengliang.SedativePlacer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 进食 / 饮用「被下过镇静试剂的食物或饮料」时结算效果。
 *
 * <p>与上游 {@code FoodItemMixin} 一样挂在 {@code Item#finishUsingItem} 的 HEAD：
 * 这是所有可食用 / 可饮用物品（含上游鸡尾酒、原版食物）结束使用的统一入口，
 * 且此时 ItemStack 还在手上，能读到 {@code custom_data} 里的下药标记。
 *
 * <p>镇静效果本身走 {@code SedativePlayerComponent#start}：施加
 * {@code ModEffects.MOOD_DRAIN_IMMUNITY} 药水效果 20 秒，并附带解除胆小鬼恐惧。
 */
@Mixin(Item.class)
public abstract class SedativeFoodMixin {

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void fengliang$applyLacedSedative(ItemStack stack, Level level, LivingEntity living,
            CallbackInfoReturnable<ItemStack> cir) {
        if (level.isClientSide || !(living instanceof ServerPlayer player)) {
            return;
        }
        String applier = SedativePlacer.applierOf(stack);
        if (applier == null) {
            return;
        }
        SedativePlacer.clearLace(stack);
        if (!player.isAlive()) {
            return;
        }
        FengLiangComponents.SEDATIVE.get(player).start(player, null);
    }
}
