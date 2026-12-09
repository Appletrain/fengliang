package com.fengliang;

import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * 胆小鬼与镇静试剂「所有枪冷却 = 正常冷却 × 0.5」（两者互斥，不叠乘为 0.25）。
 *
 * <p>由 {@code ItemCooldownsMixin} 通过 {@code ServerItemCooldownsAccessor} 直接传入真实
 * {@link ServerPlayer}，覆盖不走 {@code GunShootPayload} 的全部枪械；同时对上游开局安全期锁定冷却
 * （{@code GameUtils#addItemCooldowns} 与 {@code ModEffects.SAFE_TIME}）做可重入豁免，防止提前开枪。
 */
public final class CowardGunCooldown {

    private static final ThreadLocal<Integer> EXEMPT_DEPTH = new ThreadLocal<>();

    private CowardGunCooldown() {
    }

    /** 进入豁免上下文（必须配合 {@code try / finally} 调用 {@link #popExempt()}）。 */
    public static void pushExempt() {
        Integer depth = EXEMPT_DEPTH.get();
        EXEMPT_DEPTH.set(depth == null ? 1 : depth + 1);
    }

    /** 退出豁免上下文；归零时彻底清理 ThreadLocal。 */
    public static void popExempt() {
        Integer depth = EXEMPT_DEPTH.get();
        if (depth == null || depth <= 1) {
            EXEMPT_DEPTH.remove();
        } else {
            EXEMPT_DEPTH.set(depth - 1);
        }
    }

    public static boolean isExempt() {
        Integer depth = EXEMPT_DEPTH.get();
        return depth != null && depth > 0;
    }

    /** 零分配判断 Item 是否为枪（无需构造临时 ItemStack）。 */
    @SuppressWarnings("deprecation")
    public static boolean isGun(@Nullable Item item) {
        if (item == null) {
            return false;
        }
        var holder = item.builtInRegistryHolder();
        return holder.is(TMMItemTags.GUNS)
                || holder.is(TMMItemTags.COOLDOWN_GUNS)
                || isGunItem(item);
    }

    /** 直接按 {@link ItemStack} 判定是否为枪（覆盖标签与 13 把扩展枪）。 */
    public static boolean isGunStack(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.is(TMMItemTags.GUNS)
                || stack.is(TMMItemTags.COOLDOWN_GUNS)
                || isGunItem(stack.getItem());
    }

    private static boolean isGunItem(Item item) {
        return item == ModItems.SHORT_SHOTGUN
                || item == ModItems.BANDIT_REVOLVER
                || item == ModItems.PATROLLER_REVOLVER
                || item == ModItems.SHERIFF_REVOLVER
                || item == ModItems.ONCE_REVOLVER
                || item == ModItems.VENGEANCE_DERRINGER
                || item == ModItems.EXECUTIONER_GUN
                || item == ModItems.ZERO_ONE_FIVE_GUN
                || item == ModItems.TRAPPER_NET_GUN
                || item == ModItems.FAKE_REVOLVER
                || item == TMMItems.SNIPER_RIFLE
                || item == TMMItems.STANDARD_REVOLVER
                || item == TMMItems.DERRINGER;
    }

    /** 纯计算接口：按给定冷却倍率缩放 tick（便于单元测试）。 */
    public static int scaleTicks(int ticks, boolean cowardActive, boolean sedativeActive) {
        if (ticks <= 1) {
            return ticks;
        }
        float factor = 1.0F;
        if (cowardActive) {
            factor = CowardConstants.GUN_COOLDOWN_FACTOR;
        } else if (sedativeActive) {
            factor = CowardConstants.SEDATIVE_GUN_COOLDOWN_FACTOR;
        }
        if (factor == 1.0F) {
            return ticks;
        }
        return Math.max(1, Math.round(ticks * factor));
    }

    /** 返回缩放后的冷却 tick（开局安全期锁定或豁免上下文内保持原冷却，绝不减半）。 */
    public static int scale(@Nullable ServerPlayer shooter, int ticks, @Nullable Item item) {
        if (shooter == null || ticks <= 1 || isExempt()
                || shooter.hasEffect(ModEffects.SAFE_TIME)
                || !isGun(item)) {
            return ticks;
        }
        boolean coward = CowardProvider.isActive(shooter);
        boolean sedative = false;
        if (!coward) {
            SedativePlayerComponent comp = FengLiangComponents.SEDATIVE.getNullable(shooter);
            sedative = comp != null && comp.isActive();
        }
        return scaleTicks(ticks, coward, sedative);
    }
}
