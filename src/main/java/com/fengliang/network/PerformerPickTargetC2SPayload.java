package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 客户端 -&gt; 服务端：在背包界面里点选某个在线玩家的头像，把回放皮套伪装成该玩家。
 */
public record PerformerPickTargetC2SPayload(String targetName) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PerformerPickTargetC2SPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "performer_pick_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerformerPickTargetC2SPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(32),
                    PerformerPickTargetC2SPayload::targetName,
                    PerformerPickTargetC2SPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
