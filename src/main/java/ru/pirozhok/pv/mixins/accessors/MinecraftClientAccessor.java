package ru.pirozhok.pv.mixins.accessors;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.ProfileKeys;
import net.minecraft.client.session.Session;
import net.minecraft.client.gl.Framebuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
    @Accessor("itemUseCooldown")
    void setItemUseCooldown(int itemUseCooldown);

    @Mutable
    @Accessor("session")
    void pv$setSession(Session session);

    @Mutable
    @Accessor("profileKeys")
    void pv$setProfileKeys(ProfileKeys profileKeys);

    @Mutable
    @Accessor("framebuffer")
    void pv$setFramebuffer(Framebuffer framebuffer);
}
