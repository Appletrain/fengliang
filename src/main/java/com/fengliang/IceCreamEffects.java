package com.fengliang;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.List;

/**
 * 冰淇淋的随机药水效果池。
 *
 * <p>每次吃冰淇淋只从 11 个可用效果中随机抽 1 个；
 * 幸运、霉运、虚弱被排除；所有效果均非致死。
 */
public final class IceCreamEffects {

    private record Choice(Holder<MobEffect> effect, int durationTicks, String zhName) {
    }

    private static final List<Choice> EFFECTS = List.of(
            new Choice(MobEffects.MOVEMENT_SPEED, 30 * 20, "速度"),
            new Choice(MobEffects.DIG_SPEED, 3 * 60 * 20, "急迫"),
            new Choice(MobEffects.MOVEMENT_SLOWDOWN, 15 * 20, "缓慢"),
            new Choice(MobEffects.DIG_SLOWDOWN, 30 * 20, "挖掘疲劳"),
            new Choice(MobEffects.CONFUSION, 10 * 20, "反胃"),
            new Choice(MobEffects.INVISIBILITY, 10 * 20, "隐身"),
            new Choice(MobEffects.BLINDNESS, 5 * 20, "失明"),
            new Choice(MobEffects.NIGHT_VISION, 10 * 20, "夜视"),
            new Choice(MobEffects.GLOWING, 10 * 20, "发光"),
            new Choice(MobEffects.SLOW_FALLING, 60 * 20, "缓降"),
            new Choice(MobEffects.DARKNESS, 5 * 20, "黑暗"));

    private IceCreamEffects() {
    }

    public static void applyRandom(ServerPlayer player) {
        Choice choice = EFFECTS.get(player.getRandom().nextInt(EFFECTS.size()));
        player.addEffect(new MobEffectInstance(
                choice.effect(),
                choice.durationTicks(),
                0,
                false,
                true,
                true));
        player.displayClientMessage(
                Component.literal("你获得了" + choice.zhName() + "效果"),
                true);
    }
}
