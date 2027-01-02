package ru.pirozhok.pv.mixins.minecraft.client.render.entity;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import ru.pirozhok.pv.systems.modules.modules.client.Globals;
import ru.pirozhok.pv.utils.font.CustomFontRenderer;
import ru.pirozhok.pv.utils.font.CustomFontRenderer.FontWeight;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

@Mixin(EntityRenderer.class)
public class NametagLogoMixin {
    private static DrawContext pv$logoContext;
    private static final float LOGO_SIZE = 9.0f;
    private static final float OFFSET_Y = -1.8f;

    @ModifyVariable(
            method = "renderLabelIfPresent",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    private Text pv$addSpaces(Text original, EntityRenderState state) {
        if (!(state instanceof PlayerEntityRenderState playerState)) return original;
        if (playerState.name == null || playerState.name.isEmpty()) return original;
        if (!Globals.nametagsEnabled()) return original;
        if (original == playerState.playerName) return original;
        if (!pv$hasLogoTarget(original == null ? "" : original.getString(), playerState)) return original;
        return original.copy().append(Text.literal(Globals.LOGO_SPACES));
    }

    @Inject(
            method = "renderLabelIfPresent",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;pop()V")
    )
    private void pv$renderLogo(EntityRenderState state, Text text, MatrixStack matrices,
                                   VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (!(state instanceof PlayerEntityRenderState playerState)) return;
        if (playerState.name == null || playerState.name.isEmpty()) return;
        if (!Globals.nametagsEnabled()) return;
        if (text == playerState.playerName) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || text == null) return;

        String label = text.getString();
        if (!pv$hasLogoTarget(label, playerState)) return;

        if (vertexConsumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw();
        }

        TextRenderer textRenderer = mc.textRenderer;
        float spaceWidth = textRenderer.getWidth(Globals.LOGO_SPACES);
        boolean alreadyPadded = label.endsWith(Globals.LOGO_SPACES);
        float fullWidth = textRenderer.getWidth(text) + (alreadyPadded ? 0f : spaceWidth);
        float contentWidth = fullWidth - spaceWidth;
        float startX = -fullWidth / 2f;
        float logoX = startX + contentWidth + spaceWidth * 0.5f - LOGO_SIZE * 0.86f;

        RenderStateSnapshot renderState = RenderStateSnapshot.capture();
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

            if (pv$logoContext == null) {
                pv$logoContext = new DrawContext(mc, mc.getBufferBuilders().getEntityVertexConsumers());
            }
            DrawContext ctx = pv$logoContext;
            ctx.getMatrices().push();
            ctx.getMatrices().peek().getPositionMatrix().set(matrices.peek().getPositionMatrix());
            CustomFontRenderer.drawText(ctx, Globals.LOGO_ICON, logoX, OFFSET_Y + 3.5f,
                    LOGO_SIZE, Globals.LOGO_COLOR, FontWeight.LOGO);
            ctx.getMatrices().pop();
        } finally {
            renderState.restore();
        }
    }

    private boolean pv$hasLogoTarget(String label, PlayerEntityRenderState playerState) {
        if (Globals.findPvUser(label).found()) return true;
        if (Globals.isPvUser(playerState.name)) {
            Globals.rememberVisibleAlias(label, playerState.name);
            return true;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSession() == null) return false;
        if (mc.world != null) {
            net.minecraft.entity.Entity entity = mc.world.getEntityById(playerState.id);
            if (entity instanceof net.minecraft.entity.player.PlayerEntity player
                    && Globals.isPvUuid(player.getUuidAsString())) {
                Globals.rememberVisibleAlias(label, playerState.name, player.getUuidAsString());
                return true;
            }
        }
        return "FakePlayer".equals(playerState.name);
    }

    /**
     * The logo is drawn right after the entity buffers were flushed, where GL
     * sits at the render-layer baseline. Only the Java-side RenderSystem state
     * is captured; GL state is reset to that baseline instead of being read back
     * with glGet*, which stalls threaded drivers once per nametag.
     */
    private record RenderStateSnapshot(ShaderProgram shader, int texture0, int texture1, int texture2,
                                       float[] shaderColor) {
        private static RenderStateSnapshot capture() {
            return new RenderStateSnapshot(
                    RenderSystem.getShader(),
                    RenderSystem.getShaderTexture(0),
                    RenderSystem.getShaderTexture(1),
                    RenderSystem.getShaderTexture(2),
                    RenderSystem.getShaderColor().clone()
            );
        }

        private void restore() {
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            if (shader != null) RenderSystem.setShader(shader);
            RenderSystem.setShaderTexture(0, texture0);
            RenderSystem.setShaderTexture(1, texture1);
            RenderSystem.setShaderTexture(2, texture2);
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            RenderSystem.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
        }
    }
}
