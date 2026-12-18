package com.fengliang;

import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.events.ModifierAssigned;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 词条：酗酒 / Alcoholism
 *
 * <p>完成 SRE 的 DRINK（喝酒/喝水）任务时：
 * <ul>
 *   <li>额外获得该任务金币收益的 20%</li>
 *   <li>获得缓慢 III，持续 3 秒 × 本局完成次数</li>
 * </ul>
 */
public final class AlcoholismModifier {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "alcoholism");

    public static final SREModifier ALCOHOLISM = HMLModifiers.registerModifier(new SREModifier(
            ID,
            0xFFFFFF,
            null,
            null,
            false,
            false))
            .setDefaultEnableChance(3000)
            .setDefaultMax(1)
            .setDefaultEnableNeededPlayerCount(6);

    /** 记录喝水任务开始前的金币，RETURN 时按实际收益补 20%。 */
    private static final Map<UUID, Integer> BALANCE_BEFORE = new ConcurrentHashMap<>();

    /** 每名玩家本局完成喝水任务的次数。 */
    private static final Map<UUID, Integer> DRINK_COUNTS = new ConcurrentHashMap<>();

    private AlcoholismModifier() {
    }

    public static void register() {
        ModifierAssigned.EVENT.register((player, modifier) -> {
            if (player != null && modifier == ALCOHOLISM) {
                DRINK_COUNTS.put(player.getUUID(), 0);
                BALANCE_BEFORE.remove(player.getUUID());
            }
        });
        OnGameStarted.EVENT.register(level -> clearAll());
        OnGameEnd.EVENT.register((level, game) -> clearAll());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            DRINK_COUNTS.remove(id);
            BALANCE_BEFORE.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearAll());
    }

    private static void clearAll() {
        DRINK_COUNTS.clear();
        BALANCE_BEFORE.clear();
    }

    public static void onDrinkTaskStart(ServerPlayer player) {
        if (!hasModifier(player)) {
            return;
        }
        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(player);
        if (shop != null) {
            BALANCE_BEFORE.put(player.getUUID(), shop.balance);
        }
    }

    public static void onDrinkTaskEnd(ServerPlayer player) {
        Integer before = BALANCE_BEFORE.remove(player.getUUID());
        if (before == null) {
            return;
        }

        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(player);
        if (shop != null) {
            int gain = shop.balance - before;
            if (gain > 0) {
                shop.award(Math.round(gain * 0.20F), LedgerCategory.MODIFIER_EFFECT);
            }
        }

        int count = DRINK_COUNTS.merge(player.getUUID(), 1, Integer::sum);
        player.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SLOWDOWN,
                20 * 3 * count,
                2, // 缓慢 III
                false,
                false,
                true));
    }

    private static boolean hasModifier(ServerPlayer player) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(player.level());
        return modifiers != null && modifiers.isModifier(player, ALCOHOLISM);
    }
}
