package com.fengliang;

import io.wifi.starrailexpress.cca.SREArmorPlayerComponent;
import io.wifi.starrailexpress.compat.CrosshairaddonsCompat;
import io.wifi.starrailexpress.content.entity.GrenadeEntity;
import io.wifi.starrailexpress.content.item.api.SREItemProperties;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMEntities;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.agmas.noellesroles.gunfx.GunTracerS2CPacket;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.init.NRSounds;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 播放期「服务端代理操作执行器」。
 *
 * <p>皮套只负责外观与轨迹，真正交互由 {@link PerformerPlaybackFakePlayer} 走原版
 * / SRE 逻辑；击杀与金币统一归属真实表演者。SRE 缺少参考源码里的
 * Wathe GunShotApi / KnifeAttackApi / BayonetStabC2SPacket，这里用等价的
 * 服务端射线 + {@code GameUtils.killPlayer} 复刻相同语义。
 *
 * <p>本次修复：刀/手榴弹的击杀改为「松手时按主手物品语义直接结算」，不再依赖
 * 代理玩家的 {@code isUsingItem()}（录制时上游武器常常不走原版 use 流程，导致
 * 回放端永远进不了刺杀分支）；同时不再让代理玩家执行真实的手榴弹使用/释放，
 * 消除「先爆炸、之后才丢出真实手雷实体」的时序错乱。
 */
public final class PerformerActionExecutor {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-performer-melee");

    /**
     * 近战射线对目标包围盒的额外膨胀（格）。
     *
     * <p>严格准星判定用的是「眼睛 → 视线射线」与目标 AABB 求交，理论上不需要侧向容差；
     * 留 0.15 只是吸收渲染/插值带来的微小角度差，同时保证「贴身站位」时射线起点落在
     * 包围盒内也能命中。这个量级远小于一个身宽（0.6 格），所以旁边的玩家不会被带进去。
     */
    private static final double TARGET_RAY_INFLATE = 0.15D;

    /**
     * 球棒「蓄力满」的判定线（攻击蓄力刻度百分比）。
     *
     * <p>上游 {@code ServerPlayerEntityMixin} 用的是 {@code getAttackStrengthScale(0.75F) >= 1.0F}，
     * 录制挥手时取到的刻度满蓄力是 100；留 10 的余量吸收包延迟与取整误差，
     * 避免「明明蓄满了却判成轻点」。
     */
    private static final int BAT_MIN_KILL_STRENGTH = 90;

    /** 真打中人的 {@code ATTACK} 记录视为满蓄力（当时确实打出去了）。 */
    private static final int ATTACK_STRENGTH_FULL = 100;

    /**
     * 未命中时的弹道兜底射程，与上游两条注入完全一致：
     * {@code GunFireTracerMixin} 用 30.0，{@code SniperFireTracerMixin} 用 200.0。
     */
    private static final double GUN_TRACER_FALLBACK_RANGE = 30.0D;
    private static final double SNIPER_TRACER_FALLBACK_RANGE = 200.0D;

    private PerformerActionExecutor() {
    }

