package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * C3+b：SRE 没有参考源码的 {@code BayonetStabC2SPacket}，
 * 因此把「刺刀刺」近似挂到可及的 {@code KnifeStabPayload$Receiver} / 匕首刺链：
 * 一次服务端权威匕首刺请求同时记录成 BAYONET_STAB 语义动作，
 * 并保留「命中皮套就强制结束播放」的判定。
 */
@Mixin(KnifeStabPayload.Receiver.class)
public abstract class KnifeStabPayloadMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lio/wifi/starrailexpress/network/original/KnifeStabPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("HEAD"), cancellable = true)
    private void fengliang$recordKnifeStabAndBreakPlayback(KnifeStabPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        ServerPlayer player = context.player();
        Entity target = player.serverLevel().getEntity(payload.target());
        // 打中皮套：上游接收器会因目标不是 ServerPlayer 直接 return，这里必须自己收口。
        if (PerformerServerHooks.stopPlaybackByWeaponTarget(
                target, player, GameConstants.DeathReasons.KNIFE)) {
            ci.cancel();
        }
        /*
         * 这里不再记录动作：刀的刺击与「松手」是同一时刻的同一件事，
         * 录制统一由 PerformerServerHooks.recordReleaseUse 收口（带真实蓄力时长）。
         * 在包里再记一条会变成同一次举刀杀两个人。
         */
    }
}
