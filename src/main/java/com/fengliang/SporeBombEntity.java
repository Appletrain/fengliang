package com.fengliang;

import com.fengliang.network.MushroomHallucinationS2CPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
 * <p>用户 2026-12-02 口径（取代 2026-12-01 的投掷爆弹）：
 * <ul>
 *   <li>种下即固定，不飞行、不受重力、不参与碰撞；</li>
 *   <li>外观按<b>棕色蘑菇</b>渲染（见 {@code client/SporeBombRenderer}）；</li>
 *   <li>埋下 1 秒后进入待触发状态，之后<b>除种植者本人以外</b>的玩家靠近 3 格就爆；</li>
 *   <li>爆炸<b>不造成任何伤害</b>，只给缓慢 10 秒 + 失明 5 秒 + 幻觉 5 秒；</li>
 *   <li>炸完自毁，并在 {@link MushroomPlantTracker} 里注销，把名额退回给种植者。</li>
 * </ul>
 */
public class SporeBombEntity extends Entity {

    /** 埋下后的待机 tick，够 {@link MushroomConstants#BOMB_ARM_TICKS} 才可能被触发。 */
    private int armTicks;
    /** 种植者 UUID：本人不会触发自己的地雷。 */
    private UUID plantedBy;

    public SporeBombEntity(EntityType<? extends SporeBombEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.blocksBuilding = false;
    }

    /** 在指定位置埋下一朵，返回的实体还需要调用方 {@code addFreshEntity}。 */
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
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        // 无可同步字段：外观固定、触发判定全在服务端。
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
        List<Player> nearby = this.level().getEntitiesOfClass(Player.class,
                getBoundingBox().inflate(MushroomConstants.BOMB_TRIGGER_RADIUS));
        for (Player target : nearby) {
            if (target.isSpectator()) {
                continue;
            }
            if (this.plantedBy != null && this.plantedBy.equals(target.getUUID())) {
                continue;
            }
            detonate();
            return;
        }
    }

    /** 爆开：只有药水效果，<b>不产生任何伤害</b>，然后自毁。 */
    private void detonate() {
        if (this.level() instanceof ServerLevel serverLevel) {
            List<Player> targets = this.level().getEntitiesOfClass(Player.class,
                    getBoundingBox().inflate(MushroomConstants.BOMB_EFFECT_RADIUS));
            for (Player target : targets) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        MushroomConstants.SLOW_TICKS, 0), this);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                        MushroomConstants.BLIND_TICKS, 0), this);
                // 幻觉复用上游「低 san 的皮肤闪烁 + 物品闪烁」，由客户端短路 isLowerThanMid()。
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

    /** 自毁时把名额退回给种植者（采完 / 炸掉 / 被清理都走这里）。 */
    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) {
            MushroomPlantTracker.unregister(this.plantedBy, getUUID(),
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
