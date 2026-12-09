package com.fengliang.mixin;

import com.fengliang.PerformerServerHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在「松手」的第一瞬间使用原版权威剩余使用 tick 计算真实蓄力时长，录制长按类武器动作。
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
        int chargeTicks = Math.max(0, using.getUseDuration(self) - self.getUseItemRemainingTicks());
        InteractionHand hand = self.getUsedItemHand();
        PerformerServerHooks.recordReleaseUse(player, using, hand, chargeTicks);
    }
}
