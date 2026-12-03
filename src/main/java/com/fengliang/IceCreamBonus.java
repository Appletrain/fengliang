package com.fengliang;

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
            SREPlayerShopComponent.KEY.get(player).addToBalance(15);
            player.displayClientMessage(Component.literal("你获得了15金币！"), false);
        } else if (roll < 70) {
            // SRE 心情是 0..1，UI 的“15 点”= 0.15。
            SREPlayerMoodComponent.KEY.get(player).addMood(0.15F);
            player.displayClientMessage(Component.literal("你心情不错"), false);
        } else {
            player.displayClientMessage(Component.literal("你感觉变得幸运了"), false);
        }
    }
}
