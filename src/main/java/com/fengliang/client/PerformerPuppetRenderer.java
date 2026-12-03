package com.fengliang.client;

import com.fengliang.PerformerPuppetEntity;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.wifi.starrailexpress.client.util.ClientSkinCache;
import io.wifi.starrailexpress.content.item.api.SREItemProperties;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 表演者回放皮套的渲染器：真正的 {@link LivingEntityRenderer} + {@link PlayerModel}。
 *
 * <p>替换掉旧做法：旧版是 mixin 取消上游 {@code PuppeteerBodyEntityRenderer}，
 * 再临时造一个 {@code RemotePlayer} 交给 {@code EntityRenderDispatcher} 整人绘制。
 * 那套做法能出图，但假玩家不在世界里、不 tick，所以走路动画要手动推、挥击要用毫秒
 * 时间轴伪造、举械要 {@code startUsingItem} 假冒，命中盒与影子也对不上。
 *
 * <p>现在实体本身就是 {@link PerformerPuppetEntity}，由客户端正常 tick，于是：
 * <ul>
 *   <li>{@code walkAnimation} 由 {@code LivingEntity.aiStep} 自动推进，腿与空手摆臂自然；</li>
 *   <li>服务端 {@code puppet.swing(...)} 的广播会真正驱动 {@code attackAnim}，挥击回归原版 6 tick；</li>
 *   <li>护甲 / 手持物走标准 RenderLayer，位置由模型骨骼决定；</li>
 *   <li>影子、视锥剔除、{@code /kill} 清理都由原版管线负责。</li>
 * </ul>
 *
 * <p>与原版 {@code PlayerRenderer} 的差异只有三处，均在下方单独说明：
 * 手臂姿态要自己判定（原版是 private static）、皮肤与粗细模型要按伪装身份动态切换、
 * 头顶名交给上游 {@code RoleNameRenderer} 所以本渲染器一律不画名。
 */
