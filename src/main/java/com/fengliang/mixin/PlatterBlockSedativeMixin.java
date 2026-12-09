package com.fengliang.mixin;

import com.fengliang.ModItems;
import com.fengliang.SedativePlacer;
import com.fengliang.SedativeTrayAccess;
import com.fengliang.TrayRoundState;
import io.wifi.starrailexpress.content.block.PlatterBlock;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 食物拼盘 / 饮料托盘上的镇静试剂交互与双向互斥守卫。
 *
 * <p>① 优先级 900（早于上游 {@code DelusionVialApplyMixin}）：
 *    - 手持镇静试剂下药：仅通知下药者本人音效，与全部下药类型互斥；
 *    - 手持上游毒药/迷幻/护盾/弱护盾药水时若托盘已含本模组镇静或未过期蘑菇下药，同样拦截，实现双向互斥。
 * <p>② 取食（setItemInHand AFTER）：写入食物 NBT 后清空托盘并立即 {@code setChanged() + sendBlockUpdated()}。
 */
@Mixin(value = PlatterBlock.class, priority = 900)
public abstract class PlatterBlockSedativeMixin {

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void fengliang$laceSedativeFromHand(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (level.isClientSide) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.is(ModItems.SEDATIVE)) {
            // 双向互斥：阻止上游毒药/迷幻/护盾/弱护盾覆盖叠加到已下镇静试剂或蘑菇的托盘。
            if (!player.isCreative() && fengliang$isUpstreamLacingVial(held)
                    && level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray
                    && TrayRoundState.hasFengLiangLacing(tray, level.getGameTime())) {
                player.displayClientMessage(
                        Component.translatable("message.fengliang.coward.sedative_already_laced"), true);
                cir.setReturnValue(InteractionResult.CONSUME);
            }
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)
                || !(tray instanceof SedativeTrayAccess access)) {
            return;
        }
        if (tray.getStoredItems().isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.coward.sedative_tray_empty"), true);
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        if (!TrayRoundState.isTrayCleanForLacing(tray, level.getGameTime())) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.coward.sedative_already_laced"), true);
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        access.fengliang$setSedativeBy(player.getUUID().toString());
        tray.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        // 使用 playNotifySound 仅播放给下药者本人，避免旁人听到倒药声暴露身份。
        player.playNotifySound(SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 1.0F);
        player.displayClientMessage(
                Component.translatable("message.fengliang.coward.sedative_laced"), true);
        cir.setReturnValue(InteractionResult.CONSUME);
    }

    @Unique
    private static boolean fengliang$isUpstreamLacingVial(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.is(TMMItems.POISON_VIAL)
                || stack.is(TMMItems.DEFENSE_VIAL)
                || stack.is(TMMItems.WEAK_DEFENSE_VIAL)
                || stack.is(org.agmas.noellesroles.init.ModItems.DELUSION_VIAL);
    }

    @Inject(method = "useWithoutItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V",
                    shift = At.Shift.AFTER))
    private void fengliang$laceTakenItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (level.isClientSide) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)
                || !(tray instanceof SedativeTrayAccess access)) {
            return;
        }
        String applier = access.fengliang$getSedativeBy();
        if (applier == null) {
            return;
        }
        ItemStack taken = player.getMainHandItem();
        if (taken.isEmpty()) {
            return;
        }
        SedativePlacer.laceStack(taken, applier);
        access.fengliang$setSedativeBy(null);
        tray.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
    }
}
