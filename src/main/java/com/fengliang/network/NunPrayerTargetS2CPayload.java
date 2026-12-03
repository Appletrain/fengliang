package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 修女 HUD 同步包：当前祷告目标的名字。
 *
 * <p>用户 2026-12-02 选定「修女自己常驻显示当前祷告对象」。
 * 传空字符串表示没有祷告（HUD 隐藏）。
 *
 * <p>为什么走包而不是每 tick 发 actionbar：actionbar 会被其它提示覆盖，
 * 做不到「常驻」；HUD 叠加层才是稳定显示。
 *
 * @param targetName 被祷告者的显示名；空串表示祷告已结束
 */
public record NunPrayerTargetS2CPayload(String targetName) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<NunPrayerTargetS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "nun_prayer_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NunPrayerTargetS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    NunPrayerTargetS2CPayload::targetName,
                    NunPrayerTargetS2CPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
