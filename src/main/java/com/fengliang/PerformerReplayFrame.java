package com.fengliang;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 录制期每 tick 一帧的轨迹 / 姿态 / 临时背包快照。
 *
 * <p>与参考源码一致：轨迹帧与背包数据只在服务端内存，不写进 CCA 同步 NBT。
 */
public record PerformerReplayFrame(
        double x, double y, double z,
        float yaw, float pitch, float headYaw, float bodyYaw,
        String poseName, boolean sneaking, boolean sprinting, boolean onGround, boolean sitting,
        int selectedSlot,
        List<ItemStack> mainStacks, List<ItemStack> armorStacks, List<ItemStack> offHandStacks,
        boolean usingItem, @Nullable InteractionHand activeHand, int itemUseTimeLeft,
        @Nullable BlockPos sleepingPosition,
        float width, float height, float eyeHeight
) {

    public PerformerReplayFrame {
        selectedSlot = Math.max(0, Math.min(selectedSlot, 8));
        mainStacks = copyStacks(mainStacks);
        armorStacks = copyStacks(armorStacks);
        offHandStacks = copyStacks(offHandStacks);
        itemUseTimeLeft = Math.max(0, itemUseTimeLeft);
        // 碰撞箱尺寸：录制取值必然 > 0；缺失（旧数据）时用玩家站立尺寸兜底。
        width = width > 0.0F ? width : 0.6F;
        height = height > 0.0F ? height : 1.8F;
        eyeHeight = eyeHeight > 0.0F ? eyeHeight : height * 0.85F;
    }

    public static @NotNull PerformerReplayFrame capture(@NotNull Player player) {
        Inventory inv = player.getInventory();
        /*
         * 碰撞箱按「录制那一刻的真实姿态」取。
         *
         * <p>不能只存 poseName 让回放端查原版尺寸表：玩家的尺寸会被体型类效果/属性放大，
         * 而 {@code Entity.getDimensions(Pose)} 已经把缩放算进去了。存实际宽/高/眼高，
         * 回放端直接照抄，才能做到「碰撞箱与录制时相同」。
         */
        net.minecraft.world.entity.EntityDimensions dimensions = player.getDimensions(player.getPose());
        return new PerformerReplayFrame(
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), player.getYHeadRot(), player.yBodyRot,
                player.getPose().name(), player.isShiftKeyDown(), player.isSprinting(),
                player.onGround(), player.isPassenger(),
                inv.selected, inv.items, inv.armor, inv.offhand,
                player.isUsingItem(), player.isUsingItem() ? player.getUsedItemHand() : null,
                player.isUsingItem() ? player.getUseItemRemainingTicks() : 0,
                player.getSleepingPos().orElse(null),
                dimensions.width(), dimensions.height(), dimensions.eyeHeight());
    }

    /** 把这一帧的临时背包覆盖到回放代理玩家，不消耗表演者本体真实背包。 */
    public void applyInventoryTo(@NotNull Player player) {
        Inventory inv = player.getInventory();
        applyStacks(this.mainStacks, inv.items);
        applyStacks(this.armorStacks, inv.armor);
        applyStacks(this.offHandStacks, inv.offhand);
        inv.selected = this.selectedSlot;
    }

    /**
     * 把这一帧可见装备同步给皮套。
     *
     * <p>皮套现在是上游的玩家模型实体，头部本身就是伪装身份的皮肤，所以这里<b>不再</b>
     * 伪造一个皮肤头颅，而是照常写回录制时戴着的头盔（{@code armor[3]}）。
     */
    public void syncVisibleEquipmentTo(@NotNull LivingEntity puppet) {
        puppet.setItemSlot(EquipmentSlot.MAINHAND, getStackInHand(InteractionHand.MAIN_HAND));
        puppet.setItemSlot(EquipmentSlot.OFFHAND, getStackInHand(InteractionHand.OFF_HAND));
        puppet.setItemSlot(EquipmentSlot.FEET, getAt(this.armorStacks, 0));
        puppet.setItemSlot(EquipmentSlot.LEGS, getAt(this.armorStacks, 1));
        puppet.setItemSlot(EquipmentSlot.CHEST, getAt(this.armorStacks, 2));
        puppet.setItemSlot(EquipmentSlot.HEAD, getAt(this.armorStacks, 3));
    }

    public @NotNull ItemStack getStackInHand(@NotNull InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND
                ? getAt(this.mainStacks, this.selectedSlot)
                : getAt(this.offHandStacks, 0);
    }

    public @NotNull Pose parsePose() {
        if (this.poseName == null || this.poseName.isBlank()) {
            return Pose.STANDING;
        }
        try {
            return Pose.valueOf(this.poseName);
        } catch (IllegalArgumentException ignored) {
            return Pose.STANDING;
        }
    }

    private static @NotNull List<ItemStack> copyStacks(@NotNull List<ItemStack> source) {
        List<ItemStack> copy = new ArrayList<>(source.size());
        for (ItemStack stack : source) {
            copy.add(stack.copy());
        }
        return List.copyOf(copy);
    }

    private static void applyStacks(@NotNull List<ItemStack> source, @NotNull NonNullList<ItemStack> target) {
        for (int i = 0; i < target.size(); i++) {
            target.set(i, getAt(source, i));
        }
    }

    private static @NotNull ItemStack getAt(@NotNull List<ItemStack> stacks, int index) {
        if (index < 0 || index >= stacks.size()) {
            return ItemStack.EMPTY;
        }
        return stacks.get(index).copy();
    }
}
