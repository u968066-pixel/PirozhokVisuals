package ru.pirozhok.pv.mixins.minecraft.client.gui.screen;

import com.mojang.blaze3d.platform.GlStateManager;
import ru.pirozhok.pv.systems.modules.modules.client.CustomTheme;
import ru.pirozhok.pv.utils.render.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.InputStream;
import java.util.function.Function;

@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    private static final int BACKGROUND = 0xFF0C0D10;
    private static final int SPLASH_LOGO_SIZE = 512;
    private static final Identifier SPLASH_LOGO = Identifier.of("pv", "splash/logo_glyph");

    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;
    @Shadow private long reloadStartTime;
    @Unique private float pirozhokvisuals$displayedProgress;
    @Unique private long pirozhokvisuals$lastFrameTime = -1L;

    @Inject(method = "init", at = @At("TAIL"))
    private static void pirozhokvisuals$prepareLogo(TextureManager textureManager, CallbackInfo ci) {
        try (InputStream stream = SplashOverlayMixin.class.getResourceAsStream(
                "/assets/pv/logo/logo.png")) {
            if (stream == null) return;
            NativeImageBackedTexture texture = new NativeImageBackedTexture(NativeImage.read(stream));
            texture.setFilter(true, false);
            textureManager.registerTexture(SPLASH_LOGO, texture);
        } catch (IOException exception) {
            System.err.println("[PirozhokVisuals] Failed to prepare splash logo: " + exception.getMessage());
        }
    }

    @Redirect(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(Lnet/minecraft/client/render/RenderLayer;IIIII)V")
    )
    private void pirozhokvisuals$hideMojangBackground(DrawContext context, RenderLayer layer,
                                                     int x1, int y1, int x2, int y2, int color) {
        // Drawn once at TAIL with the custom fade; suppress Mojang's red layer.
    }

    @Redirect(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIFFIIIIIII)V")
    )
    private void pirozhokvisuals$hideMojangLogo(DrawContext context,
                                               Function<Identifier, RenderLayer> layerFactory,
                                               Identifier texture, int x, int y, float u, float v,
                                               int width, int height, int regionWidth, int regionHeight,
                                               int textureWidth, int textureHeight, int color) {
        // The original method draws both halves of the Mojang logo.
    }

    @Redirect(
            method = "render",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;_clearColor(FFFF)V")
    )
    private void pirozhokvisuals$useDarkClear(float red, float green, float blue, float alpha) {
        GlStateManager._clearColor(0.055f, 0.059f, 0.071f, 1.0f);
    }

    @Inject(method = "renderProgressBar", at = @At("HEAD"), cancellable = true)
    private void pirozhokvisuals$hideMojangProgress(DrawContext context, int minX, int minY,
                                                   int maxX, int maxY, float opacity,
                                                   CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void pirozhokvisuals$renderSplash(DrawContext context, int mouseX, int mouseY,
                                            float delta, CallbackInfo ci) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        long now = Util.getMeasuringTimeMs();

        float outroTime = reloadCompleteTime < 0L
                ? -1.0f
                : (now - reloadCompleteTime) / 1000.0f;
        // Vanilla only starts drawing the destination screen beneath this
        // overlay after one second. Hold the opaque splash until that point,
        // then cross-fade throughout vanilla's remaining one-second window.
        float outro = outroTime < 0.0f
                ? 0.0f
                : pirozhokvisuals$smoothstep(1.0f, 2.0f, outroTime);
        float fadeOut = 1.0f - outro;
        float fadeIn = reloadStartTime < 0L
                ? 1.0f
                : MathHelper.clamp((now - reloadStartTime) / 360.0f, 0.0f, 1.0f);
        float opacity = fadeOut * fadeIn;
        int alpha = MathHelper.clamp(Math.round(opacity * 255.0f), 0, 255);
        if (alpha <= 0) return;

        context.fill(0, 0, width, height, pirozhokvisuals$withAlpha(BACKGROUND, alpha));
        context.draw();

        float contentOutro = outroTime < 0.0f
                ? 0.0f
                : pirozhokvisuals$smoothstep(0.82f, 1.82f, outroTime);
        float contentOpacity = fadeIn * (1.0f - contentOutro);
        float logoSize = MathHelper.clamp(Math.min(width, height) * 0.24f, 72.0f, 128.0f);
        float logoHeight = logoSize;
        float logoY = height * 0.5f - logoHeight * 0.5f - 26.0f;
        int logoAlpha = MathHelper.clamp(
                Math.round(255.0f * contentOpacity * (0.90f + 0.10f * fadeIn)), 0, 255);
        int drawnSize = Math.round(logoSize);
        int logoX = (width - drawnSize) / 2;
        int drawnY = Math.round(logoY);
        int accent = pirozhokvisuals$accent();
        int accentHead = RenderUtil.lighten(accent, 0.30f);
        context.drawTexture(RenderLayer::getGuiTextured, SPLASH_LOGO,
                logoX, drawnY, 0.0f, 0.0f,
                drawnSize, drawnSize, SPLASH_LOGO_SIZE, SPLASH_LOGO_SIZE,
                SPLASH_LOGO_SIZE, SPLASH_LOGO_SIZE,
                pirozhokvisuals$withAlpha(0xFFFFFF, logoAlpha));

        float targetProgress = MathHelper.clamp(progress, 0.0f, 1.0f);
        if (pirozhokvisuals$lastFrameTime < 0L) {
            pirozhokvisuals$displayedProgress = targetProgress;
        } else {
            float elapsed = MathHelper.clamp(now - pirozhokvisuals$lastFrameTime, 0L, 100L);
            float response = 1.0f - (float) Math.exp(-elapsed / 175.0f);
            pirozhokvisuals$displayedProgress = MathHelper.lerp(response,
                    pirozhokvisuals$displayedProgress, targetProgress);
            if (targetProgress >= 1.0f) {
                pirozhokvisuals$displayedProgress = Math.max(pirozhokvisuals$displayedProgress, 0.998f);
            }
        }
        pirozhokvisuals$lastFrameTime = now;
        pirozhokvisuals$displayedProgress = Math.max(0.0f,
                Math.min(targetProgress, pirozhokvisuals$displayedProgress));

        float eased = pirozhokvisuals$displayedProgress;
        int barWidth = MathHelper.clamp(Math.round(width * 0.20f), 118, 238);
        int barX = (width - barWidth) / 2;
        int barY = Math.round(height * 0.5f + 38.0f + contentOutro * 5.0f);
        int fillWidth = MathHelper.clamp(Math.round(barWidth * eased), 0, barWidth);
        int barHeight = 3;
        int contentAlpha = MathHelper.clamp(Math.round(contentOpacity * 255.0f), 0, 255);

        RenderUtil.drawRoundedRect(context, barX, barY, barWidth, barHeight, barHeight * 0.5f,
                pirozhokvisuals$withAlpha(accent, Math.round(contentAlpha * 0.17f)));
        if (fillWidth > 0) {
            RenderUtil.drawRoundedRect(context, barX, barY, fillWidth, barHeight,
                    Math.min(barHeight * 0.5f, fillWidth * 0.5f),
                    pirozhokvisuals$withAlpha(accent, contentAlpha));
        }
        context.draw();
    }

    private static int pirozhokvisuals$withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (MathHelper.clamp(alpha, 0, 255) << 24);
    }

    @Unique
    private static int pirozhokvisuals$accent() {
        try {
            return CustomTheme.guiAccent();
        } catch (Throwable ignored) {
            return 0xFF7F94DD;
        }
    }

    private static float pirozhokvisuals$smoothstep(float edge0, float edge1, float value) {
        float t = MathHelper.clamp((value - edge0) / (edge1 - edge0), 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    private static float pirozhokvisuals$sampleDistance(NativeImage image, float x, float y) {
        int x0 = MathHelper.clamp((int) Math.floor(x), 0, image.getWidth() - 1);
        int y0 = MathHelper.clamp((int) Math.floor(y), 0, image.getHeight() - 1);
        int x1 = Math.min(x0 + 1, image.getWidth() - 1);
        int y1 = Math.min(y0 + 1, image.getHeight() - 1);
        float tx = MathHelper.clamp(x - (float) Math.floor(x), 0.0f, 1.0f);
        float ty = MathHelper.clamp(y - (float) Math.floor(y), 0.0f, 1.0f);
        float a00 = pirozhokvisuals$medianDistance(image.getColorArgb(x0, y0));
        float a10 = pirozhokvisuals$medianDistance(image.getColorArgb(x1, y0));
        float a01 = pirozhokvisuals$medianDistance(image.getColorArgb(x0, y1));
        float a11 = pirozhokvisuals$medianDistance(image.getColorArgb(x1, y1));
        float top = MathHelper.lerp(tx, a00, a10);
        float bottom = MathHelper.lerp(tx, a01, a11);
        return MathHelper.lerp(ty, top, bottom);
    }

    @Unique
    private static float pirozhokvisuals$medianDistance(int color) {
        float red = ((color >>> 16) & 0xFF) / 255.0f;
        float green = ((color >>> 8) & 0xFF) / 255.0f;
        float blue = (color & 0xFF) / 255.0f;
        return Math.max(Math.min(red, green), Math.min(Math.max(red, green), blue));
    }

}
