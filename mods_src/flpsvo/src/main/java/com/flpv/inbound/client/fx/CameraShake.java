package com.flpv.inbound.client.fx;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.model.BodySway;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3d;

public final class CameraShake {
   private static final List<CameraShake.Ground> GROUNDS = new ArrayList<>();
   static final double GROUND_PITCH = 1.6;
   static final double GROUND_YAW = 0.7;
   static final double GROUND_ROLL = 0.4;
   static final double GROUND_HZ = 5.1;
   static final double GROUND_RISE_S = 0.05;
   private static long ticks;
   private static final List<CameraShake.Sway> SWAYS = new ArrayList<>();
   private static final int SWAYS_MAX = 8;
   private static final List<CameraShake.Tremor> TREMORS = new ArrayList<>();
   static final double TREMOR_LOW_PA = 200.0;
   static final double TREMOR_HIGH_PA = 35000.0;
   static final double TREMOR_POWER = 1.5;
   static final double TREMOR_YAW = 5.0;
   static final double TREMOR_PITCH = 3.5;
   static final double TREMOR_ROLL = 0.6;
   static final double TREMOR_SHORT = 0.3;
   static final double TREMOR_LONG = 1.7;
   static final double TREMOR_IMPULSE_LOW = 5.0;
   static final double TREMOR_IMPULSE_HIGH = 300.0;
   static final double TREMOR_HZ_WEAK = 12.5;
   static final double TREMOR_HZ_STRONG = 8.5;
   private static double standing = 1.0;
   private static double standingBefore = 1.0;
   private static final double STANDING_STEP = 0.2;

   private CameraShake() {
   }

   public static void quake(int var0) {
      ground(var0 >= 50 ? 1.0 : (var0 >= 24 ? 0.56 : 0.22), var0 / 20.0, 0.0, var0);
   }

   public static void ground(double var0, double var2, double var4, long var6) {
      double var8 = Mth.clamp(var0, 0.0, 1.0);
      if (var8 > 1.0E-4 && var2 > 0.0) {
         GROUNDS.add(new CameraShake.Ground(ticks - Math.max(0.0, var4), var8, var2, (var6 & 65535L) / 65536.0));
      }
   }

   static double[] groundAt(double var0) {
      double var2 = 0.0;
      double var4 = 0.0;

      for (CameraShake.Ground var7 : GROUNDS) {
         double var8 = (var0 - var7.from) / 20.0;
         if (!(var8 < 0.0) && !(var8 >= var7.seconds)) {
            double var10 = Math.min(1.0, var8 / 0.05);
            double var12 = var8 / var7.seconds;
            double var14 = var7.strength * var10 * var10 * (3.0 - 2.0 * var10) * (1.0 - var12) * (1.0 - var12);
            var4 += 1.6 * var14 * shiver(var8, 5.1, var7.phase);
            var2 += 0.7 * var14 * shiver(var8, 6.681, var7.phase + 0.53);
         }
      }

      var4 = Mth.clamp(var4, -1.6, 1.6);
      var2 = Mth.clamp(var2, -0.7, 0.7);
      return new double[]{var2, var4, 0.4 * var2};
   }

   static double tremorStrength(double var0) {
      double var2 = Mth.clamp(Math.log(Math.max(var0, 1.0E-9) / 200.0) / Math.log(175.0), 0.0, 1.0);
      return Math.pow(var2, 1.5);
   }

   static double tremorSeconds(double var0) {
      double var2 = Mth.clamp(Math.log(Math.max(var0, 1.0E-9) / 5.0) / Math.log(60.0), 0.0, 1.0);
      return 0.3 + 1.4 * var2;
   }

   public static double tremor(double var0, double var2, double var4, long var6) {
      double var8 = tremorStrength(var0);
      if (!(var8 > 1.0E-4)) {
         return 0.0;
      } else {
         double var10 = 12.5 + -4.0 * Math.sqrt(var8);
         TREMORS.add(new CameraShake.Tremor(ticks - Mth.clamp(var4, 0.0, 1.0), var8, tremorSeconds(var2), var10, (var6 & 65535L) / 65536.0));
         return var8;
      }
   }

