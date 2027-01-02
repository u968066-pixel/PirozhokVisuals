package ru.pirozhok.pv.systems.modules.modules.utils;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;

@Register(name = "Chat Helper", id = "chat_helper", description = "Stacks repeated chat messages", category = Category.UTILS)
public class ChatHelper extends Module {
    public static ChatHelper INSTANCE;

    public ChatHelper() {
        INSTANCE = this;
    }
}
