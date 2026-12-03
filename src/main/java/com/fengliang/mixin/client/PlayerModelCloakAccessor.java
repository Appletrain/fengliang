package com.fengliang.mixin.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 把 {@code PlayerModel.cloak}（private）开放给皮套的披风层。
 *
 * <p><b>为什么不直接调 {@code renderCloak}</b>：反编译可见它整个方法体就是
 * {@code this.cloak.render(pose, vc, light, overlay)}，一个字的差别都没有。
 * 但 EMF 会在 {@code PlayerModel.renderCloak} 的 HEAD 上 cancel 掉原版，
 * 改成画它自己的 {@code player_cape.jem}——而它<b>只认真正的 Player</b>，
 * 皮套不是 Player 就直接 return。结果就是「装了 EMF + 资源包带 player_cape.jem」
 * 时披风整片消失（原版被 cancel、EMF 又没画）。
 *
 * <p>所以非 EMF 分支直接渲染 {@code cloak} 部件本身：输出与 {@code renderCloak} 完全一致，
 * 却不经过 EMF 的注入点，任何组合下都至少画得出来。
 *
 * <p>只解析「目标类自身声明」的成员，{@code cloak} 正声明在 {@code PlayerModel} 上，
 * 因此这里以 {@code PlayerModel} 为目标类即可。
 */
@Mixin(PlayerModel.class)
public interface PlayerModelCloakAccessor {

    @Accessor("cloak")
    ModelPart fengliang$cloak();
}
