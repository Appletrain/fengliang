package com.fengliang.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 -> 客户端：一次「快速滑行」请求的权威结果。
 *
 * <p>为什么要回包：上游体力（{@code sprintingTicks}）是<b>双端各自本地推进</b>、
 * 没有同步包。服务端扣的是自己那份副本，客户端 HUD 不会自己变，
 * 所以这里把扣完后的体力值与冷却 tick 回给本人，让他写回本地副本。
 *
 * @param stamina       扣体力后的剩余体力（tick），失败时为当前体力
 * @param cooldownTicks 剩余 / 本次写入的冷却 tick，0 表示没有冷却
 * @param success       true = 真的滑出去了
 */
public record RollerSkaterDashResultS2CPayload(float stamina, int cooldownTicks, boolean success)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RollerSkaterDashResultS2CPayload> ID =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("fengliang", "roller_skater_dash_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RollerSkaterDashResultS2CPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, RollerSkaterDashResultS2CPayload::stamina,
                    ByteBufCodecs.VAR_INT, RollerSkaterDashResultS2CPayload::cooldownTicks,
                    ByteBufCodecs.BOOL, RollerSkaterDashResultS2CPayload::success,
                    RollerSkaterDashResultS2CPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