    /**
     * 执行一条录制动作。
     *
     * @param alreadyKilledThisTick 本 tick 是否已经结算过一次击杀（同一 tick 多动作去重）。
     * @param attackActionThisTick  本 tick 附近是否存在一条 {@code ATTACK}。
     *                              <b>仅作参考，不再阻断结算</b>：旧版用它让「挥手」跳过结算、
     *                              把击杀完全交给 {@code ATTACK}，一旦那条 ATTACK 因帧对齐
     *                              或录制缺失没有执行，整下挥击就彻底白发。
     * @return 本次动作是否属于一次「击杀语义」（用于同一 tick 去重）。
     */
    public static boolean performAction(@NotNull ServerPlayer owner,
            @NotNull PerformerPlaybackFakePlayer proxy, @NotNull PuppeteerBodyEntity puppet,
            @NotNull PerformerRecordedAction action, @NotNull String disguiseName,
            boolean alreadyKilledThisTick, boolean attackActionThisTick) {
        boolean killed = false;
        switch (action.type) {
            // 真打中人的录像：按「蓄力视为满」结算，因为当时确实打出去了。
            case ATTACK -> killed = performMelee(owner, proxy, puppet, alreadyKilledThisTick, ATTACK_STRENGTH_FULL);
            case USE_MAIN_HAND -> performUse(proxy, InteractionHand.MAIN_HAND, action.createRecordedBlockHitResult());
            case USE_OFF_HAND -> performUse(proxy, InteractionHand.OFF_HAND, action.createRecordedBlockHitResult());
            case RELEASE_USE_ITEM -> performRelease(proxy);
            /*
             * 挥手（左键）。这一条同时承担「打中人」和「挥空」两种情况：
             * 打中人时客户端还会发攻击包、同一 tick 会有 ATTACK；挥空时客户端只发挥手包，
             * 服务端从未调用 Player.attack，录像里<b>只有</b>这一条。
             *
             * 所以「挥手」一律尝试结算，不再因为「本 tick 有 ATTACK」就跳过 ——
             * 旧版会跳过，一旦那条 ATTACK 因为帧对齐/录制丢失没被执行，这一下就彻底白发。
             * 两条都结算不会双杀：同 tick 第二次会被 alreadyKilledThisTick 拦住。
             */
            case SWING_MAIN_HAND -> killed = performMelee(owner, proxy, puppet, alreadyKilledThisTick,
                    action.intValue);
            case SWING_OFF_HAND -> proxy.swing(InteractionHand.OFF_HAND, true);
            case SELECT_SLOT -> proxy.getInventory().selected = Math.max(0, Math.min(action.intValue, 8));
            case GUN_SHOOT -> performGunShoot(owner, proxy, puppet, alreadyKilledThisTick);
            case KNIFE_STAB -> performStab(owner, proxy, GameConstants.DeathReasons.KNIFE, alreadyKilledThisTick);
            case BAYONET_STAB -> performStab(owner, proxy, GameConstants.DeathReasons.KNIFE, alreadyKilledThisTick);
            case BAYONET_KNOCKBACK -> performKnockback(proxy);
            case SNIPER_SHOOT -> performSniperShoot(owner, proxy, puppet, action, alreadyKilledThisTick);
            // 手榴弹：调用上游 onUseTick，生成真实 GrenadeEntity，抛射角度/速度/爆炸全走上游公式。
            case GRENADE_THROW -> performGrenadeThrow(proxy, action);
            // 霰弹枪：调用上游 onUseTick，35° 扇面 + 蓄力射程 + 火光音效全部原样复刻。
            case SHOTGUN_FIRE -> performShotgunFire(proxy, action);
            case POISON -> performUse(proxy, action.hand == null ? InteractionHand.MAIN_HAND : action.hand, null);
            case DOOR_LOCK -> performUse(proxy, action.hand == null ? InteractionHand.MAIN_HAND : action.hand,
                    action.createRecordedBlockHitResult());
            // §8.5.2 纯视觉吃喝：绝不调用代理的真实使用，避免厨师/酒保/过敏等下游效果被触发。
            // 可见皮套的咀嚼动画由 ActivePlayback.applyFrame 的 LivingEntity.setEating 复刻。
            case VISUAL_CONSUME_MAIN_HAND, VISUAL_CONSUME_OFF_HAND -> {
            }
        }
        return killed || isKillAction(action.type);
    }

    private static boolean isKillAction(PerformerRecordedAction.Type type) {
        return type == PerformerRecordedAction.Type.GUN_SHOOT
                || type == PerformerRecordedAction.Type.KNIFE_STAB
                || type == PerformerRecordedAction.Type.BAYONET_STAB
                || type == PerformerRecordedAction.Type.SNIPER_SHOOT
                || type == PerformerRecordedAction.Type.SHOTGUN_FIRE
                || type == PerformerRecordedAction.Type.ATTACK
                || type == PerformerRecordedAction.Type.RELEASE_USE_ITEM;
    }

