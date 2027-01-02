package ru.pirozhok.pv.mixins.minecraft.client.gui.widget;

import ru.pirozhok.pv.ui.screen.VanillaScreenStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SliderWidget.class)
public abstract class SliderWidgetStyleMixin {
    @Shadow protected double value;
    @Unique private float pirozhokvisuals$hover;
    @Unique private long pirozhokvisuals$lastFrame = System.nanoTime();

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void pirozhokvisuals$renderCustomSlider(DrawContext context, int mouseX, int mouseY,
                                                   float delta, CallbackInfo ci) {
        if (!VanillaScreenStyle.shouldStyle()) return;
        ClickableWidget widget = (ClickableWidget) (Object) this;
        long now = System.nanoTime();
        pirozhokvisuals$hover = VanillaScreenStyle.animateHover(pirozhokvisuals$hover,
                widget.isHovered(), now - pirozhokvisuals$lastFrame);
        pirozhokvisuals$lastFrame = now;
        VanillaScreenStyle.drawSlider(context, widget, value, 1f, pirozhokvisuals$hover);
        ci.cancel();
    }
}
