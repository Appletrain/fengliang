package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 客户端 -> 服务端：按下上游默认 G 键（不新增按键）触发表演者能力状态机。 */
public record PerformerAbilityPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PerformerAbilityPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "performer_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerformerAbilityPayload> CODEC =
            StreamCodec.unit(new PerformerAbilityPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
