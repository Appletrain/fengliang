package com.fengliang;

import com.fengliang.network.YuaiRevealS2CPayload;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameInitialized;
import io.wifi.starrailexpress.event.OnGameStarted;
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
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.events.ModifierAssigned;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;

import java.util.HashSet;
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
            ResourceLocation.fromNamespaceAndPath("noellesroles", "yuai");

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

        ServerTickEvents.END_SERVER_TICK.register(YuaiModifier::onServerTick);
    }

    private static void resetRoundState() {
        TRIGGERED.clear();
        hadMultipleKillers = false;
        hadMultipleGood = false;
        YUAI.setHidden(true);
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
