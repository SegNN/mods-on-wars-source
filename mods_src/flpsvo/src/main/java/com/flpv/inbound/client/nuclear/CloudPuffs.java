package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.nuclear.model.MushroomModel;
import com.flpv.inbound.nuclear.model.ThermalModel;
import java.util.Arrays;
import net.minecraft.util.Mth;

public final class CloudPuffs {
   private static final double[] BALL = new double[4];
   static final int SPRAY = 15133421;
   private static final double GLOW_IN_SMOKE = 0.85;
   private static final double EMISSIVE = 0.3;
   private final Detonation d;
   private final double fireGround;
   private final float[] now = new float[8];
   private double nowT = Double.NaN;
   private boolean nowLit;

   public CloudPuffs(Detonation var1) {
      this.d = var1;
      double var2 = Math.max(0.0, var1.hobMetres());
      double var4 = ThermalModel.rangeForFluence(5.0, var1.yieldKt(), var1.surface(), var1.visibility());
      this.fireGround = Math.sqrt(Math.max(0.0, var4 * var4 - var2 * var2));
   }

   public static double lifeSeconds(Detonation var0) {
      return MushroomModel.lifeSeconds(var0.yieldKt());
   }

   static double glowScale(double var0) {
      return Math.pow(Math.max(var0, 0.1) / 15.0, 0.25);
   }

   static double glow(double var0, double var2) {
      double var4 = glowScale(var2);
      return 1.0 - smooth(40.0 * var4, 150.0 * var4, var0);
   }

   static double ball(double var0, double var2, double var4) {
      return var0 * var2 * var2 / Math.max(Math.max(var4 * var4, var2 * var2), 1.0E-6);
   }

   static double burn(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(var6, 0.001);
      return (1.0 - smooth(0.92 * var8, 1.04 * var8, var0)) * (0.95 - 0.45 * var2) * var4;
   }

   public static double glowOnSmoke(float var0) {
      return 0.85 * (1.0 - 0.5 * var0) + 0.3;
   }

   public boolean pallLight(MushroomModel.Shape var1, float[] var2) {
      Arrays.fill(var2, 0, 8, 0.0F);
      if (var1 == null) {
         return false;
      } else {
         double var3 = var1.t();
         double var5 = this.d.yieldKt();
         BlackBody.light(MushroomModel.edgeTemperature(var3, var5, this.d.surface()), BALL);
         var2[0] = (float)this.d.blocks(var1.capR());
         var2[1] = (float)glow(var3, var5);
         var2[2] = (float)MushroomField.driftAlong(this.d, var1);
         var2[3] = (float)this.d.blocks(this.fireGround);

         for (int var7 = 0; var7 < 3; var7++) {
            var2[4 + var7] = (float)BALL[var7];
         }

         var2[7] = (float)this.d.blocks(var1.capY());
         return true;
      }
   }

   boolean pallLightNow(ClientNuclear.Active var1, float[] var2) {
      double var3 = var1.seconds(0.0F);
      if (var3 != this.nowT) {
         this.nowLit = this.pallLight(MushroomField.shape(var1, 0.0F), this.now);
         this.nowT = var3;
      }

      System.arraycopy(this.now, 0, var2, 0, this.now.length);
      return this.nowLit;
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = Mth.clamp((var4 - var0) / (var2 - var0), 0.0, 1.0);
      return var6 * var6 * (3.0 - 2.0 * var6);
   }
}
