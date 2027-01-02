package ru.pirozhok.pv.systems.modules.modules.client;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.ModeSetting;

@Register(name = "Gui Size", id = "gui_size", description = "Меняет размер меню", category = Category.CLIENT)
public class GuiSize extends Module {

    public final ModeSetting size = add(new ModeSetting(
            "Размер",
            "size",
            "Размер меню",
            "2",
            "1",
            "2",
            "3"
    ));

    public float percent() {
        return switch (size.get()) {
            case "1" -> 45f;
            case "3" -> 55f;
            default -> 50f;
        };
    }
}
