package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.agmas.noellesroles.content.item.ZeroOneFiveShootPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 零一五手枪独立发包链路的表演者开火录制与皮套击破结算。
 *
 * <p>注入在 {@code receive} 的 {@code TAIL}（仅在通过冷却与持枪校验、完成枪声/弹道/火光广播后到达），
 * 30 格内命中表演者皮套时按 {@code ZERO_ONE_FIVE} 死因破套结算。
 */
@Mixin(ZeroOneFiveShootPayload.Receiver.class)
public abstract class ZeroOneFiveShootPayloadMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lorg/agmas/noellesroles/content/item/ZeroOneFiveShootPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("TAIL"))
    private void fengliang$handleZeroOneFiveShot(ZeroOneFiveShootPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        ServerPlayer player = context.player();
        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(player) || player.isCreative());
        if (!aliveOrCreative) {
            return;
        }
        if (!payload.isAutoSecondShot()) {
            PerformerServerHooks.recordGunShoot(player);
        }
        Entity target = player.serverLevel().getEntity(payload.target());
        if (target instanceof PerformerPuppetEntity puppet
                && puppet.distanceToSqr(player) < 30.0D * 30.0D
                && PerformerPlaybackManager.isPuppet(puppet)) {
            PerformerServerHooks.stopPlaybackByWeaponTarget(
                    puppet, player, GameConstants.DeathReasons.ZERO_ONE_FIVE);
        }
    }
}