   static double[] tremorAt(double var0) {
      double var2 = 0.0;
      double var4 = 0.0;

      for (CameraShake.Tremor var7 : TREMORS) {
         double var8 = (var0 - var7.from) / 20.0;
         if (!(var8 < 0.0) && !(var8 >= var7.seconds)) {
            double var10 = (1.0 - var8 / var7.seconds) * (1.0 - var8 / var7.seconds);
            double var12 = var7.strength * var10;
            var2 += 5.0 * var12 * shiver(var8, var7.hz, var7.phase);
            var4 += 3.5 * var12 * shiver(var8, 1.27 * var7.hz, var7.phase + 0.37);
         }
      }

      var2 = Mth.clamp(var2, -5.0, 5.0);
      var4 = Mth.clamp(var4, -3.5, 3.5);
      return new double[]{var2, var4, 0.6 * var2};
   }

   private static double shiver(double var0, double var2, double var4) {
      double var6 = var2 * (0.9 + 0.2 * var4);
      return 0.7 * Math.sin((float) (Math.PI * 2) * var6 * var0) + 0.3 * Math.sin(10.869910883903504 * var6 * var0);
   }

   public static double[] sway(double var0, double var2, double var4, double var6, double var8, Vec3 var10, double var11) {
      return sway(var0, var2, var4, var6, var6, var8, var10, var11, false).body();
   }

   public static BodySway.Motion sway(double var0, double var2, double var4, double var6, double var8, double var10, Vec3 var12, double var13, boolean var15) {
      double var16 = Math.hypot(var12.x, var12.z);
      if (!(var16 > 1.0E-6)) {
         return new BodySway.Motion(new double[0], new double[0]);
      } else {
         double var18 = var12.x / var16;
         double var20 = var12.z / var16;
         double var22 = edge(var13, var18, var20);
         double var24 = edge(var13, -var18, -var20);
         BodySway.Motion var26 = var15
            ? BodySway.motion(var0, var2, var4, var6, var8, var22, var24)
            : new BodySway.Motion(BodySway.tilt(var0, var2, var4, var6, var8, var22, var24), (double[])null);
         if (var26.still()) {
            return var26;
         } else {
            if (SWAYS.size() >= 8) {
               SWAYS.remove(0);
            }

            SWAYS.add(new CameraShake.Sway(var26.body(), var26.neck(), ticks - Mth.clamp(var10, 0.0, 1.0), var18, var20));
            return var26;
         }
      }
   }

   static double edge(double var0, double var2, double var4) {
      double var6 = Math.toRadians(var0);
      double var8 = Math.sin(var6);
      double var10 = Math.cos(var6);
      double var12 = -var8 * var2 + var10 * var4;
      double var14 = -var10 * var2 - var8 * var4;
      double var16 = Math.hypot(var12, var14);
      return !(var16 > 0.0) ? BodySway.FORWARD : var16 / Math.hypot(var12 / (var12 > 0.0 ? BodySway.FORWARD : BodySway.BACK), var14 / BodySway.SIDE);
   }

   public static boolean standing(@Nullable Player var0) {
      return var0 != null && var0.onGround() && !carried(var0);
   }

   public static boolean carried(Player var0) {
      return var0.isPassenger() || var0.isSwimming() || var0.isFallFlying() || var0.isSleeping() || var0.getAbilities().flying;
   }

   public static void tick(boolean var0) {
      ticks++;
      standingBefore = standing;
      standing = Mth.clamp(standing + (var0 ? 0.2 : -0.2), 0.0, 1.0);
      SWAYS.removeIf(var0x -> (ticks - var0x.from) / 20.0 * 100.0 >= var0x.tilt.length - 1);
      TREMORS.removeIf(var0x -> (ticks - var0x.from) / 20.0 >= var0x.seconds);
      GROUNDS.removeIf(var0x -> (ticks - var0x.from) / 20.0 >= var0x.seconds);
   }

   public static void reset() {
      GROUNDS.clear();
      SWAYS.clear();
      TREMORS.clear();
      standingBefore = 1.0;
      standing = 1.0;
      ticks = 0L;
   }

   static double strength(double var0, double var2) {
      return var0 * Mth.clamp(var2, 0.0, 1.0);
   }

   public static void apply(ComputeCameraAngles var0) {
      Minecraft var1 = Minecraft.getInstance();
      double var2 = strength((Double)InboundConfig.CLIENT.cameraShake.get(), (Double)var1.options.screenEffectScale().get());
      if (!(var2 <= 0.0) && (!GROUNDS.isEmpty() || !SWAYS.isEmpty() || !TREMORS.isEmpty()) && !var1.isPaused()) {
         LocalPlayer var4 = var1.player;
         double var5 = var4 != null && var1.getCameraEntity() == var4 ? var4.getViewYRot((float)var0.getPartialTick()) : Double.NaN;
         double[] var7 = offsets(var0.getPartialTick(), var0.getYaw(), var0.getPitch(), var0.getRoll(), var5, var2);
         var0.setYaw(var0.getYaw() + (float)var7[0]);
         var0.setPitch(var0.getPitch() + (float)var7[1]);
         var0.setRoll(var0.getRoll() + (float)var7[2]);
      }
   }

