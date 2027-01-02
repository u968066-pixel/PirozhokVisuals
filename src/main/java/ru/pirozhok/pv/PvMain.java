package ru.pirozhok.pv;

import ru.pirozhok.pv.systems.accounts.AccountSessionManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

import java.util.concurrent.atomic.AtomicBoolean;

public class PvMain implements ClientModInitializer {
    private static final AtomicBoolean PV_INITIALIZED = new AtomicBoolean();

    @Override
    public void onInitializeClient() {
        // The main module registry touches keybindings and other client-owned
        // objects. Wait until MinecraftClient is fully constructed.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (PV_INITIALIZED.compareAndSet(false, true)) {
                AccountSessionManager.restoreLastSelected();
                PvCore.initializeClient();
            }
        });
    }

    public static void setIcon() {
        PvCore.setIcon();
    }
}
