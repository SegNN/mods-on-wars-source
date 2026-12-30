package com.flpv.siren;

public final class SirenMotor {
   public static final float DT = 0.05F;
   public static final float DRAG = 0.19F;
   public static final float FRICTION = 0.012F;
   private static final float W0 = 1.8F;
   private static final float SLOPE = 0.2525F;
   private static final float T_MAX = 0.34F;
   private float speed;

   public float speed() {
      return this.speed;
   }

   public void setSpeed(float var1) {
      this.speed = Math.max(0.0F, Math.min(1.0F, var1));
   }

   public float tick(boolean var1) {
      float var2 = -0.19F * this.speed * this.speed - 0.012F;
      if (var1) {
         var2 += Math.min(0.34F, 0.2525F * (1.8F - this.speed));
      }

      this.speed += var2 * 0.05F;
      if (this.speed < 0.0F) {
         this.speed = 0.0F;
      }

      if (this.speed > 1.0F) {
         this.speed = 1.0F;
      }

      return this.speed;
   }

   public static boolean isPowered(long var0, int var2, int var3, int var4) {
      if (var0 < 0L) {
         return false;
      } else if (var0 < var2) {
         return true;
      } else {
         long var5 = (var0 - var2) % Math.max(1, var3 + var4);
         return var5 >= var4;
      }
   }

   public static float reconstruct(long var0, long var2, long var4, int var6, int var7, int var8) {
      if (var0 < 0L) {
         return 0.0F;
      } else {
         SirenMotor var9 = new SirenMotor();
         long var10 = var2 >= var0 ? Math.min(var2, var4) : var4;
         long var12 = Math.max(var0, var10 - 2400L);
         if (var12 > var0) {
            var9.speed = 0.75F;
         }

         for (long var14 = var12; var14 < var10; var14++) {
            var9.tick(isPowered(var14 - var0, var6, var7, var8));
         }

         if (var2 >= var0) {
            for (long var16 = Math.max(var2, var4 - 1200L); var16 < var4 && var9.speed > 0.0F; var16++) {
               var9.tick(false);
            }
         }

         return var9.speed;
      }
   }
}
