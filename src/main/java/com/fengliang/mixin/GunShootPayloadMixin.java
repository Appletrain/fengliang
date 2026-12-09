package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.SREDataComponentTypes;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import io.wifi.starrailexpress.network.PacketTracker;
import io.wifi.starrailexpress.network.original.GunShootPayload;
import io.wifi.starrailexpress.network.original.ShootMuzzleS2CPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.content.item.SheriffRevolverItem;
import org.agmas.noellesroles.init.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 表演者枪击录制 + 皮套受枪击权威校验。
 *
 * <p>优先级 900（早于上游默认 1000 的 {@code PuppeteerBodyGunPayloadMixin}），
 * 对 {@link PerformerPuppetEntity} 强制校验存活/持枪/装弹/未用尽/冷却/30 格射程，
 * 并在有效命中时完整还原击锤声、枪声、枪口火光、弹药消耗与冷却，
 * 杜绝未鉴权跨图破皮套刷钱与空枪录枪漏洞。
 */
@Mixin(value = GunShootPayload.Receiver.class, priority = 900)
public abstract class GunShootPayloadMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lio/wifi/starrailexpress/network/original/GunShootPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("HEAD"), cancellable = true)
    private void fengliang$validateAndHandleGunShot(GunShootPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        ServerPlayer player = context.player();
        ItemStack mainHand = player.getMainHandItem();

        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(player) || player.isCreative());
        boolean hasGun = !mainHand.isEmpty()
                && mainHand.is(TMMItemTags.GUNS)
                && !mainHand.is(ModItems.FAKE_REVOLVER);
        boolean notOnCooldown = hasGun && !player.getCooldowns().isOnCooldown(mainHand.getItem());
        boolean sheriffReady = !mainHand.is(ModItems.SHERIFF_REVOLVER)
                || SheriffRevolverItem.isLoaded(mainHand);
        boolean derringerReady = !mainHand.is(TMMItems.DERRINGER)
                || !Boolean.TRUE.equals(mainHand.getOrDefault(SREDataComponentTypes.USED, false));
        boolean validShot = aliveOrCreative && hasGun && notOnCooldown && sheriffReady && derringerReady;

        if (validShot) {
            PerformerServerHooks.recordGunShoot(player);
        }

        Entity target = player.serverLevel().getEntity(payload.target());
        if (!(target instanceof PerformerPuppetEntity puppet)) {
            return;
        }
        // 目标是本模组皮套：拦截后续上游 PuppeteerBodyGunPayloadMixin，避免未鉴权/超距穿透。
        if (!validShot || puppet.distanceToSqr(player) >= 30.0D * 30.0D
                || !PerformerPlaybackManager.isPuppet(puppet)) {
            ci.cancel();
            return;
        }

        if (!player.isCreative()) {
            if (mainHand.is(ModItems.SHERIFF_REVOLVER)) {
                SheriffRevolverItem.markEmpty(mainHand);
            } else if (mainHand.is(TMMItems.DERRINGER)) {
                mainHand.set(SREDataComponentTypes.USED, true);
            }
        }

        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                TMMSounds.ITEM_REVOLVER_CLICK, SoundSource.PLAYERS, 0.5F,
                1.0F + player.getRandom().nextFloat() * 0.1F - 0.05F);

        ResourceLocation deathReason = mainHand.is(TMMItems.DERRINGER)
                ? GameConstants.DeathReasons.DERRINGER
                : (mainHand.is(ModItems.EXECUTIONER_GUN)
                        ? GameConstants.DeathReasons.EXECUTE
                        : GameConstants.DeathReasons.GUN_SHOT);
        PerformerServerHooks.stopPlaybackByWeaponTarget(puppet, player, deathReason);

        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F,
                1.0F + player.getRandom().nextFloat() * 0.1F - 0.05F);
        for (ServerPlayer tracking : PlayerLookup.tracking(player)) {
            PacketTracker.sendToClient(tracking, new ShootMuzzleS2CPayload(player.getId()));
        }
        PacketTracker.sendToClient(player, new ShootMuzzleS2CPayload(player.getId()));

        if (!player.isCreative() && mainHand.is(TMMItemTags.COOLDOWN_GUNS)) {
            var cooldowns = player.getCooldowns();
            if (!cooldowns.isOnCooldown(mainHand.getItem())) {
                cooldowns.addCooldown(mainHand.getItem(),
                        GameConstants.ITEM_COOLDOWNS.getOrDefault(mainHand.getItem(),
                                GameConstants.ITEM_COOLDOWNS.getOrDefault(TMMItems.REVOLVER, 0)));
            }
        }
        ci.cancel();
    }
}
