package ru.pirozhok.pv.mixins.minecraft.client.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import ru.pirozhok.pv.mixins.accessors.LivingEntityRendererAccessor;
import ru.pirozhok.pv.systems.modules.modules.utils.CustomSphereSkin;
import ru.pirozhok.pv.utils.render.ShaderEspRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.type.ProfileComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Unique
    private boolean pv$customSphereSkinChangedHead;

    @Unique
    private ProfileComponent pv$customSphereSkinOriginalHeadProfile;

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), cancellable = true)
    private void pv$hideVanillaPlayer(EntityRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        pv$customSphereSkinChangedHead = false;
        pv$customSphereSkinOriginalHeadProfile = null;

        if (state instanceof PlayerEntityRenderState playerState) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || playerState.id != client.player.getId() || playerState.wearingSkullType == null) {
                return;
            }

            ProfileComponent profile = CustomSphereSkin.getActiveProfileForRender();
            if (profile != null) {
                pv$customSphereSkinOriginalHeadProfile = playerState.wearingSkullProfile;
                pv$customSphereSkinChangedHead = true;
                playerState.wearingSkullProfile = profile;
            }
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("RETURN"))
    private void pv$restoreCustomSphereSkinWornHead(EntityRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (!pv$customSphereSkinChangedHead || !(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }

        playerState.wearingSkullProfile = pv$customSphereSkinOriginalHeadProfile;
        pv$customSphereSkinChangedHead = false;
        pv$customSphereSkinOriginalHeadProfile = null;
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/entity/model/EntityModel;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V",
                    shift = At.Shift.BEFORE
            )
    )
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void pv$captureShaderEsp(
            net.minecraft.client.render.entity.state.LivingEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        LivingEntityRenderer livingRenderer = (LivingEntityRenderer) (Object) this;
        ShaderEspRenderer.captureLiving(
                state,
                matrices,
                (Model) livingRenderer.getModel(),
                ((LivingEntityRendererAccessor) livingRenderer).pirozhokvisuals$getFeatures(),
                livingRenderer.getTexture(state)
        );
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;pop()V"
            )
    )
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void pv$renderChinaHat(
            net.minecraft.client.render.entity.state.LivingEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (!(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }
        LivingEntityRenderer renderer = (LivingEntityRenderer) (Object) this;
        if (renderer.getModel() instanceof net.minecraft.client.render.entity.model.PlayerEntityModel playerModel) {
            ru.pirozhok.pv.systems.modules.modules.visual.ChinaHat.renderForPlayer(
                    playerState, playerModel, matrices, vertexConsumers, light);
            ru.pirozhok.pv.cosmetics.CosmeticRenderer.render(playerState, playerModel, matrices, vertexConsumers);
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL")
    )
    private void pv$drawHitRange(
            net.minecraft.client.render.entity.state.LivingEntityRenderState state,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        ru.pirozhok.pv.systems.modules.modules.visual.HitRange config = ru.pirozhok.pv.systems.modules.modules.visual.HitRange.getInstance();
        if (config == null || !config.isEnabled()) {
            return;
        }

        if (!(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }

        net.minecraft.client.network.ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }

        if (player.getId() == playerState.id) {
            return;
        }

        net.minecraft.util.math.Vec3d pos = new net.minecraft.util.math.Vec3d(state.x, state.y, state.z);
        if (!pos.isInRange(player.getPos(), config.maxDistance.get())) {
            return;
        }

        if (config.nearestOnly.get()) {
            if (config.getNearest() == null || config.getNearest().getId() != playerState.id) {
                return;
            }
        }

        if (playerState.deathTime > 0.0f || playerState.invisibleToPlayer || playerState.sleepingDirection != null) {
            return;
        }

        ru.pirozhok.pv.utils.render.HitRangeCircleRenderer.drawCircle(matrices, vertexConsumers, playerState);
    }
}
