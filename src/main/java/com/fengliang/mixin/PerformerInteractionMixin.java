package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 录制「服务端确实接受」的右键动作。
 *
 * <p>使用 {@link WrapMethod} 在调用前快照 {@code stack.copy()} 并跳过 {@link FakePlayer}，
 * 避免单次消耗品在方法返回后变空导致分类丢失或代理回放重入。
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class PerformerInteractionMixin {

    @WrapMethod(method = "useItem")
    private InteractionResult fengliang$recordUseItem(ServerPlayer player, Level level, ItemStack stack,
            InteractionHand hand, Operation<InteractionResult> original) {
        if (player instanceof FakePlayer || PerformerServerHooks.getRecordingComponent(player) == null) {
            return original.call(player, level, stack, hand);
        }
        ItemStack snapshot = stack.copy();
        InteractionResult result = original.call(player, level, stack, hand);
        if (result != null && result.consumesAction()) {
            PerformerServerHooks.recordUse(player, hand, snapshot);
        }
        return result;
    }

    @WrapMethod(method = "useItemOn")
    private InteractionResult fengliang$recordUseItemOn(ServerPlayer player, Level level, ItemStack stack,
            InteractionHand hand, BlockHitResult hitResult, Operation<InteractionResult> original) {
        if (player instanceof FakePlayer || PerformerServerHooks.getRecordingComponent(player) == null) {
            return original.call(player, level, stack, hand, hitResult);
        }
        ItemStack snapshot = stack.copy();
        InteractionResult result = original.call(player, level, stack, hand, hitResult);
        if (result != null && result.consumesAction()) {
            PerformerServerHooks.recordUseBlock(player, hand, snapshot, hitResult);
        }
        return result;
    }
}
