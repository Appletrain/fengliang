package com.fengliang.mixin.client;

import com.fengliang.PerformerPuppetEntity;
import com.fengliang.client.PerformerPuppetRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 优先级 900（早于上游默认 1000 的 {@code EntityRendererDispatchMixin}）拦截
 * {@link EntityRenderDispatcher#getRenderer}，为 {@link PerformerPuppetEntity} 直接返回
 * {@link PerformerPuppetRenderer}，使蹲姿偏移、阴影半径与标准视锥剔除全部走原版管线。
 */
@Mixin(value = EntityRenderDispatcher.class, priority = 900)
public abstract class PuppeteerRendererDelegateMixin {

    @SuppressWarnings("unchecked")
    @Inject(method = "getRenderer", at = @At("HEAD"), cancellable = true)
    private <T extends Entity> void fengliang$selectPerformerPuppetRenderer(T entity,
            CallbackInfoReturnable<EntityRenderer<? super T>> cir) {
        if (entity instanceof PerformerPuppetEntity) {
            PerformerPuppetRenderer renderer = PerformerPuppetRenderer.instance();
            if (renderer != null) {
                cir.setReturnValue((EntityRenderer<? super T>) renderer);
            }
        }
    }
}
