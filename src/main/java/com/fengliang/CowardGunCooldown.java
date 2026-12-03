package com.fengliang;

import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.init.ModItems;

/**
 * 胆小鬼「所有枪冷却 = 正常冷却 × 0.5」。
 *
 * <p>SRE 的枪击在 {@code GunShootPayload$Receiver} 里统一调
 * {@code player.getCooldowns().addCooldown(item, GameConstants.ITEM_COOLDOWNS...)}。
 * 本类由 {@code GunShootPayloadMixin} 在包处理期间写入当前射手，
 * 再由 {@code ItemCooldownsMixin} 在写入冷却的那一刻把 tick 数缩放，
 * 因此可以覆盖全部枪械而不用逐个包接收器改写。
 */
public final class CowardGunCooldown {

    private static final ThreadLocal<ServerPlayer> CURRENT_SHOOTER = new ThreadLocal<>();

    private CowardGunCooldown() {
    }

    public static void beginShot(ServerPlayer shooter) {
        CURRENT_SHOOTER.set(shooter);
    }

    public static void endShot() {
        CURRENT_SHOOTER.remove();
    }

    public static boolean isGun(Item item) {
        return item != null && isGunStack(new ItemStack(item));
    }

    /**
     * 直接按 {@link ItemStack} 判定是否为枪（不新建 ItemStack），供遍历背包时使用。
     * 覆盖 {@code guns} / {@code cooldown_guns} 两个标签，以及上游 guns.json 之外的扩展枪。
     */
    public static boolean isGunStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.is(TMMItemTags.GUNS) || stack.is(TMMItemTags.COOLDOWN_GUNS)) {
            return true;
        }
        return isGunItem(stack.getItem());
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

    /**
     * 返回缩放后的冷却 tick。
     *
     * <p>规则（用户 2026-11-14 确认，取代旧口径）：
     * <ul>
     *   <li>胆小鬼：只吃本职被动 ×0.5，<b>不再叠乘</b>镇静试剂的 ×0.5
     *       （旧口径叠乘后是 ×0.25，会让胆小鬼喝了药反而更慢）。</li>
     *   <li>非胆小鬼但饮用过镇静试剂：获得 ×0.5。</li>
     * </ul>
     */
    public static int scale(int ticks, Item item) {
        if (ticks <= 1 || !isGun(item)) {
            return ticks;
        }
        ServerPlayer shooter = CURRENT_SHOOTER.get();
        if (shooter == null) {
            return ticks;
        }
        // 2026-12-03：消费即清。上游 GunShootPayload$Receiver 每次开枪只写一次冷却
        // （反编译确认只有一处 addCooldown），所以读到就是唯一一次机会；
        // 在这里 remove 掉，即使 receive 中途抛异常也不会把射手残留到下一次别的冷却写入。
        CURRENT_SHOOTER.remove();
        float factor = 1.0F;
        if (CowardProvider.isActive(shooter)) {
            factor *= CowardConstants.GUN_COOLDOWN_FACTOR;
        } else {
            SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(shooter);
            if (sedative != null && sedative.isActive()) {
                factor *= CowardConstants.SEDATIVE_GUN_COOLDOWN_FACTOR;
            }
        }
        if (factor == 1.0F) {
            return ticks;
        }
        return Math.max(1, Math.round(ticks * factor));
    }
}
