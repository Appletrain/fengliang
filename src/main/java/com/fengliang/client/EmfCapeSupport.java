package com.fengliang.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * EMF（Entity Model Features）自定义披风模型桥。
 */
final class EmfCapeSupport {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-emf-cape");
    private static final String MANAGER_CLASS = "traben.entity_model_features.EMFManager";

    private static volatile boolean resolved;
    private static volatile @Nullable ModelPart capePart;

    private EmfCapeSupport() {
    }

    static @Nullable ModelPart capePart() {
        if (!resolved) {
            capePart = lookup();
            resolved = true;
        }
        return capePart;
    }

    static void invalidate() {
        capePart = null;
        resolved = false;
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
                    Class<?>[] params = candidate.getParameterTypes();
                    if (params[0].isAssignableFrom(ModelLayerLocation.class)
                            && params[1].isAssignableFrom(ModelPart.class)) {
                        inject = candidate;
                        break;
                    }
                }
            }
            if (inject == null) {
                return null;
            }
            ModelLayerLocation layer = new ModelLayerLocation(
                    ResourceLocation.withDefaultNamespace("player"), "cape");
            ModelPart fallback =
                    PlayerModel.createMesh(CubeDeformation.NONE, false).getRoot().bake(64, 64);
            Object result = inject.invoke(manager, layer, fallback);
            if (!(result instanceof ModelPart root)
                    || !result.getClass().getName().endsWith("EMFModelPartRoot")
                    || !root.hasChild("cloak")) {
                return null;
            }
            return root.getChild("cloak");
        } catch (ClassNotFoundException ignored) {
            // 未安装 EMF，属正常情况。
            return null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.debug("EMF custom cape lookup unavailable; falling back to vanilla cape", e);
            return null;
        }
    }
}
