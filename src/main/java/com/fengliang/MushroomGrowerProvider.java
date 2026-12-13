package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RoleInventoryProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.definition.RoleVisibilityProfile;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.DynamicShopComponent;
import io.wifi.starrailexpress.util.SREItemUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 养菇人（{@code noellesroles:mushroom_grower}）。
 */
public final class MushroomGrowerProvider {

    public static final RoleKey KEY = RoleKey.of(MushroomConstants.NS, "mushroom_grower");

    private MushroomGrowerProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF6B8E5A) // 菌绿：与杀手血红、中立浅粉区分
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.mushroom_grower")
                        .descriptionKey("role.fengliang.mushroom_grower.description")
                        .simpleDescriptionKey("role.fengliang.mushroom_grower.simple")
                        .objectivesKey("role.fengliang.mushroom_grower.objectives")
                        .build())
                .faction(RoleFactionProfile.builder()
                        .neutral()
                        .neutralForKiller()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(6000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .visibility(RoleVisibilityProfile.builder()
                        .canUseInstinct()
                        .instinctNightVision()
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                .inventory(RoleInventoryProfile.builder()
                        .item(new ItemStack(MushroomItems.SPORE))
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(MushroomGrowerProvider::shopEntries)
                        .build())
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));
    }

    /**
     * 商店五项：孢子 100（首次之后 75）、见手青 25、孢子菇 50、未知蘑菇 50、毒蘑菇 250。
     */
    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(sporeEntry());
        entries.add(new ShopEntry(new ItemStack(MushroomItems.BLUE_BOLETE),
                MushroomConstants.PRICE_BLUE_BOLETE, ShopEntry.Type.POISON));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.SPORE_BOMB),
                MushroomConstants.PRICE_SPORE_BOMB, ShopEntry.Type.POISON));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.UNKNOWN_MUSHROOM),
                MushroomConstants.PRICE_UNKNOWN, ShopEntry.Type.POISON));
        entries.add(new ShopEntry(new ItemStack(MushroomItems.POISON_MUSHROOM),
                MushroomConstants.PRICE_POISON, ShopEntry.Type.POISON));
        return entries;
    }

    /**
     * 蘑菇孢子：首购 100，之后 75。
     *
     * <p>用上游 {@link DynamicShopComponent} 的按玩家折扣实现（与更好的 Dream「第二次半价」同一套机制）：
     * 第一次买成功时打 25% 折扣 → 100 × 0.75 = 75，之后一直 75；折扣每局随组件重置。
     */
    private static ShopEntry sporeEntry() {
        return new ShopEntry(new ItemStack(MushroomItems.SPORE),
                MushroomConstants.PRICE_SPORE, ShopEntry.Type.TOOL) {
            @Override
            public boolean onBuy(@NotNull Player player) {
                if (!SREItemUtils.insertStackInFreeSlot(player, this.stack().copy())) {
                    return false;
                }
                DynamicShopComponent shop = DynamicShopComponent.KEY.get(player);
                if (shop != null) {
                    ResourceLocation sporeId = BuiltInRegistries.ITEM.getKey(MushroomItems.SPORE);
                    if (shop.getPurchaseCount(sporeId) == 0) {
                        shop.setPercentDiscount(sporeId, MushroomConstants.SPORE_DISCOUNT_PERCENT);
                    }
                    shop.recordPurchase(sporeId);
                }
                return true;
            }
        };
    }
}
