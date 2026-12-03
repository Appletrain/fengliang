package com.fengliang;

import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 表演者玩家组件（C1：CCA 自动同步给本人）。
 *
 * <p>同步的只有 HUD 需要的轻量状态：选中目标、阶段、剩余时间。
 * 轨迹帧、动作列表、背包快照刻意不进 NBT，只留在服务端内存。
 */
public class PerformerPlayerComponent implements AutoSyncedComponent {

    private final Player player;

    /** 是否为表演者（角色分配时为 true，重置时清 false）。用于客户端背包选人界面识别。 */
    public boolean isPerformer = false;

    public UUID selectedTarget;
    public String selectedTargetName = "";

    public PerformerStage stage = PerformerStage.IDLE;
    public int stageTicksRemaining;

    public int recordedTicks;
    public transient List<PerformerReplayFrame> recordedFrames = new ArrayList<>();
    public transient List<PerformerRecordedAction> recordedActions = new ArrayList<>();

    @Nullable public transient UUID playbackDisguiseUuid;
    public transient String playbackDisguiseName = "";
    public transient int playbackPerformedTicks;

    private transient int lastRecordedUseTick = Integer.MIN_VALUE;
    @Nullable private transient InteractionHand lastRecordedUseHand;
    /** 挥手去重用：同一次左键在服务端可能被送进两条路径（挥手包 + 攻击包），只记一条。 */
    private transient int lastRecordedSwingTick = Integer.MIN_VALUE;
    @Nullable private transient InteractionHand lastRecordedSwingHand;
    /** 刀 / 手雷 / 霰弹枪「按下」时的录制 tick，用来算真实蓄力时长；-1 表示当前没有蓄力。 */
    private transient int chargeStartTick = -1;

    public transient double recordStartX, recordStartY, recordStartZ;
    public transient float recordStartYaw, recordStartPitch;
    public transient double recordEndX, recordEndY, recordEndZ;
    public transient float recordEndYaw, recordEndPitch;

    public PerformerPlayerComponent(Player player) {
        this.player = player;
        this.selectedTarget = player.getUUID();
        this.selectedTargetName = safeOwnName();
    }

    public void sync() {
        FengLiangComponents.PERFORMER.sync(this.player);
    }

    public void reset() {
        PerformerPlaybackManager.clearCachedRecording(this.player);
        this.selectedTarget = this.player.getUUID();
        this.selectedTargetName = safeOwnName();
        clearTransient();
        this.stage = PerformerStage.IDLE;
        this.stageTicksRemaining = 0;
        this.isPerformer = false;
        this.sync();
    }

    public void setSelectedTarget(@NotNull UUID uuid, @NotNull String name) {
        this.selectedTarget = uuid;
        this.selectedTargetName = name;
        this.sync();
    }

    public @NotNull UUID getSelectedTarget() {
        return this.selectedTarget == null ? this.player.getUUID() : this.selectedTarget;
    }

    public @NotNull String getSelectedTargetName() {
        return this.selectedTargetName == null || this.selectedTargetName.isBlank()
                ? safeOwnName() : this.selectedTargetName;
    }

    private String safeOwnName() {
        if (this.player.getGameProfile() != null && this.player.getGameProfile().getName() != null
                && !this.player.getGameProfile().getName().isBlank()) {
            return this.player.getGameProfile().getName();
        }
        String s = this.player.getUUID().toString();
        return s.substring(0, Math.min(8, s.length()));
    }

    public boolean isRecording() {
        return this.stage == PerformerStage.RECORDING;
    }

    public boolean isPlaying() {
        return this.stage == PerformerStage.PLAYING;
    }

    public boolean isReadyPlayback() {
        return this.stage == PerformerStage.READY_PLAYBACK;
    }

    /** 是否还有一份「尚未播放过」的录像（帧数据仍在组件里）。 */
    public boolean hasUnplayedFrames() {
        return !this.recordedFrames.isEmpty();
    }

