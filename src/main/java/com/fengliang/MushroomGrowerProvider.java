package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RoleInventoryProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.definition.RoleVisibilityProfile;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 养菇人（{@code noellesroles:mushroom_grower}）。
 *
 * <p>用户 2026-12-01 口径：<b>杀手中立</b>，可以在商店买到 / 种出各种蘑菇，
 * 用它们给杀手阵营制造便利。字段组合与清洁工 / 上游嬉命人 / 爱慕者一致：
 * {@code neutralForKiller=true}、{@code neutrals=false}、{@code innocent=false}、
 * {@code canUseKiller=false} —— 算杀手阵营（{@code isKillerTeam}）、但不拿刀、进不了杀手池。
 *
 * <p>刷新 60%（{@code enableChance=6000}）、max 1、无人数门槛；心情 {@code FAKE} + 浅粉
 * {@code (255,192,203)}（由 {@link RoleRuntimeFix#forceNeutralMood} 写入）。
 *
 * <p>五项商品与四种蘑菇效果见 {@link MushroomItems} / {@link MushroomLacing}；
 * 蘑菇植株与爆弹见 {@link GrowingMushroomEntity} / {@link SporeBombEntity}。
 */
public final class MushroomGrowerProvider {

    public static final RoleKey KEY = RoleKey.of(MushroomConstants.NS, "mushroom_grower");

    private MushroomGrowerProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF6B8E5A) // 菌绿：与杀手血红、中立浅粉区分
                        // 心情口径与清洁工逐项一致：FAKE 假心情（san 不降），
                        // 心情色由 RoleRuntimeFix 写成浅粉 (255,192,203)。
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.mushroom_grower")
                        .descriptionKey("role.fengliang.mushroom_grower.description")
                        .simpleDescriptionKey("role.fengliang.mushroom_grower.simple")
                        .objectivesKey("role.fengliang.mushroom_grower.objectives")
                        .build())
                .faction(RoleFactionProfile.builder()
                        // 2026-12-09 用户口径：与上游秃鹫（Vulture）完全一致 ——「中立 = 开」+
                        // 「杀手中立 = 开」。core 的 RoleRuntimeOverlayApplier 会先 setNeutralForKiller
                        // 再 setNeutrals(neutral)，旧的 notNeutral() 会把副作用写回 false，导致
                        // 上游按「非中立」渲染：HUD 出杀手刀标、结算头像落进平民列。显式 neutral() 后
                        // isNeutrals 恒为 true，图标与结算分栏都跟上秃鹫。
                        .neutral()
                        .neutralForKiller()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(6000) // 60%，用户 2026-12-01 选定
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                // 透视：按本能透视键才显示自己种的蘑菇（用户选「C 按键才透视」）。
                // 上游 isInstinctEnabled() 要求 role.canUseInstinct() 为真，不配这项按键没反应。
                .visibility(RoleVisibilityProfile.builder()
                        .canUseInstinct()
                        .instinctNightVision()
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                // 开局自带 1 个蘑菇孢子（用户 2026-12-01 选定）。
                .inventory(RoleInventoryProfile.builder()
                        .item(new ItemStack(MushroomItems.SPORE))
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(MushroomGrowerProvider::shopEntries)
                        .build())
                .book(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.mushroom_grower.intro.title"),
                                Component.translatable("role.fengliang.mushroom_grower.simple")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.mushroom_grower.detail.title"),
                                Component.translatable("role.fengliang.mushroom_grower.description")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.mushroom_grower.story.title"),
                                Component.translatable("book.fengliang.mushroom_grower.story.body"))))
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));
    }

    /**
     * 商店五项：孢子 100、见手青 25、孢子菇 50、未知蘑菇 50、毒蘑菇 250。
     * 用户 2026-12-01 选定「不限购、无购买冷却」，所以全部用最朴素的 {@link ShopEntry}。
     */
    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(new ShopEntry(new ItemStack(MushroomItems.SPORE),
                MushroomConstants.PRICE_SPORE, ShopEntry.Type.TOOL));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.BLUE_BOLETE),
                MushroomConstants.PRICE_BLUE_BOLETE, ShopEntry.Type.POISON));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.SPORE_BOMB),
                MushroomConstants.PRICE_SPORE_BOMB, ShopEntry.Type.POISON));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.UNKNOWN_MUSHROOM),
                MushroomConstants.PRICE_UNKNOWN, ShopEntry.Type.POISON));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.POISON_MUSHROOM),
                MushroomConstants.PRICE_POISON, ShopEntry.Type.POISON));
        return entries;
    }
}
