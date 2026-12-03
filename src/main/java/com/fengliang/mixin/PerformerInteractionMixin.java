package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 录制「服务端确实接受」的右键动作。
 *
 * <p>挂在 {@code ServerPlayerGameMode} 而不是包接收器：能同时覆盖普通物品使用
 * 与对方块使用两条主链，且不会因为客户端重复发包/预测把无效右键录进时间线。
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class PerformerInteractionMixin {

    @Inject(
            method = "useItem(Lnet/minecraft/server/level/ServerPlayer;"
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("RETURN"))
    private void fengliang$recordUseItem(ServerPlayer player, Level level, ItemStack stack,
            InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = cir.getReturnValue();
        if (result != null && result.consumesAction()) {
            PerformerServerHooks.recordUse(player, hand);
        }
    }

    @Inject(
            method = "useItemOn(Lnet/minecraft/server/level/ServerPlayer;"
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)"
                    + "Lnet/minecraft/world/InteractionResult;",
            at = @At("RETURN"))
    private void fengliang$recordUseItemOn(ServerPlayer player, Level level, ItemStack stack,
            InteractionHand hand, BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = cir.getReturnValue();
        if (result != null && result.consumesAction()) {
            PerformerServerHooks.recordUseBlock(player, hand, hitResult);
        }
    }
}
