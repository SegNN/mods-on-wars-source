package com.flpv.mixin;

import com.flpv.client.FLPVLpvoClient;
import com.tacz.guns.api.item.IGun;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.taczso.PipScopeRenderer"},
   remap = false
)
public class TaczsoLpvoZoomMixin {
   @Redirect(
      method = {"refreshZoom"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/api/item/IGun;getAimingZoom(Lnet/minecraft/world/item/ItemStack;)F"
      ),
      remap = false,
      require = 0
   )
   private static float flpv$lpvoZoom(IGun var0, ItemStack var1) {
      return FLPVLpvoClient.zoomFor(var1, var0.getAimingZoom(var1));
   }
}
