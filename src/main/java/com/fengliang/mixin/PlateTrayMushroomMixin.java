package com.fengliang.mixin;

import com.fengliang.MushroomTrayAccess;
import com.fengliang.TrayRoundState;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 托盘级「被混入蘑菇」状态（带回合令牌，彻底杜绝跨局残留）。
 */
@Mixin(PlateTrayBlockEntity.class)
public abstract class PlateTrayMushroomMixin implements MushroomTrayAccess {

    @Unique
    private String fengliangMushroomKind;
    @Unique
    private String fengliangMushroomApplier;
    @Unique
    private long fengliangMushroomExpire;
    @Unique
    private String fengliangMushroomRound;

    @Unique
    private boolean fengliang$isClientSide() {
        Level level = ((BlockEntity) (Object) this).getLevel();
        return level != null && level.isClientSide;
    }

    @Unique
    private void fengliang$evictIfStale() {
        if (this.fengliangMushroomKind != null
                && !fengliang$isClientSide()
                && !TrayRoundState.isCurrentRound(this.fengliangMushroomRound)) {
            this.fengliangMushroomKind = null;
            this.fengliangMushroomApplier = null;
            this.fengliangMushroomExpire = 0L;
            this.fengliangMushroomRound = null;
        }
    }

    @Override
    public @Nullable String fengliang$getMushroomKind() {
        fengliang$evictIfStale();
        return this.fengliangMushroomKind;
    }

    @Override
    public @Nullable String fengliang$getMushroomApplier() {
        fengliang$evictIfStale();
        return this.fengliangMushroomApplier;
    }

    @Override
    public long fengliang$getMushroomExpire() {
        fengliang$evictIfStale();
        return this.fengliangMushroomExpire;
    }

    @Override
    public void fengliang$setMushroomLace(@Nullable String kind, @Nullable String applier, long expire) {
        this.fengliangMushroomKind = kind;
        this.fengliangMushroomApplier = applier;
        this.fengliangMushroomExpire = expire;
        this.fengliangMushroomRound = kind == null ? null : TrayRoundState.currentToken();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void fengliang$saveMushroom(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        String kind = fengliang$getMushroomKind();
        if (kind != null) {
            tag.putString("fengliang_mushroom_kind", kind);
            if (this.fengliangMushroomApplier != null) {
                tag.putString("fengliang_mushroom_by", this.fengliangMushroomApplier);
            }
            if (this.fengliangMushroomExpire != 0L) {
                tag.putLong("fengliang_mushroom_expire", this.fengliangMushroomExpire);
            }
            if (this.fengliangMushroomRound != null) {
                tag.putString("fengliang_mushroom_round", this.fengliangMushroomRound);
            }
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void fengliang$loadMushroom(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (tag.contains("fengliang_mushroom_kind")) {
            this.fengliangMushroomKind = tag.getString("fengliang_mushroom_kind");
            this.fengliangMushroomApplier = tag.contains("fengliang_mushroom_by")
                    ? tag.getString("fengliang_mushroom_by") : null;
            this.fengliangMushroomExpire = tag.getLong("fengliang_mushroom_expire");
            this.fengliangMushroomRound = tag.contains("fengliang_mushroom_round")
                    ? tag.getString("fengliang_mushroom_round") : null;
        } else {
            this.fengliangMushroomKind = null;
            this.fengliangMushroomApplier = null;
            this.fengliangMushroomExpire = 0L;
            this.fengliangMushroomRound = null;
        }
    }
}
