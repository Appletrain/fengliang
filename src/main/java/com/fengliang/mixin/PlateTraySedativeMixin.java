package com.fengliang.mixin;

import com.fengliang.SedativeTrayAccess;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 托盘级「镇静试剂下药」状态。
 *
 * <p>上游的 {@code poisoner} 字段就是把下毒状态标在盘子本身（整盘一份），
 * 镇静试剂沿用同一范式：在 {@code PlateTrayBlockEntity} 上挂一个
 * {@code fengliangSedativeBy} 字段，记录下药者。
 *
 * <ul>
 *   <li>{@link SedativePlacer} 下药时只写这个字段（整盘标记），不逐件标食物；</li>
 *   <li>第一个从托盘拿取物品（{@code PlatterBlock.useWithoutItem} 的取食分支，
 *       见 {@link PlatterBlockSedativeMixin}）的人拿到带剂量的一份，同时把字段清空——
 *       之后整盘恢复普通食物，实现「只对托盘生效一次」，且可再次放置镇静剂；</li>
 *   <li>字段随托盘存档/读档持久化，避免重载世界后丢失。</li>
 * </ul>
 */
@Mixin(PlateTrayBlockEntity.class)
public abstract class PlateTraySedativeMixin implements SedativeTrayAccess {

    @Unique
    private String fengliangSedativeBy;

    /** 鸭子接口实现：供 {@link SedativePlacer} 等其它类读取托盘的下药者（未下药返回 null）。 */
    @Override
    public String fengliang$getSedativeBy() {
        return this.fengliangSedativeBy;
    }

    /** 鸭子接口实现：供 {@link SedativePlacer} 等其它类写入托盘的下药者。 */
    @Override
    public void fengliang$setSedativeBy(String applier) {
        this.fengliangSedativeBy = applier;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void fengliang$saveSedative(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (this.fengliangSedativeBy != null) {
            tag.putString("fengliang_sedative_by", this.fengliangSedativeBy);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void fengliang$loadSedative(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.fengliangSedativeBy = tag.contains("fengliang_sedative_by")
                ? tag.getString("fengliang_sedative_by") : null;
    }
}
