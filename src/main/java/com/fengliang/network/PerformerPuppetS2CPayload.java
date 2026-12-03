package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -&gt; 客户端：回放皮套的「举械 / 前摇 / 生效」视觉状态。
 *
 * <p>皮套的装备槽、entity tag、swing 动画在客户端都不可靠，因此不再让渲染层
 * 猜实体状态，而由服务端按回放帧直接下发：实体 id、主手物品 id、阶段、进度、
 * 动作类型、真实前摇 tick 数。客户端渲染 mixin 据此设置 PlayerModel 右臂并画手持物。
 *
 * <p>与 {@link PerformerStatusS2CPayload} 一样用一个 {@code |} 分隔字符串承载，
 * 避免 StreamCodec.composite 的多参数重载。
 */
public record PerformerPuppetS2CPayload(String data) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PerformerPuppetS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "performer_puppet_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerformerPuppetS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    PerformerPuppetS2CPayload::data,
                    PerformerPuppetS2CPayload::new);

    /** 阶段常量：常驻举械 / 蓄力前摇 / 生效帧 / 收势 / 闲置。 */
    public static final String PHASE_IDLE = "IDLE";
    public static final String PHASE_RAISE = "RAISE";
    public static final String PHASE_WINDUP = "WINDUP";
    public static final String PHASE_FIRE = "FIRE";
    public static final String PHASE_RECOVER = "RECOVER";

    /** 手部槽位简写：主手 / 副手 / 无。 */
    public static final String HAND_MAIN = "M";
    public static final String HAND_OFF = "O";
    public static final String HAND_NONE = "-";

    /**
     * 编码一帧视觉状态。
     *
     * <p>后 5 个字段是「逐帧使用状态 + 挥动脉冲」，用来让皮套的手臂与录制时完全一致：
     * <ul>
     *   <li>{@code using} / {@code activeHand} / {@code useTimeLeft}：原版「正在使用物品」状态，
     *       决定 {@code PlayerModel} 的手臂姿态（吃、喝、格挡、弓、弩、望远镜、号角、刷子、举刀、举雷）；</li>
     *   <li>{@code swingSeq} / {@code swingHand}：服务端每记录一次挥手就自增；
     *       客户端发现序号变化而自己又没在挥手时，本地补播一次，防止动画包丢包。</li>
     * </ul>
     *
     * <p><b>最后 6 个字段是各装备槽的物品 id</b>（主手 / 副手 / 头 / 胸 / 腿 / 脚），
     * 这是「手持物显示」的第一条通道。原因见 {@code PerformerPuppetEntity} 的类注释：
     * 皮套是刚 {@code addFreshEntity} 的实体，而 {@code ServerLevel} 要到该 tick 末尾才把
     * 新实体广播给客户端，服务端若在那之前发出 {@code ClientboundSetEquipmentPacket}，
     * 客户端 {@code level.getEntity(id)} 还是 null，包会被静默丢弃且永不重发。
     * 视觉包每 tick 都走，客户端据此自愈，不再依赖原版装备包的发送时机。
     */
    public static String encode(int entityId, String heldItemId, String phase, int progress,
            String fireType, int chargeTicks, boolean using, String activeHand, int useTimeLeft,
            int swingSeq, String swingHand,
            String mainHandId, String offHandId, String headId, String chestId,
            String legsId, String feetId,
            boolean sitting, float width, float height, float eyeHeight) {
        return entityId + "|" + safe(heldItemId) + "|" + safe(phase) + "|"
                + Math.max(0, Math.min(100, progress)) + "|" + safe(fireType) + "|"
                + Math.max(0, chargeTicks) + "|" + (using ? 1 : 0) + "|"
                + safe(activeHand) + "|" + Math.max(0, useTimeLeft) + "|"
                + Math.max(0, swingSeq) + "|" + safe(swingHand) + "|"
                + safe(mainHandId) + "|" + safe(offHandId) + "|" + safe(headId) + "|"
                + safe(chestId) + "|" + safe(legsId) + "|" + safe(feetId) + "|"
                + (sitting ? 1 : 0) + "|" + milli(width) + "|" + milli(height) + "|" + milli(eyeHeight);
    }

    public static String clear(int entityId) {
        return encode(entityId, "", PHASE_IDLE, 0, "NONE", 0, false, HAND_NONE, 0, 0, HAND_NONE,
                "", "", "", "", "", "", false, 0.0F, 0.0F, 0.0F);
    }

    /** 尺寸按「千分之一格」取整编码，避免浮点文本在不同平台上的解析差异。 */
    private static int milli(float value) {
        return Math.max(0, Math.round(value * 1000.0F));
    }

    private static String safe(String value) {
        return value == null ? "" : value.replace('|', '_');
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
