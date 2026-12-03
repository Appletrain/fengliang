package com.fengliang.mixin;

import com.fengliang.NunPrayerManager;
import com.fengliang.NunProvider;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.UUID;

/**
 * 直接扣/设心情时的修女祷告拦截。
 *
 * <p>上游的<b>自然衰减</b>是直接写 mood 字段（见 {@link MoodDrainMixin}），
 * 但事件、技能、惩罚等大量地方是显式调用 {@code addMood(负数)} 或 {@code setMood(更低值)}，
 * 这两条路绕不过衰减倍率，所以在这里单独兜住：
 * <ul>
 *   <li>被祷告者：负向 {@code addMood} 直接归零，{@code setMood} 不允许低于当前值；</li>
 *   <li>祷告中的修女：负向 {@code addMood} 的幅度 ×2。</li>
 * </ul>
 *
 * <p>只改参数不改控制流，避免影响上游对非 REAL 角色的处理（非 REAL 一律强制 mood=1.0）。
 */
@Mixin(SREPlayerMoodComponent.class)
public abstract class SREPlayerMoodComponentMixin {

    @ModifyVariable(method = "addMood", at = @At("HEAD"), argsOnly = true)
    private float fengliang$adjustAddedMood(float delta) {
        SREPlayerMoodComponent self = (SREPlayerMoodComponent) (Object) this;
        Player player = self.getPlayer();
        if (player == null || player.level().isClientSide() || delta >= 0.0F) {
            return delta;
        }
        UUID id = player.getUUID();
        // 用户 2026-12-02：被祷告者的心情不会下降。
        if (NunPrayerManager.isProtected(id)) {
            return 0.0F;
        }
        // 用户 2026-12-02：修女祷告期间 san 消耗翻倍。
        if (NunPrayerManager.isPrayingNun(id)) {
            return delta * NunProvider.NUN_SAN_DRAIN_MULTIPLIER;
        }
        return delta;
    }

    @ModifyVariable(method = "setMood", at = @At("HEAD"), argsOnly = true)
    private float fengliang$blockDirectMoodDrop(float value) {
        SREPlayerMoodComponent self = (SREPlayerMoodComponent) (Object) this;
        Player player = self.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return value;
        }
        if (NunPrayerManager.isProtected(player.getUUID()) && value < self.getMood()) {
            return self.getMood();
        }
        return value;
    }
}
