package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * 模组主入口：物品/实体/词条/网络与跨局生命周期收口。
 */
public final class FengLiangMod implements ModInitializer {

    public static final String MOD_ID = "fengliang";
    @Override
    public void onInitialize() {
        ModItems.register();
        MushroomItems.register();
        MushroomPlanting.register();
        FengLiangEntities.register();
        PlatterEffects.register();
        IceCreamTracker.register();
        AlcoholismModifier.register();
        AmnesiaModifier.register();
        FengLiangSounds.register();
        YuaiModifier.register();
        DeathChannelManager.register();
        FengLiangNetwork.register();
        BaseSpeedReset.register();
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            TrayRoundState.advanceRound();
            MushroomPlantTracker.clearAll();
        });
        OnGameStarted.EVENT.register(level -> {
            TrayRoundState.advanceRound();
            MushroomPlantTracker.clearAll();
        });
        OnGameEnd.EVENT.register((level, game) -> {
            TrayRoundState.advanceRound();
            cleanupMushroomPlants(level);
            MushroomPlantTracker.clearAll();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (MushroomConstants.isMushroomGrower(player)) {
                    MushroomPlantTracker.sync(player);
                }
            }
        });
    }

    private static void cleanupMushroomPlants(ServerLevel level) {
        List<Entity> doomed = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof GrowingMushroomEntity || entity instanceof SporeBombEntity) {
                doomed.add(entity);
            }
        }
        for (Entity entity : doomed) {
            entity.discard();
        }
    }

    static boolean canNunDropWreath(Player player) {
        Item wreath = NunProvider.wreathItem();
        if (wreath == Items.AIR) {
            return false;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.is(wreath)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && NunProvider.NUN_ID.equals(role.getIdentifier());
    }
}
