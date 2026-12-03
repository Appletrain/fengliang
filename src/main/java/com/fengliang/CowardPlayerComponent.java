package com.fengliang;

import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.init.ModEffects;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/**
 * 胆小鬼玩家组件（C1：CCA 自动同步给本人）。
 *
 * <p>服务端负责 30 秒解锁、逐 tick 的 san 动态倍率、危险会话提示，
 * 以及参考「更好的 Dream 狂暴恐吓」的 {@code ModEffects.TREMBLE} 脉冲抖动 + 心跳声。
 * 上游 {@code SREPlayerMoodComponent.serverTick()} 每 tick 重新调
 * {@code ModEffects.getMoodDrainMultiplier}，由 {@code MoodDrainMixin} 把本组件
 * 的倍率乘回去，因此倍率随威胁逐 tick 变化。
 */
public class CowardPlayerComponent implements AutoSyncedComponent {

    private final Player player;

    private int activationTicksRemaining = CowardConstants.SENSE_START_DELAY_TICKS;
    private float currentSanMultiplier = 1.0F;
    private boolean dangerActive;
    private boolean dangerSessionOpen;
    private int leaveGraceTicks;
    private float netPulse;
    private int pulseIntervalTicks;
    private int pulseTimer;

    /** 威胁快照缓存：每 {@code THREAT_SAMPLE_INTERVAL_TICKS} 才重新扫描一次半径内玩家。 */
    private CowardThreatSnapshot cachedThreat = CowardThreatSnapshot.EMPTY;
    private int threatSampleCooldown = 0;

    public CowardPlayerComponent(Player player) {
        this.player = player;
    }

    public void sync() {
        FengLiangComponents.COWARD.sync(this.player);
    }

    public void reset() {
        this.activationTicksRemaining = CowardConstants.SENSE_START_DELAY_TICKS;
        this.currentSanMultiplier = 1.0F;
        this.dangerActive = false;
        this.dangerSessionOpen = false;
        this.leaveGraceTicks = 0;
        this.netPulse = 0;
        this.pulseIntervalTicks = 0;
        this.pulseTimer = 0;
        this.sync();
    }

    public boolean isSenseUnlocked() {
        return this.activationTicksRemaining <= 0;
    }

    public float getCurrentSanMultiplier() {
        return this.currentSanMultiplier;
    }

    public float getNetPulse() {
        return this.netPulse;
    }

    public int getPulseIntervalTicks() {
        return this.pulseIntervalTicks;
    }

    public boolean isDangerActive() {
        return this.dangerActive;
    }

    public int getActivationTicksRemaining() {
        return this.activationTicksRemaining;
    }

    @Override
    public boolean shouldSyncWith(ServerPlayer other) {
        return this.player.getUUID().equals(other.getUUID());
    }