    /**
     * 一份录像只能播放一次：播放启动时立刻清掉帧与动作，避免下一次按 G 又取出同一份录像。
     */
    public void consumeRecording() {
        this.recordedFrames = new ArrayList<>();
        this.recordedActions = new ArrayList<>();
        this.recordedTicks = 0;
        this.sync();
    }

    public void startRecording() {
        PerformerPlaybackManager.clearCachedRecording(this.player);
        clearTransient();
        this.stage = PerformerStage.RECORDING;
        this.stageTicksRemaining = PerformerConstants.RECORD_DURATION_TICKS;
        this.recordedTicks = 0;
        this.recordStartX = this.player.getX();
        this.recordStartY = this.player.getY();
        this.recordStartZ = this.player.getZ();
        this.recordStartYaw = this.player.getYRot();
        this.recordStartPitch = this.player.getXRot();
        captureFrame();
        this.sync();
    }

    public void finishRecording(boolean stoppedEarly) {
        if (!isRecording()) {
            return;
        }
        if (this.recordedFrames.isEmpty()) {
            captureFrame();
        }
        this.recordEndX = this.player.getX();
        this.recordEndY = this.player.getY();
        this.recordEndZ = this.player.getZ();
        this.recordEndYaw = this.player.getYRot();
        this.recordEndPitch = this.player.getXRot();
        this.stage = PerformerStage.READY_PLAYBACK;
        this.stageTicksRemaining = 0;
        if (this.player instanceof ServerPlayer serverPlayer) {
            PerformerPlaybackManager.cacheFinishedRecording(serverPlayer, this);
        }
        this.sync();
    }

    public void beginPlaybackLock(int playbackTicks) {
        this.stage = PerformerStage.PLAYING;
        this.stageTicksRemaining = Math.max(0, playbackTicks);
        this.playbackDisguiseUuid = getSelectedTarget();
        this.playbackDisguiseName = getSelectedTargetName();
        this.playbackPerformedTicks = 0;
        this.sync();
    }

    public void finishPlaybackStage() {
        this.stage = PerformerStage.IDLE;
        this.stageTicksRemaining = 0;
        this.playbackDisguiseUuid = null;
        this.playbackDisguiseName = "";
        this.playbackPerformedTicks = 0;
        this.sync();
    }

    /** 播放结束后统一写入 90 秒冷却（上游能力组件会自动递减并同步给 HUD）。 */
    public void applyPlaybackCooldown() {
        SREAbilityPlayerComponent.KEY.get(this.player)
                .setCooldown(PerformerConstants.PLAYBACK_COOLDOWN_TICKS);
    }

    public int getRecordedTick() {
        return this.recordedTicks;
    }

    /** 刀 / 手雷 / 霰弹枪按下时记下起点；反复调用不覆盖，避免长按期间被重复重置。 */
    public void beginCharge() {
        if (this.chargeStartTick < 0) {
            this.chargeStartTick = this.recordedTicks;
        }
    }

    /** 松手时取出「按下→生效」的真实 tick 数；没有按下记录则返回 0（枪/球棒即此类）。 */
    public int consumeCharge() {
        if (this.chargeStartTick < 0) {
            return 0;
        }
        int charge = Math.max(0, this.recordedTicks - this.chargeStartTick);
        this.chargeStartTick = -1;
        return charge;
    }

    public void recordAction(@NotNull PerformerRecordedAction action) {
        if (isRecording()) {
            this.recordedActions.add(action);
        }
    }

    public void recordAttack() {
        recordAction(PerformerRecordedAction.attack(this.recordedTicks));
    }

