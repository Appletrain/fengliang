package com.fengliang;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 播放阶段的服务端代理玩家：不加入世界、不显示给客户端，
 * 只用来让「开门 / 使用物品 / 攻击」走原版与 SRE 的真实服务端逻辑。
 *
 * <p>必须使用独立随机 UUID 与 <=16 字符合法用户名：若复用表演者本体 UUID，
 * 原版 {@code ServerPlayer.<init>} 会把真身在 {@code PlayerList.advancements} 里的进度处理器
 * 劫持到代理空网络句柄并造成长期强引用泄漏。真实击杀与金币归属由
 * {@link PerformerActionExecutor} 与 {@code EarlyKillPlayer.FIND_KILLER_EVENT} 统一转回真实表演者。
 */
public class PerformerPlaybackFakePlayer extends FakePlayer {

    private final UUID magicianOwnerUuid;
    private final UUID replayActorUuid;
    private final String replayActorName;
    private int lastBatSwingTick = Integer.MIN_VALUE;

    public PerformerPlaybackFakePlayer(@NotNull ServerLevel level, @NotNull GameProfile profile,
            @NotNull UUID ownerUuid, @Nullable UUID replayActorUuid, @Nullable String replayActorName) {
        super(level, profile);
        this.magicianOwnerUuid = ownerUuid;
        this.replayActorUuid = replayActorUuid == null ? ownerUuid : replayActorUuid;
        this.replayActorName = replayActorName == null ? "" : replayActorName;
    }

    /** 为指定表演者派生稳定且与本体不冲突的独立代理 Profile（每玩家在 PlayerList 中上限为 1 条）。 */
    public static @NotNull GameProfile createProxyProfile(@NotNull UUID ownerUuid) {
        UUID proxyUuid = PerformerRules.deriveProxyUuid(ownerUuid);
        return new GameProfile(proxyUuid, PerformerRules.deriveProxyName(proxyUuid));
    }

    public int getLastBatSwingTick() {
        return this.lastBatSwingTick;
    }

    public void markBatSwingTick(int tick) {
        this.lastBatSwingTick = tick;
    }

    public UUID getMagicianOwnerUuid() {
        return this.magicianOwnerUuid;
    }

    public UUID getReplayActorUuid() {
        return this.replayActorUuid;
    }

    public String getReplayActorName() {
        return this.replayActorName;
    }

    /** 录制帧里的蓄力剩余时间写回来，松手时才能按原时长释放。 */
    public void setReplayItemUseTimeLeft(int ticks) {
        this.useItemRemaining = Math.max(0, ticks);
    }
}
