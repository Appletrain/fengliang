package com.fengliang.mixin.client;

import com.fengliang.RollerSkaterProvider;
import com.fengliang.client.RollerSkaterClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 旱冰运动员的被动「所有材质的地面都像冰一样滑」。
 *
 * <p>为什么必须写在客户端：玩家移动由客户端权威计算，{@code LivingEntity.travel}
 * 里读的 {@code Block#getFriction()} 只影响本地位移；服务端改不了，也不需要改
 * （速度不会超过正常冰面，不触发任何校验）。
 *
 * <p>为什么只拦 {@code travel} 里那一次调用：{@code Block#getFriction()} 没有实体参数，
 * 全局改会把同客户端上所有生物 / 玩家一起改滑 —— 这里只在 {@code this} 是本地旱冰运动员时替换返回值。
 *
 * <p><b>为什么改摩擦值而不是 {@code travel} 里那个 0.91 常量</b>：carpet 的
 * {@code LivingEntity_creativeFlyMixin} 已经用
 * {@code @ModifyConstant(floatValue = 0.91F, expect = 2)} 占住了它。再注册一个
 * {@code @ModifyConstant} 会 conflict 并被跳过（1.0.0 曾因此在启动时直接崩服），
 * 抢优先级则会让 carpet 扫不到而它自己崩溃。所以改为抬高摩擦反推：
 * {@code 1.0879 × 0.91 = 0.99}，每 tick 保留 99%，效果等价且与任何模组零冲突。
 *
 * <p>副作用：摩擦值同时用于「移动阻力」与 {@code getFrictionInfluencedSpeed} 的起步加速，
 * 抬到 1.0879 后起步比原来再慢约 25% —— 正是角色描述要的「冰面起步慢半拍」。
 */
@Mixin(LivingEntity.class)
public abstract class RollerSkaterFrictionMixin {

    @WrapOperation(method = "travel",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;getFriction()F"))
    private float fengliang$rollerSkaterFriction(Block block, Operation<Float> original) {
        if ((Object) this instanceof LocalPlayer player && RollerSkaterClient.isLocalActive(player)) {
            return RollerSkaterProvider.GLIDE_FRICTION;
        }
        return original.call(block);
    }
}
