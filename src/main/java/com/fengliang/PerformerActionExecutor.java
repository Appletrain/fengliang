package com.fengliang;

import io.wifi.starrailexpress.compat.CrosshairaddonsCompat;
import io.wifi.starrailexpress.content.entity.GrenadeEntity;
import io.wifi.starrailexpress.content.entity.StickyGrenadeEntity;
import io.wifi.starrailexpress.content.entity.TimedGrenadeEntity;
import io.wifi.starrailexpress.content.item.GrenadeItem;
import io.wifi.starrailexpress.content.item.StickyGrenadeItem;
import io.wifi.starrailexpress.content.item.TimedGrenadeItem;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.SREDataComponentTypes;
import io.wifi.starrailexpress.index.TMMEntities;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.Noellesroles;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.agmas.noellesroles.content.item.SheriffRevolverItem;
import org.agmas.noellesroles.gunfx.GunTracerS2CPacket;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.init.NRSounds;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * 播放期「服务端代理操作执行器」。
 *
 * <p>皮套负责外观与轨迹，真实交互由 {@link PerformerPlaybackFakePlayer} 执行；
 * 击杀、伤害归属与金币统一记给真实表演者 {@code owner}，并避免皮套误伤表演者本人。
 */
public final class PerformerActionExecutor {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-performer");

    /** 近战射线对目标包围盒的额外膨胀（格）。 */
    private static final double TARGET_RAY_INFLATE = 0.15D;
    /** 枪械/狙击射线对目标包围盒的轻微膨胀（格），替代旧版直径 4 格的穿墙圆柱。 */
    private static final double GUN_RAY_INFLATE = 0.25D;

    /** 球棒「蓄力满」的判定线（攻击蓄力刻度百分比）。 */
    private static final int BAT_MIN_KILL_STRENGTH = 90;
    private static final int ATTACK_STRENGTH_FULL = 100;

    private static final double GUN_TRACER_FALLBACK_RANGE = 30.0D;
    private static final double SNIPER_TRACER_FALLBACK_RANGE = 200.0D;

    /** 上游 ShortShotgunItem 扇面常量（与上游严格一致）。 */
    private static final int SHOTGUN_MIN_CHARGE_TICKS = 4;
    private static final int SHOTGUN_MAX_CHARGE_TICKS = 40;
    private static final double SHOTGUN_MIN_KILL_RANGE = 2.0D;
    private static final double SHOTGUN_MAX_KILL_RANGE = 4.0D;
    private static final double SHOTGUN_KNOCKBACK_UNLOCK_RANGE = 3.0D;
    private static final double SHOTGUN_KNOCKBACK_EXTENSION = 2.0D;
    private static final double SHOTGUN_FAN_HALF_ANGLE_DEG = 35.0D;
    private static final int SHOTGUN_COOLDOWN_TICKS = 30 * 20;

    /** 缓存上游 NoellesRolesConfig.gunTracerEffect 反射句柄，避免每次开枪重复反射。 */
    private static volatile boolean tracerConfigResolved;
    private static @Nullable Method tracerConfigInstanceMethod;
    private static @Nullable Field tracerConfigField;

    private PerformerActionExecutor() {
    }

