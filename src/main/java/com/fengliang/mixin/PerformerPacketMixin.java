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
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 录制「通用松手 / 空挥 / 切槽 / 对实体右键」动作。
 *
 * <p>先判定是否为录制中表演者再分配回调对象，仅在槽位合法且实际变化时记录切槽，
 * 并在 {@code handlePlayerAction} HEAD 跳过长按武器（避免同一次松手记两条动作）。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PerformerPacketMixin {

    @Shadow
    public ServerPlayer player;

    @Unique
    private int fengliang$prevCarriedSlot = -1;

    @Inject(
            method = "handlePlayerAction(Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER))
    private void fengliang$recordGenericReleaseUse(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (packet.getAction() == ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
            PerformerServerHooks.recordGenericReleaseUse(this.player);
        }
    }

    @Inject(
            method = "handleAnimate(Lnet/minecraft/network/protocol/game/ServerboundSwingPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordSwing(ServerboundSwingPacket packet, CallbackInfo ci) {
        PerformerServerHooks.recordSwing(this.player, packet.getHand());
    }

    @Inject(
            method = "handleSetCarriedItem(Lnet/minecraft/network/protocol/game/ServerboundSetCarriedItemPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER))
    private void fengliang$capturePrevSlot(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        this.fengliang$prevCarriedSlot = this.player != null ? this.player.getInventory().selected : -1;
    }

    @Inject(
            method = "handleSetCarriedItem(Lnet/minecraft/network/protocol/game/ServerboundSetCarriedItemPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordSelectedSlot(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        int slot = packet.getSlot();
        if (slot < 0 || slot >= 9 || slot == this.fengliang$prevCarriedSlot) {
            return;
        }
        if (this.player != null && this.player.getInventory().selected == slot) {
            PerformerServerHooks.recordSelectSlot(this.player, slot);
        }
    }

    @Inject(
            method = "handleInteract(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;)V",
            at = @At("RETURN"))
    private void fengliang$recordEntityInteraction(ServerboundInteractPacket packet, CallbackInfo ci) {
        if (PerformerServerHooks.getRecordingComponent(this.player) == null) {
            return;
        }
        ServerPlayer actor = this.player;
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            @Override
            public void onInteraction(InteractionHand hand) {
                PerformerServerHooks.recordUse(actor, hand);
            }

            @Override
            public void onInteraction(InteractionHand hand, Vec3 pos) {
                PerformerServerHooks.recordUse(actor, hand);
            }

            @Override
            public void onAttack() {
                // 普通左键攻击统一由 PlayerAttackMixin 处理。
            }
        });
    }
}
