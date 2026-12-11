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

/**
 * 让 {@link DreamPlayerComponent} 的 {@code isActiveDream}、{@code activateMaskBerserk}
 * 与 {@code onKillFeedback} 同时认可「更好的 Dream」，保留对局运行中校验与客户端契约。
 */
@Mixin(DreamPlayerComponent.class)
public abstract class DreamBetterDreamMixin {

    @WrapOperation(
            method = {"isActiveDream", "activateMaskBerserk", "onKillFeedback"},
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/cca/SREGameWorldComponent;"
                            + "isRole(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"))
    private static boolean fengliang$recognizeBetterDream(
            SREGameWorldComponent game,
            Player player,
            SRERole role,
            Operation<Boolean> original) {
        if (original.call(game, player, role)) {
            return true;
        }
        if (player == null || player.level().isClientSide()) {
            return false;
        }
        return role == ModRoles.DREAM && BetterDreamProvider.isBetterDream(player);
    }
}