   static double[] offsets(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = ticks + var0;
      double var14 = 0.0;
      double var16 = 0.0;
      double var18 = 0.0;
      if (!GROUNDS.isEmpty() && !Double.isNaN(var8)) {
         double[] var20 = groundAt(var12);
         var14 += var20[0];
         var16 += var20[1];
         var18 += var20[2];
      }

      if (!TREMORS.isEmpty() && !Double.isNaN(var8)) {
         double[] var42 = tremorAt(var12);
         var14 += var42[0];
         var16 += var42[1];
         var18 += var42[2];
      }

      var14 *= var10;
      var16 *= var10;
      var18 *= var10;
      double var43 = 0.0;
      double var22 = 0.0;
      double var24 = 0.0;
      double var26 = 0.0;

      for (CameraShake.Sway var29 : SWAYS) {
         double var30 = (ticks - var29.from + var0) / 20.0 * 100.0;
         int var32 = (int)var30;
         if (!(var30 < 0.0) && var32 + 1 < var29.tilt.length) {
            double var33 = Math.toDegrees(var29.tilt[var32] + (var29.tilt[var32 + 1] - var29.tilt[var32]) * (var30 - var32));
            var43 += var33 * var29.pushX;
            var22 += var33 * var29.pushZ;
            if (var29.neck != null) {
               double var35 = Math.toDegrees(var29.neck[var32] + (var29.neck[var32 + 1] - var29.neck[var32]) * (var30 - var32));
               var24 += var35 * var29.pushX;
               var26 += var35 * var29.pushZ;
            }
         }
      }

      double var46 = var10 * (standingBefore + (standing - standingBefore) * var0);
      double var47 = var46 * Math.hypot(var43, var22);
      if (!Double.isNaN(var8) && (var47 > 0.0 || var24 != 0.0 || var26 != 0.0)) {
         if (var47 > 0.0) {
            double var49 = var43 / Math.hypot(var43, var22);
            double var34 = var22 / Math.hypot(var43, var22);
            var47 = Math.min(var47, Math.toDegrees(edge(var8, var49, var34)));
            var43 = var47 * var49;
            var22 = var47 * var34;
         }

         var43 += var46 * var24;
         var22 += var46 * var26;
         double var50 = Math.hypot(var43, var22);
         if (!(var50 > 0.0)) {
            return new double[]{var14, var16, var18};
         } else {
            double var51 = var43 / var50;
            double var36 = var22 / var50;
            double[] var38 = leaned(var2 + var14, var4 + var16, var6 + var18, var50, var51, var36);
            return new double[]{Mth.wrapDegrees(var38[0] - var2), var38[1] - var4, Mth.wrapDegrees(var38[2] - var6)};
         }
      } else {
         return new double[]{var14, var16, var18};
      }
   }

   static double[] leaned(double var0, double var2, double var4, double var6, double var8, double var10) {
      Matrix3d var12 = new Matrix3d()
         .rotation(Math.toRadians(var6), var10, 0.0, -var8)
         .mul(new Matrix3d().rotationYXZ(Math.PI - Math.toRadians(var0), -Math.toRadians(var2), -Math.toRadians(var4)));
      double var13 = Math.asin(Mth.clamp(-var12.m21(), -1.0, 1.0));
      double var15;
      double var17;
      if (Math.cos(var13) > 1.0E-7) {
         var15 = Math.atan2(var12.m20(), var12.m22());
         var17 = Math.atan2(var12.m01(), var12.m11());
      } else {
         var17 = -Math.toRadians(var4);
         double var19 = Math.atan2(-var12.m02(), var12.m00());
         var15 = var13 < 0.0 ? var19 - var17 : var19 + var17;
      }

      return new double[]{180.0 - Math.toDegrees(var15), -Math.toDegrees(var13), -Math.toDegrees(var17)};
   }

   private record Ground(double from, double strength, double seconds, double phase) {
   }

   private record Sway(double[] tilt, double[] neck, double from, double pushX, double pushZ) {
   }

   private record Tremor(double from, double strength, double seconds, double hz, double phase) {
   }
}
