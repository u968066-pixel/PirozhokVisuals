package ru.pirozhok.pv.mixins.minecraft.entity;

import ru.pirozhok.pv.systems.modules.modules.visual.JumpEffect;
import ru.pirozhok.pv.systems.modules.modules.visual.JumpCircle;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityJumpMixin {

    @Inject(method = "jump", at = @At("TAIL"))
    private void pv$onJump(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ClientPlayerEntity clientPlayer)) return;
        if (MinecraftClient.getInstance().player != clientPlayer) return;
        JumpEffect.onLocalPlayerJump();
        JumpCircle.onLocalPlayerJump();
        ru.pirozhok.pv.systems.modules.modules.visual.JumpCube.onPlayerJump();
    }
}
