package com.fengliang.network;

import com.fengliang.FengLiangMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 客户端 -> 服务端：切换“退出死亡语音频道”状态。
 */
public record ToggleDeathChannelPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ToggleDeathChannelPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "toggle_death_channel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleDeathChannelPayload> CODEC =
            StreamCodec.unit(new ToggleDeathChannelPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
