package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 录制普通左键攻击，并兜底让满蓄力球棒左键打碎表演者皮套（补齐存活/创造校验）。
 */
@Mixin(Player.class)
public abstract class PlayerAttackMixin {

    @Inject(method = "attack(Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true)
    private void fengliang$recordAttackAndBreakPlayback(Entity target, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        PerformerServerHooks.recordAttack(player);

        Player self = (Player) (Object) this;
        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(player) || player.isCreative());
        if (aliveOrCreative
                && player.getMainHandItem().is(TMMItems.BAT)
                && !player.getCooldowns().isOnCooldown(TMMItems.BAT)
                && self.getAttackStrengthScale(0.5F) >= 1.0F
                && PerformerServerHooks.stopPlaybackByWeaponTarget(
                target, player, GameConstants.DeathReasons.BAT)) {
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    TMMSounds.ITEM_BAT_HIT, SoundSource.PLAYERS, 3.0F, 1.0F);
            ci.cancel();
        }
    }
}
