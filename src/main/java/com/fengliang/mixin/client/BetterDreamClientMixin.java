package com.fengliang.mixin.client;

import com.fengliang.BetterDreamProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.dream.client.DreamClientHandler;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 更好的 Dream 狂暴时也播放 Dream 追杀音乐。
 */
@Environment(EnvType.CLIENT)
@Mixin(DreamClientHandler.class)
public abstract class BetterDreamClientMixin {

    @WrapOperation(
            method = "isAnyDreamBerserk",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/cca/SREGameWorldComponent;"
                            + "isRole(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"))
    private static boolean fengliang$betterDreamBerserk(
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
