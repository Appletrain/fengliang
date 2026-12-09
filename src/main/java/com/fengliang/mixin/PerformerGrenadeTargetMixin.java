package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.content.entity.GrenadeEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 手雷爆炸索敌兼容表演者皮套：上游 {@link GrenadeEntity#getPlayersAffectedByExplosion} 会检查
 * {@code PuppeteerBodyEntity#getOwner()} 是否存活；当表演者伪装成已死亡玩家时，若直接读伪装目标会导致皮套免疫全部手雷。
 * 此处仅在爆炸判定中把表演者皮套的归属映射回真实存活的表演者，不干扰皮套外观皮肤。
 */
@Mixin(GrenadeEntity.class)
public abstract class PerformerGrenadeTargetMixin {

    @WrapOperation(
            method = "getPlayersAffectedByExplosion",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/agmas/noellesroles/content/entity/PuppeteerBodyEntity;getOwner()Lnet/minecraft/world/entity/player/Player;"))
    private static Player fengliang$resolvePuppetOwnerForGrenade(PuppeteerBodyEntity body,
            Operation<Player> original) {
        if (body instanceof PerformerPuppetEntity puppet) {
            ServerPlayer performerOwner = PerformerPlaybackManager.ownerOf(puppet);
            if (performerOwner != null) {
                return performerOwner;
            }
        }
        return original.call(body);
    }
}
