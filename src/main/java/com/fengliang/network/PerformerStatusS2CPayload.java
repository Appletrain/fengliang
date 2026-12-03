package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * 服务端 -&gt; 客户端：表演者的 HUD 三行状态 + 背包里可选的在线玩家名单。
 *
 * <p>刻意把所有字段塞进一个字符串（{@code |} 分隔、名单用 {@code ,} 分隔）：
 * 避免依赖 {@code StreamCodec.composite} 的多参数重载，也避免新增一堆字段同步。
 * 由服务端权威下发，不再依赖 CCA 组件同步时机（这是旧版背包选人按钮不出现的根因之一）。
 */
public record PerformerStatusS2CPayload(String data) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PerformerStatusS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "performer_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PerformerStatusS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    PerformerStatusS2CPayload::data,
                    PerformerStatusS2CPayload::new);

    public static String encode(boolean performer, String targetName, int cooldownSeconds,
            int recordSeconds, int playbackSeconds, boolean hasReadyRecording, List<String> names) {
        String safeTarget = targetName == null ? "" : targetName.replace('|', '_').replace(',', '_');
        return (performer ? "1" : "0") + "|" + safeTarget + "|" + cooldownSeconds + "|"
                + recordSeconds + "|" + playbackSeconds + "|" + (hasReadyRecording ? "1" : "0")
                + "|" + String.join(",", names);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
