package com.flpv.compat.c4;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

public final class FLPVC4Body {
   public static final double PX = 0.05859375;
   public static final double NECK = 1.4071874999999998;
   public static final double NECK_CROUCH = 1.0946875;
   public static final double CROUCH_LEAN = 0.5;
   public static final double CHEST_DOWN = 0.26367188F;
   public static final double SURFACE = 0.16;
   public static final double CHARGE_HALF = 0.11177083333333333;
   public static final double DEPTH = 0.25177083333333333;
   public static final double MAX_LATERAL = 0.08;

   private FLPVC4Body() {
   }

   public static LivingEntity bodyOf(Entity var0, FLPVC4Charge var1) {
      if (var1.flpv$stuck() && !var1.flpv$vehicleAttached()) {
         int var2 = var1.flpv$stuckEntity();
         if (var2 < 0) {
            return null;
         } else {
            return var0.level().getEntity(var2) instanceof LivingEntity var4 ? var4 : null;
         }
      } else {
         return null;
      }
   }

   public static float[] attachment(LivingEntity var0, Vec3 var1) {
      double var2 = Math.toRadians(var0.yBodyRot);
      Vec3 var4 = new Vec3(-Math.sin(var2), 0.0, Math.cos(var2));
      Vec3 var5 = new Vec3(-Math.cos(var2), 0.0, -Math.sin(var2));
      Vec3 var6 = var1.subtract(var0.getX(), var0.getY(), var0.getZ());
      float var7 = var6.dot(var4) >= -1.0E-4 ? 1.0F : -1.0F;
      float var8 = (float)Mth.clamp(var6.dot(var5), -0.08, 0.08);
      return new float[]{var8, var7};
   }

   private static double scale(LivingEntity var0) {
      double var1 = var0.getType().getDimensions().height * var0.getScale();
      return var1 > 0.05 ? var1 / 1.8 : 1.0;
   }

   public static FLPVC4Body.BodyPose pose(LivingEntity var0, float var1, float var2, float var3) {
      boolean var4 = var3 >= 1.0F;
      double var5 = var4 ? var0.getX() : Mth.lerp(var3, var0.xo, var0.getX());
      double var7 = var4 ? var0.getY() : Mth.lerp(var3, var0.yo, var0.getY());
      double var9 = var4 ? var0.getZ() : Mth.lerp(var3, var0.zo, var0.getZ());
      float var11 = var4 ? var0.yBodyRot : Mth.rotLerp(var3, var0.yBodyRotO, var0.yBodyRot);
      double var12 = Math.toRadians(var11);
      Vec3 var14 = new Vec3(-Math.sin(var12), 0.0, Math.cos(var12));
      Vec3 var15 = new Vec3(-Math.cos(var12), 0.0, -Math.sin(var12));
      double var16 = var2 >= 0.0F ? 1.0 : -1.0;
      boolean var18 = var0.isCrouching() && !var0.isPassenger();
      double var19 = var18 ? 0.5 : 0.0;
      double var21 = var18 ? 1.0946875 : 1.4071874999999998;
      double var23 = Math.sin(var19);
      double var25 = Math.cos(var19);
      double var27 = -0.26367188F * var23 + var16 * 0.25177083333333333 * var25;
      double var29 = var21 - 0.26367188F * var25 - var16 * 0.25177083333333333 * var23;
      double var31 = var16 * var25;
      double var33 = -var16 * var23;
      float var35 = var0.isFallFlying() ? 0.0F : var0.getSwimAmount(var4 ? 1.0F : var3);
      if (var35 > 0.0F) {
         double var36 = var0.isInWater() ? -90.0 - var0.getXRot() : -90.0;
         double var38 = Math.toRadians(Mth.lerp(var35, 0.0F, (float)var36));
         double var40 = Math.sin(var38);
         double var42 = Math.cos(var38);
         double var44 = var27 * var42 - var29 * var40;
         double var46 = var27 * var40 + var29 * var42;
         var27 = var44;
         var29 = var46;
         double var48 = var31 * var42 - var33 * var40;
         double var50 = var31 * var40 + var33 * var42;
         var31 = var48;
         var33 = var50;
         if (var0.getPose() == Pose.SWIMMING) {
            var27 = var44 + (-0.3 * var42 + var40);
            var29 = var46 + (-0.3 * var40 - var42);
         }
      }

      double var52 = scale(var0);
      Vec3 var53 = new Vec3(var5, var7, var9).add(var14.scale(var27 * var52)).add(0.0, var29 * var52, 0.0).add(var15.scale(var1));
      Vec3 var39 = var14.scale(var31).add(0.0, var33, 0.0);
      Vec3 var54 = var14.scale(var16);
      float var41 = (float)Math.toDegrees(Math.atan2(var54.x, -var54.z));
      float var55 = (float)Math.toDegrees(Math.atan2(var16 * var31, var33));
      return new FLPVC4Body.BodyPose(var53, var39, var41, var55);
   }

