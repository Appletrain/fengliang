package com.fengliang;

import com.fengliang.network.PerformerPuppetS2CPayload;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.PlayerBodyEntityComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.index.TMMEntities;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 表演者播放阶段的统一服务端管理器：可见皮套、回放代理玩家、阶段收束与强制结束。
 *
 * <p>可见皮套使用本模组自有的 {@code noellesroles:performer_puppet}
 * （{@link PerformerPuppetEntity}）：实体类继承上游 {@code PuppeteerBodyEntity}，
 * 因此装备槽、{@code setOwner} 皮肤档案、上游 {@code RoleNameRenderer} 的头顶伪装名
 * 都照旧生效；客户端渲染则由 {@code PerformerPuppetRenderer}（真正的
 * {@code LivingEntityRenderer} + {@code PlayerModel}）负责，替代早前
 * 「取消上游渲染器 + 临时 RemotePlayer」的做法。
 *
 * <p>注意：上游 {@code RoleNameRenderer} 会为 {@code PuppeteerBodyEntity} 单独绘制头顶
 * 玩家名（用 {@code getOwnerUuid()} 查名字）。本模组在
 * {@code OnRenderRoleName.RENDER_PUPPETEER} 上对本模组皮套返回 {@code TRUE}，
 * 即「强制绘制伪装名」——§9.4 口径：伪装名对所有视角可见，用于制造欺骗性。
 * 判定用同步到客户端的 {@code PUPPET_CUSTOM_NAME}（entity tag 客户端读不到）；
 * 详见 {@code com.fengliang.client.FengLiangClient}。自建渲染器因此不再画任何名条。
 */
public final class PerformerPlaybackManager {

    private static final Map<UUID, ActivePlayback> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, RecordingData> READY = new ConcurrentHashMap<>();
    /** 所有已生成皮套（含刚生成但尚未进入 ACTIVE 的），用于孤儿清理与命中判定。 */
    private static final Map<UUID, PuppeteerBodyEntity> PUPPETS = new ConcurrentHashMap<>();
    /** 皮套 -> 录制时选择的伪装身份名，用于皮套被击杀后生成对应皮肤的尸体。 */
    private static final Map<UUID, String> PUPPET_DISGUISE = new ConcurrentHashMap<>();

    private PerformerPlaybackManager() {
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
        // 一份录像只能播放一次：ActivePlayback 已拷走帧数据，这里立刻清掉组件里的原份，
        // 下次按 G 才不会又把同一份录像取出来重播。
        component.consumeRecording();
        component.beginPlaybackLock(data.durationTicks());
        return true;
    }

