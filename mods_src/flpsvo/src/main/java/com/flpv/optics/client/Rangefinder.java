package com.flpv.optics.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

final class Rangefinder {
   static final double RANGE = 4000.0;

   private Rangefinder() {
   }

   static double crossElevationDegrees(double var0) {
      double var2 = 0.10185185F;
      return Math.toDegrees(Math.atan(var2 * Math.tan(Math.toRadians(var0) / 2.0)));
   }

   static Vec3 direction(Camera var0, double var1) {
      return Vec3.directionFromRotation((float)(var0.getXRot() - crossElevationDegrees(var1)), var0.getYRot());
   }

   static double measure(Minecraft var0, Vec3 var1, Vec3 var2) {
      ClientLevel var3 = var0.level;
      Entity var4 = var0.getCameraEntity() != null ? var0.getCameraEntity() : var0.player;
      if (var3 != null && var4 != null) {
         Vec3 var5 = var1.add(var2.scale(4000.0));
         BlockHitResult var6 = var3.clip(new ClipContext(var1, var5, Block.COLLIDER, Fluid.NONE, var4));
         double var7 = var6.getType() == Type.MISS ? Double.POSITIVE_INFINITY : var6.getLocation().distanceTo(var1);
         Vec3 var9 = var7 == Double.POSITIVE_INFINITY ? var5 : var6.getLocation();
         AABB var10 = var4.getBoundingBox().expandTowards(var9.subtract(var4.getEyePosition())).inflate(1.0);
         EntityHitResult var11 = ProjectileUtil.getEntityHitResult(
            var4, var1, var9, var10, var0x -> !var0x.isSpectator() && var0x.isPickable(), var7 == Double.POSITIVE_INFINITY ? 1.6E7 : var7 * var7
         );
         if (var11 != null) {
            var7 = Math.min(var7, var11.getLocation().distanceTo(var1));
         }

         return var7 == Double.POSITIVE_INFINITY ? -1.0 : var7;
      } else {
         return -1.0;
      }
   }

   static String format(double var0, float var2) {
      if (var0 < 0.0) {
         return "----";
      } else {
         int var3 = (int)Math.min(9999L, Math.round(var0));
         float var4 = 1.0F - (1.0F - Math.max(0.0F, Math.min(1.0F, var2))) * (1.0F - Math.max(0.0F, Math.min(1.0F, var2)));
         return Integer.toString(Math.round(var3 * var4));
      }
   }
}
