package com.flpv.vehicledmg.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BlastSoundPlan {
   public static final String EXPLODE = "entity.generic.explode";
   public static final String THUNDER = "entity.lightning_bolt.thunder";
   public static final String CRACK = "crack";
   public static final String BOOM = "boom";
   public static final String RUMBLE = "rumble";
   public static final String THUMP = "thump";
   public static final String THUMP_LATE = "thump_late";

   private BlastSoundPlan() {
   }

   public static double cabFactor(VehicleClass var0, double var1) {
      double var3 = Math.max(0.05, Math.min(1.0, var1));
      if (var0 == null) {
         return 1.0;
      } else {
         switch (var0) {
            case TANK:
            case APC:
               return var3;
            case TRUCK:
            case SUV:
            case CAR:
               return 1.0 - (1.0 - var3) * 0.4;
            case AIR:
               return 1.0 - (1.0 - var3) * 0.3;
            default:
               return 1.0;
         }
      }
   }

   public static List<BlastSoundPlan.Layer> plan(VehicleDamageConfig.Sound var0, double var1, double var3, double var5, double var7, double var9) {
      ArrayList var11 = new ArrayList();
      if (var0 != null && var0.enabled && !(var1 < 0.0) && !Double.isNaN(var1)) {
         double var12 = Math.max(0.0, var0.volume) * Math.max(0.0, Math.min(1.0, var5));
         if (var12 < 0.02) {
            return var11;
         } else {
            double var14 = Math.max(16.0, var0.maxDistance) * var12;
            double var16 = Math.max(0.7, Math.min(1.5, var3 / 3.5));
            double var18 = var5 < 0.999 ? 0.9 : 1.0;
            double var20 = Math.min(var14, Math.max(48.0, 72.0 * var16) * var12);
            if (var1 <= var20) {
               var11.add(
                  new BlastSoundPlan.Layer(
                     "crack", "entity.generic.explode", var20 / 16.0, (0.8 - 0.05 * (var16 - 1.0) + (var7 - 0.5) * 0.16) * var18, (int)(var1 / 30.0)
                  )
               );
            }

            double var22 = Math.min(var14, Math.max(32.0, 56.0 * var16) * var12);
            if (var1 <= var22) {
               var11.add(new BlastSoundPlan.Layer("boom", "entity.generic.explode", var22 / 16.0, (0.5 + var9 * 0.06) * var18, 1 + (int)(var1 / 20.0)));
            }

            if (var1 <= 16.0) {
               var11.add(
                  new BlastSoundPlan.Layer(
                     "rumble", "entity.lightning_bolt.thunder", Math.min(1.0, 0.8 * var12), (0.6 + (var9 - 0.5) * 0.1) * var18, 5 + (int)(var1 / 10.0)
                  )
               );
            }

            if (var1 >= var0.distantFrom && var1 <= var14) {
               int var24 = (int)Math.round(var1 / 8.0);
               var11.add(new BlastSoundPlan.Layer("thump", "entity.generic.explode", var14 / 16.0, (0.5 + var7 * 0.04) * var18, var24));
               if (var1 >= 0.6 * var14) {
                  var11.add(new BlastSoundPlan.Layer("thump_late", "entity.generic.explode", var14 / 16.0, (0.5 + var9 * 0.04) * var18, var24 + 3));
               }
            }

            return var11;
         }
      } else {
         return var11;
      }
   }

   public static final class Layer {
      public final String name;
      public final String event;
      public final float volume;
      public final float pitch;
      public final int delayTicks;

      Layer(String var1, String var2, double var3, double var5, int var7) {
         this.name = var1;
         this.event = var2;
         this.volume = (float)var3;
         this.pitch = (float)Math.max(0.5, Math.min(2.0, var5));
         this.delayTicks = Math.max(0, var7);
      }

      public double range() {
         return this.volume >= 1.0F ? 16.0 * this.volume : 16.0;
      }

      @Override
      public String toString() {
         return this.name + "[" + this.event + " v=" + String.format(Locale.ROOT, "%.2f p=%.2f", this.volume, this.pitch) + " +" + this.delayTicks + "t]";
      }
   }
}
