package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 客户端 -&gt; 服务端：Shift + 上游默认 G 键，循环切换表演者回放皮套的身份。
 *
 * <p>本包不携带 UUID：由服务端权威地从在线玩家列表里解析下一个目标，
 * 避免客户端伪造身份，也不需要依赖上游不存在的头像选人界面。
 */
public record PerformerSelectTargetC2SPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PerformerSelectTargetC2SPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "performer_select_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerformerSelectTargetC2SPayload> CODEC =
            StreamCodec.unit(new PerformerSelectTargetC2SPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
