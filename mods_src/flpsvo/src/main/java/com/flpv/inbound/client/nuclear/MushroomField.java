package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.client.fx.layer.PallPass;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.nuclear.model.FireballModel;
import com.flpv.inbound.nuclear.model.HobBlast;
import com.flpv.inbound.nuclear.model.MushroomModel;
import com.flpv.inbound.nuclear.model.StemDust;
import com.flpv.inbound.nuclear.model.ThermalModel;
import com.flpv.inbound.nuclear.model.WaterModel;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class MushroomField {
   public static final int MUSHROOMS = 4;
   public static final int FOOT_COLUMNS = 20;
   public static final int TEXELS = 68;
   public static final int BB_NODES = 256;
   static final double BB_FROM = 500.0;
   static final double BB_TO = 30000.0;
   public static final int WIDTH = 256;
   public static final int ROWS = 5;
   public static final int BB_ROW = 4;
   static final double LOBES_CAP = 0.4;
   static final double LOBES_STEM = 0.4;
   static final double LOBES_SKIRT = 0.8;
   static final double EDGE_CAP = 0.07;
   static final double EDGE_STEM = 0.2;
   static final double EDGE_SKIRT = 0.25;
   static final double LOBES_MAX = 0.68;
   static final double BLEND = 0.25;
   static final double REACH_CAP = 0.4045;
   static final double REACH_STEM = 0.47200000000000003;
   static final double REACH_SKIRT = 0.794;
   static final double LOBES_COLUMN = 0.6;
   static final double EDGE_COLUMN = 0.15;
   static final double REACH_COLUMN = 0.6205;
   static final double COLUMN_TAU = 40.0;
   static final double G_WATER = 0.85;
   static final double COLUMN_TILE = 1.2;
   static final int CAP_DUSTY = 13223102;
   static final int STEAM = 14277078;
   static final int DUST = display(NukePall.DUST);
   static final double STEAM_SHARE = 0.45;
   static final double G = 0.6;
   public static final int SHADOW = 128;
   static final double SHADOW_LOW = 0.05;
   static final int SHADOW_PAD = 2;
   public static final int SHADOW_RECT = 17;
   public static final int SHADOW_TOP = 18;
   public static final int FOOT = 19;
   private static final double SHADOW_ONLY = 1000000.0;
   public static final int BALLS = 4;
   static final double BALL_SEEN = 0.005;
   private static final float[] BB = blackBody();
   private static final double[] BALL = new double[4];
   private static final double[] CENTRE = new double[3];
   private static final double[] BALL_WEIGHT = new double[4];
   private static final Vector4f COLUMN = new Vector4f();
   private static final double[] BALL_SURFACE = new double[2];
   private static final double[] RGB = new double[3];
   private static final double[] CAP = new double[4];
   private static final double[] DRIFT = new double[2];
   private static final double[] RAYS = new double[3];
   private static final double[] AXIS_A = new double[3];
   private static final double[] AXIS_B = new double[3];
   private static final double[] RECT = new double[4];
   private static final Vector3f LO = new Vector3f();
   private static final Vector3f HI = new Vector3f();
   private static final int[] ORDER = new int[4];
   private static final Map<Detonation, MushroomModel.Churn> CHURN = new WeakHashMap<>();
   private static final ClientNuclear.Active[] ROW = new ClientNuclear.Active[4];
   private static final double[] SIZE = new double[4];
   private static final int SIDES_AND_NEAR = 31;
   private static final double[] FOOT_LAYER = new double[5];
   private static final double[] LAYER_AT = new double[2];
   static final double GROUND_AT = 2.0;
   private static final double[] GROUND = new double[3];

   private MushroomField() {
   }

   private static float[] blackBody() {
      float[] var0 = new float[1024];
      double[] var1 = new double[4];

      for (int var2 = 0; var2 < 256; var2++) {
         BlackBody.light(nodeKelvin(var2), var1);

         for (int var3 = 0; var3 < 4; var3++) {
            var0[4 * var2 + var3] = (float)var1[var3];
         }
      }

      return var0;
   }

   static double nodeKelvin(int var0) {
      return 500.0 * Math.pow(60.0, var0 / 255.0);
   }

   public static void blackBodyRow(float[] var0) {
      System.arraycopy(BB, 0, var0, 4096, BB.length);
   }

   public static int frame(
      List<ClientNuclear.Active> var0, Vec3 var1, float var2, FrustumIntersection var3, Vector4f var4, double var5, double var7, float[] var9
   ) {
      for (int var10 = 0; var10 < 4; var10++) {
         Arrays.fill(var9, var10 * 256 * 4, var10 * 256 * 4 + 272, 0.0F);
      }

      shadowSun(var4.x, var4.y, var4.z, RAYS);
      shadowAxes(RAYS, AXIS_A, AXIS_B);
      boolean var21 = var4.w > 0.0F;
      int var11 = 0;

      for (int var12 = 0; var12 < var0.size(); var12++) {
         ClientNuclear.Active var13 = (ClientNuclear.Active)var0.get(var12);
         MushroomModel.Shape var14 = shape(var13, var2);
         if (var14 != null) {
            Detonation var15 = var13.d;
            double var16 = var15.blocks(var14.capR())
               / Math.max(
                  1.0,
                  Math.hypot(
                     Math.hypot(var15.burst().x - var1.x, var15.burst().z - var1.z),
                     var15.groundY() + var15.blocks(var14.capY()) - var1.y
                  )
               );
            if (!inView(var13, var14, var2, var1, (double[])null, var5, var3)) {
               if (!var21 || !inView(var13, var14, var2, var1, RAYS, var5, var3)) {
                  continue;
               }

               var16 -= 1000000.0;
            }

            int var18 = var11 < 4 ? var11++ : -1;
            if (var18 < 0) {
               int var19 = 0;

               for (int var20 = 1; var20 < 4; var20++) {
                  if (SIZE[var20] < SIZE[var19]) {
                     var19 = var20;
                  }
               }

               if (SIZE[var19] >= var16) {
                  continue;
               }

               var18 = var19;
            }

            ORDER[var18] = var12;
            SIZE[var18] = var16;
         }
      }

      for (int var22 = 0; var22 < 4; var22++) {
         ClientNuclear.Active var23 = var22 < var11 ? (ClientNuclear.Active)var0.get(ORDER[var22]) : null;
         ROW[var22] = var23;
         if (var23 != null) {
            write(var23, shape(var23, var2), var1, var2, var21, var7, var9, var22 * 256 * 4);
         }
      }

      return var11;
   }

   static void fire(float var0, PallPass.Frame var1) {
      double var2 = 1.0F - var1.sun.w;

      for (int var4 = 0; var4 < 4; var4++) {
         ClientNuclear.Active var5 = ROW[var4];
         if (var5 != null) {
            var5.storm.refresh(var5.ticks(var0));
            double var6 = var5.storm.gate();
            double var8 = FireStorms.glow(var6, var2) * var5.storm.meanFlame();
            double var10 = (1.0 - var6) * var5.pall.fireBelow(var5.ticks(var0));
            int var12 = var4 * 256 * 4;
            float var13 = var1.mushrooms[var12 + 48 + 3];
            put(
               var1.mushrooms,
               var12,
               12,
               var8 * 1.0 + var10 * var1.fireLight.x,
               var8 * 0.42F + var10 * var1.fireLight.y,
               var8 * 0.11F + var10 * var1.fireLight.z,
               var13
            );
         }
      }
   }

   static boolean balls(List<ClientNuclear.Active> var0, Vec3 var1, float var2, double var3, double var5, double var7, Matrix4f var9, Matrix4f var10) {
      var9.zero();
      var10.zero();
      Arrays.fill(BALL_WEIGHT, 0.0);
      boolean var11 = false;

      for (ClientNuclear.Active var13 : var0) {
         MushroomModel.Shape var14 = shape(var13, var2);
         if (var14 != null) {
            Detonation var15 = var13.d;
            BlackBody.light(MushroomModel.edgeTemperature(var14.t(), var15.yieldKt(), var15.surface()), BALL);
            double var16 = var15.blocks(var14.capR());
            double var18 = Math.max(var15.blocks(var14.capY()), var16);
            double var20 = BALL[3] * var5;
            boolean var22 = var20 * var16 * var16 / (var18 * var18) >= 0.005 * Math.max(var7, 1.0E-4);
            if (var22) {
               centre(var13, var14, CENTRE);
               double var23 = CENTRE[0] - var1.x;
               double var25 = CENTRE[1] - var1.y;
               double var27 = CENTRE[2] - var1.z;
               double var29 = var20 * var16 * var16 / Math.max(var23 * var23 + var25 * var25 + var27 * var27, var16 * var16);
               int var31 = 0;

               for (int var32 = 1; var32 < 4; var32++) {
                  if (BALL_WEIGHT[var32] < BALL_WEIGHT[var31]) {
                     var31 = var32;
                  }
               }

               if (!(var29 <= BALL_WEIGHT[var31])) {
                  BALL_WEIGHT[var31] = var29;
                  var11 = true;
                  var9.setColumn(var31, COLUMN.set((float)var23, (float)var25, (float)var27, (float)var16));
                  var10.setColumn(var31, COLUMN.set((float)(BALL[0] * var5), (float)(BALL[1] * var5), (float)(BALL[2] * var5), (float)(var3 / var15.scale())));
               }
            }
         }
      }

      return var11;
   }

   static double ballFace(double var0, double var2, double var4, double var6, double var8, double var10, double var12) {
      double var14 = Math.exp(-var6);
      double var16 = Math.max(ThermalModel.transmittance(Math.max(var6, 0.0), 3.912) - var14, 0.0);
      double var18 = var14 * Math.max(var0, 0.0) + var16 * 0.5 * (1.0 + var0);
      double var20 = var14 * Math.max(var2, 0.0) + var16 * 0.5 * (1.0 + var2);
      double var22 = (var14 + var16) * var12;
      return var18 * var10 + var22 * 0.5 * (1.0 + var4) + var8 * (var20 * var10 + var22) * 0.5 * (1.0 - var4);
   }

   static double relit(double var0, double var2, double var4, double var6) {
      double var8 = PallLight.linear(var0);
      return var8 * PallLight.linear(var2) + Math.min(var8 / Math.max(PallLight.linear(var4), 1.0E-4), 1.0) * var6;
   }

   static MushroomModel.Shape shape(ClientNuclear.Active var0, float var1) {
      Detonation var2 = var0.d;
      double var3 = var0.seconds(var1);
      double var5 = var2.metres(var2.frontRadius(var0.ticks(var1)));
      double var7 = Math.max(0.0, var2.hobMetres());
      return MushroomModel.shape(
         var3,
         var2.yieldKt(),
         var7,
         var2.surface(),
         Math.sqrt(Math.max(0.0, var5 * var5 - var7 * var7)),
         StemDust.ready(var2.yieldKt(), var7, var2.surface(), var2.visibility())
      );
   }

   static void centre(ClientNuclear.Active var0, MushroomModel.Shape var1, double[] var2) {
      Detonation var3 = var0.d;
      double var4 = driftAlong(var3, var1);
      var2[0] = var3.burst().x + Math.cos(var3.windDir()) * var4;
      var2[1] = var3.groundY() + var3.blocks(var1.capY());
      var2[2] = var3.burst().z + Math.sin(var3.windDir()) * var4;
   }

   static double driftAlong(Detonation var0, MushroomModel.Shape var1) {
      double var2 = MushroomModel.driftShare(var0.blocks(var1.capY()), Math.max(var0.blocks(var1.endTop()), 1.0));
      return var0.blocks(var0.windSpeed() * var1.t()) * var2;
   }

   private static void drift(Detonation var0, double var1, double[] var3) {
      double var4 = var0.blocks(var0.windSpeed() * var1);
      var3[0] = Math.cos(var0.windDir()) * var4;
      var3[1] = Math.sin(var0.windDir()) * var4;
   }

   static double reach(MushroomModel.Shape var0) {
      double var1 = capUnit(var0);
      double var3 = Math.max(
         var0.ringR() + var0.ringA() * (1.0 + 0.4045 * var1 / Math.min(var0.ringA(), var0.ringB())),
         var0.domeR() * (1.0 + 0.4045 * var1 / Math.min(var0.domeR(), var0.domeH()))
      );
      double var5 = MushroomModel.dustFlare(var0);
      double var7 = var0.stemTau() > 0.0
         ? 1.472 * Math.max(MushroomModel.stemRadius(0.0, var0.stemR(), var5), MushroomModel.stemRadius(1.0, var0.stemR(), var5))
         : 0.0;
      double var9 = var0.skirtTau() > 0.0 ? var0.skirtR() + var0.skirtW() * (1.0 + 0.794 * skirtUnit(var0) / Math.min(var0.skirtW(), var0.skirtH())) : 0.0;
      return Math.max(1.0, Math.max(var3, Math.max(var7, var9)));
   }

   static double top(MushroomModel.Shape var0) {
      double var1 = capUnit(var0);
      double var3 = Math.max(
         var0.capY() + var0.ringB() * (1.0 + 0.4045 * var1 / Math.min(var0.ringA(), var0.ringB())),
         var0.domeY() + var0.domeH() * (1.0 + 0.4045 * var1 / Math.min(var0.domeR(), var0.domeH()))
      );
      double var5 = var0.skirtTau() > 0.0 ? var0.skirtH() * (1.0 + 0.794 * skirtUnit(var0) / Math.min(var0.skirtW(), var0.skirtH())) : 0.0;
      return Math.max(1.0, Math.max(var3, Math.max(stemTop(var0), var5)));
   }

   static double stemTop(MushroomModel.Shape var0) {
      double var1 = MushroomModel.dustFlare(var0);
      double var3 = Math.max(MushroomModel.stemRadius(0.0, var0.stemR(), var1), MushroomModel.stemRadius(1.0, var0.stemR(), var1));
      return var0.stemTop() + 0.47200000000000003 * var3;
   }

   @Nullable
   static WaterModel.Column column(ClientNuclear.Active var0, MushroomModel.Shape var1) {
      return var0.water.wet() > 0.0 ? WaterModel.column(var1.t(), var0.d.yieldKt()) : null;
   }

   static double reach(MushroomModel.Shape var0, @Nullable WaterModel.Column var1) {
      if (var1 == null) {
         return reach(var0);
      } else {
         double var2 = 0.6205 * columnUnit(var1);
         double var4 = var1.crownA();
         return Math.max(reach(var0), Math.max(var1.mid() + var1.half() + var2, var1.mid() + var4 * (1.0 + var2 / Math.min(var4, var1.crownH()))));
      }
   }

   static double top(MushroomModel.Shape var0, @Nullable WaterModel.Column var1) {
      if (var1 == null) {
         return top(var0);
      } else {
         double var2 = 0.6205 * columnUnit(var1);
         return Math.max(top(var0), var1.wallTop() + var1.crownH() * (1.0 + var2 / Math.min(var1.crownA(), var1.crownH())));
      }
   }

   static double columnUnit(WaterModel.Column var0) {
      return 2.0 * var0.half();
   }

   static double boundRadius(double var0, double var2, double var4, double var6) {
      return var0 + var2 * Math.max(0.05 * var4, var4 - var6) / var6;
   }

   static double capUnit(MushroomModel.Shape var0) {
      return Math.min(var0.ringA(), var0.ringB());
   }

   static double skirtUnit(MushroomModel.Shape var0) {
      return Math.min(var0.skirtW(), var0.skirtH());
   }

   private static boolean inView(
      ClientNuclear.Active var0, MushroomModel.Shape var1, float var2, Vec3 var3, double[] var4, double var5, FrustumIntersection var7
   ) {
      Detonation var8 = var0.d;
      double[] var9 = DRIFT;
      drift(var8, var1.t(), var9);
      WaterModel.Column var10 = column(var0, var1);
      foot(var0, var1, var2, FOOT_LAYER);
      double var11 = reach(var8, var1, var10, FOOT_LAYER) + 0.5 * Math.hypot(var9[0], var9[1]);
      float var13 = (float)(var8.burst().x + 0.5 * var9[0] - var3.x);
      float var14 = (float)(var8.burst().z + 0.5 * var9[1] - var3.z);
      float var15 = (float)(var8.groundY() - var3.y);
      LO.set((float)(var13 - var11), var15 - 4.0F, (float)(var14 - var11));
      HI.set((float)(var13 + var11), (float)(var15 + var8.blocks(top(var1, var10))), (float)(var14 + var11));
      if (var4 != null) {
         double var16 = (HI.y - (var5 - var3.y)) / var4[1];
         float var18 = (float)(-var4[0] * var16);
         float var19 = (float)(-var4[2] * var16);
         LO.set(Math.min(LO.x, LO.x + var18), (float)Math.min((double)LO.y, var5 - var3.y), Math.min(LO.z, LO.z + var19));
         HI.set(Math.max(HI.x, HI.x + var18), HI.y, Math.max(HI.z, HI.z + var19));
      }

      return var7.intersectAab(LO, HI, 31) < 0;
   }

   static void shadowSun(double var0, double var2, double var4, double[] var6) {
      double var7 = Mth.clamp(var2, 0.05, 1.0);
      double var9 = Math.hypot(var0, var4);
      if (var9 < 1.0E-6) {
         var6[0] = 0.0;
         var6[1] = 1.0;
         var6[2] = 0.0;
      } else {
         double var11 = Math.sqrt(1.0 - var7 * var7) / var9;
         var6[0] = var0 * var11;
         var6[1] = var7;
         var6[2] = var4 * var11;
      }
   }

   static void shadowAxes(double[] var0, double[] var1, double[] var2) {
      double var3 = var0[1];
      double var5 = -var0[0];
      double var7 = 0.0;
      if (var3 * var3 + var5 * var5 < 0.01) {
         var3 = 0.0;
         var5 = var0[2];
         var7 = -var0[1];
      }

      double var9 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
      var1[0] = var3 / var9;
      var1[1] = var5 / var9;
      var1[2] = var7 / var9;
      var2[0] = var0[1] * var1[2] - var0[2] * var1[1];
      var2[1] = var0[2] * var1[0] - var0[0] * var1[2];
      var2[2] = var0[0] * var1[1] - var0[1] * var1[0];
   }

   static double shadowLayer(double var0, double var2, double var4, double var6, double var8) {
      double var10 = Mth.clamp(var0 / Math.max(var2, 1.0), 0.0, 1.0);
      return var10 < 0.5 ? var4 + (var6 - var4) * 2.0 * var10 : var6 + (var8 - var6) * (2.0 * var10 - 1.0);
   }

   static double across(double var0, double var2, double var4) {
      return Math.sqrt(var0 * (var0 * var4 + 0.6366197723675814 * var2 * Math.sqrt(Math.max(1.0 - var4 * var4, 0.0))));
   }

   static double seen(double var0, double var2, double var4) {
      double var6 = var0 * var0 / Math.max(var0 * var0 + var2 * var2, 1.0E-6);
      return var6 * (var4 + (1.0 - var4) * 0.5 * var6) / var4;
   }

   static double shadowThrough(double var0, double var2, double var4, double var6, double var8, double var10) {
      if (var0 < 1.0E-4) {
         return 1.0;
      } else {
         double var12 = Math.max(PallLight.diffuse(var6, var8, var0, var0, 0.0, 1.0, 1.0, 1.0, 0.0, 0.0, 0.0, -0.6666666666666666), 0.0);
         return Math.exp(-var0) + var12 * seen(var4, var2, var10);
      }
   }

   static void shadowRect(double[] var0, double[] var1, double var2, double var4, double var6, double var8, double var10, double[] var12) {
      double var13 = var4 / Math.max(var10, 1.0);
      double var15 = var6 / Math.max(var10, 1.0);
      double var17 = -0.05 * var8;

      for (int var19 = 0; var19 < 2; var19++) {
         double[] var20 = var19 == 0 ? var0 : var1;
         double var21 = var20[0] * var13 * var17 + var20[1] * var17 + var20[2] * var15 * var17;
         double var23 = var20[0] * var13 * var8 + var20[1] * var8 + var20[2] * var15 * var8;
         double var25 = var2 * Math.hypot(var20[0], var20[2]);
         double var27 = Math.min(var21, var23) - var25;
         double var29 = Math.max(Math.abs(var23 - var21) + 2.0 * var25, 1.0);
         double var31 = var29 * 128.0 / 124.0;
         var12[var19] = var27 - 2.0 * var31 / 128.0;
         var12[2 + var19] = var31;
      }
   }

   static void ballSurface(double var0, double var2, double var4, boolean var6, boolean var7, double[] var8) {
      ballSurface(var0, var2, var4, var6, var7 ? NukeBallSurface.rises() : null, var8);
   }

   static void ballSurface(double var0, double var2, double var4, boolean var6, float[] var7, double[] var8) {
      double var9 = FireballModel.unmasked(var0, var4);
      double var11 = var7 == null ? 0.0 : NukeBallSurface.frame(var7, FireballModel.surfaceRise(var0, var2, var4, var6));
      var8[0] = var9 < 1.0 ? var9 - 1.0 : var11;
      var8[1] = var7 != null ? 1.0 - MushroomModel.rollUp(var0, var4, var6) : 0.0;
   }

   private static void write(ClientNuclear.Active var0, MushroomModel.Shape var1, Vec3 var2, float var3, boolean var4, double var5, float[] var7, int var8) {
      Detonation var9 = var0.d;
      double var10 = var1.t();
      double var12 = var9.yieldKt();
      double[] var14 = DRIFT;
      drift(var9, var10, var14);
      WaterModel.Column var15 = column(var0, var1);
      double var16 = var9.blocks(top(var1, var15));
      double var18 = Math.max(var9.blocks(var1.endTop()), 1.0);
      foot(var0, var1, var3, FOOT_LAYER);
      double var20 = boundRadius(reach(var9, var1, var15, FOOT_LAYER), Math.hypot(var14[0], var14[1]), var16, var18);
      double var22 = var9.blocks(var1.ringA());
      double var24 = var9.blocks(var1.ringB());
      double var26 = var0.water.wet();
      double var28 = MushroomModel.soil(var12, var9.hobMetres(), var9.surface()) * (1.0 - var0.water.under());
      double var30 = 2.0 * Math.min(var22, var24);
      double var32 = capTau(var1, capMatter(var1, var28, var26 * MushroomModel.rollUp(var10, var12, var9.surface()), CAP)) / Math.max(var30, 1.0);
      double var34 = var1.skirtTau() / Math.max(2.0 * var9.blocks(Math.min(var1.skirtW(), var1.skirtH())), 1.0);
      double var36 = MushroomModel.coreTemperature(var10, var12, var9.surface());
      put(var7, var8, 0, var9.burst().x - var2.x, var9.burst().z - var2.z, var9.groundY() - var2.y, 1.0);
      put(var7, var8, 1, var14[0], var14[1], var9.blocks(var1.endTop()), var20);
      put(var7, var8, 2, var9.blocks(var1.capY()), var9.blocks(var1.capR()), var9.blocks(var1.ringR()), var16);
      put(var7, var8, 3, var22, var24, var9.blocks(var1.domeY()), var9.blocks(var1.domeR()));
      put(var7, var8, 4, var9.blocks(var1.domeH()), var32, Math.max(var30, 1.0), var10);
      put(var7, var8, 5, CAP[0], CAP[1], CAP[2], CAP[3]);
      put(var7, var8, 6, var9.blocks(var1.stemTop()), var9.blocks(var1.stemR()), var9.blocks(MushroomModel.dustFlare(var1)), var1.stemTau());
      matter(var7, var8, 7, mix(DUST, 14277078, 0.8 * var26));
      put(var7, var8, 8, var9.blocks(var1.skirtR()), var9.blocks(var1.skirtW()), var9.blocks(var1.skirtH()), var34);
      matter(var7, var8, 9, mix(DUST, 15133421, var0.water.under()));
      put(var7, var8, 10, 288.0, var36 - 288.0, var9.blocks(var1.capBottom()), Math.max(1.0, 3.0 * var9.blocks(var1.stemR())));
      put(
         var7,
         var8,
         11,
         var9.blocks(MushroomModel.stemRise(var10, var9.hobMetres(), var12, var9.surface())),
         var0.pall.hazeTop(),
         var0.pall.fireReach(),
         FOOT_LAYER[4]
      );
      put(var7, var8, 12, 0.0, 0.0, 0.0, churn(var9).at(var10));
      if (var15 != null) {
         double var38 = var9.blocks(var15.half());
         double var40 = var15.water() * WaterModel.columnShow(var10, var12) * var26;
         put(var7, var8, 13, var9.blocks(var15.mid()), var38, var9.blocks(var15.wallTop()), 40.0 * var40 / Math.max(2.0 * var38, 1.0));
         matter(var7, var8, 14, 15133421, 0.85);
         put(
            var7,
            var8,
            15,
            var9.blocks(var15.crownR()),
            var9.blocks(var15.crownH()),
            var9.blocks(var15.top()),
            var9.blocks(1.2 * WaterModel.columnRadius(var12))
         );
      }

      double[] var42 = BALL_SURFACE;
      ballSurface(var10, var9.hobMetres(), var12, var9.surface(), NukeBallSurface.ready(), var42);
      put(var7, var8, 16, MushroomModel.edgeShare(var10, var12, var9.surface()), MushroomModel.billows(var10, var12, var9.surface()), var42[0], var42[1]);
      if (var4) {
         shadowRect(AXIS_A, AXIS_B, var20, var14[0], var14[1], var16, var18, RECT);
         put(var7, var8, 17, RECT[0], RECT[1], RECT[2], RECT[3]);
      }

      groundUnder(var0, var9.blocks(var1.stemR()), var3, GROUND);
      put(var7, var8, 18, Math.max(var5 - var9.groundY(), 16.0), GROUND[0], GROUND[1], GROUND[2]);
      put(var7, var8, 19, FOOT_LAYER[0], FOOT_LAYER[1], FOOT_LAYER[2], FOOT_LAYER[3]);
      new FootColumn(FOOT_LAYER[0], FOOT_LAYER[1], FOOT_LAYER[2], Math.min(FOOT_LAYER[3], var9.blocks(var1.stemTop())), FOOT_LAYER[4])
         .pack(FOOT_LAYER[4], var7, var8 + 80);
   }

   static void foot(ClientNuclear.Active var0, MushroomModel.Shape var1, float var2, double[] var3) {
      foot(var0.d, var0.pall, NukePall.water(var0), var1, var0.ticks(var2), var3);
   }

   static void foot(Detonation var0, PallField var1, PallField.Water var2, MushroomModel.Shape var3, double var4, double[] var6) {
      var6[0] = 1.0;
      var6[1] = var6[2] = var6[3] = var6[4] = 0.0;
      if (!(var3.stemTau() <= 0.0) && var1.visible(var4)) {
         double var7 = Math.max(0.0, var0.hobMetres());
         double var9 = var0.yieldKt();
         double var11 = var3.t();
         double var13 = MushroomModel.stemRadius(0.0, var3.stemR(), MushroomModel.dustFlare(var3));
         var1.footLayer(var0.blocks(var13), var4, var2, LAYER_AT);
         double var15 = HobBlast.arrivalSeconds(var13, var7, var9) + DustModel.stemFrom(var7, var9, FireballModel.maxRadius(var9, var0.surface()));
         if (!(var11 <= var15) && !(LAYER_AT[0] <= 0.0)) {
            var6[0] = LAYER_AT[1];
            var6[1] = LAYER_AT[0] * var3.life();
            var6[2] = DustModel.stemShare(var13, var9);
            var6[3] = var0.blocks(MushroomModel.stemRise(var11, var7, var9, var0.surface()) - MushroomModel.stemRise(var15, var7, var9, var0.surface()));
            var6[4] = footMerge(
               var6[0],
               var6[1],
               Math.min(var6[3], var0.blocks(var3.stemTop())),
               var3.stemTau()
                  / (
                     2.0
                        * var0.blocks(
                           MushroomModel.stemRadius(var0.metres(var6[0]) / Math.max(var3.capBottom(), 1.0), var3.stemR(), MushroomModel.dustFlare(var3))
                        )
                  )
            );
         }
      }
   }

   static double footMerge(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(var0, 1.0);
      double var10 = var6 > 0.0 ? var2 / var6 : Double.POSITIVE_INFINITY;
      double var12 = var10 > 1.0 ? var8 * Math.sqrt(var10 - 1.0) : 0.0;
      return Math.max(0.0, Math.min(var12, var4));
   }

   static double reach(Detonation var0, MushroomModel.Shape var1, @Nullable WaterModel.Column var2, double[] var3) {
      double var4 = var0.blocks(reach(var1, var2));
      if (var3[2] <= 0.0) {
         return var4;
      } else {
         double var6 = MushroomModel.dustFlare(var1);
         double var8 = 1.472 * Math.max(MushroomModel.stemRadius(0.0, var1.stemR(), var6), MushroomModel.stemRadius(1.0, var1.stemR(), var6));
         return Math.max(var4, var0.blocks(var8) + var3[2] * footWidth(0.0, var3[0]));
      }
   }

   static double footWidth(double var0, double var2) {
      double var4 = Math.max(var2, 1.0);
      double var6 = var0 / var4;
      return var4 / Math.sqrt(1.0 + var6 * var6);
   }

   static double footShare(double var0, double var2) {
      double var4 = var0 / Math.max(var2, 1.0);
      return 1.0 / (1.0 + var4 * var4);
   }

   static double footBoth(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(var2, 1.0);
      return var4 * footShare(var0, var8) * Math.max(0.0, Math.min(1.0, (var6 - var0) / var8));
   }

   static double footDensity(double var0, double var2, double var4, double var6, double var8) {
      return !(var0 < 0.0) && !(var6 <= 0.0) ? Math.max(footBoth(var0, var2, var4, var8) - var4 * PallField.profile(var0 / Math.max(var2, 1.0)), 0.0) : 0.0;
   }

   static double footBand(double var0, double var2, double var4, double var6) {
      return var4 <= 0.0 ? 0.0 : var4 * footWidth(Math.max(var0, 0.0), var2) * footNarrow(var0, var2, var6);
   }

   static double footNarrow(double var0, double var2, double var4) {
      return 1.0 - smooth(Math.min(var2, 0.5 * var4), var4 + 1.0E-6, var0);
   }

   static double footWall(double var0, double var2) {
      return smooth(0.6 * var2, var2, var0);
   }

   private static double smooth(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   static void groundUnder(ClientNuclear.Active var0, double var1, float var3, double[] var4) {
      double var5 = var0.water.under();
      double var7 = 0.2 + -0.14 * var5;
      double var9 = var0.ticks(var3);
      double var11 = var0.pall.visible(var9) ? var0.pall.dustTau(2.0 * var1, 0.0, var9, NukePall.water(var0)) : 0.0;
      int var13 = mix(DUST, 15133421, var5);
      double var14 = PallLight.truncated(0.6);

      for (int var16 = 0; var16 < 3; var16++) {
         var4[var16] = slabOver(PallLight.linear(channel(var13, var16)), var14, var11, var7);
      }
   }

   static double slabOver(double var0, double var2, double var4, double var6) {
      double var8 = PallLight.k(PallLight.albedo(var0, var2), var2);
      return var0 + (var6 - var0) * Math.exp(-2.0 * var8 * Math.max(var4, 0.0));
   }

   static Sight.Air air(Detonation var0, Vec3 var1, double var2) {
      return Sight.Air.at(var0.metres(var1.y - 63.0), var2);
   }

   static void air(Detonation var0, Vec3 var1, double var2, Vector4f var4) {
      Sight.Air var5 = air(var0, var1, var2);
      double var6 = var0.scale();
      var4.set((float)(var5.haze() / var6), (float)(var5.clean() / var6), (float)(var5.weather() / var6), (float)(1.0 / (1200.0 * var6)));
   }

   static MushroomModel.Churn churn(Detonation var0) {
      return CHURN.computeIfAbsent(var0, var0x -> MushroomModel.churn(var0x.yieldKt(), var0x.hobMetres(), var0x.surface()));
   }

   static double capMatter(MushroomModel.Shape var0, double var1, double var3, double[] var5) {
      double var6 = 0.85 + -0.25 * Mth.clamp(var1, 0.0, 1.0);
      double var8 = PallLight.truncated(var6);
      double var10 = var0.capDrops() * (1.0 - var6 * var6);
      double var12 = 0.0;
      double var14 = Mth.clamp(0.45 * var3, 0.0, 1.0);

      for (int var16 = 0; var16 < 3; var16++) {
         double var17 = PallLight.albedo(PallLight.linear(channel(13223102, var16)), var8);
         double var19 = MushroomModel.capAbsorption(var0, var16) + var1 * var10 * (1.0 / var17 - 1.0);
         double var21 = var10 / Math.max(var10 + var19, 1.0E-30);
         var5[var16] = var21 + (steamAlbedo(var16, var8) - var21) * var14;
         if (var16 == 1) {
            var12 = var19;
         }
      }

      var5[3] = var8;
      return var10 + var12;
   }

   static double steamAlbedo(int var0, double var1) {
      return PallLight.albedo(PallLight.linear(channel(14277078, var0)), var1);
   }

   static double wallReflectance(double var0, double var2) {
      double var4 = Math.sqrt(Math.max(1.0 - var0, 0.0) / Math.max(1.0 - var0 * var2, 1.0E-4));
      return (1.0 - var4) / (1.0 + var4);
   }

   private static int display(double[] var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < 3; var2++) {
         var1 = var1 << 8 | (int)Math.round(255.0 * Mth.clamp(var0[var2], 0.0, 1.0));
      }

      return var1;
   }

   private static double channel(int var0, int var1) {
      return (var0 >> 16 - 8 * var1 & 0xFF) / 255.0;
   }

   static double capTau(MushroomModel.Shape var0, double var1) {
      return var1 * 2.0 * Math.min(var0.ringA(), var0.ringB());
   }

   private static void matter(float[] var0, int var1, int var2, int var3) {
      matter(var0, var1, var2, var3, 0.6);
   }

   private static void matter(float[] var0, int var1, int var2, int var3, double var4) {
      double var6 = PallLight.truncated(var4);

      for (int var8 = 0; var8 < 3; var8++) {
         RGB[var8] = PallLight.albedo(PallLight.linear(channel(var3, var8)), var6);
      }

      put(var0, var1, var2, RGB[0], RGB[1], RGB[2], var6);
   }

   private static void put(float[] var0, int var1, int var2, double var3, double var5, double var7, double var9) {
      int var11 = var1 + 4 * var2;
      var0[var11] = (float)var3;
      var0[var11 + 1] = (float)var5;
      var0[var11 + 2] = (float)var7;
      var0[var11 + 3] = (float)var9;
   }

   static int mix(int var0, int var1, double var2) {
      double var4 = Math.max(0.0, Math.min(1.0, var2));
      int var6 = 0;

      for (byte var7 = 16; var7 >= 0; var7 -= 8) {
         double var8 = (var0 >> var7 & 0xFF) * (1.0 - var4) + (var1 >> var7 & 0xFF) * var4;
         var6 |= (int)Math.round(var8) << var7;
      }

      return var6;
   }
}
