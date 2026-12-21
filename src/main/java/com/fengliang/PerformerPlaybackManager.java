package com.fengliang;

import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import com.mojang.datafixers.util.Pair;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.PlayerBodyEntityComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.event.EarlyKillPlayer;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.index.TMMEntities;
import io.wifi.starrailexpress.index.TMMSounds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.agmas.noellesroles.utils.RoleUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 表演者播放阶段的统一服务端管理器：可见皮套、回放代理玩家、阶段收束与强制结束。
 */
public final class PerformerPlaybackManager {

    private static final Map<UUID, ActivePlayback> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, RecordingData> READY = new ConcurrentHashMap<>();
    /** 所有已生成皮套（含刚生成但尚未进入 ACTIVE 的），用于孤儿清理与命中判定。 */
    private static final Map<UUID, PerformerPuppetEntity> PUPPETS = new ConcurrentHashMap<>();
    /** 皮套 -> 录制时选择的伪装身份名，用于皮套被击杀后生成对应皮肤的尸体。 */
    private static final Map<UUID, String> PUPPET_DISGUISE = new ConcurrentHashMap<>();

    private PerformerPlaybackManager() {
    }

    /** 注册回放相关的全局服务端钩子（代理击杀归属、追踪同步、断线/停服清理）。 */
    public static void register() {
        // 统一把回放代理 FakePlayer 的击杀归属映射回真实表演者，确保金币与统计正确结算。
        EarlyKillPlayer.FIND_KILLER_EVENT.register((victim, killer, reason, forceDeath) -> {
            if (killer instanceof PerformerPlaybackFakePlayer fake) {
                MinecraftServer server = fake.serverLevel().getServer();
                if (server != null) {
                    return server.getPlayerList().getPlayer(fake.getMagicianOwnerUuid());
                }
            }
            return null;
        });

        // 玩家开始追踪皮套时立即下发完整 6 槽装备，避免 addFreshEntity 首帧丢装备包。
        EntityTrackingEvents.START_TRACKING.register((trackedEntity, player) -> {
            if (trackedEntity instanceof PerformerPuppetEntity puppet) {
                player.connection.send(puppet.createArmorPacket());
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.player;
            if (player != null) {
                UUID uuid = player.getUUID();
                ActivePlayback playback = ACTIVE.remove(uuid);
                if (playback != null) {
                    playback.cleanup();
                }
                READY.remove(uuid);
                PerformerProvider.clearPlayerDebounce(uuid);
                PerformerStatusSync.clearPlayer(uuid);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            cleanupAll();
            PerformerProvider.clearDebounce();
            PerformerStatusSync.clearAll();
        });
    }

    /** @return 是否真的启动了回放（调用方据此决定要不要继续走「开始新录制」）。 */
    public static boolean startPlayback(@NotNull ServerPlayer player) {
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(player);
        RecordingData data = RecordingData.fromComponent(component);
        if (data == null) {
            data = READY.get(player.getUUID());
        }
        if (data == null) {
            return false;
        }
        stopPlaybackSilently(player);

        ActivePlayback playback = ActivePlayback.create(player, component, data);
        if (playback == null) {
            return false;
        }
        ACTIVE.put(player.getUUID(), playback);
        if (!playback.spawn()) {
            ACTIVE.remove(player.getUUID());
            playback.cleanup();
            component.finishPlaybackStage();
            return false;
        }
        PUPPET_DISGUISE.put(playback.puppet.getUUID(), playback.disguiseName);
        READY.remove(player.getUUID());
        component.consumeRecording();
        component.beginPlaybackLock(data.durationTicks());
        return true;
    }

    public static void cacheFinishedRecording(@NotNull ServerPlayer player, @NotNull PerformerPlayerComponent component) {
        RecordingData data = RecordingData.fromComponent(component);
        if (data != null) {
            READY.put(player.getUUID(), data);
        }
    }

    public static boolean hasCachedRecording(@NotNull Player player) {
        return READY.containsKey(player.getUUID());
    }

    public static void clearCachedRecording(@NotNull Player player) {
        READY.remove(player.getUUID());
    }

    public static void stopPlaybackEarly(@NotNull ServerPlayer player) {
        stopPlayback(player, StopReason.MANUAL, null);
    }

    public static void stopPlaybackSilently(@NotNull Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            stopPlayback(serverPlayer, StopReason.SILENT, null);
        }
    }

    /**
     * 用武器击杀皮套：生成对应皮肤 / 死因的尸体（职业显示表演者），并给表演者结算奖励。
     */
    public static boolean killPuppetByWeapon(@NotNull PuppeteerBodyEntity puppet,
            @Nullable ServerPlayer attacker, @NotNull ResourceLocation deathReason) {
        UUID ownerUuid = findOwner(puppet);
        if (ownerUuid == null || !(puppet.level() instanceof ServerLevel level)) {
            return false;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerUuid);
        if (owner == null) {
            ActivePlayback stale = ACTIVE.remove(ownerUuid);
            if (stale != null) {
                stale.cleanup();
            } else {
                PUPPETS.remove(puppet.getUUID());
                PUPPET_DISGUISE.remove(puppet.getUUID());
                puppet.discard();
            }
            return true;
        }
        String disguiseName = PUPPET_DISGUISE.getOrDefault(
                puppet.getUUID(), owner.getGameProfile().getName());
        ServerPlayer victim = level.getServer().getPlayerList().getPlayerByName(disguiseName);
        if (victim == null) {
            victim = owner;
        }
        SRERole performerRole = TMMRoles.getRole(PerformerProvider.ID);
        if (performerRole != null) {
            Vec3 look = puppet.getLookAngle().normalize();
            double off = PerformerConstants.CORPSE_FORWARD_OFFSET_BLOCKS;
            double sx = puppet.getX() + look.x * off;
            double sz = puppet.getZ() + look.z * off;
            spawnPuppetCorpse(level, victim, attacker, performerRole, deathReason,
                    sx, puppet.getY(), sz, puppet.getYRot());
        }
        if (attacker != null
                && !attacker.getUUID().equals(ownerUuid)
                && !SREGameWorldComponent.isKillerTeamStatic(attacker)
                && PerformerConstants.PUPPET_KILL_REWARD_COINS > 0) {
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(owner);
            if (shop != null) {
                shop.award(PerformerConstants.PUPPET_KILL_REWARD_COINS, LedgerCategory.MODIFIER_EFFECT);
            }
        }
        stopPlayback(owner, StopReason.FORCED, deathReason.getPath());
        return true;
    }

    private static @Nullable PlayerBodyEntity spawnPuppetCorpse(@NotNull ServerLevel level,
            @NotNull Player victim, @Nullable ServerPlayer attacker, @Nullable SRERole role,
            @NotNull ResourceLocation deathReason, double x, double y, double z, float yaw) {
        if (!(TMMEntities.PLAYER_BODY.create(level) instanceof PlayerBodyEntity body)) {
            return null;
        }
        AttributeInstance scaleAttr = body.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(victim.getAttributeValue(Attributes.SCALE));
        }
        PlayerBodyEntityComponent component = body.getComponent();
        if (attacker != null) {
            component.setKillerUuid(attacker.getUUID(), false);
        }
        component.setDeathReason(deathReason.toString(), false);
        body.setPlayerUuid(victim.getUUID());
        component.setOwnerName(victim.getScoreboardName(), false);
        body.moveTo(x, y, z, yaw, 0.0F);
        body.setYRot(yaw);
        body.setYHeadRot(yaw);
        body.setYBodyRot(yaw);
        level.addFreshEntity(body);
        SRERole resolvedRole = role != null ? role : RoleUtils.getPlayerRole(victim);
        if (resolvedRole != null) {
            component.playerRole = resolvedRole.identifier();
        }
        component.sync();
        return body;
    }

