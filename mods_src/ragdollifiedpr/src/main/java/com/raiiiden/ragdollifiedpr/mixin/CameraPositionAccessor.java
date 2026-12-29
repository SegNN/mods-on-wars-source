package com.raiiiden.ragdollifiedpr.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Camera.class})
public interface CameraPositionAccessor {
    @Invoker("setPosition")
    void ragdollifiedpr$setPosition(double var1, double var3, double var5);
}
