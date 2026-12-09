package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 更好的 Dream 也继承 Dream 的“喝鸡尾酒获得 USED_BANED”行为。
 */
@Mixin(SREPlayerTaskComponent.class)
public abstract class BetterDreamTaskMixin {

    @WrapOperation(
            method = "drinkCocktail",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/agmas/noellesroles/utils/RoleUtils;"
                            + "isPlayerTheJob(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"))
    private static boolean fengliang$betterDreamDrink(
            Player player,
            SRERole role,
            Operation<Boolean> original) {
        if (original.call(player, role)) {
            return true;
        }
        return role == ModRoles.DREAM && BetterDreamProvider.isBetterDream(player);
    }
}
