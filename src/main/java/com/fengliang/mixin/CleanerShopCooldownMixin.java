package com.fengliang.mixin;

import com.fengliang.CleanerProvider;
import com.fengliang.ModItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 将清洁工扫帚（15s 使用冷却）与裹尸袋（60s 使用冷却）从商店购买冷却门控中解耦：
 * 商店能否购买只由对应 ShopEntry（扫帚无购买冷却、裹尸袋 30s 购买冷却）决定，
 * 避免使用一次工具就把商店按钮一并锁死。
 */
@Mixin(SREPlayerShopComponent.class)
public abstract class CleanerShopCooldownMixin {

    @Shadow
    @Final
    private Player player;

    @WrapOperation(
            method = "tryBuy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/Item;)Z"))
    private boolean fengliang$exemptCleanerUseCooldownFromShop(
            ItemCooldowns cooldowns,
            Item item,
            Operation<Boolean> original) {
        if (CleanerProvider.isLocalCleaner(this.player)
                && (item == ModItems.STRAW_BROOM || item == TMMItems.BODY_BAG)) {
            return false;
        }
        return original.call(cooldowns, item);
    }
}