    /** 录制结束时把轨迹/动作缓存到服务端稳定表，防止组件瞬态字段被清掉后无法播放。 */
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
     * 用武器击杀皮套：生成对应皮肤 / 死因的「mod 特殊死亡」尸体（职业显示表演者），
     * 并给表演者结算奖励。
     *
     * <p>规则：皮套被「非本人、且非杀手同伙」的玩家击杀时，奖励 {@link PerformerConstants#PUPPET_KILL_REWARD_COINS} 金币。
     * 自己或杀手同伙击杀则不奖励。
     */
    public static boolean killPuppetByWeapon(@NotNull PuppeteerBodyEntity puppet,
            @Nullable ServerPlayer attacker, @NotNull ResourceLocation deathReason) {
        UUID ownerUuid = findOwner(puppet);
        if (ownerUuid == null || !(puppet.level() instanceof ServerLevel level)) {
            return false;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerUuid);
        if (owner == null) {
            return false;
        }
        String disguiseName = PUPPET_DISGUISE.getOrDefault(
                puppet.getUUID(), owner.getGameProfile().getName());
        ServerPlayer victim = level.getServer().getPlayerList().getPlayerByName(disguiseName);
        if (victim == null) {
            victim = owner;
        }
        SRERole performerRole = TMMRoles.getRole(PerformerProvider.ID);
        if (performerRole != null) {
            // §9.3 修正：尸体用「录制死亡帧坐标 + 沿视线前移 1 格」，
            // 修复皮套带向下速度沉进地板 / 倒地穿地 / 偏心。
            // 皮套当前位置即最后一帧轨迹（脚底 Y 来自录制时玩家经过碰撞结算的真实脚底），
            // 故 X/Z 沿视线前移、Y 保持录制脚底即可。
            Vec3 look = puppet.getLookAngle().normalize();
            double off = PerformerConstants.CORPSE_FORWARD_OFFSET_BLOCKS;
            double sx = puppet.getX() + look.x * off;
            double sz = puppet.getZ() + look.z * off;
            // 朝向必须随位置一起在入世界前写死，否则客户端 yBodyRot 与 yHeadRot 会永久错开，
            // 表现为「尸体一直扭着头」。详见 spawnPuppetCorpse 的注释。
            spawnPuppetCorpse(level, victim, attacker, performerRole, deathReason,
                    sx, puppet.getY(), sz, puppet.getYRot());
        }
        if (attacker != null
                && !attacker.getUUID().equals(ownerUuid)
                && !SREGameWorldComponent.isKillerTeamStatic(attacker)
                && PerformerConstants.PUPPET_KILL_REWARD_COINS > 0) {
            SREPlayerShopComponent.KEY.get(owner)
                    .addToBalance(PerformerConstants.PUPPET_KILL_REWARD_COINS);
        }
        stopPlayback(owner, StopReason.FORCED, deathReason.getPath());
        return true;
    }

    /**
     * 自建「皮套尸体」：与上游 {@code GameUtils.spawnBodyEntity} 字段等价，但
     * <b>位置与朝向全部在入世界之前写死</b>。
     *
     * <p>为什么不直接调上游方法——{@code ClientboundAddEntityPacket(entity, serverEntity)} 里的
     * 位置与朝向取的<b>不是实体实时值</b>，而是 {@code ServerEntity} 内部缓存的快照
     * （{@code getPositionBase()} / {@code getLastSentXRot()} / {@code getLastSentYRot()} /
     * {@code getLastSentYHeadRot()}），而 {@code ServerEntity} 是在 {@code addFreshEntity}
     * 内部构造的。上游方法是「先入世界、再由调用方改朝向」，于是：
     *
     * <ol>
     *   <li>客户端从添加实体包拿到的是旧快照（伪装玩家朝向），
     *       {@code LivingEntity.recreateFromPacket} 把 {@code yBodyRot}/{@code yHeadRot} 全写成它；</li>
     *   <li>下一 tick {@code ServerEntity.sendChanges()} 发现头朝向变了，补发
     *       {@code ClientboundRotateHeadPacket}，把客户端 {@code yHeadRot} 改成皮套朝向；</li>
     *   <li>{@code yBodyRot} 没有任何数据包能再改，于是渲染时
     *       {@code netHeadYaw = yHeadRot - yBodyRot} 恒定不为 0 —— 尸体永久「扭着头」。
     *       静止实体在 {@code LivingEntity.tick()} 里 {@code tickHeadTurn} 的目标就是自身
     *       {@code yBodyRot}（只有移动/攻击才改），所以这个偏差不会自愈。</li>
     * </ol>
     *
     * <p>把 {@code moveTo} 与 {@code setYRot}/{@code setYHeadRot} 挪到 {@code addFreshEntity}
     * 之前，快照一开始就是死亡姿态，客户端 {@code yBodyRot} 与 {@code yHeadRot} 同值，
     * 头部与身体自然对齐；顺带消掉「尸体先在伪装玩家身边闪一帧再瞬移」的跳变。
     */
    private static @Nullable PlayerBodyEntity spawnPuppetCorpse(@NotNull ServerLevel level,
            @NotNull Player victim, @Nullable ServerPlayer attacker, @Nullable SRERole role,
            @NotNull ResourceLocation deathReason, double x, double y, double z, float yaw) {
        if (!(TMMEntities.PLAYER_BODY.create(level) instanceof PlayerBodyEntity body)) {
            return null;
        }
        // 与上游一致：尸体沿用伪装目标的体型缩放。
        body.getAttribute(Attributes.SCALE).setBaseValue(victim.getAttributeValue(Attributes.SCALE));
        PlayerBodyEntityComponent component = body.getComponent();
        if (attacker != null) {
            component.setKillerUuid(attacker.getUUID(), false);
        }
        component.setDeathReason(deathReason.toString(), false);
        body.setPlayerUuid(victim.getUUID());
        component.setOwnerName(victim.getScoreboardName(), false);
        // 关键：位置 + 朝向都在入世界之前写好，客户端添加实体包拿到的就是这几个值。
        // yRot 必须与 yHeadRot 同值：客户端会把 yRot 写进 yRot、把 headYaw 同时写进
        // yBodyRot 与 yHeadRot，两者只要有一点差值，渲染出来的头就是歪的。
        body.moveTo(x, y, z, yaw, 0.0F);
        body.setYRot(yaw);
        body.setYHeadRot(yaw);
        body.setYBodyRot(yaw);
        level.addFreshEntity(body);
        // 故意不调 setCorpseInventoryFromPlayerInventory：上游那条路径是「玩家真的死了」，
        // 而这里的 victim 是活着的伪装目标，把他的背包塞进尸体等于给所有人一个
        // 「掏活人背包」的漏洞。皮套尸体只保留外观与死因。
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
        return entity instanceof PuppeteerBodyEntity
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
            if (owner != null) {
                stopPlayback(owner, StopReason.NATURAL, null);
            } else {
                ActivePlayback p = ACTIVE.remove(uuid);
                if (p != null) {
                    p.cleanup();
                }
            }
        }
        PUPPETS.entrySet().removeIf(e -> e.getValue().isRemoved());
    }

