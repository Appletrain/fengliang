package com.fengliang;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.init.ModEffects;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/**
 * 胆小鬼玩家组件（CCA 仅同步给本人）。
 *
 * <p>仅在同步字段实际变化时调用 {@link #sync()}，并在扫描威胁前先判镇静抑制；
 * 死亡/旁观或非对局中自动归零并移除 {@code ModEffects.TREMBLE}。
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

    private CowardThreatSnapshot cachedThreat = CowardThreatSnapshot.EMPTY;
    private int threatSampleCooldown = 0;

    /** 上次同步给客户端的字段快照，用于消除无变化 5-tick 空刷同步。 */
    private int lastSyncedActivation = Integer.MIN_VALUE;
    private float lastSyncedSan = Float.NaN;
    private boolean lastSyncedDanger;
    private float lastSyncedPulse = Float.NaN;
    private int lastSyncedInterval = Integer.MIN_VALUE;

    public CowardPlayerComponent(Player player) {
        this.player = player;
    }

    public void sync() {
        this.lastSyncedActivation = this.activationTicksRemaining;
        this.lastSyncedSan = this.currentSanMultiplier;
        this.lastSyncedDanger = this.dangerActive;
        this.lastSyncedPulse = this.netPulse;
        this.lastSyncedInterval = this.pulseIntervalTicks;
        FengLiangComponents.COWARD.sync(this.player);
    }

    private void syncIfDirty() {
        if (this.activationTicksRemaining != this.lastSyncedActivation
                || Float.compare(this.currentSanMultiplier, this.lastSyncedSan) != 0
                || this.dangerActive != this.lastSyncedDanger
                || Float.compare(this.netPulse, this.lastSyncedPulse) != 0
                || this.pulseIntervalTicks != this.lastSyncedInterval) {
            this.sync();
        }
    }

    public void reset() {
        this.activationTicksRemaining = CowardConstants.SENSE_START_DELAY_TICKS;
        this.currentSanMultiplier = 1.0F;
        this.dangerActive = false;
        this.dangerSessionOpen = false;
        this.leaveGraceTicks = 0;
        this.netPulse = 0.0F;
        this.pulseIntervalTicks = 0;
        this.pulseTimer = 0;
        this.cachedThreat = CowardThreatSnapshot.EMPTY;
        this.threatSampleCooldown = 0;
        if (this.player instanceof ServerPlayer sp) {
            sp.removeEffect(ModEffects.TREMBLE);
        }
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

    public void tick(ServerPlayer serverPlayer) {
        if (!CowardProvider.isActive(serverPlayer)) {
            if (this.currentSanMultiplier != 1.0F || this.dangerActive || this.dangerSessionOpen
                    || this.activationTicksRemaining != CowardConstants.SENSE_START_DELAY_TICKS
                    || this.netPulse != 0.0F || this.pulseIntervalTicks != 0) {
                reset();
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

        // 先判镇静抑制，被抑制期间无需扫描周边实体与背包。
        SedativePlayerComponent sedative = FengLiangComponents.SEDATIVE.getNullable(serverPlayer);
        if (sedative != null && sedative.isActive()) {
            this.currentSanMultiplier = 1.0F;
            this.netPulse = 0.0F;
            this.pulseIntervalTicks = 0;
            this.dangerActive = false;
            this.dangerSessionOpen = false;
            this.leaveGraceTicks = 0;
            this.pulseTimer = 0;
            this.cachedThreat = CowardThreatSnapshot.EMPTY;
            this.threatSampleCooldown = 0;
            serverPlayer.removeEffect(ModEffects.TREMBLE);
            syncIfDirty();
            return;
        }

        if (this.threatSampleCooldown > 0) {
            this.threatSampleCooldown--;
        } else {
            this.cachedThreat = CowardThreatSnapshot.collect(serverPlayer);
            this.threatSampleCooldown = CowardConstants.THREAT_SAMPLE_INTERVAL_TICKS - 1;
        }
        CowardThreatSnapshot snapshot = this.cachedThreat;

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
            syncIfDirty();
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

        this.pulseTimer--;
        if (this.pulseTimer <= 0) {
            this.pulseTimer = Math.max(CowardConstants.MIN_PULSE_INTERVAL_TICKS, this.pulseIntervalTicks);
            int ticks = this.pulseTimer + 5;
            serverPlayer.addEffect(new MobEffectInstance(ModEffects.TREMBLE, ticks, 0, false, false, false));
            float normalized = Mth.clamp(this.netPulse, 0.0F, 1.0F);
            float volume = Mth.lerp(normalized,
                    CowardConstants.HEARTBEAT_MIN_VOLUME, CowardConstants.HEARTBEAT_MAX_VOLUME);
            serverPlayer.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WARDEN_HEARTBEAT),
                    SoundSource.PLAYERS,
                    serverPlayer.getX(), serverPlayer.getEyeY(), serverPlayer.getZ(),
                    volume, 1.0F, serverPlayer.level().random.nextLong()));
        }
        syncIfDirty();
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
        this.activationTicksRemaining = tag.contains("activationTicksRemaining")
                ? Math.max(0, tag.getInt("activationTicksRemaining"))
                : CowardConstants.SENSE_START_DELAY_TICKS;
        this.currentSanMultiplier = tag.contains("currentSanMultiplier") ? tag.getFloat("currentSanMultiplier") : 1.0F;
        this.dangerActive = tag.getBoolean("dangerActive");
        this.dangerSessionOpen = tag.getBoolean("dangerSessionOpen");
        this.leaveGraceTicks = Math.max(0, tag.getInt("leaveGraceTicks"));
        this.netPulse = tag.getFloat("netPulse");
        this.pulseIntervalTicks = tag.getInt("pulseIntervalTicks");
    }
}