    public static int getPlaybackTicksRemaining(@NotNull Player player) {
        ActivePlayback playback = ACTIVE.get(player.getUUID());
        return playback == null ? 0 : playback.remainingTicks();
    }

    public static int getPlaybackPerformedTicks(@NotNull Player player) {
        ActivePlayback playback = ACTIVE.get(player.getUUID());
        return playback == null ? 0 : playback.performedTicks;
    }

    public static boolean isPuppet(@Nullable Entity entity) {
        return entity instanceof PerformerPuppetEntity
                && entity.getTags().contains(PerformerConstants.PUPPET_TAG)
                && PUPPETS.containsKey(entity.getUUID());
    }

    public static @Nullable UUID findOwner(@Nullable Entity entity) {
        if (!isPuppet(entity)) {
            return null;
        }
        for (Map.Entry<UUID, ActivePlayback> entry : ACTIVE.entrySet()) {
            if (entry.getValue().puppet == entity) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** 查找皮套对应的活跃表演者实体（用于手雷爆炸索敌，避免伪装死人后皮套免疫手雷）。 */
    public static @Nullable ServerPlayer ownerOf(@Nullable PerformerPuppetEntity puppet) {
        if (puppet == null || !isPuppet(puppet)) {
            return null;
        }
        for (ActivePlayback playback : ACTIVE.values()) {
            if (playback.puppet == puppet) {
                return playback.owner;
            }
        }
        return null;
    }

    /** 由 {@link FengLiangRoleTicker} 每 tick 驱动。 */
    public static void tickServer(@NotNull MinecraftServer server) {
        List<UUID> finished = new ArrayList<>();
        for (Map.Entry<UUID, ActivePlayback> entry : ACTIVE.entrySet()) {
            if (entry.getValue().tickAndShouldFinish()) {
                finished.add(entry.getKey());
            }
        }
        for (UUID uuid : finished) {
            ServerPlayer owner = server.getPlayerList().getPlayer(uuid);
            if (owner != null && !owner.hasDisconnected()) {
                stopPlayback(owner, StopReason.NATURAL, null);
            } else {
                ActivePlayback p = ACTIVE.remove(uuid);
                if (p != null) {
                    p.cleanup();
                }
            }
        }
        PUPPETS.entrySet().removeIf(e -> {
            if (e.getValue().isRemoved()) {
                PUPPET_DISGUISE.remove(e.getKey());
                return true;
            }
            return false;
        });
    }

    /** 对局结束或停服清场，避免残留幽灵皮套与伪装表条目。 */
    public static void cleanupAll() {
        for (ActivePlayback playback : ACTIVE.values()) {
            playback.cleanup();
        }
        ACTIVE.clear();
        for (PerformerPuppetEntity puppet : PUPPETS.values()) {
            puppet.discard();
        }
        PUPPETS.clear();
        PUPPET_DISGUISE.clear();
        READY.clear();
    }

    private static void stopPlayback(@NotNull ServerPlayer owner, @NotNull StopReason reason,
            @Nullable String weaponName) {
        ActivePlayback playback = ACTIVE.remove(owner.getUUID());
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.getNullable(owner);
        if (playback == null && (component == null || !component.isPlaying())) {
            return;
        }
        if (playback != null) {
            playback.cleanup();
        }
        if (component != null) {
            component.finishPlaybackStage();
        }
        READY.remove(owner.getUUID());
        if (reason == StopReason.SILENT) {
            return;
        }
        if (component != null) {
            component.applyPlaybackCooldown();
        }
        if (reason == StopReason.FORCED && weaponName != null && !owner.hasDisconnected()) {
            owner.displayClientMessage(
                    Component.translatable("message.fengliang.performer.playback_broken", weaponName), true);
        }
    }

    private enum StopReason {
        NATURAL, MANUAL, FORCED, SILENT
    }

    private record RecordingData(List<PerformerReplayFrame> frames, List<PerformerRecordedAction> actions) {
        static @Nullable RecordingData fromComponent(@NotNull PerformerPlayerComponent component) {
            if (component.recordedFrames.isEmpty()) {
                return null;
            }
            return new RecordingData(new ArrayList<>(component.recordedFrames),
                    new ArrayList<>(component.recordedActions));
        }

        int durationTicks() {
            return this.frames.size();
        }
    }

    private static final class ActivePlayback {
        private final ServerPlayer owner;
        private final PerformerPuppetEntity puppet;
        private final PerformerPlaybackFakePlayer proxy;
        private final List<PerformerReplayFrame> frames;
        private final Map<Integer, List<PerformerRecordedAction>> actionsByTick = new HashMap<>();
        private final Set<Integer> attackTicks = new HashSet<>();
        private final String disguiseName;
        private final Map<EquipmentSlot, ItemStack> lastSentEquipment = new EnumMap<>(EquipmentSlot.class);
        private int frameIndex;
        private int performedTicks;
        private long lastTickedWorldTime = Long.MIN_VALUE;
        private int lastArmSwingFrame = Integer.MIN_VALUE / 2;
        private InteractionHand lastArmSwingHand;
        private static final int ARM_SWING_DEDUPE_TICKS = 8;
        /** 刀前摇开始帧集合（用于补播举刀音效 ITEM_KNIFE_PREPARE）。 */
        private final Set<Integer> knifeWindupStartFrames = new HashSet<>();

        private ActivePlayback(ServerPlayer owner, PerformerPuppetEntity puppet, PerformerPlaybackFakePlayer proxy,
                List<PerformerReplayFrame> frames,
                List<PerformerRecordedAction> actions, String disguiseName) {
            this.owner = owner;
            this.puppet = puppet;
            this.proxy = proxy;
            this.frames = frames;
            this.disguiseName = disguiseName;
            for (PerformerRecordedAction action : actions) {
                this.actionsByTick.computeIfAbsent(action.tick, k -> new ArrayList<>()).add(action);
                if (action.type == PerformerRecordedAction.Type.ATTACK) {
                    this.attackTicks.add(action.tick);
                }
                if ((action.type == PerformerRecordedAction.Type.KNIFE_STAB
                        || action.type == PerformerRecordedAction.Type.BAYONET_STAB)
                        && action.chargeTicks > 0) {
                    this.knifeWindupStartFrames.add(Math.max(0, action.tick - action.chargeTicks));
                }
            }
        }

        private static @Nullable ActivePlayback create(@NotNull ServerPlayer owner,
                @NotNull PerformerPlayerComponent component, @NotNull RecordingData data) {
            ServerLevel level = owner.serverLevel();
            PerformerReplayFrame first = data.frames().get(0);
            UUID disguiseUuid = component.getSelectedTarget();
            String name = component.getSelectedTargetName();

            PerformerPuppetEntity puppet = new PerformerPuppetEntity(FengLiangEntities.PERFORMER_PUPPET, level);
            puppet.addTag(PerformerConstants.PUPPET_TAG);
            ServerPlayer disguisePlayer = level.getServer() == null ? null
                    : level.getServer().getPlayerList().getPlayerByName(name);
            puppet.setOwner(disguisePlayer != null ? disguisePlayer : owner);
            puppet.setNoGravity(true);
            puppet.setInvulnerable(true);
            puppet.setPersistenceRequired();
            puppet.setPos(first.x(), first.y(), first.z());
            puppet.setYRot(first.yaw());
            puppet.setXRot(first.pitch());
            puppet.setYHeadRot(first.headYaw());
            puppet.setYBodyRot(first.bodyYaw());
            first.syncVisibleEquipmentTo(puppet);

            PerformerPlaybackFakePlayer proxy = new PerformerPlaybackFakePlayer(
                    level, PerformerPlaybackFakePlayer.createProxyProfile(owner.getUUID()),
                    owner.getUUID(), disguiseUuid, name);
            proxy.setPos(first.x(), first.y(), first.z());
            proxy.setYRot(first.yaw());
            proxy.setXRot(first.pitch());
            first.applyInventoryTo(proxy);

            return new ActivePlayback(owner, puppet, proxy,
                    new ArrayList<>(data.frames()), new ArrayList<>(data.actions()), name);
        }

        private boolean spawn() {
            boolean ok = this.owner.serverLevel().addFreshEntity(this.puppet);
            if (ok) {
                PUPPETS.put(this.puppet.getUUID(), this.puppet);
            }
            return ok;
        }

        private int remainingTicks() {
            return Math.max(0, this.frames.size() - this.frameIndex);
        }

        private boolean hasAttackNear(int frame) {
            return this.attackTicks.contains(frame)
                    || this.attackTicks.contains(frame - 1)
                    || this.attackTicks.contains(frame + 1);
        }

        private boolean tickAndShouldFinish() {
            long worldTime = this.owner.serverLevel().getGameTime();
            if (this.lastTickedWorldTime == worldTime) {
                return false;
            }
            this.lastTickedWorldTime = worldTime;
            if (this.puppet.isRemoved() || this.frameIndex >= this.frames.size()) {
                return true;
            }
            if (this.owner.hasDisconnected() || this.owner.isRemoved()
                    || !PlayerParticipation.isActive(this.owner)) {
                return true;
            }

            // 驱动代理玩家冷却计时器，避免首枪之后所有后续冷却永不递减。
            this.proxy.getCooldowns().tick();

            PerformerReplayFrame frame = this.frames.get(this.frameIndex);
            applyFrame(frame);
            if (this.knifeWindupStartFrames.contains(this.frameIndex)) {
                this.puppet.level().playSound(null, this.puppet.getX(), this.puppet.getEyeY(),
                        this.puppet.getZ(), TMMSounds.ITEM_KNIFE_PREPARE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            List<PerformerRecordedAction> actions = this.actionsByTick.get(this.frameIndex);
            if (actions != null) {
                boolean killedThisTick = false;
                boolean attackThisTick = hasAttackNear(this.frameIndex);
                for (PerformerRecordedAction action : actions) {
                    applyArmSwing(action);
                    killedThisTick |= PerformerActionExecutor.performAction(
                            this.owner, this.proxy, this.puppet, action, this.disguiseName,
                            killedThisTick, attackThisTick);
                }
            }
            this.frameIndex++;
            this.performedTicks = this.frameIndex;
            return this.frameIndex >= this.frames.size();
        }

        private void applyArmSwing(PerformerRecordedAction action) {
            InteractionHand hand = action.hand == null ? InteractionHand.MAIN_HAND : action.hand;
            switch (action.type) {
                case ATTACK, SWING_MAIN_HAND, KNIFE_STAB, BAYONET_STAB, BAYONET_KNOCKBACK,
                        GRENADE_THROW, DOOR_LOCK -> swing(hand);
                case SWING_OFF_HAND -> swing(InteractionHand.OFF_HAND);
                case USE_MAIN_HAND, USE_OFF_HAND -> {
                    ItemStack held = this.puppet.getItemInHand(hand);
                    if (!PerformerServerHooks.isChargeWeapon(held) && held.getUseAnimation() == UseAnim.NONE) {
                        swing(hand);
                    }
                }
                default -> {
                }
            }
        }

        private void swing(InteractionHand hand) {
            if (this.lastArmSwingHand == hand
                    && this.frameIndex - this.lastArmSwingFrame < ARM_SWING_DEDUPE_TICKS) {
                return;
            }
            this.lastArmSwingHand = hand;
            this.lastArmSwingFrame = this.frameIndex;
            this.puppet.swing(hand, true);
            this.puppet.triggerReplaySwing(hand);
        }

        private void applyFrame(PerformerReplayFrame frame) {
            this.puppet.setPos(frame.x(), frame.y(), frame.z());
            this.puppet.setYRot(frame.yaw());
            this.puppet.setXRot(frame.pitch());
            this.puppet.setYHeadRot(frame.headYaw());
            this.puppet.setYBodyRot(frame.bodyYaw());
            this.puppet.setShiftKeyDown(frame.sneaking());
            this.puppet.setSprinting(frame.sprinting());
            Pose pose = frame.pose();
            this.puppet.setReplayPose(pose);
            this.puppet.setReplaySitting(frame.sitting());
            this.puppet.setReplayDimensions(frame.width(), frame.height(), frame.eyeHeight());
            if (pose == Pose.SLEEPING) {
                if (frame.sleepingPosition() != null) {
                    this.puppet.setSleepingPos(frame.sleepingPosition());
                }
            } else if (this.puppet.getSleepingPos().isPresent()) {
                this.puppet.clearSleepingPos();
            }
            boolean using = frame.usingItem() && frame.activeHand() != null;
            this.puppet.setReplayUseState(
                    using,
                    using ? frame.activeHand() : InteractionHand.MAIN_HAND,
                    using ? frame.itemUseTimeLeft() : 0);
            frame.syncVisibleEquipmentTo(this.puppet);
            syncChangedEquipmentToTrackers();

            this.proxy.setPos(frame.x(), frame.y(), frame.z());
            this.proxy.setYRot(frame.yaw());
            this.proxy.setXRot(frame.pitch());
            this.proxy.setYHeadRot(frame.headYaw());
            this.proxy.yBodyRot = frame.bodyYaw();
            this.proxy.setShiftKeyDown(frame.sneaking());
            this.proxy.setSprinting(frame.sprinting());
            this.proxy.setPose(pose);
            frame.applyInventoryTo(this.proxy);
            if (using) {
                ItemStack held = frame.getStackInHand(frame.activeHand());
                UseAnim anim = held.getUseAnimation();
                if (anim != UseAnim.EAT && anim != UseAnim.DRINK && !PerformerServerHooks.isChargeWeapon(held)) {
                    if (!this.proxy.isUsingItem() || this.proxy.getUsedItemHand() != frame.activeHand()) {
                        this.proxy.startUsingItem(frame.activeHand());
                    }
                    this.proxy.setReplayItemUseTimeLeft(frame.itemUseTimeLeft());
                } else if (this.proxy.isUsingItem()) {
                    this.proxy.stopUsingItem();
                }
            } else if (this.proxy.isUsingItem()) {
                this.proxy.stopUsingItem();
            }
        }

        /** 仅在护甲发生变化时向当前追踪皮套的玩家发送增量装备包，保留物品组件/皮肤且避免跨维广播。 */
        private void syncChangedEquipmentToTrackers() {
            List<Pair<EquipmentSlot, ItemStack>> changed = null;
            for (EquipmentSlot slot : PerformerPuppetEntity.ARMOR_SLOTS) {
                ItemStack current = this.puppet.getItemBySlot(slot);
                ItemStack prev = this.lastSentEquipment.get(slot);
                boolean same = prev != null
                        && ((prev.isEmpty() && current.isEmpty())
                                || (prev.getCount() == current.getCount()
                                        && ItemStack.isSameItemSameComponents(prev, current)));
                if (!same) {
                    ItemStack copy = current.isEmpty() ? ItemStack.EMPTY : current.copy();
                    this.lastSentEquipment.put(slot, copy);
                    if (changed == null) {
                        changed = new ArrayList<>(PerformerPuppetEntity.ARMOR_SLOTS.length);
                    }
                    changed.add(Pair.of(slot, copy));
                }
            }
            if (changed == null || changed.isEmpty()) {
                return;
            }
            ClientboundSetEquipmentPacket packet = new ClientboundSetEquipmentPacket(this.puppet.getId(), changed);
            for (ServerPlayer viewer : PlayerLookup.tracking(this.puppet)) {
                viewer.connection.send(packet);
            }
        }

        private void cleanup() {
            PUPPETS.remove(this.puppet.getUUID());
            PUPPET_DISGUISE.remove(this.puppet.getUUID());
            this.puppet.discard();
        }
    }
}