    /**
     * 执行一条录制动作。
     *
     * @return 本次动作是否真的触发了一次击杀（用于同一 tick 去重）。
     */
    public static boolean performAction(@NotNull ServerPlayer owner,
            @NotNull PerformerPlaybackFakePlayer proxy, @NotNull PuppeteerBodyEntity puppet,
            @NotNull PerformerRecordedAction action, @NotNull String disguiseName,
            boolean alreadyKilledThisTick, boolean attackActionThisTick) {
        return switch (action.type) {
            case ATTACK -> performMelee(owner, proxy, puppet, alreadyKilledThisTick,
                    ATTACK_STRENGTH_FULL, action.tick);
            case USE_MAIN_HAND -> {
                performUse(proxy, InteractionHand.MAIN_HAND, action.createRecordedBlockHitResult());
                yield false;
            }
            case USE_OFF_HAND -> {
                performUse(proxy, InteractionHand.OFF_HAND, action.createRecordedBlockHitResult());
                yield false;
            }
            case RELEASE_USE_ITEM -> {
                performRelease(proxy);
                yield false;
            }
            case SWING_MAIN_HAND -> performMelee(owner, proxy, puppet, alreadyKilledThisTick,
                    action.intValue, action.tick);
            case SWING_OFF_HAND -> {
                proxy.swing(InteractionHand.OFF_HAND, true);
                yield false;
            }
            case SELECT_SLOT -> {
                proxy.getInventory().selected = Math.max(0, Math.min(action.intValue, 8));
                yield false;
            }
            case GUN_SHOOT -> performGunShoot(owner, proxy, puppet, alreadyKilledThisTick);
            case KNIFE_STAB, BAYONET_STAB ->
                    performStab(owner, proxy, GameConstants.DeathReasons.KNIFE, alreadyKilledThisTick);
            case BAYONET_KNOCKBACK -> {
                performKnockback(proxy);
                yield false;
            }
            case SNIPER_SHOOT -> performSniperShoot(owner, proxy, puppet, alreadyKilledThisTick);
            case GRENADE_THROW -> {
                performGrenadeThrow(owner, proxy, action);
                yield false;
            }
            case SHOTGUN_FIRE -> performShotgunFire(owner, proxy, action, alreadyKilledThisTick);
            case POISON -> {
                performUse(proxy, action.hand == null ? InteractionHand.MAIN_HAND : action.hand, null);
                yield false;
            }
            case DOOR_LOCK -> {
                performUse(proxy, action.hand == null ? InteractionHand.MAIN_HAND : action.hand,
                        action.createRecordedBlockHitResult());
                yield false;
            }
            case VISUAL_CONSUME_MAIN_HAND, VISUAL_CONSUME_OFF_HAND -> false;
        };
    }

    private static boolean performMelee(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            PuppeteerBodyEntity puppet, boolean alreadyKilledThisTick, int strengthPercent, int actionTick) {
        proxy.swing(InteractionHand.MAIN_HAND, true);
        ItemStack held = proxy.getMainHandItem();
        if (held.isEmpty()) {
            held = puppet.getMainHandItem();
        }
        boolean bat = isBat(held);
        if (!bat && !held.is(TMMItems.KNIFE)) {
            LOGGER.debug("[performer-melee] skip held={} strength={} reason=not-melee-item",
                    describe(held), strengthPercent);
            return false;
        }
        Player target = findMeleeTarget(proxy, PerformerConstants.MELEE_TARGET_RANGE);
        if (bat) {
            boolean offHandBat = isBat(proxy.getOffhandItem());
            boolean intervalReady = PerformerRules.isBatIntervalReady(
                    actionTick, proxy.getLastBatSwingTick(), proxy.getCurrentItemAttackStrengthDelay());
            proxy.markBatSwingTick(actionTick);
            boolean fullCharge = strengthPercent >= BAT_MIN_KILL_STRENGTH && intervalReady;
            if (!fullCharge || alreadyKilledThisTick || offHandBat) {
                LOGGER.debug("[performer-melee] bat-no-kill held={} off={} strength={} intervalReady={} alreadyKilled={}",
                        describe(held), describe(proxy.getOffhandItem()), strengthPercent,
                        intervalReady, alreadyKilledThisTick);
                return false;
            }
            if (target == null) {
                LOGGER.debug("[performer-melee] bat-no-target held={} strength={} eye={},{},{} yaw={}",
                        describe(held), strengthPercent,
                        fmt(proxy.getX()), fmt(proxy.getY()), fmt(proxy.getZ()), fmt(proxy.getYRot()));
                return false;
            }
            applyBatHit(owner, proxy, target, strengthPercent);
            return true;
        }
        if (target == null) {
            LOGGER.debug("[performer-melee] knife-no-target held={} eye={},{},{} yaw={}",
                    describe(held), fmt(proxy.getX()), fmt(proxy.getY()), fmt(proxy.getZ()), fmt(proxy.getYRot()));
            return false;
        }
        float yawRad = proxy.getYRot() * ((float) Math.PI / 180.0F);
        target.knockback(0.4D, Mth.sin(yawRad), -Mth.cos(yawRad));
        target.hasImpulse = true;
        // 2026-12-21：补原版受击反馈（红色闪红 + 原版受击音效），只广播客户端伤害事件，
        // 不调用 hurt / 不改变实际伤害、击杀与击退逻辑。
        if (proxy.level() instanceof ServerLevel serverLevel) {
            serverLevel.broadcastDamageEvent(target, owner.damageSources().playerAttack(owner));
        }
        proxy.level().playSound(null, target.getX(), target.getEyeY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS,
                1.0F, 0.8F + proxy.getRandom().nextFloat() * 0.4F);
        LOGGER.debug("[performer-melee] knife-push target={}", target.getGameProfile().getName());
        return false;
    }

