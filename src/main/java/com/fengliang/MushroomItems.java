package com.fengliang;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 养菇人的五件物品注册。
 *
 * <p>贴图全部借用原版素材（见 {@code assets/fengliang/models/item}）。注意 1.13 起
 * 蘑菇 / 菌类是<b>方块物品</b>，{@code textures/item/} 下没有它们的 png，模型的
 * {@code layer0} 必须指向 {@code minecraft:block/xxx}，否则会渲染成紫黑格子。
 * <ul>
 *   <li>蘑菇孢子 → {@code item/bone_meal}；</li>
 *   <li>见手青 → {@code block/red_mushroom}；</li>
 *   <li>孢子菇 → {@code block/brown_mushroom}；</li>
 *   <li>未知蘑菇 → {@code block/crimson_fungus}；</li>
 *   <li>毒蘑菇 → {@code block/warped_fungus}。</li>
 * </ul>
 *
 * <p>命名空间统一 {@code fengliang}：本模组的资源目录只有 {@code assets/fengliang}，
 * 用 {@code noellesroles} 会要求把模型塞进上游的资源包目录（与「资源只放 fengliang」冲突）。
 */
public final class MushroomItems {

    private static final ResourceKey<CreativeModeTab> FOOD_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("minecraft", "food_and_drinks"));

    /** 蘑菇孢子：右键地面种下一株成长中的蘑菇。 */
    public static final Item SPORE = register(MushroomConstants.SPORE_ID,
            new MushroomSporeItem(new Item.Properties().stacksTo(4)));

    /** 见手青：混入食物/饮料，吃下 -25 san 并强制幻觉（对 REAL 角色才掉 san）。 */
    public static final Item BLUE_BOLETE = register(MushroomConstants.BLUE_BOLETE_ID,
            new LacingMushroomItem(new Item.Properties().stacksTo(4), MushroomLacing.Kind.BLUE_BOLETE));

    /** 孢子菇：右键种下一朵棕蘑菇地雷（靠近自动爆，不造成伤害）。 */
    public static final Item SPORE_BOMB = register(MushroomConstants.SPORE_BOMB_ID,
            new SporeBombItem(new Item.Properties().stacksTo(4)));

    /** 未知蘑菇：混入食物/饮料，吃下获得随机药水效果。 */
    public static final Item UNKNOWN_MUSHROOM = register(MushroomConstants.UNKNOWN_MUSHROOM_ID,
            new LacingMushroomItem(new Item.Properties().stacksTo(4), MushroomLacing.Kind.UNKNOWN));

    /** 毒蘑菇：混入食物/饮料，2 分钟内被吃下 → 40 秒后毒发身亡。 */
    public static final Item POISON_MUSHROOM = register(MushroomConstants.POISON_MUSHROOM_ID,
            new LacingMushroomItem(new Item.Properties().stacksTo(4), MushroomLacing.Kind.POISON));

    private MushroomItems() {
    }

    private static Item register(ResourceLocation id, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(FOOD_TAB).register(entries -> {
            entries.accept(SPORE);
            entries.accept(BLUE_BOLETE);
            entries.accept(SPORE_BOMB);
            entries.accept(UNKNOWN_MUSHROOM);
            entries.accept(POISON_MUSHROOM);
        });
    }

    /**
     * 收获时随机给一只蘑菇。
     *
     * <p>用户 2026-12-02 概率表（合计 100%）：见手青 35%、毒蘑菇 5%、未知蘑菇 30%、
     * 孢子菇 30%。孢子本身不产出（只能从商店买），所以不在这张表里。
     */
    public static ItemStack randomMushroom(RandomSource random) {
        int roll = random.nextInt(100);
        Item item;
        if (roll < 35) {
            item = BLUE_BOLETE;
        } else if (roll < 40) {
            item = POISON_MUSHROOM;
        } else if (roll < 70) {
            item = UNKNOWN_MUSHROOM;
        } else {
            item = SPORE_BOMB;
        }
        return new ItemStack(item);
    }
}
