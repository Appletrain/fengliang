package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -> 客户端：让目标玩家在指定 tick 内「表现得像低 san」。
 *
 * <p>用户 2026-12-02 更正：见手青的幻觉不做镜头扰动 / 反胃，而是复刻上游<b>低 san 时的
 * 玩家皮肤闪烁与手持物品闪烁</b>。
 *
 * <p>上游这套视觉的唯一开关是 {@code SREPlayerMoodComponent.isLowerThanMid()}：
 * {@code clientTick} 在它为真时才会往 {@code psychosisItems} 里填幻觉物品，
 * 渲染侧的 {@code BipedEntityModelMixin} / {@code HeldItemFeatureRendererMixin} /
 * {@code PlayerEntityRendererMixin} 再据此替换皮肤与手上的东西。
 *
 * <p>所以这里只发一个时长，客户端收到后由
 * {@code mixin/client/MoodHallucinationMixin} 在 {@code isLowerThanMid()} 的 HEAD
 * 直接返回 true —— 哪怕目标 san 是满的，也会立刻出现闪烁。
 */
public record MushroomHallucinationS2CPayload(int ticks) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<MushroomHallucinationS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "mushroom_hallucination"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MushroomHallucinationS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, MushroomHallucinationS2CPayload::ticks,
                    MushroomHallucinationS2CPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
