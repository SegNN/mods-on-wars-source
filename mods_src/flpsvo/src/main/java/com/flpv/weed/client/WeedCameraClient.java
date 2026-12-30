package com.flpv.weed.client;

import com.flpv.weed.WeedStashEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class WeedCameraClient {
   private WeedCameraClient() {
   }

   public static double inFrame() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.level != null) {
         Vec3 var1 = var0.player.getEyePosition();
         Vec3 var2 = var0.player.getLookAngle();
         double var3 = Math.cos(Math.toRadians(30.0));
         double var5 = -1.0;

         for (WeedStashEntity var8 : var0.level.getEntitiesOfClass(WeedStashEntity.class, var0.player.getBoundingBox().inflate(6.5))) {
            Vec3 var9 = var8.position().add(0.0, 0.15, 0.0).subtract(var1);
            double var10 = var9.length();
            if (var10 <= 6.5 && var9.normalize().dot(var2) >= var3 && (var5 < 0.0 || var10 < var5)) {
               var5 = var10;
            }
         }

         return var5;
      } else {
         return -1.0;
      }
   }
}
