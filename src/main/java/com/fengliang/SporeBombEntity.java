package com.fengliang;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import com.fengliang.network.MushroomHallucinationS2CPayload;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * 孢子菇种下后留在场上的「棕蘑菇地雷」。
 *
 * <p>触发与爆炸均使用球形距离 + 高度上限 + {@code GameUtils.isPlayerAliveAndSurvival} 过滤，
 * 排除旁观者、创造管理员与种植者本人。
 */
public class SporeBombEntity extends Entity {

    private static final double MAX_VERTICAL_DELTA = 2.5D;

    private int armTicks;
    private UUID plantedBy;

    public SporeBombEntity(EntityType<? extends SporeBombEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.blocksBuilding = false;
    }

    public static SporeBombEntity plant(Level level, Vec3 pos, Player planter) {
        SporeBombEntity mine = new SporeBombEntity(FengLiangEntities.SPORE_BOMB, level);
        mine.setPos(pos.x, pos.y, pos.z);
        mine.plantedBy = planter == null ? null : planter.getUUID();
        return mine;
    }

    public UUID getPlantedBy() {
        return this.plantedBy;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.armTicks < MushroomConstants.BOMB_ARM_TICKS) {
            this.armTicks++;
            return;
        }
        double triggerRadius = MushroomConstants.BOMB_TRIGGER_RADIUS;
        double triggerRadiusSqr = triggerRadius * triggerRadius;
        List<Player> nearby = this.level().getEntitiesOfClass(Player.class,
                getBoundingBox().inflate(triggerRadius));
        for (Player target : nearby) {
            if (!isValidVictim(target, triggerRadiusSqr)) {
                continue;
            }
            detonate();
            return;
        }
    }

    private boolean isValidVictim(Player target, double maxDistSqr) {
        if (!PlayerParticipation.isActive(target)) {
            return false;
        }
        if (this.plantedBy != null && this.plantedBy.equals(target.getUUID())) {
            return false;
        }
        if (Math.abs(target.getY() - this.getY()) > MAX_VERTICAL_DELTA) {
            return false;
        }
        return target.distanceToSqr(this) <= maxDistSqr;
    }

    private void detonate() {
        if (this.level() instanceof ServerLevel serverLevel) {
            double effectRadius = MushroomConstants.BOMB_EFFECT_RADIUS;
            double effectRadiusSqr = effectRadius * effectRadius;
            List<Player> targets = this.level().getEntitiesOfClass(Player.class,
                    getBoundingBox().inflate(effectRadius));
            for (Player target : targets) {
                if (!isValidVictim(target, effectRadiusSqr)) {
                    continue;
                }
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        MushroomConstants.SLOW_TICKS, 0), this);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                        MushroomConstants.BLIND_TICKS, 0), this);
                if (target instanceof ServerPlayer serverTarget) {
                    ServerPlayNetworking.send(serverTarget,
                            new MushroomHallucinationS2CPayload(
                                    MushroomConstants.SPORE_BOMB_HALLUCINATION_TICKS));
                }
            }
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    getX(), getY() + 0.3, getZ(), 40, 1.8, 0.6, 1.8, 0.02);
            serverLevel.playSound(null, blockPosition(), SoundEvents.FUNGUS_BREAK,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide
                && (reason.shouldDestroy() || reason == RemovalReason.UNLOADED_TO_CHUNK)) {
            MushroomPlantTracker.unregisterAndSync(this.level(), this.plantedBy, getUUID(),
                    MushroomPlantTracker.Category.BOMB);
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ArmTicks", this.armTicks);
        if (this.plantedBy != null) {
            tag.putUUID("PlantedBy", this.plantedBy);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.armTicks = tag.getInt("ArmTicks");
        this.plantedBy = tag.hasUUID("PlantedBy") ? tag.getUUID("PlantedBy") : null;
    }

    @Override
    public boolean isPickable() {
        return false;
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
}
