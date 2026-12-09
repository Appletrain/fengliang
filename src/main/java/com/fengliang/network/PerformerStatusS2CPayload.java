package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -&gt; 客户端：表演者本人的 HUD 状态。
 *
 * <p>采用强类型二进制 {@link StreamCodec} 传输，且<b>不再携带全服存活玩家名单</b>，
 * 避免向客户端泄露谋杀悬疑模式下的玩家存活状态。
 */
public record PerformerStatusS2CPayload(
        boolean performer,
        String targetName,
        int cooldownSeconds,
        int recordSeconds,
        int playbackSeconds,
        boolean hasReadyRecording
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PerformerStatusS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "performer_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerformerStatusS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, PerformerStatusS2CPayload::performer,
                    ByteBufCodecs.stringUtf8(32), PerformerStatusS2CPayload::targetName,
                    ByteBufCodecs.VAR_INT, PerformerStatusS2CPayload::cooldownSeconds,
                    ByteBufCodecs.VAR_INT, PerformerStatusS2CPayload::recordSeconds,
                    ByteBufCodecs.VAR_INT, PerformerStatusS2CPayload::playbackSeconds,
                    ByteBufCodecs.BOOL, PerformerStatusS2CPayload::hasReadyRecording,
                    PerformerStatusS2CPayload::new);

    public static final PerformerStatusS2CPayload EMPTY =
            new PerformerStatusS2CPayload(false, "", 0, 0, 0, false);

    public PerformerStatusS2CPayload {
        targetName = targetName == null ? "" : (targetName.length() > 32 ? targetName.substring(0, 32) : targetName);
        cooldownSeconds = Math.max(0, cooldownSeconds);
        recordSeconds = Math.max(0, recordSeconds);
        playbackSeconds = Math.max(0, playbackSeconds);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
