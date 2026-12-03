package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -&gt; 客户端：把「雨爱」词条对这名玩家解锁。
 *
 * <p>词条本身注册时带 {@code inner.hidden} 标记，{@code WorldModifierComponent.getDisplayableModifiers}
 * 会把隐藏词条过滤掉。用户口径是「触发后词条永久可见，但只有持有者能看到」，所以不能用
 * {@code SREModifier#setHidden(false)} 在服务端全局改标记：那样所有客户端都会看到。
 *
 * <p>这里改成只给持有者的客户端发一个空包，客户端在本地把同一份注册实例的 hidden 标记去掉，
 * 因此只有他的词条列表会出现「雨爱」；每局开始时客户端再把 hidden 设回去。
 */
public record YuaiRevealS2CPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<YuaiRevealS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "yuai_reveal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, YuaiRevealS2CPayload> CODEC =
            StreamCodec.unit(new YuaiRevealS2CPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
