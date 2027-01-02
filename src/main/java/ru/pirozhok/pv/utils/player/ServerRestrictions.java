package ru.pirozhok.pv.utils.player;

import ru.pirozhok.pv.systems.modules.Module;

import java.util.Set;

/**
 * Per-server rules: a few inventory automations and the macros tab are blocked on
 * HolyWorld and ReallyWorld; SeeInvisible is blocked on ReallyWorld.
 */
public final class ServerRestrictions {
    public static final String MACROS_TOOL = "tool:macros";
    private static final Set<String> RESTRICTED_MODULES = Set.of("fast_swap", "item_swap", "item_scroller", "macros");

    private ServerRestrictions() {
    }

    public static boolean isRestrictedServer() {
        return ServerUtil.isHolyWorldServer() || ServerUtil.isReallyWorldServer();
    }

    public static boolean isModuleBlocked(Module module) {
        if (module == null) return false;
        if ("click_pearl".equals(module.getId())) return ServerUtil.isHolyWorldServer();
        if ("see_invisible".equals(module.getId())) return ServerUtil.isReallyWorldServer();
        return RESTRICTED_MODULES.contains(module.getId()) && isRestrictedServer();
    }

    public static boolean isToolBlocked(String toolId) {
        return MACROS_TOOL.equals(toolId) && isRestrictedServer();
    }
}
