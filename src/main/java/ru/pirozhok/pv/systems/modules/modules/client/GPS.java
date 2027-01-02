package ru.pirozhok.pv.systems.modules.modules.client;

import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.modules.utils.ClientGuiModule;
import ru.pirozhok.pv.ui.clienttools.GpsScreen;
import net.minecraft.client.gui.screen.Screen;

@Register(name = "GPS", id = "gps", description = "Waypoint manager", category = Category.CLIENT)
public class GPS extends ClientGuiModule {
    @Override
    protected Screen createScreen() {
        return new GpsScreen();
    }
}
