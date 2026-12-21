package com.fengliang;

import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 每次吃冰淇淋时额外触发的“小事件”，三种结果只会发生一种。
 */
public final class IceCreamBonus {

    private IceCreamBonus() {
    }

    public static void roll(ServerPlayer player) {
        int roll = player.getRandom().nextInt(100);

        if (roll < 50) {
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(player);
            if (shop != null) {
                shop.award(15, LedgerCategory.MODIFIER_EFFECT);
            }
            player.displayClientMessage(
                    Component.translatable("message.fengliang.ice_cream.bonus_coins"), false);
        } else if (roll < 70) {
            // SRE 心情是 0..1，UI 的“15 点”= 0.15。
            SREPlayerMoodComponent mood = SREPlayerMoodComponent.KEY.getNullable(player);
            if (mood != null) {
                mood.addMood(0.15F);
            }
            player.displayClientMessage(
                    Component.translatable("message.fengliang.ice_cream.bonus_mood"), false);
        } else {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.ice_cream.bonus_lucky"), false);
        }
    }
}
