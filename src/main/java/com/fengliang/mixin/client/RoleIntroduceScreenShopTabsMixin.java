package com.fengliang.mixin.client;

import com.fengliang.RoleRuntimeFix;
import io.wifi.starrailexpress.api.SRERole;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.agmas.noellesroles.client.screen.RoleIntroduceScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.util.List;

/**
 * 为本模组全部 12 个带有 {@code .book(...)} 书页的角色补回上游的「商店」「初始物品」原生页签。
 *
 * <p>优先级 1100 且注入在 {@code buildTabs()V} RETURN（紧随 {@code habitrain_core} 之后、早于
 * {@code onSelectionChanged} 访问 {@code tabs.get(activeTabIndex)}），彻底避免历史返回越界崩溃。
 */
@Environment(EnvType.CLIENT)
@Mixin(value = RoleIntroduceScreen.class, priority = 1100)
public abstract class RoleIntroduceScreenShopTabsMixin {

    @Unique
    private static final Logger FENGLIANG_LOGGER = LoggerFactory.getLogger("fengliang-rolebook");
    @Unique
    private static final String SCREEN_PACKAGE =
            "org.agmas.noellesroles.client.screen.RoleIntroduceScreen$";

    @Shadow
    @Final
    private List<RoleIntroduceScreen.DetailTab> tabs;

    @Shadow
    private Object selectedRole;

    @Inject(method = "buildTabs()V", at = @At("RETURN"))
    private void fengliang$appendVanillaDetailTabs(CallbackInfo ci) {
        if (!(this.selectedRole instanceof SRERole role)
                || !RoleRuntimeFix.isFengLiangRole(role.identifier())) {
            return;
        }
        if (this.tabs == null || this.tabs.isEmpty()) {
            return;
        }
        this.fengliang$appendVanillaTab("ShopTab");
        this.fengliang$appendVanillaTab("InitialItemTab");
    }

    @Unique
    private void fengliang$appendVanillaTab(String simpleName) {
        for (RoleIntroduceScreen.DetailTab existing : this.tabs) {
            if (existing.getClass().getSimpleName().equals(simpleName)) {
                return;
            }
        }
        try {
            Class<?> tabClass = Class.forName(SCREEN_PACKAGE + simpleName);
            Constructor<?> constructor = tabClass.getDeclaredConstructor(RoleIntroduceScreen.class);
            constructor.setAccessible(true);
            RoleIntroduceScreen.DetailTab tab = (RoleIntroduceScreen.DetailTab) constructor
                    .newInstance((RoleIntroduceScreen) (Object) this);
            if (!tab.isVisible()) {
                return;
            }
            this.tabs.add(tab);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            FENGLIANG_LOGGER.debug("Failed to append RoleIntroduceScreen tab {}: {}",
                    simpleName, e.getMessage());
        }
    }
}
