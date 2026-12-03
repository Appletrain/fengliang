package com.fengliang.client;

import com.habitrain.core.api.role.v2.client.RoleClientExtensionEntrypoint;
import com.habitrain.core.api.role.v2.client.RoleClientExtensionRegistrar;

/**
 * 角色客户端入口；静默猎手的下毒视野由独立的客户端 mixin 处理。
 */
public final class NunClientProvider implements RoleClientExtensionEntrypoint {

    @Override
    public void register(RoleClientExtensionRegistrar registrar) {
        // 无客户端声明。
    }
}
