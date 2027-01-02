package ru.pirozhok.pv.systems.modules.modules.client;

import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.modules.utils.ClientGuiModule;
import ru.pirozhok.pv.ui.clienttools.FriendsScreen;
import net.minecraft.client.gui.screen.Screen;

@Register(name = "Friends", id = "friends", description = "Friend list manager", category = Category.CLIENT)
public class Friends extends ClientGuiModule {
    @Override
    protected Screen createScreen() {
        return new FriendsScreen();
    }
}
