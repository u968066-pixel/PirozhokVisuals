package ru.pirozhok.pv.systems.modules.modules.client;

import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.modules.utils.ClientGuiModule;
import ru.pirozhok.pv.ui.clienttools.ConfigsScreen;
import net.minecraft.client.gui.screen.Screen;

@Register(name = "Configs", id = "configs", description = "Config manager", category = Category.CLIENT)
public class Configs extends ClientGuiModule {
    @Override
    protected Screen createScreen() {
        return new ConfigsScreen();
    }
}
