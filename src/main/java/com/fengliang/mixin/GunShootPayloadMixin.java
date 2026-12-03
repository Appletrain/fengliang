package com.fengliang.mixin;

import com.fengliang.CowardGunCooldown;
import com.fengliang.PerformerServerHooks;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.network.original.GunShootPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 录制枪击动作 + 胆小鬼枪冷却缩放的射手上下文 + 皮套被枪击时打断播放。
 *
 * <p>只在服务端权威包接收器里收口：客户端预测/重发不会污染表演者的录制时间线。
 */
@Mixin(GunShootPayload.Receiver.class)
public abstract class GunShootPayloadMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lio/wifi/starrailexpress/network/original/GunShootPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("HEAD"), cancellable = true)
    private void fengliang$beginGunShot(GunShootPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        ServerPlayer player = context.player();
        CowardGunCooldown.beginShot(player);
        // 参考源码只在武器没有冷却时记录动作；否则回放体会放出入射时根本没发生的枪击。
        if (!player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem())) {
            PerformerServerHooks.recordGunShoot(player);
        }

        Entity target = player.serverLevel().getEntity(payload.target());
        if (PerformerServerHooks.stopPlaybackByWeaponTarget(
                target, player, GameConstants.DeathReasons.GUN_SHOT)) {
            // HEAD 取消后 RETURN 注入不会再执行，这里必须主动清掉 ThreadLocal。
            CowardGunCooldown.endShot();
            ci.cancel();
        }
    }

    @Inject(method = FENGLIANG_RECEIVE, at = @At("RETURN"))
    private void fengliang$endGunShot(GunShootPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        CowardGunCooldown.endShot();
    }
}
