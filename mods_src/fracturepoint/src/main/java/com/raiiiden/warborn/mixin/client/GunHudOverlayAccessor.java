package com.raiiiden.warborn.mixin.client;

import com.tacz.guns.client.gui.overlay.GunHudOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {GunHudOverlay.class},
   remap = false
)
public interface GunHudOverlayAccessor {
   @Accessor(
      value = "cacheInventoryAmmoCount",
      remap = false
   )
   static int getCacheInventoryAmmoCount() {
      throw new AssertionError();
   }

   @Accessor(
      value = "cacheInventoryAmmoCount",
      remap = false
   )
   static void setCacheInventoryAmmoCount(int value) {
      throw new AssertionError();
   }
}
