package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import io.wifi.starrailexpress.game.ShopContent;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * 更好的 Dream 使用自定义 RoleFactory，v2 的 economy 不会落到 ManagedSRERole 上；
 * 这里直接按角色 ID 返回完整商店，避免落到默认杀手商店。
 */
@Mixin(ShopContent.class)
public abstract class BetterDreamShopMixin {

    @Inject(method = "getShopEntries", at = @At("HEAD"), cancellable = true)
    private static void fengliang$betterDreamShop(
            ResourceLocation role,
            CallbackInfoReturnable<List<ShopEntry>> cir) {
        if (BetterDreamProvider.ID.equals(role)) {
            cir.setReturnValue(BetterDreamProvider.shopEntries());
        }
    }
}
