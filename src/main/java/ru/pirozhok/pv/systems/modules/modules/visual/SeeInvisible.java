package ru.pirozhok.pv.systems.modules.modules.visual;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.utils.player.ServerUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Shows entities that are invisible (potion of invisibility, etc.).
 * They are drawn like a translucent ghost instead of being skipped by the renderer.
 * Purely client-side: only the local view changes, nothing is sent to the server.
 */
@Register(name = "SeeInvisible", id = "see_invisible", description = "Показывает невидимых игроков", category = Category.VISUAL)
public class SeeInvisible extends Module {

    private static SeeInvisible instance;

    public SeeInvisible() {
        instance = this;
    }

    /** True when the module is on and the viewer is the local player. */
    public static boolean shouldReveal(PlayerEntity viewer) {
        if (instance == null || !instance.isEnabled()) return false;
        if (ServerUtil.isReallyWorldServer()) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        return client != null && client.world != null && viewer != null && viewer == client.player;
    }
}
