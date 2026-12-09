package com.fengliang;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.init.ModItems;

import java.util.List;

/**
 * 更好的 Dream 的风暴重锤附魔维护。
 *
 * <p>钻石剑狂暴 +5 伤害已改为在 {@link com.fengliang.mixin.DreamDiamondSwordDamageMixin}
 * 攻击瞬间按状态直接加算，避免属性修饰符轮询延迟与切武器串伤；
 * 重锤则在激活狂暴或狂暴期间购买时即时补上原版「风暴 I」，并保留每 20 tick 低频兜底扫描
 * （覆盖狂暴期间拾取的地上重锤、光标槽与合成栏）。补上后永久保留。
 */
public final class BetterDreamGearTracker {

    /** 物品栏兜底补附魔扫描间隔（tick）：每 1 秒一次。 */
    private static final int INVENTORY_SCAN_INTERVAL_TICKS = 20;

    private BetterDreamGearTracker() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % INVENTORY_SCAN_INTERVAL_TICKS != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (BetterDreamProvider.isBetterDream(player)
                        && DreamPlayerComponent.isBerserk(player)) {
                    ensureMaceWindBurst(player);
                }
            }
        });
    }

    /**
     * 扫描更好的 Dream 的背包、装备、副手、合成栏与光标槽，将所有重锤补上「风暴 I」。
     */
    public static void ensureMaceWindBurst(ServerPlayer player) {
        boolean changed = false;
        var inventory = player.getInventory();
        for (List<ItemStack> compartment : List.of(inventory.items, inventory.armor, inventory.offhand)) {
            for (ItemStack stack : compartment) {
                if (!stack.isEmpty() && stack.is(ModItems.DREAM_MACE)) {
                    changed |= applyWindBurst(player, stack);
                }
            }
        }
        CraftingContainer craftSlots = player.inventoryMenu.getCraftSlots();
        for (int i = 0; i < craftSlots.getContainerSize(); i++) {
            ItemStack stack = craftSlots.getItem(i);
            if (!stack.isEmpty() && stack.is(ModItems.DREAM_MACE)) {
                changed |= applyWindBurst(player, stack);
            }
        }
        if (player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            if (!carried.isEmpty() && carried.is(ModItems.DREAM_MACE)) {
                changed |= applyWindBurst(player, carried);
            }
        }
        if (changed) {
            player.inventoryMenu.broadcastChanges();
            if (player.containerMenu != null && player.containerMenu != player.inventoryMenu) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    /**
     * @return 是否真的写入了附魔（用于决定是否需要同步背包）
     */
    public static boolean applyWindBurst(ServerPlayer player, ItemStack stack) {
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
        return player.level().registryAccess()
                .registry(Registries.ENCHANTMENT)
                .flatMap(registry -> registry.getHolder(Enchantments.WIND_BURST))
                .orElse(null);
    }
}
