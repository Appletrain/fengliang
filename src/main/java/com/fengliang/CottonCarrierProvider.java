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
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 棉花搬运工（平民阵营）。
 *
 * <p>被动：每次实际受到伤害获得速度 I 持续 10 秒；若已有速度则提升一级，最高速度 V，
 * 每次获得都刷新 10 秒持续时间。吃下熟鸡肉或西瓜片走同一套叠加规则。
 * 持续蹲下每 5 秒获得 1 个棉花（原版白色染料），中途站起 / 松开潜行会重置计时。
 * 手持棉花对其他玩家右键，消耗 1 个棉花并让对方获得 1 金币。
 *
 * <p>蹲下计时按 {@code ServerTickEvents.END_SERVER_TICK} 每 20 tick 检查一次，不每 tick 遍历；
 * 只在本职业、局内存活的非创造 / 非旁观玩家身上生效。
 */
public final class CottonCarrierProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "cotton_carrier");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "cotton_carrier");

    /** 速度效果持续时间：10 秒。 */
    private static final int SPEED_TICKS = 10 * 20;
    /** 速度上限：速度 V（amplifier 4）。 */
    private static final int MAX_SPEED_LEVEL = 5;
    /** 蹲下产棉花所需累计时间：5 秒。 */
    private static final int CROUCH_REQUIRED_TICKS = 5 * 20;
    /** 蹲下检查间隔：每 20 tick（1 秒）一次，避免每 tick 遍历全服。 */
    private static final int CHECK_INTERVAL_TICKS = 20;

    private static SRERole carrierRole;

    /** 玩家 UUID -> 已连续蹲下的 tick 数；松开或失去资格时移除。 */
    private static final Map<UUID, Integer> CROUCH_TICKS = new ConcurrentHashMap<>();

    private CottonCarrierProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFFFFFFF) // 棉花白
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.cotton_carrier")
                        .descriptionKey("role.fengliang.cotton_carrier.description")
                        .simpleDescriptionKey("role.fengliang.cotton_carrier.simple")
                        .objectivesKey("role.fengliang.cotton_carrier.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().innocent().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000) // 80%，与其他自定义平民角色一致
                        // 不设人数门槛，与其余附属包角色保持一致。
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                // 用户确认：商店新增「非常美味的炸鸡（熟鸡肉）」「瓦特灭冷（西瓜片）」各 100 金币。
                // 该角色原本没有 economy，平民 fallback 为空列表，因此这里是完整商店（不覆盖任何既有条目）。
                .economy(RoleEconomyProfile.builder()
                        .live(CottonCarrierProvider::shopEntries)
                        .build())
                .book(RoleBookContent.of(RoleBookPage.of(
                        Component.translatable("book.fengliang.cotton_carrier.title"),
                        Component.translatable("book.fengliang.cotton_carrier.body"))))
                .maxSprintTime(200)
                .build();

        carrierRole = RoleRuntimeFix.track(registrar.add(definition));

        ServerLivingEntityEvents.AFTER_DAMAGE.register(CottonCarrierProvider::onDamage);
        UseEntityCallback.EVENT.register(CottonCarrierProvider::onUseEntity);
        ServerTickEvents.END_SERVER_TICK.register(CottonCarrierProvider::onServerTick);
        OnGameStarted.EVENT.register(level -> CROUCH_TICKS.clear());
        OnGameEnd.EVENT.register((level, game) -> CROUCH_TICKS.clear());
    }

    /**
     * 棉花搬运工的商店：两样食物，各 100 金币、每次 1 个。
     *
     * <p>用 {@code live} 供应，避免物品注册顺序问题（与胆小鬼镇静试剂一致）。
     * 两者吃的都是原版熟鸡肉 / 西瓜片，因此吃下后照旧走本角色的「叠速度」被动：
     * 速度 I → II → III → IV → V，最高 V 级、每次刷新 10 秒。
     */
    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(new ShopEntry(
                named(new ItemStack(Items.COOKED_CHICKEN), "item.fengliang.shop.fried_chicken"),
                100, ShopEntry.Type.TOOL));
        entries.add(new ShopEntry(
                named(new ItemStack(Items.MELON_SLICE), "item.fengliang.shop.watermelon"),
                100, ShopEntry.Type.TOOL));
        return entries;
    }

    /** 给商店展示用的物品叠自定义显示名（物品本身不变，仍是熟鸡肉 / 西瓜片）。 */
    private static ItemStack named(ItemStack stack, String translationKey) {
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable(translationKey));
        return stack;
    }

    /** 由 {@code PlayerEatMixin} 在玩家真正吃下食物时调用。 */
    public static void onEat(ServerPlayer player) {
        if (isActive(player)) {
            grantSpeed(player);
        }
    }

    private static void onDamage(LivingEntity entity, DamageSource source, float baseDamage,
            float damage, boolean blocked) {
        // blocked / 0 伤害（无敌帧、被格挡）不算一次受伤。
        if (blocked || damage <= 0.0F) {
            return;
        }
        if (entity instanceof ServerPlayer player && isActive(player)) {
            grantSpeed(player);
        }
    }

    private static void onServerTick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if (!isActive(player) || !player.isShiftKeyDown()) {
                CROUCH_TICKS.remove(id); // 松开潜行即重置
                continue;
            }
            int ticks = CROUCH_TICKS.merge(id, CHECK_INTERVAL_TICKS, Integer::sum);
            if (ticks < CROUCH_REQUIRED_TICKS) {
                continue;
            }
            CROUCH_TICKS.remove(id);
            ItemStack cotton = new ItemStack(Items.WHITE_DYE);
            if (!player.getInventory().add(cotton)) {
                player.drop(cotton, false); // 背包满时掉在脚边，不凭空消失
            }
        }
    }

    private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand,
            Entity entity, EntityHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer actor)
                || !(entity instanceof ServerPlayer target)
                || actor == target) {
            return InteractionResult.PASS;
        }
        if (!isActive(actor) || !GameUtils.isPlayerAliveAndSurvival(target)) {
            return InteractionResult.PASS;
        }
        ItemStack held = actor.getItemInHand(hand);
        if (!held.is(Items.WHITE_DYE)) {
            return InteractionResult.PASS;
        }

        held.shrink(1); // 一个棉花换一次 1 金币
        SREPlayerShopComponent.KEY.get(target).addToBalance(1);
        return InteractionResult.SUCCESS;
    }

    /** 当前速度等级 +1，上限速度 V；每次都刷新 10 秒持续时间。 */
    private static void grantSpeed(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(MobEffects.MOVEMENT_SPEED);
        int currentLevel = current == null ? 0 : current.getAmplifier() + 1;
        int level = Math.min(currentLevel + 1, MAX_SPEED_LEVEL);
        player.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SPEED, SPEED_TICKS, level - 1, false, true, true));
    }

    private static boolean isActive(ServerPlayer player) {
        if (carrierRole == null || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRole(player, carrierRole);
    }
}
