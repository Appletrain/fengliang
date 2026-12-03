package com.fengliang.mixin.client;

import com.fengliang.PerformerPuppetEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让皮套按录制帧的坐姿摆腿。
 *
 * <p><b>为什么需要它</b>：{@code LivingEntityRenderer.render} 在 {@code setupAnim} 之前会写
 * {@code model.riding = entity.isPassenger()}，而皮套只是复刻轨迹、从不是真正的乘客，
 * 于是坐船 / 坐座位时双腿永远站直。
 *
 * <p><b>为什么不再用 PlayerModel 子类</b>：原做法是自写
 * {@code private static final class PuppetPlayerModel extends PlayerModel}，在
 * {@code setupAnim} 里先覆盖 {@code riding}。但皮套现在渲染的是
 * <b>从真人 {@code PlayerRenderer} 借来的那份 {@code PlayerModel}</b>
 * （见 {@code PerformerPuppetRenderer#borrowPlayerModel}），它不是我们的子类，
 * 被子类覆盖的方法根本不会执行。所以改成在 {@code PlayerModel.setupAnim} 入口统一拦截。
 *
 * <p><b>字段来源</b>：{@code riding} 声明在 {@code EntityModel} 上且是 {@code public}
 * （{@code HumanoidModel} / {@code PlayerModel} 都没有重新声明它），
 * 因此这里不用 {@code @Shadow}（它只解析目标类自身声明的成员），直接造型访问即可。
 *
 * <p>注入点取 {@code HEAD} 而不是 TAIL：{@code PlayerModel.setupAnim} 内部先做
 * {@code jacket/sleeve/pants/hat.copyFrom(...)} 再调 {@code super.setupAnim} 摆腿，
 * 只有在此之前写入 {@code riding}，腿才会按坐姿折叠。
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelRidingMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void fengliang$applyReplaySitting(LivingEntity entity, float limbSwing, float limbSwingAmount,
            float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof PerformerPuppetEntity puppet)) {
            return;
        }
        ((HumanoidModel<?>) (Object) this).riding = puppet.isReplaySitting();
    }
}
