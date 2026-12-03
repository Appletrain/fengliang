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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 清洁工（杀手中立阵营，字段组合对齐上游嬉命人 EMBALMER / 爱慕者 ADMIRER）。
 *
 * <p>阵营口径：{@code neutralForKiller} 且<b>不带</b> {@code neutral}，运行时
 * {@code isNeutrals=false}、{@code isNeutralForKiller=true}、{@code innocent=false}、
 * {@code canUseKiller=false}，与上游两个杀手中立角色逐字段一致。
 * {@code SRERole.isKiller()} 因 {@code isNeutralForKiller} 为真而恒 false，
 * 所以不会拿到杀手武器；{@code isKillerTeam()} 只看 {@code isNeutralForKiller || canUseKiller}，
 * 仍为 true，阵营判定、透视、金币归属全按杀手方走。
 * 另外 {@code getAllRoles} 的杀手池谓词同时排除 {@code isNeutrals} 与 {@code isNeutralForKiller}，
 * 所以清洁工进的是中立池，不会挤掉持刀杀手的名额。
 *
 * <p>心情口径（用户 2026-12-01 指定）：{@code MoodType.FAKE} + 浅粉 {@code (255,192,203)}，
 * 与嬉命人 / 爱慕者同款 —— 假心情（san 不降）、走 {@code renderKiller} 分支、
 * 因 {@code isNeutrals=true} 图标为 {@code MOOD_JESTER}（小丑）。
 *
 * <p>技能：
 * <ul>
 *   <li>本能透视：按下本能透视键后看不见任何活人，只看见尸体（客户端 {@code CleanerInstinctColor}，
 *       仅在 {@code SREClient.isInstinctEnabled()} 为真时着色）；</li>
 *   <li>初始 1 把扫帚（原版刷子 + 5 点耐久）；</li>
 *   <li>手持扫帚右键尸体开始清理，需原地站桩 3 秒；移动 / 受伤 / 换物品 / 尸体消失都会打断，
 *       打断不消耗耐久；完成后尸体消失、扫帚耐久 -1、全场每个存活的杀手阵营玩家 +15 金币；</li>
 *   <li>扫帚耐久耗尽按原版规则损坏消失；</li>
 *   <li>商店：扫帚 200 金币（无购买冷却）、裹尸袋 50 金币（购买冷却 30 秒）；
 *       裹尸袋走原版 {@code BodyBagItem} 的瞬间清理，但使用冷却由 2 秒延长到 60 秒，
 *       属于纯工具，<b>不给</b>金币（用户 2026-11-28 确认）。</li>
 * </ul>
 *
 * <p>站位进度用 {@code ServerTickEvents.END_SERVER_TICK} 每 tick 推进，只遍历有会话的玩家；
 * 进度提示每 5 tick 发一次 actionbar，避免每 tick 发包。
 *
 * <p>「按住右键」用<b>交互包心跳</b>判定，不用 {@code isUsingItem()}：客户端按住右键时原版每 4 tick
 * 重发一次 {@code ServerboundInteractPacket}，{@link #HEARTBEAT_TIMEOUT_TICKS} 内没有新包即视为松手。
 * 这样既不会出现「使用状态丢失」，也不会播放 {@code UseAnim.BRUSH} 的左右摆动。
 */
public final class CleanerProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    /**
     * 内部 ID 用 {@code corpse_cleaner}，<b>不能</b>用 {@code cleaner}：
     * 上游 star_rail_express 已经有 {@code noellesroles:cleaner}（「清道夫」，杀手阵营，
     * 硫酸桶清尸 + 技能清掉落物），而 {@code TMMRoles.registerRole} 是
     * {@code ROLES.put(id, role)} 直接覆盖 —— 同 ID 会互相顶掉，角色书里就看不到本角色。
     */
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "corpse_cleaner");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "corpse_cleaner");

    /** 扫帚可用次数，同时也是物品的最大耐久。 */
    public static final int BROOM_MAX_USES = 5;

    /** 站桩所需 tick：3 秒。 */
    private static final int CLEAN_TICKS = 3 * 20;
    /**
     * 允许的水平漂移（格），超过即视为移动而打断。用平方比较，省一次开方。
     *
     * <p>2026-12-01 用户要求 0.15 → 0.5：0.15 太严，轻微挪位 / 被推 / 载具微动都会秒断，
     * 配合「中断后自动重开」会变成「开始清理 ↔ 清理被打断」反复覆盖，进度攒不满 3 秒。
     */
    private static final double MAX_DRIFT_SQR = 0.5 * 0.5;
    /** 与尸体的最大距离（格）。 */
    private static final double MAX_DISTANCE_SQR = 4.5 * 4.5;
    /** 每次完成清理发给每位杀手阵营玩家的金币。 */
    private static final int REWARD_COINS = 15;
    /** 扫帚使用冷却：15 秒（完成后才写入，打断不计）。 */
    private static final int BROOM_USE_COOLDOWN_TICKS = 15 * 20;
    /** 进度 actionbar 的刷新间隔（tick）。 */
    private static final int HINT_INTERVAL_TICKS = 5;
    /**
     * 心跳超时：超过这么多 tick 没收到交互包，就判定「松开了右键」。
     *
     * <p>客户端按住右键时，原版 {@code Minecraft.startUseItem} 会把 {@code rightClickDelay}
     * 设为 4，因此<b>每 4 tick 重发一次</b> {@code ServerboundInteractPacket}。留 2.5 倍余量
     * 吸收网络与服务端卡顿，同时让松手检测仍在 0.5 秒内。
     */
    private static final int HEARTBEAT_TIMEOUT_TICKS = 10;
    /** 同类 actionbar 提示的最小间隔，避免移动中反复「开始 / 中断」刷屏。 */
    private static final int HINT_COOLDOWN_TICKS = 20;
    /** 商店价格。 */
    private static final int BROOM_PRICE = 200;
    private static final int BODY_BAG_PRICE = 50;
    /** 裹尸袋购买冷却：30 秒。 */
    private static final long BODY_BAG_BUY_COOLDOWN_MS = 30_000L;
    /** 裹尸袋使用冷却：60 秒。 */
    private static final long BODY_BAG_USE_COOLDOWN_MS = 60_000L;
    private static final int BODY_BAG_USE_COOLDOWN_TICKS = 60 * 20;

    private static SRERole cleanerRole;

    /** 正在站桩的玩家；只有真实执行清理的那一刻才写入，播完立即移除。 */
    private static final Map<UUID, CleanSession> SESSIONS = new ConcurrentHashMap<>();
    /** 每位清洁工上次购买裹尸袋的时间（毫秒），用于 30 秒购买冷却。 */
    private static final Map<UUID, Long> BODY_BAG_BUY_TIMES = new ConcurrentHashMap<>();
    /** 每位清洁工上次使用裹尸袋的时间（毫秒），用于 60 秒使用冷却与倒计时提示。 */
    private static final Map<UUID, Long> BODY_BAG_USE_TIMES = new ConcurrentHashMap<>();
    /** 本 tick 放行过裹尸袋的玩家，等 tick 结束时把上游写的 40 tick 冷却改写掉。 */
    private static final Set<UUID> PENDING_BAG_COOLDOWN = ConcurrentHashMap.newKeySet();
    /** 每位玩家上一次 actionbar 提示的 tick；只用于「开始 / 中断 / 冷却」这类可重复文案的限流。 */
    private static final Map<UUID, Integer> LAST_HINT_TICK = new ConcurrentHashMap<>();
    /** 「开始清理」单独计时：与中断提示分开，避免刚被打断就看不到下一次开始提示。 */
    private static final Map<UUID, Integer> LAST_START_TICK = new ConcurrentHashMap<>();

    /** 中断原因：只用于给玩家更准确的 actionbar 文案，不参与任何判定。 */
    private enum InterruptCause {
        /** 交互包心跳超时：松开了右键，或准星移开了尸体。 */
        RELEASE,
        /** 主手不再是扫帚（换成别的物品）。 */
        SWAP,
        /** 主手还是扫帚，但不是开始时那一把（组件不一致）。 */
        HELD_MISMATCH,
        /** 站桩期间身体移动超过容错。 */
        MOVE,
        /** 受到伤害。 */
        HURT,
        /** 尸体消失，或与尸体的距离超过 4.5 格。 */
        BODY_GONE
    }

    private CleanerProvider() {
    }

    /**
     * 一次站桩会话：记住是哪具尸体、哪把扫帚、从哪站起、第几 tick 开始、最后收到心跳的 tick。
     *
     * <p>{@code startTick} 必须跨心跳保持不变 —— 客户端按住右键时每 4 tick 就会重发交互包，
     * 若每次发包都重建会话，进度会被永久重置在 4 tick，攒不满 3 秒。
     */
    private record CleanSession(int bodyId, ItemStack broom, double startX, double startZ,
            int startTick, int lastSeenTick) {

        CleanSession touched(int now) {
            return new CleanSession(bodyId, broom, startX, startZ, startTick, now);
        }
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFB03A2E) // 血红：一眼归入杀手方
                        // 心情口径与上游嬉命人 embalmer / 爱慕者 admirer 完全一致：
                        // FAKE 假心情（san 不降）、isNeutrals=false、isNeutralForKiller=true，
                        // 心情色由 RoleRuntimeFix 写成浅粉 (255,192,203)。
                        .moodType(MoodType.FAKE)
                        .nameKey("role.fengliang.cleaner")
                        .descriptionKey("role.fengliang.cleaner.description")
                        .simpleDescriptionKey("role.fengliang.cleaner.simple")
                        .objectivesKey("role.fengliang.cleaner.objectives")
                        .build())
                // 杀手中立：字段组合与上游嬉命人 embalmer / 爱慕者 admirer 一致 ——
                // isNeutralForKiller=true、isNeutrals=false。算杀手阵营（isKillerTeam），
                // 但不是杀手本人（isKiller=false），不拿刀、进不了杀手池。
                .faction(RoleFactionProfile.builder()
                        .notNeutral()
                        .neutralForKiller()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(4000) // 40%，同静默猎手
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                // 透视（用户 2026-12-01 22:14）：按直觉键开启，看不见活人，只透视尸体。
                // 上游 SREClient.isInstinctEnabled() 要求 role.canUseInstinct() 为真 ——
                // 清洁工 isKiller() 为 false，不配这一项透视键按下去没有反应。
                // instinctNightVision 照抄爱慕者（admirer）：那边用的是
                // setCanUseInstinctAndNightVision(true)，开透视同时给夜视。
                .visibility(RoleVisibilityProfile.builder()
                        .canUseInstinct()
                        .instinctNightVision()
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        .occupiedRoleCount(1)
                        .build())
                // 初始自带一把满耐久扫帚。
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

        cleanerRole = RoleRuntimeFix.track(registrar.add(definition));

        UseEntityCallback.EVENT.register(CleanerProvider::onUseEntity);
        ServerTickEvents.END_SERVER_TICK.register(CleanerProvider::onServerTick);
        OnGameStarted.EVENT.register(level -> resetSessionState());
        OnGameEnd.EVENT.register((level, game) -> resetSessionState());
    }

    /** 每局开始/结束清空所有计时与站桩会话，避免上一局的状态残留到下一局。 */
    private static void resetSessionState() {
        SESSIONS.clear();
        BODY_BAG_BUY_TIMES.clear();
        BODY_BAG_USE_TIMES.clear();
        PENDING_BAG_COOLDOWN.clear();
        LAST_HINT_TICK.clear();
        LAST_START_TICK.clear();
    }

    /**
     * 造一把扫帚：载体是原版刷子，换成自定义名并写入最大耐久 5。
     *
     * <p>不注册新物品 ID，因此不需要模型 / 贴图；耐久条由原版按
     * {@code MAX_DAMAGE} 与 {@code DAMAGE} 两个组件自动画在图标下方，
     * 也就是用户要的「指针在其上可以看见剩余耐久」。
     */
    public static ItemStack newBroom() {
        ItemStack stack = new ItemStack(Items.BRUSH);
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.fengliang.cleaner.broom"));
        stack.set(DataComponents.MAX_DAMAGE, BROOM_MAX_USES);
        stack.set(DataComponents.DAMAGE, 0);
        return stack;
    }

    /** 只认我们发出去的那把扫帚：原版刷子默认耐久 64，因此用最大耐久做标记。 */
    private static boolean isBroom(ItemStack stack) {
        return stack.is(Items.BRUSH) && stack.getMaxDamage() == BROOM_MAX_USES;
    }

    /** 商店：扫帚 200、裹尸袋 50（购买冷却 30 秒）；用 live 供应避免物品注册顺序问题。 */
    public static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        entries.add(new ShopEntry(newBroom(), BROOM_PRICE, ShopEntry.Type.TOOL));
        entries.add(new BodyBagShopEntry());
        return entries;
    }

    /**
     * 带 30 秒购买冷却的裹尸袋条目。
     *
     * <p>上游 {@code SREPlayerShopComponent.tryBuy} 的顺序是
     * {@code 余额 → canDisplay → canBuy → isSafeTime → onBuy → 扣钱}，
     * 把冷却塞进 {@code canBuy} 就能在扣钱之前拦住；返回 false 时上游会把
     * {@link #getFailedMessage()} 拼进「购买失败：%s」，所以可以给出剩余秒数。
     * 客户端没有计时表，只在服务端裁决（客户端返回 true 让按钮保持可点）。
     */
    private static final class BodyBagShopEntry extends ShopEntry {

        BodyBagShopEntry() {
            super(new ItemStack(TMMItems.BODY_BAG), BODY_BAG_PRICE, ShopEntry.Type.TOOL);
        }

        @Override
        public boolean canBuy(Player player) {
            if (!super.canBuy(player)) {
                return false;
            }
            if (player.level().isClientSide()) {
                return true;
            }
            Long last = BODY_BAG_BUY_TIMES.get(player.getUUID());
            if (last == null) {
                return true;
            }
            long remain = BODY_BAG_BUY_COOLDOWN_MS - (System.currentTimeMillis() - last);
            if (remain <= 0) {
                return true;
            }
            setFailedMessage(Component.translatable(
                    "message.fengliang.cleaner.bag_buy_cooldown", (remain + 999) / 1000));
            return false;
        }

        @Override
        public boolean onBuy(Player player) {
            boolean bought = super.onBuy(player);
            if (bought) {
                BODY_BAG_BUY_TIMES.put(player.getUUID(), System.currentTimeMillis());
            }
            return bought;
        }
    }

    /**
     * 判断某个角色实例是不是清洁工。
     *
     * <p>按 <b>ID 比较</b>，不做对象引用比较：客户端 {@code SREGameWorldComponent.getRole(player)}
     * 拿到的实例与服务端注册时保存的 {@link #cleanerRole} 不保证是同一个对象，用 {@code ==}
     * 会在客户端静默判假 —— 透视配置因此一直没生效（和此前 {@code ItemStack ==} 是同一类坑）。
     */
    public static boolean isAssigned(SRERole role) {
        return role != null && ID.equals(role.identifier());
    }

    private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand,
            Entity entity, EntityHitResult hitResult) {
        if (!(entity instanceof PlayerBodyEntity body)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            if (isLocalCleaner(player)) {
                // 客户端预测：BodyBagItem 在本地会先 discard 掉尸体，冷却中必须一起拦下，
                // 否则服务端拒绝后尸体在客户端已消失（不同步）。冷却由 ClientboundCooldownPacket
                // 下发生效，因此这里判断的是服务端刚写下的那 1200 tick。
                if (player.getMainHandItem().is(TMMItems.BODY_BAG)
                        && player.getCooldowns().isOnCooldown(TMMItems.BODY_BAG)) {
                    return InteractionResult.SUCCESS;
                }
                // 扫帚：这里刻意 <b>不</b> 调 startUsingItem。
                // ① 原版只有「客户端未处于使用中」时才会调 startUseItem 重发交互包
                //    （Minecraft 里是 rightClickDelay == 0 && !isUsingItem()），
                //    一旦进入使用状态就不再发包，服务端要靠 isUsingItem 才能知道还按着，
                //    而那个标志位实测会被意外清掉，于是「使用状态丢失」+ 进度锁死；
                // ② 进入使用状态会播放 UseAnim.BRUSH 的左右摆动，用户要求去掉。
                // 返回 PASS 让交互包照常发给服务端：客户端每 4 tick 重发一次，服务端拿它当心跳。
                if (hand == InteractionHand.MAIN_HAND && isBroom(player.getMainHandItem())) {
                    return InteractionResult.PASS;
                }
            }
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer actor)) {
            return InteractionResult.PASS;
        }
        // 只接主手：副手位的扫帚不参与，避免双手各一把时判定混乱。
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!isActive(actor)) {
            return InteractionResult.PASS;
        }
        ItemStack held = actor.getMainHandItem();
        if (!isBroom(held)) {
            // 不是扫帚：裹尸袋要额外管 60 秒使用冷却，其余一律交还原版。
            return handleBodyBag(actor);
        }
        // 扫帚 15 秒使用冷却：完成后才写入，冷却期内连发起都不允许。
        if (actor.getCooldowns().isOnCooldown(Items.BRUSH)) {
            float percent = actor.getCooldowns().getCooldownPercent(Items.BRUSH, 0.0F);
            int remainSeconds = Math.max(1,
                    (int) Math.ceil(percent * (BROOM_USE_COOLDOWN_TICKS / 20.0F)));
            // 按住右键时客户端每 4 tick 就会重试一次，提示必须限流，否则一秒刷五条。
            hint(actor, Component.translatable(
                    "message.fengliang.cleaner.broom_cooldown", remainSeconds));
            return InteractionResult.SUCCESS;
        }
        MinecraftServer server = actor.getServer();
        if (server == null) {
            return InteractionResult.PASS;
        }
        int now = server.getTickCount();
        CleanSession existing = SESSIONS.get(actor.getUUID());
        if (existing != null && existing.bodyId() == body.getId()
                && ItemStack.isSameItemSameComponents(held, existing.broom())
                && now - existing.lastSeenTick() >= 0
                && now - existing.lastSeenTick() <= HEARTBEAT_TIMEOUT_TICKS) {
            // 心跳续期：同一具尸体、同一把扫帚、上一包还没超时 —— 只刷新时间，不重置进度。
            SESSIONS.put(actor.getUUID(), existing.touched(now));
            return InteractionResult.SUCCESS;
        }
        // 新会话（首次按下，或换了尸体/扫帚，或上一包已超时）。
        SESSIONS.put(actor.getUUID(), new CleanSession(body.getId(), held,
                actor.getX(), actor.getZ(), now, now));
        hintStart(actor);
        // 拦下右键，避免原版刷子对尸体做别的事。
        return InteractionResult.SUCCESS;
    }

    /**
     * 裹尸袋：拦下 60 秒冷却内的使用，其余放行给上游 {@code BodyBagItem}。
     *
     * <p>放行时这里不自己实现任何动作——尸体消失、音效、消耗 1 个全部由原版完成，
     * 只把它在同一次交互里写入的 40 tick 冷却，在 {@code END_SERVER_TICK}
     * 改写为 1200 tick，并记下时间戳用于提示剩余秒数。
     */
    private static InteractionResult handleBodyBag(ServerPlayer actor) {
        if (!actor.getMainHandItem().is(TMMItems.BODY_BAG)) {
            return InteractionResult.PASS;
        }
        Long last = BODY_BAG_USE_TIMES.get(actor.getUUID());
        long remain = last == null ? 0
                : BODY_BAG_USE_COOLDOWN_MS - (System.currentTimeMillis() - last);
        if (remain > 0) {
            actor.displayClientMessage(Component.translatable(
                    "message.fengliang.cleaner.bag_cooldown", (remain + 999) / 1000), true);
            // 拦下本次交互，避免上游仍然把尸体处理掉。
            return InteractionResult.SUCCESS;
        }
        PENDING_BAG_COOLDOWN.add(actor.getUUID());
        return InteractionResult.PASS;
    }

    /** 把上游刚写下的 40 tick 裹尸袋冷却改写为 60 秒，并记录时间戳。 */
    private static void applyBodyBagCooldown(MinecraftServer server) {
        if (PENDING_BAG_COOLDOWN.isEmpty()) {
            return;
        }
        for (Iterator<UUID> it = PENDING_BAG_COOLDOWN.iterator(); it.hasNext();) {
            UUID id = it.next();
            it.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                continue;
            }
            player.getCooldowns().addCooldown(TMMItems.BODY_BAG, BODY_BAG_USE_COOLDOWN_TICKS);
            // 服务端 addCooldown 不会自动下发客户端；客户端预测拦截依赖这里的 1200 tick，
            // 必须显式发包，否则 2 秒后客户端提前删尸体、服务端仍拒绝（双端不同步）。
            player.connection.send(new ClientboundCooldownPacket(
                    TMMItems.BODY_BAG, BODY_BAG_USE_COOLDOWN_TICKS));
            BODY_BAG_USE_TIMES.put(id, System.currentTimeMillis());
        }
    }

    private static void onServerTick(MinecraftServer server) {
        applyBodyBagCooldown(server);
        if (SESSIONS.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        for (Iterator<Map.Entry<UUID, CleanSession>> it = SESSIONS.entrySet().iterator(); it
                .hasNext();) {
            Map.Entry<UUID, CleanSession> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !isActive(player)) {
                it.remove();
                continue;
            }
            CleanSession session = entry.getValue();
            // ① 心跳：客户端按住右键时每 4 tick 重发一次交互包，超过阈值没收到就是松手了。
            // 不再依赖 isUsingItem()：那个标志位实测会被别处清掉，一旦清掉客户端又因为
            // 处于使用状态而不再发包，判定永远为假 —— 就是「使用状态丢失」的由来。
            if (now - session.lastSeenTick() > HEARTBEAT_TIMEOUT_TICKS) {
                it.remove();
                stopUse(player, InterruptCause.RELEASE);
                continue;
            }
            // ② 主手是否还是扫帚（按物品特征判断，不比对对象引用）。
            ItemStack mainHand = player.getMainHandItem();
            if (!isBroom(mainHand)) {
                it.remove();
                stopUse(player, InterruptCause.SWAP);
                continue;
            }
            // ③ 是否还是开始时那一把：比较物品 + 组件（含耐久），而不是 == 引用。
            if (!ItemStack.isSameItemSameComponents(mainHand, session.broom())) {
                it.remove();
                stopUse(player, InterruptCause.HELD_MISMATCH);
                continue;
            }
            double dx = player.getX() - session.startX();
            double dz = player.getZ() - session.startZ();
            if (dx * dx + dz * dz > MAX_DRIFT_SQR) {
                it.remove();
                stopUse(player, InterruptCause.MOVE);
                continue;
            }
            if (player.hurtTime > 0) {
                it.remove();
                stopUse(player, InterruptCause.HURT);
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
                complete(player, body, session.broom());
                continue;
            }
            // 倒计时按整秒显示，最后一秒也走同一条普通文案：不换色、不闪烁（用户 2026-12-01 要求）。
            int remaining = CLEAN_TICKS - elapsed;
            if (elapsed > 0 && elapsed % HINT_INTERVAL_TICKS == 0) {
                // 向上取整：剩 2.05 秒也显示 3 秒，避免数字每 0.25 秒乱跳。
                int seconds = (remaining + 19) / 20;
                player.displayClientMessage(Component.translatable(
                        "message.fengliang.cleaner.progress", seconds), true);
            }
        }
    }

    /**
     * 结束一次站桩：清掉可能残留的「使用中」状态，并通知客户端一起清，然后给玩家原因。
     *
     * <p>本角色已经<b>不</b>主动进 {@code startUsingItem}（那会导致刷子左右摆动，
     * 且客户端进入使用状态后就不再重发交互包）。这里保留停用是为兜底：若别的模组或
     * 原版流程把玩家塞进了 using，客户端 {@code Minecraft} 会因
     * {@code !isUsingItem()} 条件不满足而停止重发交互包，心跳随之断掉、按住也再按不动。
     * 服务端 {@code stopUsingItem()} 不同步到客户端，所以必须补一个 S2C 空包。
     */
    private static void stopUse(ServerPlayer player, InterruptCause cause) {
        player.stopUsingItem();
        ServerPlayNetworking.send(player, new CleanerStopS2CPayload());
        hint(player, Component.translatable(
                "message.fengliang.cleaner.interrupted." + cause.name().toLowerCase(Locale.ROOT)));
    }

    /** actionbar 限流：同一玩家 {@link #HINT_COOLDOWN_TICKS} 内只显示一条，避免移动中反复刷屏。 */
    private static void hint(ServerPlayer player, Component message) {
        int now = player.getServer() == null ? 0 : player.getServer().getTickCount();
        Integer last = LAST_HINT_TICK.get(player.getUUID());
        if (last != null && now >= last && now - last < HINT_COOLDOWN_TICKS) {
            return;
        }
        LAST_HINT_TICK.put(player.getUUID(), now);
        player.displayClientMessage(message, true);
    }

    /** 「开始清理」单独限流（0.5 秒一条）：与中断提示互不占用，刚被打断也能看到新的开始提示。 */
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

    private static void complete(ServerPlayer player, PlayerBodyEntity body, ItemStack broom) {
        // 完成后一并退出使用状态：否则刷子会继续摆动到 200 tick，按住右键也按不动。
        player.stopUsingItem();
        ServerPlayNetworking.send(player, new CleanerStopS2CPayload());
        body.discard();
        consumeBroom(player, broom);
        // 15 秒使用冷却：按物品类型写，换新扫帚也要等；打断不计（只在完成后写）。
        player.getCooldowns().addCooldown(Items.BRUSH, BROOM_USE_COOLDOWN_TICKS);
        int rewarded = rewardKillerTeam(player);
        player.displayClientMessage(Component.translatable(
                "message.fengliang.cleaner.done", rewarded, REWARD_COINS), true);
    }

    /**
     * 扣 1 点耐久；最后一点扣完按原版规则损坏消失并播放损坏音效。
     *
     * <p>不用 {@code ItemStack.hurtAndBreak}，因为它对「非工具类物品 + 自定义耐久」的行为
     * 依赖具体版本实现；直接读写 DAMAGE 组件最可控。
     */
    private static void consumeBroom(ServerPlayer player, ItemStack broom) {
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
            SREPlayerShopComponent.KEY.get(target).addToBalance(REWARD_COINS);
            count++;
        }
        return count;
    }

    private static boolean isActive(ServerPlayer player) {
        if (cleanerRole == null || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRole(player, cleanerRole);
    }

    /** 客户端版 {@link #isActive}：只判角色，不判存活（客户端队友状态本身不同步）。 */
    private static boolean isLocalCleaner(Player player) {
        if (cleanerRole == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRole(player, cleanerRole);
    }
}