    /**
     * 左键近战结算：按主手物品分流，与确认过的口径一致。
     *
     * <ul>
     *   <li><b>球棒</b>：只有<b>蓄力满</b>的一下才击杀（{@code ITEM_BAT_HIT} 音效）；轻点只挥手。
     *       蓄力值来自录制挥手时记下的刻度（{@code swingHand(..., strengthPercent)}）；
     *       真打中人的 {@code ATTACK} 记录一律按满蓄力处理。球棒识别同时接受
     *       {@code TMMItems.BAT} 与任何实现 {@code HeldLikeBat} 的物品（见 {@link #isBat}）。</li>
     *   <li><b>刀</b>：任何左键都算一次，但<b>只推开、不造成伤害、不击杀</b>。</li>
     *   <li><b>空手与其它物品</b>：只挥手，不做任何结算。</li>
     * </ul>
     *
     * <p><b>命中目标</b>：由 {@link #findTarget} 按「眼睛 → 视线射线」严格求交，
     * 只作用于准星真正穿过的人，旁边的玩家不会被连带推开。
     *
     * <p>每条分支都会输出一行 {@code [performer-melee]} 日志到服务端日志文件，
     * 用于在实机里定位「为什么这一下没生效」（物品识别 / 蓄力阈值 / 是否找到目标）。
     *
     * <p><b>为什么不能交回原版 {@code attack}</b>：回放代理是 FakePlayer，上游
     * {@code PlayerEntityMixin} 用 {@code @WrapMethod} 给「左键」加了一道闸 ——
     * 手持物品既不是刀也不是 {@code LeftClickHurtable}、目标又不可出拳时整段攻击被吞；
     * 球棒那条分支还要求 {@code getAttackStrengthScale(0.75F) >= 1}，而代理的蓄力刻度恒为 0。
     * 两条路都不可靠，所以这里显式结算。
     *
     * @param strengthPercent 这一下的攻击蓄力刻度（0~100）
     * @return 是否发生了一次击杀
     */
    private static boolean performMelee(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            PuppeteerBodyEntity puppet, boolean alreadyKilledThisTick, int strengthPercent) {
        proxy.swing(InteractionHand.MAIN_HAND, true);
        ItemStack held = proxy.getMainHandItem();
        if (held.isEmpty()) {
            // 代理背包是每帧整体覆盖的，个别帧（帧与动作错位）可能还没对齐；
            // 皮套的手持物同期已经同步过，退回它读取，避免「手上明明是球棒却判成空手」。
            held = puppet.getMainHandItem();
        }
        boolean bat = isBat(held);
        if (!bat && !held.is(TMMItems.KNIFE)) {
            // 空手 / 杂物：只挥手。
            LOGGER.info("[performer-melee] skip held={} strength={} reason=not-melee-item",
                    describe(held), strengthPercent);
            return false;
        }
        Player target = findMeleeTarget(proxy, PerformerConstants.MELEE_TARGET_RANGE);
        if (bat) {
            /*
             * 上游 io.wifi.starrailexpress.mixin.entity.player.ServerPlayerEntityMixin 的球棒分支是：
             *   副手不是球棒 && 主手是球棒 && getAttackStrengthScale(0.75F) >= 1
             *     -> GameUtils.killPlayer(target, true, self, DeathReasons.BAT)   // 非 force
             *     -> CrosshairaddonsCompat.onAttack(target)
             *     -> level.playSound(null, self.blockPosition(), ITEM_BAT_HIT, PLAYERS, 3.0, 1.0)
             * 这里逐条复刻，只把「代理的蓄力刻度」换成录制时记下的真实刻度
             * （代理是 FakePlayer，刻度恒为 0，上游条件在回放里永远不成立）。
             */
            boolean offHandBat = isBat(proxy.getOffhandItem());
            // 录制端偶尔取不到刻度（<=0）时按「蓄力满」处理：用户的实际操作就是蓄满再挥，
            // 不该因为一次取值为空让整段录像永远打不死人。
            boolean fullCharge = strengthPercent >= BAT_MIN_KILL_STRENGTH || strengthPercent <= 0;
            if (!fullCharge || alreadyKilledThisTick || offHandBat) {
                LOGGER.info("[performer-melee] bat-no-kill held={} off={} strength={} min={} alreadyKilled={}",
                        describe(held), describe(proxy.getOffhandItem()), strengthPercent,
                        BAT_MIN_KILL_STRENGTH, alreadyKilledThisTick);
                return false;
            }
            if (target == null) {
                LOGGER.info("[performer-melee] bat-no-target held={} strength={} eye={},{},{} yaw={}",
                        describe(held), strengthPercent,
                        fmt(proxy.getX()), fmt(proxy.getY()), fmt(proxy.getZ()), fmt(proxy.getYRot()));
                return false;
            }
            applyBatHit(owner, proxy, target, strengthPercent);
            return true;
        }
        if (target == null) {
            LOGGER.info("[performer-melee] knife-no-target held={} eye={},{},{} yaw={}",
                    describe(held), fmt(proxy.getX()), fmt(proxy.getY()), fmt(proxy.getZ()), fmt(proxy.getYRot()));
            return false;
        }
        // 刀：只推不杀。走上游击退公式（0.4 水平 + 上抛）；hasImpulse 让 ServerEntity
        // 本 tick 就把 ClientboundSetEntityMotionPacket 广播出去，客户端才看得到位移。
        float yawRad = proxy.getYRot() * ((float) Math.PI / 180.0F);
        target.knockback(0.4D, Mth.sin(yawRad), -Mth.cos(yawRad));
        target.hasImpulse = true;
        proxy.level().playSound(null, target.getX(), target.getEyeY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS,
                1.0F, 0.8F + proxy.getRandom().nextFloat() * 0.4F);
        LOGGER.info("[performer-melee] knife-push target={}", target.getGameProfile().getName());
        return false;
    }

