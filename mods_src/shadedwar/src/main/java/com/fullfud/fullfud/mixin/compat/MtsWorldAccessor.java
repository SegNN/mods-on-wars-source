package com.fullfud.fullfud.mixin.compat;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(
   targets = {"mcinterface1201.WrapperWorld"},
   remap = false
)
public interface MtsWorldAccessor {
   @Accessor("world")
   Level fullfud$getLevel();
}