    /**
     * 球棒命中：完全对齐上游 {@code ServerPlayerEntityMixin} 球棒分支，
     * 仅调用一次 {@code GameUtils.killPlayer}，尊重护甲、弱护甲、疯魔盾与角色免死保护，
     * 绝不用 {@code isAlive()} 二次强杀生成双尸体。
     */
    private static void applyBatHit(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            Player target, int strengthPercent) {
        GameUtils.killPlayer(target, true, owner, GameConstants.DeathReasons.BAT);
        CrosshairaddonsCompat.onAttack(target);
        proxy.level().playSound(null, proxy.blockPosition(), TMMSounds.ITEM_BAT_HIT,
                SoundSource.PLAYERS, 3.0F, 1.0F);
        LOGGER.debug("[performer-melee] bat-hit target={} strength={} eliminated={}",
                target.getGameProfile().getName(), strengthPercent, !GameUtils.isPlayerAliveAndSurvival(target));
    }

    /** 严格仅匹配真球棒，排除实现 HeldLikeBat 的短霰弹枪与假球棒。 */
    private static boolean isBat(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(TMMItems.BAT);
    }

    private static @NotNull String describe(@NotNull ItemStack stack) {
        return stack.isEmpty() ? "empty"
                : String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static @NotNull String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static void performUse(PerformerPlaybackFakePlayer proxy, InteractionHand hand,
            @Nullable BlockHitResult recordedHit) {
        ItemStack held = proxy.getItemInHand(hand);
        if (held.is(TMMItems.KNIFE) || held.is(TMMItems.GRENADE) || held.is(ModItems.SHORT_SHOTGUN)) {
            proxy.swing(hand, true);
            return;
        }
        if (recordedHit != null) {
            InteractionResult result = proxy.gameMode.useItemOn(proxy, proxy.level(), held, hand, recordedHit);
            // 仅在 PASS（未处理）时回退直接方块交互；若方块已明确 FAIL 拒绝则不再二次执行。
            if (result == InteractionResult.PASS) {
                replayBlockInteraction(proxy, hand, held, recordedHit);
            }
            proxy.swing(hand, true);
            return;
        }
        if (!held.isEmpty()) {
            proxy.gameMode.useItem(proxy, proxy.level(), held, hand);
        }
        proxy.swing(hand, true);
    }

    private static void replayBlockInteraction(PerformerPlaybackFakePlayer proxy, InteractionHand hand,
            ItemStack held, BlockHitResult hit) {
        if (held.isEmpty()) {
            proxy.level().getBlockState(hit.getBlockPos()).useWithoutItem(proxy.level(), proxy, hit);
            return;
        }
        held.useOn(new UseOnContext(proxy, hand, hit));
    }

    private static void performRelease(PerformerPlaybackFakePlayer proxy) {
        if (proxy.isUsingItem()) {
            proxy.releaseUsingItem();
        }
    }

    private static boolean performGunShoot(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            PuppeteerBodyEntity puppet, boolean alreadyKilledThisTick) {
        ItemStack held = proxy.getMainHandItem();
        if (held.isEmpty() || !held.is(TMMItemTags.GUNS) || held.is(ModItems.FAKE_REVOLVER)) {
            return false;
        }
        if (proxy.getCooldowns().isOnCooldown(held.getItem())) {
            return false;
        }
        if (held.is(ModItems.SHERIFF_REVOLVER) && !SheriffRevolverItem.isLoaded(held)) {
            return false;
        }
        if (held.is(TMMItems.DERRINGER)
                && Boolean.TRUE.equals(held.getOrDefault(SREDataComponentTypes.USED, false))) {
            return false;
        }
        int range = held.is(TMMItems.DERRINGER)
                ? (int) PerformerConstants.DERRINGER_TARGET_RANGE
                : (int) PerformerConstants.GUN_TARGET_RANGE;
        Player target = alreadyKilledThisTick ? null : findRangedTarget(proxy, range);
        broadcastGunTracer(owner, puppet, proxy, target, GUN_TRACER_FALLBACK_RANGE);
        boolean killed = false;
        if (target != null) {
            GameUtils.killPlayer(target, true, owner, GameConstants.DeathReasons.GUN_SHOT);
            killed = true;
        }
        if (proxy.level() instanceof ServerLevel server) {
            Vec3 muzzle = proxy.getEyePosition().add(proxy.getLookAngle().normalize().scale(0.6D));
            server.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                    2, 0.0D, 0.0D, 0.0D, 0.02D);
        }
        proxy.level().playSound(null, proxy.getX(), proxy.getEyeY(), proxy.getZ(),
                TMMSounds.ITEM_REVOLVER_CLICK, SoundSource.PLAYERS,
                0.5F, 1.0F + proxy.getRandom().nextFloat() * 0.1F);
        proxy.level().playSound(null, proxy.getX(), proxy.getEyeY(), proxy.getZ(),
                TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F, 1.0F);
        int cooldown = GameConstants.ITEM_COOLDOWNS.getOrDefault(held.getItem(),
                GameConstants.ITEM_COOLDOWNS.getOrDefault(TMMItems.REVOLVER, 0));
        if (cooldown > 0) {
            proxy.getCooldowns().addCooldown(held.getItem(), cooldown);
        }
        return killed;
    }

