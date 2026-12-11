package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.content.effects.TimeStopEffect;
import org.agmas.noellesroles.content.item.SheriffRevolverItem;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.init.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 表演者枪击录制 + 皮套受枪击权威校验（对齐 SRE 5.0.0 {@link GunShootPayload.Receiver}）。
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
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());

        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(player) || player.isCreative());
        boolean allowedByState = player.isCreative()
                || (game != null && game.isRunning()
                        && !player.hasEffect(ModEffects.SAFE_TIME)
                        && !player.hasEffect(ModEffects.USED_BANED)
                        && !(player.hasEffect(ModEffects.TIME_STOP)
                                && !TimeStopEffect.canMovePlayers.contains(player.getUUID())));
        boolean hasGun = !mainHand.isEmpty()
                && (mainHand.is(TMMItemTags.GUNS)
                        || mainHand.is(ModItems.SHERIFF_REVOLVER)
                        || mainHand.is(TMMItems.DERRINGER))
                && !mainHand.is(ModItems.FAKE_REVOLVER);
        boolean notOnCooldown = hasGun && !player.getCooldowns().isOnCooldown(mainHand.getItem());
        boolean sheriffReady = !mainHand.is(ModItems.SHERIFF_REVOLVER)
                || SheriffRevolverItem.isLoaded(mainHand);
        boolean isOnceRevolver = mainHand.is(ModItems.ONCE_REVOLVER);
        boolean onceRevolverReady = !isOnceRevolver
                || !mainHand.isDamageableItem()
                || mainHand.getDamageValue() < mainHand.getMaxDamage();
        boolean derringerReady = !mainHand.is(TMMItems.DERRINGER)
                || !Boolean.TRUE.equals(mainHand.getOrDefault(SREDataComponentTypes.USED, false));
        boolean validShot = aliveOrCreative && allowedByState && hasGun && notOnCooldown
                && sheriffReady && onceRevolverReady && derringerReady;

        if (validShot) {
            PerformerServerHooks.recordGunShoot(player);
        }

        Entity target = player.serverLevel().getEntity(payload.target());
        if (!(target instanceof PerformerPuppetEntity puppet)) {
            return;
        }
        // 目标是本模组皮套：拦截后续上游 PuppeteerBodyGunPayloadMixin，强制要求有效开火、射程与视线。
        if (!validShot
                || puppet.distanceToSqr(player) >= 30.0D * 30.0D
                || !PerformerPlaybackManager.isPuppet(puppet)
                || !player.hasLineOfSight(puppet)) {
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
                        : GameConstants.DeathReasons.REVOLVER);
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
        if (isOnceRevolver && !player.isCreative()) {
            mainHand.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        ci.cancel();
    }
}
