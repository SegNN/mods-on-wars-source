package com.flpv.compat;

import com.flpv.hangar.FLPVHangarIv;
import com.flpv.util.FLPVUtils;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketVehicleServerMovement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class FLPVVehicleFlipIv {
   public static final double OVERTURNED_UP = 0.5;

   private FLPVVehicleFlipIv() {
   }

   public static Object vehicleOf(Object var0) {
      if (var0 instanceof APart var4) {
         return var4.masterEntity instanceof EntityVehicleF_Physics var2 ? var2 : null;
      } else {
         return var0 instanceof EntityVehicleF_Physics var1 ? var1 : null;
      }
   }

   public static Object vehicleOfEntity(Entity var0) {
      Object var1 = FLPVUtils.getMtsVehicleFromEntity(var0);
      return var1 == null ? null : vehicleOf(var1);
   }

   private static Point3D up(EntityVehicleF_Physics var0) {
      Point3D var1 = new Point3D(0.0, 1.0, 0.0);
      var0.orientation.rotate(var1);
      return var1;
   }

   public static boolean overturned(Object var0) {
      return var0 instanceof EntityVehicleF_Physics var1 && var1.isValid && !var1.outOfHealth ? up(var1).y < 0.5 : false;
   }

   public static double tiltDegrees(Object var0) {
      return var0 instanceof EntityVehicleF_Physics var1 ? Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, up(var1).y)))) : 0.0;
   }

   public static boolean occupied(Object var0) {
      if (var0 instanceof EntityVehicleF_Physics var1) {
         if (var1.rider != null) {
            return true;
         } else {
            for (APart var3 : var1.parts) {
               if (var3 instanceof PartSeat var4 && var4.rider != null) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static double[] position(Object var0) {
      EntityVehicleF_Physics var1 = (EntityVehicleF_Physics)var0;
      return new double[]{var1.position.x, var1.position.y, var1.position.z};
   }

   public static FLPVVehicleFlipIv.Frame begin(Object var0) {
      EntityVehicleF_Physics var1 = (EntityVehicleF_Physics)var0;
      FLPVVehicleFlipIv.Frame var2 = new FLPVVehicleFlipIv.Frame();
      var2.start.set(var1.orientation);
      Point3D var3 = new Point3D(0.0, 0.0, 1.0);
      var1.orientation.rotate(var3);
      double var4;
      if (Math.hypot(var3.x, var3.z) > 0.25) {
         var4 = Math.toDegrees(Math.atan2(var3.x, var3.z));
      } else {
         var4 = var1.orientation.angles.y;
      }

      var2.target.setToAngles(new Point3D(0.0, var4, 0.0));
      var2.hw = Math.max(0.5, (double)((JSONVehicle)var1.definition).general.width) / 2.0;
      var2.hh = Math.max(0.5, (double)((JSONVehicle)var1.definition).general.height) / 2.0;
      var2.hd = Math.max(1.0, (double)((JSONVehicle)var1.definition).general.depth) / 2.0;
      var2.lx = 0.0;
      var2.ly = var2.hh;
      var2.lz = 0.0;
      Point3D var6 = new Point3D(var2.lx, var2.ly, var2.lz);
      var1.orientation.rotate(var6);
      var2.cx = var1.position.x + var6.x;
      var2.cy = var1.position.y + var6.y;
      var2.cz = var1.position.z + var6.z;
      var2.lowStart = halfHeight(var1.orientation, var2);
      var2.qStart = quaternion(var2.start);
      var2.qTarget = quaternion(var2.target);
      return var2;
   }

   private static double halfHeight(RotationMatrix var0, FLPVVehicleFlipIv.Frame var1) {
      Point3D var2 = new Point3D(1.0, 0.0, 0.0);
      Point3D var3 = new Point3D(0.0, 1.0, 0.0);
      Point3D var4 = new Point3D(0.0, 0.0, 1.0);
      var0.rotate(var2);
      var0.rotate(var3);
      var0.rotate(var4);
      return Math.abs(var2.y) * var1.hw + Math.abs(var3.y) * var1.hh + Math.abs(var4.y) * var1.hd;
   }

   static double[] quaternion(RotationMatrix var0) {
      double var1 = var0.m00 + var0.m11 + var0.m22;
      double var3;
      double var5;
      double var7;
      double var9;
      if (var1 > 0.0) {
         double var11 = Math.sqrt(var1 + 1.0) * 2.0;
         var3 = var11 / 4.0;
         var5 = (var0.m21 - var0.m12) / var11;
         var7 = (var0.m02 - var0.m20) / var11;
         var9 = (var0.m10 - var0.m01) / var11;
      } else if (var0.m00 > var0.m11 && var0.m00 > var0.m22) {
         double var15 = Math.sqrt(1.0 + var0.m00 - var0.m11 - var0.m22) * 2.0;
         var3 = (var0.m21 - var0.m12) / var15;
         var5 = var15 / 4.0;
         var7 = (var0.m01 + var0.m10) / var15;
         var9 = (var0.m02 + var0.m20) / var15;
      } else if (var0.m11 > var0.m22) {
         double var13 = Math.sqrt(1.0 + var0.m11 - var0.m00 - var0.m22) * 2.0;
         var3 = (var0.m02 - var0.m20) / var13;
         var5 = (var0.m01 + var0.m10) / var13;
         var7 = var13 / 4.0;
         var9 = (var0.m12 + var0.m21) / var13;
      } else {
         double var14 = Math.sqrt(1.0 + var0.m22 - var0.m00 - var0.m11) * 2.0;
         var3 = (var0.m10 - var0.m01) / var14;
         var5 = (var0.m02 + var0.m20) / var14;
         var7 = (var0.m12 + var0.m21) / var14;
         var9 = var14 / 4.0;
      }

      double var16 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7 + var9 * var9);
      return new double[]{var3 / var16, var5 / var16, var7 / var16, var9 / var16};
   }

   static double[] slerp(double[] var0, double[] var1, double var2) {
      double var4 = var0[0] * var1[0] + var0[1] * var1[1] + var0[2] * var1[2] + var0[3] * var1[3];
      double[] var6 = (double[])var1.clone();
      if (var4 < 0.0) {
         var4 = -var4;

         for (int var7 = 0; var7 < 4; var7++) {
            var6[var7] = -var6[var7];
         }
      }

      double var9;
      double var15;
      if (var4 > 0.9995) {
         var15 = 1.0 - var2;
         var9 = var2;
      } else {
         double var11 = Math.acos(var4);
         double var13 = Math.sin(var11);
         var15 = Math.sin((1.0 - var2) * var11) / var13;
         var9 = Math.sin(var2 * var11) / var13;
      }

      double[] var16 = new double[4];

      for (int var12 = 0; var12 < 4; var12++) {
         var16[var12] = var15 * var0[var12] + var9 * var6[var12];
      }

      double var17 = Math.sqrt(var16[0] * var16[0] + var16[1] * var16[1] + var16[2] * var16[2] + var16[3] * var16[3]);

      for (int var14 = 0; var14 < 4; var14++) {
         var16[var14] /= var17;
      }

      return var16;
   }

   static void setMatrix(RotationMatrix var0, double[] var1) {
      double var2 = var1[0];
      double var4 = var1[1];
      double var6 = var1[2];
      double var8 = var1[3];
      var0.m00 = 1.0 - 2.0 * (var6 * var6 + var8 * var8);
      var0.m01 = 2.0 * (var4 * var6 - var8 * var2);
      var0.m02 = 2.0 * (var4 * var8 + var6 * var2);
      var0.m10 = 2.0 * (var4 * var6 + var8 * var2);
      var0.m11 = 1.0 - 2.0 * (var4 * var4 + var8 * var8);
      var0.m12 = 2.0 * (var6 * var8 - var4 * var2);
      var0.m20 = 2.0 * (var4 * var8 - var6 * var2);
      var0.m21 = 2.0 * (var6 * var8 + var4 * var2);
      var0.m22 = 1.0 - 2.0 * (var4 * var4 + var6 * var6);
   }

   public static boolean apply(Object var0, FLPVVehicleFlipIv.Frame var1, double var2) {
      EntityVehicleF_Physics var4 = (EntityVehicleF_Physics)var0;
      double var5 = var2 * var2 * (3.0 - 2.0 * var2);
      RotationMatrix var7 = new RotationMatrix();
      setMatrix(var7, slerp(var1.qStart, var1.qTarget, var5));
      double var8 = halfHeight(var7, var1);
      Point3D var10 = new Point3D(var1.lx, var1.ly, var1.lz);
      var7.rotate(var10);
      double var11 = var1.cy + (var8 - var1.lowStart);
      double var13 = var1.cx - var10.x;
      double var15 = var11 - var10.y;
      double var17 = var1.cz - var10.z;
      if (Double.isFinite(var8)
         && Double.isFinite(var13)
         && Double.isFinite(var15)
         && Double.isFinite(var17)
         && Double.isFinite(var7.m00)
         && Double.isFinite(var7.m22)) {
         Point3D var19 = new Point3D(var4.orientation.angles.x, var4.orientation.angles.y, var4.orientation.angles.z);
         double var20 = var4.position.x;
         double var22 = var4.position.y;
         double var24 = var4.position.z;
         var4.orientation.set(var7);
         var4.orientation.convertToAngles();
         var4.position.set(var13, var15, var17);
         var4.prevPosition.set(var4.position);
         var4.prevOrientation.set(var4.orientation);
         var4.motion.set(0.0, 0.0, 0.0);
         var4.prevMotion.set(0.0, 0.0, 0.0);
         var4.rotation.setToZero();
         Point3D var26 = new Point3D(var13 - var20, var15 - var22, var17 - var24);
         Point3D var27 = new Point3D(var4.orientation.angles.x - var19.x, var4.orientation.angles.y - var19.y, var4.orientation.angles.z - var19.z).clamp180();
         InterfaceManager.packetInterface.sendToAllClients(new PacketVehicleServerMovement(var4, var26, var27, 0.0));
         return true;
      } else {
         return false;
      }
   }

   public static Entity entityOf(Object var0, ServerLevel var1) {
      EntityVehicleF_Physics var2 = (EntityVehicleF_Physics)var0;
      return FLPVHangarIv.builderOf(var1, var2, var2.position.x, var2.position.y, var2.position.z);
   }

   public static AEntityB_Existing internal(Entity var0) {
      try {
         return var0 instanceof BuilderEntityExisting var1 ? InterfaceInterface.toInternal(var1) : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   public static final class Frame {
      final RotationMatrix start = new RotationMatrix();
      final RotationMatrix target = new RotationMatrix();
      double[] qStart;
      double[] qTarget;
      double cx;
      double cy;
      double cz;
      double lx;
      double ly;
      double lz;
      double hw;
      double hh;
      double hd;
      double lowStart;
   }
}
