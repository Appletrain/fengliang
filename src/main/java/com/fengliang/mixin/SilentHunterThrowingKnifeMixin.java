package com.fengliang.mixin;

import com.fengliang.SilentHunterProvider;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.content.entity.ThrowingKnifeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 静默猎手投出飞刀后的第一 tick，把投掷冷却从默认 1 秒延长到 8 秒。
 *
 * <p>投掷包本身在服务端只会写入 20 ticks；等实体真正开始 tick 时再覆盖，
 * 可以避免额外修改 SRE 的网络处理代码。
 */
@Mixin(ThrowingKnifeEntity.class)
public abstract class SilentHunterThrowingKnifeMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void fengliang$silentHunterThrowCooldown(CallbackInfo ci) {
        ThrowingKnifeEntity self = (ThrowingKnifeEntity) (Object) this;
        if (self.level().isClientSide || self.tickCount > 1) {
            return;
        }
        if (!(self.getOwner() instanceof ServerPlayer player)) {
            return;
        }
        if (!SilentHunterProvider.isSilentHunter(player)) {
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
