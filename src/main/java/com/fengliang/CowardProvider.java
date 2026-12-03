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
import io.wifi.starrailexpress.util.ShopEntry;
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
 *
 * <p>逐 tick 的 san 动态倍率由 {@code MoodDrainMixin} 挂到
 * {@code ModEffects.getMoodDrainMultiplier(LivingEntity)}（方案 ① + 边界 a：
 * 叠乘后 clamp 到 [0.5, 2.0]）。抖动参考「更好的 Dream」的 TREMBLE + 心跳脉冲，
 * 客户端 FOV / 相机抖动见 {@code com.fengliang.client.CowardClientEffects}。
 *
 * <p>用户确认：左轮只能捡、商店不卖左轮，只卖镇静试剂；所有枪的冷却为正常值 ×0.5。
 */
public final class CowardProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "coward");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "coward");

    private static SRERole cowardRole;

    /** 玩家 UUID -> 镇静试剂下次可购买的时间戳（毫秒）。跨对局时清空。 */
    private static final Map<UUID, Long> SEDATIVE_PURCHASE_UNTIL = new ConcurrentHashMap<>();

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
                        // 左轮只能靠捡（警长掉落的左轮），商店里不卖。
                        .canPickUpRevolver()
                        .occupiedRoleCount(1)
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(CowardProvider::shopEntries)
                        .build())
                // 用户 2026-11-18 确认：照乘务员的界面做成「简介 / 详细介绍 / 故事 / 联动」
                // 四页，商店与初始物品两页由 RoleIntroduceScreenShopTabsMixin 补回上游原生页签。
                // habitrain_core 的 RoleIntroduceScreenMixin 遇到非空 book 会 tabs.clear()，
                // 所以原生页签全部由这里接管，正文直接复用 presentation 里的两个键，避免两处维护。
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

        cowardRole = RoleRuntimeFix.track(registrar.add(definition));

        OnGameStarted.EVENT.register(level -> clearPurchaseCooldowns());
        OnGameEnd.EVENT.register((level, game) -> clearPurchaseCooldowns());
    }

    /** 参考源码把左轮商店条目注释掉了：胆小鬼只能捡别人的左轮。 */
    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        // 用户 2026-11-14 确认：售价 150 金币；每次购买成功后个人冷却 240 秒。
        // 冷却期间条目仍显示（上游 setFailedMessage(null) 早于 canBuy，canBuy=false 不会自动提示），
        // 因此这里自己发一条 actionbar 告诉玩家还剩多少秒。
        entries.add(new ShopEntry(new ItemStack(ModItems.SEDATIVE),
                CowardConstants.SEDATIVE_PRICE, ShopEntry.Type.POISON) {
            @Override
            public boolean canBuy(Player player) {
                if (!super.canBuy(player)) {
                    return false;
                }
                long remainMillis = remainingPurchaseCooldown(player);
                if (remainMillis > 0L) {
                    player.displayClientMessage(Component.translatable(
                            "message.fengliang.coward.sedative_cooldown",
                            (remainMillis + 999L) / 1000L), true);
                    return false;
                }
                return true;
            }

            @Override
            public boolean onBuy(Player player) {
                boolean bought = super.onBuy(player);
                if (bought) {
                    SEDATIVE_PURCHASE_UNTIL.put(player.getUUID(),
                            System.currentTimeMillis()
                                    + CowardConstants.SEDATIVE_PURCHASE_COOLDOWN_MILLIS);
                }
                return bought;
            }
        });
        return entries;
    }

    /** 距下次可购买镇静试剂还剩多少毫秒；返回 0 表示现在就能买。 */
    private static long remainingPurchaseCooldown(Player player) {
        Long until = SEDATIVE_PURCHASE_UNTIL.get(player.getUUID());
        return until == null ? 0L : Math.max(0L, until - System.currentTimeMillis());
    }

    /** 对局开始 / 结束时清空购买冷却，避免跨局残留。 */
    public static void clearPurchaseCooldowns() {
        SEDATIVE_PURCHASE_UNTIL.clear();
    }

    public static boolean isActive(Player player) {
        if (player == null || cowardRole == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRole(player, cowardRole);
    }

    public static boolean isAssigned(SRERole role) {
        return cowardRole != null && cowardRole == role;
    }

    public static void onRoleAssigned(Player player) {
        resetPlayer(player);
    }

    public static void resetPlayer(Player player) {
        FengLiangComponents.COWARD.get(player).reset();
        FengLiangComponents.SEDATIVE.get(player).reset();
    }
}
