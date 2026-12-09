package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 胆小鬼（{@code noellesroles:coward}，平民阵营）。
 */
public final class CowardProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "coward");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "coward");

    /** 玩家 UUID -> 镇静试剂下次可购买的服务端 gameTime tick。 */
    private static final Map<UUID, Long> SEDATIVE_PURCHASE_UNTIL_TICK = new ConcurrentHashMap<>();

    private CowardProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFD0E88C)
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.coward")
                        .descriptionKey("role.fengliang.coward.description")
                        .simpleDescriptionKey("role.fengliang.coward.simple")
                        .objectivesKey("role.fengliang.coward.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().innocent().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .canPickUpRevolver()
                        .occupiedRoleCount(1)
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(CowardProvider::shopEntries)
                        .build())
                .book(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.coward.intro.title"),
                                Component.translatable("role.fengliang.coward.simple")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.coward.detail.title"),
                                Component.translatable("role.fengliang.coward.description")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.coward.story.title"),
                                Component.translatable("book.fengliang.coward.story.body")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.coward.collab.title"),
                                Component.translatable("book.fengliang.coward.collab.body"))))
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        OnGameStarted.EVENT.register(level -> clearPurchaseCooldowns());
        OnGameEnd.EVENT.register((level, game) -> clearPurchaseCooldowns());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (handler.player != null) {
                SEDATIVE_PURCHASE_UNTIL_TICK.remove(handler.player.getUUID());
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            clearPurchaseCooldowns();
            CowardWeaponIndex.clearCache();
        });
    }

    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(new ShopEntry(new ItemStack(ModItems.SEDATIVE),
                CowardConstants.SEDATIVE_PRICE, ShopEntry.Type.POISON) {
            @Override
            public boolean canBuy(Player player) {
                if (!super.canBuy(player)) {
                    return false;
                }
                long remainTicks = remainingPurchaseCooldownTicks(player);
                if (remainTicks > 0L) {
                    // 使用 setFailedMessage 避免同 tick 被上游 purchase_failed 覆盖。
                    this.setFailedMessage(Component.translatable(
                            "message.fengliang.coward.sedative_cooldown",
                            (remainTicks + 19L) / 20L));
                    return false;
                }
                return true;
            }

            @Override
            public boolean onBuy(Player player) {
                boolean bought = super.onBuy(player);
                if (bought && player != null && player.level() != null) {
                    SEDATIVE_PURCHASE_UNTIL_TICK.put(player.getUUID(),
                            player.level().getGameTime() + CowardConstants.SEDATIVE_PURCHASE_COOLDOWN_TICKS);
                }
                return bought;
            }
        });
        return entries;
    }

    private static long remainingPurchaseCooldownTicks(Player player) {
        if (player == null || player.level() == null) {
            return 0L;
        }
        Long until = SEDATIVE_PURCHASE_UNTIL_TICK.get(player.getUUID());
        if (until == null) {
            return 0L;
        }
        long now = player.level().getGameTime();
        if (now >= until) {
            SEDATIVE_PURCHASE_UNTIL_TICK.remove(player.getUUID(), until);
            return 0L;
        }
        return until - now;
    }

    public static void clearPurchaseCooldowns() {
        SEDATIVE_PURCHASE_UNTIL_TICK.clear();
    }

    /** 仅在对局运行中、玩家存活（非旁观/创造）且角色为胆小鬼时生效。 */
    public static boolean isActive(Player player) {
        if (player == null || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRunning() && isAssigned(game.getRole(player));
    }

    public static boolean isAssigned(SRERole role) {
        return role != null && ID.equals(role.identifier());
    }

    public static void onRoleAssigned(Player player) {
        resetPlayer(player);
    }

    public static void resetPlayer(Player player) {
        FengLiangComponents.COWARD.get(player).reset();
        FengLiangComponents.SEDATIVE.get(player).reset();
    }
}
