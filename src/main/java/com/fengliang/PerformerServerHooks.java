package com.fengliang;

import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.agmas.noellesroles.init.ModItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** 录制期动作收口 + 皮套被击中的强制结束判定。 */
public final class PerformerServerHooks {

    /**
     * 刀真正能下刀所需的最短使用 tick（上游 {@code KnifeItem.onUseTick} 的门槛：
     * 两维相机效果下 4 tick，否则 8 tick；这里取最宽松的一档，保证「举过刀」都被记下）。
     */
    public static final int KNIFE_MIN_CHARGE_TICKS = 4;

    private PerformerServerHooks() {
    }

    public static @Nullable PerformerPlayerComponent getRecordingComponent(@Nullable ServerPlayer player) {
        if (player == null || !PerformerProvider.isActive(player)) {
            return null;
        }
        PerformerPlayerComponent component = FengLiangComponents.PERFORMER.getNullable(player);
        return component != null && component.isRecording() ? component : null;
    }

    public static void recordAttack(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordAttack();
        }
    }

    /**
     * 录制「球棒左键击杀」——从 {@code GameUtils.killPlayer} 侧补记。
     *
     * <p><b>为什么需要这条独立路径</b>：上游 {@code PlayerEntityMixin} 用
     * {@code @WrapMethod("attack")} 把整个 {@code Player.attack} 包了起来，
     * 而 {@code ServerPlayerEntityMixin} 在包裹层里对「主手球棒 + 蓄力满 + 目标玩家」
     * 直接 {@code killPlayer(..., BAT)} 然后 <b>不再调用原方法</b>
     * （真人听到的球棒命中音也是那一层播的）。原方法体不执行，
     * {@link #recordAttack} 挂在 {@code Player.attack} HEAD 就永远等不到这次攻击，
     * 录像里只剩下挥手 {@code SWING_MAIN_HAND}，回放就不会有人死。
     *
     * <p>因此改成在击杀结算处兜底：只要「击杀者正在录制 + 死因是 BAT + 他主手确实拿着球棒」
     * 就补记一条 ATTACK。{@link PerformerPlayerComponent#recordAttackOnce()} 保证
     * 同 tick 不会记两条。
     *
     * <p>只认 {@code DeathReasons.BAT}：枪 / 刀 / 霰弹枪的击杀各有专属动作
     * （{@code GUN_SHOOT} / {@code KNIFE_STAB} / {@code SHOTGUN_FIRE}），
     * 在这里一并记 ATTACK 会让回放同一次击杀结算两遍。
     */
    public static void recordBatKill(@Nullable net.minecraft.world.entity.player.Player killer,
            @Nullable net.minecraft.resources.ResourceLocation deathReason) {
        if (!(killer instanceof ServerPlayer player) || deathReason == null) {
            return;
        }
        if (!io.wifi.starrailexpress.game.GameConstants.DeathReasons.BAT.equals(deathReason)) {
            return;
        }
        if (!player.getMainHandItem().is(TMMItems.BAT)) {
            return;
        }
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordAttackOnce();
        }
    }

    public static void recordUse(@Nullable ServerPlayer player, @NotNull InteractionHand hand) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || shouldSkipGenericUse(player.getItemInHand(hand))) {
            return;
        }
        ItemStack held = player.getItemInHand(hand);
        // §8.5.2 纯视觉吃喝：食物 / 饮品的右键只记录「视觉食用」，回放端绝不真正完成食用，
        // 避免厨师、酒保、过敏等只面向真实玩家的完成使用逻辑被代理触发。
        UseAnim anim = held.getUseAnimation();
        if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
            c.recordAction(PerformerRecordedAction.visualConsume(c.getRecordedTick(), hand));
            return;
        }
        // 刀 / 手榴弹 / 霰弹枪是「长按右键蓄力，松手才生效」。按下这一刻真人不挥手，
        // 只是把手臂抬成使用姿态，所以这里只记蓄力起点，不再补 SWING。
        if (held.is(TMMItems.KNIFE) || held.is(TMMItems.GRENADE) || held.is(ModItems.SHORT_SHOTGUN)) {
            c.beginCharge();
            return;
        }
        PerformerRecordedAction.Type special = classifySpecial(held);
        if (special == PerformerRecordedAction.Type.POISON) {
            c.recordAction(PerformerRecordedAction.poison(c.getRecordedTick(), hand));
        } else {
            c.recordUse(hand);
        }
    }

    public static void recordUseBlock(@Nullable ServerPlayer player, @NotNull InteractionHand hand,
            @NotNull BlockHitResult hit) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null) {
            return;
        }
        // §8.5.3：移除「持枪/刺刀/狙击枪时丢弃方块交互」。拿武器开小门、列车门、灯时，
        // 不再丢掉方块交互与挥手；仅 DOOR_LOCK 类（锁具）走专门的录制语义。
        if (classifySpecial(player.getItemInHand(hand)) == PerformerRecordedAction.Type.DOOR_LOCK) {
            c.recordAction(PerformerRecordedAction.doorLock(c.getRecordedTick(), hand, hit));
        } else {
            c.recordUseBlock(hand, hit);
        }
    }

    /** 强行补齐项：按物品描述 ID 关键字粗略识别手雷 / 毒药 / 锁具；识别不到返回 null。 */
    public static @Nullable PerformerRecordedAction.Type classifySpecial(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        String id = stack.getItem().getDescriptionId().toLowerCase(java.util.Locale.ROOT);
        if (id.contains("grenade")) {
            return PerformerRecordedAction.Type.GRENADE_THROW;
        }
        if (id.contains("poison") || id.contains("vial")) {
            return PerformerRecordedAction.Type.POISON;
        }
        if (id.contains("lockpick") || id.contains("door_key") || id.contains("key")) {
            return PerformerRecordedAction.Type.DOOR_LOCK;
        }
        return null;
    }

    /**
     * 松手录制。必须在 {@code LivingEntity.releaseUsingItem()} 的<b>开头</b>调用，
     * 并把当时的 {@code getUseItem()} 原样传进来。
     *
     * <p><b>为什么不能用主手物品</b>：早期版本挂在 {@code handlePlayerAction} 的 RETURN，
     * 那时上游 {@code GrenadeItem.releaseUsing} 早已把主手的手雷 {@code shrink(1)} 消耗掉，
     * {@code getMainHandItem().is(GRENADE)} 直接判空 —— 手雷动作从来没被录下来，
     * 回放时既不生成手雷也没有投掷声。现在改成「松手瞬间、物品还在」的时刻取值。
     *
     * @param held 松手那一刻正在使用的物品（{@code LivingEntity#getUseItem()} 的快照）
     */
    public static void recordReleaseUse(@Nullable ServerPlayer player, @NotNull ItemStack held) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || held.isEmpty()) {
            return;
        }
        /*
         * 只处理三种长按类武器。其余物品的松手由 handlePlayerAction 的 RELEASE_USE_ITEM
         * 钩子记录（见 recordGenericReleaseUse）—— 因为 releaseUsingItem 还会被
         * 「物品用尽自动释放」调用（吃完最后一口、弓蓄满自动放箭），
         * 若在这里一并记通用松手，回放会凭空多出一次松手动作。
         */
        boolean chargeWeapon = held.is(TMMItems.GRENADE)
                || held.is(ModItems.SHORT_SHOTGUN)
                || held.is(TMMItems.KNIFE);
        if (!chargeWeapon) {
            return;
        }
        int tick = c.getRecordedTick();
        int charge = c.consumeCharge();
        if (held.is(TMMItems.GRENADE)) {
            c.recordAction(PerformerRecordedAction.grenadeThrow(tick, InteractionHand.MAIN_HAND, charge));
            return;
        }
        if (held.is(ModItems.SHORT_SHOTGUN)) {
            /*
             * 上游 releaseUsing 的门槛是「已使用 ≥ 4 tick」，未蓄满的松手不会开火。
             * 但录制这里<b>不能</b>照抄这个门槛：只要 charge 因为任何原因（按下钩子没跑到、
             * 长按被拆成多次按下…）记成 0，这次开火就会被永久丢掉，回放时表现为
             * 「蓄力满、看得见举枪，却一声不响」。因此松手一律记录，
             * 由回放端用 max(4, charge) 决定射程 —— 最坏情况是轻点右键多打一枪，
             * 而不是整段录像彻底没枪声。
             */
            c.recordAction(PerformerRecordedAction.shotgunFire(tick, charge));
            return;
        }
        if (held.is(TMMItems.KNIFE)) {
            /*
             * 上游刀的刺击就发生在松手：KnifeItem.releaseUsing 在客户端蓄满后找到目标
             * 才发 KnifeStabPayload，服务端再按 3 格结算。松手这一 tick 是唯一权威时刻，
             * 因此这里记一条带 charge 的 KNIFE_STAB —— 录制时面前没人也照记，
             * 回放时由执行器重新找目标（口径：举了刀就算一次下刀）。
             * 未蓄满（< 4 tick）的松手上游不生效，这里也不记。
             */
            if (charge >= KNIFE_MIN_CHARGE_TICKS) {
                c.recordAction(PerformerRecordedAction.knifeStab(tick, charge));
            }
            return;
        }
    }

    /**
     * 通用松手：只针对<b>非长按武器</b>的物品（望远镜、开锁器、撬棍等）。
     *
     * <p>入口仍是 {@code handlePlayerAction} 的 {@code RELEASE_USE_ITEM}——这里的语义是
     * 「玩家主动松手」，不会把「物品用尽自动释放」也算进来，与真人操作一一对应。
     * 长按类武器（刀 / 手雷 / 霰弹枪）不走这里，见 {@link #recordReleaseUse}。
     */
    public static void recordGenericReleaseUse(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null) {
            return;
        }
        c.recordReleaseUse();
    }

    public static void recordSwing(@Nullable ServerPlayer player, @NotNull InteractionHand hand) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null || player.isUsingItem()) {
            return;
        }
        if (player.getItemInHand(hand).is(TMMItemTags.GUNS)) {
            return;
        }
        c.recordSwing(hand);
    }

    public static void recordSelectSlot(@Nullable ServerPlayer player, int slot) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordSelectSlot(slot);
        }
    }

    public static void recordGunShoot(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c == null || player == null) {
            return;
        }
        if (player.getMainHandItem().is(TMMItems.SNIPER_RIFLE)) {
            var look = player.getLookAngle();
            c.recordSniperShoot(look.x, look.y, look.z);
        } else {
            c.recordGunShoot();
        }
    }

    /**
     * 长按类武器：按下只进入使用姿态、不挥手，回放也不该补挥手。
     *
     * <p>三者（刀 / 手雷 / 霰弹枪）的生效点都在 {@code releaseUsing}（松手），
     * 已经有各自的专属动作记录，因此不参与通用右键录制。
     */
    public static boolean isChargeWeapon(@NotNull ItemStack stack) {
        return stack.is(TMMItems.KNIFE)
                || stack.is(TMMItems.GRENADE)
                || stack.is(ModItems.SHORT_SHOTGUN);
    }

    public static void recordBayonetKnockback(@Nullable ServerPlayer player) {
        PerformerPlayerComponent c = getRecordingComponent(player);
        if (c != null) {
            c.recordBayonetKnockback();
        }
    }

    /** 已经有独立动作语义的武器不走通用右键录制，避免回放时重复开火。 */
    public static boolean shouldSkipGenericUse(@NotNull ItemStack stack) {
        return stack.is(TMMItemTags.GUNS)
                || stack.is(TMMItems.SNIPER_RIFLE)
                || stack.is(TMMItems.DERRINGER);
    }

    public static @NotNull String getWeaponName(@NotNull ItemStack stack) {
        return stack.isEmpty() ? "item.empty" : stack.getItem().getDescriptionId();
    }

    /** 玩家用武器命中皮套时击杀皮套（生成尸体）；返回 true 表示调用方应取消原本的攻击结算。 */
    public static boolean stopPlaybackByWeaponTarget(@Nullable Entity target,
            @Nullable ServerPlayer attacker, @NotNull net.minecraft.resources.ResourceLocation deathReason) {
        if (!(target instanceof org.agmas.noellesroles.content.entity.PuppeteerBodyEntity puppet)
                || !PerformerPlaybackManager.isPuppet(target)) {
            return false;
        }
        return PerformerPlaybackManager.killPuppetByWeapon(puppet, attacker, deathReason);
    }
}
