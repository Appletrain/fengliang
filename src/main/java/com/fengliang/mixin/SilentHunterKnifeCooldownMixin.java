package com.fengliang.mixin;

import com.fengliang.SilentHunterProvider;
import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 静默猎手使用飞刀近战命中后，把飞刀的 30 秒近战冷却改成 8 秒。
 *
 * <p>只覆盖主手确实是飞刀、且当前角色为静默猎手的情况。
 */
@Mixin(KnifeStabPayload.Receiver.class)
public abstract class SilentHunterKnifeCooldownMixin {

    /**
     * 右键蓄力近战同样受 8 秒共享冷却限制：冷却期间直接取消命中。
     */
    @Inject(method = "receive", at = @At("HEAD"), cancellable = true)
    private void fengliang$blockMeleeOnCooldown(
            KnifeStabPayload payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci) {
        ServerPlayer player = context.player();
        if (player == null || !SilentHunterProvider.isSilentHunter(player)) {
            return;
        }
        if (!player.getMainHandItem().is(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE)) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "receive",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V",
                    shift = At.Shift.AFTER))
    private void fengliang$silentHunterMeleeCooldown(
            KnifeStabPayload payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci) {
        ServerPlayer player = context.player();
        if (player == null || !SilentHunterProvider.isSilentHunter(player)) {
            return;
        }
        if (!player.getMainHandItem().is(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE)) {
            return;
        }
        player.getCooldowns().addCooldown(
                org.agmas.noellesroles.init.ModItems.THROWING_KNIFE,
                SilentHunterProvider.KNIFE_COOLDOWN_TICKS);
        player.connection.send(new ClientboundCooldownPacket(
                org.agmas.noellesroles.init.ModItems.THROWING_KNIFE,
                SilentHunterProvider.KNIFE_COOLDOWN_TICKS));
    }
}
