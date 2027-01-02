package ru.pirozhok.pv.mixins.minecraft.client.gui.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import ru.pirozhok.pv.systems.gps.GpsSystem;
import ru.pirozhok.pv.systems.hud.CustomHotbarRenderer;
import ru.pirozhok.pv.systems.hud.DragAndDrop;
import ru.pirozhok.pv.systems.hud.HudBottomInset;
import ru.pirozhok.pv.systems.hud.HudTopInset;
import ru.pirozhok.pv.systems.modules.api.ModuleManager;
import ru.pirozhok.pv.systems.modules.modules.utils.LockSlot;
import ru.pirozhok.pv.systems.modules.modules.visual.Animations;
import ru.pirozhok.pv.systems.modules.modules.visual.Cooldowns;
import ru.pirozhok.pv.systems.modules.modules.visual.ColorPlus;
import ru.pirozhok.pv.systems.modules.modules.visual.MotionBlur;
import ru.pirozhok.pv.systems.modules.modules.visual.Crosshair;
import ru.pirozhok.pv.systems.modules.modules.visual.WebPanels;
import ru.pirozhok.pv.systems.modules.modules.client.CustomTheme;
import ru.pirozhok.pv.systems.modules.modules.visual.ItemLight;
import ru.pirozhok.pv.systems.modules.modules.visual.MouseParticles;
import ru.pirozhok.pv.systems.modules.modules.visual.NoRender;
import ru.pirozhok.pv.systems.modules.modules.visual.Prediction;
import ru.pirozhok.pv.systems.modules.modules.utils.StreamerMode;
import ru.pirozhok.pv.utils.render.RenderUtil;
import ru.pirozhok.pv.utils.render.ScreenScaleUtil;
import ru.pirozhok.pv.utils.render.ShaderHandsRenderer;
import ru.pirozhok.pv.utils.render.StencilUtil;
import ru.pirozhok.pv.utils.render.blur.GlassUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @org.spongepowered.asm.mixin.Shadow private net.minecraft.text.Text title;
    @org.spongepowered.asm.mixin.Shadow private net.minecraft.text.Text subtitle;
    @org.spongepowered.asm.mixin.Shadow private int titleRemainTicks;
    @org.spongepowered.asm.mixin.Shadow private net.minecraft.text.Text overlayMessage;
    @org.spongepowered.asm.mixin.Shadow private int overlayRemaining;

    /** Заголовки и надписи над хотбаром, чтобы виджеты могли их объезжать. */
    @org.spongepowered.asm.mixin.Unique
    private void pv$reportMessages() {
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        float cx = mc.getWindow().getScaledWidth() * 0.5f;
        float h = mc.getWindow().getScaledHeight();
        if (titleRemainTicks > 0 && title != null) {
            float half = mc.textRenderer.getWidth(title) * 2f;
            HudTopInset.reportMessage(cx - half, h * 0.5f - 40f, cx + half, h * 0.5f - 4f);
            if (subtitle != null) {
                float sub = mc.textRenderer.getWidth(subtitle);
                HudTopInset.reportMessage(cx - sub, h * 0.5f + 10f, cx + sub, h * 0.5f + 28f);
            }
        }
        if (overlayRemaining > 0 && overlayMessage != null) {
            float half = mc.textRenderer.getWidth(overlayMessage) * 0.5f;
            HudTopInset.reportMessage(cx - half, h - 74f, cx + half, h - 60f);
        }
    }

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private PlayerListHud playerListHud;

    @Unique
    private float pv$smoothCooldown = 1.0f;
    @Unique
    private float pv$webPanelCrosshairMorph = 0.0f;
    @Unique
    private float pv$webPanelCrosshairVelocity = 0.0f;

    @Inject(method = "render", at = @At("HEAD"))
    private void pv$beginBlur(DrawContext ctx, RenderTickCounter counter, CallbackInfo ci) {
        MotionBlur.renderExact();
        ColorPlus.renderExact();
        RenderUtil.beginFrame();
        HudBottomInset.beginFrame(client.currentScreen instanceof ChatScreen,
                RenderUtil.getFrameDelta());
        HudTopInset.beginFrame();
        pv$reportMessages();
        // Safety reset: prevents leaked scissor state from clipping vanilla HUD
        // (scoreboard/effect icons) after custom tab/watermark animations.
        StencilUtil.resetRenderState();
        GlassUtil.BLUR_OFFSET = CustomTheme.hudBlurLevel();
        if (CustomTheme.hudBlurEnabled()) {
            GlassUtil.beginFrame();
        } else {
            GlassUtil.skipFrame();
        }

        // Render hand post-effect before vanilla HUD/chat so it cannot cover
        // chat preview, scoreboard or our HUD widgets.
        ShaderHandsRenderer.render(ctx);
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("HEAD"), cancellable = true)
    private void onRenderScoreboard(DrawContext context, ScoreboardObjective objective, CallbackInfo ci) {
        StencilUtil.resetRenderState();
        StreamerMode.captureFromScoreboard(objective);
        if (NoRender.INSTANCE != null && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.scoreboard.get()) {
            ci.cancel();
            return;
        }
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("RETURN"))
    private void pv$resetStateAfterScoreboard(DrawContext context, ScoreboardObjective objective, CallbackInfo ci) {
        StencilUtil.resetRenderState();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderPortal(DrawContext context, float nauseaStrength, CallbackInfo ci) {
        if (NoRender.INSTANCE != null && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.portal.get()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void onRenderHotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        StencilUtil.resetRenderState();
        LockSlot module = LockSlot.getInstance();

        MinecraftClient mc = MinecraftClient.getInstance();
        int scaledWidth = mc.getWindow().getScaledWidth();
        int scaledHeight = mc.getWindow().getScaledHeight();

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 200f);

        for (int slot = 0; slot < 9; slot++) {
            boolean isLocked = false;
            if (module != null && module.isEnabled()) {
                if (module.isLocked(slot)) {
                    int x = scaledWidth / 2 - 88 + slot * 20;
                    int y = scaledHeight - 19;
                    context.fill(x, y, x + 16, y + 16, 0x60FF0000);
                    isLocked = true;
                }
            }

            if (!isLocked && mc.player != null) {
                net.minecraft.item.ItemStack stack = mc.player.getInventory().getStack(slot);
                if (stack != null && !stack.isEmpty()) {
                    int x = scaledWidth / 2 - 88 + slot * 20;
                    int y = scaledHeight - 19;

                    ru.pirozhok.pv.systems.modules.modules.utils.HealingHelper healingHelper = ru.pirozhok.pv.systems.modules.modules.utils.HealingHelper.getInstance();
                    if (healingHelper != null && healingHelper.isEnabled()) {
                        int color = healingHelper.colorForStack(stack);
                        if ((color & 0xFF000000) != 0) {
                            context.fill(x, y, x + 16, y + 16, color);
                        }
                    }

                    ru.pirozhok.pv.systems.modules.modules.visual.MaceIndicator maceIndicator = ru.pirozhok.pv.systems.modules.modules.visual.MaceIndicator.getInstance();
                    if (maceIndicator != null && maceIndicator.isEnabled()) {
                        int color = maceIndicator.colorForStack(stack);
                        if ((color & 0xFF000000) != 0) {
                            context.fill(x, y, x + 16, y + 16, color);
                        }
                    }
                }
            }
        }

        context.getMatrices().pop();
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void pv$renderCustomHotbar(DrawContext context, RenderTickCounter tickCounter,
                                           CallbackInfo ci) {
        if (!CustomHotbarRenderer.shouldRender()) return;
        CustomHotbarRenderer.render(context, tickCounter);
        ci.cancel();
    }

    @WrapOperation(
            method = "renderMainHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;renderHotbar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"
            )
    )
    private void pv$renderVanillaHotbarAboveChat(
            InGameHud instance,
            DrawContext context,
            RenderTickCounter tickCounter,
            Operation<Void> original
    ) {
        // The custom renderer consumes the same shared inset in its baseY.
        // Wrap only vanilla here so neither implementation is translated twice.
        if (CustomHotbarRenderer.shouldRender() || HudBottomInset.current() <= 0.01f) {
            original.call(instance, context, tickCounter);
            return;
        }

        context.getMatrices().push();
        try {
            context.getMatrices().translate(0f, -HudBottomInset.current(), 0f);
            original.call(instance, context, tickCounter);
        } finally {
            context.getMatrices().pop();
        }
    }

    @WrapOperation(
            method = "renderMainHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;renderStatusBars(Lnet/minecraft/client/gui/DrawContext;)V"
            )
    )
    private void pv$renderStatusBarsAboveChat(
            InGameHud instance,
            DrawContext context,
            Operation<Void> original
    ) {
        pv$renderAboveChat(context, () -> original.call(instance, context));
    }

    @WrapOperation(
            method = "renderMainHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;renderExperienceBar(Lnet/minecraft/client/gui/DrawContext;I)V"
            )
    )
    private void pv$renderExperienceBarAboveChat(
            InGameHud instance,
            DrawContext context,
            int x,
            Operation<Void> original
    ) {
        pv$renderAboveChat(context, () -> original.call(instance, context, x));
    }

    // Experience level is registered as a render-layer method reference, not
    // invoked directly from renderMainHud. Inject into the layer method itself
    // so the translation survives that indirection.
    @Inject(method = "renderExperienceLevel", at = @At("HEAD"))
    private void pv$beginExperienceLevelAboveChat(
            DrawContext context,
            RenderTickCounter tickCounter,
            CallbackInfo ci
    ) {
        context.getMatrices().push();
        context.getMatrices().translate(0f, -HudBottomInset.current(), 0f);
    }

    @Inject(method = "renderExperienceLevel", at = @At("RETURN"))
    private void pv$endExperienceLevelAboveChat(
            DrawContext context,
            RenderTickCounter tickCounter,
            CallbackInfo ci
    ) {
        context.getMatrices().pop();
    }

    @Unique
    private void pv$renderAboveChat(DrawContext context, Runnable render) {
        float inset = HudBottomInset.current();
        if (inset <= 0.01f) {
            render.run();
            return;
        }

        context.getMatrices().push();
        try {
            context.getMatrices().translate(0f, -inset, 0f);
            render.run();
        } finally {
            context.getMatrices().pop();
        }
    }

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderOverlay(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
        if (texture.getPath().contains("pumpkinblur") && NoRender.INSTANCE != null && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.pumpkin.get()) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void pv$renderHud(DrawContext ctx, RenderTickCounter counter, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        StencilUtil.resetRenderState();

        // Independent from hudHidden — render even when HUD is hidden (F1)
        // Scale to virtual coordinate space so size is consistent regardless of GUI scale
        float fixedScale = ScreenScaleUtil.scale();
        ctx.getMatrices().push();
        ctx.getMatrices().scale(fixedScale, fixedScale, 1f);
        ItemLight.renderOverlay(ctx, counter.getTickDelta(true));
        Prediction.renderOverlay2D(ctx, counter.getTickDelta(true));
        ctx.getMatrices().pop();

        if (client.options != null && client.options.hudHidden) {
            StencilUtil.resetRenderState();
            return;
        }
        GpsSystem.getInstance().renderOverlay(ctx, counter.getTickDelta(true));
        Cooldowns.renderHotbarOverlay(ctx, counter.getTickDelta(true));
        // Vanilla chat preview and scoreboard queue text in DrawContext. Flush it
        // before any later overlay work.
        ctx.draw();
        DragAndDrop.getInstance().renderAll(ctx, counter.getTickDelta(true));
        MouseParticles.renderHud(ctx, counter.getTickDelta(true));
        StencilUtil.resetRenderState();
    }

    @Inject(method = "renderPlayerList", at = @At("HEAD"), cancellable = true)
    private void pv$renderAnimatedVanillaPlayerList(DrawContext ctx, RenderTickCounter counter, CallbackInfo ci) {
        Animations animations = Animations.active();
        if (animations == null || !animations.vanillaTabAnimation.get()) {
            return;
        }
        if (client == null || client.world == null || client.player == null || client.options == null) {
            return;
        }

        Scoreboard scoreboard = client.world.getScoreboard();
        ScoreboardObjective objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.LIST);
        boolean hiddenSingleplayerList = client.isInSingleplayer()
                && client.getNetworkHandler() != null
                && client.getNetworkHandler().getListedPlayerListEntries().size() <= 1
                && objective == null;
        boolean shown = client.options.playerListKey.isPressed() && !hiddenSingleplayerList;
        animations.updatePlayerListShown(shown);

        if (!shown && !animations.shouldRenderPlayerList()) {
            playerListHud.setVisible(false);
            ci.cancel();
            return;
        }

        float progress = RenderUtil.easeInOutCubic(animations.playerListProgress());
        if (progress <= 0.001f) {
            playerListHud.setVisible(false);
            ci.cancel();
            return;
        }

        ci.cancel();
        playerListHud.setVisible(true);

        float centerX = ctx.getScaledWindowWidth() * 0.5f;
        float tabOffsetY = 24f;
        float originY = tabOffsetY - (1f - progress) * 8f;
        ctx.getMatrices().push();
        HudTopInset.setPlayerListTransform(originY, progress);
        try {
            ctx.getMatrices().translate(centerX, originY, 0f);
            ctx.getMatrices().scale(progress, progress, 1f);
            ctx.getMatrices().translate(-centerX, 0f, 0f);
            playerListHud.render(ctx, ctx.getScaledWindowWidth(), scoreboard, objective);
        } finally {
            HudTopInset.clearPlayerListTransform();
            ctx.getMatrices().pop();
        }

        if (!shown && !animations.shouldRenderPlayerList()) {
            playerListHud.setVisible(false);
        }
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        Crosshair module = ModuleManager.getInstance().get(Crosshair.class);
        boolean customEnabled = module != null && module.isEnabled();
        WebPanels webPanels = WebPanels.getInstance();
        boolean panelHover = webPanels != null && webPanels.isHovering();
        float frameDelta = Math.max(1f / 240f,
                Math.min(0.05f, RenderUtil.getFrameDelta() / 60f));
        float morphTarget = panelHover ? 1f : 0f;
        pv$webPanelCrosshairVelocity += (morphTarget - pv$webPanelCrosshairMorph)
                * 92.0f * frameDelta;
        pv$webPanelCrosshairVelocity *= (float) Math.exp(-16.0f * frameDelta);
        pv$webPanelCrosshairMorph = MathHelper.clamp(
                pv$webPanelCrosshairMorph + pv$webPanelCrosshairVelocity * frameDelta,
                0.0f, 1.0f);
        if ((pv$webPanelCrosshairMorph <= 0.0f && pv$webPanelCrosshairVelocity < 0.0f)
                || (pv$webPanelCrosshairMorph >= 1.0f && pv$webPanelCrosshairVelocity > 0.0f)) {
            pv$webPanelCrosshairVelocity = 0.0f;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options != null && client.options.hudHidden) {
            ci.cancel();
            return;
        }

        if (!customEnabled && !panelHover && pv$webPanelCrosshairMorph <= 0.002f) {
            return;
        }

        ci.cancel();
        if (client.player == null) return;

        float fixedScale = ScreenScaleUtil.scale();
        float x = ScreenScaleUtil.virtualWidth() / 2.0f;
        float y = ScreenScaleUtil.virtualHeight() / 2.0f;
        float morph = pv$webPanelCrosshairMorph;
        morph = morph * morph * (3f - 2f * morph);

        context.getMatrices().push();
        context.getMatrices().scale(fixedScale, fixedScale, 1f);

        if (!customEnabled) {
            pv$drawVanillaCrosshairMorph(context, x, y, morph);
            context.getMatrices().pop();
            return;
        }

        int color = module.color.get();
        String type = module.type.get();

        float rawProgress = client.player.getAttackCooldownProgress(0.0f);
        float follow = Math.min(1f, 0.18f + tickCounter.getTickDelta(true) * 0.28f);
        pv$smoothCooldown += (rawProgress - pv$smoothCooldown) * follow;
        float progress = pv$smoothCooldown;

        if ("Круг".equals(type)) {
            float radius = 3.35f + (2.25f - 3.35f) * morph;
            float lineWidth = 0.95f + (0.82f - 0.95f) * morph;
            pv$drawCooldownCircle(context, x, y, radius, lineWidth, color, progress);
            context.getMatrices().pop();
            return;
        }

        if ("Орбиз".equals(type)) {
            RenderUtil.drawCrispCircle(context, x, y, 1.35f + (0.72f - 1.35f) * morph, color);
            if (morph > 0.001f) {
                RenderUtil.drawCrispArc(context, x, y, 2.35f, 0.82f, color, morph);
            }
        } else {
            pv$drawCsCrosshair(context, module, x, y, progress, morph);
        }
        context.getMatrices().pop();
    }

    @Unique
    private static void pv$drawVanillaCrosshairMorph(DrawContext context,
                                                          float centerX, float centerY, float morph) {
        float targetRadius = 2.65f;
        float gap = 1.0f + (targetRadius - 1.0f) * morph;
        float length = 4.0f * (1.0f - morph);
        float thickness = 1.0f + (0.84f - 1.0f) * morph;
        float half = thickness * 0.5f;
        int crossColor = 0xD6E7E9ED;
        if (length > 0.02f) {
            pv$drawCrossArm(context, centerX - gap - length, centerY - half,
                    length, thickness, false, 0f, 0, crossColor);
            pv$drawCrossArm(context, centerX + gap, centerY - half,
                    length, thickness, false, 0f, 0, crossColor);
            pv$drawCrossArm(context, centerX - half, centerY - gap - length,
                    thickness, length, false, 0f, 0, crossColor);
            pv$drawCrossArm(context, centerX - half, centerY + gap,
                    thickness, length, false, 0f, 0, crossColor);
        }
        float circleMorph = MathHelper.clamp((morph - 0.05f) / 0.95f, 0f, 1f);
        circleMorph = circleMorph * circleMorph * (3f - 2f * circleMorph);
        if (circleMorph > 0.001f) {
            float sweep = 92.0f * circleMorph;
            int circleColor = 0x9EBFC5CE;
            for (int i = 0; i < 4; i++) {
                RenderUtil.drawCrispArcSegment(context, centerX, centerY,
                        targetRadius, 0.84f, -91.0f + i * 90.0f, sweep, circleColor);
            }
        }
    }

    @Unique
    private static void pv$drawCooldownCircle(DrawContext context, float x, float y,
                                                   float radius, float lineWidth, int color, float progress) {
        if (((color >>> 24) & 0xFF) == 0) return;
        if (progress >= 1.0f) {
            RenderUtil.drawCrispCircleOutline(context, x, y, radius, lineWidth, color);
        } else if (progress > 0.001f) {
            RenderUtil.drawCrispArc(context, x, y, radius, lineWidth, color, progress);
        }
    }

    @Unique
    private static void pv$drawCsCrosshair(DrawContext context, Crosshair module,
                                                float centerX, float centerY, float progress, float morph) {
        float gap = module.crossGap.get().floatValue();
        if (module.crossDynamic.get()) {
            gap += (1f - progress) * module.crossDynamicAmount.get().floatValue();
        }
        float targetRadius = 2.35f;
        gap += (targetRadius - gap) * morph;
        float length = module.crossLength.get().floatValue() * (1f - morph);
        float thickness = module.crossThickness.get().floatValue()
                + (0.82f - module.crossThickness.get().floatValue()) * morph;
        float half = thickness * 0.5f;
        boolean outline = module.crossOutline.get();
        float outlineWidth = module.crossOutlineWidth.get().floatValue() * (1f - morph);
        int outlineColor = module.crossOutlineColor.get();
        int color = module.color.get();

        if (length > 0.02f) {
            pv$drawCrossArm(context, centerX - gap - length, centerY - half,
                    length, thickness, outline, outlineWidth, outlineColor, color);
            pv$drawCrossArm(context, centerX + gap, centerY - half,
                    length, thickness, outline, outlineWidth, outlineColor, color);
            if (module.crossTop.get()) {
                pv$drawCrossArm(context, centerX - half, centerY - gap - length,
                        thickness, length, outline, outlineWidth, outlineColor, color);
            }
            pv$drawCrossArm(context, centerX - half, centerY + gap,
                    thickness, length, outline, outlineWidth, outlineColor, color);
        }

        if (module.crossDot.get() && morph < 0.999f) {
            float size = module.crossDotSize.get().floatValue() * (1f - morph);
            pv$drawCrossArm(context, centerX - size * 0.5f, centerY - size * 0.5f,
                    size, size, outline, outlineWidth, outlineColor, color);
        }
        float circleMorph = MathHelper.clamp((morph - 0.06f) / 0.94f, 0f, 1f);
        circleMorph = circleMorph * circleMorph * (3f - 2f * circleMorph);
        if (circleMorph > 0.001f) {
            float sweep = 92.0f * circleMorph;
            for (int i = 0; i < 4; i++) {
                RenderUtil.drawCrispArcSegment(context, centerX, centerY,
                        targetRadius, 0.82f, -91.0f + i * 90.0f, sweep, color);
            }
        }
    }

    @Unique
    private static void pv$drawCrossArm(DrawContext context, float x, float y,
                                             float width, float height, boolean outline,
                                             float outlineWidth, int outlineColor, int color) {
        if (outline && outlineWidth > 0f) {
            RenderUtil.drawRect(context, x - outlineWidth, y - outlineWidth,
                    width + outlineWidth * 2f, height + outlineWidth * 2f, outlineColor);
        }
        RenderUtil.drawRect(context, x, y, width, height, color);
    }
}
