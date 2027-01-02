package ru.pirozhok.pv.mixins.minecraft.entity;

import ru.pirozhok.pv.systems.modules.modules.visual.SeeInvisible;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntitySeeInvisibleMixin {

    @Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
    private void pv$revealInvisible(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        if (SeeInvisible.shouldReveal(player)) {
            cir.setReturnValue(false);
        }
    }
}
