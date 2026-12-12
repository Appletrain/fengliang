package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleHookContext;
import com.habitrain.core.api.role.v2.behavior.RoleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleScope;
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
import io.wifi.starrailexpress.event.OnPlayerDeath;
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
    private static final Map<UUID, Long> LAST_DEATH_TICK = new ConcurrentHashMap<>();
    /**
     * 玩家 UUID -> 上一次观测到的虚拟血量（{@code DreamHealthComponent.baseHealth}）。
     *
     * <p>2026-12-12 用户口径：刀/枪等对局伤害只扣虚拟血量，不走原版 {@code LivingEntity#hurt}，
     * 因此 {@code ServerLivingEntityEvents.AFTER_DAMAGE} 不触发、棉花一粒都不掉。
     * 改为每 tick 对比虚拟血量前后值，少几点补几朵棉花。
     */
    private static final Map<UUID, Integer> LAST_COTTON_HEALTH = new ConcurrentHashMap<>();
    /** 单次同步最多补发的棉花数；超过说明血量被上游重置（换局/换职业），只更新快照不发棉花。 */
    private static final int MAX_COTTON_DROP_PER_SYNC = 20;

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
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        registrar.hooks(KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        CARRIERS.add(player.getUUID());
                        CROUCH_TICKS.remove(player.getUUID());
                        LAST_COTTON_HEALTH.remove(player.getUUID());
                    }

                    @Override
                    public void onLost(ServerPlayer player, RoleHookContext ctx) {
                        UUID id = player.getUUID();
                        CARRIERS.remove(id);
                        CROUCH_TICKS.remove(id);
                        LAST_COTTON_HEALTH.remove(id);
                    }

                    @Override
                    public void onGameEnd(net.minecraft.server.level.ServerLevel level, RoleHookContext ctx) {
                        clearRoundState();
                    }
                })
                .build());

        ServerLivingEntityEvents.AFTER_DAMAGE.register(CottonCarrierProvider::onDamage);
        OnPlayerDeath.EVENT.register((victim, deathReason) -> {
            if (victim instanceof ServerPlayer sp) {
                handleCarrierDeath(sp);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(CottonCarrierProvider::onDeath);
        UseEntityCallback.EVENT.register(CottonCarrierProvider::onUseEntity);
        ServerTickEvents.END_SERVER_TICK.register(CottonCarrierProvider::onServerTick);
        OnGameStarted.EVENT.register(level -> {
            CROUCH_TICKS.clear();
            LAST_DEATH_TICK.clear();
            LAST_COTTON_HEALTH.clear();
        });
        OnGameEnd.EVENT.register((level, game) -> clearRoundState());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            CARRIERS.remove(id);
            CROUCH_TICKS.remove(id);
            LAST_DEATH_TICK.remove(id);
            LAST_COTTON_HEALTH.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearRoundState());
    }

    private static void clearRoundState() {
        CARRIERS.clear();
        CROUCH_TICKS.clear();
        LAST_DEATH_TICK.clear();
        LAST_COTTON_HEALTH.clear();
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
        // 虚拟血量正常扣减时，棉花由 tick 差值统一补发（覆盖刀/枪等不走原版 hurt 的伤害来源）；
        // 只有该玩家拿不到虚拟血条时，才退回「原版伤害直接掉一朵」的旧行为。
        if (!applyCottonHealthDamage(player, source)) {
            Block.popResource(player.level(), player.blockPosition(),
                    new ItemStack(Items.WHITE_DYE, COTTON_DROP_PER_HURT));
        }
    }

    /** @return {@code true} 表示虚拟血量确实被扣减（棉花留给 tick 差值补发）；{@code false} 表示没有可扣的虚拟血条。 */
    private static boolean applyCottonHealthDamage(ServerPlayer player, DamageSource source) {
        DreamHealthComponent health = DreamHealthComponent.KEY.maybeGet(player).orElse(null);
        if (health == null || health.baseHealth <= 0) {
            return false;
        }
        ServerPlayer attacker = source.getEntity() instanceof ServerPlayer other && other != player
                ? other
                : null;
        int before = health.baseHealth;
        health.hurt(attacker, COTTON_HEALTH_DAMAGE, COTTON_DEATH_REASON);
        // 以上游实际扣血结果为准：hurt 因免疫/已死亡等原因没扣时，回退到直接掉落，避免「这一下什么都不给」。
        return health.baseHealth < before;
    }

    /**
     * 对比虚拟血量快照：少几点就在脚下补几朵棉花。
     *
     * <p>首次观测只记录基线；血量回升（脱战回复）只更新基线；玩家已死亡时交给
     * {@link #handleCarrierDeath} 的 10 朵棉花，这里不再补发。
     */
    private static void syncCottonHealth(ServerPlayer player) {
        UUID id = player.getUUID();
        DreamHealthComponent health = DreamHealthComponent.KEY.maybeGet(player).orElse(null);
        if (health == null) {
            LAST_COTTON_HEALTH.remove(id);
            return;
        }
        int current = health.baseHealth;
        Integer last = LAST_COTTON_HEALTH.put(id, current);
        if (last == null) {
            return;
        }
        int lost = last - current;
        if (lost <= 0 || lost > MAX_COTTON_DROP_PER_SYNC || !player.isAlive()) {
            return;
        }
        Block.popResource(player.level(), player.blockPosition(),
                new ItemStack(Items.WHITE_DYE, lost));
    }

    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            handleCarrierDeath(player);
        }
    }

    private static void handleCarrierDeath(ServerPlayer player) {
        if (!hasCarrierRole(player)) {
            return;
        }
        long now = player.level().getGameTime();
        Long last = LAST_DEATH_TICK.get(player.getUUID());
        if (last != null && Math.abs(now - last) <= 2L) {
            return;
        }
        LAST_DEATH_TICK.put(player.getUUID(), now);
        Block.popResource(player.level(), player.blockPosition(),
                new ItemStack(Items.WHITE_DYE, COTTON_DROP_ON_DEATH));
    }

    private static void onServerTick(MinecraftServer server) {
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
            syncCottonHealth(player);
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
