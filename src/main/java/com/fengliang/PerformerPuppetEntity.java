package com.fengliang;

import com.fengliang.client.PerformerClientPuppetState;
import com.fengliang.network.PerformerPuppetS2CPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 表演者回放用的可见「模型假人」实体。
 *
 * <p>它对应 {@link FengLiangEntities#PERFORMER_PUPPET}，由
 * {@link PerformerPlaybackManager} 每 tick 摆到录制轨迹上。
 *
 * <p><b>为什么继承上游皮套实体而不是照参考源码从 {@code LivingEntity} 重建</b>：
 * <ul>
 *   <li>上游 {@code PuppeteerBodyEntity} 已经提供皮肤档案（{@code setOwner} →
 *       {@code skinProfile}）；</li>
 *   <li>上游 {@code RoleNameRenderer} 在 {@code instanceof PuppeteerBodyEntity} 时才会走
 *       {@code OnRenderRoleName.RENDER_PUPPETEER} 画伪装名，我们所有
 *       {@code instanceof PuppeteerBodyEntity} 的命中 / 尸体 / HUD 判定也都靠它。
 *       继承后这些全部免改；从 {@code LivingEntity} 重建则会一次性丢掉。</li>
 * </ul>
 *
 * <p><b>关键：上游把装备槽写成了黑洞</b>。反编译 {@code PuppeteerBodyEntity} 可见：
 * {@code getItemBySlot} 恒返回 {@code ItemStack.EMPTY}、{@code setItemSlot} 是空的
 * {@code return}、{@code getArmorSlots} 返回空表。所以早前每帧
 * {@code setItemSlot(...)} + {@code ClientboundSetEquipmentPacket} 全部白做 ——
 * 皮套手上永远没有东西，{@code ItemInHandLayer} 拿到空栈，
 * 连 {@code armPose()} 也恒为 {@code EMPTY}，于是「枪 / 刀 / 手雷 / 撬棍 / 开锁器
 * 不显示、手臂不动」。本类照参考源码 {@code MagicianPlaybackEntity} 的做法，
 * 自管 6 个槽（主手 / 副手 / 四件护甲）并覆写那三个抽象方法。
 *
 * <p><b>第二件事：挥手</b>。{@code LivingEntity.updateSwingTime()} 只有 {@code Player}
 * 与 {@code Monster} 会主动调用，普通 {@code LivingEntity} 从不调用 —— 也就是说
 * 即使我们让实体真的 {@code swing()}，{@code attackAnim} 也会一直是 0，
 * 模型上完全看不到挥动。本类在客户端 {@code tick()} 里补上这一句，
 * 并额外维护一个「挥动脉冲」计时器，用 {@link #getAttackAnim(float)} 与
 * 原版进度取最大值，防止动画包被动作类模组吞掉。
 *
 * <p><b>第三件事：逐帧使用状态</b>。把服务端下发的「这一帧录到的真实手部状态」
 * 翻译成原版 {@code isUsingItem()}，让 {@code PlayerModel} / 持物层 / 第三方动作模组
 * 都能按原版逻辑读到「这个假人此刻正在举着刀 / 手雷 / 盾牌 / 弓」。
 */
public class PerformerPuppetEntity extends PuppeteerBodyEntity {

    /** 与 {@code LivingEntity#getCurrentSwingDuration()} 的默认值一致：原版挥手 6 tick。 */
    private static final int REPLAY_SWING_TICKS = 6;
    /** 护甲槽顺序与原版 {@code Inventory.armor} 一致（脚 → 头），这里按装备槽声明顺序取。 */
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /**
     * 自管装备槽。
     *
     * <p>用 {@link EnumMap} 而不是数组：{@code EquipmentSlot} 含 {@code BODY}，
     * 数组下标会错位。字段延迟初始化 —— 父类构造期若回调 {@code getItemBySlot}，
     * 字段初始化还没跑完，直接 new 会 NPE。
     */
    private Map<EquipmentSlot, ItemStack> fengliang$equipment;

    /** 客户端已应用过的挥动脉冲序号；服务端序号一变就说明录制里又挥了一次。 */
    private int fengliang$lastSwingSeq;
    /** 客户端上一次应用的 6 个装备 id，用于跳过没变化的槽位（省掉每 tick 的注册表查询）。 */
    private String[] fengliang$lastEquipmentIds;
    /** 本地补播的挥手已进行 tick 数。 */
    private int fengliang$replaySwingTicks;
    private boolean fengliang$replaySwingActive;

    /*
     * ---------------------------------------------------------------
     * 披风摆动所需的四个量
     * ---------------------------------------------------------------
     * 原版 {@code CapeLayer} 读的是 {@code AbstractClientPlayer} 的
     * xCloak/yCloak/zCloak（带阻尼的滞后坐标）、bob（走路镜头摇晃幅度）、
     * walkDist（累计行走距离）。皮套不是 AbstractClientPlayer，这些字段一个都取不到，
     * 所以在这里按原版 {@code Player.tick()} / {@code aiStep()} 的公式自行维护一份：
     *
     *   cloak = cloak + (pos - cloak) * 0.25   （每轴各自夹住 ±10 / 竖直 ±6 格）
     *   bob   = bob + (min(0.1, 水平速度) - bob) * 0.4
     *   walkDist = walkAnimation.position()
     *
     * 少了这三个量，披风就永远是贴在背上的一片硬板 —— 跑动不会向后扬，蹲下不会上翘。
     */
    private double fengliang$cloakX;
    private double fengliang$cloakY;
    private double fengliang$cloakZ;
    private double fengliang$cloakXO;
    private double fengliang$cloakYO;
    private double fengliang$cloakZO;
    private float fengliang$bob;
    private float fengliang$bobO;
    private float fengliang$walkDist;
    private float fengliang$walkDistO;

    /*
     * ---------------------------------------------------------------
     * 行走动画（limbSwing）的推进基准
     * ---------------------------------------------------------------
     * 见 {@link #fengliang$tickReplayWalkAnimation()}。这里只存上一 tick 的水平坐标，
     * 用来算「真实位移」；首帧只记录不推进。
     */
    private double fengliang$animX;
    private double fengliang$animZ;
    private boolean fengliang$animReady;

    /*
     * ---------------------------------------------------------------
     * 姿态与碰撞箱
     * ---------------------------------------------------------------
     * pose 走原版 setPose（写 entityData 的 DATA_POSE，天然同步），所以游泳/爬行的
     * swimAmount、蹲姿的 isCrouching() 两端都算得对。但另外两件事原版拿不到：
     *
     * 1. riding：原版由「真的骑上了什么」决定，皮套只是复刻轨迹，从不是 passenger，
     *    于是坐船/坐座位时双腿永远站直。这里用录制帧的 sitting 单独承载。
     * 2. 碰撞箱：{@code LivingEntity.getDefaultDimensions(Pose)} 压根不看 pose，
     *    直接返回 EntityType 的固定尺寸（我们注册的是 0.6×1.8），
     *    所以蹲下/趴下/游泳时碰撞箱还是 1.8 高。这里存录制那一刻的真实宽高，覆写它。
     */
    private boolean fengliang$replaySitting;
    private float fengliang$replayWidth = -1.0F;
    private float fengliang$replayHeight = -1.0F;
    private float fengliang$replayEyeHeight = -1.0F;
    /** 本端上一次真正应用过的姿态；用于判断是否需要刷新包围盒。 */
    private Pose fengliang$lastReplayPose;

    public void setReplaySitting(boolean sitting) {
        this.fengliang$replaySitting = sitting;
    }

    public boolean isReplaySitting() {
        return this.fengliang$replaySitting;
    }

    /**
     * 写入本帧姿态。
     *
     * <p>不能只调 {@code setPose}：那个方法只往 {@code entityData} 写值，
     * <b>本端的 {@code dimensions} 不会跟着变</b>（客户端靠 {@code onSyncedDataUpdated}
     * 才会 refresh）。服务端每 tick 直接摆位置，不自己刷就会一直用上一次的包围盒，
     * 命中判定也跟着错。所以这里在 pose 真正变化时补一次 {@link #refreshDimensions()}。
     */
    public void setReplayPose(@NotNull Pose pose) {
        if (pose == this.fengliang$lastReplayPose) {
            return;
        }
        this.fengliang$lastReplayPose = pose;
        this.setPose(pose);
        this.refreshDimensions();
    }


    /**
     * 写入录制帧的真实碰撞箱；尺寸变化时刷新包围盒（服务端命中判定、客户端剔除都靠它）。
     *
     * <p>尺寸会经过 {@code getDimensions(Pose)} 再乘一次 {@code getScale()}，而皮套的
     * scale 恒为 1，所以这里直接存录制玩家的实际值即可，不会重复缩放。
     */
    public void setReplayDimensions(float width, float height, float eyeHeight) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        float eye = eyeHeight > 0.0F ? eyeHeight : height * 0.85F;
        if (width == this.fengliang$replayWidth
                && height == this.fengliang$replayHeight
                && eye == this.fengliang$replayEyeHeight) {
            return;
        }
        this.fengliang$replayWidth = width;
        this.fengliang$replayHeight = height;
        this.fengliang$replayEyeHeight = eye;
        this.refreshDimensions();
    }

    /**
     * 按录制帧的真实宽高返回尺寸。
     *
     * <p>{@code Entity.getDimensions(Pose)} 是 final，唯一可介入点就是这里；
     * 它内部对 {@code Pose.SLEEPING} 有特判（直接返回 0.2×0.2），所以睡觉不需要额外处理。
     */
    @Override
    protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        if (this.fengliang$replayWidth > 0.0F && this.fengliang$replayHeight > 0.0F) {
            float eye = this.fengliang$replayEyeHeight > 0.0F
                    ? this.fengliang$replayEyeHeight
                    : this.fengliang$replayHeight * 0.85F;
            return EntityDimensions.scalable(this.fengliang$replayWidth, this.fengliang$replayHeight)
                    .withEyeHeight(eye);
        }
        return super.getDefaultDimensions(pose);
    }

    public PerformerPuppetEntity(EntityType<? extends PerformerPuppetEntity> entityType, Level level) {
        super(entityType, level);
        // 轨迹由服务端直接写坐标，不能被碰撞推开，也不该受重力影响。
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    // ------------------------------------------------------------------
    // 装备槽：覆写上游的三个「黑洞」实现
    // ------------------------------------------------------------------

    @Override
    public @NotNull ItemStack getItemBySlot(@NotNull EquipmentSlot slot) {
        ItemStack stack = this.fengliang$slots().get(slot);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    @Override
    public void setItemSlot(@NotNull EquipmentSlot slot, @NotNull ItemStack stack) {
        // 必须 copy：调用方（录制帧 / 装备包）之后可能继续改同一个 ItemStack 实例。
        this.fengliang$slots().put(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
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

    private Map<EquipmentSlot, ItemStack> fengliang$slots() {
        if (this.fengliang$equipment == null) {
            this.fengliang$equipment = new EnumMap<>(EquipmentSlot.class);
        }
        return this.fengliang$equipment;
    }

    // ------------------------------------------------------------------
    // tick
    // ------------------------------------------------------------------

    /**
     * 上游 {@code tick()} 在调用完 {@code super.tick()} 后，客户端会立刻 return，
     * 所以这里追加的客户端同步不会被上游的生命周期逻辑干扰。
     */
    @Override
    public void tick() {
        super.tick();
        /*
         * 原版挥手计时必须自己推：
         * updateSwingTime() 只在 Player / Monster 里被调用，普通 LivingEntity 不调，
         * 因此不补这一句的话 attackAnim 永远是 0 —— 这就是「皮套手不挥」的根因。
         * 位置放在 super.tick() 之后：baseTick() 已经把上一帧的 attackAnim 存进
         * oAttackAnim，这里推进本帧值，插值顺序与原版玩家完全一致。
         * 双端都调：只在客户端调会让服务端的 swinging 永远不复位。
         */
        this.updateSwingTime();
        this.fengliang$tickReplayWalkAnimation();
        this.fengliang$tickCloakLag();
        if (!this.level().isClientSide()) {
            return;
        }
        this.fengliang$applyReplayState();
        if (this.fengliang$replaySwingActive
                && ++this.fengliang$replaySwingTicks >= REPLAY_SWING_TICKS) {
            this.fengliang$replaySwingActive = false;
        }
    }

    /**
     * 按真实水平位移推进 {@code walkAnimation}（limbSwing / limbSwingAmount）。
     *
     * <p><b>为什么原版那套在皮套上不准</b>：原版 {@code LivingEntity.calculateEntityAnimation}
     * 量的是 {@code getX() - xo}（{@code xo} 在 {@code baseTick} / {@code absMoveTo} 里被写），
     * 再交给 {@code updateWalkAnimation}。皮套不是靠输入走路的，它每 tick 被
     * {@code PerformerPlaybackManager#applyFrame} 用 {@code setPos} 直接摆到录制坐标上，
     * 位移包落到客户端的时机与应用帧的先后都不固定，量出来的位移会偏小 ——
     * 也就是 limbSwing 推进得比真实移动慢。
     *
     * <p><b>为什么只有装材质包才看得出来</b>：原版 {@code PlayerModel} 只做
     * {@code cos(limbSwing * 0.6662)}，偏一点只是幅度小些，不显眼；而 CEM 的走跑循环直接读
     * {@code limb_swing}（{@code var.ls = (limb_swing + ls_offset) * 0.58 + pi/2}），
     * 并且要 {@code limb_speed > 0.63} 才切到 run 姿态。limbSwing 偏慢 → 腿摆得比身体慢，
     * 视觉上就是「脚在滑行、对不上地面」。
     *
     * <p>这里改成自己记上一 tick 坐标、按真实水平位移推进同一条 {@code walkAnimation}，
     * 公式与 {@code LivingEntity#updateWalkAnimation} 完全一致
     * （{@code min(位移 * 4, 1)} 再按 0.4 平滑），因此与同速真人的
     * limbSwing / limbSwingAmount 逐 tick 对齐 —— 原版模型与 CEM 两条路径同时修正。
     *
     * <p>双端都推：服务端坐标由回放驱动、客户端由位移包驱动，两边量到的都是各自 tick
     * 之间的真实位移；原版那条测量已在 {@link #updateWalkAnimation(float)} 里屏蔽，
     * 不会一 tick 推两次。
     */
    private void fengliang$tickReplayWalkAnimation() {
        double x = this.getX();
        double z = this.getZ();
        double dx = x - this.fengliang$animX;
        double dz = z - this.fengliang$animZ;
        this.fengliang$animX = x;
        this.fengliang$animZ = z;
        if (!this.fengliang$animReady) {
            // 生成当帧只记起点：此前上一 tick 坐标还是 0，直接算会得到一个假位移。
            this.fengliang$animReady = true;
            return;
        }
        float distance = Mth.sqrt((float) (dx * dx + dz * dz));
        this.walkAnimation.update(Math.min(distance * 4.0F, 1.0F), 0.4F);
    }

    /**
     * 屏蔽原版基于 {@code xo} 的行走动画测量，改由
     * {@link #fengliang$tickReplayWalkAnimation()} 统一推进。
     *
     * <p>{@code calculateEntityAnimation} 会在 {@code travel()} 末尾调用本方法；
     * 留着它就等于同一 tick 推两次，limbSwing 会回到「比真实快一倍」的另一个错误。
     */
    @Override
    protected void updateWalkAnimation(float limbSwingAmount) {
        // 空实现：见 {@link #fengliang$tickReplayWalkAnimation()}。
    }

    /**
     * 披风滞后坐标 / bob / walkDist 的每 tick 推进。
     *
     * <p>逐行对齐原版：{@code Player.tick()} 末尾那段 cloak 阻尼位移
     * （各轴夹 ±10 格、竖直夹 ±6 格，再按 0.25 追赶），以及
     * {@code Player.aiStep()} 里的 {@code bob += (min(0.1, 水平速度) - bob) * 0.4}。
     * {@code walkDist} 直接取 {@code walkAnimation.position()}，与原版同一个量。
     */
    private void fengliang$tickCloakLag() {
        this.fengliang$cloakXO = this.fengliang$cloakX;
        this.fengliang$cloakYO = this.fengliang$cloakY;
        this.fengliang$cloakZO = this.fengliang$cloakZ;

        double dx = this.getX() - this.fengliang$cloakX;
        double dy = this.getY() - this.fengliang$cloakY;
        double dz = this.getZ() - this.fengliang$cloakZ;
        if (dx > 10.0D) {
            this.fengliang$cloakX = this.getX() - 10.0D;
            dx = 10.0D;
        }
        if (dx < -10.0D) {
            this.fengliang$cloakX = this.getX() + 10.0D;
            dx = -10.0D;
        }
        if (dz > 10.0D) {
            this.fengliang$cloakZ = this.getZ() - 10.0D;
            dz = 10.0D;
        }
        if (dz < -10.0D) {
            this.fengliang$cloakZ = this.getZ() + 10.0D;
            dz = -10.0D;
        }
        if (dy > 6.0D) {
            this.fengliang$cloakY = this.getY() - 6.0D;
            dy = 6.0D;
        }
        if (dy < -6.0D) {
            this.fengliang$cloakY = this.getY() + 6.0D;
            dy = -6.0D;
        }
        this.fengliang$cloakX += dx * 0.25D;
        this.fengliang$cloakY += dy * 0.25D;
        this.fengliang$cloakZ += dz * 0.25D;

        this.fengliang$walkDistO = this.fengliang$walkDist;
        this.fengliang$walkDist = this.walkAnimation.position();
        this.fengliang$bobO = this.fengliang$bob;
        float horizontal = (float) this.getDeltaMovement().horizontalDistance();
        this.fengliang$bob += (Math.min(0.1F, horizontal) - this.fengliang$bob) * 0.4F;
    }

    // 供 PuppetCapeLayer 读取（它在 com.fengliang.client 包，拿不到包私有字段）。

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

    /**
     * 渲染取挥手进度的唯一入口：
     * {@code LivingEntityRenderer.render} 会写
     * {@code model.attackTime = getAttackAnim(entity, partialTick)}，而它的默认实现就是
     * 转调这里，所以覆写这一个方法就能同时覆盖模型攻击动画与第三方渲染。
     *
     * <p>取 {@code max(原版, 本地位移进度)}：原版进度来自真实 {@code swing()}，
     * 本地进度来自 {@code swingSeq} 脉冲 —— 动画包被动作类模组吞掉时，靠本地那一路兜住。
     */
    @Override
    public float getAttackAnim(float partialTick) {
        float vanilla = super.getAttackAnim(partialTick);
        if (!this.fengliang$replaySwingActive) {
            return vanilla;
        }
        float replay = (this.fengliang$replaySwingTicks + partialTick) / (float) REPLAY_SWING_TICKS;
        return Math.max(vanilla, Math.min(1.0F, replay));
    }

    /**
     * 把服务端下发的「这一帧录到的真实手部状态」翻译成原版状态。
     *
     * <p>与旧版只认 {@code WINDUP} 的做法相比，这里直接使用录制帧里的
     * {@code usingItem / activeHand / itemUseTimeLeft}：
     * <ul>
     *   <li>吃、喝、格挡、弓、弩、望远镜、号角、刷子、举刀、举雷 —— 手臂姿态全部与录制时一致；</li>
     *   <li>主手 / 副手都能正确抬起（旧版写死主手）；</li>
     *   <li>弓的拉弓进度用录制时的剩余使用 tick 还原。</li>
     * </ul>
     *
     * <p>状态每 tick 重设，因此丢包、重发、相位包晚到都会在下一 tick 自愈。
     */
    private void fengliang$applyReplayState() {
        if (!PerformerClientPuppetState.isFor(this.getId())) {
            this.fengliang$stopReplayUse();
            return;
        }

        /*
         * 先对齐装备槽，再对齐「使用中」状态：后者要用 getItemInHand(hand) 判断手上是否真有东西，
         * 顺序反了会出现「举着空气蓄力」的一帧。
         */
        this.fengliang$syncEquipmentFromVisual();

        /*
         * 姿态：pose 本身走原版同步（服务端 setPose 写 DATA_POSE，客户端 onSyncedDataUpdated
         * 会自己 refreshDimensions），这里只补两样原版同步拿不到的：
         * 坐姿开关（riding）与录制那一刻的真实碰撞箱。
         */
        this.setReplaySitting(PerformerClientPuppetState.sitting);
        this.setReplayDimensions(PerformerClientPuppetState.width,
                PerformerClientPuppetState.height, PerformerClientPuppetState.eyeHeight);

        boolean using = PerformerClientPuppetState.using;
        InteractionHand hand = PerformerPuppetS2CPayload.HAND_OFF.equals(PerformerClientPuppetState.activeHand)
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;
        /*
         * 直接写字段 + 标志位，而不是调 startUsingItem()：
         * startUsingItem() 里那句 setLivingEntityFlag(1, true) 被 !level().isClientSide 包着，
         * 客户端调用时标志位根本不会置上，于是 isUsingItem() 恒 false、
         * 渲染器的 armPose() 永远拿到 EMPTY，手臂照样不抬。
         * 位 1 = 正在使用，位 2 = 使用的是副手（getUsedItemHand 就是这么读的）。
         */
        ItemStack inHand = this.getItemInHand(hand);
        if (using && !inHand.isEmpty()) {
            this.useItem = inHand;
            this.useItemRemaining = Math.max(1, PerformerClientPuppetState.useTimeLeft);
            this.setLivingEntityFlag(1, true);
            this.setLivingEntityFlag(2, hand == InteractionHand.OFF_HAND);
        } else {
            this.fengliang$stopReplayUse();
        }

        /*
         * 挥动脉冲：原版挥手由 EntityAnimation 包驱动，正常不会丢；
         * 但回放体同时被每 tick 强制摆位置，个别客户端（或动作优化模组）可能吞掉动画包。
         * 服务端每记一次挥手就自增序号，这里无条件重起一次本地挥手并把序号对齐，
         * 渲染端再用 max(原版, 本地) 取进度，两条路任意一条生效就看得见挥动。
         */
        int seq = PerformerClientPuppetState.swingSeq;
        if (seq != this.fengliang$lastSwingSeq) {
            this.fengliang$lastSwingSeq = seq;
            /*
             * 这里<b>不能</b>调 this.swing(hand)。
             *
             * 服务端 puppet.swing(...) 本身已经通过原版 EntityAnimation 包在客户端挥过一次
             * （LivingEntity.handleEntityEvent 里的 swing），那条包和本模组的视觉包是两条独立通道，
             * 到达时刻可能差 1 tick。再在这里补一次 swing() 会把 swingTime 重新置 0，
             * 观感就是「同一挥手连挥两下」。
             *
             * 本地这一路只保留「位移进度」作为动画包被吞掉时的兜底：
             * 不碰 swingTime，只置进度计与挥哪只手，由 getAttackAnim 取 max(原版, 本地) 合并。
             */
            this.swingingArm = PerformerPuppetS2CPayload.HAND_OFF.equals(PerformerClientPuppetState.swingHand)
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND;
            this.fengliang$replaySwingTicks = 0;
            this.fengliang$replaySwingActive = true;
        }
    }

    /**
     * 把 S2C 视觉包里的 6 个装备槽按需写进本地槽位。
     *
     * <p>这是「手持物显示」的主通道。原版 {@code ClientboundSetEquipmentPacket} 只在装备
     * 变化时发一次，而皮套刚 {@code addFreshEntity} 的那一 tick 客户端还没创建实体
     * （{@code ServerLevel} 要到 tick 末尾才广播新实体），那一次包会被
     * {@code ClientPlayNetworking} 静默丢弃，于是客户端槽位永久为空 ——
     * {@code ItemInHandLayer} 拿到空气，枪、手雷、刀、开锁器、撬棍全部不显示。
     *
     * <p>视觉包每 tick 都会到达，因此这里做成差异比对：只有和当前槽位不一致时才写，
     * 不产生每 tick 的 {@code ItemStack} 分配，也不会打断物品的组件状态。
     * 丢包、晚到、乱序都会在下一 tick 自动纠回。
     */
    private void fengliang$syncEquipmentFromVisual() {
        // 一帧视觉包都没收到时，equipment 里只是 6 个空串 —— 拿它去对齐会把原版
        // 装备包刚写好的护甲与手持物全部清空。包没到就完全不碰槽位。
        if (!PerformerClientPuppetState.received) {
            return;
        }
        String[] ids = PerformerClientPuppetState.equipment;
        if (ids == null) {
            return;
        }
        EquipmentSlot[] order = PerformerClientPuppetState.EQUIPMENT_ORDER;
        if (this.fengliang$lastEquipmentIds == null) {
            /*
             * 首次对齐时不能把基线当成「全空」：那样第一个 tick 会把原版装备包
             * 已经写进来的物品当成「与期望不符」而清空。这里用当前槽位的真实内容
             * 作基线，只让后续真正发生变化的槽位被写入。
             */
            this.fengliang$lastEquipmentIds = new String[order.length];
            for (int i = 0; i < order.length; i++) {
                ItemStack cur = this.getItemBySlot(order[i]);
                this.fengliang$lastEquipmentIds[i] = cur.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(cur.getItem()).toString();
            }
        }
        for (int i = 0; i < order.length && i < ids.length; i++) {
            String id = ids[i] == null ? "" : ids[i];
            // 字符串没变就跳过：避免每 tick 6 次注册表查询与 ItemStack 分配。
            if (id.equals(this.fengliang$lastEquipmentIds[i])) {
                continue;
            }
            ItemStack wanted = fengliang$resolveItem(id);
            ItemStack current = this.getItemBySlot(order[i]);
            boolean same = current.isEmpty() && wanted.isEmpty()
                    || ItemStack.isSameItemSameComponents(current, wanted);
            if (!same) {
                this.setItemSlot(order[i], wanted);
            }
            this.fengliang$lastEquipmentIds[i] = id;
        }
    }

    private static ItemStack fengliang$resolveItem(String id) {
        if (id == null || id.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        var item = BuiltInRegistries.ITEM.get(key);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** 退出「使用中」状态：三个标志位与两个字段一起清，避免残留成僵尸使用态。 */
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
