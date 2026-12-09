package com.fengliang.mixin;

import com.fengliang.PerformerPuppetEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.content.item.SniperRifleItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

/**
 * 让狙击步枪射线索敌同样识别 {@link PerformerPuppetEntity}，
 * 使客户端狙击命中皮套时能够正确携带皮套实体 ID 触发服务端破套结算。
 */
@Mixin(SniperRifleItem.class)
public abstract class PerformerSniperTargetMixin {

    @WrapOperation(
            method = "getGunTarget(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/phys/HitResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/util/SniperProjectileUtil;getSniperHitResult(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/HitResult;"))
    private static HitResult fengliang$includePerformerPuppetInSniper(Entity shooter,
            Predicate<Entity> predicate, double distance, Operation<HitResult> original) {
        Predicate<Entity> extended = entity -> predicate.test(entity) || entity instanceof PerformerPuppetEntity;
        return original.call(shooter, extended, distance);
    }
}
