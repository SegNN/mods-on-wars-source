package com.flpv.mixin;

import com.flpv.client.FLPVBuildMode;
import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVVehicleSpawnMode;
import com.tacz.guns.client.input.ShootKey;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ShootKey.class},
   remap = false
)
public class ShootKeyMixin {
   @Inject(
      method = {"autoShoot"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void onAutoShoot(ClientTickEvent var0, CallbackInfo var1) {
      if (Minecraft.getInstance().player != null) {
         boolean var2 = false;

         try {
            var2 = FLPVClientData.isKnocked(Minecraft.getInstance().player.getUUID());
         } catch (Exception var5) {
         }

         if (var2 || FLPVBuildMode.active || FLPVVehicleSpawnMode.active) {
            try {
               ShootKey.SHOOT_KEY.setDown(false);
            } catch (Throwable var4) {
            }

            var1.cancel();
         }
      }
   }
}
