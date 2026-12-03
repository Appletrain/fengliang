package com.fengliang.client;

import com.fengliang.FengLiangEntities;
import com.fengliang.PerformerConstants;
import com.fengliang.network.CleanerStopS2CPayload;
import com.fengliang.network.MushroomHallucinationS2CPayload;
import com.fengliang.network.MushroomPlantCountS2CPayload;
import com.fengliang.network.NunPrayerTargetS2CPayload;
import com.fengliang.network.PerformerAbilityPayload;
import com.fengliang.network.PerformerPuppetS2CPayload;
import com.fengliang.network.PerformerSelectTargetC2SPayload;
import com.fengliang.network.PerformerStatusS2CPayload;
import com.fengliang.network.RollerSkaterDashResultS2CPayload;
import com.fengliang.network.ToggleDeathChannelPayload;
import com.fengliang.network.YuaiRevealS2CPayload;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.event.client.OnGameStartedClient;
import io.wifi.starrailexpress.event.client.OnRenderRoleName;
import io.wifi.starrailexpress.util.TrueFalseResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.agmas.noellesroles.client.NoellesrolesClient;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端入口：额外简单语音按键、胆小鬼客户端脉冲、以及复用上游默认 G 键的表演者能力。
 *
 * <p>用户口径「能力键按上游默认 G，不新增按钮」：这里不注册任何新 KeyMapping，
 * 直接读 {@code NoellesrolesClient.abilityBind} 的 {@code isDown()} 做边沿检测。
 * G = 能力状态机；Shift + G = 循环切换回放皮套身份（替代上游不存在的头像选人界面）。
 */
public final class FengLiangClient implements ClientModInitializer {

