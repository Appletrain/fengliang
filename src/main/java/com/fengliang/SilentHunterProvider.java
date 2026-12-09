package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.behavior.RoleCombatHooks;
import com.habitrain.core.api.role.v2.behavior.RoleHookContext;
import com.habitrain.core.api.role.v2.behavior.RoleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleLifecycleHooks;
import com.habitrain.core.api.role.v2.behavior.RoleScope;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.skill.RoleSkillSpec;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.event.OnPlayerDeath;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.role.TraitorAndModifiers;
import org.jetbrains.annotations.Nullable;
import pro.fazeclan.river.stupid_express.constants.SEModifiers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 静默猎手 / Silent Hunter —— 警长阵营，冲刺型角色。
 *
 * <p>核心机制：
 * <ul>
 *   <li>登场获得轻灵（不与玩家碰撞）与鬼祟（8 格内杀手无法透视）。</li>
 *   <li>G 键水平冲刺 8 格；穿过 2 名及以上玩家时，本次冷却从 60 秒降为 30 秒。</li>
 *   <li>每完成 3 个任务获得 1 把飞刀；飞刀投掷与近战共享 8 秒冷却。</li>
 *   <li>能看见饮料盘/餐盘上的毒素粒子；只有自己可见。</li>
 *   <li>死亡时固定额外掉落 1 把普通左轮；身上携带的左轮/警长手枪按原类型掉落。</li>
 * </ul>
 */
public final class SilentHunterProvider {

