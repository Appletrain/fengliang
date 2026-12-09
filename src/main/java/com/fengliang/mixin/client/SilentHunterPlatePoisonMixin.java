package com.fengliang.mixin.client;

import com.fengliang.SilentHunterProvider;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import io.wifi.starrailexpress.index.TMMParticles;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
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
 * 静默猎手的食物盘/饮料盘下毒视野（仅客户端）。
 *
 * <p>只看盘子上的 poisoner 标记，不要求 armorer（防御药剂）。
 * 每次只对已加载的单个盘子做一次轻量随机判定，不做全服扫描。
 */
@Environment(EnvType.CLIENT)
@Mixin(PlateTrayBlockEntity.class)
public abstract class SilentHunterPlatePoisonMixin {

    @Inject(method = "clientTick", at = @At("HEAD"))
    private static void fengliang$showPlatePoison(
            Level world,
            BlockPos pos,
            BlockState state,
            BlockEntity blockEntity,
            CallbackInfo ci) {
        // 每 4 tick 判定一次（约 5 次/秒），并相应提高生成概率以保持原有粒子密度。
        if (world.getGameTime() % 4 != 0) {
            return;
        }
        if (!(blockEntity instanceof PlateTrayBlockEntity tray) || tray.getPoisoner() == null) {
            return;
        }
        if (Minecraft.getInstance().player == null
                || !SilentHunterProvider.isSilentHunter(Minecraft.getInstance().player)) {
            return;
        }
        if (world.getRandom().nextIntBetweenInclusive(0, 20) < 5) {
            return;
        }
        world.addParticle(
                TMMParticles.POISON,
                pos.getX() + 0.5D,
                pos.getY(),
                pos.getZ() + 0.5D,
                0.0D,
                0.05D,
                0.0D);
    }
}