    /** 由 {@link FengLiangRoleTicker} 每 tick 驱动一次；只在服务端调用。 */
    public void tick(ServerPlayer serverPlayer) {
        if (!CowardProvider.isActive(serverPlayer)) {
            if (this.currentSanMultiplier != 1.0F || this.dangerActive || this.dangerSessionOpen) {
                this.currentSanMultiplier = 1.0F;
                this.dangerActive = false;
                this.dangerSessionOpen = false;
                this.leaveGraceTicks = 0;
        this.netPulse = 0;
        this.pulseTimer = 0;
        this.cachedThreat = CowardThreatSnapshot.EMPTY;
        this.threatSampleCooldown = 0;
        this.sync();
            }
            if (this.activationTicksRemaining != CowardConstants.SENSE_START_DELAY_TICKS) {
                this.activationTicksRemaining = CowardConstants.SENSE_START_DELAY_TICKS;
                this.sync();
            }
            return;
        }

        if (this.activationTicksRemaining > 0) {
            this.activationTicksRemaining--;
            this.currentSanMultiplier = 1.0F;
            if (this.activationTicksRemaining == 0 || this.activationTicksRemaining % 20 == 0) {
                this.sync();
            }
            return;
        }

        // 威胁快照按间隔采样：秒级概念无需每 tick 扫描半径内玩家，其余 tick 复用缓存。
        if (this.threatSampleCooldown > 0) {
            this.threatSampleCooldown--;
        } else {
            this.cachedThreat = CowardThreatSnapshot.collect(serverPlayer);
            this.threatSampleCooldown = CowardConstants.THREAT_SAMPLE_INTERVAL_TICKS - 1;
        }
        CowardThreatSnapshot snapshot = this.cachedThreat;

        SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(serverPlayer);
        boolean suppressed = sedative != null && sedative.isActive();
        if (suppressed) {
            // 镇定试剂生效：直接解除恐惧（含手持左轮抖动与心跳）。
            this.currentSanMultiplier = 1.0F;
            this.netPulse = 0;
            this.pulseIntervalTicks = 0;
            this.dangerActive = false;
            this.dangerSessionOpen = false;
            this.leaveGraceTicks = 0;
            this.pulseTimer = 0;
            serverPlayer.removeEffect(ModEffects.TREMBLE);
            syncPeriodically();
            return;
        }

        this.currentSanMultiplier = snapshot.sanMultiplier();
        this.netPulse = snapshot.netPulse();
        this.pulseIntervalTicks = snapshot.pulseIntervalTicks();

        if (!snapshot.hasEffectiveDanger()) {
            this.dangerActive = false;
            this.pulseTimer = 0;
            if (this.dangerSessionOpen) {
                this.leaveGraceTicks++;
                if (this.leaveGraceTicks >= CowardConstants.SENSE_LEAVE_GRACE_TICKS) {
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.fengliang.coward.danger_gone"), true);
                    this.dangerSessionOpen = false;
                    this.leaveGraceTicks = 0;
                }
            } else {
                this.leaveGraceTicks = 0;
            }
            syncPeriodically();
            return;
        }

        this.dangerActive = true;
        this.leaveGraceTicks = 0;
        if (!this.dangerSessionOpen) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.fengliang.coward.danger_nearby"), true);
            this.dangerSessionOpen = true;
            this.pulseTimer = this.pulseIntervalTicks;
        }

        // 抖动参考「更好的 Dream」狂暴恐吓：同一 TREMBLE 效果 + WARDEN_HEARTBEAT 脉冲。
        this.pulseTimer--;
        if (this.pulseTimer <= 0) {
            this.pulseTimer = Math.max(CowardConstants.MIN_PULSE_INTERVAL_TICKS, this.pulseIntervalTicks);
            int ticks = this.pulseTimer + 5;
            serverPlayer.addEffect(new MobEffectInstance(ModEffects.TREMBLE, ticks, 0, false, false, false));
            float normalized = net.minecraft.util.Mth.clamp(this.netPulse, 0.0F, 1.0F);
            float volume = net.minecraft.util.Mth.lerp(normalized,
                    CowardConstants.HEARTBEAT_MIN_VOLUME, CowardConstants.HEARTBEAT_MAX_VOLUME);
            serverPlayer.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WARDEN_HEARTBEAT),
                    SoundSource.PLAYERS,
                    serverPlayer.getX(), serverPlayer.getEyeY(), serverPlayer.getZ(),
                    volume, 1.0F, serverPlayer.level().random.nextLong()));
        }
        syncPeriodically();
    }

    private void syncPeriodically() {
        if (this.player.tickCount % 5 == 0) {
            this.sync();
        }
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("activationTicksRemaining", this.activationTicksRemaining);
        tag.putFloat("currentSanMultiplier", this.currentSanMultiplier);
        tag.putBoolean("dangerActive", this.dangerActive);
        tag.putBoolean("dangerSessionOpen", this.dangerSessionOpen);
        tag.putInt("leaveGraceTicks", this.leaveGraceTicks);
        tag.putFloat("netPulse", this.netPulse);
        tag.putInt("pulseIntervalTicks", this.pulseIntervalTicks);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        this.activationTicksRemaining = Math.max(0, tag.getInt("activationTicksRemaining"));
        this.currentSanMultiplier = tag.contains("currentSanMultiplier") ? tag.getFloat("currentSanMultiplier") : 1.0F;
        this.dangerActive = tag.getBoolean("dangerActive");
        this.dangerSessionOpen = tag.getBoolean("dangerSessionOpen");
        this.leaveGraceTicks = Math.max(0, tag.getInt("leaveGraceTicks"));
        this.netPulse = tag.getFloat("netPulse");
        this.pulseIntervalTicks = tag.getInt("pulseIntervalTicks");
    }
}
