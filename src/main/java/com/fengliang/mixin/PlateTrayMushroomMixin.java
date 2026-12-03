package com.fengliang.mixin;

import com.fengliang.MushroomTrayAccess;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 托盘级「被混入蘑菇」状态（养菇人）。
 *
 * <p>与 {@link PlateTraySedativeMixin} 同一范式：字段挂在 {@code PlateTrayBlockEntity} 上，
 * 整盘只生效一次，第一个取食的人拿到带标记的一份后清空。
 *
 * <p>为什么不复用上游 {@code poisoner}：那个字段一旦写入，上游客户端会给整盘
 * 画毒粒子、进食时也会按真毒结算。蘑菇是独立效果，必须另存字段。
 */
@Mixin(PlateTrayBlockEntity.class)
public abstract class PlateTrayMushroomMixin implements MushroomTrayAccess {

    @Unique
    private String fengliangMushroomKind;
    @Unique
    private String fengliangMushroomApplier;
    @Unique
    private long fengliangMushroomExpire;

    @Override
    public @Nullable String fengliang$getMushroomKind() {
        return this.fengliangMushroomKind;
    }

    @Override
    public @Nullable String fengliang$getMushroomApplier() {
        return this.fengliangMushroomApplier;
    }

    @Override
    public long fengliang$getMushroomExpire() {
        return this.fengliangMushroomExpire;
    }

    @Override
    public void fengliang$setMushroomLace(@Nullable String kind, @Nullable String applier, long expire) {
        this.fengliangMushroomKind = kind;
        this.fengliangMushroomApplier = applier;
        this.fengliangMushroomExpire = expire;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void fengliang$saveMushroom(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (this.fengliangMushroomKind != null) {
            tag.putString("fengliang_mushroom_kind", this.fengliangMushroomKind);
        }
        if (this.fengliangMushroomApplier != null) {
            tag.putString("fengliang_mushroom_by", this.fengliangMushroomApplier);
        }
        if (this.fengliangMushroomExpire != 0L) {
            tag.putLong("fengliang_mushroom_expire", this.fengliangMushroomExpire);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void fengliang$loadMushroom(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.fengliangMushroomKind = tag.contains("fengliang_mushroom_kind")
                ? tag.getString("fengliang_mushroom_kind") : null;
        this.fengliangMushroomApplier = tag.contains("fengliang_mushroom_by")
                ? tag.getString("fengliang_mushroom_by") : null;
        this.fengliangMushroomExpire = tag.getLong("fengliang_mushroom_expire");
    }
}