    public static final String MOD_ID = NunProvider.MOD_ID;
    public static final RoleKey KEY = RoleKey.of(MOD_ID, "silent_hunter");
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "silent_hunter");
    public static final ResourceLocation SKILL_ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "silent_hunter_dash");
    /** 飞刀共享冷却：8 秒。 */
    public static final int KNIFE_COOLDOWN_TICKS = 8 * 20;

    private static final int GUN_SWEEP_INTERVAL_TICKS = 5 * 20;

    private static final int DASH_TICKS = 5;
    private static final int DASH_SUBSTEPS = 4;
    private static final double DASH_BLOCKS = 8.0D;
    private static final double DASH_PER_TICK = DASH_BLOCKS / DASH_TICKS;
    private static final double DASH_PER_SUBSTEP = DASH_PER_TICK / DASH_SUBSTEPS;
    private static final double[] DASH_STEP_UP_HEIGHTS = {0.25D, 0.5D};
    private static final int HALF_COOLDOWN_TICKS = 30 * 20;
    private static final double HIT_INFLATE = 0.3D;

    /** 本局静默猎手 UUID；死亡后角色查询可能失效时兜底。 */
    private static final Set<UUID> HUNTERS = ConcurrentHashMap.newKeySet();
    /** 仅对 2 tick 内的重复死亡事件去重，允许原地复活的静默猎手再次死亡时正常掉落左轮。 */
    private static final Map<UUID, Long> LAST_DEATH_TICK = new ConcurrentHashMap<>();
    /** 正在冲刺的玩家。 */
    private static final Map<UUID, DashState> DASHES = new ConcurrentHashMap<>();

    private static SRERole silentHunterRole;

    private static final class DashState {
        private final Vec3 direction;
        private final Set<UUID> hitPlayers = new HashSet<>();
        private int ticksLeft = DASH_TICKS;

        private DashState(Vec3 direction) {
            this.direction = direction;
        }
    }

    private SilentHunterProvider() {
    }

    public static void register(RoleExtensionRegistrar registrar) {
        RoleSkill.Definition dash = RoleSkill.skill(
                        SKILL_ID,
                        "skill.fengliang.silent_hunter_dash",
                        SilentHunterProvider::castDash)
                .cooldownSeconds(60)
                .showOnHud(true)
                .announceToSelf(false)
                .build();

        RoleDefinition definition = RoleDefinition.builder(KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF4B4B4B) // 深灰
                        .moodType(MoodType.REAL)
                        .nameKey("role.fengliang.silent_hunter")
                        .descriptionKey("role.fengliang.silent_hunter.description")
                        .simpleDescriptionKey("role.fengliang.silent_hunter.simple")
                        .objectivesKey("role.fengliang.silent_hunter.objectives")
                        .build())
                .faction(RoleFactionProfile.builder()
                        .innocent()
                        .vigilanteTeam()
                        .build())
                .spawn(RoleSpawnProfile.builder()
                        .defaultMax(1)
                        .enableChance(4000) // 40%
                        // 不设人数门槛，与其余附属包角色保持一致。
                        .needPlayerCount(-1)
                        .maxPlayerCount(-1)
                        .build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .canBeRandomed()
                        .canSeeCoin()
                        // canPickUpRevolver 默认 false：普通左轮与警长手枪都不能捡。
                        .occupiedRoleCount(1)
                        .build())
                .book(RoleBookContent.of(RoleBookPage.of(
                        Component.translatable("book.fengliang.silent_hunter.title"),
                        Component.translatable("book.fengliang.silent_hunter.body"))))
                .economy(RoleEconomyProfile.builder()
                        .live(SilentHunterProvider::shopEntries)
                        .build())
                .skill(RoleSkillSpec.of(dash))
                .maxSprintTime(250)
                .canSeeTime(false)
                .build();

        silentHunterRole = RoleRuntimeFix.track(registrar.add(definition));
        if (silentHunterRole != null) {
            // 明确禁止拾取枪械。RoleCompatibilityProfile 默认也是 false；
            // 注意 Builder 只有 canPickUpRevolver() 这个“开启”方法，没有 false 重载。
            silentHunterRole.setCanPickUpRevolver(false);
        }
        configureTaskReward();

        registrar.hooks(KEY, RoleScope.HOLDER, RoleHooks.builder()
                .lifecycle(new RoleLifecycleHooks() {
                    @Override
                    public void onAssigned(ServerPlayer player, RoleHookContext ctx) {
                        HUNTERS.add(player.getUUID());
                        LAST_DEATH_TICK.remove(player.getUUID());
                        setInitialCoins(player);
                        // 放到下一 tick，避开随机词条分配，确保轻灵/鬼祟能与随机词条叠加。
                        MinecraftServer server = player.getServer();
                        if (server != null) {
                            server.execute(() -> {
                                if (isSilentHunter(player)) {
                                    grantSignatureModifiers(player);
                                }
                            });
                        }
                    }

                    @Override
                    public void onGameTrueStart(ServerLevel level, RoleHookContext ctx) {
                        for (ServerPlayer player : level.players()) {
                            if (isSilentHunter(player)) {
                                setInitialCoins(player);
                            }
                        }
                    }

                    @Override
                    public void onLost(ServerPlayer player, RoleHookContext ctx) {
                        // 词条按需求保留；停止未完成的冲刺并移除身份登记，避免切职业后死亡仍掉落额外左轮。
                        UUID id = player.getUUID();
                        DASHES.remove(id);
                        HUNTERS.remove(id);
                    }

                    @Override
                    public void onGameEnd(ServerLevel level, RoleHookContext ctx) {
                        clearRoundState();
                    }
                })
                .combat(new RoleCombatHooks() {
                    @Override
                    public void onDeath(ServerPlayer victim, ResourceLocation deathReason, RoleHookContext ctx) {
                        handleDeath(victim);
                    }
                })
                .build());

        // 中央死亡流程：OnPlayerDeath 触发时背包仍完整，适合统计并清理携带的左轮。
        OnPlayerDeath.EVENT.register((player, deathReason) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                handleDeath(serverPlayer);
            }
        });
        // 兜底：某些死亡路径不触发 OnPlayerDeath；LAST_DEATH_TICK 2 tick 窗口去重。
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                handleDeath(serverPlayer);
            }
        });

        OnGameStarted.EVENT.register(level -> {
            DASHES.clear();
            LAST_DEATH_TICK.clear();
            grantModifiersToHunters(level);
        });
        OnGameEnd.EVENT.register((level, game) -> clearRoundState());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            DASHES.remove(id);
            HUNTERS.remove(id);
            LAST_DEATH_TICK.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearRoundState());
        // 合并为一个 tick 回调：冲刺位移仍需每 tick（但空队列时立即返回），
        // 枪械兜底自带 5 秒取模，这样每 tick 少一次事件分发。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickDashes(server);
            sweepHunterGuns(server);
        });
    }

    private static void configureTaskReward() {
        if (silentHunterRole == null) {
            return;
        }
        Item knife = org.agmas.noellesroles.init.ModItems.THROWING_KNIFE;
        if (knife == null || knife == Items.AIR) {
            return;
        }
        silentHunterRole
                .setTaskReward(3, -1, silentHunterKnife())
                .setTaskRewardMessage("message.fengliang.silent_hunter.knife_reward");
    }

    /**
     * 与女仆咲夜商店里的飞刀使用同一个特殊模型：CustomModelData 1。
     */
    private static ItemStack silentHunterKnife() {
        ItemStack stack = new ItemStack(org.agmas.noellesroles.init.ModItems.THROWING_KNIFE);
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
        return stack;
    }

    private static List<ShopEntry> shopEntries() {
        List<ShopEntry> entries = new ArrayList<>(2);
        Item knife = org.agmas.noellesroles.init.ModItems.THROWING_KNIFE;
        if (knife != null && knife != Items.AIR) {
            entries.add(new ShopEntry(silentHunterKnife(), 120, ShopEntry.Type.WEAPON));
        }
        Item key = org.agmas.noellesroles.init.ModItems.MASTER_KEY_P;
        if (key != null && key != Items.AIR) {
            entries.add(new ShopEntry(new ItemStack(key), 100, ShopEntry.Type.TOOL));
        }
        return entries;
    }

    // ==================== 技能：冲刺 ====================

    private static boolean castDash(RoleSkill.RoleSkillContext ctx) {
        ServerPlayer player = ctx.player();
        if (player == null
                || !isAdventure(player)
                || !isSilentHunter(player)
                || !isGameRunning(player)
                || player.isPassenger()
                || player.hasEffect(ModEffects.MOVE_BANED)
                || player.hasEffect(ModEffects.USED_BANED)) {
            return false;
        }
        if (DASHES.containsKey(player.getUUID())) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.silent_hunter.dashing"), true);
            return false;
        }

        float yawRad = (float) Math.toRadians(player.getYRot());
        Vec3 direction = new Vec3(-Math.sin(yawRad), 0.0D, Math.cos(yawRad)).normalize();
        DASHES.put(player.getUUID(), new DashState(direction));

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                player.getX(), player.getY() + 0.9D, player.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        return true;
    }

    private static void tickDashes(MinecraftServer server) {
        if (DASHES.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, DashState> entry : DASHES.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            DashState state = entry.getValue();
            if (player == null
                    || !isAdventure(player)
                    || !isSilentHunter(player)
                    || !isGameRunning(player)
                    || player.isPassenger()
                    || player.hasEffect(ModEffects.MOVE_BANED)) {
                DASHES.remove(entry.getKey());
                continue;
            }

            stepDash(player, state);
            if (state.ticksLeft <= 0) {
                DASHES.remove(entry.getKey());
                finishDash(player, state);
            }
        }
    }

    private static void stepDash(ServerPlayer player, DashState state) {
        ServerLevel level = player.serverLevel();
        Vec3 curPos = player.position();
        AABB curBox = player.getBoundingBox();
        Vec3 subStep = state.direction.scale(DASH_PER_SUBSTEP);
        boolean moved = false;
        boolean blocked = false;

        for (int i = 0; i < DASH_SUBSTEPS; i++) {
            Vec3 nextPos = null;
            AABB nextBox = null;
            AABB flatBox = curBox.move(subStep.x, 0.0D, subStep.z);
            if (level.noCollision(player, flatBox)) {
                nextPos = curPos.add(subStep.x, 0.0D, subStep.z);
                nextBox = flatBox;
            } else {
                for (double stepY : DASH_STEP_UP_HEIGHTS) {
                    if (!level.noCollision(player, curBox.move(0.0D, stepY, 0.0D))) {
                        continue;
                    }
                    AABB steppedBox = curBox.move(subStep.x, stepY, subStep.z);
                    if (level.noCollision(player, steppedBox)) {
                        nextPos = curPos.add(subStep.x, stepY, subStep.z);
                        nextBox = steppedBox;
                        break;
                    }
                }
            }

            if (nextPos == null || nextBox == null) {
                blocked = true;
                break;
            }

            AABB sweptBox = curBox.minmax(nextBox).inflate(HIT_INFLATE);
            for (ServerPlayer target : level.players()) {
                if (target == player || !isAdventure(target)) {
                    continue;
                }
                if (target.getBoundingBox().intersects(sweptBox)) {
                    state.hitPlayers.add(target.getUUID());
                }
            }

            curPos = nextPos;
            curBox = nextBox;
            moved = true;
        }

        if (moved) {
            player.teleportTo(curPos.x, curPos.y, curPos.z);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            level.sendParticles(ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 0.8D, player.getZ(),
                    3, 0.15D, 0.15D, 0.15D, 0.01D);
        }

        if (blocked) {
            state.ticksLeft = 0;
        } else {
            state.ticksLeft--;
        }
    }

    private static void finishDash(ServerPlayer player, DashState state) {
        if (state.hitPlayers.size() < 2) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        // RoleSkill 会在 handler 返回后写入 60 秒冷却；这里下一 tick 再覆盖为 30 秒。
        server.execute(() -> {
            if (player.isRemoved() || !isSilentHunter(player) || !isGameRunning(player)) {
                return;
            }
            SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.get(player);
            ability.setSkillCooldown(SKILL_ID, HALF_COOLDOWN_TICKS);
            ability.setCooldown(HALF_COOLDOWN_TICKS);
            player.displayClientMessage(
                    Component.translatable("message.fengliang.silent_hunter.cd_halved"), true);
        });
    }

    // ==================== 词条 ====================

    private static void grantModifiersToHunters(ServerLevel level) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(level);
        if (modifiers == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (isSilentHunter(player)) {
                addSignatureModifiers(modifiers, player);
            }
        }
        modifiers.sync();
    }

    private static void grantSignatureModifiers(ServerPlayer player) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(player.level());
        if (modifiers == null) {
            return;
        }
        addSignatureModifiers(modifiers, player);
        modifiers.sync();
    }

    private static void addSignatureModifiers(WorldModifierComponent modifiers, ServerPlayer player) {
        modifiers.addModifier(player.getUUID(), SEModifiers.FEATHER, false);
        modifiers.addModifier(player.getUUID(), TraitorAndModifiers.SNEAKY, false);
    }

    // ==================== 死亡掉落 ====================

    /** 纯逻辑辅助：仅对 2 tick 内的重复死亡回调去重，不阻断原地复活后的再次死亡结算。 */
    public static boolean isDuplicateDeathTick(@Nullable Long lastDeathTick, long nowTick) {
        return lastDeathTick != null && Math.abs(nowTick - lastDeathTick) <= 2L;
    }

    private static void handleDeath(ServerPlayer victim) {
        UUID id = victim.getUUID();
        if (!HUNTERS.contains(id) && !isSilentHunter(victim)) {
            return;
        }
        long now = victim.level().getGameTime();
        Long lastTick = LAST_DEATH_TICK.get(id);
        if (isDuplicateDeathTick(lastTick, now)) {
            return;
        }
        LAST_DEATH_TICK.put(id, now);
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(victim.level());
        if (game == null || !game.isRunning()) {
            return;
        }

        ServerLevel level = victim.serverLevel();
        // 普通左轮由 SRE 的死亡掉落循环处理；这里把警长手枪也按原类型掉出来。
        // 所有携带的左轮/警长手枪先手动掉出并清空，避免与固定 1 把叠加时重复。
        dropCarriedRevolvers(victim, level);
        spawnDrop(level, victim, new ItemStack(TMMItems.REVOLVER));
        DASHES.remove(id);
    }

    /**
     * 兜底清理：每 5 秒检查一次静默猎手的背包，发现禁用的枪械就直接掉到脚下。
     * 主要应对 SRE 拾取判定偶尔失效、导致枪进入背包的情况。
     */
    private static void sweepHunterGuns(MinecraftServer server) {
        if (server.getTickCount() % GUN_SWEEP_INTERVAL_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isAdventure(player) || !isSilentHunter(player) || !isGameRunning(player)) {
                continue;
            }
            dropForbiddenGuns(player);
        }
    }

    private static void dropForbiddenGuns(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean changed = false;

        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isForbiddenGun(stack)) {
                ItemStack drop = stack.copy();
                inventory.setItem(i, ItemStack.EMPTY);
                spawnDrop(level, player, drop);
                changed = true;
            } else if (stripForbiddenGunsFromBundle(player, level, stack)) {
                changed = true;
            }
        }

        CraftingContainer craftSlots = player.inventoryMenu.getCraftSlots();
        for (int i = 0; i < craftSlots.getContainerSize(); i++) {
            ItemStack stack = craftSlots.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isForbiddenGun(stack)) {
                ItemStack drop = stack.copy();
                craftSlots.setItem(i, ItemStack.EMPTY);
                spawnDrop(level, player, drop);
                changed = true;
            } else if (stripForbiddenGunsFromBundle(player, level, stack)) {
                changed = true;
            }
        }

        if (player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            if (!carried.isEmpty()) {
                if (isForbiddenGun(carried)) {
                    ItemStack drop = carried.copy();
                    player.containerMenu.setCarried(ItemStack.EMPTY);
                    spawnDrop(level, player, drop);
                    changed = true;
                } else if (stripForbiddenGunsFromBundle(player, level, carried)) {
                    changed = true;
                }
            }
        }

        if (changed) {
            player.inventoryMenu.broadcastChanges();
            if (player.containerMenu != null && player.containerMenu != player.inventoryMenu) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    private static boolean stripForbiddenGunsFromBundle(
            ServerPlayer player,
            ServerLevel level,
            ItemStack container) {
        BundleContents contents = container.get(DataComponents.BUNDLE_CONTENTS);
        if (contents == null || contents.isEmpty()) {
            return false;
        }
        List<ItemStack> kept = new ArrayList<>();
        boolean removedAny = false;
        for (ItemStack inner : contents.items()) {
            if (isForbiddenGun(inner)) {
                spawnDrop(level, player, inner.copy());
                removedAny = true;
            } else {
                kept.add(inner.copy());
            }
        }
        if (removedAny) {
            container.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(kept));
        }
        return removedAny;
    }

    private static boolean isForbiddenGun(ItemStack stack) {
        return stack.is(TMMItemTags.GUNS)
                || stack.is(TMMItems.REVOLVER)
                || stack.is(TMMItems.DERRINGER)
                || stack.is(org.agmas.noellesroles.init.ModItems.SHERIFF_REVOLVER)
                || stack.is(org.agmas.noellesroles.init.ModItems.PATROLLER_REVOLVER)
                || stack.is(org.agmas.noellesroles.init.ModItems.FAKE_REVOLVER);
    }

    private static void dropCarriedRevolvers(ServerPlayer victim, ServerLevel level) {
        boolean changed = false;
        Inventory inventory = victim.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isDeathDropRevolver(stack)) {
                ItemStack drop = stack.copy();
                inventory.setItem(i, ItemStack.EMPTY);
                spawnDrop(level, victim, drop);
                changed = true;
            }
        }
        if (victim.containerMenu != null) {
            ItemStack carried = victim.containerMenu.getCarried();
            if (!carried.isEmpty() && isDeathDropRevolver(carried)) {
                ItemStack drop = carried.copy();
                victim.containerMenu.setCarried(ItemStack.EMPTY);
                spawnDrop(level, victim, drop);
                changed = true;
            }
        }
        if (changed) {
            victim.inventoryMenu.broadcastChanges();
        }
    }

    private static boolean isDeathDropRevolver(ItemStack stack) {
        return stack.is(TMMItems.REVOLVER)
                || stack.is(org.agmas.noellesroles.init.ModItems.SHERIFF_REVOLVER);
    }

    private static void spawnDrop(ServerLevel level, ServerPlayer victim, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(
                level,
                victim.getX(),
                victim.getY(),
                victim.getZ(),
                stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    // ==================== 工具方法 ====================

    private static void clearRoundState() {
        DASHES.clear();
        HUNTERS.clear();
        LAST_DEATH_TICK.clear();
    }

    private static void setInitialCoins(ServerPlayer player) {
        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.get(player);
        if (shop != null) {
            shop.setBalance(50);
        }
    }

    public static boolean isSilentHunter(Player player) {
        if (player == null) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (game == null) {
            return false;
        }
        SRERole role = game.getRole(player);
        return role != null && ID.equals(role.getIdentifier());
    }

    private static boolean isGameRunning(Player player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        return game != null && game.isRunning();
    }

    private static boolean isAdventure(ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE;
    }
}
