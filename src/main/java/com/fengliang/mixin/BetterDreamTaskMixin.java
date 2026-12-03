package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.role.ModRoles;
import org.agmas.noellesroles.utils.RoleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 更好的 Dream 也继承 Dream 的“喝鸡尾酒获得 USED_BANED”行为。
 *
 * <p>{@code require = 0}：上游改了 {@code drinkCocktail} 里对
 * {@code RoleUtils.isPlayerTheJob} 的调用形态时，本注入最多失效（恢复原版只认 Dream），
 * 不会 InjectionError 把游戏拉崩。
 */
@Mixin(SREPlayerTaskComponent.class)
public abstract class BetterDreamTaskMixin {

    @Redirect(
            method = "drinkCocktail",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/agmas/noellesroles/utils/RoleUtils;"
                            + "isPlayerTheJob(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"),
            require = 0)
    private static boolean fengliang$betterDreamDrink(
            Player player, SRERole role) {
        if (role == ModRoles.DREAM && BetterDreamProvider.isBetterDream(player)) {
            return true;
        }
        return RoleUtils.isPlayerTheJob(player, role);
    }
}
