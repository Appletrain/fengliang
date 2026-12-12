package com.fengliang;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * 本模组的物品注册。
 *
 * <p>目前包含：冰淇淋（不可合成、纯食物）、镇静试剂、扫帚（3D 模型工具）。
 */
public final class ModItems {

    private static final ResourceKey<CreativeModeTab> FOOD_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("minecraft", "food_and_drinks"));

    private static final ResourceKey<CreativeModeTab> TOOLS_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("minecraft", "tools_and_utilities"));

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

    /** 棉花管理员商店物品；无耐久、无右键功能。
     *
     *  <p>2026-12-09 用户口径：手持该物品时触及距离 +1 格，用原版属性修饰符实现
     *  （{@code player.block_interaction_range} 与 {@code player.entity_interaction_range}，
     *  只在主手生效），不需要任何代码逻辑。 */
    private static final ResourceLocation COTTON_LEAD_BLOCK_REACH_ID =
            ResourceLocation.fromNamespaceAndPath("noellesroles", "cotton_lead_block_reach");
    private static final ResourceLocation COTTON_LEAD_ENTITY_REACH_ID =
            ResourceLocation.fromNamespaceAndPath("noellesroles", "cotton_lead_entity_reach");

    public static final Item COTTON_LEAD = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath("noellesroles", "cotton_lead"),
            new CottonLeadItem(new Item.Properties()
                    .stacksTo(1)
                    .attributes(ItemAttributeModifiers.builder()
                            .add(Attributes.BLOCK_INTERACTION_RANGE,
                                    new AttributeModifier(COTTON_LEAD_BLOCK_REACH_ID, 1.0,
                                            AttributeModifier.Operation.ADD_VALUE),
                                    EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ENTITY_INTERACTION_RANGE,
                                    new AttributeModifier(COTTON_LEAD_ENTITY_REACH_ID, 1.0,
                                            AttributeModifier.Operation.ADD_VALUE),
                                    EquipmentSlotGroup.MAINHAND)
                            .build())));

    /** 胆小鬼商店物品：镇静试剂。用自有命名空间，避免覆盖上游 assets/noellesroles。
     *  不能直接饮用，只能对食物拼盘 / 饮料托盘右键下药（见 {@link SedativePlacer}）；
     *  视觉上归入原版 food_and_drinks 标签页。 */
    public static final Item SEDATIVE = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath("fengliang", "sedative"),
            new SedativeItem(new Item.Properties().stacksTo(4)));

    /**
     * 扫帚：3D 模型的工具物品，归入原版 tools_and_utilities 标签页。
     *
     * <p>模型来自 {@code 扫帚.bbmodel}（Blockbench 自由模型，17 个立方体），由脚本导出成
     * 原版物品模型（{@code assets/fengliang/models/item/straw_broom.json}），几何按比例缩到
     * 1.8 格高、UV 从 128px 贴图折算到 0~16 空间。物品本身无自带逻辑，清洁工用它当清理工具
     * （耐久 5 次由 {@link CleanerProvider} 运行时给 MAX_DAMAGE 组件写入，所以必须 stacksTo(1)）。
     */
    public static final Item STRAW_BROOM = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath("fengliang", "straw_broom"),
            new Item(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(FOOD_TAB)
                .register(entries -> {
                    entries.accept(ICE_CREAM);
                    entries.accept(SEDATIVE);
                });
        ItemGroupEvents.modifyEntriesEvent(TOOLS_TAB)
                .register(entries -> entries.accept(STRAW_BROOM));
    }
}
