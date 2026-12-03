package com.fengliang.mixin;

import com.fengliang.CottonCarrierProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让棉花搬运工吃下熟鸡肉 / 西瓜片时获得速度 I（与其他来源共用叠加规则）。
 *
 * <p>注入 {@code Player#eat}，只在真正完成进食时触发；不拦截、不修改返回值。
 * 原版食物没有自定义 {@code Item#finishUsingItem}，因此只能在这一层检测。
 */
@Mixin(Player.class)
public abstract class PlayerEatMixin {

    @Inject(
            method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"))
    private void fengliang$onCottonCarrierEat(Level level, ItemStack food, FoodProperties properties,
            CallbackInfoReturnable<ItemStack> cir) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        if (food.is(Items.COOKED_CHICKEN) || food.is(Items.MELON_SLICE)) {
            CottonCarrierProvider.onEat(player);
        }
    }
}
