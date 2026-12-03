package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -> 客户端：养菇人本人名下两种蘑菇的当前种植数。
 *
 * <p>用户 2026-12-02：右下角按 {@code 0/3} 的形式分两行显示「已种下的蘑菇孢子」
 * 与「已种下的孢子菇」。计数只在服务端权威统计（客户端的实体追踪范围不够），
 * 所以每次种植 / 采完 / 被打掉 / 地雷自爆后都由服务端推一次，另外每 20 tick 兜底重发。
 *
 * @param spores 孢子种下的成长蘑菇数
 * @param bombs  孢子菇地雷数
 */
public record MushroomPlantCountS2CPayload(int spores, int bombs) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<MushroomPlantCountS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "mushroom_plant_count"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MushroomPlantCountS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, MushroomPlantCountS2CPayload::spores,
                    ByteBufCodecs.VAR_INT, MushroomPlantCountS2CPayload::bombs,
                    MushroomPlantCountS2CPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
