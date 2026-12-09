package com.fengliang;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 冰淇淋：吃完后对吃下它的玩家应用随机药水效果；
 * 仅在对局进行中的非创造玩家身上触发金币/心情事件与强制上厕所计数。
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
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
            if (!player.isCreative() && game != null && game.isRunning()) {
                IceCreamBonus.roll(player);
                IceCreamTracker.onEat(player);
            }
        }
        return result;
    }
}
