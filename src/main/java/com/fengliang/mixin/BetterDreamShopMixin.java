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
 * 「更好的 Dream」商店的兜底入口。
 *
 * <p>{@link BetterDreamProvider} 自己已经用自定义 RoleFactory + {@code getShopEntries()}
 * 覆写返回完整商店，正常路径不经过这里。这条注入只处理一种退化情形：
 * 上游 v2 的 economy 走 {@code ShopContent} 的角色 ID 查表，一旦没落到
 * {@code ManagedSRERole} 上，玩家就会看到<b>默认杀手商店</b>（无法购买 Dream 专属道具）。
 * 这里按角色 ID 直接返回同一份 {@code shopEntries()}，两处取值同源，重复命中也不会不一致。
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
