package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 Dream 的组件同时认可“更好的 Dream”。
 */
@Mixin(DreamPlayerComponent.class)
public abstract class DreamBetterDreamMixin {

    @Inject(method = "isActiveDream", at = @At("HEAD"), cancellable = true)
    private void fengliang$recognizeBetterDream(CallbackInfoReturnable<Boolean> cir) {
        DreamPlayerComponent self = (DreamPlayerComponent) (Object) this;
        if (BetterDreamProvider.isBetterDream(self.getPlayer())) {
            cir.setReturnValue(true);
        }
    }

    /**
     * {@code require = 0}：上游改了 {@code onKillFeedback} 里对 {@code isRole} 的调用形态时，
     * 本注入最多失效（更好的 Dream 击杀不触发反馈），不会 InjectionError 把游戏拉崩。
     */
    @Redirect(
            method = "onKillFeedback",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/cca/SREGameWorldComponent;"
                            + "isRole(Lnet/minecraft/world/entity/player/Player;"
                            + "Lio/wifi/starrailexpress/api/SRERole;)Z"),
            require = 0)
    private static boolean fengliang$betterDreamKillFeedback(
            SREGameWorldComponent game, Player player, SRERole role) {
        if (role == ModRoles.DREAM && BetterDreamProvider.isBetterDream(player)) {
            return true;
        }
        return game.isRole(player, role);
    }
}