    private static void broadcastGunTracer(@NotNull ServerPlayer owner, @NotNull PuppeteerBodyEntity puppet,
            @NotNull PerformerPlaybackFakePlayer proxy, @Nullable Player target, double fallbackRange) {
        if (!gunTracersEnabled() || !(puppet.level() instanceof ServerLevel)) {
            return;
        }
        Vec3 to = target != null
                ? target.getBoundingBox().getCenter()
                : proxy.getEyePosition().add(proxy.getViewVector(1.0F).normalize().scale(fallbackRange));
        GunTracerS2CPacket packet = new GunTracerS2CPacket(puppet.getId(), to.x, to.y, to.z);
        Collection<ServerPlayer> viewers = PlayerLookup.tracking(puppet);
        for (ServerPlayer viewer : viewers) {
            ServerPlayNetworking.send(viewer, packet);
        }
        if (!viewers.contains(owner)) {
            ServerPlayNetworking.send(owner, packet);
        }
    }

    private static boolean gunTracersEnabled() {
        if (!tracerConfigResolved) {
            resolveTracerConfigReflection();
        }
        if (tracerConfigInstanceMethod == null || tracerConfigField == null) {
            return true;
        }
        try {
            Object config = tracerConfigInstanceMethod.invoke(null);
            if (config == null) {
                return true;
            }
            return tracerConfigField.getBoolean(config);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.debug("Failed to read NoellesRolesConfig.gunTracerEffect", e);
            return true;
        }
    }

    private static void resolveTracerConfigReflection() {
        try {
            Class<?> configClass = Class.forName("org.agmas.noellesroles.config.NoellesRolesConfig");
            tracerConfigInstanceMethod = configClass.getMethod("instance");
            tracerConfigField = configClass.getField("gunTracerEffect");
        } catch (ReflectiveOperationException e) {
            // 只在首次解析失败时告警一次（tracerConfigResolved 已置位），避免逐帧刷屏。
            LOGGER.warn("NoellesRolesConfig.gunTracerEffect unavailable; tracer effect defaults to on", e);
            tracerConfigInstanceMethod = null;
            tracerConfigField = null;
        } finally {
            tracerConfigResolved = true;
        }
    }

