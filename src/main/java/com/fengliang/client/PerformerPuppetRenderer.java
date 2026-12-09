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

import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * 表演者回放皮套的渲染器：{@link LivingEntityRenderer} + {@link PlayerModel}。
 *
 * <p>配合优先级 900 的 {@code EntityRenderDispatcher} 拦截直接返回本渲染器，
 * 保证下蹲偏移、阴影半径与标准视锥剔除全部由原版渲染管线正确执行；
 * 使用 {@code currentSlim} 布尔位选择纤细/宽臂护甲，并在 {@code finally} 中恢复借用模型的 {@code riding} 位。
 */
public class PerformerPuppetRenderer
        extends LivingEntityRenderer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>> {

    private static volatile PerformerPuppetRenderer instance;

    private static final float VISUAL_SCALE = 0.9375F;
    private static final Vec3 CROUCHING_OFFSET = new Vec3(0.0D, -0.125D, 0.0D);

    private final PlayerModel<PerformerPuppetEntity> wideModel;
    private final PlayerModel<PerformerPuppetEntity> slimModel;
    private boolean currentSlim;

    private @Nullable PlayerModel<PerformerPuppetEntity> borrowedWide;
    private @Nullable PlayerModel<PerformerPuppetEntity> borrowedSlim;
    private WeakReference<Level> borrowedFrom = new WeakReference<>(null);

    public PerformerPuppetRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        EmfCapeSupport.invalidate();
        this.wideModel = this.getModel();
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);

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
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.addLayer(new PuppetCapeLayer(this));
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));

        instance = this;
    }

    public static @Nullable PerformerPuppetRenderer instance() {
        return instance;
    }

    /** 断线 / 切世界时清空借用模型缓存，避免持有已卸载 {@code ClientLevel} 引用。 */
    public static void clearBorrowedCache() {
        PerformerPuppetRenderer current = instance;
        if (current != null) {
            current.borrowedFrom = new WeakReference<>(null);
            current.borrowedWide = null;
            current.borrowedSlim = null;
        }
    }

    @Override
    public void render(@NotNull PerformerPuppetEntity entity, float entityYaw, float partialTick,
            @NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light) {
        boolean slim = resolveSkin(entity).model() == PlayerSkin.Model.SLIM;
        this.currentSlim = slim;
        this.model = this.sharedModel(slim);
        this.applyArmPoses(entity);
        try {
            super.render(entity, entityYaw, partialTick, pose, buffer, light);
        } finally {
            // 防止共享 PlayerModel 的 riding/crouching 标志污染本地玩家第一人称手部渲染。
            this.model.riding = false;
            this.model.crouching = false;
        }
    }

    private PlayerModel<PerformerPuppetEntity> sharedModel(boolean slim) {
        PlayerModel<PerformerPuppetEntity> borrowed = this.borrowedModel(slim);
        if (borrowed != null) {
            return borrowed;
        }
        return slim ? this.slimModel : this.wideModel;
    }

    private @Nullable PlayerModel<PerformerPuppetEntity> borrowedModel(boolean slim) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != this.borrowedFrom.get()) {
            this.borrowedFrom = new WeakReference<>(minecraft.level);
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
                return (PlayerModel<PerformerPuppetEntity>) (PlayerModel<?>) playerRenderer.getModel();
            }
        }
        return null;
    }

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
     * 皮肤解析（供身体与 {@link PuppetCapeLayer} 复用）：
     * Tab 列表皮肤缓存 → 服务端下发的 {@code skinProfile} 快照 → 原版默认皮肤。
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

    @Override
    protected void scale(@NotNull PerformerPuppetEntity entity, @NotNull PoseStack pose, float partialTick) {
        pose.scale(VISUAL_SCALE, VISUAL_SCALE, VISUAL_SCALE);
    }

    @Override
    public @NotNull Vec3 getRenderOffset(@NotNull PerformerPuppetEntity entity, float partialTick) {
        return entity.isCrouching() ? CROUCHING_OFFSET : Vec3.ZERO;
    }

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

    @Override
    protected boolean shouldShowName(@NotNull PerformerPuppetEntity entity) {
        return false;
    }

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
                    PerformerPuppetRenderer.this.currentSlim ? this.slimArmor : this.wideArmor;
            armor.render(pose, buffer, light, entity,
                    limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
        }
    }
}
