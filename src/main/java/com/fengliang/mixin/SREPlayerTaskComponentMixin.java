package com.fengliang.mixin;

import com.fengliang.IceCreamTracker;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import io.wifi.starrailexpress.game.GameConstants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Set;

/**
 * 冰淇莉：每吃 2 个冰淇淋后，下一个普通任务强制为“上厕所”。
 *
 * <p>注入 {@code generateTaskInternal} 并在消费计数前校验地图未禁用厕所任务、
 * 玩家当前尚未持有厕所任务且职业允许刷新厕所任务，避免越过狂躁症/禁用表或生成不可完成任务。
 */
@Mixin(SREPlayerTaskComponent.class)
public abstract class SREPlayerTaskComponentMixin {

    @Shadow
    @Final
    public Map<SREPlayerTaskComponent.Task, SREPlayerTaskComponent.TrainTask> tasks;

    @Shadow
    public abstract Player getPlayer();

    @Shadow
    private Set<String> getDisabledTasks() {
        throw new AssertionError();
    }

    @Inject(method = "generateTaskInternal", at = @At("HEAD"), cancellable = true)
    private void fengliang$forceToilet(CallbackInfoReturnable<SREPlayerTaskComponent.TrainTask> cir) {
        if (!(getPlayer() instanceof ServerPlayer player) || !IceCreamTracker.hasPendingToilet(player)) {
            return;
        }
        if (this.tasks != null && this.tasks.containsKey(SREPlayerTaskComponent.Task.TOILET)) {
            return;
        }
        Set<String> disabled = getDisabledTasks();
        if (disabled != null
                && (disabled.contains(SREPlayerTaskComponent.Task.TOILET.name())
                        || disabled.contains("toilet"))) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        SRERole role = game == null ? null : game.getRole(player);
        if (role != null && !role.canRefreshTask(player, SREPlayerTaskComponent.Task.TOILET)) {
            return;
        }
        if (IceCreamTracker.consumeToilet(player)) {
            cir.setReturnValue(new SREPlayerTaskComponent.ToiletTask(GameConstants.TOILET_TASK_DURATION));
        }
    }
}