    /**
     * 录制一次左键攻击，<b>同一 tick 已记过就跳过</b>。
     *
     * <p>球棒击杀在上游走的是 {@code @WrapMethod("attack")} 的「吞掉原方法」分支：
     * {@code Player.attack} 的方法体根本不会执行，挂在它 HEAD 的 {@link #recordAttack()}
     * 收不到，录像里只剩一条挥手 —— 回放时自然没人死。因此额外从
     * {@code GameUtils.killPlayer} 补记一条（见 {@code GameUtilsKillMixin}）。
     *
     * <p>两条路径有可能在同一 tick 都触发（例如将来上游改成先跑原方法），所以这里按
     * 「本 tick 是否已有 ATTACK」去重，避免同一次挥击被记成两次攻击。
     */
    public void recordAttackOnce() {
        if (!isRecording()) {
            return;
        }
        for (int i = this.recordedActions.size() - 1; i >= 0; i--) {
            PerformerRecordedAction action = this.recordedActions.get(i);
            if (action.tick != this.recordedTicks) {
                break;
            }
            if (action.type == PerformerRecordedAction.Type.ATTACK) {
                return;
            }
        }
        this.recordedActions.add(PerformerRecordedAction.attack(this.recordedTicks));
    }

    public void recordUse(@NotNull InteractionHand hand) {
        if (!isRecording() || deduplicateUse(hand)) {
            return;
        }
        recordAction(PerformerRecordedAction.useHand(this.recordedTicks, hand));
    }

