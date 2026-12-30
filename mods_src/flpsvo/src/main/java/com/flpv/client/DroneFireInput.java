package com.flpv.client;

import com.flpv.compat.FLPVDroneFire;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class DroneFireInput {
   private static boolean held = true;
   private static UUID last;

   private DroneFireInput() {
   }

   public static byte action(UUID var0, byte var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (!var0.equals(last)) {
         last = var0;
         held = true;
      }

      boolean var3 = var2.screen == null && var2.options.keyAttack.isDown();
      boolean var4 = var3 && !held;
      held = var3;
      if (var4 && var1 == 0 && var2.level != null) {
         Entity var5 = null;
         if (var2.getCameraEntity() != null && var2.getCameraEntity().getUUID().equals(var0)) {
            var5 = var2.getCameraEntity();
         } else {
            for (Entity var7 : var2.level.entitiesForRendering()) {
               if (var7.getUUID().equals(var0)) {
                  var5 = var7;
               }
            }
         }

         return FLPVDroneFire.ready(var5) ? 3 : var1;
      } else {
         return var1;
      }
   }
}