    /** 对局结束清场，避免下一局残留幽灵皮套。 */
    public static void cleanupAll() {
        for (ActivePlayback playback : ACTIVE.values()) {
            playback.cleanup();
        }
        ACTIVE.clear();
        for (PuppeteerBodyEntity puppet : PUPPETS.values()) {
            puppet.discard();
        }
        PUPPETS.clear();
        READY.clear();
    }

    private static void stopPlayback(@NotNull ServerPlayer owner, @NotNull StopReason reason,
            @Nullable String weaponName) {
        ActivePlayback playback = ACTIVE.remove(owner.getUUID());
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(owner);
        if (playback == null && !component.isPlaying()) {
            return;
        }
        if (playback != null) {
            playback.cleanup();
        }
        component.finishPlaybackStage();
        READY.remove(owner.getUUID());
        if (reason == StopReason.SILENT) {
            return;
        }
        component.applyPlaybackCooldown();
        if (reason == StopReason.FORCED && weaponName != null) {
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
        private final PuppeteerBodyEntity puppet;
        private final PerformerPlaybackFakePlayer proxy;
        private final List<PerformerReplayFrame> frames;
        private final Map<Integer, List<PerformerRecordedAction>> actionsByTick = new HashMap<>();
        /**
         * 存在真实 {@code ATTACK} 的 tick。
         *
         * <p>左键打中人时客户端会同时发「攻击包 + 挥手包」，两条记录落在同一 tick；
         * 该集合用来让「挥手」在已有 ATTACK 的 tick 上只做动画，不重复结算，
         * 避免一次挥击在回放里结算两遍（例如球棒连杀两人）。
         */
        private final Set<Integer> attackTicks = new HashSet<>();
        private final String disguiseName;
        private int frameIndex;
        private int performedTicks;
        private long lastTickedWorldTime = Long.MIN_VALUE;
        /** 挥动脉冲序号：每记一次挥动就自增，随视觉包下发，客户端据此补播漏掉的挥手动画。 */
        private int swingSeq;
        private String swingHand = PerformerPuppetS2CPayload.HAND_NONE;
        /**
         * 上一次真正演出的挥手帧与手别。
         *
         * <p>同一次左键在时间线上可能出现两条挥手类动作（`SWING` 与 `ATTACK`，或客户端连发），
         * 逐条照演就是「连挥两下」。这里把相邻 1 tick 内、同一只手的重复挥手合并成一次 ——
         * 真人攻击冷却远大于 1 tick，不会误合并真实的连击。
         */
        private int lastArmSwingFrame = Integer.MIN_VALUE / 2;
        private InteractionHand lastArmSwingHand;
        /** 同一只手在这个帧距内的重复挥手视为同一次（球棒/刀攻击冷却都在 10 tick 以上）。 */
        private static final int ARM_SWING_DEDUPE_TICKS = 8;
        /** 生效帧 -> 视觉提示（含录制时真实的蓄力 tick 数）。 */
        private final Map<Integer, VisualCue> visualCues = new HashMap<>();
        private String lastVisualData = "";
        /** 上一帧的视觉相位，用来在「进入前摇」的那一 tick 补举刀音效。 */
        private String lastPhase = PerformerPuppetS2CPayload.PHASE_IDLE;

        private record VisualCue(int effectTick, int chargeTicks, String fireType) {
        }

        private ActivePlayback(ServerPlayer owner, PuppeteerBodyEntity puppet, PerformerPlaybackFakePlayer proxy,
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
                String fire = fireTypeOf(action.type);
                if (fire != null) {
                    // 同一 tick 多个动作只取第一个，避免同帧重复挥臂。
                    this.visualCues.putIfAbsent(action.tick,
                            new VisualCue(action.tick, action.chargeTicks, fire));
                }
            }
        }

        private static @Nullable String fireTypeOf(PerformerRecordedAction.Type type) {
            return switch (type) {
                case GUN_SHOOT, SNIPER_SHOOT -> "GUN";
                case KNIFE_STAB, BAYONET_STAB -> "KNIFE";
                case GRENADE_THROW -> "GRENADE";
                case SHOTGUN_FIRE -> "SHOTGUN";
                case ATTACK -> "MELEE";
                default -> null;
            };
        }

        private static @Nullable ActivePlayback create(@NotNull ServerPlayer owner,
                @NotNull PerformerPlayerComponent component, @NotNull RecordingData data) {
            ServerLevel level = owner.serverLevel();
            PerformerReplayFrame first = data.frames().get(0);
            UUID disguiseUuid = component.getSelectedTarget();
            String name = component.getSelectedTargetName();

            // 可见皮套：本模组自有的 performer_puppet 实体类型。类仍继承上游 PuppeteerBodyEntity，
            // 因此装备槽、皮肤档案、头顶伪装名与命中结算全部沿用上游；渲染则走自建
            // PerformerPuppetRenderer（LivingEntityRenderer + PlayerModel）。
            PerformerPuppetEntity puppet = new PerformerPuppetEntity(FengLiangEntities.PERFORMER_PUPPET, level);
            puppet.addTag(PerformerConstants.PUPPET_TAG);
            // 皮肤来自伪装身份：setOwner 会把该玩家的 GameProfile 写进 skinProfile。
            // 目标玩家离线时退回表演者本人，至少不会是默认皮肤。
            // 顺序：先 setOwner 再设其它外观字段，避免将来上游 setOwner 若顺带改 customName 时被覆盖。
            ServerPlayer disguisePlayer = level.getServer() == null ? null
                    : level.getServer().getPlayerList().getPlayerByName(name);
            puppet.setOwner(disguisePlayer != null ? disguisePlayer : owner);
            /*
             * customName 仅作「服务端侧可读标记」保留：上游 PuppeteerBodyEntity 把
             * setCustomName 覆写成了空实现（method_5665 直接 return），这句实际不会写入
             * 任何数据；客户端的皮套判定已改用 S2C 视觉包的实体 id（见
             * PerformerConstants.isFengLiangPuppet），不再依赖这里。
             */
            puppet.setCustomName(Component.literal(PerformerConstants.PUPPET_CUSTOM_NAME));
            puppet.setCustomNameVisible(false);
            puppet.setNoGravity(true);
            // 皮套只由本模组的武器命中逻辑结算，普通伤害一律不生效。
            puppet.setInvulnerable(true);
            // 让上游 tick() 在 super.tick() 之后立刻返回，避免它的生命周期 / 主人逻辑干扰回放。
            puppet.setPersistenceRequired();
            puppet.setPos(first.x(), first.y(), first.z());
            puppet.setYRot(first.yaw());
            puppet.setXRot(first.pitch());
            puppet.setYHeadRot(first.headYaw());
            puppet.setYBodyRot(first.bodyYaw());
            first.syncVisibleEquipmentTo(puppet);

            PerformerPlaybackFakePlayer proxy = new PerformerPlaybackFakePlayer(
                    level, new GameProfile(owner.getUUID(), "[PerformerReplay] " + name),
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

        /**
         * 这一 tick（含相邻 ±1 tick）是否存在真实 {@code ATTACK}。
         *
         * <p>左键打中人时客户端会连发「攻击包 + 挥手包」，两条记录理论上同 tick，但包的
         * 处理顺序与录制 tick 的推进可能让它落到相邻帧。留一帧余量，避免同一次挥击
         * 被「挥手」和「攻击」各结算一遍 —— 那会表现为一棒连杀两人。
         */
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
            if (!GameUtils.isPlayerAliveAndSurvival(this.owner)) {
                return true;
            }

            PerformerReplayFrame frame = this.frames.get(this.frameIndex);
            applyFrame(frame);
            broadcastVisual(this.frameIndex);
            List<PerformerRecordedAction> actions = this.actionsByTick.get(this.frameIndex);
            if (actions != null) {
                boolean killedThisTick = false;
                boolean attackThisTick = hasAttackNear(this.frameIndex);
                for (PerformerRecordedAction action : actions) {
                    // 手臂动作与录制时一致：给皮套补一次挥手，服务端会广播动画包给客户端。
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

        /**
         * 让皮套「在录制时挥过手的那一 tick」也挥一次。
         *
         * <p>只有真人真的会挥手的动作才补：左键普攻、空挥、下刀、投雷、方块交互。
         * 开枪 / 开火 / 松手 / 长按类物品（刀、手雷、霰弹枪、弓、弩…）都不补 ——
         * 旧版对枪击也补挥手，观感就是「开枪时抡了一下手」。
         */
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

        /**
         * 真正挥一次手。
         *
         * <p>去重：同一次左键在时间线上可能落成多条挥手类动作（`SWING` + `ATTACK`，
         * 或按住左键时客户端每几 tick 重发一个挥手包），逐条照演就是「连挥两下」。
         * 这里把「{@value #ARM_SWING_DEDUPE_TICKS} 帧内、同一只手」的重复挥手合并成一次。
         * 球棒 / 刀的真实攻击冷却都在 10 tick 以上，不会被误合并。
         */
        private void swing(InteractionHand hand) {
            if (this.lastArmSwingHand == hand
                    && this.frameIndex - this.lastArmSwingFrame < ARM_SWING_DEDUPE_TICKS) {
                return;
            }
            this.lastArmSwingHand = hand;
            this.lastArmSwingFrame = this.frameIndex;
            this.puppet.swing(hand, true);
            this.swingSeq++;
            this.swingHand = hand == InteractionHand.OFF_HAND
                    ? PerformerPuppetS2CPayload.HAND_OFF
                    : PerformerPuppetS2CPayload.HAND_MAIN;
            // 挥手必须立刻下发：走 2 tick 节流会让动作明显滞后于录制。
            sendVisual(computeVisual(this.frameIndex));
        }

        private void applyFrame(PerformerReplayFrame frame) {
            this.puppet.setPos(frame.x(), frame.y(), frame.z());
            this.puppet.setYRot(frame.yaw());
            this.puppet.setXRot(frame.pitch());
            this.puppet.setYHeadRot(frame.headYaw());
            this.puppet.setYBodyRot(frame.bodyYaw());
            this.puppet.setShiftKeyDown(frame.sneaking());
            this.puppet.setSprinting(frame.sprinting());
            /*
             * 姿态原样还原，不再把 SLEEPING 强制改成 STANDING —— 睡眠姿态、床朝向
             * 都由原版渲染链自己推导（LivingEntityRenderer.setupRotations 的 SLEEPING 分支）。
             */
            Pose pose = frame.parsePose();
            if (this.puppet instanceof PerformerPuppetEntity puppetEntity) {
                // pose 变化时实体内部会自己刷新包围盒（服务端不能只靠同步自动刷新）。
                puppetEntity.setReplayPose(pose);
                /*
                 * 坐姿与碰撞箱是原版同步拿不到的两项：
                 * - riding 由「真的骑上了什么」决定，皮套只复刻轨迹、从不是 passenger；
                 * - 碰撞箱在 LivingEntity 里固定取 EntityType 尺寸，不看 pose。
                 * 两者都在皮套实体上用录制帧的值覆写。
                 */
                puppetEntity.setReplaySitting(frame.sitting());
                puppetEntity.setReplayDimensions(frame.width(), frame.height(), frame.eyeHeight());
            } else {
                this.puppet.setPose(pose);
            }
            // 睡眠位置本身是 LivingEntity 的同步字段（SLEEPING_POS_ID），服务端写好后客户端能自己推床朝向。
            if (pose == Pose.SLEEPING) {
                if (frame.sleepingPosition() != null) {
                    this.puppet.setSleepingPos(frame.sleepingPosition());
                }
            } else if (this.puppet.getSleepingPos().isPresent()) {
                this.puppet.clearSleepingPos();
            }
            frame.syncVisibleEquipmentTo(this.puppet);
            // LivingEntity 的手持/护甲槽不会自动同步给客户端；客户端渲染 mixin 要读主手物品，
            // 所以装备变化时必须显式广播（只在变化时发，避免每 tick 一个包）。
            syncEquipmentToClients();

            this.proxy.setPos(frame.x(), frame.y(), frame.z());
            this.proxy.setYRot(frame.yaw());
            this.proxy.setXRot(frame.pitch());
            this.proxy.setYHeadRot(frame.headYaw());
            this.proxy.yBodyRot = frame.bodyYaw();
            this.proxy.setShiftKeyDown(frame.sneaking());
            this.proxy.setSprinting(frame.sprinting());
            this.proxy.setPose(frame.parsePose());
            frame.applyInventoryTo(this.proxy);
            // §8.5.2：纯视觉吃喝。食物/饮品在回放时绝不令代理（也绝不令皮套）真正完成食用，
            // 否则厨师、酒保、过敏等下游效果会被触发。因此 EAT/DRINK 帧不调用任何真实使用；
            // 其它使用类物品（如望远镜）仍由代理走原版使用流程。
            if (frame.usingItem() && frame.activeHand() != null) {
                ItemStack held = frame.getStackInHand(frame.activeHand());
                UseAnim anim = held.getUseAnimation();
                if (anim != UseAnim.EAT && anim != UseAnim.DRINK && !this.proxy.isUsingItem()) {
                    this.proxy.startUsingItem(frame.activeHand());
                    this.proxy.setReplayItemUseTimeLeft(frame.itemUseTimeLeft());
                }
            }
        }

        /**
         * 按录制时真实的前摇时长还原举械过程：
         * 刀/手雷有 chargeTicks（按下→生效），在生效帧前逐 tick 抬起；
         * 枪/球棒上游是即时开火/攻击，chargeTicks=0，因此没有前摇，只保持常驻举械，
         * 生效帧做一次后坐/挥击。
         *
         * <p>除此之外还会把这一帧的「正在使用物品」状态原样下发（using / activeHand / useTimeLeft），
         * 皮套据此进入原版使用状态，吃、喝、格挡、弓、弩、望远镜、号角、刷子、举刀、举雷
         * 的手臂姿势才会和录制时完全一致。
         */
        private String computeVisual(int frame) {
            PerformerReplayFrame f = this.frames.get(frame);
            ItemStack main = f.getStackInHand(InteractionHand.MAIN_HAND);
            String heldId = main.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(main.getItem()).toString();
            boolean weapon = main.is(TMMItems.KNIFE) || main.is(TMMItems.BAT)
                    || main.is(TMMItems.GRENADE) || main.is(TMMItemTags.GUNS);
            String phase = weapon ? PerformerPuppetS2CPayload.PHASE_RAISE
                    : PerformerPuppetS2CPayload.PHASE_IDLE;
            int progress = 0;
            String fireType = "NONE";
            int charge = 0;
            for (VisualCue cue : this.visualCues.values()) {
                int start = cue.effectTick() - cue.chargeTicks();
                if (cue.chargeTicks() > 0 && frame >= start && frame < cue.effectTick()) {
                    phase = PerformerPuppetS2CPayload.PHASE_WINDUP;
                    progress = (int) ((frame - start) * 100L / cue.chargeTicks());
                    fireType = cue.fireType();
                    charge = cue.chargeTicks();
                    break;
                }
                if (frame == cue.effectTick()) {
                    phase = PerformerPuppetS2CPayload.PHASE_FIRE;
                    fireType = cue.fireType();
                    charge = cue.chargeTicks();
                    break;
                }
                if (frame > cue.effectTick() && frame <= cue.effectTick() + 4) {
                    phase = PerformerPuppetS2CPayload.PHASE_RECOVER;
                    progress = (frame - cue.effectTick()) * 25;
                    fireType = cue.fireType();
                    break;
                }
            }

            boolean using = f.usingItem() && f.activeHand() != null;
            String activeHand = !using ? PerformerPuppetS2CPayload.HAND_NONE
                    : (f.activeHand() == InteractionHand.OFF_HAND
                    ? PerformerPuppetS2CPayload.HAND_OFF
                    : PerformerPuppetS2CPayload.HAND_MAIN);
            int useTimeLeft = using ? f.itemUseTimeLeft() : 0;

            return PerformerPuppetS2CPayload.encode(this.puppet.getId(), heldId, phase, progress,
                    fireType, charge, using, activeHand, useTimeLeft, this.swingSeq, this.swingHand,
                    itemId(EquipmentSlot.MAINHAND), itemId(EquipmentSlot.OFFHAND),
                    itemId(EquipmentSlot.HEAD), itemId(EquipmentSlot.CHEST),
                    itemId(EquipmentSlot.LEGS), itemId(EquipmentSlot.FEET),
                    f.sitting(), f.width(), f.height(), f.eyeHeight());
        }

        /** 取某个装备槽当前物品的注册表 id；空槽返回空串（客户端据此清空该槽）。 */
        private String itemId(@NotNull EquipmentSlot slot) {
            ItemStack stack = this.puppet.getItemBySlot(slot);
            return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }

        private void broadcastVisual(int frame) {
            String data = computeVisual(frame);
            playPhaseSound(data);
            boolean changed = !data.equals(this.lastVisualData);
            if (!changed && this.owner.serverLevel().getGameTime() % 2 != 0) {
                return;
            }
            this.lastVisualData = data;
            sendVisual(data);
        }

        /**
         * 相位切换时补一次性音效。
         *
         * <p>目前只补举刀：上游 {@code KnifeItem.use} 在按下右键的那一刻播
         * {@code ITEM_KNIFE_PREPARE}（那声「唰」）。回放端从来不调真实
         * {@code useItem}，所以这一声一直缺失，全靠这里补。
         *
         * <p>用 {@link #lastPhase} 做去重：视觉包每 tick 都算一遍，只在
         * 「刚刚进入 WINDUP」的那一帧出声，不会连成一片。
         */
        private void playPhaseSound(@NotNull String data) {
            String[] parts = data.split("\\|", -1);
            if (parts.length < 5) {
                return;
            }
            String phase = parts[2];
            if (phase.equals(this.lastPhase)) {
                return;
            }
            this.lastPhase = phase;
            if (!PerformerPuppetS2CPayload.PHASE_WINDUP.equals(phase)
                    || !"KNIFE".equals(parts[4])) {
                return;
            }
            this.puppet.level().playSound(null, this.puppet.getX(), this.puppet.getEyeY(),
                    this.puppet.getZ(), TMMSounds.ITEM_KNIFE_PREPARE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        private void sendVisual(String data) {
            MinecraftServer server = this.owner.serverLevel().getServer();
            if (server == null) {
                return;
            }
            PerformerPuppetS2CPayload payload = new PerformerPuppetS2CPayload(data);
            for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }

        /**
         * 第二通道：原版装备包，<b>每 tick 无条件重发</b>。
         *
         * <p>旧版只在「装备相对上一帧有变化」时发一次，结果恰好踩中最坏的时序：
         * 皮套是刚 {@code addFreshEntity} 的实体，{@code ServerLevel} 要到本 tick 末尾
         * 才会把新实体广播给客户端（{@code ClientboundAddEntityPacket}）。若本方法先跑，
         * 客户端 {@code level.getEntity(id)} 仍为 null，{@code ClientPlayNetworking}
         * 会静默丢弃这个装备包；而装备之后再也不变，服务端就再也不发 ——
         * 客户端槽位永久为空，手持物一个都不显示。
         *
         * <p>因此这里放弃「只在变化时发」的优化，改为每 tick 全量重发 6 槽。
         * 回放期间多出来的流量很小（每包约百余字节），换来的是「无论首发有没有被丢，
         * 下一 tick 一定补上」。客户端另有 S2C 视觉包这条主通道兜底。
         */
        private void syncEquipmentToClients() {
            MinecraftServer server = this.owner.serverLevel().getServer();
            if (server == null) {
                return;
            }
            List<Pair<EquipmentSlot, ItemStack>> slots = new ArrayList<>(EquipmentSlot.values().length);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot == EquipmentSlot.BODY) {
                    continue;
                }
                slots.add(Pair.of(slot, this.puppet.getItemBySlot(slot).copy()));
            }
            server.getPlayerList().broadcastAll(
                    new ClientboundSetEquipmentPacket(this.puppet.getId(), slots));
        }

        private void cleanup() {
            sendVisual(PerformerPuppetS2CPayload.clear(this.puppet.getId()));
            PUPPETS.remove(this.puppet.getUUID());
            PUPPET_DISGUISE.remove(this.puppet.getUUID());
            this.puppet.discard();
        }
    }
}
