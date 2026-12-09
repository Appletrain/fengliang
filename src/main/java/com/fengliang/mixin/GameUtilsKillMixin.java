package com.fengliang.mixin;

import com.fengliang.CowardGunCooldown;
import com.fengliang.PerformerServerHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link GameUtils} 通用钩子：
 * <ul>
 *   <li>表演者录制期球棒左键击杀补记（4 参重载与 5 参重载统一在同 tick 去重）；</li>
 *   <li>豁免 {@code addItemCooldowns}（开局 30s 安全期全员物品锁），避免被胆小鬼枪冷却 ×0.5 误减半。</li>
 * </ul>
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

    @WrapMethod(method = "addItemCooldowns(Lnet/minecraft/server/level/ServerLevel;I)V")
    private static void fengliang$exemptSafeTimeItemCooldowns(ServerLevel level, int cooldown,
            Operation<Void> original) {
        CowardGunCooldown.pushExempt();
        try {
            original.call(level, cooldown);
        } finally {
            CowardGunCooldown.popExempt();
        }
    }
}
