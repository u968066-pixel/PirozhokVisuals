package ru.pirozhok.pv.mixins.minecraft.client.gui.widget;

import ru.pirozhok.pv.ui.screen.VanillaScreenStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public abstract class PressableWidgetStyleMixin {
    @Unique private float pirozhokvisuals$hover;
    @Unique private long pirozhokvisuals$lastFrame = System.nanoTime();

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void pirozhokvisuals$renderCustomButton(DrawContext context, int mouseX, int mouseY,
                                                   float delta, CallbackInfo ci) {
        ClickableWidget widget = (ClickableWidget) (Object) this;
        if (!VanillaScreenStyle.shouldStyleButton(widget)) return;
        long now = System.nanoTime();
        pirozhokvisuals$hover = VanillaScreenStyle.animateHover(pirozhokvisuals$hover,
                widget.isHovered(), now - pirozhokvisuals$lastFrame);
        pirozhokvisuals$lastFrame = now;
        VanillaScreenStyle.drawButton(context, widget, 1f, pirozhokvisuals$hover);
        ci.cancel();
    }
}
