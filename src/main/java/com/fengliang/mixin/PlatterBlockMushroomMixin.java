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
 * <p><b>① 下药（HEAD）</b>：用户 2026-12-02 要求「如同护盾药水的同款逻辑」。
 * 上游护盾药剂（{@code TMMItems.DEFENSE_VIAL}）其实不是物品自己 {@code useOn} 做到的，
 * 而是在 {@code PlatterBlock.useWithoutItem} 里<b>按主手物品判定</b>：
 * 只要有护盾药剂、且这一盘还没有 {@code armorer}，就给托盘打标记、消耗 1 个、放音效。
 * 它<b>不要求托盘里先有食物</b>。三种可下药的蘑菇现在走同一条入口：
 * 手拿见手青 / 毒蘑菇 / 未知蘑菇右键托盘即可，空盘也能下。
 *
 * <p><b>② 取食结算（setItemInHand 之后）</b>：上游取食分支从 {@code getStoredItems()}
 * 随机取一份 → {@code copy()} → 写毒/护盾组件 → {@code setItemInHand}，
 * <b>不经过 {@code removeItem}</b>。所以这里对准唯一的那次 {@code setItemInHand}，
 * 把托盘上的蘑菇标记写到刚拿到手的那一份上并清空托盘字段（整盘只生效一次）。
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
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)) {
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        // 潜行是上游「把手里的东西放到托盘上」的入口。蘑菇不是食物，放上去只会卡住托盘，
        // 这里直接拦下并提示，避免玩家白白浪费一个。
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
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.6F, 1.0F);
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
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)) {
            return;
        }
        if (!(tray instanceof MushroomTrayAccess access)) {
            return;
        }
        String kind = access.fengliang$getMushroomKind();
        if (kind == null) {
            return;
        }
        ItemStack taken = player.getMainHandItem();
        if (taken.isEmpty()) {
            return;
        }
        MushroomLacing.laceStack(taken, kind, access.fengliang$getMushroomApplier(),
                access.fengliang$getMushroomExpire());
        access.fengliang$setMushroomLace(null, null, 0L);
    }
}
