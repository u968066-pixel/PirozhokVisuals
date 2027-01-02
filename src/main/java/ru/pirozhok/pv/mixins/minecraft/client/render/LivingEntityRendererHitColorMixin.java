package ru.pirozhok.pv.mixins.minecraft.client.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import ru.pirozhok.pv.systems.modules.modules.visual.HitColor;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererHitColorMixin {

    @Unique
    private static final Identifier WHITE_TEXTURE = Identifier.of("minecraft", "textures/misc/white.png");

    @Unique
    private boolean pv$hitColorHurt = false;

    @Unique
    private VertexConsumerProvider pv$hitColorVcp = null;

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD")
    )
    private void pv$hitColorCaptureState(LivingEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        pv$hitColorHurt = state.hurt;
        pv$hitColorVcp = vertexConsumers;
        HitColor.setEntityHurt(state.hurt);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("RETURN")
    )
    private void pv$hitColorClearState(LivingEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        pv$hitColorHurt = false;
        pv$hitColorVcp = null;
        HitColor.setEntityHurt(false);
    }

    @WrapOperation(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/entity/model/EntityModel;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"
            )
    )
    private void pv$hitColorWrapModelRender(EntityModel<?> model, MatrixStack matrices, VertexConsumer vertexConsumer, int light, int overlay, int color, Operation<Void> original) {
        HitColor module = HitColor.active();
        if (module != null && module.shouldColorBody() && pv$hitColorHurt && pv$hitColorVcp != null) {
            vertexConsumer = pv$hitColorVcp.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE));
            color = module.getHitColor();
        }
        original.call(model, matrices, vertexConsumer, light, overlay, color);
    }
}
