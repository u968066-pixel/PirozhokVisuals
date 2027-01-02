package ru.pirozhok.pv.systems.modules.modules.visual;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

@Register(name="Fullbright", id="fullbright", description="Ночное зрение", category = Category.VISUAL)
public class Fullbright extends Module {

    @Override
    public void onTick() {
        if (!isInGame()) return;

        mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 67676767, 0, false, false, false));
    }

    @Override
    public void onDisable() {
        if (!isInGame()) return;

        mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }
}
