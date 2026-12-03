package com.fengliang.mixin.client;

import com.fengliang.PerformerPuppetEntity;
import com.fengliang.client.PerformerPuppetRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.agmas.noellesroles.client.renderer.PuppeteerBodyEntityRenderer;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把「本模组回放皮套」的渲染权从上游客串渲染器手里抢回来。
 *
 * <p><b>为什么需要它</b>：上游 {@code io.wifi.starrailexpress.mixin.client.EntityRendererDispatchMixin}
 * 在 {@code EntityRenderDispatcher.getRenderer}（{@code method_3953}）的 {@code HEAD} 上注入，
 * 只要 {@code entity instanceof PuppeteerBodyEntity} 就 {@code setReturnValue} 成上游自己的
 * {@link PuppeteerBodyEntityRenderer} 并取消原方法。它按 {@code skinProfile} 的粗细模型
 * 从静态表里取实例，<b>完全不查 {@code EntityRenderers} 注册表</b>。
 *
 * <p>于是 {@link PerformerPuppetRenderer} 自注册以来<b>一次都没被执行过</b>，表现为：
 * <ul>
 *   <li>手上物品不显示 —— 上游渲染器构造函数里<b>一个 {@code addLayer} 都没有</b>，
 *       人形是手写 {@code doRender} 画的，没有 {@code ItemInHandLayer}；</li>
 *   <li>刀蓄力不抬臂 —— 我们渲染器里的 {@code armPose()}（{@code SPEAR → THROW_SPEAR}）没跑，
 *       上游只设基础姿态；枪之所以会抬，是因为上游 {@code BipedEntityModelMixin} 按物品 tag
 *       注入的是 {@code HumanoidModel}，与渲染器无关；</li>
 *   <li>看不到挥手 —— 上游渲染器覆写的 {@code getAttackAnim} 恒 0，把实体上的进度吞掉；</li>
 *   <li>护甲反而正常 —— 上游 {@code doRender} 里自己画了护甲。</li>
 * </ul>
 *
 * <p><b>为什么不直接在自己的 mixin 里抢 {@code getRenderer}</b>：那是同一个 {@code HEAD}
 * 注入点上两个 {@code cancellable} 注入器互相抢先后，取决于 mixin 的应用顺序，
 * 结果不确定。改为在上游渲染器的 {@code render} 入口（只有它自己的注入器，不存在竞争）
 * 判定后取消并转交本模组渲染器，确定性最强。
 *
 * <p>保留继承 {@code PuppeteerBodyEntity} 的全部好处：上游 {@code RoleNameRenderer} 的
 * 伪装名 HUD、{@code InstinctManager} 高亮、枪/刀对皮套的命中判定、回合结束清理
 * 依然靠 {@code instanceof} 生效。
 */
@Mixin(PuppeteerBodyEntityRenderer.class)
public abstract class PuppeteerRendererDelegateMixin {

    /**
     * 上游渲染器入口。参数与上游 {@code render(PuppeteerBodyEntity, float, float,
     * PoseStack, MultiBufferSource, int)} 一一对应，不能多也不能少。
     *
     * <p>只拦本模组的 {@link PerformerPuppetEntity}：上游自己傀儡师用的皮套照旧走原逻辑。
     */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void fengliang$delegatePerformerPuppet(PuppeteerBodyEntity entity, float entityYaw,
            float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight,
            CallbackInfo ci) {
        if (!(entity instanceof PerformerPuppetEntity puppet)) {
            return;
        }
        PerformerPuppetRenderer renderer = PerformerPuppetRenderer.instance();
        if (renderer == null) {
            // 资源重载还没建出实例时退回上游渲染，至少不出黑块。
            return;
        }
        ci.cancel();
        renderer.render(puppet, entityYaw, partialTick, pose, buffer, packedLight);
    }
}