    /**
     * 球棒命中：复刻上游 {@code ServerPlayerEntityMixin} 球棒分支的三步。
     *
     * <ol>
     *   <li>{@code GameUtils.killPlayer(target, true, killer, BAT)} —— SRE 自己的击杀入口，
     *       尸体生成、击杀统计、播报、护甲判定全在它里面；</li>
     *   <li>{@code CrosshairaddonsCompat.onAttack(target)} —— 上游同样会调；</li>
     *   <li>命中音效，位置用攻击者的 {@code blockPosition()}，与上游一致。</li>
     * </ol>
     *
     * <p>只有第一步被闸门拦下（角色免死 / {@code AllowPlayerDeath} 事件取消）时，
     * 才补 {@code forceKillPlayer}。若这一次本来就是「破甲」（护甲由有变无），
     * 则按上游语义保持破甲、不强制击杀。
     */
    private static void applyBatHit(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            Player target, int strengthPercent) {
        int armorBefore = armorOf(target);
        GameUtils.killPlayer(target, true, owner, GameConstants.DeathReasons.BAT);
        CrosshairaddonsCompat.onAttack(target);
        if (target.isAlive() && !target.isDeadOrDying()) {
            int armorAfter = armorOf(target);
            if (armorBefore > 0 && armorAfter == 0) {
                // 上游这一下是「破甲」而不是击杀，保持原样，不强制。
                LOGGER.info("[performer-melee] bat-armor-broken target={}",
                        target.getGameProfile().getName());
            } else {
                // 被角色免死 / AllowPlayerDeath 取消：回放要复刻录像里已经发生过的这一棒，
                // 用 force=true 跳过这些闸门（仍然是 SRE 的 killPlayer，尸体与统计照常）。
                GameUtils.forceKillPlayer(target, true, owner, GameConstants.DeathReasons.BAT);
                if (target.isAlive() && !target.isDeadOrDying()) {
                    // 最后兜底：这一局该目标没有角色时 killPlayer 会在 getRole==null 处直接返回，
                    // 此时只能补一次致命伤害，避免出现「有音效、人没死」。
                    target.hurt(target.damageSources().playerAttack(owner), Float.MAX_VALUE);
                }
                LOGGER.warn("[performer-melee] bat-force target={} strength={} deadAfter={}",
                        target.getGameProfile().getName(), strengthPercent, !target.isAlive());
            }
        }
        proxy.level().playSound(null, proxy.blockPosition(), TMMSounds.ITEM_BAT_HIT,
                SoundSource.PLAYERS, 3.0F, 1.0F);
        LOGGER.info("[performer-melee] bat-hit target={} strength={} dead={}",
                target.getGameProfile().getName(), strengthPercent, !target.isAlive());
    }

    private static int armorOf(@NotNull Player player) {
        SREArmorPlayerComponent armor = SREArmorPlayerComponent.KEY.get(player);
        return armor == null ? 0 : armor.getArmor();
    }

    /**
     * 是不是「球棒」类武器。
     *
     * <p>除了直接比对 {@code TMMItems.BAT}，还接受任何实现上游
     * {@code SREItemProperties.HeldLikeBat} 的物品 —— 上游球棒本身就是这个接口的实现，
     * 而整合包里可能存在换皮 / 子类球棒，只按单一 Item 引用比对会漏判。
     */
    private static boolean isBat(@NotNull ItemStack stack) {
        return !stack.isEmpty()
                && (stack.is(TMMItems.BAT)
                        || stack.getItem() instanceof SREItemProperties.HeldLikeBat);
    }

