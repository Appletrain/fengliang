package com.fengliang;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** 角色冷却规则、镇静剂与客户端武器判定共用同一个物品标签。 */
public final class CowardGunCooldown {
    static final TagKey<Item> ALL_GUNS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "all_guns"));

    private CowardGunCooldown() {}

    public static boolean isGunStack(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ALL_GUNS);
    }

    static boolean sedativeActive(ServerPlayer shooter) {
        var sedative = FengLiangComponents.SEDATIVE.getNullable(shooter);
        return sedative != null && sedative.isActive() && !CowardProvider.isActive(shooter);
    }
}
