package com.fengliang.mixin;

import com.fengliang.AmnesiaModifier;
import com.fengliang.AmnesiaRotationMath;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent.Task;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.scene.SceneTaskManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;

/**
 * 词条「健忘症」：任务存在 90 秒后强制轮换，且新任务不能与刚被换下的任务相同。
 *
 * <p>使用 {@link WrapOperation} 在洗牌前等比缩放剩余候选权重，避免破坏原有权重总和
 * 或在仅剩单个任务时返回 {@code null}。
 */
@Mixin(SREPlayerTaskComponent.class)
public abstract class AmnesiaTaskRotationMixin {

    private static final int ROTATION_TICKS = 90 * 20;
    private static final int ROTATION_CHECK_INTERVAL_TICKS = 20;

    @Inject(method = "serverTick", at = @At("HEAD"))
    private void fengliang$rotateAfter90s(CallbackInfo ci) {
        SREPlayerTaskComponent self = (SREPlayerTaskComponent) (Object) this;
        if (self.currentTaskAge < ROTATION_TICKS || self.tasks.isEmpty()) {
            return;
        }
        if (!(self.getPlayer() instanceof ServerPlayer player)
                || player.level().getGameTime() % ROTATION_CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        if (!AmnesiaModifier.hasModifier(player)) {
            return;
        }

        Task oldTask = self.tasks.keySet().iterator().next();
        AmnesiaModifier.beginRotation(player, oldTask);

        self.tasks.clear();
        self.parallelTaskTypes.clear();
        self.parallelTaskGenerated = false;
        self.currentTaskAge = 0;
        self.nextTaskTimer = 0;
        SceneTaskManager.clear(player);
        self.sync();
    }

    @SuppressWarnings("unchecked")
    @WrapOperation(
            method = "generateTaskInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"))
    private void fengliang$excludeForbiddenTask(List<?> rawEntries, Operation<Void> original) {
        SREPlayerTaskComponent self = (SREPlayerTaskComponent) (Object) this;
        Player player = self.getPlayer();
        Task forbidden = player == null ? null : AmnesiaModifier.forbidden(player.getUUID());
        boolean reweighted = false;
        if (forbidden != null) {
            List<Map.Entry<Task, Float>> entries = (List<Map.Entry<Task, Float>>) rawEntries;
            reweighted = AmnesiaRotationMath.excludeAndReweight(entries, forbidden);
        }
        original.call(rawEntries);
        if (reweighted) {
            List<Map.Entry<Task, Float>> entries = (List<Map.Entry<Task, Float>>) rawEntries;
            AmnesiaRotationMath.padLastEntry(entries);
        }
    }

    @Inject(method = "generateTask", at = @At("RETURN"))
    private void fengliang$clearRotationState(CallbackInfoReturnable<SREPlayerTaskComponent.TrainTask> cir) {
        SREPlayerTaskComponent self = (SREPlayerTaskComponent) (Object) this;
        Player player = self.getPlayer();
        if (player != null) {
            AmnesiaModifier.endRotation(player.getUUID());
        }
    }
}
