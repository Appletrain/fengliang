package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 录制期兜底：球棒左键击杀的补记。
 *
 * <p>上游把 {@code Player.attack} 整个包进了 {@code @WrapMethod}，球棒命中时
 * 那一层直接 {@code killPlayer(BAT)} 并提前返回，原方法体不执行 ——
 * 所以挂在 {@code Player.attack} HEAD 的 {@code recordAttack()} 收不到这次攻击。
 * 这里改从击杀结算入口收口：只要击杀者是正在录制的表演者、死因是 BAT、
 * 主手确实拿着球棒，就补记一条 ATTACK（同 tick 去重）。
 *
 * <p>用 4 参重载是因为 {@code ServerPlayerEntityMixin} 的球棒分支调用的就是它；
 * 5 参重载最终也会转到 4 参，重复触发由去重挡住。
 */
@Mixin(GameUtils.class)
public abstract class GameUtilsKillMixin {

    private static final String FENGLIANG_KILL_PLAYER =
            "killPlayer(Lnet/minecraft/world/entity/player/Player;Z"
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V";

    @Inject(method = FENGLIANG_KILL_PLAYER, at = @At("HEAD"))
    private static void fengliang$recordBatKill(Player victim, boolean showDeathMessage,
            Player killer, ResourceLocation deathReason, CallbackInfo ci) {
        PerformerServerHooks.recordBatKill(killer, deathReason);
    }
}
