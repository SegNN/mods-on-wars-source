package com.flpv.config;

public final class FLPVVehicleDamageConfig {
   public static float BULLET_MULTIPLIER = 1.6F;
   public static float CANNON_MULTIPLIER = 2.5F;
   public static float EXPLOSION_MULTIPLIER = 2.0F;
   public static float COLLISION_MULTIPLIER = 3.0F;
   public static float SHRAPNEL_MULTIPLIER = 1.8F;

   private FLPVVehicleDamageConfig() {
   }

   public static float getVehicleDamageMultiplier(String var0, String var1) {
      if (var0 == null) {
         var0 = "";
      }

      if (var1 == null) {
         var1 = "";
      }

      String var2 = var0.toLowerCase();
      String var3 = var1.toLowerCase();
      if (var2.contains("collision") || var2.contains("crash") || var2.contains("vehicle_hit") || var3.contains("vehicle")) {
         return COLLISION_MULTIPLIER;
      } else if (var2.contains("cannon")
         || var2.contains("shell")
         || var2.contains("apds")
         || var2.contains("he_shell")
         || var3.contains("cannon")
         || var3.contains("shell")) {
         return CANNON_MULTIPLIER;
      } else if (var2.contains("shrapnel") || var3.contains("shrapnel")) {
         return SHRAPNEL_MULTIPLIER;
      } else if (var2.contains("explosion") || var3.contains("explosion") || var3.contains("blast")) {
         return EXPLOSION_MULTIPLIER;
      } else {
         return !var2.contains("bullet") && !var2.contains("gun") && !var3.contains("bullet") && !var3.contains("projectile")
            ? BULLET_MULTIPLIER
            : BULLET_MULTIPLIER;
      }
   }
}
