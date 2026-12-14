package com.fengliang.client;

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
import io.wifi.starrailexpress.client.SREClient;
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
        EntityRendererRegistry.register(FengLiangEntities.PERFORMER_PUPPET, PerformerPuppetRenderer::new);
        EntityRendererRegistry.register(FengLiangEntities.GROWING_MUSHROOM, MushroomRenderer::new);
        EntityRendererRegistry.register(FengLiangEntities.SPORE_BOMB, SporeBombRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(
                PerformerStatusS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> PerformerClientState.accept(payload)));
        PerformerHud.register();
        PerformerInstinctColor.register();
        CleanerInstinctColor.register();
        MushroomGrowerInstinctColor.register();

        ClientPlayNetworking.registerGlobalReceiver(
                YuaiRevealS2CPayload.ID,
                (payload, context) -> context.client().execute(YuaiClientReveal::reveal));
        OnGameStartedClient.EVENT.register(YuaiClientReveal::reset);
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
            YuaiClientReveal.reset();
            abilityHeld = false;
            bodyHighlightTick = 0;
            DEATH_CHANNEL_KEY_LATCH.reset();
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
            if (client.player == null) {
                DEATH_CHANNEL_KEY_LATCH.reset();
            } else if (DEATH_CHANNEL_KEY_LATCH.consumeRisingEdge(client, TOGGLE_DEATH_CHANNEL)) {
                ClientPlayNetworking.send(new ToggleDeathChannelPayload());
            }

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
        if (client.level == null || client.player == null || !SREClient.isInstinctEnabled()) {
            return;
        }
        if (!CleanerProvider.isLocalCleaner(client.player)
                && !MushroomConstants.isMushroomGrower(client.player)) {
            return;
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof PlayerBodyEntity) {
                SREClient.cachedHighLightMap.remove(entity.getUUID());
            }
        }
    }
}
