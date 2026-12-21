package com.fengliang.client;

import io.wifi.starrailexpress.client.CameraEffects;
import io.wifi.starrailexpress.api.PlayerActionRules;

import io.wifi.starrailexpress.client.gui.HudMoodRenderer;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import net.minecraft.resources.ResourceLocation;
import com.fengliang.FengLiangMod;
import com.fengliang.RollerSkaterProvider;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import io.wifi.starrailexpress.index.TMMParticles;
import com.fengliang.PlatterEffects;
import com.fengliang.SilentHunterProvider;
import com.fengliang.CleanerProvider;
import com.fengliang.FengLiangEntities;
import com.fengliang.MushroomConstants;
import com.fengliang.PerformerConstants;
import com.fengliang.network.CleanerStopS2CPayload;
import com.fengliang.network.MushroomHallucinationS2CPayload;
import com.fengliang.network.MushroomPlantCountS2CPayload;
import com.fengliang.network.NunPrayerTargetS2CPayload;
import com.fengliang.network.PerformerAbilityPayload;
import com.fengliang.network.PerformerSelectTargetC2SPayload;
import com.fengliang.network.PerformerStatusS2CPayload;
import com.fengliang.network.RollerSkaterDashResultS2CPayload;
import com.fengliang.network.ToggleDeathChannelPayload;
import com.fengliang.network.YuaiRevealS2CPayload;
import io.wifi.starrailexpress.api.role.RoleClient;
import io.wifi.starrailexpress.client.util.ClientKeyEdgeGuard;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.event.client.OnGameStartedClient;
import io.wifi.starrailexpress.event.client.OnRenderRoleName;
import io.wifi.starrailexpress.util.TrueFalseResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.agmas.noellesroles.client.NoellesrolesClient;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端入口：渲染器、网络回调、按键分发、尸体透视缓存刷新与断线统一清理。
 */
public final class FengLiangClient implements ClientModInitializer {

