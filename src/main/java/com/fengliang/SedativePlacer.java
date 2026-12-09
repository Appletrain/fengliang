package com.fengliang;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 镇静试剂物品栈下药标记工具。
 *
 * <p>实际右键下药逻辑已迁入 {@code PlatterBlockSedativeMixin}（与上游护盾药水、蘑菇下药同口径），
 * 不再通过全局 {@code UseBlockCallback} 阻断门/按钮/拉杆等方块交互。
 */
public final class SedativePlacer {

    private static final String LACED_KEY = "fengliang_sedative";
    private static final String APPLIER_KEY = "fengliang_sedative_by";

    private SedativePlacer() {
    }

    public static void register() {
        // 右键下药已迁入 PlatterBlockSedativeMixin，保留空注册入口避免调用方变更。
    }

    /** 把一份被拿出的食物/饮料标记为「带镇静剂量」，记录下药者 UUID 字符串。 */
    public static void laceStack(ItemStack stack, @Nullable String applierUuid) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putBoolean(LACED_KEY, true);
            if (applierUuid != null && !applierUuid.isEmpty()) {
                tag.putString(APPLIER_KEY, applierUuid);
            }
        });
    }

    public static boolean isLaced(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(LACED_KEY) && data.copyTag().getBoolean(LACED_KEY);
    }

    /** @return 下药者 UUID；未记录或格式非法返回 {@code null}。 */
    public static @Nullable UUID applierUuidOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(LACED_KEY)) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.getBoolean(LACED_KEY) || !tag.contains(APPLIER_KEY)) {
            return null;
        }
        try {
            return UUID.fromString(tag.getString(APPLIER_KEY));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /** 进食结算后清掉标记，避免同一份物品被重复触发。 */
    public static void clearLace(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(LACED_KEY);
            tag.remove(APPLIER_KEY);
        });
    }
}
