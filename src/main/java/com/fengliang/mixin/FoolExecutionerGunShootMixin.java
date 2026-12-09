package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.agmas.noellesroles.game.roles.innocence.fool.FoolExecutionerGunShootC2SPacket;
import org.agmas.noellesroles.game.roles.innocence.fool.FoolPlayerComponent;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 愚者处刑者手枪独立发包链路的表演者开火录制与皮套击破结算。
 *
 * <p>遵循原版处刑者手枪的「仅命中当前异端目标时处决，否则空枪」规则，
 * 以皮套伪装目标的 UUID 与愚者异端目标比对，保持皮套与真身一致的欺诈表现。
 */
@Mixin(FoolExecutionerGunShootC2SPacket.Receiver.class)
public abstract class FoolExecutionerGunShootMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lorg/agmas/noellesroles/game/roles/innocence/fool/FoolExecutionerGunShootC2SPacket;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("TAIL"))
    private void fengliang$handleExecutionerGunShot(FoolExecutionerGunShootC2SPacket payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        ServerPlayer shooter = context.player();
        boolean aliveOrCreative = shooter.isAlive() && !shooter.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(shooter) || shooter.isCreative());
        if (!aliveOrCreative) {
            return;
        }
        PerformerServerHooks.recordGunShoot(shooter);
        Entity target = shooter.serverLevel().getEntity(payload.targetId());
        if (!(target instanceof PerformerPuppetEntity puppet)
                || puppet.distanceToSqr(shooter) >= 30.0D * 30.0D
                || !PerformerPlaybackManager.isPuppet(puppet)) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(shooter.level());
        if (game == null || !game.isRole(shooter, ModRoles.THE_FOOL)) {
            return;
        }
        FoolPlayerComponent comp = FoolPlayerComponent.KEY.getNullable(shooter);
        UUID disguisedUuid = puppet.getOwnerUuid().orElse(null);
        if (comp != null && comp.hasActiveHeretic(shooter.level().getGameTime())
                && comp.hereticTarget != null && comp.hereticTarget.equals(disguisedUuid)) {
            PerformerServerHooks.stopPlaybackByWeaponTarget(
                    puppet, shooter, GameConstants.DeathReasons.EXECUTE);
        } else {
            shooter.level().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                    SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);
            shooter.displayClientMessage(
                    Component.translatable("message.noellesroles.fool.empty_shot")
                            .withStyle(ChatFormatting.GRAY),
                    true);
        }
    }
}
