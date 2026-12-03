package com.fengliang;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 冰淇淋：吃完后对吃下它的玩家应用完整随机效果池。
 *
 * <p>只在实际完成进食时触发，不区分来源（商店、/give、创造模式等）。
 */
public final class IceCreamItem extends Item {

    public IceCreamItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) {
            IceCreamEffects.applyRandom(player);
            IceCreamBonus.roll(player);
            IceCreamTracker.onEat(player);
        }
        return result;
    }
}
