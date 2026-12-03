package com.fengliang;

import com.fengliang.client.MushroomGrowerInstinctColor;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 蘑菇孢子种出来的「成长中的蘑菇」。
 *
 * <p>用户 2026-12-01 口径：0→1、1→2 各 15 秒（种下到成熟共 30 秒），共 0/1/2 三档 ——
 * <ol>
 *   <li>阶段 0：不显示、无法破坏；</li>
 *   <li>阶段 1：显示为红色蘑菇、可被任意玩家破坏；</li>
 *   <li>阶段 2：显示为绯红菌、可被任意玩家破坏；被杀手阵营破坏时破坏者随机获得一只蘑菇，
 *       非杀手阵营破坏则什么都不返还。</li>
 * </ol>
 * 成熟后可右键采摘：杀手阵营（含养菇人本人）得到随机蘑菇，非杀手阵营「白采掉」不给东西，
 * 冒险模式玩家左右键一律按破坏处理、零返还。每次给 1 个随机蘑菇（用户 2026-12-02 概率表：
 * 见手青 35% / 毒蘑菇 5% / 未知蘑菇 30% / 孢子菇 30%），3 次后消失。
 *
 * <p>附近 3 格内有<b>未骷髅化</b>的尸体时生长速度翻倍（每 20 tick 检测一次尸体，
 * 中间 tick 复用结论），且每进入下一阶段会把该尸体直接
 * {@code setCorrupted(true)}（上游 {@code PlayerSkeletonEntityModel} 就是它的渲染）。
 *
 * <p>为什么用实体而不是方块：上游透视白名单 {@code SREClient.getCachedInstinctHighlight}
 * 只处理实体，方块根本不进这条链路；做成实体后只需要一个 HEAD 注入就能让养菇人看见它。
 * 实体自带 NBT，区块卸载/重登不会丢阶段与剩余采摘次数。
 */
