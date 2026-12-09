package com.fengliang.mixin;

import com.fengliang.SilentHunterProvider;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.content.entity.ThrowingKnifeEntity;
import org.agmas.noellesroles.init.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 静默猎手投出飞刀后的第一 tick，把投掷冷却从上游默认 1 秒延长到 8 秒。
 *
 * <p>这是 {@link SilentHunterThrowGuardMixin} 的<b>兜底通道</b>：那条路径靠
 * {@code @WrapOperation} 包住上游 {@code registerPackets} 里的
 * {@code registerGlobalReceiver} 调用，一旦上游改了注册写法（换重载 / 拆方法 /
 * 改 lambda 形态）就会静默失效，投刀退回 1 秒冷却且不报错。这里改从
 * {@link ThrowingKnifeEntity} 自身的第一 tick 反向补写冷却，与上游注册方式无关，
 * 只要「刀真的投出去了」就一定生效。
 *
 * <p>两条通道写的是同一个 {@code ModItems.THROWING_KNIFE} 冷却值与同一个 tick 数，
 * 因此同时命中也不会互相干扰（先写 20 tick 再被覆盖成 160 tick）。
 */
@Mixin(ThrowingKnifeEntity.class)
public abstract class SilentHunterThrowingKnifeMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void fengliang$silentHunterThrowCooldown(CallbackInfo ci) {
        ThrowingKnifeEntity self = (ThrowingKnifeEntity) (Object) this;
        // 只在服务端、且只在实体存在后的第一 tick 处理一次。
        if (self.level().isClientSide || self.tickCount > 1) {
            return;
        }
        if (!(self.getOwner() instanceof ServerPlayer player)) {
            return;
        }
        if (!SilentHunterProvider.isSilentHunter(player)) {
            return;
        }
        player.getCooldowns().addCooldown(ModItems.THROWING_KNIFE,
                SilentHunterProvider.KNIFE_COOLDOWN_TICKS);
        // 显式补一份冷却包：上游投掷路径在部分分支只写服务端表，客户端图标不同步。
        player.connection.send(new ClientboundCooldownPacket(
                ModItems.THROWING_KNIFE, SilentHunterProvider.KNIFE_COOLDOWN_TICKS));
    }
}
