package com.fengliang;

import com.fengliang.network.RollerSkaterDashResultS2CPayload;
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
import io.wifi.starrailexpress.content.command.StaminaCommand;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.PlayerStaminaGetter;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;
import org.agmas.noellesroles.init.ModEffects;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 旱冰运动员（{@code noellesroles:roller_skater}，平民阵营）。
 *
 * <p>核心修复：
 * <ul>
 *   <li>滑行 tick 改用 {@link #isActive(ServerPlayer)} 校验，死亡切旁观立即退出，杜绝鬼魂撞晕活人；</li>
 *   <li>撞人仅遍历同维度存活非创造玩家（{@code dasher.serverLevel().players()}）；</li>
 *   <li>眩晕移除 {@code speed.removeModifiers()}（不再破坏角色移速属性或反向解减速），改为清速度药水 + 停疾跑 + 施加缓慢；</li>
 *   <li>C2S 请求增加眩晕检查（{@code MOVE_BANED/USED_BANED}）、对局运行中校验与 4-tick 限流防放大；</li>
 *   <li>消除重复推力 1~2 tick，并要求连续 4 tick 低速才结束惯性，避免偶发网络抖动误掐断滑行。</li>
 * </ul>
 */
public final class RollerSkaterProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "roller_skater");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "roller_skater");

    private static final int MAX_SPRINT_TICKS = 400;
    private static final int DASH_TICKS = 3;
    private static final double DASH_SPEED = 1.2D;
    public static final int DASH_COOLDOWN_TICKS = 25 * 20;
    private static final float STAMINA_COST = 100.0F;
    private static final int STUN_TICKS = 2 * 20;
    private static final double IMPACT_SPEED = 0.34D;
    private static final int INERTIA_MAX_TICKS = 120;
    private static final int LOW_SPEED_GRACE_TICKS = 4;
    private static final int REQUEST_RATE_LIMIT_TICKS = 4;
    private static final double FEATHER_CHANCE = 0.15D;

    public static final float GLIDE_FRICTION = 0.99F / 0.91F;

    private static SREModifier FEATHER;

    private static final Map<UUID, DashState> DASHES = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_REQUEST_TICK = new ConcurrentHashMap<>();

    private RollerSkaterProvider() {
    }

    private static final class DashState {
        /** 发起滑行的服务端 tick：跳过当帧 END_SERVER_TICK，避免同一 tick 覆写速度包导致少推 1 tick。 */
        final int startTick;
        /** 剩余由后续 tick 维持推力的帧数（请求当帧已推过 1 次，故为 DASH_TICKS - 1）。 */
        int remainingPushTicks;
        final int expireTick;
        final Vec3 direction;
        Vec3 lastPos;
        int lowSpeedStreak;

        DashState(int now, Vec3 direction, Vec3 startPos) {
            this.startTick = now;
            this.remainingPushTicks = Math.max(0, DASH_TICKS - 1);
            this.expireTick = now + DASH_TICKS + INERTIA_MAX_TICKS;
            this.direction = direction;
            this.lastPos = startPos;
        }
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF7FD8F0)
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.roller_skater")
                        .descriptionKey("role.fengliang.roller_skater.description")
                        .simpleDescriptionKey("role.fengliang.roller_skater.simple")
                        .objectivesKey("role.fengliang.roller_skater.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().innocent().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(6000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                .economy(RoleEconomyProfile.builder().build())
                .book(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.intro.title"),
                                Component.translatable("role.fengliang.roller_skater.simple")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.detail.title"),
                                Component.translatable("role.fengliang.roller_skater.description")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.story.title"),
                                Component.translatable("book.fengliang.roller_skater.story.body")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.roller_skater.collab.title"),
                                Component.translatable("book.fengliang.roller_skater.collab.body"))))
                .maxSprintTime(MAX_SPRINT_TICKS)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        ServerTickEvents.END_SERVER_TICK.register(RollerSkaterProvider::onServerTick);
        OnGameStarted.EVENT.register(level -> resetState());
        OnGameEnd.EVENT.register((level, game) -> resetState());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (handler.player != null) {
                UUID id = handler.player.getUUID();
                DASHES.remove(id);
                COOLDOWN_UNTIL.remove(id);
                LAST_REQUEST_TICK.remove(id);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> resetState());
    }

    private static void resetState() {
        DASHES.clear();
        COOLDOWN_UNTIL.clear();
        LAST_REQUEST_TICK.clear();
    }

    public static void onRoleAssigned(ServerPlayer player) {
        UUID id = player.getUUID();
        DASHES.remove(id);
        COOLDOWN_UNTIL.remove(id);
        LAST_REQUEST_TICK.remove(id);
        assignFeather(player);
    }

    private static void assignFeather(ServerPlayer player) {
        if (player.getRandom().nextDouble() >= FEATHER_CHANCE) {
            return;
        }
        SREModifier feather = featherModifier();
        if (feather == null) {
            return;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.getNullable(player.level());
        if (modifiers == null || modifiers.isModifier(player, feather)) {
            return;
        }
        modifiers.addModifier(player.getUUID(), feather);
    }

    public static void handleDashRequest(ServerPlayer player) {
        if (!isActive(player)) {
            return;
        }
        MinecraftServer server = player.serverLevel().getServer();
        int now = server.getTickCount();
        UUID id = player.getUUID();

        // C2S 请求限流，防止 0 字节包触发 2 个 S2C 回包放大。
        Integer lastReq = LAST_REQUEST_TICK.get(id);
        if (lastReq != null && now >= lastReq && now - lastReq < REQUEST_RATE_LIMIT_TICKS) {
            return;
        }
        LAST_REQUEST_TICK.put(id, now);

        // 安全期、眩晕、禁动或禁技状态下禁止发动滑行。
        if (player.hasEffect(ModEffects.SAFE_TIME)
                || player.hasEffect(ModEffects.MOVE_BANED)
                || player.hasEffect(ModEffects.USED_BANED)
                || player.hasEffect(ModEffects.SKILL_BANED)
                || player.hasEffect(ModEffects.SKILL_FREEZED)) {
            return;
        }

        Integer until = COOLDOWN_UNTIL.get(id);
        if (until != null && now < until) {
            int remainSeconds = (until - now + 19) / 20;
            player.displayClientMessage(Component.translatable(
                    "message.fengliang.roller_skater.cooldown", remainSeconds), true);
            reply(player, staminaOf(player), until - now, false);
            return;
        }
        if (DASHES.containsKey(id)) {
            return;
        }
        if (!player.onGround() || player.isInWater() || player.isInLava()
                || player.isPassenger() || player.isFallFlying()) {
            player.displayClientMessage(Component.translatable(
                    "message.fengliang.roller_skater.not_on_ground"), true);
            reply(player, staminaOf(player), 0, false);
            return;
        }

        float stamina = staminaOf(player);
        if (stamina < STAMINA_COST) {
            player.displayClientMessage(Component.translatable(
                    "message.fengliang.roller_skater.no_stamina"), true);
            reply(player, stamina, 0, false);
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            reply(player, stamina, 0, false);
            return;
        }
        flat = flat.normalize();

        StaminaCommand.setStamina(player, stamina - STAMINA_COST);
        COOLDOWN_UNTIL.put(id, now + DASH_COOLDOWN_TICKS);
        DASHES.put(id, new DashState(now, flat, player.position()));
        player.setDeltaMovement(flat.x * DASH_SPEED, player.getDeltaMovement().y,
                flat.z * DASH_SPEED);
        player.hurtMarked = true;
        reply(player, stamina - STAMINA_COST, DASH_COOLDOWN_TICKS, true);
    }

    private static void onServerTick(MinecraftServer server) {
        if (DASHES.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        for (Map.Entry<UUID, DashState> entry : new ArrayList<>(DASHES.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.hasDisconnected() || !isActive(player)
                    || player.hasEffect(ModEffects.MOVE_BANED)) {
                DASHES.remove(entry.getKey());
                continue;
            }
            if (player.isInWater() || player.isInLava()) {
                Vec3 wet = player.getDeltaMovement();
                player.setDeltaMovement(0.0D, wet.y, 0.0D);
                player.hurtMarked = true;
                player.displayClientMessage(Component.translatable(
                        "message.fengliang.roller_skater.water_stop"), true);
                DASHES.remove(entry.getKey());
                continue;
            }
            DashState state = entry.getValue();
            if (shouldSkipSameTickPush(now, state.startTick)) {
                continue;
            }
            Vec3 pos = player.position();
            double speed = Math.max(
                    horizontalLength(pos.subtract(state.lastPos)),
                    horizontalLength(player.getDeltaMovement()));
            state.lastPos = pos;

            boolean pushing = state.remainingPushTicks > 0;
            if (pushing) {
                state.remainingPushTicks--;
                Vec3 velocity = player.getDeltaMovement();
                player.setDeltaMovement(state.direction.x * DASH_SPEED, velocity.y,
                        state.direction.z * DASH_SPEED);
                player.hurtMarked = true;
                speed = Math.max(speed, DASH_SPEED);
            }

            if (speed >= IMPACT_SPEED && hitSomeone(player)) {
                DASHES.remove(entry.getKey());
                continue;
            }

            if (now >= state.expireTick) {
                DASHES.remove(entry.getKey());
                continue;
            }
            if (!pushing) {
                if (speed < IMPACT_SPEED) {
                    if (++state.lowSpeedStreak >= LOW_SPEED_GRACE_TICKS) {
                        DASHES.remove(entry.getKey());
                    }
                } else {
                    state.lowSpeedStreak = 0;
                }
            }
        }
    }

    /** 纯逻辑辅助：请求帧与 END_SERVER_TICK 同 tick 时跳过扣减，确保完整推送全部 3 个 tick。 */
    public static boolean shouldSkipSameTickPush(int now, int startTick) {
        return now == startTick;
    }

    private static double horizontalLength(Vec3 vec) {
        return Math.sqrt(vec.x * vec.x + vec.z * vec.z);
    }

    /** 仅检测同维度、存活且非旁观/非创造玩家，排除携带「轻灵」的双方。 */
    private static boolean hitSomeone(ServerPlayer dasher) {
        if (!GameUtils.isPlayerAliveAndSurvival(dasher) || hasFeather(dasher)) {
            return false;
        }
        AABB box = dasher.getBoundingBox();
        for (ServerPlayer other : dasher.serverLevel().players()) {
            if (other == dasher || !GameUtils.isPlayerAliveAndSurvival(other)) {
                continue;
            }
            if (hasFeather(other)) {
                continue;
            }
            if (!box.intersects(other.getBoundingBox())) {
                continue;
            }
            stun(dasher);
            stun(other);
            return true;
        }
        return false;
    }

    public static boolean hasFeather(Player player) {
        SREModifier feather = featherModifier();
        if (feather == null) {
            return false;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.getNullable(player.level());
        return modifiers != null && modifiers.isModifier(player, feather);
    }

    private static SREModifier featherModifier() {
        if (FEATHER == null) {
            FEATHER = HMLModifiers.getModifier(
                    ResourceLocation.fromNamespaceAndPath("stupid_express", "feather"));
        }
        return FEATHER;
    }

    /**
     * 眩晕：禁移动/转向/使用、清速度药水与疾跑、附加 2 秒缓慢 I 并刹停。
     * 不再调用 {@code speed.removeModifiers()}，避免破坏其他角色移速被动或反向解除更强减速。
     */
    private static void stun(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(ModEffects.MOVE_BANED, STUN_TICKS, 0, false, false, false));
        player.addEffect(new MobEffectInstance(ModEffects.TURN_BANED, STUN_TICKS, 0, false, false, false));
        player.addEffect(new MobEffectInstance(ModEffects.USED_BANED, STUN_TICKS, 0, false, false, false));

        player.removeEffect(MobEffects.MOVEMENT_SPEED);
        player.setSprinting(false);
        player.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SLOWDOWN, STUN_TICKS, 0, false, false, false));

        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(0.0D, velocity.y, 0.0D);
        player.hurtMarked = true;
        player.displayClientMessage(Component.translatable(
                "message.fengliang.roller_skater.crash"), true);
    }

    private static void reply(ServerPlayer player, float stamina, int cooldownTicks, boolean success) {
        ServerPlayNetworking.send(player,
                new RollerSkaterDashResultS2CPayload(stamina, cooldownTicks, success));
    }

    private static float staminaOf(Player player) {
        return player instanceof PlayerStaminaGetter getter
                ? getter.starrailexpress$getStamina()
                : 0.0F;
    }

    public static boolean isActive(ServerPlayer player) {
        if (player == null || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRunning() && isAssigned(game.getRole(player));
    }

    public static boolean isAssigned(SRERole role) {
        return role != null && ID.equals(role.identifier());
    }
}
