package com.fengliang;

import com.fengliang.network.CleanerStopS2CPayload;
import com.fengliang.network.MushroomHallucinationS2CPayload;
import com.fengliang.network.MushroomPlantCountS2CPayload;
import com.fengliang.network.NunPrayerTargetS2CPayload;
import com.fengliang.network.PerformerAbilityPayload;
import com.fengliang.network.PerformerPickTargetC2SPayload;
import com.fengliang.network.PerformerPuppetS2CPayload;
import com.fengliang.network.PerformerSelectTargetC2SPayload;
import com.fengliang.network.PerformerStatusS2CPayload;
import com.fengliang.network.RollerSkaterDashPayload;
import com.fengliang.network.RollerSkaterDashResultS2CPayload;
import com.fengliang.network.YuaiRevealS2CPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** 自建 C2S 包（C2）：不复用上游包 ID，也不修改上游任何网络类。 */
public final class FengLiangNetwork {

    private FengLiangNetwork() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(
                PerformerAbilityPayload.ID, PerformerAbilityPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(
                PerformerSelectTargetC2SPayload.ID, PerformerSelectTargetC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(
                PerformerPickTargetC2SPayload.ID, PerformerPickTargetC2SPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(
                PerformerStatusS2CPayload.ID, PerformerStatusS2CPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(
                PerformerPuppetS2CPayload.ID, PerformerPuppetS2CPayload.CODEC);
        // 「雨爱」词条解锁：只发给持有者，让他本地的词条列表出现该词条。
        PayloadTypeRegistry.playS2C().register(
                YuaiRevealS2CPayload.ID, YuaiRevealS2CPayload.CODEC);
        // 旱冰运动员「快速滑行」：C2S 请求 + S2C 权威结果（体力值 / 冷却）。
        PayloadTypeRegistry.playC2S().register(
                RollerSkaterDashPayload.ID, RollerSkaterDashPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(
                RollerSkaterDashResultS2CPayload.ID, RollerSkaterDashResultS2CPayload.CODEC);
        // 清洁工清理被中断 / 完成时，让客户端同步退出「使用中」（服务端 stopUsingItem 不同步）。
        PayloadTypeRegistry.playS2C().register(
                CleanerStopS2CPayload.ID, CleanerStopS2CPayload.CODEC);
        // 养菇人：见手青 / 孢子菇造成的「低 san 视觉」（皮肤与手持物品闪烁）。
        PayloadTypeRegistry.playS2C().register(
                MushroomHallucinationS2CPayload.ID, MushroomHallucinationS2CPayload.CODEC);
        // 养菇人：本人名下「孢子已种 / 孢子菇已埋」的计数（右下角 0/3 HUD）。
        PayloadTypeRegistry.playS2C().register(
                MushroomPlantCountS2CPayload.ID, MushroomPlantCountS2CPayload.CODEC);
        // 修女：当前祷告目标名（只发给她本人，用于右下角常驻 HUD）。
        PayloadTypeRegistry.playS2C().register(
                NunPrayerTargetS2CPayload.ID, NunPrayerTargetS2CPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(
                PerformerAbilityPayload.ID,
                (payload, context) -> PerformerProvider.handleAbility(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                PerformerSelectTargetC2SPayload.ID,
                (payload, context) -> PerformerProvider.cycleTarget(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                PerformerPickTargetC2SPayload.ID,
                (payload, context) -> PerformerProvider.pickTarget(
                        context.player(), payload.targetName()));
        ServerPlayNetworking.registerGlobalReceiver(
                RollerSkaterDashPayload.ID,
                (payload, context) -> RollerSkaterProvider.handleDashRequest(context.player()));
    }
}
