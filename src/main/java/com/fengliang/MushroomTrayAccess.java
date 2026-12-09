package com.fengliang;

import org.jetbrains.annotations.Nullable;

/** 托盘上「被混入蘑菇」状态的鸭子接口（{@code applier} 存储下药者 UUID 字符串）。 */
public interface MushroomTrayAccess {

    /** 被混入的蘑菇种类名（{@code MushroomLacing.Kind#name()}），未混入或已跨局返回 null。 */
    @Nullable
    String fengliang$getMushroomKind();

    /** 下药者 UUID 字符串，用于毒蘑菇死亡归因。 */
    @Nullable
    String fengliang$getMushroomApplier();

    /** 失效时间（{@code level.getGameTime()} 刻度）；0 表示不失效。 */
    long fengliang$getMushroomExpire();

    void fengliang$setMushroomLace(@Nullable String kind, @Nullable String applier, long expire);
}
