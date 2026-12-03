package com.fengliang;

import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * 胆小鬼恐惧判定的「武器索引」：只认带刀、带枪、带钝器/远程的人，不再看阵营。
 *
 * <p>用户 2026-11-30 确认的口径：
 * <ul>
 *   <li>只检测<b>带刀与带枪</b>的玩家，不看阵营 —— 清洁工（杀手中立、只有扫帚）、
 *       空手杀手不再制造恐惧；平民捡到左轮、拿刀、拿球棒反而会吓人；</li>
 *   <li>球棒与弓弩<b>全算</b>（含假球棒）；</li>
 *   <li>假刀、道具刀、假左轮<b>都算</b> —— 外观一致即算，玩家隔着距离分不清真假；</li>
 *   <li>装饰与工具<b>不算</b>：勇剑沃柏尔背饰、战神之刃、剑载核心、厨刀、仁之剑
 *       （只造 1 点伤害 + 扣 san，杀不了人）、破损的枪、枪械保养工具、弹匣；</li>
 *   <li>刀/枪藏在背包任意格都算（与原有 {@code carriesGun} 一致）。</li>
 * </ul>
 *
 * <p>为什么不按 id 关键字扫刀：SRE 没有刀标签，而 id 里带 sword/blade 的物品混了背饰
 * （{@code hats:pifu_brave_sword_back}）、剑载核心（{@code qihai:blitz_core_sword}）、
 * 厨刀（{@code refurbished_furniture:knife}）等非武器，关键字扫必然误报，所以用白名单。
 * 枪相反：模组枪基本都用 {@code *_revolver / *_rifle / *_pistol} 命名，关键字扫覆盖面更大，
 * 只需排掉弹匣、破损枪、保养工具这三类。
 *
 * <p>注意：这里的「是枪」只用于恐惧判定，<b>不影响</b> {@link CowardGunCooldown} 的
 * 「所有枪冷却 ×0.5」——那套仍以 {@code isGunStack}（标签 + 17 把硬编码）为准，
 * 避免把 qihai 那批不走 SRE 冷却的枪一并改掉。
 */
public final class CowardWeaponIndex {

    /** 能杀人或至少会伤人的刀剑，加 4 把「看着像刀」的假刀（用户确认都算）。 */
    private static final Set<ResourceLocation> KNIVES = Set.of(
            // 杀手刀（两套命名空间都指同一把）
            id("trainmurdermystery", "knife"),
            id("wathe", "knife"),
            // 角色专属刀剑
            id("noellesroles", "sp_knife"),              // 老兵短刀
            id("noellesroles", "ninja_knife"),            // 苦无
            id("noellesroles", "stalker_knife"),          // 潜行者主手刀
            id("noellesroles", "stalker_knife_offhand"),  // 潜行者副手刀
            id("noellesroles", "throwing_knife"),         // 飞刀
            id("noellesroles", "yinyang_sword"),          // 黑白之剑
            id("noellesroles", "dream_diamond_sword"),    // Dream 钻石剑
            id("huarolemods", "vengeance_knife"),         // 连环之刃
            id("timegap", "vendela_knife"),               // 悬念（投掷刀）
            id("starrailexpress", "dnf_flying_knife"),    // DNF 飞刀
            id("starrailexpress", "dnf_blood_buy_flying_knife"),
            id("projektred", "projekt_red_sabre"),        // 袖剑
            id("wofen", "wofen_dagger"),                  // 制式小刀
            id("wofen", "wofen_sabre"),                   // 沃芬太刀
            id("xiaoyu", "sanzhen_sword"),                // 三真剑
            // 假刀 / 道具刀：外观一致即算
            id("noellesroles", "fake_knife"),
            id("habitrain_core", "scapegoat_knife"),
            id("habitrain_core", "drone_fake_knife"),
            id("western_cowboy", "actor_knife"));

    /** 枪的 id 关键字（不含前缀命名空间）。 */
    private static final String[] GUN_KEYWORDS = {
            "gun", "revolver", "rifle", "shotgun", "derringer", "pistol"
    };

    /** 关键字命中但这些其实不是枪，先排除。顺序有意义：排除先于包含。 */
    private static final String[] GUN_EXCLUDES = {
            "magazine",   // qihai:*_magazine 弹匣
            "broken_gun", // starrailexpress:broken_gun 破损的枪（无法拾取）
            "maintenance",// noellesroles:sheriff_gun_maintenance 枪械保养工具
            "ammo", "bullet", "craft"
    };

    private CowardWeaponIndex() {
    }

    /** 这件物品是否让持有者「构成威胁」：刀 / 枪 / 球棒 / 弓弩。 */
    public static boolean isWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return isKnife(stack) || isGunLike(stack) || isBatOrBow(stack);
    }

    /** 白名单刀（含假刀）。 */
    public static boolean isKnife(ItemStack stack) {
        ResourceLocation key = keyOf(stack);
        return key != null && KNIVES.contains(key);
    }

    /**
     * 枪：先走上游标签 + 硬编码（{@link CowardGunCooldown#isGunStack}），
     * 再用 id 关键字兜住标签没收录的模组枪（qihai 整套步枪/手枪、连环之枪、左轮手枪等）。
     */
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

    /** 球棒与弓弩：直接用上游标签，模组自己往标签里加就自动生效。 */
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
