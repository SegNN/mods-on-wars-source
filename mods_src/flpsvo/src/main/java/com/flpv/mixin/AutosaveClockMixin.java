package com.flpv.mixin;

import com.flpv.server.AutosaveSpread;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MinecraftServer.class})
public abstract class AutosaveClockMixin {
   @ModifyConstant(
      method = {"tickServer", "m_5705_"},
      constant = {@Constant(
         intValue = 6000
      )},
      remap = false,
      require = 0
   )
   private int flpv$every(int var1) {
      return AutosaveSpread.every();
   }

   @Inject(
      method = {"tickServer", "m_5705_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$oneMore(BooleanSupplier var1, CallbackInfo var2) {
      AutosaveSpread.step((MinecraftServer)(Object)this);
   }
}
