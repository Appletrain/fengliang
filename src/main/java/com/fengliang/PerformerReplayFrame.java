package com.fengliang;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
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
 * <p>跨未变化帧复用不可变背包切片（structural sharing），
 * 将 30 秒单次录制的 24,600 次 {@code ItemStack.copy()} 降至仅在物品变化时拷贝；
 * 姿态直接存 {@link Pose} 枚举，避免回放期每 tick 做 {@code Pose.valueOf}。
 */
public record PerformerReplayFrame(
        double x, double y, double z,
        float yaw, float pitch, float headYaw, float bodyYaw,
        Pose pose, boolean sneaking, boolean sprinting, boolean onGround, boolean sitting,
        int selectedSlot,
        List<ItemStack> mainStacks, List<ItemStack> armorStacks, List<ItemStack> offHandStacks,
        boolean usingItem, @Nullable InteractionHand activeHand, int itemUseTimeLeft,
        @Nullable BlockPos sleepingPosition,
        float width, float height, float eyeHeight
) {

    public PerformerReplayFrame {
        pose = pose == null ? Pose.STANDING : pose;
        selectedSlot = Math.max(0, Math.min(selectedSlot, 8));
        itemUseTimeLeft = Math.max(0, itemUseTimeLeft);
        width = width > 0.0F ? width : 0.6F;
        height = height > 0.0F ? height : 1.8F;
        eyeHeight = eyeHeight > 0.0F ? eyeHeight : height * 0.85F;
    }

    public static @NotNull PerformerReplayFrame capture(@NotNull Player player) {
        return capture(player, null);
    }

    public static @NotNull PerformerReplayFrame capture(@NotNull Player player,
            @Nullable PerformerReplayFrame previous) {
        Inventory inv = player.getInventory();
        EntityDimensions dimensions = player.getDimensions(player.getPose());
        List<ItemStack> main = reuseOrCopy(inv.items, previous == null ? null : previous.mainStacks);
        List<ItemStack> armor = reuseOrCopy(inv.armor, previous == null ? null : previous.armorStacks);
        List<ItemStack> offhand = reuseOrCopy(inv.offhand, previous == null ? null : previous.offHandStacks);
        return new PerformerReplayFrame(
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), player.getYHeadRot(), player.yBodyRot,
                player.getPose(), player.isShiftKeyDown(), player.isSprinting(),
                player.onGround(), player.isPassenger(),
                inv.selected, main, armor, offhand,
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

    /** 把这一帧可见装备同步给皮套。 */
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

    private static @NotNull List<ItemStack> reuseOrCopy(@NotNull List<ItemStack> current,
            @Nullable List<ItemStack> previous) {
        if (previous != null && matchesAll(current, previous)) {
            return previous;
        }
        List<ItemStack> copy = new ArrayList<>(current.size());
        for (ItemStack stack : current) {
            copy.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        return List.copyOf(copy);
    }

    private static boolean matchesAll(@NotNull List<ItemStack> a, @NotNull List<ItemStack> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            ItemStack sa = a.get(i);
            ItemStack sb = b.get(i);
            if (sa.isEmpty() && sb.isEmpty()) {
                continue;
            }
            if (sa.getCount() != sb.getCount() || !ItemStack.isSameItemSameComponents(sa, sb)) {
                return false;
            }
        }
        return true;
    }

    private static void applyStacks(@NotNull List<ItemStack> source, @NotNull NonNullList<ItemStack> target) {
        for (int i = 0; i < target.size(); i++) {
            ItemStack next = i < source.size() ? source.get(i) : ItemStack.EMPTY;
            ItemStack cur = target.get(i);
            if (cur.isEmpty() && next.isEmpty()) {
                continue;
            }
            if (cur.getCount() != next.getCount() || !ItemStack.isSameItemSameComponents(cur, next)) {
                target.set(i, next.isEmpty() ? ItemStack.EMPTY : next.copy());
            }
        }
    }

    private static @NotNull ItemStack getAt(@NotNull List<ItemStack> stacks, int index) {
        if (index < 0 || index >= stacks.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = stacks.get(index);
        return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }
}
