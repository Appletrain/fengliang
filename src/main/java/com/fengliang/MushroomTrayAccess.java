package com.fengliang;

import org.jetbrains.annotations.Nullable;

/**
 * 托盘上「被混入蘑菇」状态的鸭子接口。
 *
 * <p>实现见 {@code mixin/PlateTrayMushroomMixin}：字段挂在 {@code PlateTrayBlockEntity} 上，
 * 随方块实体一起存档。与上游自带的 {@code poisoner} / {@code armorer} 分开存，
 * 避免把蘑菇当成真毒（否则上游会按毒处理、把吃的人直接毒死）。
 */
public interface MushroomTrayAccess {

    /** 被混入的蘑菇种类名（{@code MushroomLacing.Kind#name()}），未混入返回 null。 */
    @Nullable
    String fengliang$getMushroomKind();

    /** 下药者名字，用于提示与录像。 */
    @Nullable
    String fengliang$getMushroomApplier();

    /** 失效时间（{@code level.getGameTime()} 刻度）；0 表示不失效。 */
    long fengliang$getMushroomExpire();

    void fengliang$setMushroomLace(@Nullable String kind, @Nullable String applier, long expire);
}
