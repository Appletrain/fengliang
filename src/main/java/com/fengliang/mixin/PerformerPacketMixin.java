package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 录制「空挥 / 切槽 / 对实体右键」这三类不走 {@code ServerPlayerGameMode} 的语义动作。
 *
 * <p>与参考源码一致，全部挂在服务端包处理函数的 RETURN：到这里说明服务端
 * 已经接受了这次操作，录制结果和服务端认可的选槽/挥动完全一致。
 *
 * <p><b>长按类武器（刀 / 手雷 / 霰弹枪）的松手不在这里录</b>：{@code RELEASE_USE_ITEM}
 * 在 RETURN 时物品的 {@code releaseUsing} 已经跑完，手雷会被消耗掉、主手判空。
 * 那三种已下沉到 {@link LivingEntityReleaseUseMixin}（注入
 * {@code LivingEntity.releaseUsingItem()} 的 HEAD，物品还在手上的那一刻）。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PerformerPacketMixin {

    private ServerPlayer fengliang$player() {
        return ((ServerGamePacketListenerImpl) (Object) this).player;
    }

    /** 通用松手（望远镜 / 开锁器 / 撬棍…）。长按类武器由 {@link LivingEntityReleaseUseMixin} 处理。 */
    @Inject(
            method = "handlePlayerAction(Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordGenericReleaseUse(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (packet.getAction() == ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
            PerformerServerHooks.recordGenericReleaseUse(fengliang$player());
        }
    }

    @Inject(
            method = "handleAnimate(Lnet/minecraft/network/protocol/game/ServerboundSwingPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordSwing(ServerboundSwingPacket packet, CallbackInfo ci) {
        PerformerServerHooks.recordSwing(fengliang$player(), packet.getHand());
    }

    @Inject(
            method = "handleSetCarriedItem(Lnet/minecraft/network/protocol/game/ServerboundSetCarriedItemPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordSelectedSlot(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        PerformerServerHooks.recordSelectSlot(fengliang$player(), packet.getSlot());
    }

    @Inject(
            method = "handleInteract(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordEntityInteraction(ServerboundInteractPacket packet, CallbackInfo ci) {
        ServerPlayer player = fengliang$player();
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            @Override
            public void onInteraction(InteractionHand hand) {
                PerformerServerHooks.recordUse(player, hand);
            }

            @Override
            public void onInteraction(InteractionHand hand, Vec3 pos) {
                PerformerServerHooks.recordUse(player, hand);
            }

            @Override
            public void onAttack() {
                // 普通左键攻击统一由 PlayerAttackMixin 的 Player#attack 钩子处理。
            }
        });
    }
}
