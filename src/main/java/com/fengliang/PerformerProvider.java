package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.book.RoleBookPatch;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePatch;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.game.ShopContent;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.content.effects.TimeStopEffect;
import org.agmas.noellesroles.init.ModEffects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 表演者（英文 ID {@code fengliang:performer}）。
 */
public final class PerformerProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "performer");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "performer");

    /** 服务端 G 键与选人包去抖表。 */
    private static final Map<UUID, Long> LAST_ACCEPTED_ABILITY_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_ACCEPTED_TARGET_TICK = new ConcurrentHashMap<>();

    private static SRERole performerRole;

    private PerformerProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(PerformerConstants.ROLE_COLOR)
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.performer")
                        .descriptionKey("role.fengliang.performer.description")
                        .simpleDescriptionKey("role.fengliang.performer.simple")
                        .objectivesKey("role.fengliang.performer.objectives")
                        .build())
                .faction(RoleFactionProfile.builder().killer().build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(8000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(PerformerProvider::shopEntries)
                        .build())
                .maxSprintTime(Integer.MAX_VALUE)
                .build();

        performerRole = RoleRuntimeFix.track(registrar.add(definition));
        performerRole.setCanSeeTime(true);

        // 通过 RoleBookPatch.append 在保留标准简介/详情/商店页签的同时追加「故事」与「联动」页签。
        registrar.modify(RolePatch.builder(KEY)
                .book(RoleBookPatch.append(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.performer.story.title"),
                                Component.translatable("book.fengliang.performer.story.body")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.performer.collab.title"),
                                Component.translatable("book.fengliang.performer.collab.body"))))
                .build());
    }

    public static List<ShopEntry> shopEntries() {
        return new ArrayList<>(ShopContent.getDefaultKnifeEntries());
    }

    public static boolean isActive(Player player) {
        if (player == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && isAssigned(game.getRole(player));
    }

    public static boolean isAssigned(SRERole role) {
        return role != null && ID.equals(role.identifier());
    }

    public static SRERole role() {
        return performerRole;
    }

    public static void onRoleAssigned(ServerPlayer player) {
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(player);
        component.reset();
        component.isPerformer = true;
        component.sync();
        SREAbilityPlayerComponent.KEY.get(player)
                .setCooldown(PerformerConstants.INITIAL_COOLDOWN_TICKS);
        clearPlayerDebounce(player.getUUID());
    }

    public static void resetPlayer(Player player) {
        PerformerPlaybackManager.stopPlaybackSilently(player);
        FengLiangComponents.PERFORMER.get(player).reset();
        if (player instanceof ServerPlayer serverPlayer) {
            clearPlayerDebounce(serverPlayer.getUUID());
        }
    }

    public static void clearPlayerDebounce(UUID uuid) {
        LAST_ACCEPTED_ABILITY_TICK.remove(uuid);
        LAST_ACCEPTED_TARGET_TICK.remove(uuid);
    }

    public static void clearDebounce() {
        LAST_ACCEPTED_ABILITY_TICK.clear();
        LAST_ACCEPTED_TARGET_TICK.clear();
    }

    private static boolean isAbilityBlocked(ServerPlayer player) {
        return player.hasEffect(ModEffects.SAFE_TIME)
                || player.hasEffect(ModEffects.USED_BANED)
                || player.hasEffect(ModEffects.SKILL_BANED)
                || player.hasEffect(ModEffects.SKILL_FREEZED)
                || (player.hasEffect(ModEffects.TIME_STOP)
                        && !TimeStopEffect.canMovePlayers.contains(player.getUUID()));
    }

    public static void handleAbility(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null || !game.isRunning() || !isActive(player)
                || !PlayerParticipation.isActive(player)
                || isAbilityBlocked(player)) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST_ACCEPTED_ABILITY_TICK.get(player.getUUID());
        if (last != null && now >= last && now - last < PerformerConstants.ABILITY_KEY_DEBOUNCE_TICKS) {
            return;
        }
        LAST_ACCEPTED_ABILITY_TICK.put(player.getUUID(), now);

        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(player);
        if (component.isRecording()) {
            component.finishRecording(true);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.performer.record_done"), true);
            return;
        }
        if (component.isPlaying()) {
            PerformerPlaybackManager.stopPlaybackEarly(player);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.performer.playback_stopped"), true);
            return;
        }
        if (component.isReadyPlayback() || component.hasUnplayedFrames()
                || PerformerPlaybackManager.hasCachedRecording(player)) {
            if (PerformerPlaybackManager.startPlayback(player)) {
                player.displayClientMessage(Component.translatable(
                        "message.fengliang.performer.playback_started",
                        component.getSelectedTargetName()), true);
                return;
            }
        }
        if (SREAbilityPlayerComponent.KEY.get(player).cooldown > 0) {
            return;
        }
        component.startRecording();
        player.displayClientMessage(
                Component.translatable("message.fengliang.performer.record_started"), true);
    }

    /** Shift + G：在在线玩家中循环切换回放皮套身份（补齐运行中、存活与限流校验）。 */
    public static void cycleTarget(ServerPlayer player) {
        if (!canSwitchTarget(player)) {
            return;
        }
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.get(player);
        MinecraftServer server = player.getServer();
        List<ServerPlayer> candidates = new ArrayList<>();
        if (server != null) {
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (!other.getUUID().equals(player.getUUID())) {
                    candidates.add(other);
                }
            }
        }
        if (candidates.isEmpty()) {
            component.setSelectedTarget(player.getUUID(), player.getGameProfile().getName());
        } else {
            UUID current = component.getSelectedTarget();
            int index = 0;
            for (int i = 0; i < candidates.size(); i++) {
                if (candidates.get(i).getUUID().equals(current)) {
                    index = i + 1;
                    break;
                }
            }
            ServerPlayer next = candidates.get(index % candidates.size());
            component.setSelectedTarget(next.getUUID(), next.getGameProfile().getName());
        }
        player.displayClientMessage(Component.translatable(
                "message.fengliang.performer.target_changed",
                component.getSelectedTargetName()), true);
    }

    /** 背包界面点选头像后切换伪装目标（补齐运行中、存活、限流与自选一致性校验）。 */
    public static void pickTarget(ServerPlayer player, String targetName) {
        if (targetName == null || targetName.isBlank() || targetName.length() > 32) {
            return;
        }
        if (!canSwitchTarget(player)) {
            return;
        }
        MinecraftServer server = player.getServer();
        ServerPlayer target = server != null
                ? server.getPlayerList().getPlayerByName(targetName) : null;
        if (target == null) {
            return;
        }
        if (target.getUUID().equals(player.getUUID())
                && server.getPlayerList().getPlayerCount() > 1) {
            return;
        }
        FengLiangComponents.PERFORMER.get(player)
                .setSelectedTarget(target.getUUID(), target.getGameProfile().getName());
        player.displayClientMessage(Component.translatable(
                "message.fengliang.performer.target_changed",
                target.getGameProfile().getName()), true);
    }

    private static boolean canSwitchTarget(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        if (game == null || !game.isRunning() || !isActive(player)
                || !PlayerParticipation.isActive(player)) {
            return false;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST_ACCEPTED_TARGET_TICK.get(player.getUUID());
        if (last != null && now >= last && now - last < PerformerConstants.TARGET_SWITCH_DEBOUNCE_TICKS) {
            return false;
        }
        LAST_ACCEPTED_TARGET_TICK.put(player.getUUID(), now);
        return true;
    }
}
