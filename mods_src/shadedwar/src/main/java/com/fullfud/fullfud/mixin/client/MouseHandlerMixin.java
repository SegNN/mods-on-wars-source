package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.screen.ShahedMonitorScreen;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({MouseHandler.class})
public abstract class MouseHandlerMixin {
   @Redirect(
      method = {"turnPlayer"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
      )
   )
   private void fullfud$keepOperatorFacing(LocalPlayer player, double yaw, double pitch) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null || !(minecraft.getCameraEntity() instanceof FpvDroneEntity) || minecraft.screen != null) {
         if (minecraft == null || !(minecraft.getCameraEntity() instanceof ShahedDroneEntity) || !(minecraft.screen instanceof ShahedMonitorScreen)) {
            player.turn(yaw, pitch);
         }
      }
   }
}
