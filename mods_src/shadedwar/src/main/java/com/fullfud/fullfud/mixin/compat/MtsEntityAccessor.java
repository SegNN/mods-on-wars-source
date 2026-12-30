package com.fullfud.fullfud.mixin.compat;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(
   targets = {"mcinterface1201.WrapperEntity"},
   remap = false
)
public interface MtsEntityAccessor {
   @Accessor("entity")
   Entity fullfud$getEntity();
}
