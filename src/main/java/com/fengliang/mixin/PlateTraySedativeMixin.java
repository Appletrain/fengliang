package com.fengliang.mixin;

import com.fengliang.SedativeTrayAccess;
import com.fengliang.TrayRoundState;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 托盘级「镇静试剂下药」状态（带回合令牌，彻底杜绝跨局/跨重启残留）。
 */
@Mixin(PlateTrayBlockEntity.class)
public abstract class PlateTraySedativeMixin implements SedativeTrayAccess {

    @Unique
    private String fengliangSedativeBy;
    @Unique
    private String fengliangSedativeRound;

    @Unique
    private boolean fengliang$isClientSide() {
        Level level = ((BlockEntity) (Object) this).getLevel();
        return level != null && level.isClientSide;
    }

    @Override
    public String fengliang$getSedativeBy() {
        if (this.fengliangSedativeBy == null) {
            return null;
        }
        if (!fengliang$isClientSide() && !TrayRoundState.isCurrentRound(this.fengliangSedativeRound)) {
            this.fengliangSedativeBy = null;
            this.fengliangSedativeRound = null;
            return null;
        }
        return this.fengliangSedativeBy;
    }

    @Override
    public void fengliang$setSedativeBy(String applier) {
        this.fengliangSedativeBy = applier;
        this.fengliangSedativeRound = applier == null ? null : TrayRoundState.currentToken();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void fengliang$saveSedative(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        String valid = fengliang$getSedativeBy();
        if (valid != null) {
            tag.putString("fengliang_sedative_by", valid);
            if (this.fengliangSedativeRound != null) {
                tag.putString("fengliang_sedative_round", this.fengliangSedativeRound);
            }
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void fengliang$loadSedative(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (tag.contains("fengliang_sedative_by")) {
            this.fengliangSedativeBy = tag.getString("fengliang_sedative_by");
            this.fengliangSedativeRound = tag.contains("fengliang_sedative_round")
                    ? tag.getString("fengliang_sedative_round") : null;
        } else {
            this.fengliangSedativeBy = null;
            this.fengliangSedativeRound = null;
        }
    }
}
