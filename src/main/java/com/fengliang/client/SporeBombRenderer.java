package com.fengliang.client;

import com.fengliang.SporeBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 孢子菇（种下的棕蘑菇地雷）渲染。
 *
 * <p>用户 2026-12-02：「种下的孢子菇也采用实体，按照棕色蘑菇的实体来（手持与种下不一致
 * 也没关系）」—— 手持图标仍是红色蘑菇，<b>种下的那朵一律画成原版棕色蘑菇</b>，
 * 让它混在普通蘑菇里不容易被一眼认出是地雷。
 */
public class SporeBombRenderer extends EntityRenderer<SporeBombEntity> {

    public SporeBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.2F;
    }

    @Override
    public void render(SporeBombEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight) {
        BlockState state = Blocks.BROWN_MUSHROOM.defaultBlockState();
        poseStack.pushPose();
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        poseStack.scale(0.8F, 0.8F, 0.8F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, poseStack, buffer, packedLight,
                OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SporeBombEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
