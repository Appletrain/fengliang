package com.fengliang.mixin.client;

import com.fengliang.MushroomConstants;
import com.fengliang.MushroomTrayAccess;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import io.wifi.starrailexpress.index.TMMParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「被混入蘑菇的食物 / 饮料」对杀手阵营可见，视觉效果与上游下毒一致。
 *
 * <p>上游 {@code BeveragePlateBlockEntityMixin} 的做法：客户端 tick 里，若视角是杀手
 * （{@code SREClient.isKiller()}）或 {@code CanSeePoison} 事件为真，且托盘
 * {@code getPoisoner() != null}，就按 3/20 的概率在托盘上方喷 {@code TMMParticles.POISON}。
 *
 * <p>我们的蘑菇不能写上游 {@code poisoner}（写了会被按真毒结算），所以另存字段，
 * 并在这里复刻同一段渲染：判定换成用户口径的「整个杀手阵营」（{@code isKillerTeam}，
 * 含 neutralForKiller 的清洁工 / 养菇人），粒子与频率照抄上游。
 */
@Mixin(PlateTrayBlockEntity.class)
public abstract class PlateTrayMushroomClientMixin {

    @Inject(method = "clientTick", at = @At("TAIL"))
    private static <T extends BlockEntity> void fengliang$mushroomParticles(Level level, BlockPos pos,
            BlockState state, T blockEntity, CallbackInfo ci) {
        if (!(blockEntity instanceof MushroomTrayAccess access)) {
            return;
        }
        if (access.fengliang$getMushroomKind() == null) {
            return;
        }
        // 毒蘑菇下药 2 分钟后失效：过期就不该再给杀手提示。
        long expire = access.fengliang$getMushroomExpire();
        if (expire > 0L && level.getGameTime() > expire) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (!MushroomConstants.isKillerTeam(minecraft.player)) {
            return;
        }
        // 与上游同频：17/20 的 tick 直接跳过，只留 3/20 出行，避免粒子糊屏。
        if (level.random.nextInt(0, 20) < 17) {
            return;
        }
        level.addParticle(TMMParticles.POISON,
                pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, 0.0D, 0.05D, 0.0D);
    }
}
