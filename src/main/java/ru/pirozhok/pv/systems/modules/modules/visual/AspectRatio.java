package ru.pirozhok.pv.systems.modules.modules.visual;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.SliderSetting;

@Register(
        name = "Aspect Ratio",
        id = "aspectratio",
        description = "Изменяет соотношение сторон экрана",
        category = Category.VISUAL
)
public class AspectRatio extends Module {

    public final SliderSetting ratio = add(new SliderSetting(
            "Растяг",
            "ratio",
            "Коэффициент соотношения сторон",
            1.77, 0.1, 4.0, 0.01
    ));

    public AspectRatio() {
        super();
    }

    public float getRatio() {
        return ratio.get().floatValue();
    }

    public int getCustomWidth(int realWidth, int realHeight) {
        if (!isEnabled()) return realWidth;

        return (int) (realHeight * getRatio());
    }
}
