package com.fengliang.mixin;

import com.fengliang.SilentHunterProvider;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.init.ModPacketsReciever;
import org.agmas.noellesroles.packet.TryThrowItemPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 静默猎手的 Q 投掷门控。
 *
 * <p>SRE 现有的投掷处理只在冷却剩余很少时才拦截；这里在服务端入口直接检查
 * 飞刀物品冷却，保证 8 秒共享冷却期间所有栏位的飞刀都无法投出。
 * 同时，在投掷成功后立即写入 8 秒冷却，不依赖飞刀实体的第一 tick。
 */
@Mixin(ModPacketsReciever.class)
public abstract class SilentHunterThrowGuardMixin {

    private static final ThreadLocal<Boolean> PENDING_THROW =
            ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "lambda$registerPackets$28", at = @At("HEAD"), cancellable = true)
    private static void fengliang$blockThrowOnCooldown(
            TryThrowItemPacket payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci) {
        PENDING_THROW.remove();
        ServerPlayer player = context.player();
        if (player == null || !SilentHunterProvider.isSilentHunter(player)) {
            return;
        }
        if (!player.getMainHandItem().is(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE)) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE)) {
            ci.cancel();
            return;
        }
        PENDING_THROW.set(Boolean.TRUE);
    }

    @Inject(method = "lambda$registerPackets$28", at = @At("RETURN"))
    private static void fengliang$startSharedCooldown(
            TryThrowItemPacket payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci) {
        if (!Boolean.TRUE.equals(PENDING_THROW.get())) {
            return;
        }
        PENDING_THROW.remove();
        ServerPlayer player = context.player();
        if (player == null || !SilentHunterProvider.isSilentHunter(player)) {
            return;
        }
        // 只有 SRE 的投掷处理真正写入 1 秒冷却时，才说明飞刀已经投出。
        if (!player.getCooldowns().isOnCooldown(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE)) {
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
