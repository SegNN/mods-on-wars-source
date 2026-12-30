package com.flpv.inbound.strike;

import com.flpv.inbound.entity.BunkerBusterEntity;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Propagation;
import net.minecraft.world.phys.Vec3;

public final class Hearing {
   public static final int MAX_DELAY = 1200;
   public static final double RANGE = 20580.0;

   private Hearing() {
   }

   public static double height(Vec3 var0, Vec3 var1) {
      return Math.max(0.0, var0.y - var1.y + 1.7);
   }

   public static double margin(StrikeProjectile var0, Vec3 var1, Propagation.Weather var2) {
      Vec3 var3 = var0.position();
      double var4 = var3.distanceTo(var1);
      if (var4 > 20580.0) {
         return Double.NEGATIVE_INFINITY;
      } else {
         Propagation.Path var6 = Propagation.Path.over(var4, height(var3, var1), var2);
         return var0.airframe().noise().margin(var0.flightPhase(), var0.phaseAge(), var0.velocity().length(), drilling(var0), var6);
      }
   }

   public static boolean audible(StrikeProjectile var0, Vec3 var1, Propagation.Weather var2) {
      return margin(var0, var1, var2) > 0.0;
   }

   public static double range(StrikeProjectile var0, double var1, Propagation.Weather var3) {
      return range(var0.airframe().noise(), var0.flightPhase(), var0.phaseAge(), var0.velocity().length(), drilling(var0), var1, var3);
   }

   public static double range(Noise var0, FlightPhase var1, double var2, double var4, boolean var6, double var7, Propagation.Weather var9) {
      double var10 = 1.0;
      double var12 = 20580.0;
      if (!heard(var0, var1, var2, var4, var6, var10, var7, var9)) {
         return 0.0;
      } else if (heard(var0, var1, var2, var4, var6, var12, var7, var9)) {
         return var12;
      } else {
         for (int var14 = 0; var14 < 40; var14++) {
            double var15 = Math.sqrt(var10 * var12);
            if (heard(var0, var1, var2, var4, var6, var15, var7, var9)) {
               var10 = var15;
            } else {
               var12 = var15;
            }
         }

         return var10;
      }
   }

   private static boolean heard(Noise var0, FlightPhase var1, double var2, double var4, boolean var6, double var7, double var9, Propagation.Weather var11) {
      Propagation.Path var12 = Propagation.Path.over(var7, Math.min(var7, var9) + 1.7, var11);
      return var0.margin(var1, var2, var4, var6, var12) > 0.0;
   }

   private static boolean drilling(StrikeProjectile var0) {
      return var0 instanceof BunkerBusterEntity var1 && var1.isDrilling();
   }
}
