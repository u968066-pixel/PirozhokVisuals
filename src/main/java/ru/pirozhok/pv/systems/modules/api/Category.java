package ru.pirozhok.pv.systems.modules.api;

import ru.pirozhok.pv.utils.system.ClientLanguage;

public enum Category {
    VISUAL("Визуалы", "Визуальные функции"),
    UTILS("Утилиты", "Полезные функции"),
    COSMETICS("Косметика", "Мечи, крылья, питомцы, ауры и головные уборы"),
    CLIENT("Клиент", "Настройки клиента");

    private final String displayName;
    private final String description;

    Category(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return ClientLanguage.categoryName(name().toLowerCase(), displayName);
    }

    public String getDescription() {
        return ClientLanguage.categoryDescription(name().toLowerCase(), description);
    }
}
