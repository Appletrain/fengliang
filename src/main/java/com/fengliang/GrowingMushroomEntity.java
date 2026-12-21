package com.fengliang;

import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import java.util.function.Predicate;

/**
 * 蘑菇孢子种出来的「成长中的蘑菇」（纯公共实体，零客户端包导入）。
 *
 * <p>描边判定由客户端入口注册，专用服和集成服的逻辑服务端都只读原版状态。
 */
public class GrowingMushroomEntity extends Entity {

    private static Predicate<GrowingMushroomEntity> clientOutline = mushroom -> false;
    private static int clientOutlineColor;

    public static void registerClientOutline(Predicate<GrowingMushroomEntity> predicate, int color) {
        clientOutline = predicate;
        clientOutlineColor = color;
    }

    private boolean hasClientOutline() {
        return level().isClientSide && clientOutline.test(this);
    }

    @Override
    public boolean isCurrentlyGlowing() {
        return hasClientOutline() || super.isCurrentlyGlowing();
    }

    @Override
    public int getTeamColor() {
        return hasClientOutline() ? clientOutlineColor : super.getTeamColor();
    }

    private static final EntityDataAccessor<Integer> DATA_STAGE =
            SynchedEntityData.defineId(GrowingMushroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PICKS =
            SynchedEntityData.defineId(GrowingMushroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_PLANTED_BY =
            SynchedEntityData.defineId(GrowingMushroomEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private int stageTicks;
    private boolean corpseBoost;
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

    public @Nullable UUID getPlantedBy() {
        return this.entityData.get(DATA_PLANTED_BY).orElse(null);
    }

    public void setPlantedBy(Player planter) {
        this.entityData.set(DATA_PLANTED_BY,
                Optional.ofNullable(planter == null ? null : planter.getUUID()));
    }

    private void setPlantedByUuid(@Nullable UUID uuid) {
        this.entityData.set(DATA_PLANTED_BY, Optional.ofNullable(uuid));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (isRipe()) {
            return;
        }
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
        if (isRipe()) {
            // 成熟时才吸走一具尸体变成骷髅；生长全程只要有未腐尸体就保持双倍速（一具即可 90s→45s）。
            corruptNearbyCorpse();
        }
        refreshCorpseBoost();
        if (isRipe() && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    getX(), getY() + 0.4, getZ(), 8, 0.3, 0.3, 0.3, 0.01);
        }
    }

    private void refreshCorpseBoost() {
        this.corpseBoost = nearbyFreshCorpse() != null;
    }

    private PlayerBodyEntity nearbyFreshCorpse() {
        List<PlayerBodyEntity> bodies = this.level().getEntitiesOfClass(
                PlayerBodyEntity.class,
                getBoundingBox().inflate(MushroomConstants.CORPSE_RADIUS),
                body -> !body.isCorrupted());
        return bodies.isEmpty() ? null : bodies.get(0);
    }

    private void corruptNearbyCorpse() {
        PlayerBodyEntity body = nearbyFreshCorpse();
        if (body != null) {
            body.setCorrupted(true);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        return switch (MushroomConstants.decideMushroomRightClick(
                getStage(), getPicks(), MushroomConstants.isKillerTeam(player), player.getAbilities().mayBuild)) {
            case PASS -> InteractionResult.PASS;
            case PICK -> {
                ItemStack loot = MushroomItems.randomMushroom(this.random, nearbyFreshCorpse() != null);
                if (!player.addItem(loot)) {
                    player.drop(loot, false);
                }
                this.level().playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
                consumePick();
                yield InteractionResult.CONSUME;
            }
            case BREAK -> {
                breakDown(player);
                yield InteractionResult.CONSUME;
            }
            case WASTE_PICK -> {
                consumePick();
                yield InteractionResult.CONSUME;
            }
        };
    }

    private void consumePick() {
        setPicks(getPicks() - 1);
        if (getPicks() <= 0) {
            discard();
            return;
        }
        setStage(0);
        this.stageTicks = 0;
        this.corpseCheckTick = MushroomConstants.CORPSE_CHECK_INTERVAL - 1;
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    getX(), getY() + 0.3, getZ(), 6, 0.25, 0.25, 0.25, 0.01);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return false;
        }
        if (!(source.getEntity() instanceof Player attacker)) {
            return false;
        }
        GrowingMushroomEntity highest = highestNearbyMushroom();
        if (highest != this) {
            return highest.hurt(source, amount);
        }
        if (getStage() <= 0) {
            return false;
        }
        if (!attacker.getAbilities().mayBuild) {
            breakDown(attacker);
            return true;
        }
        if (isRipe() && MushroomConstants.isKillerTeam(attacker)) {
            ItemStack loot = MushroomItems.randomMushroom(this.random, nearbyFreshCorpse() != null);
            if (!attacker.addItem(loot)) {
                attacker.drop(loot, false);
            }
        }
        breakDown(attacker);
        return true;
    }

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

    private void notifyPlanter() {
        UUID planter = getPlantedBy();
        if (planter == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(planter);
        if (owner != null) {
            owner.displayClientMessage(Component.translatable("message.fengliang.mushroom.destroyed"), true);
        }
    }

    /** 仅收紧在 0.25 格同格堆叠范围内查找最高阶段蘑菇，避免跨 1.5 格或隔墙误重定向。 */
    private GrowingMushroomEntity highestNearbyMushroom() {
        List<GrowingMushroomEntity> nearby = this.level().getEntitiesOfClass(
                GrowingMushroomEntity.class, getBoundingBox().inflate(0.25D));
        GrowingMushroomEntity best = this;
        for (GrowingMushroomEntity other : nearby) {
            if (other.getStage() > best.getStage()) {
                best = other;
            }
        }
        return best;
    }

    /** 在实体销毁或随区块卸载（配合 noSave 永久消失）时注销名额，并立即向在线种植者同步 HUD 计数。 */
    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide
                && (reason.shouldDestroy() || reason == RemovalReason.UNLOADED_TO_CHUNK)) {
            MushroomPlantTracker.unregisterAndSync(this.level(), getPlantedBy(), getUUID(),
                    MushroomPlantTracker.Category.SPORE);
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return getStage() > 0;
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
        this.corpseBoost = false;
        this.corpseCheckTick = MushroomConstants.CORPSE_CHECK_INTERVAL - 1;
    }
}
