package ru.pirozhok.pv.mixins.minecraft.client.gui.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import ru.pirozhok.pv.systems.config.CfgCommand;
import ru.pirozhok.pv.systems.friends.FriendRepo;
import ru.pirozhok.pv.systems.gps.GpsSystem;
import ru.pirozhok.pv.systems.hud.HudElement;
import ru.pirozhok.pv.systems.hud.ContextMenu;
import ru.pirozhok.pv.systems.hud.DragAndDrop;
import ru.pirozhok.pv.systems.hud.Grid;
import ru.pirozhok.pv.systems.modules.modules.visual.Animations;
import ru.pirozhok.pv.systems.modules.modules.client.CustomTheme;
import ru.pirozhok.pv.systems.modules.modules.visual.MouseParticles;
import ru.pirozhok.pv.ui.clickgui.MenuScreen;
import ru.pirozhok.pv.utils.font.CustomFontRenderer;
import ru.pirozhok.pv.utils.font.CustomFontRenderer.FontWeight;
import ru.pirozhok.pv.utils.render.RenderUtil;
import ru.pirozhok.pv.utils.render.blur.GlassUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {

    @Shadow
    protected TextFieldWidget chatField;

    @Unique
    private boolean pv$dragging = false;

    @Unique
    private String pv$friendSuggestion = null;

    @Unique
    private boolean pv$chatFieldTransformPushed = false;

    @Unique
    private boolean pv$chatFieldBackgroundTransformPushed = false;

    protected ChatScreenMixin() {
        super(null);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void pv$chatOpened(CallbackInfo ci) {
        Animations.markChatOpened();
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V",
            ordinal = 0))
    private void pv$pushChatInputBackgroundAnimation(DrawContext ctx, int mx, int my, float delta, CallbackInfo ci) {
        pv$chatFieldBackgroundTransformPushed = false;
        Animations animations = Animations.active();
        if (animations == null) return;

        float progress = animations.chatOpenProgress(true);
        float offsetY = (1f - progress) * 18f;
        float alpha = 0.28f + 0.72f * progress;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, offsetY, 0f);
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        pv$chatFieldBackgroundTransformPushed = true;
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V",
            ordinal = 0,
            shift = At.Shift.AFTER))
    private void pv$popChatInputBackgroundAnimation(DrawContext ctx, int mx, int my, float delta, CallbackInfo ci) {
        if (!pv$chatFieldBackgroundTransformPushed) return;
        ctx.getMatrices().pop();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        pv$chatFieldBackgroundTransformPushed = false;
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/widget/TextFieldWidget;render(Lnet/minecraft/client/gui/DrawContext;IIF)V"))
    private void pv$pushChatInputAnimation(DrawContext ctx, int mx, int my, float delta, CallbackInfo ci) {
        pv$chatFieldTransformPushed = false;
        Animations animations = Animations.active();
        if (chatField == null || animations == null) return;

        float progress = animations.chatOpenProgress(true);
        float offsetY = (1f - progress) * 18f;
        float alpha = 0.28f + 0.72f * progress;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, offsetY, 0f);
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        pv$chatFieldTransformPushed = true;
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/widget/TextFieldWidget;render(Lnet/minecraft/client/gui/DrawContext;IIF)V",
            shift = At.Shift.AFTER))
    private void pv$popChatInputAnimation(DrawContext ctx, int mx, int my, float delta, CallbackInfo ci) {
        if (!pv$chatFieldTransformPushed) return;
        ctx.getMatrices().pop();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        pv$chatFieldTransformPushed = false;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void pv$render(DrawContext ctx, int mx, int my, float delta, CallbackInfo ci) {
        DragAndDrop dad = DragAndDrop.getInstance();
        if (!ContextMenu.isVisible()) {
            dad.updateHover(mx, my);
        }
        GlassUtil.BLUR_OFFSET = CustomTheme.hudBlurLevel();
        if (CustomTheme.hudBlurEnabled()) {
            GlassUtil.beginFrame();
        } else {
            GlassUtil.skipFrame();
        }

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        Grid.render(ctx, delta, dad.isDragging());
        dad.renderHoverOverlay(ctx, mx, my, delta);
        ContextMenu.render(ctx, mx, my, delta);
        MouseParticles.renderScreen(ctx, mx, my, delta);
        pv$updateFriendSuggestion();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void pv$mouseClicked(double mouseX, double mouseY, int button,
                                     CallbackInfoReturnable<Boolean> cir) {
        float mx = (float) mouseX;
        float my = (float) mouseY;

        if (ContextMenu.isVisible() && ContextMenu.mouseClicked(mx, my, button)) {
            cir.setReturnValue(true);
            return;
        }

        DragAndDrop dad = DragAndDrop.getInstance();
        dad.updateHover(mx, my);

        if (button == 0 && dad.getHovered() != null && !pv$isOverChatInput(my)
                && dad.clickHovered(mx, my, button)) {
            cir.setReturnValue(true);
            return;
        }

        if (button == 0 && dad.getHovered() != null && !pv$isOverChatInput(my)) {
            if (dad.startDrag(mx, my)) {
                pv$dragging = true;
                cir.setReturnValue(true);
                return;
            }
        }

        if (button == 1 && !pv$isOverChatInput(my)) {
            if (dad.getHovered() != null) {
                ContextMenu.openSettings(dad.getHovered());
                cir.setReturnValue(true);
            } else {
                ContextMenu.close();
            }
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (ContextMenu.mouseReleased((float) mouseX, (float) mouseY, button)) {
            return true;
        }

        if (button == 0 && pv$dragging) {
            DragAndDrop.getInstance().stopDrag();
            pv$dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (ContextMenu.mouseDragged((float) mouseX, (float) mouseY, button)) {
            return true;
        }

        if (button == 0 && pv$dragging) {
            DragAndDrop.getInstance().drag((float) mouseX, (float) mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void pv$mouseScrolled(double mouseX, double mouseY,
                                      double hAmount, double vAmount,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (ContextMenu.mouseScrolled((float) mouseX, (float) mouseY, vAmount)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void pv$friendSuggestionTab(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (keyCode == GLFW.GLFW_KEY_TAB && pv$friendSuggestion != null && !pv$friendSuggestion.isEmpty()) {
            chatField.write(pv$friendSuggestion);
            pv$updateFriendSuggestion();
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
    private void pv$gpsCommand(String chatText, boolean addToHistory, CallbackInfo ci) {
        if (chatText.trim().startsWith(".gps")) {
            GpsSystem.getInstance().onChatMessage(chatText);
            if (addToHistory) {
                MinecraftClient.getInstance().inGameHud.getChatHud().addToMessageHistory(chatText);
            }
            ci.cancel();
        }
    }

    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
    private void pv$cfgCommand(String chatText, boolean addToHistory, CallbackInfo ci) {
        if (CfgCommand.handle(chatText, addToHistory)) {
            ci.cancel();
        }
    }

    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
    private void pv$friendCommand(String chatText, boolean addToHistory, CallbackInfo ci) {
        if (FriendRepo.handleCommand(chatText, addToHistory)) {
            ci.cancel();
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void pv$onRemoved(CallbackInfo ci) {
        DragAndDrop.getInstance().resetCursor();
    }

    @Unique
    private void pv$updateFriendSuggestion() {
        if (chatField == null) {
            pv$friendSuggestion = null;
            return;
        }

        pv$friendSuggestion = FriendRepo.getSuggestionSuffix(chatField.getText());
        chatField.setSuggestion(pv$friendSuggestion);
    }

    @Unique
    private boolean pv$isOverChatInput(float mouseY) {
        return mouseY >= this.height - 18;
    }
}