    public static final KeyMapping TOGGLE_DEATH_CHANNEL = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.fengliang.toggle_death_channel",
                    GLFW.GLFW_KEY_UNKNOWN,
                    "key.categories.fengliang.extra_voice_settings"));

    private static boolean abilityHeld;
    private static int bodyHighlightTick;
    private static final ClientKeyEdgeGuard.KeyLatch DEATH_CHANNEL_KEY_LATCH = new ClientKeyEdgeGuard.KeyLatch();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                YuaiRevealS2CPayload.ID,
                (payload, context) -> context.client().execute(YuaiClientReveal::reveal));
        OnGameStartedClient.EVENT.register(YuaiClientReveal::reset);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            YuaiClientReveal.reset();
            DEATH_CHANNEL_KEY_LATCH.reset();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                DEATH_CHANNEL_KEY_LATCH.reset();
            } else if (DEATH_CHANNEL_KEY_LATCH.consumeRisingEdge(client, TOGGLE_DEATH_CHANNEL)) {
                ClientPlayNetworking.send(new ToggleDeathChannelPayload());
            }
        });
    }

    static void registerRoleHooks() {
        HudMoodRenderer.registerAppearance(new HudMoodRenderer.Appearance() {
            @Override public MoodType type(SRERole role, MoodType original) {
                if (!FengLiangMod.MOD_ID.equals(role.identifier().getNamespace())) return original;
                if (RollerSkaterProvider.ID.equals(role.identifier())) return MoodType.REAL;
                if (role.isNeutralForKiller()) return MoodType.FAKE;
                return original == MoodType.FAKE ? original : MoodType.REAL;
            }
            @Override public int color(SRERole role, int original) {
                if (!FengLiangMod.MOD_ID.equals(role.identifier().getNamespace())) return original;
                if (role.isNeutralForKiller()) return role.getMoodColor();
                return role.getMoodType() == MoodType.REAL ? 0xFF55FF55 : original;
            }
            @Override public ResourceLocation icon(SRERole role, ResourceLocation original) {
                if (!RollerSkaterProvider.ID.equals(role.identifier()) || HudMoodRenderer.MOOD_DEPRESSIVE.equals(original)
                        || HudMoodRenderer.MOOD_MID.equals(original)) return original;
                return HudMoodRenderer.MOOD_HAPPY;
            }
        });
        SREPlayerMoodComponent.registerLowMoodDisplay(player -> Minecraft.getInstance().player == player
                && MushroomClientState.isHallucinating());
        PlateTrayBlockEntity.registerClientTick((level, pos, tray) -> {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            if (tray.getPoisoner() != null && level.getGameTime() % 4 == 0
                    && SilentHunterProvider.isSilentHunter(player) && level.random.nextInt(21) >= 5) {
                level.addParticle(TMMParticles.POISON, pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, .05, 0);
            }
            var mushroom = tray.getSubstanceData(PlatterEffects.MUSHROOM);
            if (mushroom != null && !PlatterEffects.expired(mushroom, level.getGameTime())
                    && MushroomConstants.isKillerTeam(player) && level.random.nextInt(20) >= 17) {
                level.addParticle(TMMParticles.POISON, pos.getX() + .5, pos.getY() + .1, pos.getZ() + .5, 0, .05, 0);
            }
        });
        EntityRendererRegistry.register(FengLiangEntities.PERFORMER_PUPPET, PerformerPuppetRenderer::new);
        EntityRendererRegistry.register(FengLiangEntities.GROWING_MUSHROOM, MushroomRenderer::new);
        EntityRendererRegistry.register(FengLiangEntities.SPORE_BOMB, SporeBombRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(
                PerformerStatusS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> PerformerClientState.accept(payload)));
        PerformerHud.register();
        PerformerPlayerWidget.registerPanel();
        io.wifi.starrailexpress.contract.client.PlayerPoseRenderRegistry.BEFORE_SETUP.register((model, entity, walk, speed, age, yaw, pitch) -> {
            if (entity instanceof com.fengliang.PerformerPuppetEntity puppet) model.riding = puppet.isReplaySitting();
        });
        PlayerActionRules.registerFriction((player, value) -> player instanceof net.minecraft.client.player.LocalPlayer local
                && RollerSkaterClient.isLocalActive(local) ? RollerSkaterProvider.GLIDE_FRICTION : value);
        CameraEffects.register(new CameraEffects.Effect() {
            @Override public double fov(float partialTick, double current) {
                return current * CowardClientEffects.getFovPulseMultiplier(partialTick);
            }
            @Override public CameraEffects.Offset firstPerson(Entity entity) {
                var offset = CowardClientEffects.getCameraOffset(entity);
                return offset.isZero() ? CameraEffects.Offset.ZERO
                        : new CameraEffects.Offset(offset.yawDegrees(), offset.pitchDegrees(), offset.positionOffset());
            }
        });
        PerformerInstinctColor.register();
        CleanerInstinctColor.register();
        MushroomGrowerInstinctColor.register();

        OnGameStartedClient.EVENT.register(RollerSkaterClient::resetCooldown);
        OnGameStartedClient.EVENT.register(MushroomClientState::reset);
        OnGameStartedClient.EVENT.register(PerformerClientState::clear);
        OnGameStartedClient.EVENT.register(NunClientState::reset);
        OnGameStartedClient.EVENT.register(CowardClientEffects::reset);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            PerformerClientState.clear();
            PerformerPuppetRenderer.clearBorrowedCache();
            CowardClientEffects.reset();
            MushroomClientState.reset();
            RollerSkaterClient.resetCooldown();
            NunClientState.reset();
            abilityHeld = false;
            bodyHighlightTick = 0;
        }));

        ClientPlayNetworking.registerGlobalReceiver(
                MushroomHallucinationS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> MushroomClientState.accept(payload.ticks())));
        ClientPlayNetworking.registerGlobalReceiver(
                MushroomPlantCountS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> MushroomClientState.acceptCounts(payload.spores(), payload.bombs())));
        MushroomGrowerHud.register();

        ClientPlayNetworking.registerGlobalReceiver(
                NunPrayerTargetS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> NunClientState.accept(payload.targetName())));
        NunHud.register();

        ClientPlayNetworking.registerGlobalReceiver(
                RollerSkaterDashResultS2CPayload.ID,
                (payload, context) -> context.client().execute(() -> {
                    if (context.client().player != null) {
                        RollerSkaterClient.acceptResult(payload, context.client().player);
                    }
                }));
        RollerSkaterHud.register();

        ClientPlayNetworking.registerGlobalReceiver(
                CleanerStopS2CPayload.ID,
                (payload, context) -> context.client().execute(() -> {
                    if (context.client().player != null) {
                        context.client().player.stopUsingItem();
                    }
                }));

        OnRenderRoleName.RENDER_PUPPETEER.register((player, body, graphics, deltaTracker, font) ->
                PerformerConstants.isFengLiangPuppet(body)
                        ? TrueFalseResult.TRUE
                        : TrueFalseResult.PASS);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CowardClientEffects.tick(client);
            MushroomClientState.tick();
            RollerSkaterClient.tickClient();
            if (++bodyHighlightTick >= 20) {
                bodyHighlightTick = 0;
                refreshBodyHighlights(client);
            }

            KeyMapping ability = NoellesrolesClient.abilityBind;
            boolean down = ability != null && ability.isDown();
            if (down && !abilityHeld && client.player != null) {
                if (RollerSkaterClient.isLocalActive(client.player)) {
                    RollerSkaterClient.requestDash();
                } else if (PerformerClientState.performer) {
                    if (client.player.isShiftKeyDown()) {
                        ClientPlayNetworking.send(new PerformerSelectTargetC2SPayload());
                    } else {
                        ClientPlayNetworking.send(new PerformerAbilityPayload());
                    }
                }
            }
            abilityHeld = down;
        });
    }

    /** 仅为清洁工与养菇人定时刷新尸体高亮缓存，避免影响其余角色的缓存命中。 */
    private static void refreshBodyHighlights(Minecraft client) {
        if (client.level == null || client.player == null || !RoleClient.isInstinctEnabled()) {
            return;
        }
        if (!CleanerProvider.isLocalCleaner(client.player)
                && !MushroomConstants.isMushroomGrower(client.player)) {
            return;
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof PlayerBodyEntity) {
                RoleClient.invalidateHighlight(entity.getUUID());
            }
        }
    }
}
