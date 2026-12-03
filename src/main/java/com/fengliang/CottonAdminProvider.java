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
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 棉花管理员。
 *
 * <p>平民阵营；商店 150 金币购买无耐久栓绳。栓绳只通过左键攻击玩家触发：
 * 每次实际造成伤害给攻击者 1 金币，但每根栓绳累计最多 100 金币；
 * 同一攻击者对同一目标有 10 秒效果冷却。
 * 棉花管理员命中按概率给目标速度/缓慢效果；非棉花管理员使用只会造成缓慢。
 */
public final class CottonAdminProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "cotton_admin");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "cotton_admin");

    private static final int EFFECT_TICKS = 10 * 20;
    private static final int COOLDOWN_TICKS = 10 * 20;

    /** 每根栓绳最多产出的金币数（用户 2026-11-14 确认）。 */
    private static final int LEAD_INCOME_CAP = 100;
    /** 栓绳 ItemStack 上记录已产出金币数的 NBT 键。 */
    private static final String LEAD_INCOME_KEY = "fengliang_lead_income";

    private static SRERole cottonAdminRole;

    /** attacker UUID -> target UUID -> cooldown end game time. */
    private static final Map<UUID, Map<UUID, Long>> COOLDOWNS = new ConcurrentHashMap<>();

    private CottonAdminProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFFFFFFF) // 棉花白
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.cotton_admin")
                        .descriptionKey("role.fengliang.cotton_admin.description")
                        .simpleDescriptionKey("role.fengliang.cotton_admin.simple")
                        .objectivesKey("role.fengliang.cotton_admin.objectives")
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

        cottonAdminRole = RoleRuntimeFix.track(registrar.add(definition));

        AttackEntityCallback.EVENT.register(CottonAdminProvider::onAttack);
        OnGameEnd.EVENT.register((level, game) -> COOLDOWNS.clear());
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
        if (!serverAttacker.getItemInHand(hand).is(ModItems.COTTON_LEAD)) {
            return InteractionResult.PASS;
        }
        if (!GameUtils.isPlayerAliveAndSurvival(serverAttacker)
                || !GameUtils.isPlayerAliveAndSurvival(victim)) {
            return InteractionResult.PASS;
        }

        // 疯狂模式玩家不可被栓绳攻击：不伤害、不给金币、不触发效果、不进入冷却。
        SREPlayerPsychoComponent psycho = SREPlayerPsychoComponent.KEY.get(victim);
        if (psycho != null && psycho.getPsychoTicks() > 0) {
            return InteractionResult.SUCCESS;
        }

        // 原版受伤表现：红闪/受伤音效/击退；返回 SUCCESS 避免原版再叠加一次伤害。
        boolean damaged = victim.hurt(
                serverAttacker.damageSources().playerAttack(serverAttacker), 1.0F);

        // 只有实际造成伤害才给金币；短时间内连续点击但处于无敌帧时不加钱。
        if (damaged) {
            grantLeadIncome(serverAttacker, serverAttacker.getItemInHand(hand));
        }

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
            // 非棉花管理员使用栓绳：只在缓慢 I / 缓慢 II 中随机，
            // 保留原表中两者的相对权重 30:19。
            effect = MobEffects.MOVEMENT_SLOWDOWN;
            amplifier = serverAttacker.getRandom().nextInt(49) < 30 ? 0 : 1;
        }

        victim.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, false, true, true));
        return InteractionResult.SUCCESS;
    }

    private static boolean isCottonAdmin(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && cottonAdminRole != null && game.isRole(player, cottonAdminRole);
    }

    /**
     * 栓绳每次实际伤害给 1 金币，但<b>每根</b>栓绳累计最多 {@link #LEAD_INCOME_CAP} 金币。
     *
     * <p>栓绳是 {@code stacksTo(1)}，每个 ItemStack 就是独立的一根，所以把已产出计数
     * 写在物品自己的 {@code CUSTOM_DATA} 里即可精确到「每根」；买新的一根自动从 0 重新计。
     * 达到上限后静默停止给钱，伤害与速度/缓慢效果不受影响。
     */
    private static void grantLeadIncome(ServerPlayer attacker, ItemStack lead) {
        CustomData data = lead.get(DataComponents.CUSTOM_DATA);
        int earned = data == null ? 0 : data.copyTag().getInt(LEAD_INCOME_KEY);
        if (earned >= LEAD_INCOME_CAP) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, lead,
                tag -> tag.putInt(LEAD_INCOME_KEY, earned + 1));
        SREPlayerShopComponent.KEY.get(attacker).addToBalance(1);
    }
}
