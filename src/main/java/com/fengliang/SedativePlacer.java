package com.fengliang;

import io.wifi.starrailexpress.content.block.FoodPlatterBlock;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 镇静试剂的「下到托盘里」交互。
 *
 * <p>上游 {@code PlatterBlock} 的右键逻辑只认自己那几种药水（防御/毒/弱防御），
 * 且会先消费掉右键，所以这里用 Fabric 的 {@link UseBlockCallback} 在更外层拦截：
 * 手持镇静试剂 + 目标是 {@code food_platter} / {@code drink_tray} 时，
 * 把「整盘已下药」状态写到托盘本身（{@code PlateTraySedativeMixin}），
 * 然后消耗 1 瓶。
 *
 * <p>整盘只生效一次：第一个从托盘拿取物品的人会拿到带剂量的一份（在
 * {@code PlatterBlockSedativeMixin} 对 {@code PlatterBlock.useWithoutItem} 取食分支的
 * {@code setItemInHand} 注入里，给被拿出的 ItemStack 写 {@code CUSTOM_DATA} 标记、
 * 同时消耗托盘药效），之后整盘恢复普通食物，并可以再次放置镇静剂。
 * 进食结算由 {@code SedativeFoodMixin} 在 {@code Item#finishUsingItem} 里完成。
 */
public final class SedativePlacer {

    private static final String LACED_KEY = "fengliang_sedative";
    private static final String APPLIER_KEY = "fengliang_sedative_by";

    private SedativePlacer() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(SedativePlacer::interact);
    }

    private static InteractionResult interact(Player player, Level level, InteractionHand hand,
            BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(ModItems.SEDATIVE)) {
            return InteractionResult.PASS;
        }
        var pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        // DrinkTrayBlock 继承 FoodPlatterBlock，一个 instanceof 覆盖两种托盘。
        if (!(state.getBlock() instanceof FoodPlatterBlock)) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.coward.sedative_need_tray"), true);
            return InteractionResult.CONSUME;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof PlateTrayBlockEntity tray)) {
            return InteractionResult.PASS;
        }
        List<ItemStack> stored = tray.getStoredItems();
        if (stored.isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.coward.sedative_tray_empty"), true);
            return InteractionResult.CONSUME;
        }

        String applier = player.getGameProfile().getName();
        if (((SedativeTrayAccess) tray).fengliang$getSedativeBy() != null) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.coward.sedative_already_laced"), true);
            return InteractionResult.CONSUME;
        }

        // 整盘级下药：只标记托盘本身（见 PlateTraySedativeMixin），不标记每份食物。
        // 第一个从托盘拿取物品的人会拿到带剂量的一份，同时消耗掉托盘药效，
        // 之后整盘恢复普通食物——「只对托盘生效一次」。
        ((SedativeTrayAccess) tray).fengliang$setSedativeBy(applier);
        tray.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        player.playSound(SoundEvents.BOTTLE_EMPTY, 0.6F, 1.0F);
        player.displayClientMessage(
                Component.translatable("message.fengliang.coward.sedative_laced"), true);
        return InteractionResult.SUCCESS;
    }

    /** 把一份被拿出的食物/饮料标记为「带镇静剂量」，记录下药者。 */
    public static void laceStack(ItemStack stack, String applier) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putBoolean(LACED_KEY, true);
            tag.putString(APPLIER_KEY, applier);
        });
    }

    /** @return 下药者名字（非空即表示这份食物被下过药、带剂量）；未下药返回 {@code null}。 */
    public static @Nullable String applierOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(LACED_KEY)) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.getBoolean(LACED_KEY)) {
            return null;
        }
        String who = tag.getString(APPLIER_KEY);
        return who.isEmpty() ? "?" : who;
    }

    /** 进食结算后清掉标记，避免同一份物品被重复触发。 */
    public static void clearLace(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(LACED_KEY);
            tag.remove(APPLIER_KEY);
        });
    }
}