public class PerformerPuppetRenderer
        extends LivingEntityRenderer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>> {

    /**
     * 本渲染器的全局唯一实例。
     *
     * <p>存在的唯一原因：上游 {@code EntityRendererDispatchMixin} 在
     * {@code EntityRenderDispatcher.getRenderer} 的 HEAD 上把任何
     * {@code instanceof PuppeteerBodyEntity} 的实体强行换成上游自己的
     * {@code PuppeteerBodyEntityRenderer}，注册表里这条映射根本不会被查询。
     * 因此 {@code PuppeteerRendererDelegateMixin} 需要拿到本实例，在上游渲染器的
     * {@code render} 入口处改调这里。
     *
     * <p>由 {@code EntityRendererRegistry.register} 的工厂在
     * {@code EntityRenderDispatcher.reload()} 时构造并写下，资源重载会刷新。
     */
    private static volatile PerformerPuppetRenderer instance;

    /** 原版 {@code PlayerRenderer} 使用的玩家模型缩放。 */
    private static final float VISUAL_SCALE = 0.9375F;
    /** 原版 {@code PlayerRenderer#getRenderOffset} 的蹲姿下移量。 */
    private static final Vec3 CROUCHING_OFFSET = new Vec3(0.0D, -0.125D, 0.0D);

    private final PlayerModel<PerformerPuppetEntity> wideModel;
    private final PlayerModel<PerformerPuppetEntity> slimModel;

    /*
     * 借自「真人玩家渲染器」的模型缓存，按皮肤粗细各一份。
     * 换世界时作废（模型属于旧世界的 EntityModelSet，资源重载后也不该继续用）。
     */
    private @Nullable PlayerModel<PerformerPuppetEntity> borrowedWide;
    private @Nullable PlayerModel<PerformerPuppetEntity> borrowedSlim;
    private @Nullable Level borrowedFrom;

    public PerformerPuppetRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        // 资源重载时 EntityRenderDispatcher.reload() 会重建本渲染器，EMF 也同时重烘焙模型，
        // 顺手让披风桥丢掉旧缓存，避免拿着重载前那份 ModelPart 画空气。
        EmfCapeSupport.invalidate();
        this.wideModel = this.getModel();
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);

        /*
         * 原版为经典 / 细手臂皮肤分别建一个 PlayerRenderer，各自带一套护甲模型。
         * 我们只有一个渲染器、按皮肤在两种模型间切换，所以护甲层也要两套（含手臂宽度），
         * 否则细手臂皮肤穿上护甲会变回四像素宽的手臂。
         */
        HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                HumanoidArmorModel<PerformerPuppetEntity>> wideArmor = new HumanoidArmorLayer<>(
                        this,
                        new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                        new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                        context.getModelManager());
        HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                HumanoidArmorModel<PerformerPuppetEntity>> slimArmor = new HumanoidArmorLayer<>(
                        this,
                        new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                        new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                        context.getModelManager());
        this.addLayer(new SkinTypeArmorLayer(wideArmor, slimArmor));
        // 持物层：刀 / 枪 / 手雷 / 球棒真正挂在手上并跟随手臂骨骼。
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        // 披风层：与真人一致（含 EMF 的 player_cape.jem 自定义披风）。
        this.addLayer(new PuppetCapeLayer(this));
        // 头饰层：南瓜、龙头这类「戴在头上」的方块物品。
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));

        // 供 PuppeteerRendererDelegateMixin 取用：上游把渲染器劫持走了，只能从这里回跳。
        instance = this;
    }

    /**
     * 取全局实例；客户端资源重载尚未完成时为 {@code null}，调用方须自行退回上游渲染。
     */
    public static PerformerPuppetRenderer instance() {
        return instance;
    }

    @Override
    public void render(@NotNull PerformerPuppetEntity entity, float entityYaw, float partialTick,
            @NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light) {
        this.model = this.sharedModel(resolveSkin(entity).model() == PlayerSkin.Model.SLIM);
        this.applyArmPoses(entity);
        super.render(entity, entityYaw, partialTick, pose, buffer, light);
    }

    /**
     * 本帧该用哪份玩家模型：优先「真人正在用的那一份」，拿不到才用自己烘的。
     *
     * <p><b>为什么去借真人的模型，而不是自己 {@code bakeLayer} 一份</b>：
     * 资源包的立体皮肤层（帽子/外套/袖口/裤腿的厚度）与全套 CEM 动画，都挂在
     * {@code ModelLayers.PLAYER} 烘焙出来的那份模型上，而那份模型由 EMF
     * 在 {@code EntityModelSet.bakeLayer} 的 RETURN 处替换成自己的
     * {@code EMFModelPartRoot}。自己去烘虽然走的也是同一条路，但只要中间任何一环
     * （EMF 的层创建次数上限、资源重载时序、另一份实例的 variant 状态）出偏差，
     * 拿到的就是原版扁平模型——表现正好是「皮套和没装皮肤层的玩家一样」。
     *
     * <p>直接借真人那份实例，等于<b>绕过整条烘焙链</b>：真人是什么模型，皮套就是什么模型，
     * 不依赖任何 EMF 内部状态。共用一个模型是原版常态——原版所有同皮肤粗细的玩家
     * 本来就共用 {@code EntityRenderDispatcher.playerRenderers} 里的同一个
     * {@code PlayerRenderer} 和同一个 {@code PlayerModel}，所以这里不会引入新问题：
     * 每帧 {@code selectPlayerModel} 与 {@code setupAnim} 都会把姿态重设一遍。
     */
    private PlayerModel<PerformerPuppetEntity> sharedModel(boolean slim) {
        PlayerModel<PerformerPuppetEntity> borrowed = this.borrowedModel(slim);
        if (borrowed != null) {
            return borrowed;
        }
        return slim ? this.slimModel : this.wideModel;
    }

    private @Nullable PlayerModel<PerformerPuppetEntity> borrowedModel(boolean slim) {
        Minecraft minecraft = Minecraft.getInstance();
        // 换世界（含退出到主菜单、重连服务器）后原世界那份模型已经不该再用，重新借。
        if (minecraft.level != this.borrowedFrom) {
            this.borrowedFrom = minecraft.level;
            this.borrowedWide = null;
            this.borrowedSlim = null;
        }
        PlayerModel<PerformerPuppetEntity> cached = slim ? this.borrowedSlim : this.borrowedWide;
        if (cached != null) {
            return cached;
        }
        cached = borrowPlayerModel(slim);
        if (slim) {
            this.borrowedSlim = cached;
        } else {
            this.borrowedWide = cached;
        }
        return cached;
    }

    /**
     * 从世界里挑一个皮肤粗细相同的真人，把他渲染器当前那份 {@link PlayerModel} 借过来。
     *
     * <p>{@code EntityRenderDispatcher.getRenderer} 对 {@code AbstractClientPlayer} 的分支是
     * 按 {@code getSkin().model()} 去 {@code playerRenderers} 取实例，所以这里必须挑皮肤
     * 类型匹配的玩家，否则会拿到另一套粗细的几何。没有匹配的玩家时返回 {@code null}
     * （单人 / 全场同一种皮肤），调用方退回自己烘的那份。
     */
    @SuppressWarnings("unchecked")
    private static @Nullable PlayerModel<PerformerPuppetEntity> borrowPlayerModel(boolean slim) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        PlayerSkin.Model wanted = slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE;
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (player.getSkin().model() != wanted) {
                continue;
            }
            EntityRenderer<?> renderer = minecraft.getEntityRenderDispatcher().getRenderer(player);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                // PlayerModel 本身不携带实体类型状态，T 只出现在 setupAnim 的签名上，
                // 所以这里换成皮套的泛型是安全的（擦除后同为 LivingEntity）。
                return (PlayerModel<PerformerPuppetEntity>) (PlayerModel<?>) playerRenderer.getModel();
            }
        }
        return null;
    }

    /**
     * 复刻原版 {@code PlayerRenderer#setModelPose} 的关键部分。
     *
     * <p>必须自己做的原因：
     * <ul>
     *   <li>{@code PlayerModel.crouching} 只在 {@code PlayerRenderer} 内部被赋值，
     *       {@code LivingEntityRenderer.render} 不会写它，不设就永远不蹲；</li>
     *   <li>手臂姿态由 {@code PlayerRenderer} 的私有方法 {@code getArmPose} 决定，
     *       我们的实体不是 {@code AbstractClientPlayer}，取不到。</li>
     * </ul>
     */
    private void applyArmPoses(@NotNull PerformerPuppetEntity entity) {
        PlayerModel<PerformerPuppetEntity> model = this.getModel();
        model.setAllVisible(true);
        model.crouching = entity.isCrouching();

        HumanoidModel.ArmPose mainPose = armPose(entity, InteractionHand.MAIN_HAND);
        HumanoidModel.ArmPose offPose = armPose(entity, InteractionHand.OFF_HAND);
        if (mainPose.isTwoHanded()) {
            offPose = entity.getOffhandItem().isEmpty()
                    ? HumanoidModel.ArmPose.EMPTY
                    : HumanoidModel.ArmPose.ITEM;
        }
        if (entity.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = mainPose;
            model.leftArmPose = offPose;
        } else {
            model.rightArmPose = offPose;
            model.leftArmPose = mainPose;
        }
    }

    /**
     * 手臂姿态判定，对齐「真人在这套上游里的实际观感」：
     *
     * <ul>
     *   <li><b>使用中</b>（刀 {@code SPEAR}、手雷 {@code BOW} 的真实蓄力窗口）：走原版
     *       {@code THROW_SPEAR} / {@code BOW_AND_ARROW}，与真人按下按键时一致；</li>
     *   <li><b>枪</b>：不需要这里处理。上游 {@code BipedEntityModelMixin} 注入在
     *       {@code HumanoidModel.poseRightArm}，对所有模型生效，只要手上是枪就自动举枪；</li>
     *   <li><b>球棒</b>：上游那条判定写在 {@code PlayerRenderer} 的私有 {@code getArmPose} 里
     *       （{@code HELD_LIKE_BAT_ITEMS} 标签或 {@code HeldLikeBat} 接口 → {@code CROSSBOW_CHARGE}），
     *       只对真实玩家生效，所以这里补一份同样的判定。</li>
     * </ul>
     */
    private static HumanoidModel.ArmPose armPose(@NotNull PerformerPuppetEntity entity,
            @NotNull InteractionHand hand) {
        ItemStack stack = entity.getItemInHand(hand);
        if (stack.isEmpty()) {
            return HumanoidModel.ArmPose.EMPTY;
        }
        if (entity.isUsingItem() && entity.getUsedItemHand() == hand) {
            UseAnim anim = stack.getUseAnimation();
            switch (anim) {
                case BLOCK -> {
                    return HumanoidModel.ArmPose.BLOCK;
                }
                case BOW -> {
                    return HumanoidModel.ArmPose.BOW_AND_ARROW;
                }
                case SPEAR -> {
                    return HumanoidModel.ArmPose.THROW_SPEAR;
                }
                case CROSSBOW -> {
                    return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                }
                case SPYGLASS -> {
                    return HumanoidModel.ArmPose.SPYGLASS;
                }
                case TOOT_HORN -> {
                    return HumanoidModel.ArmPose.TOOT_HORN;
                }
                case BRUSH -> {
                    return HumanoidModel.ArmPose.BRUSH;
                }
                default -> {
                }
            }
        }
        if (!entity.swinging && stack.is(Items.CROSSBOW) && CrossbowItem.isCharged(stack)) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        if (stack.is(TMMItemTags.HELD_LIKE_BAT_ITEMS)
                || stack.getItem() instanceof SREItemProperties.HeldLikeBat) {
            return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
        }
        return HumanoidModel.ArmPose.ITEM;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull PerformerPuppetEntity entity) {
        return resolveSkin(entity).texture();
    }

    /**
     * 皮肤解析：皮套的 {@code ownerUuid} 在服务端被 {@code setOwner(伪装玩家)} 写成了伪装身份，
     * 所以这里按它查客户端皮肤缓存，拿到的就是伪装目标的皮肤 + 粗细模型。
     *
     * <p>顺序：Tab 列表皮肤缓存 → 服务端下发的 {@code skinProfile} 快照 →
     * 原版默认皮肤。第三档保证任何情况下都不会去渲染一张不存在的贴图。
     */
    /**
     * 皮肤解析：皮套的 {@code ownerUuid} 在服务端被 {@code setOwner(伪装玩家)} 写成了伪装身份，
     * 所以这里按它查客户端皮肤缓存，拿到的就是伪装目标的皮肤 + 粗细模型。
     *
     * <p>顺序：Tab 列表皮肤缓存 → 服务端下发的 {@code skinProfile} 快照 →
     * 原版默认皮肤。第三档保证任何情况下都不会去渲染一张不存在的贴图。
     *
     * <p><b>为什么是 static</b>：披风层（{@link PuppetCapeLayer}）也要用同一份皮肤，
     * 否则会出现「身体是 A 的皮、披风是 B 的披风」。披风取的是其中的 {@code capeTexture()}。
     */
    static PlayerSkin resolveSkin(@NotNull PerformerPuppetEntity entity) {
        UUID ownerUuid = entity.getOwnerUuid().orElse(null);
        if (ownerUuid != null) {
            PlayerInfo info = ClientSkinCache.getCachedPlayerInfo(ownerUuid);
            if (info != null) {
                return info.getSkin();
            }
        }
        GameProfile profile = entity.getSkinProfile();
        if (profile != null) {
            try {
                return Minecraft.getInstance().getSkinManager().getInsecureSkin(profile);
            } catch (RuntimeException ignored) {
                // 贴图未就绪或档案缺少 textures 属性时退回默认皮肤。
            }
        }
        return DefaultPlayerSkin.get(entity.getUUID());
    }

    /** 原版玩家的 0.9375 缩放，与真人完全一致，脚底不高不低。 */
    @Override
    protected void scale(@NotNull PerformerPuppetEntity entity, @NotNull PoseStack pose, float partialTick) {
        pose.scale(VISUAL_SCALE, VISUAL_SCALE, VISUAL_SCALE);
    }

    /**
     * 蹲姿整体下移 1/8 格。
     *
     * <p>{@code PlayerModel} 的蹲姿会把双腿抬离地面，原版 {@code PlayerRenderer} 用这个位移
     * 抵消，缺了它皮套一蹲就会「悬浮」。
     */
    @Override
    public @NotNull Vec3 getRenderOffset(@NotNull PerformerPuppetEntity entity, float partialTick) {
        return entity.isCrouching() ? CROUCHING_OFFSET : Vec3.ZERO;
    }

    /**
     * 游泳 / 爬行的身体旋转。
     *
     * <p><b>为什么必须自己写</b>：原版这段数学只存在于 {@code PlayerRenderer.setupRotations}
     * 的游泳分支里；{@code LivingEntityRenderer.setupRotations} 只有「颤抖 / 死亡 / 旋转攻击 /
     * 睡觉 / 倒吊」，<b>完全没有 SWIMMING 分支</b>。皮套的父渲染器正是后者，所以不加这段，
     * 皮套「游泳」时就是竖直站着摆手脚——四肢姿态由 {@code swimAmount} 驱动是对的，
     * 但整个身体没有趴下去。
     *
     * <p>公式逐行照抄原版：先把 {@code swimAmount} 从 0 平滑到目标角，
     * 在水里目标角是 {@code -90 - 俯仰}（跟着视线抬头/低头），不在水里（爬行）固定 {@code -90}；
     * {@code isVisuallySwimming()} 时再下移 1 格、后移 0.3 格，把模型对准碰撞箱中心。
     */
    @Override
    protected void setupRotations(@NotNull PerformerPuppetEntity entity, @NotNull PoseStack pose,
            float ageInTicks, float rotationYaw, float partialTick, float scale) {
        super.setupRotations(entity, pose, ageInTicks, rotationYaw, partialTick, scale);
        float swim = entity.getSwimAmount(partialTick);
        if (swim <= 0.0F) {
            return;
        }
        float target = entity.isInWater() ? -90.0F - entity.getXRot() : -90.0F;
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swim, 0.0F, target)));
        if (entity.isVisuallySwimming()) {
            pose.translate(0.0F, -1.0F, 0.3F);
        }
    }

    /*
     * 坐姿（{@code model.riding}）不再由渲染器里的 PlayerModel 子类负责。
     *
     * 原做法是 {@code private static final class PuppetPlayerModel extends PlayerModel}，
     * 在 {@code setupAnim} 里先写 {@code this.riding = entity.isReplaySitting()}。
     * 但现在实际渲染用的是<b>从真人渲染器借来的那份 {@code PlayerModel}</b>（见
     * {@link #borrowPlayerModel}），它不是我们的子类，被子类覆盖的方法不会执行。
     * 所以这段逻辑改由 {@code mixin/client/PlayerModelRidingMixin} 承担：
     * 在 {@code PlayerModel.setupAnim} 的 HEAD 上，只要实体是皮套就写一次 {@code riding}，
     * 对「借来的模型」和「自己烘的模型」一视同仁。
     */

    /**
     * 头顶名一律不画。
     *
     * <p>皮套的伪装名由上游 {@code RoleNameRenderer.renderHud} 绘制（它认
     * {@code instanceof PuppeteerBodyEntity} 并触发 {@code OnRenderRoleName.RENDER_PUPPETEER}），
     * 我们在这里再画一次就会重名。
     */
    @Override
    protected boolean shouldShowName(@NotNull PerformerPuppetEntity entity) {
        return false;
    }

    /**
     * 经典 / 细手臂两套护甲层之间按当前模型切换。
     *
     * <p>两个 {@code HumanoidArmorLayer} 的 parent 都是本渲染器，所以它们内部的
     * {@code getParentModel()} 拿到的永远是本帧选中的那个模型，骨骼状态天然一致，
     * 这里只负责挑「内/外护甲用哪套几何体」。
     */
    private final class SkinTypeArmorLayer
            extends RenderLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>> {

        private final HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                HumanoidArmorModel<PerformerPuppetEntity>> wideArmor;
        private final HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                HumanoidArmorModel<PerformerPuppetEntity>> slimArmor;

        private SkinTypeArmorLayer(
                HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                        HumanoidArmorModel<PerformerPuppetEntity>> wideArmor,
                HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                        HumanoidArmorModel<PerformerPuppetEntity>> slimArmor) {
            super(PerformerPuppetRenderer.this);
            this.wideArmor = wideArmor;
            this.slimArmor = slimArmor;
        }

        @Override
        public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light,
                @NotNull PerformerPuppetEntity entity, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            HumanoidArmorLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>,
                    HumanoidArmorModel<PerformerPuppetEntity>> armor =
                    PerformerPuppetRenderer.this.model == PerformerPuppetRenderer.this.slimModel
                            ? this.slimArmor
                            : this.wideArmor;
            armor.render(pose, buffer, light, entity,
                    limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
        }
    }
}
