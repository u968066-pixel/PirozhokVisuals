package ru.pirozhok.pv.mixins.minecraft.client.gui.screen;

import ru.pirozhok.pv.utils.render.blur.GlassUtil;
import ru.pirozhok.pv.ui.mainmenu.MenuBackgroundManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void pv$skipInGameScreenBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (pv$useSelectedMenuBackground()) {
            MinecraftClient client = MinecraftClient.getInstance();
            MenuBackgroundManager.initialize(client);
            MenuBackgroundManager.drawSelectedBackground(context,
                    client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());
            ci.cancel();
            return;
        }
        if (pv$hasWorld()) {
            pv$drawBlurredBackground(context);
            ci.cancel();
        }
    }

    @Inject(method = "renderInGameBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void pv$skipInGameGradient(DrawContext context, CallbackInfo ci) {
        if (pv$hasWorld()) {
            pv$drawBlurredBackground(context);
            ci.cancel();
        }
    }

    private boolean pv$hasWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client != null && client.world != null
                && !(client.currentScreen instanceof HandledScreen<?>);
    }

    private boolean pv$useSelectedMenuBackground() {
        MinecraftClient client = MinecraftClient.getInstance();
        Screen screen = (Screen) (Object) this;
        return client != null && client.world == null && client.getWindow() != null
                && (screen instanceof OptionsScreen || screen instanceof GameOptionsScreen);
    }

    private void pv$drawBlurredBackground(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return;
        }
        GlassUtil.drawScreenBackgroundBlur(context,
                client.getWindow().getScaledWidth(),
                client.getWindow().getScaledHeight());
    }
}
