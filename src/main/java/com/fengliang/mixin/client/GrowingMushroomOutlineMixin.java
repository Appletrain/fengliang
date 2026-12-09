package com.fengliang.mixin.client;

import com.fengliang.GrowingMushroomEntity;
import com.fengliang.client.MushroomGrowerInstinctColor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 客户端专属注入：为 {@link GrowingMushroomEntity} 提供养菇人直觉描边，
 * 彻底断开公共实体类对 {@code com.fengliang.client.*} 的跨端导入。
 */
@Environment(EnvType.CLIENT)
@Mixin(GrowingMushroomEntity.class)
public abstract class GrowingMushroomOutlineMixin extends Entity {

    protected GrowingMushroomOutlineMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public boolean isCurrentlyGlowing() {
        if (this.level().isClientSide
                && MushroomGrowerInstinctColor.shouldOutline((GrowingMushroomEntity) (Object) this)) {
            return true;
        }
        return super.isCurrentlyGlowing();
    }

    @Override
    public int getTeamColor() {
        if (this.level().isClientSide
                && MushroomGrowerInstinctColor.shouldOutline((GrowingMushroomEntity) (Object) this)) {
            return MushroomGrowerInstinctColor.MUSHROOM_OUTLINE_COLOR;
        }
        return super.getTeamColor();
    }
}
