package com.fengliang.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.wifi.starrailexpress.SRE;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 让命令方块 {@code /attribute ... base set} 写入的 MOVEMENT_SPEED 基础值，在对局中的
 * 生存 / 冒险玩家身上真正影响移动速度。
 *
 * <p>上游 SRE 4.3.0 的 {@code PlayerEntityMixin} 用 {@code @ModifyReturnValue} 在
 * {@code Player#getSpeed()} 的 RETURN 处丢弃原版 {@code getAttributeValue(MOVEMENT_SPEED)}，
 * 改为固定 0.07（走路）/ 0.1（冲刺）乘心情与药水系数，因此属性基础值原本只影响读数与 FOV。
 * 本 mixin 用 MixinExtras 的 {@code @WrapMethod} 包在整个方法最外层（postApply 阶段，
 * 晚于所有 injector），把 {@code base / 0.1} 作为倍率叠回上游的最终结果，从而完整保留
 * 上游的心情、速度 / 缓慢药水与冲刺体系。
 *
 * <p>本类只读取属性、不设置属性，也不新增任何触发点；复位仍由 {@code BaseSpeedReset} 在
 * {@code OnGameStarted} / {@code OnGameEnd} 各写一次 0.1 完成。倍率为 1 时原样返回上游结果。
 */
@Mixin(Player.class)
public abstract class PlayerBaseSpeedMixin {

    /** 1.21.1 Player.createAttributes() 的玩家默认值，也是 BaseSpeedReset 的复位值。 */
    @Unique
    private static final double FENGLIANG_BASE_SPEED = 0.1D;

    /** 防止命令方块误填导致倍率极端，clamp 到 0.05～8。 */
    @Unique
    private static final double FENGLIANG_MIN_SCALE = 0.05D;
    @Unique
    private static final double FENGLIANG_MAX_SCALE = 8.0D;

    @WrapMethod(method = "getSpeed()F")
    private float fengliang$scaleMovementSpeed(Operation<Float> original) {
        float value = original.call();
        Player self = (Player) (Object) this;

        // 大厅 / 创造 / 旁观时上游本就不覆盖 getSpeed()，属性已直接生效；再乘倍率会二次放大。
        if (SRE.isLobby || self.isCreative() || self.isSpectator()) {
            return value;
        }

        // 用 getBaseValue() 而非 getValue()：避免把速度药水的 transient modifier 与上游药水系数重复计算。
        AttributeInstance speed = self.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return value;
        }

        double base = speed.getBaseValue();
        if (Math.abs(base - FENGLIANG_BASE_SPEED) < 1.0e-6D) {
            return value;
        }

        double scale = base / FENGLIANG_BASE_SPEED;
        if (scale < FENGLIANG_MIN_SCALE) {
            scale = FENGLIANG_MIN_SCALE;
        } else if (scale > FENGLIANG_MAX_SCALE) {
            scale = FENGLIANG_MAX_SCALE;
        }
        return value * (float) scale;
    }
}
