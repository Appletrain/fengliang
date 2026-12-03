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
 * <p>上游 {@code SREPlayerMoodComponent.serverTick()} 每 tick 都会重新调用
 * {@code ModEffects.getMoodDrainMultiplier(player)}，并且是<b>直接写 mood 字段</b>
 * （{@code mood -= tasks.size() * MOOD_DRAIN * 倍率}），不经过 {@code addMood}/{@code setMood}。
 * 所以「心情不下降」与「san 消耗翻倍」都必须在这里处理自然衰减，
 * 直接扣心情的调用则由 {@link SREPlayerMoodComponentMixin} 负责。
 *
 * <p>边界：
 * <ul>
 *   <li>被祷告者直接返回 0（自然衰减归零）；</li>
 *   <li>祷告中的修女把倍率 ×2，但原值为 0（免疫）时仍保持 0；</li>
 *   <li>胆小鬼自己的倍率先 clamp 到 [0.5, 2.0]，叠乘后的结果再 clamp 一次；</li>
 *   <li>上游返回 0（MOOD_DRAIN_IMMUNITY 等）时原样返回，避免把免疫重新变成掉 san。</li>
 * </ul>
 */
@Mixin(ModEffects.class)
public abstract class MoodDrainMixin {

    @WrapMethod(method = "getMoodDrainMultiplier(Lnet/minecraft/world/entity/LivingEntity;)F")
    private static float fengliang$moodDrainMultiplier(LivingEntity entity, Operation<Float> original) {
        // 注意：@WrapMethod 的 original.call(...) 必须原样转发「被包裹方法」的实参。
        // getMoodDrainMultiplier(LivingEntity) 是 1 参方法，漏传会抛
        // IncorrectArgumentCountException（Expected 1 but got 0, Expected types [class_1309]），
        // 该异常在服务端 tick 里抛出会使整 tick 崩溃、随后关服卡死被看门狗判定为 crash。
        float base = original.call(entity);
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return base;
        }

        UUID id = player.getUUID();
        // 用户 2026-12-02：被祷告者在修女完成下个任务前，心情不会下降。
        if (NunPrayerManager.isProtected(id)) {
            return 0.0F;
        }
        // 用户 2026-12-02：修女祷告期间自身 san 消耗翻倍（免疫仍保持免疫）。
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
        return Mth.clamp(base * factor,
                CowardConstants.MIN_SAN_MULTIPLIER, CowardConstants.MAX_SAN_MULTIPLIER);
    }
}
