package ru.pirozhok.pv.systems.modules.modules.visual;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BooleanSetting;
import ru.pirozhok.pv.systems.modules.settings.ModeSetting;
import ru.pirozhok.pv.systems.modules.settings.SliderSetting;

@Register(name = "Minimap", id = "minimap", description = "Лёгкая миникарта (обновляется раз в секунду)", category = Category.VISUAL)
public class Minimap extends Module {

    private static Minimap instance;

    public final ModeSetting size = add(new ModeSetting("Размер", "size", "Размер карты на экране", "64", "64", "128"));
    public final SliderSetting opacity = add(new SliderSetting("Прозрачность", "opacity", "Прозрачность карты", 85.0, 20.0, 100.0, 5.0));
    public final ModeSetting corner = add(new ModeSetting("Позиция", "corner", "Угол экрана", "Справа сверху", "Справа сверху", "Слева сверху", "Справа снизу", "Слева снизу"));
    public final BooleanSetting players = add(new BooleanSetting("Игроки", "players", "Показывать игроков (враги красные, друзья зелёные)", true));

    public Minimap() {
        instance = this;
    }

    public static Minimap getInstance() {
        return instance;
    }
}
