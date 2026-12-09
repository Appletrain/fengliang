package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleHookContext;
import com.habitrain.core.api.role.v2.behavior.RoleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleScope;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import io.wifi.starrailexpress.SRE;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.EntityHitResult;
import org.agmas.noellesroles.game.roles.killer.dream.DreamHealthComponent;
import org.agmas.noellesroles.init.ModEffects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 棉花搬运工（平民阵营）。
 *
 * <p>被动：每次实际受到伤害或吃下熟鸡肉/西瓜片获得速度 +1 级（最高 V 级），刷新 10 秒。
 * 连续蹲下满 5 秒（每 tick 校验连续潜行，松开 1 tick 即重置）获得 1 个棉花（白色染料）；
 * 手持棉花对其他存活玩家右键交付，令对方 +3 金币。
 *
 * <p>2026-12-09 用户口径新增：
 * <ul>
 *   <li>商店两件商品统一 <b>88</b> 金币；</li>
 *   <li>每受一次原版伤害，扣 <b>1 点虚拟血量</b>（完整沿用上游 {@link DreamHealthComponent}：
 *       上限、脱战回复节奏与归零致死都与 Dream 一致）并在脚下掉 1 份棉花；</li>
 *   <li>死亡时在死亡地点生成 <b>10 份棉花</b>。</li>
 * </ul>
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
    /** 连续蹲下产棉花所需时间：5 秒（100 tick）。 */
    private static final int CROUCH_REQUIRED_TICKS = 5 * 20;
    /** 兜底扫描间隔（捕获管理员指令直接赋职业的情况）。 */
    private static final int DISCOVERY_INTERVAL_TICKS = 20;
    /** 商店两件商品统一价格（2026-12-09 用户口径：88）。 */
    private static final int SHOP_PRICE = 88;
    /** 交出一朵棉花给对方的金币数（2026-12-09 用户口径：1 → 3）。 */
    private static final int COTTON_GIFT_COINS = 3;
    /** 每受一次原版伤害掉落的棉花数。 */
    private static final int COTTON_DROP_PER_HURT = 1;
    /** 死亡时在死亡地点生成的棉花数。 */
    private static final int COTTON_DROP_ON_DEATH = 10;
    /** 每受一次原版伤害扣除的虚拟血量点数（照 Dream：一次 1 点）。 */
    private static final int COTTON_HEALTH_DAMAGE = 1;
    /** 虚拟血量致死原因 id（与上游 Dream 武器一致，用自定义 id 而非原版伤害类型）。 */
    private static final ResourceLocation COTTON_DEATH_REASON =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "cotton_carrier");

    /** 当前对局中拥有棉花搬运工身份的在线玩家 UUID（仅 O(1) 遍历）。 */
    private static final Set<UUID> CARRIERS = ConcurrentHashMap.newKeySet();
    /** 玩家 UUID -> 已连续蹲下的 tick 数；松开或失去资格时立即移除。 */
    private static final Map<UUID, Integer> CROUCH_TICKS = new ConcurrentHashMap<>();

    private CottonCarrierProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFFFFFFF)
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.cotton_carrier")
                        .descriptionKey("role.fengliang.cotton_carrier.description")
                        .simpleDescriptionKey("role.fengliang.cotton_carrier.simple")
                        .objectivesKey("role.fengliang.cotton_carrier.objectives")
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
                .economy(RoleEconomyProfile.builder()
                        .live(CottonCarrierProvider::shopEntries)
                        .build())
                .book(RoleBookContent.of(RoleBookPage.of(
                        Component.translatable("book.fengliang.cotton_carrier.title"),
                        Component.translatable("book.fengliang.cotton_carrier.body"))))
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        registrar.hooks(KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        CARRIERS.add(player.getUUID());
                        CROUCH_TICKS.remove(player.getUUID());
                    }

                    @Override
                    public void onLost(ServerPlayer player, RoleHookContext ctx) {
                        UUID id = player.getUUID();
                        CARRIERS.remove(id);
                        CROUCH_TICKS.remove(id);
                    }

                    @Override
                    public void onGameEnd(net.minecraft.server.level.ServerLevel level, RoleHookContext ctx) {
                        clearRoundState();
                    }
                })
                .build());

        ServerLivingEntityEvents.AFTER_DAMAGE.register(CottonCarrierProvider::onDamage);
        ServerLivingEntityEvents.AFTER_DEATH.register(CottonCarrierProvider::onDeath);
        UseEntityCallback.EVENT.register(CottonCarrierProvider::onUseEntity);
        ServerTickEvents.END_SERVER_TICK.register(CottonCarrierProvider::onServerTick);
        OnGameStarted.EVENT.register(level -> CROUCH_TICKS.clear());
        OnGameEnd.EVENT.register((level, game) -> clearRoundState());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            CARRIERS.remove(id);
            CROUCH_TICKS.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearRoundState());
    }

    private static void clearRoundState() {
        CARRIERS.clear();
        CROUCH_TICKS.clear();
    }

    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(new ShopEntry(
                named(new ItemStack(Items.COOKED_CHICKEN), "item.fengliang.shop.fried_chicken"),
                SHOP_PRICE, ShopEntry.Type.TOOL));
        entries.add(new ShopEntry(
                named(new ItemStack(Items.MELON_SLICE), "item.fengliang.shop.watermelon"),
                SHOP_PRICE, ShopEntry.Type.TOOL));
        return entries;
    }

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
        if (blocked || damage <= 0.0F) {
            return;
        }
        if (!(entity instanceof ServerPlayer player) || !isActive(player)) {
            return;
        }
        grantSpeed(player);
        // 2026-12-09 新增：每受一次原版伤害，掉 1 份棉花 + 虚拟血量 -1。
        Block.popResource(player.level(), player.blockPosition(),
                new ItemStack(Items.WHITE_DYE, COTTON_DROP_PER_HURT));
        applyCottonHealthDamage(player, source);
    }

    /**
     * 虚拟血量：一次原版伤害扣 {@link #COTTON_HEALTH_DAMAGE} 点。
     *
     * <p>直接复用上游 {@link DreamHealthComponent}，因此上限（{@code dreamMaxHealth}）、
     * 脱战回复节奏与归零后 {@code GameUtils.killPlayer} 致死全部与 Dream 相同；
     * 该组件自带同步，Dream 的血条渲染（{@code OnRenderRoleName} 附带渲染）也会自动给搬运工显示。
     */
    private static void applyCottonHealthDamage(ServerPlayer player, DamageSource source) {
        DreamHealthComponent health = DreamHealthComponent.KEY.maybeGet(player).orElse(null);
        if (health == null || health.baseHealth <= 0) {
            return;
        }
        ServerPlayer attacker = source.getEntity() instanceof ServerPlayer other && other != player
                ? other
                : null;
        health.hurt(attacker, COTTON_HEALTH_DAMAGE, COTTON_DEATH_REASON);
    }

    /** 2026-12-09 新增：搬运工死亡时在死亡地点生成 10 份棉花。 */
    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer player) || !hasCarrierRole(player)) {
            return;
        }
        Block.popResource(player.level(), player.blockPosition(),
                new ItemStack(Items.WHITE_DYE, COTTON_DROP_ON_DEATH));
    }

    private static void onServerTick(MinecraftServer server) {
        // 每秒兜底补登一次（兼容管理员命令动态赋职），平时只遍历 CARRIERS（O(1)）。
        if (server.getTickCount() % DISCOVERY_INTERVAL_TICKS == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (isActive(player)) {
                    CARRIERS.add(player.getUUID());
                }
            }
        }
        if (CARRIERS.isEmpty()) {
            return;
        }
        for (UUID id : CARRIERS) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !isActive(player)) {
                CARRIERS.remove(id);
                CROUCH_TICKS.remove(id);
                continue;
            }
            if (!player.isShiftKeyDown()) {
                CROUCH_TICKS.remove(id);
                continue;
            }
            int ticks = CROUCH_TICKS.merge(id, 1, Integer::sum);
            if (ticks < CROUCH_REQUIRED_TICKS) {
                continue;
            }
            CROUCH_TICKS.remove(id);
            ItemStack cotton = new ItemStack(Items.WHITE_DYE);
            if (!player.getInventory().add(cotton)) {
                player.drop(cotton, false);
            } else {
                player.inventoryMenu.broadcastChanges();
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
        if (actor.hasEffect(ModEffects.SAFE_TIME)
                || actor.hasEffect(ModEffects.USED_BANED)
                || target.hasEffect(ModEffects.SAFE_TIME)) {
            return InteractionResult.PASS;
        }
        ItemStack held = actor.getItemInHand(hand);
        if (!held.is(Items.WHITE_DYE)) {
            return InteractionResult.PASS;
        }
        SREPlayerShopComponent targetShop = SREPlayerShopComponent.KEY.getNullable(target);
        if (targetShop == null) {
            return InteractionResult.PASS;
        }

        held.shrink(1);
        actor.inventoryMenu.broadcastChanges();
        targetShop.addToBalance(COTTON_GIFT_COINS);

        actor.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, 1.3F);
        actor.displayClientMessage(Component.translatable(
                "message.fengliang.cotton_carrier.gave_cotton", target.getDisplayName()), true);
        target.displayClientMessage(Component.translatable(
                "message.fengliang.cotton_carrier.received_cotton"), true);
        return InteractionResult.SUCCESS;
    }

    private static void grantSpeed(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(MobEffects.MOVEMENT_SPEED);
        int currentLevel = current == null ? 0 : current.getAmplifier() + 1;
        int level = Math.min(currentLevel + 1, MAX_SPEED_LEVEL);
        player.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SPEED, SPEED_TICKS, level - 1, false, true, true));
    }

    /**
     * 只按「当前是否持有搬运工身份 + 对局进行中」判断，不要求存活。
     * 死亡事件里玩家已经不算 alive，所以死亡掉落不能走 {@link #isActive(ServerPlayer)}。
     */
    private static boolean hasCarrierRole(ServerPlayer player) {
        if (SRE.isLobby) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null || !game.isRunning()) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && ID.equals(role.getIdentifier());
    }

    private static boolean isActive(ServerPlayer player) {
        return GameUtils.isPlayerAliveAndSurvival(player) && hasCarrierRole(player);
    }
}
