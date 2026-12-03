package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 客户端 -> 服务端：旱冰运动员按下技能键（上游默认 G），请求一次「快速滑行」。 */
public record RollerSkaterDashPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RollerSkaterDashPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "roller_skater_dash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RollerSkaterDashPayload> CODEC =
            StreamCodec.unit(new RollerSkaterDashPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
