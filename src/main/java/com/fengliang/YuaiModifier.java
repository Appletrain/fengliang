package com.fengliang;

import com.fengliang.network.YuaiRevealS2CPayload;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameInitialized;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.event.OnPlayerDeathWithKiller;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.events.ModifierAssigned;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 词条：雨爱 / Rain Love
 *
 * <p>核心口径：
 * <ul>
 *   <li>默认不可见；触发后只对持有者永久可见（靠 {@link YuaiRevealS2CPayload} 解锁本地词条列表）</li>
 *   <li>15% 出现率、每局最多 1 人、不限制最少人数</li>
 *   <li>只出现在平民 / 警长 / 杀手阵营（中立与杀手中立一律排除）</li>
 *   <li>仅当本局该阵营曾出现 ≥2 名存活成员且此后衰减为只剩持有者一人时触发，
 *       避免 1 杀手局开局 0.5 秒直接暴露</li>
 * </ul>
 */
public final class YuaiModifier {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "yuai");

    public static final int COLOR = 0xFF4A7DBF;

    public static final SREModifier YUAI = HMLModifiers.registerModifier(new SREModifier(
            ID,
            COLOR,
            null,
            null,
            false,
            false))
            .setHidden(true)
            .setDefaultEnableChance(1500)
            .setDefaultMax(1)
            .setDefaultEnableNeededPlayerCount(-1);

    /** 本局已经触发过；整局只一次，不重播。 */
    private static final Set<UUID> TRIGGERED = ConcurrentHashMap.newKeySet();
    /** 本局雨爱音效是否已经播过（全场一次；词条转移后的新持有者只解锁，不再播音）。 */
    private static volatile boolean SOUND_PLAYED;

    /** 记录本局各阵营是否曾至少有 2 名存活成员（用于避免 1 杀手局开局 0.5 秒秒触发）。 */
    private static volatile boolean hadMultipleKillers;
    private static volatile boolean hadMultipleGood;

    private YuaiModifier() {
    }

    public static void register() {
        refreshApplicableRoles();

        // 早于词条分配重置隐藏标志并刷新白名单，防止单人/局域网次局提前暴露雨爱及首局遗漏晚注册角色。
        OnGameInitialized.EVENT.register(level -> {
            resetRoundState();
            refreshApplicableRoles();
        });
        OnGameStarted.EVENT.register(level -> {
            resetRoundState();
            refreshApplicableRoles();
        });
        OnGameEnd.EVENT.register((level, game) -> resetRoundState());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> resetRoundState());
        ModifierAssigned.EVENT.register((player, modifier) -> {
            if (player != null && modifier == YUAI) {
                TRIGGERED.remove(player.getUUID());
            }
        });

        // 2026-12-13 用户口径：雨爱像诅咒一样随死亡转移；没有击杀者时随机给平民 / 杀手阵营一人。
        OnPlayerDeathWithKiller.EVENT.register(YuaiModifier::onHolderDeath);

        ServerTickEvents.END_SERVER_TICK.register(YuaiModifier::onServerTick);
    }

    private static void resetRoundState() {
        TRIGGERED.clear();
        SOUND_PLAYED = false;
        hadMultipleKillers = false;
        hadMultipleGood = false;
        YUAI.setHidden(true);
    }

    /** 纯逻辑辅助：雨爱只允许挂在平民 / 警长 / 杀手阵营（中立与杀手中立一律排除）。 */
    public static boolean canHoldYuaiFlags(boolean innocent, boolean vigilanteTeam, boolean killerTeam,
            boolean neutrals, boolean neutralForKiller) {
        if (neutrals || neutralForKiller) {
            return false;
        }
        return innocent || vigilanteTeam || killerTeam;
    }

    private static boolean canHoldYuai(@Nullable SRERole role) {
        return role != null && canHoldYuaiFlags(role.isInnocent(), role.isVigilanteTeam(),
                role.isKillerTeam(), role.isNeutrals(), role.isNeutralForKiller());
    }

    private static boolean isNeutral(@Nullable SRERole role) {
        return role != null && (role.isNeutrals() || role.isNeutralForKiller());
    }

    /**
     * 持有者死亡：词条整体转移（同「诅咒」的 remove + add），全场仍只有 1 个。
     *
     * <p>目标优先级：
     * <ol>
     *   <li>击杀者，且其阵营能挂雨爱（平民 / 警长 / 杀手）→ 直接给他；</li>
     *   <li>否则在存活且能挂雨爱的玩家里随机；</li>
     *   <li>一个合法目标都没有时，退而给存活的中立角色一人（用户口径 5B）；</li>
     *   <li>连中立都没有 → 词条消失。</li>
     * </ol>
     * 转移静默、不播雨爱音效；新持有者重新从「未揭示」开始。
     */
    private static void onHolderDeath(Player victim, @Nullable Player killer, ResourceLocation deathReason) {
        if (!(victim instanceof ServerPlayer dead) || dead.level().isClientSide()) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(dead.level());
        if (game == null || !game.isRunning()) {
            return;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.getNullable(dead.level());
        if (modifiers == null || !modifiers.isModifier(dead, YUAI)) {
            return;
        }
        ServerPlayer receiver = pickTransferTarget(dead, killer, game);
        modifiers.removeModifier(dead.getUUID(), YUAI);
        TRIGGERED.remove(dead.getUUID());
        if (receiver != null) {
            modifiers.addModifier(receiver.getUUID(), YUAI);
            TRIGGERED.remove(receiver.getUUID());
        }
    }

    private static @Nullable ServerPlayer pickTransferTarget(ServerPlayer dead, @Nullable Player killer,
            SREGameWorldComponent game) {
        MinecraftServer server = dead.getServer();
        if (server == null) {
            return null;
        }
        if (killer instanceof ServerPlayer killerPlayer && killerPlayer != dead
                && GameUtils.isPlayerAliveAndSurvival(killerPlayer)
                && canHoldYuai(game.getRole(killerPlayer))) {
            return killerPlayer;
        }
        List<ServerPlayer> allowed = new ArrayList<>();
        List<ServerPlayer> neutrals = new ArrayList<>();
        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
            if (candidate == dead || !GameUtils.isPlayerAliveAndSurvival(candidate)) {
                continue;
            }
            SRERole role = game.getRole(candidate);
            if (canHoldYuai(role)) {
                allowed.add(candidate);
            } else if (isNeutral(role)) {
                neutrals.add(candidate);
            }
        }
        if (!allowed.isEmpty()) {
            return allowed.get(dead.getRandom().nextInt(allowed.size()));
        }
        if (!neutrals.isEmpty()) {
            return neutrals.get(dead.getRandom().nextInt(neutrals.size()));
        }
        return null;
    }

    /** 纯逻辑辅助：仅当某阵营本局曾存活至少 2 人且当前仅剩 1 人时才允许触发雨爱。 */
    public static boolean shouldTriggerSoloReveal(int aliveCount, boolean hadMultipleMembers) {
        return hadMultipleMembers && aliveCount == 1;
    }

    private static boolean isExcludedNeutral(SRERole role) {
        return role == null || role.isNeutrals() || role.isNeutralForKiller();
    }

    private static void refreshApplicableRoles() {
        HashSet<SRERole> allowed = new HashSet<>();
        for (SRERole role : TMMRoles.ROLES.values()) {
            if (isExcludedNeutral(role)) {
                continue;
            }
            if (role.isInnocent() || role.isVigilanteTeam() || role.isKillerTeam()) {
                allowed.add(role);
            }
        }
        if (!allowed.isEmpty()) {
            YUAI.setCanOnlyBeAppliedTo(allowed);
        }
    }

    private static void onServerTick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }

        ServerLevel level = server.overworld();
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
        if (game == null || !game.isRunning()) {
            return;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(level);
        if (modifiers == null) {
            return;
        }

        int good = 0;
        int killer = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!GameUtils.isPlayerAliveAndSurvival(player)) {
                continue;
            }
            SRERole role = game.getRole(player);
            if (isExcludedNeutral(role)) {
                continue;
            }
            if (role.isKillerTeam()) {
                killer++;
            } else if (role.isVigilanteTeam() || role.isInnocent()) {
                good++;
            }
        }
        if (killer >= 2) {
            hadMultipleKillers = true;
        }
        if (good >= 2) {
            hadMultipleGood = true;
        }
        if (killer + good == 0) {
            return;
        }

        for (ServerPlayer holder : server.getPlayerList().getPlayers()) {
            UUID id = holder.getUUID();
            if (TRIGGERED.contains(id)) {
                continue;
            }
            if (!modifiers.isModifier(holder, YUAI)) {
                continue;
            }
            if (!GameUtils.isPlayerAliveAndSurvival(holder)) {
                continue;
            }
            SRERole role = game.getRole(holder);
            if (isExcludedNeutral(role)) {
                continue;
            }

            boolean fire;
            if (role.isKillerTeam()) {
                fire = shouldTriggerSoloReveal(killer, hadMultipleKillers);
            } else if (role.isVigilanteTeam() || role.isInnocent()) {
                fire = shouldTriggerSoloReveal(good, hadMultipleGood);
            } else {
                fire = false;
            }
            if (fire) {
                trigger(server, holder);
            }
        }
    }

    private static void trigger(MinecraftServer server, ServerPlayer holder) {
        TRIGGERED.add(holder.getUUID());
        ServerPlayNetworking.send(holder, new YuaiRevealS2CPayload());

        // 2026-12-13 用户口径：雨爱音效整局只播一次；转移后的新持有者只解锁词条，不再重播。
        if (SOUND_PLAYED) {
            return;
        }
        SOUND_PLAYED = true;
        Holder<SoundEvent> sound = Holder.direct(FengLiangSounds.YUAI);
        for (ServerPlayer listener : server.getPlayerList().getPlayers()) {
            listener.connection.send(new ClientboundSoundPacket(
                    sound,
                    SoundSource.MASTER,
                    listener.getX(),
                    listener.getY(),
                    listener.getZ(),
                    1.0F,
                    1.0F,
                    listener.getRandom().nextLong()));
        }
    }
}
