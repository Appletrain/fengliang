package com.fengliang.mixin.client;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 把 Screen 的 {@code addRenderableWidget}（protected）开放给本模组的客户端 mixin 调用。
 *
 * <p>为什么不写在 {@code InventoryPerformerMixin} 里：Mixin 的 {@code @Invoker} / {@code @Shadow}
 * <b>只解析「目标类自身声明」的成员</b>，不会沿继承链向上找。{@code addRenderableWidget}
 * 声明在 {@code Screen}，而背包界面的目标类是 {@code InventoryScreen}（Screen 的子类），
 * 直接在 InventoryScreen 的 mixin 里写 @Invoker 会在客户端初始化时抛
 * {@code InvalidAccessorException: No candidates were found matching method_37063 ... in class_490}。
 *
 * <p>因此这里单独建一个以 {@code Screen} 为目标的接口 mixin，让 invoker 落在
 * 「方法真正声明所在的类」上；使用时把 Screen 实例（含其子类）造型成该接口即可。
 *
 * <p>擦除签名：Screen 中的原方法是
 * {@code protected <T extends GuiEventListener & NarratableEntry> T addRenderableWidget(T)}，
 * 泛型上界擦除后为 {@code (Lnet/minecraft/class_364;)Lnet/minecraft/class_364;}，
 * 与本接口声明的 {@code (GuiEventListener)GuiEventListener} 描述符一致。
 */
@Mixin(Screen.class)
public interface ScreenPerformerInvoker {

    /**
     * 调用 {@code Screen.addRenderableWidget}：一次即把控件加入
     * renderables / children / narratables 三张列表，控件既会被绘制也能接受点击与朗读。
     */
    @Invoker("addRenderableWidget")
    GuiEventListener fengliang$addRenderableWidget(GuiEventListener widget);

    /** 供上游 {@code PlayerPaginationHelper.ScreenWithChildren} 适配器移除翻页/头像控件。 */
    @Invoker("removeWidget")
    void fengliang$removeWidget(GuiEventListener widget);

    /** 供上游 {@code PlayerPaginationHelper.ScreenWithChildren} 适配器清空子控件。 */
    @Invoker("clearWidgets")
    void fengliang$clearWidgets();
}
