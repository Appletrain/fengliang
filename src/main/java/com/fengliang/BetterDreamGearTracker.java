package com.fengliang;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.init.ModItems;

import java.util.List;

/**
 * 更好的 Dream 的装备状态维护（低频校正，不再每 tick 遍历全服玩家；
 * 避免依赖购买/狂暴生命周期的临时状态）。
 *
 * <ul>
 * <li><b>钻石剑</b>：仅更好的 Dream 且处于狂暴时，主手钻石剑获得 +5 攻击力（7 → 12），
 * 伤害仍走原版的蓄力曲线与暴击判定；离开该状态立即移除。</li>
 * <li><b>重锤</b>：仅更好的 Dream <b>自己</b>、且正处于狂暴时，其物品栏里的重锤才补上
 * 原版「风暴 I」；补上之后永久保留（狂暴结束不消失）。狂暴结束后再购买的、以及
 * 其他角色拿到的重锤都不会带附魔。附魔效果由
 * {@link com.fengliang.mixin.DreamMaceWindBurstMixin} 补触发。</li>
 * </ul>
 */
public final class BetterDreamGearTracker {

    /** 狂暴钻石剑的攻击力修饰符 id。 */
    private static final ResourceLocation SWORD_POWER_ID =
            ResourceLocation.fromNamespaceAndPath(NunProvider.MOD_ID, "better_dream_sword_power");
    /** 钻石剑基础 7 → 12 的差额。 */
    private static final double SWORD_POWER_BONUS = 5.0D;
    /** 装备状态校正间隔（tick）：每 0.25 秒一次，不再每 tick 遍历全服玩家。 */
    private static final int GEAR_CHECK_INTERVAL_TICKS = 5;
    /** 物品栏补附魔的扫描间隔（tick）：每 1 秒一次。 */
    private static final int INVENTORY_SCAN_INTERVAL_TICKS = 20;

    private static final AttributeModifier SWORD_POWER = new AttributeModifier(
            SWORD_POWER_ID, SWORD_POWER_BONUS, AttributeModifier.Operation.ADD_VALUE);

    private BetterDreamGearTracker() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int tick = server.getTickCount();
            if (tick % GEAR_CHECK_INTERVAL_TICKS != 0) {
                return;
            }
            boolean scanInventory = tick % INVENTORY_SCAN_INTERVAL_TICKS == 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                updateSwordPower(player);
                // 风暴重锤只属于“正在狂暴的更好的 Dream 本人”，其他人、其他时间都不处理。
                if (scanInventory
                        && BetterDreamProvider.isBetterDream(player)
                        && DreamPlayerComponent.isBerserk(player)) {
                    ensureMaceWindBurst(player);
                }
            }
        });
    }

    // ── 钻石剑：狂暴加成 ────────────────────────────────────────

    private static void updateSwordPower(ServerPlayer player) {
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) {
            return;
        }
        boolean wanted = BetterDreamProvider.isBetterDream(player)
                && DreamPlayerComponent.isBerserk(player)
                && player.getMainHandItem().is(ModItems.DREAM_DIAMOND_SWORD);
        boolean present = attack.hasModifier(SWORD_POWER_ID);
        if (wanted && !present) {
            attack.addTransientModifier(SWORD_POWER);
        } else if (!wanted && present) {
            attack.removeModifier(SWORD_POWER_ID);
        }
    }

    // ── 重锤：狂暴期间获得的风暴 I（补上后永久保留） ────────────

    private static void ensureMaceWindBurst(ServerPlayer player) {
        boolean changed = false;
        var inventory = player.getInventory();
        for (List<ItemStack> compartment : List.of(inventory.items, inventory.armor, inventory.offhand)) {
            for (ItemStack stack : compartment) {
                if (stack.isEmpty() || !stack.is(ModItems.DREAM_MACE)) {
                    continue;
                }
                changed |= applyWindBurst(player, stack);
            }
        }
        if (changed) {
            player.inventoryMenu.broadcastChanges();
        }
    }

    /**
     * @return 是否真的写入了附魔（用于决定是否需要同步背包）
     */
    private static boolean applyWindBurst(ServerPlayer player, ItemStack stack) {
        Holder<Enchantment> windBurst = windBurst(player);
        if (windBurst == null) {
            return false;
        }
        ItemEnchantments current = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (current.getLevel(windBurst) >= 1) {
            return false;
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.set(windBurst, 1);
        stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
        return true;
    }

    private static Holder<Enchantment> windBurst(ServerPlayer player) {
        try {
            return player.level().registryAccess()
                    .registryOrThrow(Registries.ENCHANTMENT)
                    .getHolderOrThrow(Enchantments.WIND_BURST);
        } catch (RuntimeException ignored) {
            // 数据包未加载风暴附魔时不处理，避免影响主流程。
            return null;
        }
    }
}