    public void recordUseBlock(@NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!isRecording() || deduplicateUse(hand)) {
            return;
        }
        recordAction(PerformerRecordedAction.useBlock(this.recordedTicks, hand, hit));
    }

    private boolean deduplicateUse(InteractionHand hand) {
        if (this.lastRecordedUseTick == this.recordedTicks && this.lastRecordedUseHand == hand) {
            return true;
        }
        this.lastRecordedUseTick = this.recordedTicks;
        this.lastRecordedUseHand = hand;
        return false;
    }

    public void recordReleaseUse() {
        recordAction(PerformerRecordedAction.releaseUseItem(this.recordedTicks));
    }

    public void recordSwing(@NotNull InteractionHand hand) {
        if (!isRecording() || this.player.isUsingItem()) {
            return;
        }
        /*
         * 同一次左键可能在同一 tick 里进两条路（客户端挥手包 + 打中人时的攻击包），
         * 两条都会走到这里，录下来就会变成「回放时连挥两下」。同一 tick 同一只手只记一条。
         */
        if (this.lastRecordedSwingTick == this.recordedTicks && this.lastRecordedSwingHand == hand) {
            return;
        }
        this.lastRecordedSwingTick = this.recordedTicks;
        this.lastRecordedSwingHand = hand;
        /*
         * 挥手包里没有「打没打中」的信息（挥空时客户端根本不会发攻击包），所以回放要复刻
         * 「这一下挥出去」，只能靠这条记录 + 当时的蓄力刻度：球棒蓄满才杀人，轻点只挥手。
         * 刻度在这里用 partial=1.0 取，与服务端下一 tick 结算时看到的值一致。
         */
        int strength = Math.max(0, Math.min(100,
                Math.round(this.player.getAttackStrengthScale(1.0F) * 100.0F)));
        recordAction(PerformerRecordedAction.swingHand(this.recordedTicks, hand, strength));
    }

    public void recordSelectSlot(int slot) {
        recordAction(PerformerRecordedAction.selectSlot(this.recordedTicks, slot));
    }

    public void recordGunShoot() {
        recordAction(PerformerRecordedAction.gunShoot(this.recordedTicks));
    }

    public void recordKnifeStab() {
        recordAction(PerformerRecordedAction.knifeStab(this.recordedTicks));
    }

    public void recordBayonetStab() {
        recordAction(PerformerRecordedAction.bayonetStab(this.recordedTicks));
    }

    public void recordBayonetKnockback() {
        recordAction(PerformerRecordedAction.bayonetKnockback(this.recordedTicks));
    }

    public void recordSniperShoot(double x, double y, double z) {
        recordAction(PerformerRecordedAction.sniperShoot(this.recordedTicks, x, y, z));
    }

    /** 由 {@link FengLiangRoleTicker} 每 tick 驱动一次；播放推进由 PlaybackManager 负责。 */
    public void tick(ServerPlayer serverPlayer) {
        if (!PerformerProvider.isActive(serverPlayer)) {
            if (isPlaying()) {
                PerformerPlaybackManager.stopPlaybackSilently(serverPlayer);
            }
            if (this.stage != PerformerStage.IDLE || !this.recordedFrames.isEmpty()) {
                reset();
            }
            return;
        }
        if (isRecording()) {
            // 玩家死亡或切出生存模式时立即收束录制，避免继续抓到死亡/旁观姿态，
            // 也避免此时按 G 因入口的存活检查而无法主动结束、只能干等超时。
            if (!GameUtils.isPlayerAliveAndSurvival(serverPlayer)) {
                finishRecording(true);
                return;
            }
            this.recordedTicks++;
            captureFrame();
            this.stageTicksRemaining--;
            if (this.stageTicksRemaining <= 0) {
                finishRecording(false);
            } else if (this.stageTicksRemaining % 5 == 0) {
                this.sync();
            }
            return;
        }
        if (isPlaying()) {
            this.stageTicksRemaining = PerformerPlaybackManager.getPlaybackTicksRemaining(serverPlayer);
            this.playbackPerformedTicks = PerformerPlaybackManager.getPlaybackPerformedTicks(serverPlayer);
            if (this.stageTicksRemaining % 5 == 0 || this.stageTicksRemaining == 0) {
                this.sync();
            }
        }
    }

    private void captureFrame() {
        this.recordedFrames.add(PerformerReplayFrame.capture(this.player));
    }

    private void clearTransient() {
        this.recordedTicks = 0;
        this.recordedFrames = new ArrayList<>();
        this.recordedActions = new ArrayList<>();
        this.playbackDisguiseUuid = null;
        this.playbackDisguiseName = "";
        this.playbackPerformedTicks = 0;
        this.recordStartX = this.recordStartY = this.recordStartZ = 0;
        this.recordStartYaw = this.recordStartPitch = 0;
        this.recordEndX = this.recordEndY = this.recordEndZ = 0;
        this.recordEndYaw = this.recordEndPitch = 0;
        this.lastRecordedUseTick = Integer.MIN_VALUE;
        this.lastRecordedUseHand = null;
        // 挥手去重字段同样要随录制重置：recordedTicks 每局从 0 重数，
        // 若残留上局的 tick，新录制同 tick 同手的挥手会被误判为重复而丢弃。
        this.lastRecordedSwingTick = Integer.MIN_VALUE;
        this.lastRecordedSwingHand = null;
        this.chargeStartTick = -1;
    }

    @Override
    public boolean shouldSyncWith(ServerPlayer other) {
        return this.player.getUUID().equals(other.getUUID());
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        if (this.selectedTarget != null) {
            tag.putUUID("selectedTarget", this.selectedTarget);
        }
        tag.putString("selectedTargetName", getSelectedTargetName());
        tag.putString("stage", this.stage.name());
        tag.putInt("stageTicksRemaining", this.stageTicksRemaining);
        tag.putBoolean("isPerformer", this.isPerformer);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        this.selectedTarget = tag.hasUUID("selectedTarget") ? tag.getUUID("selectedTarget") : this.player.getUUID();
        this.selectedTargetName = tag.getString("selectedTargetName");
        this.isPerformer = tag.getBoolean("isPerformer");
        try {
            this.stage = tag.contains("stage") ? PerformerStage.valueOf(tag.getString("stage")) : PerformerStage.IDLE;
        } catch (IllegalArgumentException ignored) {
            this.stage = PerformerStage.IDLE;
        }
        this.stageTicksRemaining = Math.max(0, tag.getInt("stageTicksRemaining"));
        // 服务端从存档读取时清瞬态阶段；客户端同步包保留录制/播放阶段给 HUD。
        if (!this.player.level().isClientSide()) {
            clearTransient();
            this.stage = PerformerStage.IDLE;
            this.stageTicksRemaining = 0;
        }
    }
}
