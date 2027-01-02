package ru.pirozhok.pv.mixins.minecraft.client;

import ru.pirozhok.pv.mixins.accessors.GameOptionsAccessor;
import ru.pirozhok.pv.systems.gps.GpsSystem;
import ru.pirozhok.pv.systems.modules.api.ModuleManager;
import ru.pirozhok.pv.systems.modules.modules.utils.FastSearch;
import ru.pirozhok.pv.systems.modules.modules.utils.FastSwap;
import ru.pirozhok.pv.systems.modules.modules.utils.ItemSwap;
import ru.pirozhok.pv.systems.modules.modules.utils.Macros;
import ru.pirozhok.pv.systems.modules.modules.utils.SendCord;
import ru.pirozhok.pv.systems.modules.modules.utils.SpecBind;
import ru.pirozhok.pv.ui.clickgui.MenuScreen;
import ru.pirozhok.pv.utils.sound.PvSoundPlayer;
import ru.pirozhok.pv.systems.graffiti.GraffitiManager;
import ru.pirozhok.pv.systems.modules.modules.visual.WebPanels;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(Keyboard.class)
public abstract class KeyInputMixin {

    @Shadow @Final private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void pv$onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        WebPanels webPanels = WebPanels.getInstance();
        if (webPanels != null && client.currentScreen == null && webPanels.handleRotationKey(key)) {
            ci.cancel();
            return;
        }
        if (webPanels != null && webPanels.isBrowserFocused()) {
            if (webPanels.forwardKeySafe(key, scancode, modifiers, action)) {
                ci.cancel();
                return;
            }
        }
        if (key != GLFW.GLFW_KEY_UNKNOWN && key >= 0 && GraffitiManager.getInstance().onKey(key, action)) {
            ci.cancel();
            return;
        }
        if (action != GLFW.GLFW_PRESS) return;
        if (key == GLFW.GLFW_KEY_UNKNOWN || key < 0) return;

        if (key == GLFW.GLFW_KEY_F11) {
            pv$forceCurrentFullscreenMode();
        }

        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (client.currentScreen == null) {
                PvSoundPlayer.playMenuOpen();
                client.setScreen(new MenuScreen());
            }
            return;
        }

        if (client.currentScreen == null) {
            if (GpsSystem.getInstance().openGuiIfBound(key, client)) {
                return;
            }
            FastSearch.onKey(key);
            Macros.onKey(key);
            FastSwap.onKey(key);
            ItemSwap.onKey(key);
            SpecBind.onKey(key);
            SendCord.onKey(key);
            ModuleManager.getInstance().onKeyPress(key);
        }
    }

    private void pv$forceCurrentFullscreenMode() {
        try {
            ((GameOptionsAccessor) client.options).pirozhokvisuals$setFullscreenResolution("");
            client.getWindow().setFullscreenVideoMode(Optional.empty());
            client.options.write();
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "onChar", at = @At("HEAD"), cancellable = true)
    private void pv$onChar(long window, int codepoint, int modifiers, CallbackInfo ci) {
        WebPanels webPanels = WebPanels.getInstance();
        if (webPanels != null && webPanels.isBrowserFocused()) {
            webPanels.forwardChar(codepoint, modifiers);
            ci.cancel();
        }
    }
}
