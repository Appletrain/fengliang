package com.fengliang;

import io.wifi.starrailexpress.cca.SREPlayerTaskComponent.Task;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.events.ModifierAssigned;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 词条：健忘症 / Amnesia
 *
 * <p>任务存在 90 秒后强制轮换为另一个任务；轮换后的任务不会与刚被换下的任务相同
 * （若当前池中仅剩该任务，则保留原池以避免空任务）。
 */
public final class AmnesiaModifier {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "amnesia");

    public static final SREModifier AMNESIA = HMLModifiers.registerModifier(new SREModifier(
            ID,
            0xFF9E9E9E, // 灰色
            null,
            null,
            false,
            false))
            .setDefaultEnableChance(3000) // 30%
            .setDefaultMax(1)
            .setDefaultEnableNeededPlayerCount(6);

    /** 当前正在轮换的玩家 -> 刚被换下的任务类型。 */
    private static final Map<UUID, Task> FORBIDDEN = new ConcurrentHashMap<>();

    private AmnesiaModifier() {
    }

    public static void register() {
        ModifierAssigned.EVENT.register((player, modifier) -> {
            if (player != null && modifier == AMNESIA) {
                FORBIDDEN.remove(player.getUUID());
            }
        });
        OnGameStarted.EVENT.register(level -> FORBIDDEN.clear());
        OnGameEnd.EVENT.register((level, game) -> FORBIDDEN.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                FORBIDDEN.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> FORBIDDEN.clear());
    }

    public static boolean hasModifier(ServerPlayer player) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(player.level());
        return modifiers != null && modifiers.isModifier(player, AMNESIA);
    }

    public static void beginRotation(ServerPlayer player, Task oldTask) {
        if (oldTask != null) {
            FORBIDDEN.put(player.getUUID(), oldTask);
        }
    }

    public static Task forbidden(UUID playerId) {
        return FORBIDDEN.get(playerId);
    }

    public static void endRotation(UUID playerId) {
        FORBIDDEN.remove(playerId);
    }
}
