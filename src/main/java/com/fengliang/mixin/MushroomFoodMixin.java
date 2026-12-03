package com.fengliang.mixin;

import com.fengliang.MushroomLacing;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * 吃下 / 喝下「被混入蘑菇」的食物时结算效果（养菇人）。
 *
 * <p>与 {@link SedativeFoodMixin} 一样挂在 {@code Item#finishUsingItem} 的 HEAD：
 * 这是所有可食用 / 可饮用物品的统一出口，此时 ItemStack 还在手上，能读到
 * {@code custom_data} 里的蘑菇标记。
 *
 * <p>毒蘑菇额外检查 2 分钟失效：下药超过 2 分钟才被取食，标记直接作废、不施加毒。
 */
@Mixin(Item.class)
public abstract class MushroomFoodMixin {

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void fengliang$applyLacedMushroom(ItemStack stack, Level level, LivingEntity living,
            CallbackInfoReturnable<ItemStack> cir) {
        if (level.isClientSide || !(living instanceof ServerPlayer player)) {
            return;
        }
        MushroomLacing.Kind kind = MushroomLacing.kindOf(stack);
        if (kind == null) {
            return;
        }
        if (MushroomLacing.isExpired(stack, level.getGameTime())) {
            MushroomLacing.clearLace(stack);
            return;
        }
        UUID applier = MushroomLacing.applierOf(stack);
        MushroomLacing.clearLace(stack);
        if (!player.isAlive()) {
            return;
        }
        MushroomLacing.apply(player, kind, applier);
    }
}
