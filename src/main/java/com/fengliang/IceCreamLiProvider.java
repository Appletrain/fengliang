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
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 冰淇莉（ice_cream_li）—— 平民阵营角色。
 *
 * <p>商店以 175 金币出售冰淇淋；购买时以买家为圆心，
 * 直径 8 格（半径 4）内所有存活玩家各获得 1 个冰淇淋。
 * 任何玩家吃下冰淇淋后都会随机获得 1 个药水效果并触发一次小事件。
 */
public final class IceCreamLiProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "ice_cream_li");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "ice_cream_li");

    private static final double GIVE_RADIUS_SQR = 4.0D * 4.0D;

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFFFB6C1) // 冰淇淋粉
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.ice_cream_li")
                        .descriptionKey("role.fengliang.ice_cream_li.description")
                        .simpleDescriptionKey("role.fengliang.ice_cream_li.simple")
                        .objectivesKey("role.fengliang.ice_cream_li.objectives")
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
                        .occupiedRoleCount(1)
                        .build())
                .book(RoleBookContent.of(RoleBookPage.of(
                        Component.translatable("book.fengliang.ice_cream_li.title"),
                        Component.translatable("book.fengliang.ice_cream_li.body"))))
                .maxSprintTime(200)
                .economy(RoleEconomyProfile.builder()
                        .live(() -> List.of(new IceCreamShopEntry(
                                new ItemStack(ModItems.ICE_CREAM),
                                175,
                                ShopEntry.Type.TOOL)))
                        .build())
                .build();

        RoleRuntimeFix.track(registrar.add(definition));
    }

    /**
     * 购买冰淇淋时不走默认“给买家一个”的逻辑，而是给周围所有存活玩家各一个。
     */
    private static final class IceCreamShopEntry extends ShopEntry {

        private IceCreamShopEntry(ItemStack stack, int price, Type type) {
            super(stack, price, type);
        }

        @Override
        public boolean onBuy(Player buyer) {
            if (!(buyer instanceof ServerPlayer serverBuyer)
                    || !serverBuyer.isAlive()
                    || !GameUtils.isPlayerAliveAndSurvivalIgnoreShitSplit(serverBuyer)) {
                return false;
            }
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(serverBuyer.level());
            if (game == null || !game.isRunning()) {
                return false;
            }

            ItemStack base = new ItemStack(ModItems.ICE_CREAM);
            for (ServerPlayer target : serverBuyer.serverLevel().players()) {
                if (!target.isAlive() || !GameUtils.isPlayerAliveAndSurvivalIgnoreShitSplit(target)) {
                    continue;
                }
                if (target.distanceToSqr(serverBuyer) > GIVE_RADIUS_SQR) {
                    continue;
                }

                ItemStack give = base.copy();
                if (!target.addItem(give)) {
                    target.drop(give, false);
                } else {
                    target.inventoryMenu.broadcastChanges();
                }
            }
            return true;
        }
    }
}
