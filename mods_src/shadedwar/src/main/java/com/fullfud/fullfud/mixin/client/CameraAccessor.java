package com.fullfud.fullfud.mixin.client;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Camera.class})
public interface CameraAccessor {
   @Invoker("setPosition")
   void fullfud$setPosition(double var1, double var3, double var5);
}
