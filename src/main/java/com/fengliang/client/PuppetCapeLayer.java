package com.fengliang.client;

import com.fengliang.PerformerPuppetEntity;
import com.fengliang.mixin.client.PlayerModelCloakAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

/**
 * 皮套的披风层。
 *
 * <p><b>为什么不直接用原版 {@code CapeLayer}</b>：它是
 * {@code RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>}，
 * 泛型写死成真实客户端玩家，皮套实体（{@code PerformerPuppetEntity}）根本塞不进去。
 * 所以这里把原版 {@code CapeLayer.render} 的数学<b>逐行搬过来</b>，
 * 只在「取皮肤」和「取摆动量」两处换成皮套自己的来源：
 * <ul>
 *   <li>皮肤：{@link PerformerPuppetRenderer#resolveSkin}，与身体同一份 {@link PlayerSkin}，
 *       取其中的 {@code capeTexture()}；伪装目标没披风就不画；</li>
 *   <li>摆动：皮套实体自行维护的 cloak 滞后坐标 / bob / walkDist
 *       （见 {@code PerformerPuppetEntity#fengliang$tickCloakLag}）。</li>
 * </ul>
 *
 * <p>原版的四个提前返回条件全部保留：不可见 → 不画；{@code capeTexture} 为空 → 不画；
 * 胸甲是鞘翅 → 不画（鞘翅有自己的渲染层）。
 *
 * <p>装 EMF 且资源包带 {@code player_cape.jem} 时走 {@link EmfCapeSupport} 那条分支：
 * 用 EMF 自己的披风模型 + EMF 自己的变换（180° Y 翻转、后移 2 像素、穿胸甲再 +1 像素），
 * 不再套原版摆动 —— 与 EMF 对真实玩家的处理保持一致。
 */
public final class PuppetCapeLayer
        extends RenderLayer<PerformerPuppetEntity, PlayerModel<PerformerPuppetEntity>> {

    public PuppetCapeLayer(RenderLayerParent<PerformerPuppetEntity,
            PlayerModel<PerformerPuppetEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light,
            @NotNull PerformerPuppetEntity entity, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(Items.ELYTRA)) {
            return;
        }
        PlayerSkin skin = PerformerPuppetRenderer.resolveSkin(entity);
        ResourceLocation capeTexture = skin.capeTexture();
        if (capeTexture == null) {
            return;
        }

        pose.pushPose();
        try {
            ModelPart emfCape = EmfCapeSupport.capePart();
            if (emfCape != null) {
                // EMF 分支：变换与 MixinCapeModels 完全一致，不套原版摆动。
                if (chest.is(ItemTags.CHEST_ARMOR)) {
                    pose.translate(0.0F, -0.0625F, 0.1875F);
                } else {
                    pose.translate(0.0F, 0.0F, 0.125F);
                }
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                emfCape.render(pose, buffer.getBuffer(RenderType.entitySolid(capeTexture)),
                        light, OverlayTexture.NO_OVERLAY);
                return;
            }

            applyVanillaSwing(entity, partialTick, pose);
            VertexConsumer vertices = buffer.getBuffer(RenderType.entitySolid(capeTexture));
            // 直接渲染 cloak 部件（等价于 renderCloak，但绕开 EMF 在该方法 HEAD 上的 cancel）。
            // 见 PlayerModelCloakAccessor 的注释：EMF 不认非 Player 实体，走 renderCloak
            // 会在「有 player_cape.jem」时把披风整片吞掉。
            PlayerModel<PerformerPuppetEntity> model = this.getParentModel();
            ((PlayerModelCloakAccessor) (Object) model).fengliang$cloak()
                    .render(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        } finally {
            pose.popPose();
        }
    }

    /**
     * 原版 {@code CapeLayer.render} 的摆动部分，一行不改地搬过来。
     *
     * <p>{@code dx / dy / dz} 是「cloak 滞后坐标」与「真实坐标」的插值差，
     * 正是这股差值让披风在跑动时向后甩、刹车时回摆；
     * {@code f7} 竖直抬升、{@code f8} 前后甩、{@code f9} 侧向扭，
     * 最后叠上 {@code walkDist} 的正弦踏步晃动与蹲姿 +25° 上翘。
     */
    private static void applyVanillaSwing(@NotNull PerformerPuppetEntity entity,
            float partialTick, @NotNull PoseStack pose) {
        pose.translate(0.0F, 0.0F, 0.125F);

        double dx = Mth.lerp(partialTick, entity.fengliang$cloakXO(), entity.fengliang$cloakX())
                - Mth.lerp(partialTick, entity.xo, entity.getX());
        double dy = Mth.lerp(partialTick, entity.fengliang$cloakYO(), entity.fengliang$cloakY())
                - Mth.lerp(partialTick, entity.yo, entity.getY());
        double dz = Mth.lerp(partialTick, entity.fengliang$cloakZO(), entity.fengliang$cloakZ())
                - Mth.lerp(partialTick, entity.zo, entity.getZ());

        float bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        double sin = Mth.sin(bodyRot * ((float) Math.PI / 180.0F));
        double cos = -Mth.cos(bodyRot * ((float) Math.PI / 180.0F));

        float vertical = Mth.clamp((float) dy * 10.0F, -6.0F, 32.0F);
        float forward = Mth.clamp((float) (dx * sin + dz * cos) * 100.0F, 0.0F, 150.0F);
        float sideways = Mth.clamp((float) (dx * cos - dz * sin) * 100.0F, -20.0F, 20.0F);
        if (forward < 0.0F) {
            forward = 0.0F;
        }

        float bob = Mth.lerp(partialTick, entity.fengliang$bobO(), entity.fengliang$bob());
        vertical += Mth.sin(Mth.lerp(partialTick,
                entity.fengliang$walkDistO(), entity.fengliang$walkDist()) * 6.0F) * 32.0F * bob;
        if (entity.isCrouching()) {
            vertical += 25.0F;
        }

        pose.mulPose(Axis.XP.rotationDegrees(6.0F + forward / 2.0F + vertical));
        pose.mulPose(Axis.ZP.rotationDegrees(sideways / 2.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - sideways / 2.0F));
    }
}
