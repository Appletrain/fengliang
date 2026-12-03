package com.fengliang.mixin;

import com.fengliang.DeathChannelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 阻止选择了“退出死亡频道”的玩家被任何路径重新加入 Train Spectators。
 *
 * <p>包括死亡时 GameMode 的加入，以及旁观客户端每 30 秒发送的 JoinSpecGroupPayload。
 * 目标类用字符串指定，避免编译期依赖 SVC API。
 */
@Mixin(targets = "io.wifi.starrailexpress.compat.TrainVoicePlugin")
public abstract class DeathChannelGuardMixin {

    @Inject(method = "addPlayer", at = @At("HEAD"), cancellable = true)
    private static void fengliang$blockOptedOutDeathChannel(UUID player, CallbackInfo ci) {
        if (DeathChannelManager.isOptedOut(player)) {
            ci.cancel();
        }
    }
}
