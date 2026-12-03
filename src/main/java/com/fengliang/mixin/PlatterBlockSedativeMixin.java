package com.fengliang.mixin;

import com.fengliang.SedativePlacer;
import com.fengliang.SedativeTrayAccess;
import io.wifi.starrailexpress.content.block.PlatterBlock;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.BlockPos;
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
 * 镇静试剂「下一次拿取生效」的真正挂点。
 *
 * <p>上游玩家取食走的是 {@code PlatterBlock.useWithoutItem}：空手右键、生存模式下
 * 从 {@code getStoredItems()} 随机取一份 → {@code copy()} → 写入毒/护盾数据组件
 * （{@code POISONER} / {@code ARMORER}）并清空对应托盘字段 → {@code playNotifySound}
 * → {@code player.setItemInHand(MAIN_HAND, copy)}。
 *
 * <p><b>它并不经过 {@code PlateTrayBlockEntity.removeItem(int)}</b>，所以早先挂在
 * {@code removeItem} 上的注入永远不会触发（拿取不生效）。这里对准取食分支唯一的
 * {@code setItemInHand} 调用，在其后把镇静标记写到刚拿到手的那一份上，并消耗托盘药效——
 * 与护盾药剂 {@code getArmorer()→ARMORER→setArmorer(null)} 的范式完全一致。
 */
@Mixin(PlatterBlock.class)
public abstract class PlatterBlockSedativeMixin {

    @Inject(method = "useWithoutItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V",
                    shift = At.Shift.AFTER))
    private void fengliang$laceTakenItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (level.isClientSide) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PlateTrayBlockEntity tray)) {
            return;
        }
        if (!(tray instanceof SedativeTrayAccess access)) {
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
        // 只 lace「这一份」，并把整盘药效清空：之后的人拿到的就是普通食物。
        // 同时托盘可再次放置镇静剂（getSedativeBy 已为 null）。
        SedativePlacer.laceStack(taken, applier);
        access.fengliang$setSedativeBy(null);
    }
}
