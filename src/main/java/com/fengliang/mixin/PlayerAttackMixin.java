package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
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
 * 录制普通左键攻击；并让球棒左键能打碎表演者的回放皮套。
 *
 * <p>枪击与匕首刺走各自的 {@code GunShootPayload$Receiver} /
 * {@code KnifeStabPayload$Receiver}，这里只兜底沿用原版 attack 的近战。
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
        if (player.getMainHandItem().is(TMMItems.BAT)
                && self.getAttackStrengthScale(0.5F) >= 1.0F
                && PerformerServerHooks.stopPlaybackByWeaponTarget(
                target, player, GameConstants.DeathReasons.BAT)) {
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    TMMSounds.ITEM_BAT_HIT, SoundSource.PLAYERS, 3.0F, 1.0F);
            ci.cancel();
        }
    }
}