    /**
     * 手榴弹 / 粘性雷 / 滞时雷：直接生成归属于真实表演者 {@code owner} 的弹体，
     * 严格复用上游初速、引信与冷却公式，且仅播放一次投掷音效（修复 0 金币归属、双倍音效与粘附自身）。
     */
    private static void performGrenadeThrow(@NotNull ServerPlayer owner,
            @NotNull PerformerPlaybackFakePlayer proxy, @NotNull PerformerRecordedAction action) {
        if (!(proxy.level() instanceof ServerLevel level)) {
            return;
        }
        if (GrenadeItem.isAnyGrenadeOnCooldown(proxy)) {
            return;
        }
        InteractionHand hand = action.hand == null ? InteractionHand.MAIN_HAND : action.hand;
        ItemStack held = proxy.getItemInHand(hand);
        if (held.is(TMMItems.STICKY_GRENADE)) {
            int charge = Math.max(0, Math.min(StickyGrenadeItem.MAX_CHARGE_TIME, action.chargeTicks));
            StickyGrenadeEntity grenade = new StickyGrenadeEntity(TMMEntities.STICKY_GRENADE, level);
            grenade.setOwner(owner);
            grenade.setPosRaw(proxy.getX(), proxy.getEyeY() - 0.1D, proxy.getZ());
            float velocity = 0.35F + 0.65F * (float) charge / (float) StickyGrenadeItem.MAX_CHARGE_TIME;
            grenade.shootFromRotation(proxy, proxy.getXRot(), proxy.getYRot(), 0.0F, velocity, 1.0F);
            level.addFreshEntity(grenade);
            level.playSound(null, proxy.getX(), proxy.getY(), proxy.getZ(),
                    TMMSounds.ITEM_GRENADE_THROW, SoundSource.NEUTRAL,
                    0.5F, 0.8F + (level.random.nextFloat() - 0.5F) * 0.1F);
            GrenadeItem.addGrenadeCooldown(proxy);
            return;
        }
        if (held.is(TMMItems.TIMED_GRENADE)) {
            int charge = Math.max(0, Math.min(TimedGrenadeItem.FUSE_TICKS, action.chargeTicks));
            int remainingFuse = Math.max(0, TimedGrenadeItem.FUSE_TICKS - charge);
            TimedGrenadeEntity grenade = new TimedGrenadeEntity(TMMEntities.TIMED_GRENADE, level);
            grenade.setOwner(owner);
            grenade.setPosRaw(proxy.getX(), proxy.getEyeY() - 0.1D, proxy.getZ());
            grenade.setFuseTicks(remainingFuse);
            grenade.shootFromRotation(proxy, proxy.getXRot(), proxy.getYRot(), 0.0F, 0.7F, 0.8F);
            level.addFreshEntity(grenade);
            level.playSound(null, proxy.getX(), proxy.getY(), proxy.getZ(),
                    TMMSounds.ITEM_GRENADE_THROW, SoundSource.NEUTRAL,
                    0.5F, 1.2F + (level.random.nextFloat() - 0.5F) * 0.1F);
            GrenadeItem.addGrenadeCooldown(proxy);
            return;
        }
        int charge = Math.max(0, Math.min(GrenadeItem.MAX_CHARGE_TIME, action.chargeTicks));
        GrenadeEntity grenade = new GrenadeEntity(TMMEntities.GRENADE, level);
        grenade.setItem(new ItemStack(TMMItems.GRENADE));
        grenade.setOwner(owner);
        grenade.setPosRaw(proxy.getX(), proxy.getEyeY() - 0.1D, proxy.getZ());
        float velocity = 0.4F + 0.75F * (float) charge / (float) GrenadeItem.MAX_CHARGE_TIME;
        grenade.shootFromRotation(proxy, proxy.getXRot(), proxy.getYRot(), 0.0F, velocity, 1.0F);
        level.addFreshEntity(grenade);

        level.playSound(null, proxy.getX(), proxy.getY(), proxy.getZ(),
                TMMSounds.ITEM_GRENADE_THROW, SoundSource.NEUTRAL,
                0.5F, 1.0F + (level.random.nextFloat() - 0.5F) * 0.1F);
        GrenadeItem.addGrenadeCooldown(proxy);
    }

