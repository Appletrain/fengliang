package com.fengliang.client;

import com.fengliang.network.PerformerPuppetS2CPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 客户端缓存的皮套视觉状态，只由 {@link PerformerPuppetS2CPayload} 更新。
 *
 * <p>消费方：{@code PerformerPuppetEntity}（客户端 {@code tick()} 里把相位翻译成原版
 * 「使用中」状态，供 {@code PlayerModel} / 持物层使用）。状态本身必须走这条 S2C 包，
 * 不能从 {@code entity.getMainHandItem()} / {@code entity.getTags()} / swing 动画反推 ——
 * 后两者在客户端都不同步，正是早前「手臂一直不抬起」的根因。
 */
public final class PerformerClientPuppetState {

    public static volatile int entityId = -1;
    public static volatile ItemStack held = ItemStack.EMPTY;
    public static volatile String phase = PerformerPuppetS2CPayload.PHASE_IDLE;
    /** 0..100，前摇蓄力 / 收势的进度。 */
    public static volatile int progress;
    public static volatile String fireType = "NONE";
    public static volatile int chargeTicks;
    /** 逐帧「正在使用物品」状态：决定手臂姿态是否举起（吃/喝/格挡/弓/弩/举刀/举雷…）。 */
    public static volatile boolean using;
    public static volatile String activeHand = PerformerPuppetS2CPayload.HAND_NONE;
    public static volatile int useTimeLeft;
    /** 挥手脉冲：服务端每记一次挥动就自增，客户端据此补播漏掉的动画。 */
    public static volatile int swingSeq;
    public static volatile String swingHand = PerformerPuppetS2CPayload.HAND_NONE;
    /**
     * 6 个装备槽的物品 id，顺序与 {@link #EQUIPMENT_ORDER} 一致。
     *
     * <p>皮套的装备不能只靠原版 {@code ClientboundSetEquipmentPacket}：那个包只在
     * 「装备变化」时发一次，而皮套刚生成的那一 tick 客户端还没创建实体，包会被丢弃。
     * 这里每 tick 全量接收，客户端的实体 {@code tick()} 据此自愈式对齐槽位。
     */
    public static volatile String[] equipment = { "", "", "", "", "", "" };

    /** 录制帧里「正在乘载具/座位」。原版 {@code riding} 由 isPassenger() 决定，皮套不是乘客，只能靠它。 */
    public static volatile boolean sitting;
    /** 录制帧的真实碰撞箱（宽 / 高 / 眼高）。{@code <=0} 表示这一帧没带（旧版包），退回实体类型尺寸。 */
    public static volatile float width;
    public static volatile float height;
    public static volatile float eyeHeight;

    /**
     * 本客户端是否至少收到过一帧皮套视觉包。
     *
     * <p>必须用它做闸门：{@link #equipment} 的初值是 6 个空串，若在包到达前就
     * 拿这份初值去对齐槽位，会把原版 {@code ClientboundSetEquipmentPacket} 刚写好的
     * 护甲 / 手持物<b>全部清空</b>。包没到就完全不碰槽位，交还原版通道。
     */
    public static volatile boolean received;

    private PerformerClientPuppetState() {
    }

    /** 装备段的下标顺序，必须与 {@code PerformerPuppetS2CPayload.encode} 的末 6 段一致。 */
    public static final net.minecraft.world.entity.EquipmentSlot[] EQUIPMENT_ORDER = {
            net.minecraft.world.entity.EquipmentSlot.MAINHAND,
            net.minecraft.world.entity.EquipmentSlot.OFFHAND,
            net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS,
            net.minecraft.world.entity.EquipmentSlot.FEET
    };

    public static void accept(String data) {
        if (data == null) {
            return;
        }
        String[] parts = data.split("\\|", -1);
        if (parts.length < 6) {
            return;
        }
        try {
            entityId = Integer.parseInt(parts[0]);
        } catch (NumberFormatException ignored) {
            return;
        }
        held = resolveItem(parts[1]);
        phase = parts[2];
        try {
            progress = Math.max(0, Math.min(100, Integer.parseInt(parts[3])));
        } catch (NumberFormatException ignored) {
            progress = 0;
        }
        fireType = parts[4];
        try {
            chargeTicks = Math.max(0, Integer.parseInt(parts[5]));
        } catch (NumberFormatException ignored) {
            chargeTicks = 0;
        }
        using = parts.length > 6 && "1".equals(parts[6]);
        activeHand = parts.length > 7 ? parts[7] : PerformerPuppetS2CPayload.HAND_NONE;
        useTimeLeft = parseIntOr(parts, 8, 0);
        swingSeq = parseIntOr(parts, 9, 0);
        swingHand = parts.length > 10 ? parts[10] : PerformerPuppetS2CPayload.HAND_NONE;

        // 末 6 段：装备槽物品 id。旧版包没有这 6 段，缺失时按空槽处理（不回退成 null）。
        String[] equip = new String[EQUIPMENT_ORDER.length];
        for (int i = 0; i < equip.length; i++) {
            int index = 11 + i;
            equip[i] = parts.length > index ? parts[index] : "";
        }
        equipment = equip;

        // 段 17~20：坐姿 + 真实碰撞箱（千分之一格整数，避免浮点文本解析误差）。
        sitting = parts.length > 17 && "1".equals(parts[17]);
        width = parseFloatMilli(parts, 18);
        height = parseFloatMilli(parts, 19);
        eyeHeight = parseFloatMilli(parts, 20);
        received = true;
    }

    /** 解析「千分之一格」整数编码；缺失或非法时返回 0（调用方按「未提供」处理）。 */
    private static float parseFloatMilli(String[] parts, int index) {
        if (parts.length <= index || parts[index].isEmpty()) {
            return 0.0F;
        }
        try {
            return Integer.parseInt(parts[index]) / 1000.0F;
        } catch (NumberFormatException ignored) {
            return 0.0F;
        }
    }

    private static int parseIntOr(String[] parts, int index, int fallback) {
        if (parts.length <= index) {
            return fallback;
        }
        try {
            return Math.max(0, Integer.parseInt(parts[index]));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static void clear() {
        entityId = -1;
        held = ItemStack.EMPTY;
        phase = PerformerPuppetS2CPayload.PHASE_IDLE;
        progress = 0;
        fireType = "NONE";
        chargeTicks = 0;
        using = false;
        activeHand = PerformerPuppetS2CPayload.HAND_NONE;
        useTimeLeft = 0;
        swingSeq = 0;
        swingHand = PerformerPuppetS2CPayload.HAND_NONE;
        equipment = new String[] { "", "", "", "", "", "" };
        sitting = false;
        width = 0.0F;
        height = 0.0F;
        eyeHeight = 0.0F;
        received = false;
    }

    public static boolean isFor(int id) {
        return entityId == id;
    }

    public static boolean isActive() {
        return entityId >= 0 && !PerformerPuppetS2CPayload.PHASE_IDLE.equals(phase);
    }

    private static ItemStack resolveItem(String id) {
        if (id == null || id.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        var item = BuiltInRegistries.ITEM.get(key);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
