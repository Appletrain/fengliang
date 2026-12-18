package com.fengliang;

import com.mojang.datafixers.util.Pair;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 表演者回放用的可见「模型假人」实体。
 *
 * <p>继承上游 {@link PuppeteerBodyEntity} 以保留皮肤档案与头顶伪装名集成，
 * 但彻底覆写 {@link #playerHurt}/{@link #hurt}/{@link #die}/{@link #isInvulnerableTo}，
 * 避免上游木偶师/渡鸦本体联动逻辑误杀被伪装的真实玩家。
 *
 * <p>坐姿、碰撞箱尺寸、手部使用状态与挥动脉冲全部通过 {@link SynchedEntityData} 同步，
 * 天然支持多皮套共存且无公共类对客户端类的跨端耦合。
 */
public class PerformerPuppetEntity extends PuppeteerBodyEntity implements
        io.wifi.starrailexpress.contract.combat.WeaponCombatEvents.KnifeTarget,
        io.wifi.starrailexpress.contract.combat.WeaponCombatEvents.GunTarget {
    @Override public boolean useDefaultPuppetRenderer() { return false; }
    @Override public boolean showPuppetTypeLabel() { return false; }
    @Override public void stab(net.minecraft.server.level.ServerPlayer attacker) {
        PerformerCombat.stab(attacker, this);
    }


    /** 与 {@code LivingEntity#getCurrentSwingDuration()} 的默认值一致：原版挥手 6 tick。 */
    private static final int REPLAY_SWING_TICKS = 6;
    /** 护甲槽顺序（头 → 脚）。 */
    static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    // Hand equipment follows the same spawn and tracking lifecycle as replay use/swing state.
    private static final EntityDataAccessor<ItemStack> DATA_MAIN_HAND =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_OFF_HAND =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final EntityDataAccessor<Boolean> DATA_SITTING =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_REPLAY_WIDTH =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_REPLAY_HEIGHT =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_REPLAY_EYE_HEIGHT =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_REPLAY_USING =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_REPLAY_USE_OFFHAND =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_REPLAY_USE_REMAINING =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SWING_SEQ =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SWING_OFFHAND =
            SynchedEntityData.defineId(PerformerPuppetEntity.class, EntityDataSerializers.BOOLEAN);

    /** 延迟初始化自管装备槽，防止父类构造期回调 getItemBySlot 触发 NPE。 */
    private Map<EquipmentSlot, ItemStack> fengliang$equipment;

    /** 客户端已应用过的挥动脉冲序号。 */
    private int fengliang$lastSwingSeq;
    /** 本地补播的挥手已进行 tick 数。 */
    private int fengliang$replaySwingTicks;
    private boolean fengliang$replaySwingActive;

    /* 披风摆动所需的滞后坐标 / bob / walkDist（仅客户端维护）。 */
    private double fengliang$cloakX;
    private double fengliang$cloakY;
    private double fengliang$cloakZ;
    private double fengliang$cloakXO;
    private double fengliang$cloakYO;
    private double fengliang$cloakZO;
    private boolean fengliang$cloakReady;
    private float fengliang$bob;
    private float fengliang$bobO;
    private float fengliang$walkDist;
    private float fengliang$walkDistO;

    /* 行走动画（limbSwing）的推进基准。 */
    private double fengliang$animX;
    private double fengliang$animZ;
    private boolean fengliang$animReady;

    /** 本端上一次应用过的姿态，用于减少重复 refreshDimensions。 */
    private Pose fengliang$lastReplayPose;

    public PerformerPuppetEntity(EntityType<? extends PerformerPuppetEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MAIN_HAND, ItemStack.EMPTY);
        builder.define(DATA_OFF_HAND, ItemStack.EMPTY);
        builder.define(DATA_SITTING, false);
        builder.define(DATA_REPLAY_WIDTH, -1.0F);
        builder.define(DATA_REPLAY_HEIGHT, -1.0F);
        builder.define(DATA_REPLAY_EYE_HEIGHT, -1.0F);
        builder.define(DATA_REPLAY_USING, false);
        builder.define(DATA_REPLAY_USE_OFFHAND, false);
        builder.define(DATA_REPLAY_USE_REMAINING, 0);
        builder.define(DATA_SWING_SEQ, 0);
        builder.define(DATA_SWING_OFFHAND, false);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_REPLAY_WIDTH.equals(key) || DATA_REPLAY_HEIGHT.equals(key) || DATA_REPLAY_EYE_HEIGHT.equals(key)) {
            this.refreshDimensions();
        }
    }

    // ------------------------------------------------------------------
    // 战斗/伤害隔离：阻断上游 PuppeteerBodyEntity 误杀真实木偶师/渡鸦
    // ------------------------------------------------------------------

    @Override
    public boolean playerHurt(Player attacker, ResourceLocation deathReason) {
        if (this.level().isClientSide()) {
            return false;
        }
        return PerformerPlaybackManager.killPuppetByWeapon(
                this, attacker instanceof ServerPlayer sp ? sp : null, deathReason);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return !source.is(DamageTypes.GENERIC_KILL);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (this.level().isClientSide() || !source.is(DamageTypes.GENERIC_KILL)) {
            return false;
        }
        this.discard();
        return true;
    }

    @Override
    public void die(@NotNull DamageSource source) {
        // 绝不调用 super.die(source)，防止触发 PuppeteerBodyEntity.die 联动杀死被伪装真身。
        this.discard();
    }

    // ------------------------------------------------------------------
    // 姿态 / 尺寸 / 使用状态 / 挥手同步
    // ------------------------------------------------------------------

    public void setReplaySitting(boolean sitting) {
        this.entityData.set(DATA_SITTING, sitting);
    }

    public boolean isReplaySitting() {
        return this.entityData.get(DATA_SITTING);
    }

    public void setReplayPose(@NotNull Pose pose) {
        if (pose == this.fengliang$lastReplayPose) {
            return;
        }
        this.fengliang$lastReplayPose = pose;
        this.setPose(pose);
        this.refreshDimensions();
    }

    public void setReplayDimensions(float width, float height, float eyeHeight) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        float eye = eyeHeight > 0.0F ? eyeHeight : height * 0.85F;
        if (width == this.entityData.get(DATA_REPLAY_WIDTH)
                && height == this.entityData.get(DATA_REPLAY_HEIGHT)
                && eye == this.entityData.get(DATA_REPLAY_EYE_HEIGHT)) {
            return;
        }
        this.entityData.set(DATA_REPLAY_WIDTH, width);
        this.entityData.set(DATA_REPLAY_HEIGHT, height);
        this.entityData.set(DATA_REPLAY_EYE_HEIGHT, eye);
        this.refreshDimensions();
    }

    public void setReplayUseState(boolean using, @NotNull InteractionHand hand, int remainingTicks) {
        this.entityData.set(DATA_REPLAY_USING, using);
        this.entityData.set(DATA_REPLAY_USE_OFFHAND, hand == InteractionHand.OFF_HAND);
        this.entityData.set(DATA_REPLAY_USE_REMAINING, using ? Math.max(1, remainingTicks) : 0);
    }

    public void triggerReplaySwing(@NotNull InteractionHand hand) {
        this.entityData.set(DATA_SWING_OFFHAND, hand == InteractionHand.OFF_HAND);
        this.entityData.set(DATA_SWING_SEQ, this.entityData.get(DATA_SWING_SEQ) + 1);
    }

    @Override
    protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        if (this.entityData != null) {
            float width = this.entityData.get(DATA_REPLAY_WIDTH);
            float height = this.entityData.get(DATA_REPLAY_HEIGHT);
            if (width > 0.0F && height > 0.0F) {
                float eye = this.entityData.get(DATA_REPLAY_EYE_HEIGHT);
                if (eye <= 0.0F) {
                    eye = height * 0.85F;
                }
                return EntityDimensions.scalable(width, height).withEyeHeight(eye);
            }
        }
        return super.getDefaultDimensions(pose);
    }

    // ------------------------------------------------------------------
    // 装备槽：覆写上游的三个「黑洞」实现
    // ------------------------------------------------------------------

    @Override
    public @NotNull ItemStack getItemBySlot(@NotNull EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) return this.entityData.get(DATA_MAIN_HAND);
        if (slot == EquipmentSlot.OFFHAND) return this.entityData.get(DATA_OFF_HAND);
        ItemStack stack = this.fengliang$slots().get(slot);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    @Override
    public void setItemSlot(@NotNull EquipmentSlot slot, @NotNull ItemStack stack) {
        if (ItemStack.matches(getItemBySlot(slot), stack)) return;
        if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
            this.entityData.set(slot == EquipmentSlot.MAINHAND ? DATA_MAIN_HAND : DATA_OFF_HAND, stack.copy());
        } else {
            this.fengliang$slots().put(slot, stack.copy());
        }
    }

    @Override
    public @NotNull Iterable<ItemStack> getArmorSlots() {
        ItemStack[] stacks = new ItemStack[ARMOR_SLOTS.length];
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            stacks[i] = this.getItemBySlot(ARMOR_SLOTS[i]);
        }
        return List.of(stacks);
    }

    @Override
    public @NotNull Iterable<ItemStack> getHandSlots() {
        return List.of(this.getItemBySlot(EquipmentSlot.MAINHAND),
                this.getItemBySlot(EquipmentSlot.OFFHAND));
    }

    /** 构造护甲同步包（供新追踪玩家首帧同步使用）。 */
    public @NotNull ClientboundSetEquipmentPacket createArmorPacket() {
        List<Pair<EquipmentSlot, ItemStack>> pairs = new ArrayList<>(ARMOR_SLOTS.length);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            pairs.add(Pair.of(slot, this.getItemBySlot(slot).copy()));
        }
        return new ClientboundSetEquipmentPacket(this.getId(), pairs);
    }

    private Map<EquipmentSlot, ItemStack> fengliang$slots() {
        if (this.fengliang$equipment == null) {
            this.fengliang$equipment = new EnumMap<>(EquipmentSlot.class);
        }
        return this.fengliang$equipment;
    }

    // ------------------------------------------------------------------
    // tick
    // ------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        this.updateSwingTime();
        float moved = this.fengliang$tickReplayWalkAnimation();
        if (!this.level().isClientSide()) {
            return;
        }
        this.fengliang$tickCloakLag(moved);
        if (this.fengliang$replaySwingActive
                && ++this.fengliang$replaySwingTicks >= REPLAY_SWING_TICKS) {
            this.fengliang$replaySwingActive = false;
        }
        this.fengliang$applySyncedReplayState();
    }

    private float fengliang$tickReplayWalkAnimation() {
        double x = this.getX();
        double z = this.getZ();
        double dx = x - this.fengliang$animX;
        double dz = z - this.fengliang$animZ;
        this.fengliang$animX = x;
        this.fengliang$animZ = z;
        if (!this.fengliang$animReady) {
            this.fengliang$animReady = true;
            return 0.0F;
        }
        float distance = Mth.sqrt((float) (dx * dx + dz * dz));
        this.walkAnimation.update(Math.min(distance * 4.0F, 1.0F), 0.4F);
        return distance;
    }

    @Override
    protected void updateWalkAnimation(float limbSwingAmount) {
        // 由 fengliang$tickReplayWalkAnimation 统一推进，防止一 tick 推两次。
    }

    /** 仅在客户端推进披风滞后坐标与行走晃动，首帧对齐实体出生坐标避免甩飞。 */
    private void fengliang$tickCloakLag(float horizontalStep) {
        if (!this.fengliang$cloakReady) {
            this.fengliang$cloakX = this.fengliang$cloakXO = this.getX();
            this.fengliang$cloakY = this.fengliang$cloakYO = this.getY();
            this.fengliang$cloakZ = this.fengliang$cloakZO = this.getZ();
            this.fengliang$walkDist = this.fengliang$walkDistO = this.walkAnimation.position();
            this.fengliang$bob = this.fengliang$bobO = 0.0F;
            this.fengliang$cloakReady = true;
            return;
        }
        this.fengliang$cloakXO = this.fengliang$cloakX;
        this.fengliang$cloakYO = this.fengliang$cloakY;
        this.fengliang$cloakZO = this.fengliang$cloakZ;

        double dx = this.getX() - this.fengliang$cloakX;
        double dy = this.getY() - this.fengliang$cloakY;
        double dz = this.getZ() - this.fengliang$cloakZ;
        if (dx > 10.0D) {
            this.fengliang$cloakX = this.getX() - 10.0D;
            dx = 10.0D;
        } else if (dx < -10.0D) {
            this.fengliang$cloakX = this.getX() + 10.0D;
            dx = -10.0D;
        }
        if (dz > 10.0D) {
            this.fengliang$cloakZ = this.getZ() - 10.0D;
            dz = 10.0D;
        } else if (dz < -10.0D) {
            this.fengliang$cloakZ = this.getZ() + 10.0D;
            dz = -10.0D;
        }
        if (dy > 6.0D) {
            this.fengliang$cloakY = this.getY() - 6.0D;
            dy = 6.0D;
        } else if (dy < -6.0D) {
            this.fengliang$cloakY = this.getY() + 6.0D;
            dy = -6.0D;
        }
        this.fengliang$cloakX += dx * 0.25D;
        this.fengliang$cloakY += dy * 0.25D;
        this.fengliang$cloakZ += dz * 0.25D;

        this.fengliang$walkDistO = this.fengliang$walkDist;
        this.fengliang$walkDist = this.walkAnimation.position();
        this.fengliang$bobO = this.fengliang$bob;
        this.fengliang$bob += (Math.min(0.1F, horizontalStep) - this.fengliang$bob) * 0.4F;
    }

    public double fengliang$cloakX() {
        return this.fengliang$cloakX;
    }

    public double fengliang$cloakY() {
        return this.fengliang$cloakY;
    }

    public double fengliang$cloakZ() {
        return this.fengliang$cloakZ;
    }

    public double fengliang$cloakXO() {
        return this.fengliang$cloakXO;
    }

    public double fengliang$cloakYO() {
        return this.fengliang$cloakYO;
    }

    public double fengliang$cloakZO() {
        return this.fengliang$cloakZO;
    }

    public float fengliang$bob() {
        return this.fengliang$bob;
    }

    public float fengliang$bobO() {
        return this.fengliang$bobO;
    }

    public float fengliang$walkDist() {
        return this.fengliang$walkDist;
    }

    public float fengliang$walkDistO() {
        return this.fengliang$walkDistO;
    }

    @Override
    public float getAttackAnim(float partialTick) {
        float vanilla = super.getAttackAnim(partialTick);
        if (!this.fengliang$replaySwingActive) {
            return vanilla;
        }
        float replay = (this.fengliang$replaySwingTicks + partialTick) / (float) REPLAY_SWING_TICKS;
        return Math.max(vanilla, Math.min(1.0F, replay));
    }

    private void fengliang$applySyncedReplayState() {
        boolean using = this.entityData.get(DATA_REPLAY_USING);
        InteractionHand hand = this.entityData.get(DATA_REPLAY_USE_OFFHAND)
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;
        ItemStack inHand = this.getItemInHand(hand);
        if (using && !inHand.isEmpty()) {
            this.useItem = inHand;
            this.useItemRemaining = Math.max(1, this.entityData.get(DATA_REPLAY_USE_REMAINING));
            this.setLivingEntityFlag(1, true);
            this.setLivingEntityFlag(2, hand == InteractionHand.OFF_HAND);
        } else {
            this.fengliang$stopReplayUse();
        }

        int seq = this.entityData.get(DATA_SWING_SEQ);
        if (seq != this.fengliang$lastSwingSeq) {
            this.fengliang$lastSwingSeq = seq;
            this.swingingArm = this.entityData.get(DATA_SWING_OFFHAND)
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND;
            this.fengliang$replaySwingTicks = 0;
            this.fengliang$replaySwingActive = true;
        }
    }

    private void fengliang$stopReplayUse() {
        if (this.isUsingItem()) {
            this.setLivingEntityFlag(1, false);
            this.setLivingEntityFlag(2, false);
        }
        if (!this.useItem.isEmpty()) {
            this.useItem = ItemStack.EMPTY;
        }
        this.useItemRemaining = 0;
    }
}
