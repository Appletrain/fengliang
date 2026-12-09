package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.agmas.noellesroles.content.item.DreamDiamondSwordItem;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 更好的 Dream 狂暴时使用钻石剑，攻击力即时 +5（7 → 12），
 * 按原版蓄力缩放与暴击倍率结算；不挂载玩家属性修饰符，杜绝切武器串伤与轮询延迟。
 */
@Mixin(DreamDiamondSwordItem.class)
public abstract class DreamDiamondSwordDamageMixin {

    private static final double BERSERK_SWORD_BONUS = 5.0D;

    @WrapOperation(
            method = "onServerAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double fengliang$addBerserkSwordBonus(
            ServerPlayer attacker,
            Holder<Attribute> attribute,
            Operation<Double> original) {
        double base = original.call(attacker, attribute);
        if (Attributes.ATTACK_DAMAGE.equals(attribute)
                && BetterDreamProvider.isBetterDream(attacker)
                && DreamPlayerComponent.isBerserk(attacker)) {
            return base + BERSERK_SWORD_BONUS;
        }
        return base;
    }
}
