package com.fengliang.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * EMF（Entity Model Features）自定义披风模型桥。
 *
 * <p><b>为什么需要这个类</b>：EMF 2.0.2 起支持一个可选的 {@code player_cape.jem}
 * ——只含 {@code cloak} 一个部件的独立披风模型。命中它时，EMF 会在
 * {@code PlayerModel.renderCloak} 的 HEAD 上 <b>cancel 掉原版</b>，改成自己画那份模型
 * （只做 180° Y 翻转 + 后移 2 像素，穿胸甲再 +1 像素，不套原版摆动）。
 *
 * <p>而它 <b>只对真正的 {@code Player} 生效</b>：反编译 EMF 的
 * {@code MixinCapeModels.emf$RenderCustomModelOnly} 可见第一件事就是
 * {@code EMFState.emfEntity() instanceof Player}，不是就直接 return。皮套是普通实体，
 * 于是「装了 EMF + 资源包带 player_cape.jem」时披风会<b>整片消失</b>（原版被 cancel、
 * EMF 又不画）——这就是「披风不适配 EMF」的真实原因。
 *
 * <p><b>这里的做法</b>：按 EMF 自己的构造逻辑，向它的
 * {@code EMFManager#injectIntoModelRootGetter(ModelLayerLocation, ModelPart)} 要一份
 * {@code minecraft:player / cape} 的模型根；如果拿到的根里有 {@code cloak} 子部件，
 * 就说明资源包提供了自定义披风模型，由 {@link PuppetCapeLayer} 用 EMF 同样的变换自己画。
 *
 * <p><b>为什么全反射</b>：EMF 是客户端可选依赖，用户不装时这些类根本不存在。
 * 直接 import 会让整个模组在没装 EMF 的客户端上崩掉，所以这里只用
 * {@code Class.forName} + {@code Method.invoke}，任何一步失败都静默退回原版披风。
 *
 * <p><b>已知妥协</b>：这样画出来的是 EMF 的<b>静态</b>披风模型。EMF 的自定义披风动画
 * 依赖它自己的渲染状态栈（{@code ETFState} 里塞一个 Player），非 Player 实体拿不到；
 * 要动画就得伪造那份状态，风险远高于收益，暂不做。
 */
final class EmfCapeSupport {

    /** EMF 的模型管理器类名；版本间包名稳定，类名变了这里自然退化为「未安装」。 */
    private static final String MANAGER_CLASS = "traben.entity_model_features.EMFManager";

    private static boolean resolved;
    private static @Nullable ModelPart capePart;

    private EmfCapeSupport() {
    }

    /**
     * EMF 提供的自定义披风 {@code cloak} 部件；没装 EMF、资源包没有 {@code player_cape.jem}、
     * 或 EMF 换了内部 API 时一律返回 {@code null}（调用方退回原版披风）。
     */
    static @Nullable ModelPart capePart() {
        if (!resolved) {
            resolved = true;
            capePart = lookup();
        }
        return capePart;
    }

    /**
     * 资源重载后 EMF 会重新烘焙模型，缓存的那份会失效，届时由调用方清一下。
     */
    static void invalidate() {
        resolved = false;
        capePart = null;
    }

    private static @Nullable ModelPart lookup() {
        try {
            Class<?> managerClass = Class.forName(MANAGER_CLASS);
            Object manager = managerClass.getMethod("getInstance").invoke(null);
            if (manager == null) {
                return null;
            }
            Method inject = null;
            for (Method candidate : managerClass.getMethods()) {
                if ("injectIntoModelRootGetter".equals(candidate.getName())
                        && candidate.getParameterCount() == 2) {
                    inject = candidate;
                    break;
                }
            }
            if (inject == null) {
                return null;
            }
            // 与 EMF 自身 MixinCapeModels 里那句完全同参：
            //   new ModelLayerLocation(EMFUtils.res("minecraft", "player"), "cape")
            //   PlayerModel.createMesh(CubeDeformation.NONE, false).getRoot().bake(64, 64)
            ModelLayerLocation layer = new ModelLayerLocation(
                    ResourceLocation.withDefaultNamespace("player"), "cape");
            ModelPart fallback =
                    PlayerModel.createMesh(CubeDeformation.NONE, false).getRoot().bake(64, 64);
            Object result = inject.invoke(manager, layer, fallback);
            // 与 EMF 自己那句判断逐字对齐：只有「返回的根确实是 EMFModelPartRoot」
            // 才说明资源包提供了 player_cape.jem。少了这一层，EMF 的默认包装根也会命中，
            // 结果就是「装了 EMF 但没自定义披风」的玩家反而失去原版摆动。
            if (!(result instanceof ModelPart root)
                    || !result.getClass().getName().endsWith("EMFModelPartRoot")
                    || !root.hasChild("cloak")) {
                return null;
            }
            return root.getChild("cloak");
        } catch (Throwable ignored) {
            // 没装 EMF / 版本 API 变动 / 反射被模块系统拦下 —— 都退回原版披风。
            return null;
        }
    }
}