    public static final KeyMapping TOGGLE_DEATH_CHANNEL = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.fengliang.toggle_death_channel",
                    GLFW.GLFW_KEY_UNKNOWN,
                    "key.categories.fengliang.extra_voice_settings"));

    private static boolean abilityHeld;

    /** 尸体高亮缓存的刷新节流计数（每 20 tick 清一次）。 */
    private static int bodyHighlightTick;

    @Override
    public void onInitializeClient() {
        // 回放皮套走自建 LivingEntityRenderer（PlayerModel + 原版护甲/持物/头饰层），
        // 不再用临时 RemotePlayer 顶替上游渲染器。
        EntityRendererRegistry.register(FengLiangEntities.PERFORMER_PUPPET, PerformerPuppetRenderer::new);
        // 养菇人：成长中的蘑菇（原版红蘑菇 / 绯红菌方块模型）与孢子菇爆弹。
        EntityRendererRegistry.register(FengLiangEntities.GROWING_MUSHROOM, MushroomRenderer::new);
        EntityRendererRegistry.register(FengLiangEntities.SPORE_BOMB, SporeBombRenderer::new);
        // 状态栏与背包头像名单全部由服务端权威下发，避免 CCA 同步包时机问题。
        ClientPlayNetworking.registerGlobalReceiver(
                PerformerStatusS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> PerformerClientState.accept(payload.data())));
        // 皮套举械 / 前摇 / 生效阶段由服务端按回放帧权威下发。
        ClientPlayNetworking.registerGlobalReceiver(
                PerformerPuppetS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> PerformerClientPuppetState.accept(payload.data())));
        PerformerHud.register();
        // 皮套的透视颜色：按它伪装的那个人的真实阵营（平民绿 / 杀手红），走上游事件而非 mixin。
        PerformerInstinctColor.register();
        // 清洁工的透视：按直觉键开启，看不见活人，只透视尸体（1 分钟内白、之后淡灰）。
        CleanerInstinctColor.register();
        // 养菇人的透视（用户 2026-12-02 改为「同秃鹫」）：活人纯灰、1 分钟内尸体白、
        // 之后淡灰；另加「自己种的蘑菇成熟时菌红描边」（0xFFB24A4A，仅直觉透视开启时）。
        MushroomGrowerInstinctColor.register();

        // 「雨爱」：服务端只在触发时给持有者发解锁包；本局可见，开局时恢复隐藏。
        ClientPlayNetworking.registerGlobalReceiver(
                YuaiRevealS2CPayload.ID,
                (payload, context) -> context.client().execute(YuaiClientReveal::reveal));
        OnGameStartedClient.EVENT.register(YuaiClientReveal::reset);
        OnGameStartedClient.EVENT.register(RollerSkaterClient::resetCooldown);
        OnGameStartedClient.EVENT.register(MushroomClientState::reset);

        // 养菇人：见手青 / 孢子菇的「低 san 视觉」时长由服务端权威下发。
        // 收到后由 MoodHallucinationMixin 短路上游 isLowerThanMid()，直接复刻
        // 低 san 的皮肤闪烁与手持物品闪烁；计时结束自动恢复。
        ClientPlayNetworking.registerGlobalReceiver(
                MushroomHallucinationS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> MushroomClientState.accept(payload.ticks())));
        // 养菇人：右下角「已种下的孢子 / 孢子菇」计数（各 x/3），全部由服务端权威下发。
        ClientPlayNetworking.registerGlobalReceiver(
                MushroomPlantCountS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> MushroomClientState.acceptCounts(payload.spores(), payload.bombs())));
        MushroomGrowerHud.register();

        // 修女：右下角常驻「正在为 XXX 祷告」，目标名由服务端下发（施放 / 结束 / 死亡都会推一次）。
        ClientPlayNetworking.registerGlobalReceiver(
                NunPrayerTargetS2CPayload.ID,
                (payload, context) -> context.client().execute(
                        () -> NunClientState.accept(payload.targetName())));
        OnGameStartedClient.EVENT.register(NunClientState::reset);
        NunHud.register();

        // 旱冰运动员：服务端扣完体力后回传，客户端把值写回本地副本（上游体力无双端同步包）。
        ClientPlayNetworking.registerGlobalReceiver(
                RollerSkaterDashResultS2CPayload.ID,
                (payload, context) -> context.client().execute(() -> {
                    if (context.client().player != null) {
                        RollerSkaterClient.acceptResult(payload, context.client().player);
                    }
                }));
        // 右下角技能状态块：技能名 + 冷却剩余秒数（客户端 tick 倒计时）。
        RollerSkaterHud.register();

        // 清洁工清理被打断 / 完成：服务端停用不同步到客户端，这里跟随停用，
        // 否则按住右键时客户端 isUsingItem 恒为真，原版不再发交互包 → 再按毫无反应。
        ClientPlayNetworking.registerGlobalReceiver(
                CleanerStopS2CPayload.ID,
                (payload, context) -> context.client().execute(() -> {
                    if (context.client().player != null) {
                        context.client().player.stopUsingItem();
                    }
                }));

        // 回放皮套用上游的玩家模型实体（PuppeteerBodyEntity），而上游 RoleNameRenderer 会给这类实体
        // 单独绘制头顶玩家名（用 getOwnerUuid() 反查名字）。这里只拦截本模组的皮套，
        // 返回 TRUE 表示强制绘制——§9.4：伪装名对所有视角显示（欺骗性），不再抑制；
        // 其它角色（如提线木偶）的皮套返回 PASS 走上游默认逻辑。
        // 必须用同步到客户端的 customName 判定：entity tag 只在服务端存在，客户端读不到。
        // 旁观/创造视角的「[皮套]」附加标签由 PerformerHud 单独绘制。
        OnRenderRoleName.RENDER_PUPPETEER.register((player, body, graphics, deltaTracker, font) ->
                PerformerConstants.isFengLiangPuppet(body)
                        ? TrueFalseResult.TRUE
                        : TrueFalseResult.PASS);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_DEATH_CHANNEL.consumeClick()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new ToggleDeathChannelPayload());
                }
            }

            CowardClientEffects.tick(client);
            // 养菇人：见手青 / 孢子菇的幻觉时长在客户端按 tick 递减。
            MushroomClientState.tick();
            // 旱冰运动员冷却倒计时按客户端 tick 推进（服务端也按 tick 扣）。
            RollerSkaterClient.tickClient();
            // 清洁工尸体透视：上游把高亮结果缓存在 cachedHighLightMap，只在直觉键切换时重算，
            // 不清的话「新尸体白 → 旧尸体淡灰」永远不会切换。每 20 tick 清一次场上尸体的条目。
            if (++bodyHighlightTick >= 20) {
                bodyHighlightTick = 0;
                refreshBodyHighlights(client);
            }

            // 上游客户端入口可能晚于本入口初始化，因此每次 tick 现取并做空值保护。
            KeyMapping ability = NoellesrolesClient.abilityBind;
            boolean down = ability != null && ability.isDown();
            if (down && !abilityHeld && client.player != null) {
                if (RollerSkaterClient.isLocalActive(client.player)) {
                    // 旱冰运动员：G = 快速滑行（Shift 不参与，避免和表演者的切换键冲突）。
                    RollerSkaterClient.requestDash();
                } else if (client.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new PerformerSelectTargetC2SPayload());
                } else {
                    ClientPlayNetworking.send(new PerformerAbilityPayload());
                }
            }
            abilityHeld = down;
        });
    }

    /**
     * 清掉场上尸体的透视高亮缓存，逼上游下一帧重新计算颜色。
     *
     * <p>{@code SREClient.cachedHighLightMap} 是 {@code public static Map<UUID, OptionalInt>}，
     * 上游只在直觉键切换时调 {@code updateInstinctCache} 重算；不清的话尸体从「白色（死亡不足
     * 1 分钟）」变成「淡灰」这一步永远不会发生。只移除 {@code PlayerBodyEntity} 的条目，
     * 其它实体（活人、皮套、物品）的缓存完全不动。
     */
    private static void refreshBodyHighlights(Minecraft client) {
        if (client.level == null || client.player == null || !SREClient.isInstinctEnabled()) {
            return;
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof PlayerBodyEntity) {
                SREClient.cachedHighLightMap.remove(entity.getUUID());
            }
        }
    }
}
