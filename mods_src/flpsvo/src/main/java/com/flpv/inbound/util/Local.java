package com.flpv.inbound.util;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Local {
   private Local() {
   }

   public static Vec3 offset(float var0, float var1, double var2, double var4, double var6) {
      float var8 = Mth.cos((var0 + 90.0F) * (float) (Math.PI / 180.0));
      float var9 = Mth.sin((var0 + 90.0F) * (float) (Math.PI / 180.0));
      float var10 = Mth.cos(-var1 * (float) (Math.PI / 180.0));
      float var11 = Mth.sin(-var1 * (float) (Math.PI / 180.0));
      float var12 = Mth.cos((-var1 + 90.0F) * (float) (Math.PI / 180.0));
      float var13 = Mth.sin((-var1 + 90.0F) * (float) (Math.PI / 180.0));
      Vec3 var14 = new Vec3(var8 * var10, var11, var9 * var10);
      Vec3 var15 = new Vec3(var8 * var12, var13, var9 * var12);
      Vec3 var16 = var14.cross(var15).scale(-1.0);
      return new Vec3(
         var14.x * var6 + var15.x * var4 + var16.x * var2,
         var14.y * var6 + var15.y * var4 + var16.y * var2,
         var14.z * var6 + var15.z * var4 + var16.z * var2
      );
   }

   public static Vec3 at(Vec3 var0, float var1, float var2, double var3, double var5, double var7) {
      return var0.add(offset(var1, var2, var3, var5, var7));
   }

   public static Vec3 horizontal(float var0) {
      return new Vec3(-Mth.sin(var0 * (float) (Math.PI / 180.0)), 0.0, Mth.cos(var0 * (float) (Math.PI / 180.0)));
   }
}