    /**
     * 短霰弹枪：严格校验蓄力 >= 4 tick 且代理不在 30s 冷却中，复刻上游 35° 扇面判定、
     * 粒子与音效，并将击杀归属真实表演者 {@code owner}（排除 {@code owner} 本人防止皮套自杀）。
     */
    private static boolean performShotgunFire(@NotNull ServerPlayer owner,
            @NotNull PerformerPlaybackFakePlayer proxy,
            @NotNull PerformerRecordedAction action,
            boolean alreadyKilledThisTick) {
        if (!(proxy.level() instanceof ServerLevel level)) {
            return false;
        }
        if (action.chargeTicks < SHOTGUN_MIN_CHARGE_TICKS) {
            return false;
        }
        if (proxy.getCooldowns().isOnCooldown(ModItems.SHORT_SHOTGUN)) {
            return false;
        }

        double chargeProgress = Math.min(1.0D, Math.max(0.0D,
                (double) (action.chargeTicks - SHOTGUN_MIN_CHARGE_TICKS)
                        / (SHOTGUN_MAX_CHARGE_TICKS - SHOTGUN_MIN_CHARGE_TICKS)));
        double killRange = SHOTGUN_MIN_KILL_RANGE + (SHOTGUN_MAX_KILL_RANGE - SHOTGUN_MIN_KILL_RANGE) * chargeProgress;

        level.playSound(null, proxy.blockPosition(), NRSounds.SHOTGUN_FIRE, SoundSource.PLAYERS, 1.0F, 1.0F);
        spawnShotgunParticles(level, proxy, killRange);

        boolean killedAny = false;
        Vec3 look = proxy.getLookAngle();
        Vec3 l2 = new Vec3(look.x, 0.0D, look.z);
        double llen = Math.sqrt(l2.x * l2.x + l2.z * l2.z);
        if (llen > 0.0D) {
            Vec3 nlook = l2.scale(1.0D / llen);
            double cosHalfAngle = Math.cos(Math.toRadians(SHOTGUN_FAN_HALF_ANGLE_DEG));
            Set<Integer> processed = new HashSet<>();
            if (!alreadyKilledThisTick) {
                killedAny = applyShotgunFan(level, owner, proxy, nlook, cosHalfAngle, 0.0D, killRange, true, processed);
            }
            if (killRange >= SHOTGUN_KNOCKBACK_UNLOCK_RANGE) {
                applyShotgunFan(level, owner, proxy, nlook, cosHalfAngle,
                        killRange, killRange + SHOTGUN_KNOCKBACK_EXTENSION, false, processed);
            }
        }
        proxy.getCooldowns().addCooldown(ModItems.SHORT_SHOTGUN, SHOTGUN_COOLDOWN_TICKS);
        return killedAny;
    }

    private static boolean applyShotgunFan(ServerLevel level, ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            Vec3 nlook, double cosHalfAngle, double minRange, double maxRange, boolean lethal,
            Set<Integer> processed) {
        int pBlockX = proxy.blockPosition().getX();
        int pBlockY = proxy.blockPosition().getY();
        int pBlockZ = proxy.blockPosition().getZ();
        int blockRange = (int) Math.ceil(maxRange);
        boolean killedAny = false;

        for (int dx = -blockRange; dx <= blockRange; dx++) {
            for (int dz = -blockRange; dz <= blockRange; dz++) {
                int bx = pBlockX + dx;
                int bz = pBlockZ + dz;
                if (dx * nlook.x + dz * nlook.z <= 0.1D) {
                    continue;
                }
                if (!isBlockInFan(bx, bz, proxy.getX(), proxy.getZ(), nlook, cosHalfAngle, maxRange)) {
                    continue;
                }
                if (minRange > 0.0D
                        && isBlockInFan(bx, bz, proxy.getX(), proxy.getZ(), nlook, cosHalfAngle, minRange)) {
                    continue;
                }
                AABB tileBox = new AABB(bx, pBlockY - 1, bz, bx + 1, pBlockY + 2, bz + 1);
                List<Player> tilePlayers = level.getEntitiesOfClass(Player.class, tileBox,
                        p -> p != proxy && !p.getUUID().equals(owner.getUUID())
                                && GameUtils.isPlayerAliveAndSurvival(p));
                for (Player target : tilePlayers) {
                    if (processed.contains(target.getId())
                            || !hasLineOfSight(level, proxy, proxy.getEyePosition(), target.getEyePosition())) {
                        continue;
                    }
                    processed.add(target.getId());
                    if (lethal) {
                        GameUtils.killPlayer(target, true, owner, Noellesroles.id("short_shotgun"));
                        killedAny = true;
                    } else {
                        target.hurt(owner.damageSources().playerAttack(owner), 1.0F);
                        target.knockback(0.5F, proxy.getX() - target.getX(), proxy.getZ() - target.getZ());
                        target.hasImpulse = true;
                    }
                }
            }
        }
        return killedAny;
    }

