package com.flpv.mixin;

import com.flpv.client.DroneFireInput;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.client.FpvPilotInput"},
   remap = false
)
public abstract class ShadedWarFireInputMixin {
   @ModifyArg(
      method = {"tickControls"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/fullfud/fullfud/core/network/packet/FpvControlPacket;<init>(Ljava/util/UUID;FFFFFFFFFFFFFFFBI)V"
      ),
      index = 16,
      require = 0
   )
   private static byte flpv$fire(
      UUID var0,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      byte var16,
      int var17
   ) {
      return DroneFireInput.action(var0, var16);
   }
}
