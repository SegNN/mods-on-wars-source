package com.flpv.mixin;

import com.flpv.server.AutosaveSpread;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerList.class})
public abstract class PlayerSavesSpreadMixin {
   @Inject(
      method = {"saveAll", "m_11302_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$oneByOne(CallbackInfo var1) {
      if (AutosaveSpread.players((PlayerList)(Object)this)) {
         var1.cancel();
      }
   }
}