    private static @NotNull String describe(@NotNull ItemStack stack) {
        return stack.isEmpty() ? "empty"
                : String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static @NotNull String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static void performUse(PerformerPlaybackFakePlayer proxy, InteractionHand hand,
            @Nullable BlockHitResult recordedHit) {
        ItemStack held = proxy.getItemInHand(hand);
        // 刀 / 手榴弹的「按下」只回放举械动作。绝不能让代理玩家真的 startUsingItem /
        // releaseUsingItem，否则上游会生成一颗延时爆炸的真实手雷实体，出现先爆炸再丢出。
        if (held.is(TMMItems.KNIFE) || held.is(TMMItems.GRENADE)) {
            proxy.swing(hand, true);
            return;
        }
        if (recordedHit != null) {
            InteractionResult result = proxy.gameMode.useItemOn(proxy, proxy.level(), held, hand, recordedHit);
            if (result == null || !result.consumesAction()) {
                replayBlockInteraction(proxy, hand, held, recordedHit);
            }
            proxy.swing(hand, true);
            return;
        }
        if (!held.isEmpty()) {
            proxy.gameMode.useItem(proxy, proxy.level(), held, hand);
        }
        proxy.swing(hand, true);
    }

    /**
     * 方块交互兜底：{@code ServerPlayerGameMode.useItemOn} 对「不在世界里的代理玩家」
     * 有一连串前置校验（交互距离确认、模式判定、连接回包），任一环节不满足就返回
     * {@code PASS} —— 表现就是「门不开、撬棍不开锁、一声不响」。
     *
     * <p>所以这里再直接复刻一次原版交互：
     * <ul>
     *   <li><b>空手</b>：调 {@code BlockState.useWithoutItem}，门 / 活板门 / 栅栏门 /
     *       按钮 / 拉杆全部覆盖，双格同步与开关音效都由方块自己处理；</li>
     *   <li><b>手持物品</b>：调 {@code ItemStack.useOn}，撬棍的撬动、开锁器的开锁、
     *       它们自带的音效与前置校验全部原样。</li>
     * </ul>
     *
     * <p>只在「第一次真的没生效」时才走这条路，因此不会重复开门 / 重复撬动。
     */
    private static void replayBlockInteraction(PerformerPlaybackFakePlayer proxy, InteractionHand hand,
            ItemStack held, BlockHitResult hit) {
        if (held.isEmpty()) {
            proxy.level().getBlockState(hit.getBlockPos()).useWithoutItem(proxy.level(), proxy, hit);
            return;
        }
        held.useOn(new UseOnContext(proxy, hand, hit));
    }

    /**
     * 通用松手：刀与手雷已经在录制层被翻译成 {@code KNIFE_STAB} / {@code GRENADE_THROW}，
     * 走各自的语义分支，这里只兜底「确实进入过原版使用状态」的物品。
     */
    private static void performRelease(PerformerPlaybackFakePlayer proxy) {
        if (proxy.isUsingItem()) {
            proxy.releaseUsingItem();
        }
    }

    private static void performGunShoot(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            PuppeteerBodyEntity puppet, boolean alreadyKilledThisTick) {
        ItemStack held = proxy.getMainHandItem();
        if (held.isEmpty() || !held.is(TMMItemTags.GUNS)) {
            return;
        }
        if (proxy.getCooldowns().isOnCooldown(held.getItem())) {
            return;
        }
        int range = held.is(TMMItems.DERRINGER)
                ? (int) PerformerConstants.DERRINGER_TARGET_RANGE
                : (int) PerformerConstants.GUN_TARGET_RANGE;
        Player target = alreadyKilledThisTick ? null : findTarget(proxy, range);
        broadcastGunTracer(owner, puppet, proxy, target, GUN_TRACER_FALLBACK_RANGE);
        if (target != null) {
            GameUtils.killPlayer(target, true, owner, GameConstants.DeathReasons.GUN_SHOT);
        }
        // 枪口焰 + 枪声
        if (proxy.level() instanceof ServerLevel server) {
            Vec3 muzzle = proxy.getEyePosition().add(proxy.getLookAngle().normalize().scale(0.6D));
            server.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z,
                    2, 0.0D, 0.0D, 0.0D, 0.02D);
        }
        // 上游 GunShootPayload 的接收器是「先一声击锤咔哒（0.5F）、再一声枪响（5.0F）」，
        // 之前只补了枪响，所以开火听起来比真人少了前半截。
        proxy.level().playSound(null, proxy.getX(), proxy.getEyeY(), proxy.getZ(),
                TMMSounds.ITEM_REVOLVER_CLICK, SoundSource.PLAYERS,
                0.5F, 1.0F + proxy.getRandom().nextFloat() * 0.1F);
        proxy.level().playSound(null, proxy.getX(), proxy.getEyeY(), proxy.getZ(),
                TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F, 1.0F);
        int cooldown = GameConstants.ITEM_COOLDOWNS.getOrDefault(held.getItem(), 0);
        if (cooldown > 0) {
            proxy.getCooldowns().addCooldown(held.getItem(), cooldown);
        }
    }

