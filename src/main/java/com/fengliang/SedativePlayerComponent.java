package com.fengliang;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.init.ModEffects;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.UUID;

/**
 * 镇静试剂状态组件（CCA 仅同步给本人）。
 */
public class SedativePlayerComponent implements AutoSyncedComponent {

    private final Player player;
    private int sedativeTicks;
    @Nullable private UUID applierUuid;

    public SedativePlayerComponent(Player player) {
        this.player = player;
    }

    public void sync() {
        FengLiangComponents.SEDATIVE.sync(this.player);
    }

    public boolean isActive() {
        return this.sedativeTicks > 0;
    }

    public int getSedativeTicks() {
        return this.sedativeTicks;
    }

    public void reset() {
        this.sedativeTicks = 0;
        this.applierUuid = null;
        if (this.player instanceof ServerPlayer serverPlayer) {
            serverPlayer.removeEffect(ModEffects.MOOD_DRAIN_IMMUNITY);
        }
        this.sync();
    }

    /** 重复使用镇静试剂会过量致死（保留下药者归因并立即重置状态）；否则开始 20 秒免疫心情掉落。 */
    public void start(ServerPlayer target, @Nullable UUID applier) {
        if (isActive()) {
            UUID killerId = applier != null ? applier : this.applierUuid;
            ServerPlayer killer = resolveKiller(target, killerId);
            reset();
            GameUtils.killPlayer(target, true, killer, GameConstants.DeathReasons.POISON);
            return;
        }
        this.sedativeTicks = CowardConstants.SEDATIVE_DURATION_TICKS;
        this.applierUuid = applier;
        target.addEffect(new MobEffectInstance(ModEffects.MOOD_DRAIN_IMMUNITY,
                this.sedativeTicks, 0, false, false, false));
        if (CowardProvider.isActive(target)) {
            target.removeEffect(ModEffects.TREMBLE);
        }
        target.displayClientMessage(Component.translatable("message.fengliang.coward.sedative_started"), true);
        this.sync();
    }

    private static @Nullable ServerPlayer resolveKiller(ServerPlayer target, @Nullable UUID killerId) {
        if (killerId == null || killerId.equals(target.getUUID())) {
            return null;
        }
        MinecraftServer server = target.getServer();
        return server == null ? null : server.getPlayerList().getPlayer(killerId);
    }

    public void tick(ServerPlayer serverPlayer) {
        if (!isActive()) {
            return;
        }
        if (!PlayerParticipation.isActive(serverPlayer)) {
            reset();
            return;
        }
        this.sedativeTicks--;
        if (this.sedativeTicks <= 0) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.fengliang.coward.sedative_ended"), true);
            reset();
            return;
        }
        if (this.sedativeTicks % 20 == 0) {
            this.sync();
        }
    }

    @Override
    public boolean shouldSyncWith(ServerPlayer other) {
        return this.player.getUUID().equals(other.getUUID());
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("sedativeTicks", this.sedativeTicks);
        if (this.applierUuid != null) {
            tag.putUUID("applierUuid", this.applierUuid);
        }
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        this.sedativeTicks = Math.max(0, tag.getInt("sedativeTicks"));
        this.applierUuid = tag.hasUUID("applierUuid") ? tag.getUUID("applierUuid") : null;
    }
}
