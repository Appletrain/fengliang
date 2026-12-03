package com.fengliang;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 录制期捕获的一条「语义动作」。基础 12 种类型与参考源码一致；
 * 其中 BAYONET_STAB / BAYONET_KNOCKBACK 因 SRE 没有刺刀，
 * 按确认的 C3+b 挂到 KnifeStabPayload 上近似成匕首动作。
 * 额外补的 GRENADE_THROW / POISON / DOOR_LOCK 是用户要求的「强行全部补齐」项，
 * 因 SRE 没有对应专门包，这里按通用右键 / 方块交互语义复刻（可能录不到精确效果）。
 */
public final class PerformerRecordedAction {

    public enum Type {
        ATTACK,
        USE_MAIN_HAND,
        USE_OFF_HAND,
        RELEASE_USE_ITEM,
        SWING_MAIN_HAND,
        SWING_OFF_HAND,
        SELECT_SLOT,
        GUN_SHOOT,
        KNIFE_STAB,
        BAYONET_STAB,
        BAYONET_KNOCKBACK,
        SNIPER_SHOOT,
        GRENADE_THROW,
        /** 霰弹枪的一次真实开火（上游 {@code onUseTick} 判定成功那一 tick），{@code chargeTicks} = 已蓄力 tick。 */
        SHOTGUN_FIRE,
        POISON,
        DOOR_LOCK,
        /** §8.5.2 纯视觉吃喝：回放端只复刻动作/音效/粒子，绝不真正完成食用，避免厨师/酒保/过敏等下游效果。 */
        VISUAL_CONSUME_MAIN_HAND,
        VISUAL_CONSUME_OFF_HAND
    }

    public final int tick;
    public final Type type;
    @Nullable public final InteractionHand hand;
    public final int intValue;
    public final double x;
    public final double y;
    public final double z;
    @Nullable public final BlockPos blockPos;
    @Nullable public final Direction blockSide;
    public final double blockHitX;
    public final double blockHitY;
    public final double blockHitZ;
    public final boolean insideBlock;
    /** 录制时「按下武器 → 生效」的真实 tick 数；用于按真实时长还原举械前摇。枪/球棒恒为 0。 */
    public final int chargeTicks;

    private PerformerRecordedAction(int tick, Type type, @Nullable InteractionHand hand, int intValue,
            double x, double y, double z, @Nullable BlockPos blockPos, @Nullable Direction blockSide,
            double blockHitX, double blockHitY, double blockHitZ, boolean insideBlock) {
        this(tick, type, hand, intValue, x, y, z, blockPos, blockSide,
                blockHitX, blockHitY, blockHitZ, insideBlock, 0);
    }

    private PerformerRecordedAction(int tick, Type type, @Nullable InteractionHand hand, int intValue,
            double x, double y, double z, @Nullable BlockPos blockPos, @Nullable Direction blockSide,
            double blockHitX, double blockHitY, double blockHitZ, boolean insideBlock, int chargeTicks) {
        this.tick = tick;
        this.type = type;
        this.hand = hand;
        this.intValue = intValue;
        this.x = x;
        this.y = y;
        this.z = z;
        this.blockPos = blockPos;
        this.blockSide = blockSide;
        this.blockHitX = blockHitX;
        this.blockHitY = blockHitY;
        this.blockHitZ = blockHitZ;
        this.insideBlock = insideBlock;
        this.chargeTicks = Math.max(0, chargeTicks);
    }

    private static PerformerRecordedAction charged(int tick, Type type,
            @Nullable InteractionHand hand, int chargeTicks) {
        return new PerformerRecordedAction(tick, type, hand, 0, 0, 0, 0, null, null,
                0, 0, 0, false, chargeTicks);
    }

    private static PerformerRecordedAction simple(int tick, Type type, @Nullable InteractionHand hand, int value) {
        return new PerformerRecordedAction(tick, type, hand, value, 0, 0, 0, null, null, 0, 0, 0, false);
    }

    public static PerformerRecordedAction attack(int tick) {
        return simple(tick, Type.ATTACK, null, 0);
    }

    public static PerformerRecordedAction useHand(int tick, InteractionHand hand) {
        return simple(tick, hand == InteractionHand.MAIN_HAND ? Type.USE_MAIN_HAND : Type.USE_OFF_HAND, hand, 0);
    }

    public static PerformerRecordedAction useBlock(int tick, InteractionHand hand, BlockHitResult hit) {
        Vec3 pos = hit.getLocation();
        return new PerformerRecordedAction(tick,
                hand == InteractionHand.MAIN_HAND ? Type.USE_MAIN_HAND : Type.USE_OFF_HAND, hand, 0,
                0, 0, 0, hit.getBlockPos(), hit.getDirection(), pos.x, pos.y, pos.z, hit.isInside());
    }

