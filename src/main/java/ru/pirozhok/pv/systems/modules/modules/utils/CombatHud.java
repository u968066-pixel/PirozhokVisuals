package ru.pirozhok.pv.systems.modules.modules.utils;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BooleanSetting;

import java.util.Locale;

/** Lightweight, informational combat readout; does not assist aiming or attacking. */
@Register(name = "Combat HUD", id = "combat_hud", description = "Информация о существе под прицелом", category = Category.UTILS)
public final class CombatHud extends Module {
    public final BooleanSetting showActionbar = add(new BooleanSetting("Показывать информацию", "show_actionbar", true));
    private long lastUpdate;
    @Override public void onTick() {
        if (!isEnabled() || !showActionbar.get() || !isInGame()) return;
        long now = System.currentTimeMillis();
        if (now - lastUpdate < 250L) return;
        lastUpdate = now;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) return;
        if (target == mc.player) return;
        double distance = mc.player.distanceTo(target);
        float health = Math.max(0f, target.getHealth());
        String line = target.getName().getString() + "  ❤ " + String.format(Locale.ROOT, "%.1f", health)
                + "  ·  " + String.format(Locale.ROOT, "%.1f", distance) + " м";
        mc.player.sendMessage(Text.literal(line).formatted(Formatting.RED), true);
    }
}
