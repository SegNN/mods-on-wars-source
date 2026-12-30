package com.fullfud.fullfud.common.entity.drone;

public final class P1SunPack {
   public static final int CAPACITY_MAH = 4500;
   public static final float USABLE_FRACTION = 0.85F;
   public static final float IDLE_AMPS = 2.0F;
   public static final float FULL_AMPS = 90.0F;
   private static final double TICK_SECONDS = 0.05;
   private static final float SAG_VOLTS_PER_AMP = 0.0042F;

   private P1SunPack() {
   }

   public static float current(boolean armed, float throttle) {
      if (!armed) {
         return 0.3F;
      } else {
         float t = Math.max(0.0F, Math.min(1.0F, Float.isFinite(throttle) ? throttle : 0.0F));
         return 2.0F + 88.0F * (float)Math.pow(t, 1.5);
      }
   }

   public static double drawPerTick(boolean armed, float throttle) {
      double usableAmpHours = 3.825;
      return current(armed, throttle) * 0.05 / 3600.0 / 3.825;
   }

   public static int usedMah(float charge) {
      return Math.round((1.0F - Math.max(0.0F, Math.min(1.0F, charge))) * 4500.0F * 0.85F);
   }

   public static float cellVolts(float charge, float amps) {
      float c = Math.max(0.0F, Math.min(1.0F, charge));
      float resting = 3.5F + 0.45F * c + 0.25F * c * c * c;
      return resting - 0.0042F * amps;
   }
}
