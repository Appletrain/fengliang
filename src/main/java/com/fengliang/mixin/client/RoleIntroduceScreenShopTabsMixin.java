package com.fengliang.mixin.client;

import com.fengliang.CleanerProvider;
import com.fengliang.CowardProvider;
import com.fengliang.PerformerProvider;
import io.wifi.starrailexpress.api.SRERole;
import org.agmas.noellesroles.client.screen.RoleIntroduceScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.util.List;

/**
 * 给胆小鬼的角色介绍界面补回上游的「商店」「初始物品」两个原生页签。
 *
 * <p><b>为什么需要它</b>：{@code habitrain_core} 的
 * {@code RoleIntroduceScreenMixin#habitrain$applyRoleBookPages} 只要检测到角色注册了
 * {@code .book(...)}（{@code RoleBookView.replaceAll() == true}）就会先
 * {@code tabs.clear()}，再把每个 {@code RoleBookPage} 变成一个
 * {@code RoleBookTextTab}。于是原生那九个页签（简介 / 详细介绍 / 故事 / 商店 /
 * 初始物品 / 设置说明 …）全部消失，商店里 150 金币的镇静试剂在介绍界面完全看不到。
 *
 * <p><b>为什么注入在 {@code onSelectionChanged(int)} 的 RETURN</b>：
 * {@code buildTabs()} 是 private，且只被 {@code onSelectionChanged(int)} 调用；
 * habitrain 的注入点在 {@code buildTabs} 的 RETURN。若我们同样注入 {@code buildTabs}
 * 的 RETURN，两个回调谁先执行取决于 mixin priority，一旦我们先跑就会被随后的
 * {@code tabs.clear()} 抹掉。注入调用者 {@code onSelectionChanged(int)} 的 RETURN，
 * 时间上必然晚于 {@code buildTabs()} 内部的一切注入，不需要赌优先级。
 *
 * <p><b>为什么用反射而不是直接 new</b>：{@code ShopTab} / {@code InitialItemTab} 都是
 * {@code RoleIntroduceScreen} 的 private 内部类、构造器也是 private，mixin 无法直接
 * 实例化。这里按类名反射取构造器，任何一步失败都静默跳过（{@code catch Throwable}），
 * 最坏情况只是退回我们自己的四个书页，不会崩客户端。
 *
 * <p><b>只对我们自己注册了 {@code .book(...)} 的角色补</b>：胆小鬼（平民，补回自定义商店
 * 里的镇静试剂）与表演者（杀手，补回上游默认杀手商店）。其余角色没注册 {@code .book(...)}，
 * 原生页签本来就在，不需要也不该碰。
 */
@Mixin(RoleIntroduceScreen.class)
public abstract class RoleIntroduceScreenShopTabsMixin {

    private static final String SCREEN_PACKAGE =
            "org.agmas.noellesroles.client.screen.RoleIntroduceScreen$";

    @Shadow
    private List<RoleIntroduceScreen.DetailTab> tabs;

    @Shadow
    private Object selectedRole;

    @Inject(method = "onSelectionChanged(I)V", at = @At("RETURN"))
    private void fengliang$appendVanillaDetailTabs(int index, CallbackInfo ci) {
        // 只在「当前选中的是我们自己注册了书页的角色」时补页；其他角色走原生页签，不碰。
        if (!(this.selectedRole instanceof SRERole role)
                || !(CowardProvider.isAssigned(role) || PerformerProvider.isAssigned(role)
                        || CleanerProvider.isAssigned(role))) {
            return;
        }
        // 书页没建起来（理论上不会发生）就不要往空列表里塞孤立页签。
        if (this.tabs == null || this.tabs.isEmpty()) {
            return;
        }
        this.fengliang$appendVanillaTab("ShopTab");
        this.fengliang$appendVanillaTab("InitialItemTab");
    }

    /** 反射实例化一个上游私有页签并追加；不可见（如没有初始物品）就不加。 */
    private void fengliang$appendVanillaTab(String simpleName) {
        for (RoleIntroduceScreen.DetailTab existing : this.tabs) {
            // 每次切换角色 buildTabs 都会重建列表，这里只是防止将来上游改成增量构建时重复。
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
            // isVisible() 自己会去拉商店条目 / 初始物品清单，没有内容时上游本来也不显示该页。
            if (!tab.isVisible()) {
                return;
            }
            this.tabs.add(tab);
            // 页签条每帧按 visible 项重新分行分宽，新页签不需要改 activeTabIndex；
            // 但 AbstractTextTab 之类要靠 onSwitchTo 准备行数据，这里先调一次更稳。
            tab.onSwitchTo();
        } catch (Throwable ignored) {
            // 上游改了内部类名 / 构造签名时静默退化，界面仍保留四个书页。
        }
    }
}
