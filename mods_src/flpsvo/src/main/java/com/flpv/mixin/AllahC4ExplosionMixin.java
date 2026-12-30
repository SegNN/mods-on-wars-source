package com.flpv.mixin;

import com.flpv.compat.c4.FLPVC4Blast;
import com.flpv.server.FLPVExplosions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.example.remotec4.item.C4Explosion"},
   remap = false
)
public abstract class AllahC4ExplosionMixin {
   @ModifyConstant(
      method = {"detonateAt"},
      constant = {@Constant(
         floatValue = 4.0F
      )},
      require = 0
   )
   private static float flpv$power(float var0) {
      return var0 * 2.0F;
   }

   @ModifyConstant(
      method = {"detonateAt"},
      constant = {@Constant(
         doubleValue = 4.0
      )},
      require = 0
   )
   private static double flpv$vehicleRadius(double var0) {
      return var0 * 2.0;
   }

   @Inject(
      method = {"detonateAt"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$before(ServerLevel var0, Entity var1, Vec3 var2, ServerPlayer var3, CallbackInfo var4) {
      if (FLPVExplosions.off()) {
         var4.cancel();
      } else {
         FLPVC4Blast.beforeBlast(var3);
      }
   }

   @Inject(
      method = {"detonateAt"},
      at = {@At("TAIL")},
      require = 0
   )
   private static void flpv$after(ServerLevel var0, Entity var1, Vec3 var2, ServerPlayer var3, CallbackInfo var4) {
      FLPVC4Blast.afterBlast(var0, var1, var2, var3);
   }
}
