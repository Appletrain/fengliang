package com.fengliang;

import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 胆小鬼恐惧判定的「武器索引」：按 {@link Item} 缓存判定结果，避免热路径反复查注册表与子串匹配。
 *
 * <p>注：{@link CowardGunCooldown#isGunStack} 覆盖标签 + 13 把硬编码扩展枪；
 * 这里仅用于胆小鬼恐惧判定，不影响枪械冷却缩放范围。
 */
public final class CowardWeaponIndex {

    private static final Set<ResourceLocation> KNIVES = Set.of(
            id("trainmurdermystery", "knife"),
            id("wathe", "knife"),
            id("noellesroles", "sp_knife"),
            id("noellesroles", "ninja_knife"),
            id("noellesroles", "stalker_knife"),
            id("noellesroles", "stalker_knife_offhand"),
            id("noellesroles", "throwing_knife"),
            id("noellesroles", "yinyang_sword"),
            id("noellesroles", "dream_diamond_sword"),
            id("huarolemods", "vengeance_knife"),
            id("timegap", "vendela_knife"),
            id("starrailexpress", "dnf_flying_knife"),
            id("starrailexpress", "dnf_blood_buy_flying_knife"),
            id("projektred", "projekt_red_sabre"),
            id("wofen", "wofen_dagger"),
            id("wofen", "wofen_sabre"),
            id("xiaoyu", "sanzhen_sword"),
            id("noellesroles", "fake_knife"),
            id("habitrain_core", "scapegoat_knife"),
            id("habitrain_core", "drone_fake_knife"),
            id("western_cowboy", "actor_knife"));

    private static final String[] GUN_KEYWORDS = {
            "gun", "revolver", "rifle", "shotgun", "derringer", "pistol"
    };

    private static final String[] GUN_EXCLUDES = {
            "magazine", "broken_gun", "maintenance", "ammo", "bullet", "craft"
    };

    /** 按物品实例缓存是否为威胁武器，避免每 4 tick 41 格重复做注册表与字符串扫描。 */
    private static final Map<Item, Boolean> WEAPON_CACHE = new ConcurrentHashMap<>();

    private CowardWeaponIndex() {
    }

    public static boolean isWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        Boolean cached = WEAPON_CACHE.get(item);
        if (cached != null) {
            return cached;
        }
        boolean result = isKnife(stack) || isGunLike(stack) || isBatOrBow(stack);
        WEAPON_CACHE.put(item, result);
        return result;
    }

    public static void clearCache() {
        WEAPON_CACHE.clear();
    }

    public static boolean isKnife(ItemStack stack) {
        ResourceLocation key = keyOf(stack);
        return key != null && KNIVES.contains(key);
    }

    public static boolean isGunLike(ItemStack stack) {
        if (CowardGunCooldown.isGunStack(stack)) {
            return true;
        }
        ResourceLocation key = keyOf(stack);
        if (key == null) {
            return false;
        }
        String path = key.getPath();
        for (String excluded : GUN_EXCLUDES) {
            if (path.contains(excluded)) {
                return false;
            }
        }
        for (String keyword : GUN_KEYWORDS) {
            if (path.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isBatOrBow(ItemStack stack) {
        return stack.is(TMMItemTags.HELD_LIKE_BAT_ITEMS) || stack.is(TMMItemTags.BOWS);
    }

    private static ResourceLocation keyOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
