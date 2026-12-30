package com.fullfud.fullfud.common.entity.drone;

public final class DroneBattery {
   public static final float USABLE_FRACTION = 0.85F;
   public static final float REFERENCE_CELL_VOLTS = 4.0F;
   private static final double TICK_SECONDS = 0.05;
   private static final float CELL_OHM_MAH = 12.0F;

   private DroneBattery() {
   }

   public static float restingCellVolts(float charge) {
      float c = clampUnit(charge);
      return 3.5F + 0.45F * c + 0.25F * c * c * c;
   }

   public static float cellVolts(float charge, float amps, int capacityMah) {
      return Math.max(2.8F, restingCellVolts(charge) - Math.max(0.0F, amps) * cellResistance(capacityMah));
   }

   public static float cellResistance(int capacityMah) {
      return 12.0F / Math.max(50, capacityMah);
   }

   public static double drawPerTick(float amps, int capacityMah) {
      double usableAmpHours = Math.max(50, capacityMah) * 0.85F / 1000.0;
      return Math.max(0.0F, amps) * 0.05 / 3600.0 / usableAmpHours;
   }

   public static int usedMah(float charge, int capacityMah) {
      return Math.round((1.0F - clampUnit(charge)) * capacityMah * 0.85F);
   }

   private static float clampUnit(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
   }
}
