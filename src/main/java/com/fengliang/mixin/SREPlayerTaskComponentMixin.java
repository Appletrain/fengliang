package com.fengliang.mixin;

import com.fengliang.IceCreamTracker;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import io.wifi.starrailexpress.game.GameConstants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 冰淇莉：每吃 2 个冰淇淋后，下一个普通任务强制为“上厕所”。
 */
@Mixin(SREPlayerTaskComponent.class)
public abstract class SREPlayerTaskComponentMixin {

    @Shadow
    public abstract Player getPlayer();

    @Inject(method = "generateTask", at = @At("HEAD"), cancellable = true)
    private void fengliang$forceToilet(CallbackInfoReturnable<SREPlayerTaskComponent.TrainTask> cir) {
        if (getPlayer() instanceof ServerPlayer player && IceCreamTracker.consumeToilet(player)) {
            cir.setReturnValue(new SREPlayerTaskComponent.ToiletTask(GameConstants.TOILET_TASK_DURATION));
        }
    }
}
