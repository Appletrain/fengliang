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
 * <p>沿用表演者本体 UUID，击杀与金币归属由 {@link PerformerActionExecutor}
 * 统一转回真实表演者，避免收益落进假玩家。
 */
public class PerformerPlaybackFakePlayer extends FakePlayer {

    private final UUID magicianOwnerUuid;
    private UUID replayActorUuid;
    private String replayActorName;

    public PerformerPlaybackFakePlayer(@NotNull ServerLevel level, @NotNull GameProfile profile,
            @NotNull UUID ownerUuid, @Nullable UUID replayActorUuid, @Nullable String replayActorName) {
        super(level, profile);
        this.magicianOwnerUuid = ownerUuid;
        this.replayActorUuid = replayActorUuid == null ? ownerUuid : replayActorUuid;
        this.replayActorName = replayActorName == null ? "" : replayActorName;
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

    public void setReplayIdentity(UUID uuid, String name) {
        this.replayActorUuid = uuid == null ? this.magicianOwnerUuid : uuid;
        this.replayActorName = name == null ? "" : name;
    }

    /** 录制帧里的蓄力剩余时间写回来，松手时才能按原时长释放。 */
    public void setReplayItemUseTimeLeft(int ticks) {
        this.useItemRemaining = Math.max(0, ticks);
    }
}
