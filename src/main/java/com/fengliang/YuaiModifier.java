package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.fengliang.network.YuaiRevealS2CPayload;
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
 * <p>用户口径（2026-11-24）：
 * <ul>
 *   <li>默认不可见；触发后只对持有者永久可见（靠 {@link YuaiRevealS2CPayload} 解锁本地词条列表）</li>
 *   <li>15% 出现率、每局最多 1 人、不限制最少人数</li>
 *   <li>只出现在平民 / 警长 / 杀手阵营（中立一律排除）</li>
 *   <li>平民与警长算同一阵营（好人）：存活好人只剩自己时触发</li>
 *   <li>杀手：存活杀手只剩自己时触发</li>
 *   <li>触发时给全场所有在线玩家（含旁观、跨维度）播一遍「雨爱」，整局只一次</li>
 * </ul>
 *
 * <p>触发检测每 10 tick 跑一次（够快，又不至于每 tick 遍历全服）。人数统计直接按
 * {@link SRERole} 的阵营标记数，不用 {@code getAlivePlayerRoleTeamInfo()}：后者把中立拆成
 * 四类计数，反而不好表达「好人 = 平民 + 警长」。
 */
public final class YuaiModifier {

    /** 与既有「酗酒 / 健忘症」词条同命名空间。 */
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("noellesroles", "yuai");

    /** 雨蓝。 */
    public static final int COLOR = 0xFF4A7DBF;

    /**
     * 15% = 1500/10000（上游 {@code getRoundMaxCount} 用 {@code nextInt(0,10000) <= chance}）。
     * {@code setDefaultEnableNeededPlayerCount(-1)} 表示不设人数下限。
     */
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

    /** 本局已经触发过（含音乐还没放完的情况）；整局一次，不重播。 */
    private static final Set<UUID> TRIGGERED = ConcurrentHashMap.newKeySet();

    private static int tick;

    private YuaiModifier() {
    }

    public static void register() {
        refreshApplicableRoles();

        OnGameStarted.EVENT.register(level -> {
            TRIGGERED.clear();
            // 服务端视角也恢复隐藏：单人存档里客户端与服务端同 JVM，重置才不会带到下一局。
            YUAI.setHidden(true);
            refreshApplicableRoles();
        });
        OnGameEnd.EVENT.register((level, game) -> TRIGGERED.clear());
        ModifierAssigned.EVENT.register((player, modifier) -> {
            if (modifier == YUAI) {
                TRIGGERED.remove(player.getUUID());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(YuaiModifier::onServerTick);
    }

    /**
     * 只允许平民 / 警长 / 杀手。每局刷新一次：上游与自定义角色可能在注册后才进
     * {@code TMMRoles.ROLES}，固定一次会漏掉后来的角色。
     */
    private static void refreshApplicableRoles() {
        HashSet<SRERole> allowed = new HashSet<>();
        for (SRERole role : TMMRoles.ROLES.values()) {
            if (role == null || role.isNeutrals()) {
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
        if (++tick % 10 != 0) {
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

        int innocent = 0;
        int vigilante = 0;
        int killer = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!GameUtils.isPlayerAliveAndSurvival(player)) {
                continue;
            }
            SRERole role = game.getRole(player);
            if (role == null || role.isNeutrals()) {
                continue;
            }
            if (role.isKillerTeam()) {
                killer++;
            } else if (role.isVigilanteTeam()) {
                vigilante++;
            } else if (role.isInnocent()) {
                innocent++;
            }
        }
        if (killer + vigilante + innocent == 0) {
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
            if (role == null || role.isNeutrals()) {
                continue;
            }

            boolean fire;
            if (role.isKillerTeam()) {
                fire = killer == 1;
            } else if (role.isVigilanteTeam() || role.isInnocent()) {
                // 用户口径：平民与警长算同一阵营，好人只剩自己就算「只剩你一人」。
                fire = innocent + vigilante == 1;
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

        // 只解锁持有者自己的词条列表。
        ServerPlayNetworking.send(holder, new YuaiRevealS2CPayload());

        // 全场（含旁观、跨维度）：逐人下发，坐标用听众自己的位置，避免距离衰减。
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
