package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在「松手」的<b>第一瞬间</b>录制长按类武器的动作。
 *
 * <p>旧实现挂在 {@code ServerGamePacketListenerImpl.handlePlayerAction} 的 RETURN，
 * 也就是服务端把 {@code RELEASE_USE_ITEM} 处理完、物品的 {@code releaseUsing} 已经跑过之后。
 * 上游 {@code GrenadeItem.releaseUsing} 会先把主手的手雷 {@code shrink(1)} 消耗掉，
 * 于是那一刻 {@code getMainHandItem()} 已经是空栈，{@code is(GRENADE)} 判定失败 ——
 * 手雷动作从来没有被录进录像，回放自然「既没有手雷、也没有投掷声与爆炸声」。
 *
 * <p>本 mixin 注入 {@code LivingEntity.releaseUsingItem()} 的 HEAD：此时
 * {@code useItem} 字段还没被清、物品也还没被消耗，{@code getUseItem()} 拿到的就是
 * 玩家真正松手时手里的那件东西，与真人操作完全同一时刻。
 *
 * <p>只处理服务端玩家：客户端也会走这个方法，但那边没有 CCA 组件，判空后自然返回。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityReleaseUseMixin {

    @Inject(method = "releaseUsingItem", at = @At("HEAD"))
    private void fengliang$recordReleaseUse(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        ItemStack using = self.getUseItem();
        if (using.isEmpty()) {
            return;
        }
        PerformerServerHooks.recordReleaseUse(player, using);
    }
}
