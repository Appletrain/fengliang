package com.fengliang.mixin;

import com.fengliang.SilentHunterProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.content.item.ThrowingKnife;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.init.ModPacketsReciever;
import org.agmas.noellesroles.packet.TryThrowItemPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 静默猎手的 Q / 右键投掷门控与 8 秒共享冷却。
 *
 * <p>在 {@link ModPacketsReciever#registerPackets()} 注册 {@link TryThrowItemPacket#ID}
 * 处理器时进行无侵入包装，避免绑定编译期易漂移的合成 lambda 名称及 ThreadLocal。
 */
@Mixin(ModPacketsReciever.class)
public abstract class SilentHunterThrowGuardMixin {

    @WrapOperation(
            method = "registerPackets",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking;registerGlobalReceiver(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$PlayPayloadHandler;)Z"))
    private static <T extends CustomPacketPayload> boolean fengliang$wrapTryThrowReceiver(
            CustomPacketPayload.Type<T> type,
            ServerPlayNetworking.PlayPayloadHandler<T> handler,
            Operation<Boolean> original) {
        if (!TryThrowItemPacket.ID.equals(type)) {
            return original.call(type, handler);
        }
        ServerPlayNetworking.PlayPayloadHandler<T> wrapped = (payload, context) -> {
            ServerPlayer player = context.player();
            if (player != null
                    && SilentHunterProvider.isSilentHunter(player)
                    && player.getMainHandItem().getItem() instanceof ThrowingKnife tk) {
                if (player.getCooldowns().isOnCooldown(ModItems.THROWING_KNIFE)
                        || player.getCooldowns().isOnCooldown(tk)) {
                    return;
                }
                handler.receive(payload, context);
                // 仅在 SRE 原生投掷逻辑真正投出并写入冷却后，统一覆盖为 8 秒共享冷却。
                if (player.getCooldowns().isOnCooldown(tk)) {
                    player.getCooldowns().addCooldown(
                            ModItems.THROWING_KNIFE,
                            SilentHunterProvider.KNIFE_COOLDOWN_TICKS);
                    if (tk != ModItems.THROWING_KNIFE) {
                        player.getCooldowns().addCooldown(
                                tk,
                                SilentHunterProvider.KNIFE_COOLDOWN_TICKS);
                    }
                }
                return;
            }
            handler.receive(payload, context);
        };
        return original.call(type, wrapped);
    }
}
