package com.flpv.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.util.math.MathUtil"},
   remap = false
)
public abstract class TaczQuaternionMixin {
   @ModifyArg(
      method = {"getAngleAndAxis(Lorg/joml/Quaternionf;)Lorg/apache/commons/lang3/tuple/Pair;", "getAngleAndAxis([F)Lorg/apache/commons/lang3/tuple/Pair;"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/Math;acos(D)D"
      ),
      index = 0,
      remap = false,
      require = 0
   )
   private static double flpv$cosine(double var0) {
      return var0 > 1.0 ? 1.0 : (var0 < -1.0 ? -1.0 : var0);
   }
}