   public static FLPVC4Body.BodyPose pose(FLPVC4Charge var0, LivingEntity var1, float var2) {
      return pose(var1, var0.flpv$offsetX(), var0.flpv$offsetY(), var2);
   }

   public static boolean onStuck(Entity var0, FLPVC4Charge var1, Entity var2, Vec3 var3, Vec3 var4) {
      if (!(var2 instanceof LivingEntity var5)) {
         return false;
      } else {
         Vec3 var6 = new Vec3(var0.xo, var0.yo, var0.zo);
         Vec3 var7 = var4 != null && !(var4.lengthSqr() < 1.0E-6) ? var4.normalize() : Vec3.ZERO;
         Vec3 var8 = var6.distanceToSqr(var5.position()) > 0.01 && var6.distanceToSqr(var5.position()) < 64.0 ? var6 : var3.subtract(var7.scale(0.11177083333333333));
         float[] var9 = attachment(var5, var8);
         var1.flpv$setOffsets(var9[0], var9[1], 0.0F);
         var1.flpv$setStuckAngles(var9[1] >= 0.0F ? 0.0F : 180.0F, 90.0F);
         FLPVC4Body.BodyPose var10 = pose(var5, var9[0], var9[1], 1.0F);
         var0.setPos(var10.position());
         var0.setDeltaMovement(Vec3.ZERO);
         return true;
      }
   }

   public static boolean tick(Entity var0, FLPVC4Charge var1) {
      if (var1.flpv$stuck() && !var1.flpv$vehicleAttached()) {
         int var2 = var1.flpv$stuckEntity();
         if (var2 < 0) {
            return false;
         } else {
            Entity var3 = var0.level().getEntity(var2);
            if (var3 != null && !(var3 instanceof LivingEntity)) {
               return false;
            } else {
               LivingEntity var4 = (LivingEntity)var3;
               boolean var5 = var4 == null || var4.isRemoved() || !var4.isAlive() || var4.isSpectator();
               if (var5) {
                  if (!var0.level().isClientSide) {
                     drop(var0, var1, var4);
                  }

                  return true;
               } else {
                  var0.setPos(pose(var1, var4, 1.0F).position());
                  var0.setDeltaMovement(Vec3.ZERO);
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   public static void drop(Entity var0, FLPVC4Charge var1, LivingEntity var2) {
      var1.flpv$setStuck(false);
      var1.flpv$setStuckEntity(-1);
      var1.flpv$setOffsets(0.0F, 0.0F, 0.0F);
      var0.noPhysics = false;
      var0.setNoGravity(false);
      Vec3 var3 = var2 == null ? Vec3.ZERO : var2.getDeltaMovement().scale(0.5);
      var0.setDeltaMovement(var3.x, Math.min(var3.y, 0.0) - 0.05, var3.z);
   }

   public static boolean afterLoad(Entity var0, FLPVC4Charge var1) {
      if (var1.flpv$stuck() && !var1.flpv$vehicleAttached() && var1.flpv$supportFace() < 0) {
         drop(var0, var1, null);
         return true;
      } else {
         return false;
      }
   }

   public static boolean onBody(Entity var0, FLPVC4Charge var1) {
      return var1.flpv$stuck() && !var1.flpv$vehicleAttached() && var1.flpv$stuckEntity() >= 0 && bodyOf(var0, var1) != null;
   }

   public record BodyPose(Vec3 position, Vec3 normal, float yaw, float pitch) {
   }
}
