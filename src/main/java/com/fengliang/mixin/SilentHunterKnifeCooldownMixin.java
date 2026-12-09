package com.fengliang.mixin;

import com.fengliang.SilentHunterProvider;
import io.wifi.starrailexpress.content.item.KnifeItem;
import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.init.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 静默猎手近战冷却门控与 8 秒共享冷却覆盖。
 *
 * <p>在 HEAD 阶段无条件校验飞刀共享冷却与主手刀校验，封堵通过切槽或副手绕过冷却的漏洞；
 * 命中后将飞刀的 30 秒近战冷却覆盖为 8 秒（{@code ServerItemCooldowns#addCooldown} 自动同步客户端）。
 */
@Mixin(value = KnifeStabPayload.Receiver.class, priority = 900)
public abstract class SilentHunterKnifeCooldownMixin {

    @Inject(method = "receive", at = @At("HEAD"), cancellable = true)
    private void fengliang$blockMeleeOnCooldown(
            KnifeStabPayload payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci) {
        ServerPlayer player = context.player();
        if (player == null || !SilentHunterProvider.isSilentHunter(player)) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (player.getCooldowns().isOnCooldown(ModItems.THROWING_KNIFE)
                || !(mainHand.getItem() instanceof KnifeItem)
                || player.getCooldowns().isOnCooldown(mainHand.getItem())) {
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
        if (!player.getMainHandItem().is(ModItems.THROWING_KNIFE)) {
            return;
        }
        player.getCooldowns().addCooldown(
                ModItems.THROWING_KNIFE,
                SilentHunterProvider.KNIFE_COOLDOWN_TICKS);
    }
}
