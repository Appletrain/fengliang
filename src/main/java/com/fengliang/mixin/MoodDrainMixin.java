package com.fengliang.mixin;

import com.fengliang.CowardConstants;
import com.fengliang.CowardPlayerComponent;
import com.fengliang.CowardProvider;
import com.fengliang.FengLiangComponents;
import com.fengliang.NunPrayerManager;
import com.fengliang.NunProvider;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.init.ModEffects;
import org.spongepowered.asm.mixin.Mixin;

import java.util.UUID;

/**
 * san 自然衰减倍率的统一入口：胆小鬼动态倍率 + 修女祷告的两种效果。
 *
 * <p>胆小鬼自身倍率钳制在 {@code [0.5, 2.0]}，且不再强行将已经低于 {@code 0.5} 的外部 {@code base}
 * 抬高到 {@code 0.5}。
 */
@Mixin(ModEffects.class)
public abstract class MoodDrainMixin {

    @WrapMethod(method = "getMoodDrainMultiplier(Lnet/minecraft/world/entity/LivingEntity;)F")
    private static float fengliang$moodDrainMultiplier(LivingEntity entity, Operation<Float> original) {
        float base = original.call(entity);
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return base;
        }

        UUID id = player.getUUID();
        if (NunPrayerManager.isProtected(id)) {
            return 0.0F;
        }
        if (NunPrayerManager.isPrayingNun(id)) {
            return base > 0.0F ? base * NunProvider.NUN_SAN_DRAIN_MULTIPLIER : base;
        }

        if (base <= 0.0F) {
            return base;
        }
        if (!CowardProvider.isActive(player)) {
            return base;
        }
        CowardPlayerComponent component = FengLiangComponents.COWARD.getNullable(player);
        if (component == null || !component.isSenseUnlocked()) {
            return base;
        }
        float factor = Mth.clamp(component.getCurrentSanMultiplier(),
                CowardConstants.MIN_SAN_MULTIPLIER, CowardConstants.MAX_SAN_MULTIPLIER);
        float maxCap = Math.max(base, CowardConstants.MAX_SAN_MULTIPLIER);
        return Math.min(base * factor, maxCap);
    }
}
