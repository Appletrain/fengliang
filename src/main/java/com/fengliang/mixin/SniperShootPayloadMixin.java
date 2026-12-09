package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.content.item.SniperRifleItem;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.network.original.SniperShootPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 狙击枪开火录制 + 狙击击破表演者皮套。
 *
 * <p>上游狙击枪独立走 {@link SniperShootPayload} 而不经过 {@code GunShootPayload}；
 * 本 Mixin 在校验冷却、持枪与弹药后补记 {@code SNIPER_SHOOT} 并在命中皮套时触发破套结算，
 * 不取消原方法，以便上游正常完成扣弹药、枪声、火光与冷却。
 */
@Mixin(SniperShootPayload.Receiver.class)
public abstract class SniperShootPayloadMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lio/wifi/starrailexpress/network/original/SniperShootPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("HEAD"))
    private void fengliang$handleSniperShoot(SniperShootPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        if (payload.action() != SniperShootPayload.Action.SHOOT) {
            return;
        }
        ServerPlayer player = context.player();
        if (player.isSpectator() || !player.isAlive()
                || (!GameUtils.isPlayerAliveAndSurvival(player) && !player.isCreative())) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.is(TMMItems.SNIPER_RIFLE)
                || player.getCooldowns().isOnCooldown(mainHand.getItem())
                || SniperRifleItem.getAmmoCount(mainHand) <= 0) {
            return;
        }
        PerformerServerHooks.recordSniperShoot(player);

        Entity target = player.serverLevel().getEntity(payload.targetOrShooterId());
        if (target instanceof PerformerPuppetEntity puppet
                && puppet.distanceTo(player) < 200.0D
                && PerformerPlaybackManager.isPuppet(puppet)) {
            PerformerServerHooks.stopPlaybackByWeaponTarget(
                    puppet, player, GameConstants.DeathReasons.SNIPER_RIFLE);
        }
    }
}
