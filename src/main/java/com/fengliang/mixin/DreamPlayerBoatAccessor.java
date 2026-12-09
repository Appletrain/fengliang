package com.fengliang.mixin;

import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

/**
 * 写入 {@link DreamPlayerComponent} 的船字段。
 *
 * <p>兜底放船后需要把船的生命周期交回上游 {@code tickBoat}（10 秒消失、半径内强制上船、
 * 乘客 MOVE_BANED），而那三个字段是 private 的。用访问器写入，
 * 比复制一份 tick 逻辑更稳：上游改时长/半径/人数上限时我们自动跟随。
 */
@Mixin(DreamPlayerComponent.class)
public interface DreamPlayerBoatAccessor {

    @Accessor("boatUuid")
    void fengliang$setBoatUuid(UUID boatUuid);

    @Accessor("boatEndTick")
    void fengliang$setBoatEndTick(long boatEndTick);

    @Accessor("boatRideCount")
    void fengliang$setBoatRideCount(int boatRideCount);
}
