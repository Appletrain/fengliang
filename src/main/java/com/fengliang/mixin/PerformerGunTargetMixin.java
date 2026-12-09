package com.fengliang.mixin;

import com.fengliang.PerformerPuppetEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.HitResult;
import org.agmas.noellesroles.content.item.BanditRevolverItem;
import org.agmas.noellesroles.content.item.OnceRevolverItem;
import org.agmas.noellesroles.content.item.PatrollerRevolverItem;
import org.agmas.noellesroles.content.item.SheriffRevolverItem;
import org.agmas.noellesroles.content.item.ZeroOneFiveGunItem;
import org.agmas.noellesroles.game.roles.innocence.fool.ExecutionerGunItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

/**
 * 让未原生识别 {@code PuppeteerBodyEntity} 的全部枪械（警长左轮、巡逻左轮、一次性左轮、
 * 强盗左轮、处刑者手枪、零一五手枪）的射线索敌同样识别 {@link PerformerPuppetEntity}，
 * 与服务端 {@code TMMItemTags.GUNS} 及各自发包处理器保持一致。
 *
 * <p>基础 {@code RevolverItem}、{@code StandardRevolverItem} 与 {@code DerringerItem}
 * 已原生识别父类 {@code PuppeteerBodyEntity}，天然覆盖表演者皮套。
 */
@Mixin({
        SheriffRevolverItem.class,
        PatrollerRevolverItem.class,
        OnceRevolverItem.class,
        BanditRevolverItem.class,
        ExecutionerGunItem.class,
        ZeroOneFiveGunItem.class
})
public abstract class PerformerGunTargetMixin {

    @WrapOperation(
            method = "getGunTarget(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/phys/HitResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getHitResultOnViewVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/HitResult;"))
    private static HitResult fengliang$includePerformerPuppet(Entity shooter,
            Predicate<Entity> predicate, double distance, Operation<HitResult> original) {
        Predicate<Entity> extended = entity -> predicate.test(entity) || entity instanceof PerformerPuppetEntity;
        return original.call(shooter, extended, distance);
    }
}
