package com.fengliang;

import com.fengliang.network.CleanerStopS2CPayload;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RoleInventoryProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.definition.RoleVisibilityProfile;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 清洁工（杀手中立阵营，字段组合对齐上游嬉命人 EMBALMER / 爱慕者 ADMIRER）。
 *
 * <p>核心机制：
 * <ul>
 *   <li>直觉透视：按直觉键开启，仅透视尸体（新尸体白、旧尸体淡灰），不显示任何活人；</li>
 *   <li>初始 1 把扫帚（原版刷子 + 5 点耐久）；</li>
 *   <li>主手持扫帚右键尸体站桩 3 秒清理；移动（含 Y 轴）/ 受伤 / 换物品 / 尸体消失均会打断，
 *       打断不消耗耐久；完成后尸体消失、扫帚耐久 -1、扫帚进入 15 秒使用冷却、
 *       全场每个存活的杀手阵营玩家 +15 金币；</li>
 *   <li>商店：扫帚 200 金币（无购买冷却）、裹尸袋 50 金币（购买冷却 30 秒）；
 *       裹尸袋使用冷却 60 秒且不发金币，使用冷却与商店购买冷却相互独立。</li>
 * </ul>
 */
public final class CleanerProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "corpse_cleaner");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "corpse_cleaner");

    /** 扫帚可用次数，同时也是物品的最大耐久。 */
    public static final int BROOM_MAX_USES = 5;

    /** 站桩所需 tick：3 秒。 */
    private static final int CLEAN_TICKS = 3 * 20;
    /** 允许的三维漂移（格），超过即视为移动而打断。 */
    private static final double MAX_DRIFT_SQR = 0.5D * 0.5D;
    /** 与尸体的最大距离（格）。 */
    private static final double MAX_DISTANCE_SQR = 4.5D * 4.5D;
    /** 每次完成清理发给每位存活杀手阵营玩家的金币。 */
    private static final int REWARD_COINS = 15;
    /** 扫帚使用冷却：15 秒（完成后才写入，打断不计）。 */
    private static final int BROOM_USE_COOLDOWN_TICKS = 15 * 20;
    /** 进度 actionbar 的刷新间隔（tick）。 */
    private static final int HINT_INTERVAL_TICKS = 5;
    /** 心跳超时：超过这么多 tick 没收到交互包即判定松开右键。 */
    private static final int HEARTBEAT_TIMEOUT_TICKS = 10;
    /** 同类 actionbar 提示的最小间隔。 */
    private static final int HINT_COOLDOWN_TICKS = 20;
    /** 商店价格。 */
    private static final int BROOM_PRICE = 200;
    private static final int BODY_BAG_PRICE = 50;
    /** 裹尸袋购买冷却：30 秒（服务端 tick）。 */
    private static final int BODY_BAG_BUY_COOLDOWN_TICKS = 30 * 20;
    /** 裹尸袋使用冷却：60 秒（服务端 tick）。 */
    private static final int BODY_BAG_USE_COOLDOWN_TICKS = 60 * 20;

    /** 正在站桩的玩家。 */
    private static final Map<UUID, CleanSession> SESSIONS = new ConcurrentHashMap<>();
    /** 每位清洁工下次可购买裹尸袋的 server tick。 */
    private static final Map<UUID, Integer> BODY_BAG_BUY_READY_TICK = new ConcurrentHashMap<>();
    /** 每位清洁工下次可使用裹尸袋的 server tick（放行当刻即预占，杜绝同 tick 双击绕过）。 */
    private static final Map<UUID, Integer> BODY_BAG_USE_READY_TICK = new ConcurrentHashMap<>();
    /** 本 tick 放行过裹尸袋的玩家 -> 目标尸体 ID，tick 末核验尸体确实消失后再同步 60 秒冷却。 */
    private static final Map<UUID, PendingBagUse> PENDING_BAG_COOLDOWN = new ConcurrentHashMap<>();
    /** actionbar 提示限流。 */
    private static final Map<UUID, Integer> LAST_HINT_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_START_TICK = new ConcurrentHashMap<>();

    private enum InterruptCause {
        RELEASE,
        SWAP,
        HELD_MISMATCH,
        MOVE,
        HURT,
        BODY_GONE
    }

    private record PendingBagUse(int bodyId, Integer previousReadyTick) {
    }

    private record CleanSession(int bodyId, int selectedSlot, ItemStack broomSnapshot,
            double startX, double startY, double startZ, int startTick, int lastSeenTick) {

        CleanSession touched(int now) {
            return new CleanSession(bodyId, selectedSlot, broomSnapshot,
                    startX, startY, startZ, startTick, now);
        }
    }

    private CleanerProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFB03A2E)
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.cleaner")
                        .descriptionKey("role.fengliang.cleaner.description")
                        .simpleDescriptionKey("role.fengliang.cleaner.simple")
                        .objectivesKey("role.fengliang.cleaner.objectives")
                        .build())
                .faction(RoleFactionProfile.builder()
                        // 2026-12-09 用户口径：与上游秃鹫一致，「中立 = 开」+「杀手中立 = 开」。
                        // 详见 MushroomGrowerProvider 的同处注释（notNeutral 会被 core 写回 isNeutrals=false）。
                        .neutral()
                        .neutralForKiller()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(4000)
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .visibility(RoleVisibilityProfile.builder()
                        .canUseInstinct()
                        .instinctNightVision()
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                .inventory(RoleInventoryProfile.builder()
                        .item(newBroom())
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(CleanerProvider::shopEntries)
                        .build())
                .book(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.cleaner.intro.title"),
                                Component.translatable("role.fengliang.cleaner.simple")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.cleaner.detail.title"),
                                Component.translatable("role.fengliang.cleaner.description")),
                        RoleBookPage.of(
                                Component.translatable("book.fengliang.cleaner.story.title"),
                                Component.translatable("book.fengliang.cleaner.story.body"))))
                .maxSprintTime(200)
                .build();

        RoleRuntimeFix.track(registrar.add(definition));

        UseEntityCallback.EVENT.register(CleanerProvider::onUseEntity);
        ServerTickEvents.END_SERVER_TICK.register(CleanerProvider::onServerTick);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
            if (blocked || damage <= 0.0F || !(entity instanceof ServerPlayer player)) {
                return;
            }
            if (SESSIONS.remove(player.getUUID()) != null) {
                stopUse(player, InterruptCause.HURT);
            }
        });
        OnGameStarted.EVENT.register(level -> resetSessionState());
        OnGameEnd.EVENT.register((level, game) -> resetSessionState());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            SESSIONS.remove(id);
            BODY_BAG_BUY_READY_TICK.remove(id);
            BODY_BAG_USE_READY_TICK.remove(id);
            PENDING_BAG_COOLDOWN.remove(id);
            LAST_HINT_TICK.remove(id);
            LAST_START_TICK.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> resetSessionState());
    }

    private static void resetSessionState() {
        SESSIONS.clear();
        BODY_BAG_BUY_READY_TICK.clear();
        BODY_BAG_USE_READY_TICK.clear();
        PENDING_BAG_COOLDOWN.clear();
        LAST_HINT_TICK.clear();
        LAST_START_TICK.clear();
    }

    public static ItemStack newBroom() {
        ItemStack stack = new ItemStack(Items.BRUSH);
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.fengliang.cleaner.broom"));
        stack.set(DataComponents.MAX_DAMAGE, BROOM_MAX_USES);
        stack.set(DataComponents.DAMAGE, 0);
        return stack;
    }

    private static boolean isBroom(ItemStack stack) {
        return stack.is(Items.BRUSH) && stack.getMaxDamage() == BROOM_MAX_USES;
    }

    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(new ShopEntry(newBroom(), BROOM_PRICE, ShopEntry.Type.TOOL));
        entries.add(new BodyBagShopEntry());
        return entries;
    }

    private static final class BodyBagShopEntry extends ShopEntry {

        BodyBagShopEntry() {
            super(new ItemStack(TMMItems.BODY_BAG), BODY_BAG_PRICE, ShopEntry.Type.TOOL);
        }

        @Override
        public boolean canBuy(Player player) {
            if (!super.canBuy(player)) {
                return false;
            }
            if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                return true;
            }
            MinecraftServer server = serverPlayer.getServer();
            if (server == null) {
                return true;
            }
            int now = server.getTickCount();
            Integer readyTick = BODY_BAG_BUY_READY_TICK.get(player.getUUID());
            if (readyTick == null || now >= readyTick) {
                return true;
            }
            int remainSeconds = (readyTick - now + 19) / 20;
            setFailedMessage(Component.translatable(
                    "message.fengliang.cleaner.bag_buy_cooldown", remainSeconds));
            return false;
        }

        @Override
        public boolean onBuy(Player player) {
            boolean bought = super.onBuy(player);
            if (bought && player instanceof ServerPlayer serverPlayer && serverPlayer.getServer() != null) {
                int now = serverPlayer.getServer().getTickCount();
                BODY_BAG_BUY_READY_TICK.put(player.getUUID(), now + BODY_BAG_BUY_COOLDOWN_TICKS);
            }
            return bought;
        }
    }

    public static boolean isAssigned(SRERole role) {
        return role != null && ID.equals(role.identifier());
    }

    public static boolean isLocalCleaner(Player player) {
        if (player == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && isAssigned(game.getRole(player));
    }

    private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand,
            Entity entity, EntityHitResult hitResult) {
        if (!(entity instanceof PlayerBodyEntity body)) {
            return InteractionResult.PASS;
        }
        ItemStack handStack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            if (isLocalCleaner(player)) {
                // 客户端预测：主手与副手裹尸袋在冷却期间都要拦截，避免客户端提前 discard 尸体导致不同步。
                if (handStack.is(TMMItems.BODY_BAG)
                        && player.getCooldowns().isOnCooldown(TMMItems.BODY_BAG)) {
                    return InteractionResult.SUCCESS;
                }
                if (hand == InteractionHand.MAIN_HAND && isBroom(handStack)) {
                    return InteractionResult.PASS;
                }
            }
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer actor) || !isActive(actor)) {
            return InteractionResult.PASS;
        }

        // 裹尸袋：主手与副手均受 60 秒使用冷却控制。
        if (handStack.is(TMMItems.BODY_BAG)) {
            return handleBodyBag(actor, body);
        }

        // 扫帚仅限主手使用，避免副手同时触发站桩判定。
        if (hand != InteractionHand.MAIN_HAND || !isBroom(handStack)) {
            return InteractionResult.PASS;
        }

        if (actor.getCooldowns().isOnCooldown(Items.BRUSH)) {
            float percent = actor.getCooldowns().getCooldownPercent(Items.BRUSH, 0.0F);
            int remainSeconds = Math.max(1,
                    (int) Math.ceil(percent * (BROOM_USE_COOLDOWN_TICKS / 20.0F)));
            hint(actor, Component.translatable(
                    "message.fengliang.cleaner.broom_cooldown", remainSeconds));
            return InteractionResult.SUCCESS;
        }
        MinecraftServer server = actor.getServer();
        if (server == null) {
            return InteractionResult.PASS;
        }
        int now = server.getTickCount();
        int selectedSlot = actor.getInventory().selected;
        CleanSession existing = SESSIONS.get(actor.getUUID());
        if (existing != null
                && existing.bodyId() == body.getId()
                && existing.selectedSlot() == selectedSlot
                && ItemStack.isSameItemSameComponents(handStack, existing.broomSnapshot())
                && now >= existing.lastSeenTick()
                && now - existing.lastSeenTick() <= HEARTBEAT_TIMEOUT_TICKS) {
            SESSIONS.put(actor.getUUID(), existing.touched(now));
            return InteractionResult.SUCCESS;
        }
        SESSIONS.put(actor.getUUID(), new CleanSession(
                body.getId(),
                selectedSlot,
                handStack.copy(),
                actor.getX(),
                actor.getY(),
                actor.getZ(),
                now,
                now));
        hintStart(actor);
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult handleBodyBag(ServerPlayer actor, PlayerBodyEntity body) {
        if (actor.isCreative()) {
            return InteractionResult.PASS;
        }
        MinecraftServer server = actor.getServer();
        if (server == null) {
            return InteractionResult.PASS;
        }
        int now = server.getTickCount();
        UUID id = actor.getUUID();
        Integer readyTick = BODY_BAG_USE_READY_TICK.get(id);
        if (readyTick != null && now < readyTick) {
            int remainSeconds = (readyTick - now + 19) / 20;
            actor.displayClientMessage(Component.translatable(
                    "message.fengliang.cleaner.bag_cooldown", remainSeconds), true);
            return InteractionResult.SUCCESS;
        }
        // 放行前立即预占冷却时间，防止同 tick 连续交互包双次生效。
        Integer previous = BODY_BAG_USE_READY_TICK.put(id, now + BODY_BAG_USE_COOLDOWN_TICKS);
        PENDING_BAG_COOLDOWN.put(id, new PendingBagUse(body.getId(), previous));
        return InteractionResult.PASS;
    }

    private static void applyBodyBagCooldown(MinecraftServer server) {
        if (PENDING_BAG_COOLDOWN.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<UUID, PendingBagUse>> it = PENDING_BAG_COOLDOWN.entrySet().iterator();
                it.hasNext();) {
            Map.Entry<UUID, PendingBagUse> entry = it.next();
            UUID id = entry.getKey();
            PendingBagUse pending = entry.getValue();
            it.remove();

            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                continue;
            }
            Entity bodyEntity = player.serverLevel().getEntity(pending.bodyId());
            if (bodyEntity instanceof PlayerBodyEntity body && body.isAlive()) {
                // 交互被其他模组取消、尸体未被清理：回滚预占冷却。
                if (pending.previousReadyTick() == null) {
                    BODY_BAG_USE_READY_TICK.remove(id);
                } else {
                    BODY_BAG_USE_READY_TICK.put(id, pending.previousReadyTick());
                }
                continue;
            }
            player.getCooldowns().addCooldown(TMMItems.BODY_BAG, BODY_BAG_USE_COOLDOWN_TICKS);
        }
    }

    private static void onServerTick(MinecraftServer server) {
        applyBodyBagCooldown(server);
        if (SESSIONS.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        for (Iterator<Map.Entry<UUID, CleanSession>> it = SESSIONS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, CleanSession> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !isActive(player)) {
                it.remove();
                continue;
            }
            CleanSession session = entry.getValue();
            if (now - session.lastSeenTick() > HEARTBEAT_TIMEOUT_TICKS) {
                it.remove();
                stopUse(player, InterruptCause.RELEASE);
                continue;
            }
            ItemStack mainHand = player.getMainHandItem();
            if (!isBroom(mainHand) || player.getInventory().selected != session.selectedSlot()) {
                it.remove();
                stopUse(player, InterruptCause.SWAP);
                continue;
            }
            if (!ItemStack.isSameItemSameComponents(mainHand, session.broomSnapshot())) {
                it.remove();
                stopUse(player, InterruptCause.HELD_MISMATCH);
                continue;
            }
            double dx = player.getX() - session.startX();
            double dy = player.getY() - session.startY();
            double dz = player.getZ() - session.startZ();
            if (dx * dx + dy * dy + dz * dz > MAX_DRIFT_SQR) {
                it.remove();
                stopUse(player, InterruptCause.MOVE);
                continue;
            }
            Entity bodyEntity = player.level().getEntity(session.bodyId());
            if (!(bodyEntity instanceof PlayerBodyEntity body) || !body.isAlive()
                    || body.distanceToSqr(player) > MAX_DISTANCE_SQR) {
                it.remove();
                stopUse(player, InterruptCause.BODY_GONE);
                continue;
            }
            int elapsed = now - session.startTick();
            if (elapsed >= CLEAN_TICKS) {
                it.remove();
                complete(player, body, mainHand);
                continue;
            }
            int remaining = CLEAN_TICKS - elapsed;
            if (elapsed > 0 && elapsed % HINT_INTERVAL_TICKS == 0) {
                int seconds = (remaining + 19) / 20;
                player.displayClientMessage(Component.translatable(
                        "message.fengliang.cleaner.progress", seconds), true);
            }
        }
    }

    private static void stopUse(ServerPlayer player, InterruptCause cause) {
        player.stopUsingItem();
        ServerPlayNetworking.send(player, new CleanerStopS2CPayload());
        hint(player, Component.translatable(
                "message.fengliang.cleaner.interrupted." + cause.name().toLowerCase(Locale.ROOT)));
    }

    private static void hint(ServerPlayer player, Component message) {
        int now = player.getServer() == null ? 0 : player.getServer().getTickCount();
        Integer last = LAST_HINT_TICK.get(player.getUUID());
        if (last != null && now >= last && now - last < HINT_COOLDOWN_TICKS) {
            return;
        }
        LAST_HINT_TICK.put(player.getUUID(), now);
        player.displayClientMessage(message, true);
    }

    private static void hintStart(ServerPlayer player) {
        int now = player.getServer() == null ? 0 : player.getServer().getTickCount();
        Integer last = LAST_START_TICK.get(player.getUUID());
        if (last != null && now >= last && now - last < HINT_COOLDOWN_TICKS / 2) {
            return;
        }
        LAST_START_TICK.put(player.getUUID(), now);
        player.displayClientMessage(
                Component.translatable("message.fengliang.cleaner.start"), true);
    }

    private static void complete(ServerPlayer player, PlayerBodyEntity body, ItemStack liveMainHandBroom) {
        player.stopUsingItem();
        ServerPlayNetworking.send(player, new CleanerStopS2CPayload());
        body.discard();
        consumeBroom(player, liveMainHandBroom);
        player.getCooldowns().addCooldown(Items.BRUSH, BROOM_USE_COOLDOWN_TICKS);
        int rewarded = rewardKillerTeam(player);
        player.displayClientMessage(Component.translatable(
                "message.fengliang.cleaner.done", rewarded, REWARD_COINS), true);
    }

    private static void consumeBroom(ServerPlayer player, ItemStack broom) {
        if (broom.isEmpty()) {
            return;
        }
        int max = broom.getMaxDamage();
        if (max <= 0) {
            max = BROOM_MAX_USES;
        }
        int damage = broom.getDamageValue();
        if (damage + 1 >= max) {
            broom.shrink(1);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F);
        } else {
            broom.setDamageValue(damage + 1);
        }
        player.inventoryMenu.broadcastChanges();
    }

    /** 给全场每个存活的杀手阵营玩家发 15 金币，返回实际发放人数。 */
    private static int rewardKillerTeam(ServerPlayer cleaner) {
        MinecraftServer server = cleaner.getServer();
        if (server == null) {
            return 0;
        }
        int count = 0;
        for (ServerPlayer target : server.getPlayerList().getPlayers()) {
            if (!GameUtils.isPlayerAliveAndSurvival(target)) {
                continue;
            }
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(target.level());
            if (game == null || !game.isKillerTeam(target)) {
                continue;
            }
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.getNullable(target);
            if (shop != null) {
                shop.addToBalance(REWARD_COINS);
                count++;
            }
        }
        return count;
    }

    private static boolean isActive(ServerPlayer player) {
        if (!GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRunning() && isAssigned(game.getRole(player));
    }
}
