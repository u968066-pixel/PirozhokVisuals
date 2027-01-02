package ru.pirozhok.pv.mixins.accessors;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int pv$getX();

    @Accessor("y")
    int pv$getY();

    @Accessor("focusedSlot")
    Slot getFocusedSlot();
}
