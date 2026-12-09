package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 修女 HUD 同步包：当前祷告目标的名字（空串表示隐藏 HUD）。 */
public record NunPrayerTargetS2CPayload(String targetName) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<NunPrayerTargetS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "nun_prayer_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NunPrayerTargetS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(128),
                    NunPrayerTargetS2CPayload::targetName,
                    NunPrayerTargetS2CPayload::new);

    public NunPrayerTargetS2CPayload {
        targetName = targetName == null ? "" : (targetName.length() > 128 ? targetName.substring(0, 128) : targetName);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
