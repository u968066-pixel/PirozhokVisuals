package ru.pirozhok.pv.systems.modules.modules.utils;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;

@Register(name = "AutoReconnect", id = "auto_reconnect", description = "", category = Category.UTILS)
public class AutoReconnect extends Module {
    public static AutoReconnect INSTANCE;

    public AutoReconnect() {
        INSTANCE = this;
    }

    public static boolean enabled() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }
}
