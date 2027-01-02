package ru.pirozhok.pv.mixins.minecraft.client.gui.hud;

import ru.pirozhok.pv.systems.modules.modules.visual.Animations;
import ru.pirozhok.pv.utils.render.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DebugHud.class)
public class DebugHudMixin {

    @Shadow
    private boolean showDebugHud;

    @Unique
    private boolean pv$leftTransform;

    @Unique
    private boolean pv$rightTransform;

    @Inject(method = "toggleDebugHud", at = @At("RETURN"))
    private void pv$debugHudToggled(CallbackInfo ci) {
        Animations.markDebugHudToggled(showDebugHud);
    }

    @Inject(method = "shouldShowDebugHud", at = @At("HEAD"), cancellable = true)
    private void pv$keepDebugHudDuringClose(CallbackInfoReturnable<Boolean> cir) {
        Animations animations = Animations.active();
        if (animations != null && animations.debugHudAnimation.get() && animations.shouldRenderDebugHud()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "drawLeftText", at = @At("HEAD"))
    private void pv$pushLeftDebugAnimation(DrawContext context, CallbackInfo ci) {
        pv$leftTransform = false;
        Animations animations = Animations.active();
        if (animations == null || !animations.debugHudAnimation.get()) return;

        float progress = RenderUtil.easeOutCubic(animations.debugHudProgress());
        if (progress >= 0.999f) return;

        context.getMatrices().push();
        context.getMatrices().translate((1f - progress) * -(context.getScaledWindowWidth() * 0.45f + 32f), 0f, 0f);
        pv$leftTransform = true;
    }

    @Inject(method = "drawLeftText", at = @At("RETURN"))
    private void pv$popLeftDebugAnimation(DrawContext context, CallbackInfo ci) {
        if (!pv$leftTransform) return;
        context.getMatrices().pop();
        pv$leftTransform = false;
    }

    @Inject(method = "drawRightText", at = @At("HEAD"))
    private void pv$pushRightDebugAnimation(DrawContext context, CallbackInfo ci) {
        pv$rightTransform = false;
        Animations animations = Animations.active();
        if (animations == null || !animations.debugHudAnimation.get()) return;

        float progress = RenderUtil.easeOutCubic(animations.debugHudProgress());
        if (progress >= 0.999f) return;

        context.getMatrices().push();
        context.getMatrices().translate((1f - progress) * (context.getScaledWindowWidth() * 0.45f + 32f), 0f, 0f);
        pv$rightTransform = true;
    }

    @Inject(method = "drawRightText", at = @At("RETURN"))
    private void pv$popRightDebugAnimation(DrawContext context, CallbackInfo ci) {
        if (!pv$rightTransform) return;
        context.getMatrices().pop();
        pv$rightTransform = false;
    }
}
