package com.fengliang.client;

import com.fengliang.GrowingMushroomEntity;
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
 * 成长中的蘑菇渲染：直接借用原版方块模型。
 *
 * <p>用户 2026-12-01 口径：阶段 1（ang 0）不显示；阶段 2 显示为红色蘑菇；
 * 阶段 3 显示为绯红菌。这里用 {@code BlockRenderDispatcher.renderSingleBlock}
 * 渲染对应原版方块，不需要额外贴图资源。
 */
public class MushroomRenderer extends EntityRenderer<GrowingMushroomEntity> {

    public MushroomRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.2F;
    }

    @Override
    public void render(GrowingMushroomEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight) {
        int stage = entity.getStage();
        if (stage <= 0) {
            return;
        }
        BlockState state = stage >= 2
                ? Blocks.CRIMSON_FUNGUS.defaultBlockState()
                : Blocks.RED_MUSHROOM.defaultBlockState();
        poseStack.pushPose();
        // 方块模型以 (0.5, 0, 0.5) 为原点，实体原点是脚下中心，平移半个方块对齐。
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
