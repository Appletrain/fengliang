package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.packet.BanditRevolverShootPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 强盗左轮独立发包链路的表演者开火录制与皮套击破结算。
 *
 * <p>上游 {@code BanditRevolverItem} 发送 {@link BanditRevolverShootPayload} 而不经过
 * {@code GunShootPayload}；注入在通过持枪/冷却校验后的首处 {@code playSound} 之前，
 * 复刻 30 格射程与存活鉴权，保留上游原生枪声、枪口火光与冷却逻辑。
 */
@Mixin(BanditRevolverShootPayload.class)
public abstract class BanditRevolverShootPayloadMixin {

    @Inject(
            method = "extracted(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V",
                    ordinal = 0))
    private static void fengliang$handleBanditShot(ServerPlayer player, Entity target, CallbackInfo ci) {
        if (player == null) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(player) || player.isCreative());
        if (!aliveOrCreative || mainHand.isEmpty() || mainHand.is(ModItems.FAKE_REVOLVER)) {
            return;
        }
        PerformerServerHooks.recordGunShoot(player);
        if (target instanceof PerformerPuppetEntity puppet
                && puppet.distanceToSqr(player) < 30.0D * 30.0D
                && PerformerPlaybackManager.isPuppet(puppet)) {
            PerformerServerHooks.stopPlaybackByWeaponTarget(
                    puppet, player, GameConstants.DeathReasons.REVOLVER);
        }
    }
}
