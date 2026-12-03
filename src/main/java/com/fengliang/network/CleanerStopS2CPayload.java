package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -> 客户端：立刻终止本地「使用中」状态（清洁工清理被打断 / 已完成）。
 *
 * <p>为什么需要这个包：原版 {@code isUsingItem()} 是<b>双端各自维护</b>的，服务端
 * {@code stopUsingItem()} 不会同步到客户端。客户端一旦仍处于 using，{@code Minecraft}
 * 在按下右键时就不会再调用 {@code startUseItem()}，也就不会再发交互包 —— 表现就是
 * 「被打断后继续按住右键完全没反应，必须松手重按」，同时刷子的 {@code UseAnim.BRUSH}
 * 摆动会一直持续到 200 tick 自然结束。
 *
 * <p>空包即可，客户端收到后直接 {@code player.stopUsingItem()}。
 */
public record CleanerStopS2CPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CleanerStopS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "cleaner_stop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CleanerStopS2CPayload> CODEC =
            StreamCodec.unit(new CleanerStopS2CPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
