package com.fengliang.mixin;

import com.fengliang.AmnesiaModifier;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent.Task;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.scene.SceneTaskManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 词条「健忘症」：任务存在 90 秒后强制轮换，且新任务不能与刚被换下的任务相同。
 *
 * <p>轮换发生在任务组件自己的 serverTick 里，只会在任务存在 90 秒后触发；
 * 新任务生成时通过候选列表排除旧任务类型，不额外扫描全服玩家。
 */
@Mixin(SREPlayerTaskComponent.class)
public abstract class AmnesiaTaskRotationMixin {

    private static final int ROTATION_TICKS = 90 * 20;
    /** 轮换检查降频到每 1 秒一次，最多延后 1 秒触发，不影响 90 秒阈值本身。 */
    private static final int ROTATION_CHECK_INTERVAL_TICKS = 20;

    @Inject(method = "serverTick", at = @At("HEAD"))
    private void fengliang$rotateAfter90s(CallbackInfo ci) {
        SREPlayerTaskComponent self = (SREPlayerTaskComponent) (Object) this;
        if (self.currentTaskAge < ROTATION_TICKS || self.tasks.isEmpty()) {
            return;
        }
        // 先用游戏时间取模做最便宜的降频判断，再查词条与玩家状态。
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

    /**
     * 生成候选任务时排除刚被换下的类型，保证轮换结果不与旧任务相同。
     *
     * <p>{@code require = 0}：这里 redirect 的是 JDK 的 {@code Collections.shuffle(List)}，
     * 上游哪天换成 {@code shuffle(List, Random)} 或 {@code list.sort(...)}，注入会失配。
     * 失配时最多「健忘症换到同一个任务」（功能降级），不该让类转换失败把整个游戏拉崩。
     */
    @Redirect(
            method = "generateTaskInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"),
            require = 0)
    private void fengliang$excludeForbiddenTask(List<Map.Entry<Task, Float>> entries) {
        SREPlayerTaskComponent self = (SREPlayerTaskComponent) (Object) this;
        Task forbidden = AmnesiaModifier.forbidden(self.getPlayer().getUUID());
        if (forbidden != null) {
            entries.removeIf(entry -> entry.getKey() == forbidden);
        }
        Collections.shuffle(entries);
    }

    /**
     * 无论是否生成成功，都结束本次轮换的排除状态，避免影响后续普通刷新。
     */
    @Inject(method = "generateTask", at = @At("RETURN"))
    private void fengliang$clearRotationState(CallbackInfoReturnable<SREPlayerTaskComponent.TrainTask> cir) {
        SREPlayerTaskComponent self = (SREPlayerTaskComponent) (Object) this;
        AmnesiaModifier.endRotation(self.getPlayer().getUUID());
    }
}
