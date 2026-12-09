package com.fengliang;

import io.wifi.starrailexpress.content.item.GrenadeItem;
import io.wifi.starrailexpress.content.item.StickyGrenadeItem;
import io.wifi.starrailexpress.content.item.TimedGrenadeItem;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.BlockHitResult;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.init.ModItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** 录制期动作收口 + 皮套被击中的强制结束判定。 */
public final class PerformerServerHooks {

    /** 常规视角下刀能触发致死刺杀的最短蓄力 tick（对齐上游 KnifeItem: > 8）。 */
    public static final int KNIFE_MIN_CHARGE_TICKS = PerformerRules.KNIFE_MIN_CHARGE_NORMAL;
    /** 短霰弹枪开火所需的最短使用 tick（与上游 ShortShotgunItem 一致）。 */
    public static final int SHOTGUN_MIN_CHARGE_TICKS = 4;

    private PerformerServerHooks() {
    }

    public static @Nullable PerformerPlayerComponent getRecordingComponent(@Nullable ServerPlayer player) {
        if (player == null || !PerformerProvider.isActive(player)) {
            return null;
        }
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.getNullable(player);
        return component != null && component.isRecording() ? component : null;
    }

    public static void recordAttack(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordAttack();
        }
    }

    public static void recordBatKill(@Nullable Player killer, @Nullable ResourceLocation deathReason) {
        if (!(killer instanceof ServerPlayer player) || deathReason == null) {
            return;
        }
        if (!GameConstants.DeathReasons.BAT.equals(deathReason)) {
            return;
        }
        if (!player.getMainHandItem().is(TMMItems.BAT)) {
            return;
        }
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordAttackOnce();
        }
    }

    public static void recordUse(@Nullable ServerPlayer player, @NotNull InteractionHand hand) {
        if (player == null) {
            return;
        }
        recordUse(player, hand, player.getItemInHand(hand));
    }

    public static void recordUse(@Nullable ServerPlayer player, @NotNull InteractionHand hand,
            @NotNull ItemStack snapshot) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || shouldSkipGenericUse(snapshot)) {
            return;
        }
        UseAnim anim = snapshot.getUseAnimation();
        if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
            c.recordAction(PerformerRecordedAction.visualConsume(c.getRecordedTick(), hand));
            return;
        }
        if (isChargeWeapon(snapshot)) {
            // 长按类武器的权威蓄力时长由 LivingEntityReleaseUseMixin 从原版剩余使用 tick 计算。
            return;
        }
        PerformerRecordedAction.Type special = classifySpecial(snapshot);
        if (special == PerformerRecordedAction.Type.POISON) {
            c.recordAction(PerformerRecordedAction.poison(c.getRecordedTick(), hand));
        } else {
            c.recordUse(hand);
        }
    }

    public static void recordUseBlock(@Nullable ServerPlayer player, @NotNull InteractionHand hand,
            @NotNull ItemStack snapshot, @NotNull BlockHitResult hit) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null) {
            return;
        }
        if (classifySpecial(snapshot) == PerformerRecordedAction.Type.DOOR_LOCK) {
            c.recordAction(PerformerRecordedAction.doorLock(c.getRecordedTick(), hand, hit));
        } else {
            c.recordUseBlock(hand, hit);
        }
    }

    /** 精确物品判别特殊动作，避免字符串 contains 误伤 poison_mushroom 等无关物品。 */
    public static @Nullable PerformerRecordedAction.Type classifySpecial(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(TMMItems.GRENADE)
                || stack.is(TMMItems.STICKY_GRENADE)
                || stack.is(TMMItems.TIMED_GRENADE)) {
            return PerformerRecordedAction.Type.GRENADE_THROW;
        }
        if (stack.is(TMMItems.POISON_VIAL)) {
            return PerformerRecordedAction.Type.POISON;
        }
        if (stack.is(TMMItems.LOCKPICK) || stack.is(TMMItems.KEY) || stack.is(TMMItems.CROWBAR)) {
            return PerformerRecordedAction.Type.DOOR_LOCK;
        }
        return null;
    }

    /**
     * 松手录制：使用原版权威蓄力时长（{@code getUseDuration - getUseItemRemainingTicks}）与实际手别，
     * 校验冷却/旁观/最短蓄力门槛，根除短喷 1-tick 点按连发与切槽瞬发刺杀漏洞。
     */
    public static void recordReleaseUse(@Nullable ServerPlayer player, @NotNull ItemStack held,
            @NotNull InteractionHand hand, int chargeTicks) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || held.isEmpty() || player.isSpectator() || !player.isAlive()) {
            return;
        }
        if (!isChargeWeapon(held)) {
            return;
        }
        int tick = c.getRecordedTick();
        int safeCharge = Math.max(0, chargeTicks);
        if (held.is(TMMItems.GRENADE)
                || held.is(TMMItems.STICKY_GRENADE)
                || held.is(TMMItems.TIMED_GRENADE)) {
            if (GrenadeItem.isAnyGrenadeOnCooldown(player)) {
                return;
            }
            int maxCharge = held.is(TMMItems.TIMED_GRENADE)
                    ? TimedGrenadeItem.FUSE_TICKS
                    : (held.is(TMMItems.STICKY_GRENADE)
                            ? StickyGrenadeItem.MAX_CHARGE_TIME
                            : GrenadeItem.MAX_CHARGE_TIME);
            c.recordAction(PerformerRecordedAction.grenadeThrow(
                    tick, hand, Math.min(maxCharge, safeCharge)));
            return;
        }
        if (held.is(ModItems.SHORT_SHOTGUN)) {
            if (safeCharge < SHOTGUN_MIN_CHARGE_TICKS
                    || player.getCooldowns().isOnCooldown(ModItems.SHORT_SHOTGUN)) {
                return;
            }
            c.recordAction(PerformerRecordedAction.shotgunFire(tick, safeCharge));
            return;
        }
        if (held.is(TMMItems.KNIFE)) {
            int minCharge = PerformerRules.requiredKnifeChargeTicks(
                    player.hasEffect(ModEffects.TWO_DIMENSIONAL_CAMERA));
            if (safeCharge >= minCharge) {
                c.recordAction(PerformerRecordedAction.knifeStab(tick, safeCharge));
            }
        }
    }

    /** 通用松手：仅对非长按武器记录（避免同一次长按武器既记专属动作又记 RELEASE_USE_ITEM）。 */
    public static void recordGenericReleaseUse(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || !player.isUsingItem()) {
            return;
        }
        if (isChargeWeapon(player.getUseItem())) {
            return;
        }
        c.recordReleaseUse();
    }

    public static void recordSwing(@Nullable ServerPlayer player, @NotNull InteractionHand hand) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || player.isUsingItem()) {
            return;
        }
        if (player.getItemInHand(hand).is(TMMItemTags.GUNS)) {
            return;
        }
        c.recordSwing(hand);
    }

    public static void recordSelectSlot(@Nullable ServerPlayer player, int slot) {
        if (slot < 0 || slot >= 9) {
            return;
        }
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordSelectSlot(slot);
        }
    }

    public static void recordGunShoot(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null) {
            return;
        }
        if (player.getMainHandItem().is(TMMItems.SNIPER_RIFLE)) {
            recordSniperShoot(player);
        } else {
            c.recordGunShoot();
        }
    }

    public static void recordSniperShoot(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null) {
            return;
        }
        var look = player.getLookAngle();
        c.recordSniperShoot(look.x, look.y, look.z);
    }

    public static boolean isChargeWeapon(@NotNull ItemStack stack) {
        return stack.is(TMMItems.KNIFE)
                || stack.is(TMMItems.GRENADE)
                || stack.is(TMMItems.STICKY_GRENADE)
                || stack.is(TMMItems.TIMED_GRENADE)
                || stack.is(ModItems.SHORT_SHOTGUN);
    }

    public static boolean shouldSkipGenericUse(@NotNull ItemStack stack) {
        return stack.is(TMMItemTags.GUNS)
                || stack.is(TMMItems.SNIPER_RIFLE)
                || stack.is(TMMItems.DERRINGER);
    }

    /** 玩家用武器命中皮套时击杀皮套（生成尸体）；返回 true 表示调用方应取消原本的攻击结算。 */
    public static boolean stopPlaybackByWeaponTarget(@Nullable Entity target,
            @Nullable ServerPlayer attacker, @NotNull ResourceLocation deathReason) {
        if (!(target instanceof PuppeteerBodyEntity puppet)
                || !PerformerPlaybackManager.isPuppet(target)) {
            return false;
        }
        return PerformerPlaybackManager.killPuppetByWeapon(puppet, attacker, deathReason);
    }
}
