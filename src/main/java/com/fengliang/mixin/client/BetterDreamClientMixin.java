package com.fengliang.mixin.client;

import com.fengliang.BetterDreamProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.dream.client.DreamClientHandler;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 更好的 Dream 狂暴时也播放 Dream 追杀音乐。
 */
@Mixin(DreamClientHandler.class)
public abstract class BetterDreamClientMixin {

    @Redirect(
            method = "isAnyDreamBerserk",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/cca/SREGameWorldComponent;"
                            + "isRole(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"))
    private static boolean fengliang$betterDreamBerserk(
            SREGameWorldComponent game, Player player, SRERole role) {
        if (role == ModRoles.DREAM && BetterDreamProvider.isBetterDream(player)) {
            return true;
        }
        return game.isRole(player, role);
    }
}
