package com.fengliang;

import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import com.habitrain.core.api.role.v3.RoleBindings;
import com.habitrain.core.api.role.v3.RoleKey;
import com.habitrain.core.api.role.v3.behavior.RoleHookContext;
import com.habitrain.core.api.role.v3.behavior.RoleHooks;
import com.habitrain.core.api.role.v3.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v3.behavior.RoleScope;
import com.habitrain.core.api.role.v3.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v3.definition.RoleDefinition;
import com.habitrain.core.api.role.v3.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v3.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v3.definition.RolePresentation;
import com.habitrain.core.api.role.v3.definition.RoleSpawnProfile;
import io.wifi.starrailexpress.api.role.RoleRuntime;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.event.OnPlayerDeath;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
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
    /** 死亡时在死亡地点生成的棉花数。 */
    private static final int COTTON_DROP_ON_DEATH = 10;
    /** 棉花物品显示名语言键（底层物品仍是原版白色染料）。 */
    private static final String COTTON_ITEM_NAME_KEY = "item.fengliang.cotton";

    /** 当前对局中拥有棉花搬运工身份的在线玩家 UUID（仅 O(1) 遍历）。 */
    private static final Set<UUID> CARRIERS = ConcurrentHashMap.newKeySet();
    /** 玩家 UUID -> 已连续蹲下的 tick 数；松开或失去资格时立即移除。 */
    private static final Map<UUID, Integer> CROUCH_TICKS = new ConcurrentHashMap<>();
    private static final Set<UUID> DEATH_PAID = ConcurrentHashMap.newKeySet();

    private CottonCarrierProvider() {
    }

    public static void register(RoleBindings registrar) {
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

        registrar.bind(definition);

        registrar.hooks(KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        CARRIERS.add(player.getUUID());
                        CROUCH_TICKS.remove(player.getUUID());
                        DEATH_PAID.remove(player.getUUID());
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
            DEATH_PAID.clear();
        });
        OnGameEnd.EVENT.register((level, game) -> clearRoundState());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            CARRIERS.remove(id);
            CROUCH_TICKS.remove(id);
            DEATH_PAID.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearRoundState());
    }

    private static void clearRoundState() {
        CARRIERS.clear();
        CROUCH_TICKS.clear();
        DEATH_PAID.clear();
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

    /** 生成统一显示名为「棉花」的白色染料堆叠。 */
    private static ItemStack cottonStack(int count) {
        ItemStack stack = new ItemStack(Items.WHITE_DYE, count);
        stack.set(DataComponents.ITEM_NAME, Component.translatable(COTTON_ITEM_NAME_KEY));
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
        if (blocked || damage <= 0 || !(entity instanceof ServerPlayer player)
                || !player.isAlive() || !isActive(player) || player.hasEffect(ModEffects.SAFE_TIME)) {
            return;
        }
        DreamHealthComponent health = DreamHealthComponent.KEY.get(player);
        // Dream weapons apply virtual damage before the vanilla feedback hit.
        if (health.lastHurtGameTime == player.level().getGameTime()) return;
        ServerPlayer attacker = source.getEntity() instanceof ServerPlayer sp ? sp : null;
        health.hurt(attacker, 1, ID);
    }

    /** All nonlethal drops, including Dream attacks, come from the actual virtual debit. */
    public static void onVirtualDamage(Player victim, int damage) {
        if (!(victim instanceof ServerPlayer player) || !isActive(player) || damage <= 0) return;
        grantSpeed(player);
        Block.popResource(player.level(), player.blockPosition(), cottonStack(damage));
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
        dropDeathCotton(player);
    }

    private static void dropDeathCotton(ServerPlayer player) {
        if (!DEATH_PAID.add(player.getUUID())) return;
        Block.popResource(player.level(), player.blockPosition(), cottonStack(COTTON_DROP_ON_DEATH));
    }

    private static void onServerTick(MinecraftServer server) {
        if (server.getTickCount() % DISCOVERY_INTERVAL_TICKS == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (isActive(player) && player.isAlive()) {
                    CARRIERS.add(player.getUUID());
                }
            }
        }
        if (CARRIERS.isEmpty()) {
            return;
        }
        for (UUID id : CARRIERS) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                CARRIERS.remove(id);
                CROUCH_TICKS.remove(id);
                continue;
            }
            if (!player.isAlive() || !isActive(player)) {
                CARRIERS.remove(id);
                CROUCH_TICKS.remove(id);
                continue;
            }
            DEATH_PAID.remove(id);
            if (!player.isShiftKeyDown()) {
                CROUCH_TICKS.remove(id);
                continue;
            }
            int ticks = CROUCH_TICKS.merge(id, 1, Integer::sum);
            if (ticks < CROUCH_REQUIRED_TICKS) {
                continue;
            }
            CROUCH_TICKS.remove(id);
            ItemStack cotton = cottonStack(1);
            if (!player.getInventory().add(cotton)) {
                player.drop(cotton, false);
            } else {
                player.inventoryMenu.broadcastChanges();
            }
        }
    }

    private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand,
            Entity entity, EntityHitResult hitResult) {
        ItemStack held = player.getItemInHand(hand);
        if (!(entity instanceof Player recipient) || player == recipient || !held.is(Items.WHITE_DYE)
                || !SREGameWorldComponent.KEY.get(level).isRunning()) {
            return InteractionResult.PASS;
        }
        // Claim one entity interaction so vanilla does not retry the other hand or use the dye.
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer actor) || !(recipient instanceof ServerPlayer target)
                || !PlayerParticipation.isActive(actor) || !PlayerParticipation.isActive(target)
                || !actor.isAlive() || !target.isAlive() || actor.hasEffect(ModEffects.SAFE_TIME)
                || actor.hasEffect(ModEffects.USED_BANED) || target.hasEffect(ModEffects.SAFE_TIME)) {
            player.displayClientMessage(Component.translatable("message.fengliang.cotton_carrier.gift_blocked"), true);
            return InteractionResult.FAIL;
        }
        SREPlayerShopComponent targetShop = SREPlayerShopComponent.KEY.get(target);
        var role = SREGameWorldComponent.KEY.get(level).getRole(target);
        if (role == null || role.hasNoCoinSystem() || targetShop.balance > Integer.MAX_VALUE - COTTON_GIFT_COINS) {
            actor.displayClientMessage(Component.translatable("message.fengliang.cotton_carrier.no_coins"), true);
            return InteractionResult.FAIL;
        }
        targetShop.award(COTTON_GIFT_COINS, LedgerCategory.MODIFIER_EFFECT);
        held.shrink(1);
        actor.inventoryMenu.broadcastChanges();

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
        if (RoleRuntime.inLobby()) {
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
        return PlayerParticipation.isActive(player) && hasCarrierRole(player);
    }
}