public class GrowingMushroomEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_STAGE =
            SynchedEntityData.defineId(GrowingMushroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PICKS =
            SynchedEntityData.defineId(GrowingMushroomEntity.class, EntityDataSerializers.INT);
    /**
     * 种植者 UUID。<b>必须同步</b>：客户端要知道「这株是不是本机玩家种的」，
     * 才能只给种植者画透视描边（{@link #isCurrentlyGlowing()} / {@link #getTeamColor()}）。
     */
    private static final EntityDataAccessor<Optional<UUID>> DATA_PLANTED_BY =
            SynchedEntityData.defineId(GrowingMushroomEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    /** 当前阶段已经过的 tick（服务端权威）。 */
    private int stageTicks;
    /** 本阶段是否吃到过尸体加速：决定这一阶段结束时要不要消耗一具尸体。 */
    private boolean stageHadCorpse;
    /**
     * 上一次尸体检测的结论：附近是否有可加速的未骷髅化尸体。
     *
     * <p>用户 2026-12-02 12:32 要求「不用每 tick 检查，改为每 20 tick 一次」，
     * 所以中间 tick 复用这个结论，加速仍是逐 tick ×2，只是判定粒度变成 1 秒。
     */
    private boolean corpseBoost;
    /** 距离下次尸体检测的 tick 计数；初值取 {@code INTERVAL - 1} 让种下后第一 tick 就检测一次。 */
    private int corpseCheckTick = MushroomConstants.CORPSE_CHECK_INTERVAL - 1;

    public GrowingMushroomEntity(EntityType<? extends GrowingMushroomEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.blocksBuilding = false;
    }

    public static GrowingMushroomEntity create(Level level, double x, double y, double z, Player planter) {
        GrowingMushroomEntity mushroom = new GrowingMushroomEntity(FengLiangEntities.GROWING_MUSHROOM, level);
        mushroom.setPos(x, y, z);
        mushroom.setPlantedBy(planter);
        return mushroom;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_STAGE, 0);
        builder.define(DATA_PICKS, MushroomConstants.MAX_PICKS);
        builder.define(DATA_PLANTED_BY, Optional.empty());
    }

    // ------------------------------------------------------------------ 状态

    public int getStage() {
        return this.entityData.get(DATA_STAGE);
    }

    private void setStage(int stage) {
        this.entityData.set(DATA_STAGE, Math.max(0, Math.min(MushroomConstants.MAX_STAGE, stage)));
    }

    public int getPicks() {
        return this.entityData.get(DATA_PICKS);
    }

    private void setPicks(int picks) {
        this.entityData.set(DATA_PICKS, Math.max(0, picks));
    }

    public boolean isRipe() {
        return getStage() >= MushroomConstants.MAX_STAGE;
    }

    public UUID getPlantedBy() {
        return this.entityData.get(DATA_PLANTED_BY).orElse(null);
    }

    public void setPlantedBy(Player planter) {
        this.entityData.set(DATA_PLANTED_BY,
                Optional.ofNullable(planter == null ? null : planter.getUUID()));
    }

    private void setPlantedByUuid(@Nullable UUID uuid) {
        this.entityData.set(DATA_PLANTED_BY, Optional.ofNullable(uuid));
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (isRipe()) {
            // 成熟后不再生长，但仍保留实体等待采摘 / 破坏。
            return;
        }
        // 用户 2026-12-02 12:32：不再每 tick 检索实体，每 20 tick 查一次，中间 tick 用缓存结论。
        if (++this.corpseCheckTick >= MushroomConstants.CORPSE_CHECK_INTERVAL) {
            this.corpseCheckTick = 0;
            refreshCorpseBoost();
        }
        this.stageTicks += this.corpseBoost ? MushroomConstants.GROWTH_MULTIPLIER_NEAR_CORPSE : 1;
        if (this.stageTicks < MushroomConstants.STAGE_TICKS) {
            return;
        }
        this.stageTicks = 0;
        setStage(getStage() + 1);
        // 用户 2026-12-02 口径：每进入下一个阶段消耗一具尸体（变骷髅）；
        // 只有这一阶段确实吃到过加速才消耗，没尸体的阶段不凭空扣尸体。
        if (this.stageHadCorpse) {
            corruptNearbyCorpse();
            this.stageHadCorpse = false;
        }
        // 刚消耗掉的那具已经变骷髅，立刻重测一次，避免把旧结论带进下一阶段。
        refreshCorpseBoost();
        if (isRipe()) {
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        getX(), getY() + 0.4, getZ(), 8, 0.3, 0.3, 0.3, 0.01);
            }
        }
    }

    /**
     * 重测「附近是否有可加速的未骷髅化尸体」，并把结论缓存到 {@link #corpseBoost}。
     *
     * <p>只在每 {@link MushroomConstants#CORPSE_CHECK_INTERVAL} tick 与阶段推进时调用，
     * 取代原来的每 tick {@code getEntitiesOfClass}。
     */
    private void refreshCorpseBoost() {
        this.corpseBoost = nearbyFreshCorpse() != null;
        if (this.corpseBoost) {
            this.stageHadCorpse = true;
        }
    }

    private PlayerBodyEntity nearbyFreshCorpse() {
        List<PlayerBodyEntity> bodies = this.level().getEntitiesOfClass(
                PlayerBodyEntity.class,
                getBoundingBox().inflate(MushroomConstants.CORPSE_RADIUS),
                body -> !body.isCorrupted());
        return bodies.isEmpty() ? null : bodies.get(0);
    }

    /** 成熟瞬间把附近那具尸体快进到骷髅状态。 */
    private void corruptNearbyCorpse() {
        PlayerBodyEntity body = nearbyFreshCorpse();
        if (body != null) {
            body.setCorrupted(true);
        }
    }

    // ------------------------------------------------------------------ 交互

    /**
     * 右键交互。
     *
     * <p>用户 2026-12-02 14:12 最终口径（推翻了 13:44 的「冒险模式左右键都算破坏」）：
     * <ul>
     *   <li><b>成熟 + 杀手阵营</b>（含养菇人本人）右键 = <b>采摘</b>，按概率表得到一只随机蘑菇，
     *       冒险模式 / 生存模式<b>都算</b>——这是本轮修正的核心；</li>
     *   <li>其余冒险模式右键（含非杀手点成熟的、任何人点未成熟的）= <b>破坏</b>，整株消失、零返还；</li>
     *   <li>生存模式 + 非杀手右键成熟 = <b>白采掉</b>：扣次数、回阶段 0，什么都不给。</li>
     * </ul>
     *
     * <p><b>为什么采集要排在 {@code mayBuild} 之前</b>：上游 {@code GameUtils.initializeGame}
     * 开局把所有活人切成 <b>冒险模式</b>（{@code GameType.ADVENTURE}），对局里
     * {@code mayBuild} 恒为 {@code false}。旧顺序先判 {@code mayBuild} → 直接 {@code breakDown()}，
     * 于是「右键永远拿不到蘑菇、整株被点没、剩下两次采摘也没了」。
     *
     * <p>左键（{@link #hurt}）按用户 14:12 选择维持不变：冒险模式一律零返还破坏。
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (getStage() <= 0) {
            return InteractionResult.PASS;
        }
        // ① 采集优先：成熟 + 杀手阵营，冒险模式也照给。
        if (isRipe() && getPicks() > 0 && MushroomConstants.isKillerTeam(player)) {
            ItemStack loot = MushroomItems.randomMushroom(this.random);
            if (!player.addItem(loot)) {
                player.drop(loot, false);
            }
            this.level().playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
            consumePick();
            return InteractionResult.CONSUME;
        }
        // ② 冒险模式：右键 = 破坏，零返还。
        if (!player.getAbilities().mayBuild) {
            breakDown(player);
            return InteractionResult.CONSUME;
        }
        // ③ 生存模式，未成熟 / 次数耗尽：无反应。
        if (!isRipe() || getPicks() <= 0) {
            return InteractionResult.PASS;
        }
        // ④ 生存模式 + 非杀手：白采掉。
        consumePick();
        return InteractionResult.CONSUME;
    }

    /**
     * 消耗一次采摘次数：还有余次则回到阶段 0 重新生长，用完则消失。
     *
     * <p>用户 2026-12-02 更正：采一次就回到阶段 0，重新走完 30 秒两次生长才能再采；
     * 不是连点一次采完 3 个。共 3 个生长周期，第 3 次采完消失。
     */
    private void consumePick() {
        setPicks(getPicks() - 1);
        if (getPicks() <= 0) {
            discard();
            return;
        }
        setStage(0);
        this.stageTicks = 0;
        this.stageHadCorpse = false;
        // 采完重新长，让下一个 tick 立刻重测一次尸体，而不是等满 20 tick。
        this.corpseCheckTick = MushroomConstants.CORPSE_CHECK_INTERVAL - 1;
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    getX(), getY() + 0.3, getZ(), 6, 0.25, 0.25, 0.25, 0.01);
        }
    }

    /**
     * 左键破坏。
     *
     * <p>用户 2026-12-02 选定「仅玩家左键可破坏」：火焰、爆炸、摔落等环境伤害一律不生效，
     * 避免蘑菇被路过的东西顺手烧掉。阶段 0 不可破坏（「不显示，无法破坏」）。
     *
     * <p>用户 2026-12-02 13:39 更正：<b>任何阶段都可以被非杀手阵营破坏</b>（不再只限成熟）；
     * 非杀手阵营破坏后<b>什么都不返还</b>，只通知种植者。只有「生存模式 + 杀手阵营 +
     * 成熟阶段」才额外给一只随机蘑菇；冒险模式的左键一律按破坏处理、零返还。
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return false;
        }
        if (!(source.getEntity() instanceof Player attacker)) {
            return false;
        }
        // 用户 2026-12-02：同一位置有多株时，左键只打掉「成熟度最高」的那一株，
        // 低阶段的不会被顺手带走。点中低阶段蘑菇时把这一击转交给最高的那一株。
        GrowingMushroomEntity highest = highestNearbyMushroom();
        if (highest != this) {
            return highest.hurt(source, amount);
        }
        if (getStage() <= 0) {
            return false;
        }
        // 冒险模式左键 = 破坏，零返还。
        if (!attacker.getAbilities().mayBuild) {
            breakDown(attacker);
            return true;
        }
        // 只有「杀手阵营 + 已成熟」才给蘑菇；其余一律零返还。
        if (isRipe() && MushroomConstants.isKillerTeam(attacker)) {
            ItemStack loot = MushroomItems.randomMushroom(this.random);
            if (!attacker.addItem(loot)) {
                attacker.drop(loot, false);
            }
        }
        breakDown(attacker);
        return true;
    }

    /**
     * 破坏收尾：粒子 + 音效 + 通知种植者 + 移除实体，<b>不返还任何物品</b>。
     *
     * @param breaker 破坏者；若就是种植者本人则不重复弹提示
     */
    private void breakDown(Player breaker) {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    getX(), getY() + 0.3, getZ(), 10, 0.25, 0.25, 0.25, 0.02);
        }
        this.level().playSound(null, blockPosition(), SoundEvents.FUNGUS_BREAK, SoundSource.BLOCKS, 0.7F, 1.0F);
        UUID planter = getPlantedBy();
        if (planter == null || breaker == null || !planter.equals(breaker.getUUID())) {
            notifyPlanter();
        }
        discard();
    }

    /** 通知种植者「你的蘑菇被破坏了」；只发给本人，不暴露破坏者身份。 */
    private void notifyPlanter() {
        UUID planter = getPlantedBy();
        if (planter == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(planter);
        if (owner != null) {
            owner.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("message.fengliang.mushroom.destroyed"), true);
        }
    }

    /**
     * 同位置附近成熟度最高的蘑菇（含自己）。
     *
     * <p>用户 2026-12-02 口径：多株叠在一起时，左键只打掉成熟度最高的那一株；
     * 点中低阶段的那株会把这一击转交给最高的那株。
     */
    private GrowingMushroomEntity highestNearbyMushroom() {
        List<GrowingMushroomEntity> nearby = this.level().getEntitiesOfClass(
                GrowingMushroomEntity.class, getBoundingBox().inflate(1.5));
        GrowingMushroomEntity best = this;
        for (GrowingMushroomEntity other : nearby) {
            if (other.getStage() > best.getStage()) {
                best = other;
            }
        }
        return best;
    }

    /** 采完 / 被打掉时把名额退回给种植者（区块卸载不走这里，名额不会凭空释放）。 */
    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) {
            MushroomPlantTracker.unregister(getPlantedBy(), getUUID(),
                    MushroomPlantTracker.Category.SPORE);
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        // 用户 2026-12-02 选定：阶段 0「彻底不可交互」—— 没长出来之前既点不到也打不到，
        // 避免玩家点空气被白吞一次右键。
        return getStage() > 0;
    }

    // ------------------------------------------------------------------ 透视

    /**
     * 让养菇人开直觉透视时能看见自己种的蘑菇。
     *
     * <p><b>为什么必须自己覆写这两条</b>：上游描边的真正闸门是
     * {@code LevelRenderer.renderLevel} 里的
     * {@code if (shouldShowEntityOutlines() && minecraft.shouldEntityAppearGlowing(entity))}，
     * 而 {@code Minecraft.shouldEntityAppearGlowing} 第一句就是 {@code entity.isCurrentlyGlowing()}。
     * 也就是说<b>光有颜色不会画任何东西，实体必须先「发光」</b>；颜色只在发光分支里由
     * {@code entity.getTeamColor()} 取。上游 {@code SREClient.getCachedInstinctHighlight}
     * 是硬编码 instanceof 白名单，我们的实体进不去，返回空 → 走
     * {@code WorldRendererMixin} 的 {@code orElse(原值)} 回落，正好回落到这里覆写的颜色。
     */
    @Override
    public boolean isCurrentlyGlowing() {
        if (this.level().isClientSide && MushroomGrowerInstinctColor.shouldOutline(this)) {
            return true;
        }
        return super.isCurrentlyGlowing();
    }

    @Override
    public int getTeamColor() {
        if (this.level().isClientSide && MushroomGrowerInstinctColor.shouldOutline(this)) {
            return MushroomGrowerInstinctColor.MUSHROOM_OUTLINE_COLOR;
        }
        return super.getTeamColor();
    }

    @Override
    public boolean isAttackable() {
        return getStage() > 0;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64.0 * 64.0;
    }

    // ------------------------------------------------------------------ 存档

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Stage", getStage());
        tag.putInt("StageTicks", this.stageTicks);
        tag.putInt("Picks", getPicks());
        UUID planter = getPlantedBy();
        if (planter != null) {
            tag.putUUID("PlantedBy", planter);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setStage(tag.getInt("Stage"));
        this.stageTicks = tag.getInt("StageTicks");
        setPicks(tag.contains("Picks") ? tag.getInt("Picks") : MushroomConstants.MAX_PICKS);
        setPlantedByUuid(tag.hasUUID("PlantedBy") ? tag.getUUID("PlantedBy") : null);
        // 重载后第一 tick 就重测尸体，不沿用旧缓存。
        this.corpseBoost = false;
        this.corpseCheckTick = MushroomConstants.CORPSE_CHECK_INTERVAL - 1;
    }
}
