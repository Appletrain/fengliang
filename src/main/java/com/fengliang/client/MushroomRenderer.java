package com.fengliang.client;

import com.fengliang.GrowingMushroomEntity;
import com.fengliang.MushroomConstants;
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
 * 成长中的蘑菇渲染：阶段 0 不显示且无地面阴影；阶段 1 显示为红色蘑菇；阶段 2 显示为绯红菌。
 */
public class MushroomRenderer extends EntityRenderer<GrowingMushroomEntity> {

    public MushroomRenderer(EntityRendererProvider.Context context) {
        super(context);
        // 阶段 0 须完全不可见，不在地板上留下黑影。
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(GrowingMushroomEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight) {
        int stage = entity.getStage();
        if (stage <= 0) {
            return;
        }
        BlockState state = stage >= MushroomConstants.MAX_STAGE
                ? Blocks.CRIMSON_FUNGUS.defaultBlockState()
                : Blocks.RED_MUSHROOM.defaultBlockState();
        poseStack.pushPose();
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, poseStack, buffer, packedLight,
                OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(GrowingMushroomEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
