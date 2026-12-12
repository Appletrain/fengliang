package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.definition.RoleVisibilityProfile;
import com.habitrain.core.api.role.v2.skill.RoleSkillSpec;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.DynamicShopComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.cca.SREWorldBlackoutComponent;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.SREItemUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.agmas.harpymodloader.events.ModdedRoleRemoved;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.role.ModRoles;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * 更好的 Dream：完整复制 Dream 的角色机制，并增加钻石剑、重锤、风弹商店。
 *
 * <p>技能拆成两个：Y 键（核心已有的“切换技能”键）在【制酒】与【切换】之间循环选中，
 * G 键（技能键）释放当前选中的技能。
 */
public final class BetterDreamProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "better_dream");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "better_dream");

    private static final ResourceLocation BREW_SKILL_ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "better_dream_brew");
    private static final ResourceLocation SWAP_SKILL_ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "better_dream_swap");
    private static final int BREW_COOLDOWN_SECONDS = 90;
    private static final int DREAM_BLACKOUT_RADIUS = 30;

    private static SRERole betterDreamRole;

    private BetterDreamProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleSkill.Definition brew = RoleSkill.skill(
                        BREW_SKILL_ID,
                        "skill.fengliang.better_dream.brew",
                        BetterDreamProvider::castBrew)
                .cooldownSeconds(BREW_COOLDOWN_SECONDS)
                .showOnHud(true)
                .announceToSelf(false)
                .build();

        // 切换：原版左右手互换，任何物品都能换到副手，无冷却。
        RoleSkill.Definition swap = RoleSkill.skill(
                        SWAP_SKILL_ID,
                        "skill.fengliang.better_dream.swap",
                        BetterDreamProvider::castSwap)
                .cooldownTicks(0)
                .showOnHud(true)
                .announceToSelf(false)
                .build();

        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(new Color(0, 168, 107).getRGB())
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.better_dream")
                        .descriptionKey("role.fengliang.better_dream.description")
                        .simpleDescriptionKey("role.fengliang.better_dream.simple")
                        .objectivesKey("role.fengliang.better_dream.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().killer().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(ModRoles.DREAM.defaultMaxCount)
                        .enableChance(ModRoles.DREAM.defaultEnableChance)
                        .needPlayerCount(ModRoles.DREAM.defaultEnableNeedPlayerCount)
                        .maxPlayerCount(ModRoles.DREAM.defaultEnableMaxPlayerCount)
                        .build())
                .compatibility(dreamCompatibility())
                .visibility(RoleVisibilityProfile.builder()
                        .canUseInstinct()
                        .instinctNightVision()
                        .canSeeTeammateKiller()
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(BetterDreamProvider::shopEntries)
                        .build())
                .skills(RoleSkillSpec.of(brew), RoleSkillSpec.of(swap))
                .roleFactory(BetterDreamProvider::createRole)
                .maxSprintTime(Integer.MAX_VALUE)
                .canSeeTime(true)
                .build();

        betterDreamRole = RoleRuntimeFix.track(registrar.add(definition));
        if (betterDreamRole != null) {
            betterDreamRole
                    .setCanUseSpVanillaWeapon(true)
                    .setCanBeRandomedByOtherRoles(false)
                    .setCanSeeTeammateKillerRole(true)
                    .setCanUseInstinctAndNightVision(true)
                    .setCanSeeCoin(true)
                    .setCanUseKiller(true);
        }

        // 对齐 DreamPlayerComponent 静态块中的 ModdedRoleRemoved 退职清理，防止切职业后残留狂暴触及距离或木船。
        ModdedRoleRemoved.EVENT.register((removedPlayer, oldRole) -> {
            if (removedPlayer instanceof ServerPlayer sp
                    && !sp.level().isClientSide()
                    && oldRole != null
                    && ID.equals(oldRole.identifier())) {
                DreamPlayerComponent comp = DreamPlayerComponent.KEY.getNullable(sp);
                if (comp != null) {
                    comp.clear();
                }
            }
        });
    }

    private static SRERole createRole(RoleDefinition definition) {
        return new NormalRole(ID, new Color(0, 168, 107).getRGB(),
                false, true, MoodType.FAKE, Integer.MAX_VALUE, true) {
            @Override
            public boolean onPsychoGiveItem(Player player, SREPlayerPsychoComponent psychoComponent) {
                // 巨幕面具走 Psycho 逻辑，但不把球棒/面具塞进手里。
                return true;
            }

            @Override
            public Item getPsychoItem() {
                return ModItems.DREAM_MASK;
            }

            @Override
            public Component getName() {
                return Component.translatable("role.fengliang.better_dream");
            }

            @Override
            public Component getDescription() {
                return Component.translatable("role.fengliang.better_dream.description");
            }

            @Override
            public Component getGoal() {
                return Component.translatable("role.fengliang.better_dream.objectives");
            }

            @Override
            public List<ShopEntry> getShopEntries() {
                return shopEntries();
            }

            @Override
            public boolean hasSimpleDescription() {
                return true;
            }

            @Override
            public Component getSimpleDescription() {
                return Component.translatable("role.fengliang.better_dream.simple");
            }
        };
    }

    public static boolean isBetterDream(Player player) {
        if (player == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && ID.equals(role.getIdentifier());
    }

    private static boolean castBrew(RoleSkill.RoleSkillContext context) {
        if (context.phase() != RoleSkill.Phase.PRESS) {
            return false;
        }
        ServerPlayer player = context.player();
        if (player.isSpectator()
                || !GameUtils.isPlayerAliveAndSurvival(player)
                || player.hasEffect(ModEffects.USED_BANED)) {
            return false;
        }
        return brewWine(player);
    }

    private static boolean castSwap(RoleSkill.RoleSkillContext context) {
        if (context.phase() != RoleSkill.Phase.PRESS) {
            return false;
        }
        ServerPlayer player = context.player();
        if (player.isSpectator()
                || !GameUtils.isPlayerAliveAndSurvival(player)
                || player.hasEffect(ModEffects.INVENTORY_BANED)
                || player.hasEffect(ModEffects.USED_BANED)) {
            return false;
        }
        swapHands(player);
        return true;
    }

    private static void swapHands(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack offhand = player.getOffhandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, offhand);
        player.setItemInHand(InteractionHand.OFF_HAND, main);
        player.stopUsingItem();
        player.containerMenu.broadcastChanges();
    }

    private static boolean brewWine(ServerPlayer player) {
        if (SREItemUtils.hasItem(player, ModItems.DREAM_WINE)) {
            player.displayClientMessage(Component
                    .translatable("message.noellesroles.dream.brew_already_has")
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
            return false;
        }
        if (!SREItemUtils.insertStackInFreeSlot(player, ModItems.DREAM_WINE.getDefaultInstance())) {
            player.displayClientMessage(Component
                    .translatable("message.noellesroles.dream.brew_no_space")
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
            return false;
        }
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component
                .translatable("message.noellesroles.dream.brew_done")
                .withStyle(net.minecraft.ChatFormatting.GREEN), true);
        return true;
    }

    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(discounted(new ItemStack(ModItems.DREAM_AXE), 135,
                ModItems.DREAM_AXE, ShopEntry.Type.WEAPON));
        entries.add(new ShopEntry(new ItemStack(ModItems.DREAM_MASK), 350, ShopEntry.Type.WEAPON) {
            @Override
            public boolean onBuy(@NotNull Player player) {
                if (!(player instanceof ServerPlayer sp)) {
                    return false;
                }
                if (!DreamPlayerComponent.activateMaskBerserk(sp)) {
                    return false;
                }
                BetterDreamGearTracker.ensureMaceWindBurst(sp);
                return true;
            }
        });
        entries.add(new ShopEntry(new ItemStack(ModItems.DREAM_PICKAXE), 90, ShopEntry.Type.TOOL));
        entries.add(new ShopEntry(new ItemStack(ModItems.DREAM_BOAT), 100, ShopEntry.Type.TOOL));
        entries.add(blackoutEntry());
        entries.add(discounted(new ItemStack(ModItems.DREAM_DIAMOND_SWORD), 150,
                ModItems.DREAM_DIAMOND_SWORD, ShopEntry.Type.WEAPON));
        entries.add(discounted(new ItemStack(ModItems.DREAM_MACE), 180,
                ModItems.DREAM_MACE, ShopEntry.Type.WEAPON));
        entries.add(new ShopEntry(new ItemStack(Items.WIND_CHARGE), 20, ShopEntry.Type.TOOL));
        return entries;
    }

    private static ShopEntry discounted(ItemStack display, int price, Item item, ShopEntry.Type type) {
        return new ShopEntry(display, price, type) {
            @Override
            public boolean onBuy(@NotNull Player player) {
                ItemStack granted = this.stack().copy();
                if (item == ModItems.DREAM_MACE
                        && player instanceof ServerPlayer sp
                        && isBetterDream(sp)
                        && DreamPlayerComponent.isBerserk(sp)) {
                    BetterDreamGearTracker.applyWindBurst(sp, granted);
                }
                if (!SREItemUtils.insertStackInFreeSlot(player, granted)) {
                    return false;
                }
                DynamicShopComponent shop = DynamicShopComponent.KEY.get(player);
                if (shop != null) {
                    ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
                    if (shop.getPurchaseCount(itemId) == 0) {
                        shop.setPercentDiscount(itemId, 50);
                    }
                    shop.recordPurchase(itemId);
                }
                return true;
            }
        };
    }

    private static ShopEntry blackoutEntry() {
        return new ShopEntry(new ItemStack(ModItems.DREAM_BLACKOUT), 150, ShopEntry.Type.TOOL) {
            @Override
            public boolean onBuy(@NotNull Player player) {
                if (player.getCooldowns().isOnCooldown(ModItems.DREAM_BLACKOUT)) {
                    return false;
                }
                SREWorldBlackoutComponent blackout =
                        SREWorldBlackoutComponent.KEY.get(player.level());
                if (blackout == null || blackout.isBlackoutActive()) {
                    return false;
                }
                blackout.triggerBlackout(player.blockPosition(),
                        DREAM_BLACKOUT_RADIUS, true,
                        SREWorldBlackoutComponent.getMaxDuration(player.level()));
                player.getCooldowns().addCooldown(ModItems.DREAM_BLACKOUT,
                        Math.max(60 * 20, GameConstants.getBlackoutCooldownGlobal()));
                return true;
            }
        };
    }

    /**
     * 「更好的 Dream」的兼容性档案。
     *
     * <p>{@code sparseSlotKey} 是 habitrain_core 2.1.2 新增的 API；编译基线是 2.0.25 时
     * 通过 {@link CoreCompat} 反射调用，旧版核心缺该方法会自动跳过（不占 Dream 槽位的语义退化为默认）。
     */
    private static RoleCompatibilityProfile dreamCompatibility() {
        Object builder = CoreCompat.sparseSlotKey(
                RoleCompatibilityProfile.builder(), DreamPlayerComponent.KEY);
        builder = CoreCompat.canBeRandomed(builder, false);
        RoleCompatibilityProfile.Builder typed =
                builder instanceof RoleCompatibilityProfile.Builder compatible
                        ? compatible
                        // 上游若换了 builder 实现，退回最小可用的档案，别在注册期抛 ClassCastException 崩服。
                        : RoleCompatibilityProfile.builder();
        return typed
                .canSeeCoin()
                .occupiedRoleCount(ModRoles.DREAM.getOccupiedRoleCount())
                .build();
    }
}