    public static PerformerRecordedAction releaseUseItem(int tick) {
        return simple(tick, Type.RELEASE_USE_ITEM, null, 0);
    }

    public static PerformerRecordedAction swingHand(int tick, InteractionHand hand) {
        return swingHand(tick, hand, 100);
    }

    /**
     * 录制一次挥手（左键），{@code strengthPercent} 是挥手瞬间的攻击蓄力刻度（0~100）。
     *
     * <p><b>为什么挥手要带蓄力</b>：对着空气挥左键时客户端只发 {@code ServerboundSwingPacket}，
     * 服务端<b>不会</b>调用 {@code Player.attack}，所以这种挥空在录像里只有 SWING、没有 ATTACK。
     * 但回放时它需要能对「当时站在前方的人」生效（球棒击杀 / 刀推开），于是只能靠挥手这条记录；
     * 而球棒只有蓄力满才该杀人，就把当时的蓄力刻度一并存下来，回放端据此区分「轻点」与「蓄满」。
     */
    public static PerformerRecordedAction swingHand(int tick, InteractionHand hand, int strengthPercent) {
        return simple(tick, hand == InteractionHand.MAIN_HAND ? Type.SWING_MAIN_HAND : Type.SWING_OFF_HAND,
                hand, Math.max(0, Math.min(100, strengthPercent)));
    }

    public static PerformerRecordedAction selectSlot(int tick, int slot) {
        return simple(tick, Type.SELECT_SLOT, null, slot);
    }

    public static PerformerRecordedAction gunShoot(int tick) {
        return simple(tick, Type.GUN_SHOOT, null, 0);
    }

    public static PerformerRecordedAction knifeStab(int tick) {
        return simple(tick, Type.KNIFE_STAB, null, 0);
    }

    public static PerformerRecordedAction knifeStab(int tick, int chargeTicks) {
        return charged(tick, Type.KNIFE_STAB, null, chargeTicks);
    }

    public static PerformerRecordedAction bayonetStab(int tick) {
        return simple(tick, Type.BAYONET_STAB, null, 0);
    }

    public static PerformerRecordedAction bayonetKnockback(int tick) {
        return simple(tick, Type.BAYONET_KNOCKBACK, null, 0);
    }

    public static PerformerRecordedAction sniperShoot(int tick, double x, double y, double z) {
        return new PerformerRecordedAction(tick, Type.SNIPER_SHOOT, null, 0, x, y, z, null, null, 0, 0, 0, false);
    }

    public static PerformerRecordedAction grenadeThrow(int tick, InteractionHand hand) {
        return simple(tick, Type.GRENADE_THROW, hand, 0);
    }

    public static PerformerRecordedAction grenadeThrow(int tick, InteractionHand hand, int chargeTicks) {
        return charged(tick, Type.GRENADE_THROW, hand, chargeTicks);
    }

    /** 霰弹枪开火：{@code chargeTicks} 为上游 {@code onUseTick} 已累计的使用 tick（≥4 才会真正开火）。 */
    public static PerformerRecordedAction shotgunFire(int tick, int chargeTicks) {
        return charged(tick, Type.SHOTGUN_FIRE, InteractionHand.MAIN_HAND, chargeTicks);
    }

    public static PerformerRecordedAction poison(int tick, InteractionHand hand) {
        return simple(tick, Type.POISON, hand, 0);
    }

    public static PerformerRecordedAction doorLock(int tick, InteractionHand hand, BlockHitResult hit) {
        Vec3 pos = hit.getLocation();
        return new PerformerRecordedAction(tick, Type.DOOR_LOCK, hand, 0,
                0, 0, 0, hit.getBlockPos(), hit.getDirection(), pos.x, pos.y, pos.z, hit.isInside());
    }

    /**
     * 录制一次只允许复刻动作、声音和粒子的食用/饮用（见 §8.5.2）。
     *
     * <p>播放阶段绝不能让代理/皮套真正完成食用，否则厨师、酒保、过敏等只面向真实玩家的
     * 完成使用逻辑可能被错误触发。可见皮套改用 {@code LivingEntity.setEating} 只播咀嚼动画。</p>
     */
    public static PerformerRecordedAction visualConsume(int tick, InteractionHand hand) {
        return simple(tick, hand == InteractionHand.MAIN_HAND
                ? Type.VISUAL_CONSUME_MAIN_HAND : Type.VISUAL_CONSUME_OFF_HAND, hand, 0);
    }

    public @Nullable BlockHitResult createRecordedBlockHitResult() {
        if (this.blockPos == null || this.blockSide == null) {
            return null;
        }
        return new BlockHitResult(new Vec3(this.blockHitX, this.blockHitY, this.blockHitZ),
                this.blockSide, this.blockPos, this.insideBlock);
    }
}
