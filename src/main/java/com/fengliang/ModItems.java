package com.fengliang;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

/**
 * 本模组的物品注册。
 *
 * <p>目前只有冰淇淋：不可合成、无增益、无饱食度回复，但满饱食度也能吃。
 */
public final class ModItems {

    private static final ResourceKey<CreativeModeTab> FOOD_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("minecraft", "food_and_drinks"));

    public static final Item ICE_CREAM = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath("noellesroles", "ice_cream"),
            new IceCreamItem(new Item.Properties()
                    .stacksTo(4)
                    .food(new FoodProperties.Builder()
                            .nutrition(0)
                            .saturationModifier(0.0F)
                            .alwaysEdible()
                            .build())));

    /** 棉花管理员商店物品；无耐久、无右键功能。 */
    public static final Item COTTON_LEAD = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath("noellesroles", "cotton_lead"),
            new CottonLeadItem(new Item.Properties().stacksTo(1)));

    /** 胆小鬼商店物品：镇静试剂。用自有命名空间，避免覆盖上游 assets/noellesroles。
     *  不能直接饮用，只能对食物拼盘 / 饮料托盘右键下药（见 {@link SedativePlacer}）；
     *  视觉上归入原版 food_and_drinks 标签页。 */
    public static final Item SEDATIVE = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath("fengliang", "sedative"),
            new SedativeItem(new Item.Properties().stacksTo(4)));

    private ModItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(FOOD_TAB)
                .register(entries -> {
                    entries.accept(ICE_CREAM);
                    entries.accept(SEDATIVE);
                });
    }
}
