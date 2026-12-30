package com.flpv.client.hangar;

import com.flpv.FLPV;
import com.flpv.ivf.IvfFleet;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class CabinCamera {
   private static final double WAY_IN = 1.5;
   private static final double WAY_OUT = 1.15;
   private static final double GLIDE = 0.75;
   private static double in;
   private static double move = 1.0;
   private static double side = 1.0;
   private static Vec3 eye;
   private static Vec3 point;
   private static Vec3 eye0;
   private static Vec3 point0;
   private static String shown;
   private static float turnYaw;
   private static float turnPitch;
   private static float wantYaw;
   private static float wantPitch;
   private static double near = 1.0;
   private static double wantNear = 1.0;
   private static Method view;
   private static boolean looked;

   private CabinCamera() {
   }

   static void reset() {
      in = 0.0;
      eye = null;
      shown = null;
      straight();
   }

   private static void straight() {
      wantYaw = 0.0F;
      wantPitch = 0.0F;
      wantNear = 1.0;
   }

   private static String wanted() {
      return Minecraft.getInstance().screen instanceof FLPVHangarScreen var0 ? var0.cabinView() : null;
   }

   static boolean holds() {
      return eye != null && wanted() != null;
   }

   static void turn(float var0, float var1) {
      wantYaw = Mth.clamp(wantYaw + var0 * 0.7F, -38.0F, 38.0F);
      wantPitch = Mth.clamp(wantPitch + var1 * 0.6F, -10.0F, 26.0F);
   }

   static void zoom(double var0) {
      wantNear = Mth.clamp(wantNear * Math.pow(0.9, var0), 0.6, 1.2);
   }

   static CabinCamera.Pose frame(FLPVHangarClient.State var0, Vec3 var1, Vec3 var2, double var3, double var5) {
      String var7 = wanted();
      if (var7 == null && in <= 0.0) {
         if (eye != null) {
            reset();
         }

         return null;
      } else {
         Entity var8 = FLPVHangarScreen.standEntity(var0);
         double[] var9 = var8 == null ? null : IvfFleet.renderedPose(var8, 1.0F);
         double[] var10 = var8 != null && var7 != null ? ask(var8, var7) : null;
         if (var10 != null) {
            Vec3 var11 = new Vec3(var10[0], var10[1], var10[2]);
            Vec3 var12 = new Vec3(var10[3], var10[4], var10[5]);
            if (eye == null) {
               eye0 = var11;
               point0 = var12;
               move = 1.0;
               shown = var7;
            } else if (!var7.equals(shown)) {
               eye0 = eye;
               point0 = point;
               move = 0.0;
               shown = var7;
               straight();
            }

            move = Math.min(1.0, move + var5 / 0.75);
            double var13 = smooth(move);
            eye = eye0.lerp(var11, var13);
            point = point0.lerp(var12, var13);
         }

         if (eye == null) {
            return null;
         } else {
            Vec3 var34 = new Vec3(1.0, 0.0, 0.0);
            Vec3 var35 = new Vec3(0.0, 0.0, 1.0);
            if (var9 != null) {
               Quaternionf var36 = new Quaternionf((float)var9[3], (float)var9[4], (float)var9[5], (float)var9[6]);
               var34 = turned(var36, 1.0F, 0.0F, 0.0F);
               var35 = turned(var36, 0.0F, 0.0F, 1.0F);
            }

            Vec3 var37 = var1.subtract(eye);
            if (in <= 0.0) {
               side = var37.dot(var34) < 0.0 ? -1.0 : 1.0;
            }

            in = Mth.clamp(in + (var7 != null ? var5 / 1.5 : -var5 / 1.15), 0.0, 1.0);
            double var14 = smooth(in);
            double var16 = 1.0 - Math.exp(-var5 / 0.07);
            turnYaw = turnYaw + (wantYaw - turnYaw) * (float)var16;
            turnPitch = turnPitch + (wantPitch - turnPitch) * (float)var16;
            near = near + (wantNear - near) * var16;
            Vec3 var18 = eye.subtract(point);
            double var19 = Math.hypot(var18.x, var18.z);
            double var21 = Math.atan2(var18.y, var19) + Math.toRadians(turnPitch);
            double var23 = Math.atan2(var18.z, var18.x) + Math.toRadians(turnYaw);
            double var25 = var18.length() * near;
            Vec3 var27 = point.add(Math.cos(var23) * Math.cos(var21) * var25, Math.sin(var21) * var25, Math.sin(var23) * Math.cos(var21) * var25);
            Vec3 var28 = eye.add(var34.scale(side * Math.max(3.2, var3 * 0.55)))
               .add(var35.scale(var37.dot(var35) * 0.45))
               .add(0.0, var37.y * 0.5, 0.0);
            Vec3 var29 = eye.add(var34.scale(side * 2.0)).add(var35.scale(-0.7)).add(0.0, 0.1, 0.0);
            double var30 = 1.0 - var14;
            Vec3 var32 = var1.scale(var30 * var30 * var30)
               .add(var28.scale(3.0 * var30 * var30 * var14))
               .add(var29.scale(3.0 * var30 * var14 * var14))
               .add(var27.scale(var14 * var14 * var14));
            Vec3 var33 = var2.lerp(point, Math.min(1.0, var14 * 1.15)).subtract(var32);
            return new CabinCamera.Pose(
               var32,
               (float)Math.toDegrees(Math.atan2(-var33.x, var33.z)),
               (float)Math.toDegrees(Math.atan2(-var33.y, Math.hypot(var33.x, var33.z)))
            );
         }
      }
   }

   private static double smooth(double var0) {
      return var0 * var0 * var0 * (var0 * (var0 * 6.0 - 15.0) + 10.0);
   }

   private static Vec3 turned(Quaternionf var0, float var1, float var2, float var3) {
      Vector3f var4 = var0.transform(new Vector3f(var1, var2, var3));
      return new Vec3(var4.x, 0.0, var4.z).normalize();
   }

   private static double[] ask(Entity var0, String var1) {
      if (!looked) {
         looked = true;

         try {
            view = Class.forName("ivf.forge.client.toy.ToyRenderer").getMethod("view", Entity.class, String.class, float.class);
         } catch (LinkageError | ReflectiveOperationException var4) {
            FLPV.LOGGER.info("[FLPV] this IVF has no view of a cab: the hangar's camera stays outside");
         }
      }

      if (view == null) {
         return null;
      } else {
         try {
            return view.invoke(null, var0, var1, 1.0F) instanceof double[] var2 && var2.length >= 6 ? var2 : null;
         } catch (LinkageError | ReflectiveOperationException var5) {
            FLPV.LOGGER.warn("[FLPV] the view of a cab failed", var5);
            view = null;
            return null;
         }
      }
   }

   static double inside() {
      return in;
   }

   record Pose(Vec3 at, float yaw, float pitch) {
   }
}
