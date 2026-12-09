package com.fengliang.mixin.client;

import com.fengliang.client.MushroomClientState;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 见手青 / 孢子菇的「强制低 san 视觉」。
 *
 * <p>严格限定在客户端且仅对本地玩家 {@code Minecraft.getInstance().player} 生效，
 * 避免单人/局域网集成服污染服务端全员以及多人客户端对远端玩家重复触发幻觉。
 */
@Mixin(SREPlayerMoodComponent.class)
public abstract class MoodHallucinationMixin {

    @Shadow
    @Final
    private Player player;

    @Inject(method = "isLowerThanMid", at = @At("HEAD"), cancellable = true)
    private void fengliang$forceLowSanVisual(CallbackInfoReturnable<Boolean> cir) {
        if (this.player == null || !this.player.level().isClientSide) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || this.player != mc.player) {
            return;
        }
        if (MushroomClientState.isHallucinating()) {
            cir.setReturnValue(true);
        }
    }
}