    private static boolean isBlockInFan(int bx, int bz, double playerX, double playerZ,
            Vec3 nlook, double cosHalfAngle, double maxRange) {
        double[][] checkPoints = {
                {bx, bz}, {bx + 1.0D, bz}, {bx, bz + 1.0D}, {bx + 1.0D, bz + 1.0D}, {bx + 0.5D, bz + 0.5D}
        };
        for (double[] point : checkPoints) {
            double dx = point[0] - playerX;
            double dz = point[1] - playerZ;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist == 0.0D || dist > maxRange) {
                continue;
            }
            if (nlook.x * (dx / dist) + nlook.z * (dz / dist) >= cosHalfAngle) {
                return true;
            }
        }
        return false;
    }

    private static void spawnShotgunParticles(ServerLevel serverLevel, Player proxy, double killRange) {
        Vec3 look = proxy.getLookAngle();
        double startX = proxy.getX() + look.x * 0.5D;
        double startY = proxy.getY() + proxy.getEyeHeight() * 0.5D;
        double startZ = proxy.getZ() + look.z * 0.5D;
        for (int i = 0; i < 15; i++) {
            double speed = 0.15D + serverLevel.random.nextDouble() * 0.1D;
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    startX + (serverLevel.random.nextDouble() - 0.5D) * 0.3D,
                    startY + (serverLevel.random.nextDouble() - 0.5D) * 0.3D,
                    startZ + (serverLevel.random.nextDouble() - 0.5D) * 0.3D,
                    1,
                    look.x * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                    look.y * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                    look.z * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                    0.02D);
        }
        Vec3 horizontalLook = new Vec3(look.x, 0.0D, look.z);
        double lookLen = horizontalLook.length();
        if (lookLen <= 0.0D) {
            return;
        }
        Vec3 nlook = horizontalLook.scale(1.0D / lookLen);
        spawnFanParticles(serverLevel, proxy, nlook, 0.4D, killRange, ParticleTypes.FLAME, 0.02D);
        if (killRange >= SHOTGUN_KNOCKBACK_UNLOCK_RANGE) {
            spawnFanParticles(serverLevel, proxy, nlook, killRange,
                    killRange + SHOTGUN_KNOCKBACK_EXTENSION, ParticleTypes.SMOKE, 0.01D);
        }
    }

    private static void spawnFanParticles(ServerLevel level, Player proxy, Vec3 nlook,
            double minRange, double maxRange, ParticleOptions particle, double speed) {
        double y = proxy.getY() + 0.85D;
        for (double dist = minRange; dist <= maxRange + 0.001D; dist += 0.35D) {
            for (double angle = -SHOTGUN_FAN_HALF_ANGLE_DEG; angle <= SHOTGUN_FAN_HALF_ANGLE_DEG + 0.001D; angle += 7.0D) {
                double rad = Math.toRadians(angle);
                double cos = Math.cos(rad);
                double sin = Math.sin(rad);
                double dx = nlook.x * cos - nlook.z * sin;
                double dz = nlook.x * sin + nlook.z * cos;
                double x = proxy.getX() + dx * dist + (level.random.nextDouble() - 0.5D) * 0.12D;
                double z = proxy.getZ() + dz * dist + (level.random.nextDouble() - 0.5D) * 0.12D;
                level.sendParticles(particle, x, y, z, 1, 0.03D, 0.02D, 0.03D, speed);
            }
        }
    }

    private static boolean performStab(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            ResourceLocation deathReason, boolean alreadyKilledThisTick) {
        if (alreadyKilledThisTick) {
            return false;
        }
        Player target = findMeleeTarget(proxy, PerformerConstants.MELEE_TARGET_RANGE);
        if (target == null) {
            return false;
        }
        GameUtils.killPlayer(target, true, owner, deathReason);
        proxy.level().playSound(null, target.getX(), target.getEyeY(), target.getZ(),
                TMMSounds.ITEM_KNIFE_STAB, SoundSource.PLAYERS, 1.0F, 1.0F);
        proxy.swing(InteractionHand.MAIN_HAND, true);
        return true;
    }

    private static void performKnockback(PerformerPlaybackFakePlayer proxy) {
        Player target = findMeleeTarget(proxy, PerformerConstants.MELEE_TARGET_RANGE);
        if (target != null) {
            Vec3 look = proxy.getLookAngle().normalize().scale(0.9D);
            target.push(look.x, 0.35D, look.z);
            target.hasImpulse = true;
        }
        proxy.swing(InteractionHand.MAIN_HAND, true);
    }

    private static boolean performSniperShoot(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            PuppeteerBodyEntity puppet, boolean alreadyKilledThisTick) {
        if (!proxy.getMainHandItem().is(TMMItems.SNIPER_RIFLE)
                || proxy.getCooldowns().isOnCooldown(TMMItems.SNIPER_RIFLE)) {
            return false;
        }
        Player target = alreadyKilledThisTick ? null : findRangedTarget(proxy, 40.0D);
        broadcastGunTracer(owner, puppet, proxy, target, SNIPER_TRACER_FALLBACK_RANGE);
        boolean killed = false;
        if (target != null) {
            GameUtils.killPlayer(target, true, owner, GameConstants.DeathReasons.SNIPER_RIFLE);
            killed = true;
        }
        proxy.level().playSound(null, proxy.getX(), proxy.getEyeY(), proxy.getZ(),
                TMMSounds.ITEM_SNIPER_RIFLE_SHOOT, SoundSource.MASTER, 10.0F, 1.0F);
        int cd = GameConstants.ITEM_COOLDOWNS.getOrDefault(TMMItems.SNIPER_RIFLE, 0);
        if (cd > 0) {
            proxy.getCooldowns().addCooldown(TMMItems.SNIPER_RIFLE, cd);
        }
        return killed;
    }

    private static @Nullable Player findMeleeTarget(@NotNull PerformerPlaybackFakePlayer proxy, double range) {
        return findRayTarget(proxy, range, TARGET_RAY_INFLATE);
    }

    private static @Nullable Player findRangedTarget(@NotNull PerformerPlaybackFakePlayer proxy, double range) {
        return findRayTarget(proxy, range, GUN_RAY_INFLATE);
    }

    /**
     * 统一射线索敌：真实射线与玩家膨胀包围盒求交，并通过 {@link ClipContext.Block#COLLIDER}
     * 校验方块视线遮挡，杜绝穿墙/隔门自动锁杀。
     */
    private static @Nullable Player findRayTarget(@NotNull PerformerPlaybackFakePlayer proxy,
            double range, double inflate) {
        Vec3 eye = proxy.getEyePosition();
        Vec3 look = proxy.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        Level level = proxy.level();

        // 先对世界碰撞方块做射线裁剪，把最远有效射程截断到第一个实心方块表面。
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, proxy));
        double maxDistSq = blockHit.getType() == BlockHitResult.Type.MISS
                ? range * range
                : eye.distanceToSqr(blockHit.getLocation()) + 1e-4D;
        Vec3 effectiveEnd = blockHit.getType() == BlockHitResult.Type.MISS ? end : blockHit.getLocation();

        AABB search = new AABB(eye, effectiveEnd).inflate(1.0D);
        List<Player> candidates = level.getEntitiesOfClass(Player.class, search);
        Player best = null;
        double bestDistSq = maxDistSq;
        for (Player player : candidates) {
            if (player == proxy || player.getUUID().equals(proxy.getMagicianOwnerUuid())) {
                continue;
            }
            if (!GameUtils.isPlayerAliveAndSurvival(player)) {
                continue;
            }
            Optional<Vec3> hit = player.getBoundingBox().inflate(inflate).clip(eye, effectiveEnd);
            if (hit.isEmpty()) {
                continue;
            }
            double distSq = hit.get().distanceToSqr(eye);
            if (distSq < bestDistSq && hasLineOfSight(level, proxy, eye, hit.get())) {
                bestDistSq = distSq;
                best = player;
            }
        }
        return best;
    }

    private static boolean hasLineOfSight(@NotNull Level level, @NotNull Entity viewer,
            @NotNull Vec3 from, @NotNull Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        if (hit.getType() == BlockHitResult.Type.MISS) {
            return true;
        }
        return from.distanceToSqr(hit.getLocation()) >= from.distanceToSqr(to) - 1e-4D;
    }
}
