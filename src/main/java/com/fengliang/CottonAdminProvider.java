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
import io.wifi.starrailexpress.SRE;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.agmas.noellesroles.init.ModEffects;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 棉花管理员。
 *
 * <p>平民阵营；商店 150 金币购买无耐久栓绳。栓绳只通过左键攻击玩家触发：
 * 造成非致死轻击（保留最低 1 点生命值，保留红闪/音效/击退与 {@code AFTER_DAMAGE} 事件）；
 * 仅在实际造成伤害时给攻击者 1 金币（每根累计最多 100 金币）并结算效果与 10 秒单目标冷却。
 */
public final class CottonAdminProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "cotton_admin");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "cotton_admin");

    private static final int EFFECT_TICKS = 10 * 20;
    private static final int COOLDOWN_TICKS = 10 * 20;

    /** 每根栓绳最多产出的金币数。 */
    private static final int LEAD_INCOME_CAP = 100;
    /** 栓绳 ItemStack 上记录已产出金币数的 NBT 键。 */
    private static final String LEAD_INCOME_KEY = "fengliang_lead_income";

    /** attacker UUID -> target UUID -> cooldown end game time. */
    private static final Map<UUID, Map<UUID, Long>> COOLDOWNS = new ConcurrentHashMap<>();

    private CottonAdminProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFFFFFFF)
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.cotton_admin")
                        .descriptionKey("role.fengliang.cotton_admin.description")
                        .simpleDescriptionKey("role.fengliang.cotton_admin.simple")
                        .objectivesKey("role.fengliang.cotton_admin.objectives")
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
                        Component.translatable("book.fengliang.cotton_admin.title"),
                        Component.translatable("book.fengliang.cotton_admin.body"))))
                .economy(RoleEconomyProfile.builder()
                        .live(() -> List.of(new ShopEntry(
                                new ItemStack(ModItems.COTTON_LEAD),
                                150,
                                ShopEntry.Type.TOOL)))
                        .build())
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        AttackEntityCallback.EVENT.register(CottonAdminProvider::onAttack);
        OnGameStarted.EVENT.register(level -> COOLDOWNS.clear());
        OnGameEnd.EVENT.register((level, game) -> COOLDOWNS.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            COOLDOWNS.remove(id);
            COOLDOWNS.values().forEach(inner -> inner.remove(id));
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> COOLDOWNS.clear());
    }

    private static InteractionResult onAttack(Player attacker, Level level, InteractionHand hand,
            Entity entity, EntityHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.PASS;
        }
        if (!(attacker instanceof ServerPlayer serverAttacker)
                || !(entity instanceof ServerPlayer victim)
                || serverAttacker == victim) {
            return InteractionResult.PASS;
        }
        ItemStack lead = serverAttacker.getItemInHand(hand);
        if (!lead.is(ModItems.COTTON_LEAD)) {
            return InteractionResult.PASS;
        }
        if (SRE.isLobby) {
            return InteractionResult.SUCCESS;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
        if (game == null || !game.isRunning()) {
            return InteractionResult.SUCCESS;
        }
        if (!GameUtils.isPlayerAliveAndSurvival(serverAttacker)
                || !GameUtils.isPlayerAliveAndSurvival(victim)) {
            return InteractionResult.PASS;
        }
        if (serverAttacker.hasEffect(ModEffects.SAFE_TIME)
                || serverAttacker.hasEffect(ModEffects.USED_BANED)
                || victim.hasEffect(ModEffects.SAFE_TIME)) {
            return InteractionResult.SUCCESS;
        }

        // 疯狂模式玩家不可被栓绳攻击：不伤害、不给金币、不触发效果、不进入冷却。
        SREPlayerPsychoComponent psycho = SREPlayerPsychoComponent.KEY.get(victim);
        if (psycho != null && psycho.getPsychoTicks() > 0) {
            return InteractionResult.SUCCESS;
        }

        // 非致死轻击：保证目标生命值最低保留 1.0F，同时保留红闪、音效、击退与 AFTER_DAMAGE 事件。
        float healthBefore = victim.getHealth();
        float damageAmount = 1.0F;
        boolean raisedForFloor = false;
        if (healthBefore <= 1.0F) {
            victim.setHealth(Math.min(victim.getMaxHealth(), 2.0F));
            raisedForFloor = true;
        } else if (healthBefore < 2.0F) {
            damageAmount = healthBefore - 1.0F;
        }

        boolean damaged = victim.hurt(
                serverAttacker.damageSources().playerAttack(serverAttacker), damageAmount);
        if (!damaged) {
            if (raisedForFloor) {
                victim.setHealth(healthBefore);
            }
            return InteractionResult.SUCCESS;
        }
        if (victim.isAlive()) {
            float clamped = clampNonLethalHealth(healthBefore, victim.getHealth(), raisedForFloor);
            if (clamped != victim.getHealth()) {
                victim.setHealth(clamped);
            }
        }

        grantLeadIncome(serverAttacker, lead);

        long now = level.getGameTime();
        Map<UUID, Long> targetCooldowns = COOLDOWNS.computeIfAbsent(
                serverAttacker.getUUID(), ignored -> new ConcurrentHashMap<>());
        Long until = targetCooldowns.get(victim.getUUID());
        if (until != null && now < until) {
            return InteractionResult.SUCCESS;
        }
        targetCooldowns.put(victim.getUUID(), now + COOLDOWN_TICKS);

        Holder<MobEffect> effect;
        int amplifier;
        if (isCottonAdmin(serverAttacker)) {
            int roll = serverAttacker.getRandom().nextInt(100);
            if (roll < 40) {
                effect = MobEffects.MOVEMENT_SPEED;
                amplifier = 0; // 速度 I，40%
            } else if (roll < 70) {
                effect = MobEffects.MOVEMENT_SLOWDOWN;
                amplifier = 0; // 缓慢 I，30%
            } else if (roll < 80) {
                effect = MobEffects.MOVEMENT_SPEED;
                amplifier = 1; // 速度 II，10%
            } else if (roll < 81) {
                effect = MobEffects.MOVEMENT_SPEED;
                amplifier = 2; // 速度 III，1%
            } else {
                effect = MobEffects.MOVEMENT_SLOWDOWN;
                amplifier = 1; // 缓慢 II，19%
            }
        } else {
            effect = MobEffects.MOVEMENT_SLOWDOWN;
            amplifier = serverAttacker.getRandom().nextInt(49) < 30 ? 0 : 1;
        }

        victim.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, false, true, true));
        return InteractionResult.SUCCESS;
    }

    /**
     * 非致死轻击血量钳制：既保证最低 1.0F（绝不致死），又在因 1 HP 暂升至 2 HP 触发伤害事件后
     * 封顶为 {@code Math.max(1.0F, healthBefore)}，防止目标带吸收/抗性/护甲减伤时被抽打反而回血。
     */
    public static float clampNonLethalHealth(float healthBefore, float healthAfter, boolean raisedForFloor) {
        float floored = Math.max(1.0F, healthAfter);
        if (raisedForFloor) {
            return Math.min(floored, Math.max(1.0F, healthBefore));
        }
        return floored;
    }

    private static boolean isCottonAdmin(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && ID.equals(role.getIdentifier());
    }

    private static void grantLeadIncome(ServerPlayer attacker, ItemStack lead) {
        CustomData data = lead.get(DataComponents.CUSTOM_DATA);
        int earned = data == null ? 0 : data.copyTag().getInt(LEAD_INCOME_KEY);
        if (earned >= LEAD_INCOME_CAP) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, lead,
                tag -> tag.putInt(LEAD_INCOME_KEY, earned + 1));
        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(attacker);
        if (shop != null) {
            shop.addToBalance(1);
        }
    }
}