    /**
     * 让皮套的枪走<b>上游真正的枪械弹道</b>，而不是自己撒粒子。
     *
     * <p>上游的弹道不是抛射物：{@code GunFireTracerMixin} / {@code SniperFireTracerMixin}
     * 在 {@code GunShootPayload} / {@code SniperShootPayload} 的接收器 HEAD 上调用
     * {@code GunTracers.broadcast(shooter, target, 兜底射程)}，服务端组一个
     * {@link GunTracerS2CPacket}(shooterId, toX, toY, toZ) 只发给「追踪该实体的玩家」，
     * 客户端 {@code GunTracerRenderer.onPacket} 用 {@code level.getEntity(shooterId)}
     * 取眼睛位置当起点画粗线，存活 8 tick 淡出。
     *
     * <p><b>为什么不能直接调 {@code GunTracers.broadcast}</b>：它第一个参数是
     * {@code ServerPlayer}，而回放用的 {@code proxy} 是个没有入世界的 {@code FakePlayer}。
     * 客户端按 {@code shooterId} 找不到实体就直接 {@code return}，弹道一条都画不出来。
     * 所以 shooterId 必须填<b>可见皮套实体</b>的 id（它真的在客户端世界里）。
     *
     * <p>落点与上游完全一致：有目标就取目标包围盒中心，没有就沿视线走兜底射程
     * （左轮 30 格、狙击 200 格）。
     */
    private static void broadcastGunTracer(@NotNull ServerPlayer owner, @NotNull PuppeteerBodyEntity puppet,
            @NotNull PerformerPlaybackFakePlayer proxy, @Nullable Player target, double fallbackRange) {
        if (!gunTracersEnabled()) {
            return;
        }
        if (!(puppet.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 to = target != null
                ? target.getBoundingBox().getCenter()
                : proxy.getEyePosition().add(proxy.getViewVector(1.0F).normalize().scale(fallbackRange));
        GunTracerS2CPacket packet = new GunTracerS2CPacket(puppet.getId(), to.x, to.y, to.z);
        Collection<ServerPlayer> viewers = PlayerLookup.tracking(puppet);
        for (ServerPlayer viewer : viewers) {
            ServerPlayNetworking.send(viewer, packet);
        }
        // 上游 GunTracers 会对射击者本人额外发一份；皮套的「射击者」是表演者本人。
        // 表演者通常已经在 tracking 集合里，这里只在不在时补发，避免同一发画出两条线。
        if (!viewers.contains(owner)) {
            ServerPlayNetworking.send(owner, packet);
        }
    }

    /**
     * 读上游的「枪械弹道」总开关 {@code NoellesRolesConfig.gunTracerEffect}。
     *
     * <p>为什么要反射：那个配置类 implements {@code me.shedaniel.autoconfig.ConfigData}，
     * 而 Cloth Config 不在本模组的编译类路径上（上游 jar 内自带实现，编译期不可见），
     * 直接 import 会编译失败。反射失败时按「开」处理，与上游默认值一致。
     */
    private static boolean gunTracersEnabled() {
        try {
            Class<?> configClass = Class.forName("org.agmas.noellesroles.config.NoellesRolesConfig");
            Object config = configClass.getMethod("instance").invoke(null);
            if (config == null) {
                return true;
            }
            return configClass.getField("gunTracerEffect").getBoolean(config);
        } catch (Throwable ignored) {
            return true;
        }
    }

    /**
     * 手榴弹：直接调上游 {@code GrenadeItem.releaseUsing}，让上游自己生成真实 {@code GrenadeEntity}。
     *
     * <p>上游公式：{@code power = 0.4 + 0.75 × (charge / 20)}，再由
     * {@code shootFromRotation(thrower, yaw, pitch, 0, power, 1)} 抛出，落点爆炸由实体自身结算。
     * 因此录制时的蓄力时长、视线角度、初速与抛物线都能 1:1 还原。
     *
     * <p><b>为什么这里要「兜底」而不是单纯转发</b>：上游 {@code releaseUsing} 一进门就检查
     * {@code isAnyGrenadeOnCooldown(player)}，命中即 {@code return} —— 既不生成实体也不播投掷声。
     * 回放里连续两 tick 投两颗时第二颗会被自己的冷却吞掉；而只要代理主手物品对不上
     * （录制帧与代理背包出现一帧错位），整个方法在第一行 {@code held.is(GRENADE)} 就返回，
     * 表现为「手雷凭空消失、连引爆声都没有」。因此这里做三件事：
     * <ol>
     *   <li>主手不是手雷时用注册表里的手雷临时栈兜底，保证后续逻辑一定进得去；</li>
     *   <li>清掉代理身上的三种手雷冷却，避免被自己上一颗的冷却挡掉；</li>
     *   <li>调用后数一次附近的手雷实体，没多出来说明上游确实没生成 —— 那就按上游公式
     *       手动生成一颗并补上投掷声，保证「有手雷、有声音」。</li>
     * </ol>
     *
     * <p>抛射位置与朝向取自代理玩家（每 tick 已被摆到录制轨迹上），所以角度天然等于录制时刻的视线。
     */
    private static void performGrenadeThrow(PerformerPlaybackFakePlayer proxy,
            PerformerRecordedAction action) {
        ItemStack held = proxy.getMainHandItem();
        if (!held.is(TMMItems.GRENADE)) {
            held = new ItemStack(TMMItems.GRENADE);
        }
        // 上游 releaseUsing 的第一道闸就是手雷冷却，回放里必须清掉。
        proxy.getCooldowns().removeCooldown(TMMItems.GRENADE);
        proxy.getCooldowns().removeCooldown(TMMItems.STICKY_GRENADE);
        proxy.getCooldowns().removeCooldown(TMMItems.TIMED_GRENADE);

        int maxUse = held.getUseDuration(proxy);
        int charge = Math.max(0, Math.min(20, action.chargeTicks));
        int before = countNearbyGrenades(proxy);
        // 上游把「已使用 tick」夹到 0..20，这里等价地还原 remainingUseDuration。
        held.getItem().releaseUsing(held, proxy.level(), proxy, maxUse - charge);
        if (countNearbyGrenades(proxy) <= before) {
            // 上游被门槛挡下（冷却 / 物品判定），按同一公式手动生成一颗，保证观感完整。
            fengliang$spawnFallbackGrenade(proxy, charge);
        }
        /*
         * 投掷声必须由我们补：反编译 GrenadeItem 可见它<b>没有任何 playSound 调用</b>，
         * 真人听到的那声「嗖」是客户端在本地播的。服务端回放时不存在这个客户端路径，
         * 所以无论上游有没有真的生成实体，这里都要补一次。
         */
        proxy.level().playSound(null, proxy.getX(), proxy.getY(), proxy.getZ(),
                TMMSounds.ITEM_GRENADE_THROW, SoundSource.NEUTRAL,
                0.5F, 1.0F + (proxy.getRandom().nextFloat() - 0.5F) * 0.1F);
    }

    /** 数一数代理周围 8 格内已有的手雷实体，用来判断上游这次调用到底有没有生成。 */
    private static int countNearbyGrenades(@NotNull PerformerPlaybackFakePlayer proxy) {
        return proxy.level().getEntitiesOfClass(GrenadeEntity.class,
                proxy.getBoundingBox().inflate(8.0D)).size();
    }

    /** 按上游 {@code GrenadeItem.releaseUsing} 的公式手动生成一颗手雷（兜底路径）。 */
    private static void fengliang$spawnFallbackGrenade(@NotNull PerformerPlaybackFakePlayer proxy, int charge) {
        if (!(proxy.level() instanceof ServerLevel level)) {
            return;
        }
        GrenadeEntity grenade = new GrenadeEntity(TMMEntities.GRENADE, level);
        grenade.setItem(new ItemStack(TMMItems.GRENADE));
        grenade.setPos(proxy.getX(), proxy.getEyeY() - 0.1D, proxy.getZ());
        float power = 0.4F + 0.75F * charge / 20.0F;
        grenade.shootFromRotation(proxy, proxy.getXRot(), proxy.getYRot(), 0.0F, power, 1.0F);
        level.addFreshEntity(grenade);
    }

    /**
     * 霰弹枪：直接调上游 {@code ShortShotgunItem.releaseUsing}。
     *
     * <p>上游门槛是「已使用 ≥ 4 tick」（{@code remainingUseDuration <= 72000 - 4}），
     * 之后按 35° 扇面、射程随蓄力增长结算击杀，并自带火光粒子与枪声。
     *
     * <p><b>兜底</b>：与手雷同理，主手不是霰弹枪时用临时栈代替。上游的 {@code getUseDuration}
     * 是 72000（不是小数值），所以只要传入的 {@code usedTicks} ≥ 4，门槛一定会放行，
     * 枪声与扇面结算都由上游自己完成，这里不再重复播声，避免同一 tick 叠出两声枪响。
     */
    private static void performShotgunFire(PerformerPlaybackFakePlayer proxy,
            PerformerRecordedAction action) {
        ItemStack held = proxy.getMainHandItem();
        if (!held.is(ModItems.SHORT_SHOTGUN)) {
            held = new ItemStack(ModItems.SHORT_SHOTGUN);
        }
        int maxUse = held.getUseDuration(proxy);
        int used = Math.max(4, action.chargeTicks);
        boolean willFire = !proxy.isSpectator() && proxy.isAlive() && used >= 4;
        held.getItem().releaseUsing(held, proxy.level(), proxy, maxUse - used);
        if (!willFire) {
            // 上游在这种情况下会直接 return（一声不响），这里补一声，至少观感完整。
            proxy.level().playSound(null, proxy.blockPosition(), NRSounds.SHOTGUN_FIRE,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private static void performStab(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            ResourceLocation deathReason, boolean alreadyKilledThisTick) {
        if (alreadyKilledThisTick) {
            return;
        }
        Player target = findMeleeTarget(proxy, PerformerConstants.MELEE_TARGET_RANGE);
        if (target == null) {
            return;
        }
        GameUtils.killPlayer(target, true, owner, deathReason);
        proxy.level().playSound(null, target.getX(), target.getEyeY(), target.getZ(),
                TMMSounds.ITEM_KNIFE_STAB, SoundSource.PLAYERS, 1.0F, 1.0F);
        proxy.swing(InteractionHand.MAIN_HAND, true);
    }

    private static void performKnockback(PerformerPlaybackFakePlayer proxy) {
        Player target = findMeleeTarget(proxy, PerformerConstants.MELEE_TARGET_RANGE);
        if (target != null) {
            Vec3 look = proxy.getLookAngle().normalize().scale(0.9D);
            target.push(look.x, 0.35D, look.z);
        }
        proxy.swing(InteractionHand.MAIN_HAND, true);
    }

    private static void performSniperShoot(ServerPlayer owner, PerformerPlaybackFakePlayer proxy,
            PuppeteerBodyEntity puppet, PerformerRecordedAction action, boolean alreadyKilledThisTick) {
        if (!proxy.getMainHandItem().is(TMMItems.SNIPER_RIFLE) || alreadyKilledThisTick) {
            return;
        }
        Player target = findTarget(proxy, 40.0F);
        broadcastGunTracer(owner, puppet, proxy, target, SNIPER_TRACER_FALLBACK_RANGE);
        if (target != null) {
            GameUtils.killPlayer(target, true, owner, GameConstants.DeathReasons.SNIPER_RIFLE);
        }
        proxy.level().playSound(null, proxy.getX(), proxy.getEyeY(), proxy.getZ(),
                TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F, 1.0F);
    }

    /**
     * 近战专用：找出「准星真正指向」的玩家。从代理眼睛沿视线做一条长度为 {@code range} 的射线，
     * 与每个候选玩家的包围盒求交，取最近的一个。
     *
     * <p>旧实现是「沿视线投影 + 侧向 2 格容差 + 取最近」，判定区域横向宽达两个身位，
     * 站在准星旁边的人也会被一起推走 —— 这就是「刀推到了没指的人」。现在改成真正的射线求交：
     * 只有视线穿过身体才算命中，指哪推哪。
     *
     * <p>包围盒额外膨胀 {@link #TARGET_RAY_INFLATE} 格（0.15），用来吸收渲染插值造成的
     * 微小角度差，并保证贴身时射线起点落在盒内也能命中；这个量级不影响「旁边的人不应被命中」。
     *
     * <p>枪械 / 狙击仍走 {@link #findTarget}（投影 + 侧向容差），不受本次改动影响。
     */
    private static @Nullable Player findMeleeTarget(@NotNull PerformerPlaybackFakePlayer proxy, double range) {
        Vec3 eye = proxy.getEyePosition();
        Vec3 look = proxy.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB search = new AABB(eye, end).inflate(1.0D);
        List<Player> candidates = proxy.level().getEntitiesOfClass(Player.class, search);
        Player best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Player player : candidates) {
            if (player == proxy || player.getUUID().equals(proxy.getMagicianOwnerUuid())) {
                continue;
            }
            if (!GameUtils.isPlayerAliveAndSurvival(player)) {
                continue;
            }
            Optional<Vec3> hit = player.getBoundingBox().inflate(TARGET_RAY_INFLATE).clip(eye, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distSq = hit.get().distanceToSqr(eye);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = player;
            }
        }
        return best;
    }

    /**
     * 枪械 / 狙击用的宽松判定：沿视线投影，允许 2 格侧向容差，取最近者。
     *
     * <p>与 {@link #findMeleeTarget} 分开，是为了让「刀只推准星指向的人」这次改动
     * 不波及已经跑通的枪击 / 狙击命中率。
     */
    private static @Nullable Player findTarget(@NotNull PerformerPlaybackFakePlayer proxy, double range) {
        Vec3 eye = proxy.getEyePosition();
        Vec3 look = proxy.getLookAngle().normalize();
        AABB box = new AABB(eye, eye).inflate(range + 1.0D);
        List<Player> candidates = proxy.level().getEntitiesOfClass(Player.class, box);
        Player best = null;
        double bestAlong = Double.MAX_VALUE;
        for (Player player : candidates) {
            if (player == proxy || player.getUUID().equals(proxy.getMagicianOwnerUuid())) {
                continue;
            }
            if (!GameUtils.isPlayerAliveAndSurvival(player)) {
                continue;
            }
            Vec3 to = player.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(look);
            if (along < 0.0D || along > range) {
                continue;
            }
            double sideways = to.subtract(look.scale(along)).lengthSqr();
            if (sideways > 4.0D) {
                continue;
            }
            if (along < bestAlong) {
                bestAlong = along;
                best = player;
            }
        }
        return best;
    }
}
