package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.fx.layer.HeatPass;
import com.flpv.inbound.client.fx.smoke.FirePlume;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.CloudModel;
import com.flpv.inbound.nuclear.model.HobBlast;
import com.flpv.inbound.nuclear.model.MushroomModel;
import com.flpv.inbound.nuclear.model.ShockOptics;
import net.minecraft.world.phys.Vec3;

public final class NukeHeat {
   static final double FADE_FROM_KPA = 2.0 * Detonation.HIT_KPA;
   private static final double[] DN = new double[4];
   private static final double[] CENTRE = new double[3];

   private NukeHeat() {
   }

   public static void heat(Vec3 var0, float var1, HeatPass.Frame var2) {
      for (ClientNuclear.Active var4 : ClientNuclear.detonations()) {
         if (!(var4.ticks(var1) <= 0.0)) {
            ball(var4, var0, var1, var2);
            storm(var4, var0, var2);
         }
      }
   }

   static double seen(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, (var0 - Detonation.HIT_KPA) / (FADE_FROM_KPA - Detonation.HIT_KPA)));
      return var2 * var2 * (3.0 - 2.0 * var2);
   }

   static boolean jumps(Detonation var0, double var1, double var3, double[] var5) {
      boolean var6 = false;
      Vec3 var7 = var0.burst();
      double var8 = Math.max(0.0, var0.hobMetres());
      boolean var10 = !var0.surface() && var8 > 0.0;

      for (int var11 = 0; var11 < 4; var11++) {
         double var12 = var3 + (1.0 - var3) * var11 / 3.0;
         double var14 = Math.sqrt(Math.max(0.0, 1.0 - var12 * var12));
         Vec3 var16 = new Vec3(var7.x + var1 * var14, var7.y + var1 * var12, var7.z);
         boolean var17 = var11 == 0 && var0.metres(var1 * var14) >= HobBlast.machStem(var8, var0.yieldKt());
         double var18 = var10 && !var17 ? BlastModel.kpa(HobBlast.freeAirPsi(var0.metres(var1), var0.yieldKt())) : var0.overpressureKpa(var16);
         var5[var11] = ShockOptics.indexJump(var18, 2.77E-4) * seen(var18);
         var6 |= var5[var11] > 0.0;
      }

      return var6;
   }

   private static void front(ClientNuclear.Active var0, Vec3 var1, float var2, HeatPass.Frame var3) {
      Detonation var4 = var0.d;
      double var5 = var0.ticks(var2);
      double var7 = var4.frontRadius(var5);
      if (!(var7 <= 0.0)) {
         double var9 = Math.max(-1.0, Math.min(1.0, (var4.groundY() - var4.burst().y) / var7));
         if (jumps(var4, var7, var9, DN)) {
            double var11 = 0.43 * (var7 - var4.phaseEndRadius(var5));
            Vec3 var13 = var4.burst();
            var3.front(var13.x - var1.x, var13.y - var1.y, var13.z - var1.z, var7, var11, var9, DN);
         }
      }
   }

   private static void ball(ClientNuclear.Active var0, Vec3 var1, float var2, HeatPass.Frame var3) {
      MushroomModel.Shape var4 = MushroomField.shape(var0, var2);
      if (var4 != null) {
         Detonation var5 = var0.d;
         MushroomField.centre(var0, var4, CENTRE);
         double var6 = var5.groundY() + var5.blocks(var4.capBottom());
         double var8 = var5.groundY() + var5.blocks(var4.top());
         double var10 = MushroomModel.edgeTemperature(var4.t(), var5.yieldKt(), var5.surface());
         double var12 = CloudModel.riseSpeed(var4.t(), Math.max(0.0, var5.hobMetres()), var5.yieldKt(), var5.surface());
         var3.hot(CENTRE[0] - var1.x, var6 - var1.y, CENTRE[2] - var1.z, var8 - var6, var5.blocks(var4.capR()), var10, var12);
      }
   }

   private static void storm(ClientNuclear.Active var0, Vec3 var1, HeatPass.Frame var2) {
      FireStorm var3 = var0.storm;
      int var4 = var3.cells();
      if (FireStorms.enabled && var4 != 0) {
         double var5 = var3.meanFlame() * var3.gate();
         if (!(var5 <= 0.0)) {
            double var7 = var3.cell();
            double var9 = var5 * var7 * var7;
            Detonation var11 = var0.d;
            FirePlume var12 = new FirePlume(var9, var11.windSpeed(), ClientAir.now().stability());
            Vec3 var13 = var11.burst();
            var2.plumes(
               var13.x - var1.x, var11.groundY() - var1.y, var13.z - var1.z, var12, 1.0, var7 * Math.sqrt(var4 / Math.PI)
            );
         }
      }
   }
}
