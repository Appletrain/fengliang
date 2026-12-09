package com.fengliang.mixin;

import com.fengliang.LacingMushroomItem;
import com.fengliang.MushroomLacing;
import com.fengliang.MushroomTrayAccess;
import io.wifi.starrailexpress.content.block.PlatterBlock;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 食物拼盘 / 饮料托盘上的蘑菇交互。
 *
 * <p>取食清空后立即调用 {@code setChanged() + sendBlockUpdated()} 防止永久幽灵毒粒子与重载复活；
 * 拿取前校验毒蘑菇过期状态，过期直接清空并同步。
 */
@Mixin(PlatterBlock.class)
public abstract class PlatterBlockMushroomMixin {

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void fengliang$laceMushroomFromHand(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (level.isClientSide) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof LacingMushroomItem mushroom)) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)
                || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (player.isSecondaryUseActive()) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.mushroom.cannot_store"), true);
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        if (!MushroomLacing.canLace(tray, level.getGameTime())) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.mushroom.already_laced"), true);
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        MushroomLacing.laceTray(level, tray, mushroom.kind(), serverPlayer);
        // 与上游 PlatterBlock 保持一致：仅向操作者本人播放提示音效。
        player.playNotifySound(SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 1.0F);
        player.displayClientMessage(
                Component.translatable("message.fengliang.mushroom.laced"), true);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        cir.setReturnValue(InteractionResult.CONSUME);
    }

    @Inject(method = "useWithoutItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V",
                    shift = At.Shift.AFTER))
    private void fengliang$laceMushroomTakenItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (level.isClientSide) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)
                || !(tray instanceof MushroomTrayAccess access)) {
            return;
        }
        String kind = access.fengliang$getMushroomKind();
        if (kind == null) {
            return;
        }
        long expire = access.fengliang$getMushroomExpire();
        if (expire > 0L && level.getGameTime() > expire) {
            // 已过期：清空并立即同步，避免继续向客户端发幽灵毒粒子或给食物写入过期标签。
            access.fengliang$setMushroomLace(null, null, 0L);
            tray.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            return;
        }
        ItemStack taken = player.getMainHandItem();
        if (taken.isEmpty()) {
            return;
        }
        MushroomLacing.laceStack(taken, kind, access.fengliang$getMushroomApplier(), expire);
        access.fengliang$setMushroomLace(null, null, 0L);
        tray.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
    }
}
