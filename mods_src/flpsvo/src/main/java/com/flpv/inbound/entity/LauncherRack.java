package com.flpv.inbound.entity;

import com.flpv.inbound.strike.WeaponType;

public enum LauncherRack {
   DRONE(15.0F, 5, 16, 12, 24),
   MISSILE(40.0F, 2, 16, 12, 24),
   ROCKET(50.0F, 40, 8, 10, 1200),
   LOITER(20.0F, 5, 16, 12, 24);

   private final float elevation;
   private final int slots;
   private final int spacing;
   private final int minReady;
   private final int busyTicks;

   private LauncherRack(float var3, int var4, int var5, int var6, int var7) {
      this.elevation = var3;
      this.slots = var4;
      this.spacing = var5;
      this.minReady = var6;
      this.busyTicks = var7;
   }

   public static LauncherRack of(WeaponType var0) {
      LauncherRack var1 = var0.spec().rack();
      return var1 != null ? var1 : DRONE;
   }

   public float elevation() {
      return this.elevation;
   }

   public int slots() {
      return this.slots;
   }

   public int spacing() {
      return this.spacing;
   }

   public int minReady() {
      return this.minReady;
   }

   public int busyTicks() {
      return this.busyTicks;
   }

   double[] slotOffset(int var1) {
      return switch (this) {
         case MISSILE -> new double[]{var1 == 0 ? 0.62 : -0.62, 0.64, 3.3};
         case ROCKET -> {
            int var3 = var1 % 10;
            int var4 = 3 - var1 / 10;
            yield new double[]{1.35F - var3 * 0.3F, 0.3 + var4 * 0.3F, 1.6F};
         }
         case LOITER -> new double[]{LauncherEntity.loiterLeft(var1), LauncherEntity.loiterUp(var1), 0.93};
         case DRONE -> new double[]{0.0, 0.45 + 0.8 * var1, 2.0};
      };
   }
}
