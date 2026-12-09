package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 Dream 的组件同时认可“更好的 Dream”，保持客户端 {@code isActiveDream() == false} 契约。
 */
@Mixin(DreamPlayerComponent.class)
public abstract class DreamBetterDreamMixin {

    @Inject(method = "isActiveDream", at = @At("HEAD"), cancellable = true)
    private void fengliang$recognizeBetterDream(CallbackInfoReturnable<Boolean> cir) {
        DreamPlayerComponent self = (DreamPlayerComponent) (Object) this;
        Player player = self.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        if (BetterDreamProvider.isBetterDream(player)) {
            cir.setReturnValue(true);
        }
    }

    @WrapOperation(
            method = "onKillFeedback",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/cca/SREGameWorldComponent;"
                            + "isRole(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"))
    private static boolean fengliang$betterDreamKillFeedback(
            SREGameWorldComponent game,
            Player player,
            SRERole role,
            Operation<Boolean> original) {
        if (original.call(game, player, role)) {
            return true;
        }
        return role == ModRoles.DREAM && BetterDreamProvider.isBetterDream(player);
    }
}
