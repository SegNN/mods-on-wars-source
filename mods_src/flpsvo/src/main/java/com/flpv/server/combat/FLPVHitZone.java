package com.flpv.server.combat;

import com.flpv.config.FLPVCombatConfig;
import com.flpv.knock.KnockLookup;
import com.flpv.medical.FLPVBodyPart;
import com.tacz.guns.util.HitboxHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FLPVHitZone {
   static final double TORSO_X = 0.265;
   static final double TORSO_Z = 0.2;
   static final double HEAD = 0.25;
   static final double ARM_X = 0.5;

   private FLPVHitZone() {
   }

   public static FLPVHitZone.Entry entry(ServerPlayer var0, Entity var1) {
      Vec3 var2 = var1.position();
      Vec3 var3 = var1.getDeltaMovement();
      if (var3.lengthSqr() < 1.0E-6) {
         return null;
      } else {
         AABB var4 = var0.getBoundingBox();
         Vec3 var5 = var0.position();
         if (!KnockLookup.knocked(var0)) {
            try {
               var4 = HitboxHelper.getFixedBoundingBox(var0, var1 instanceof Projectile var6 ? var6.getOwner() : null);
               Vec3 var10 = HitboxHelper.getPlayerVelocity(var0);
               double var7 = var0.getBbWidth() / 2.0;
               var5 = new Vec3(
                  var10.x >= 0.0 ? var4.minX + var7 : var4.maxX - var7,
                  var10.y >= 0.0 ? var4.minY : var4.minY - var10.y,
                  var10.z >= 0.0 ? var4.minZ + var7 : var4.maxZ - var7
               );
            } catch (Throwable var9) {
               var4 = var0.getBoundingBox();
               var5 = var0.position();
            }
         }

         Vec3 var11 = var3.normalize();
         Vec3 var12 = var4.contains(var2) ? var2 : (Vec3)var4.clip(var2, var2.add(var3)).orElse(null);
         if (var12 == null) {
            Vec3 var8 = var5.add(0.0, var0.getBbHeight() * 0.5, 0.0);
            var12 = var2.add(var11.scale(Mth.clamp(var8.subtract(var2).dot(var11), 0.0, var3.length())));
         }

         return new FLPVHitZone.Entry(var12, var11, var5);
      }
   }

   public static boolean upright(ServerPlayer var0) {
      Pose var1 = var0.getPose();
      return var1 != Pose.SWIMMING && var1 != Pose.SPIN_ATTACK && var1 != Pose.FALL_FLYING && var0.getBbHeight() >= 1.0F;
   }

   public static FLPVBodyPart part(FLPVHitZone.Entry var0, double var1, float var3, boolean var4) {
      double var5 = Math.toRadians(var3);
      double var7 = Math.cos(var5);
      double var9 = Math.sin(var5);
      Vec3 var11 = var0.point().subtract(var0.feet());
      double var12 = var11.x * var7 + var11.z * var9;
      double var14 = -var11.x * var9 + var11.z * var7;
      double var16 = var11.y;
      double var18 = var0.dir().x * var7 + var0.dir().z * var9;
      double var20 = -var0.dir().x * var9 + var0.dir().z * var7;
      double var22 = var0.dir().y;
      double var24 = var1 * (var4 ? FLPVCombatConfig.CROUCHING_FEET_MAX_REL_Y : FLPVCombatConfig.STANDING_FEET_MAX_REL_Y);
      double var26 = var1 * (var4 ? FLPVCombatConfig.CROUCHING_LEGS_MAX_REL_Y : FLPVCombatConfig.STANDING_LEGS_MAX_REL_Y);
      double var28 = var1 * (var4 ? FLPVCombatConfig.CROUCHING_BODY_MAX_REL_Y : FLPVCombatConfig.STANDING_BODY_MAX_REL_Y);
      double var30 = cast(var12, var16, var14, var18, var22, var20, -0.25, 0.25, var28, var1 + 0.15, 0.25);
      double var32 = cast(var12, var16, var14, var18, var22, var20, -0.265, 0.265, var26, var28, 0.2);
      double var34 = cast(var12, var16, var14, var18, var22, var20, -0.265, 0.265, -0.1, var26, 0.2);
      double var36 = Math.min(var30, Math.min(var32, var34));
      if (var36 < Double.MAX_VALUE) {
         if (var36 == var32) {
            return FLPVBodyPart.BODY;
         } else if (var36 == var30) {
            return FLPVBodyPart.HEAD;
         } else {
            boolean var45 = var12 + var18 * var36 >= 0.0;
            if (var16 + var22 * var36 < var24) {
               return var45 ? FLPVBodyPart.LEFT_FOOT : FLPVBodyPart.RIGHT_FOOT;
            } else {
               return var45 ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
            }
         }
      } else {
         double var38 = var18 * var18 + var20 * var20;
         double var40 = var38 < 1.0E-6 ? 0.0 : Mth.clamp(-(var12 * var18 + var14 * var20) / var38, 0.0, 1.5);
         double var42 = var16 + var22 * var40;
         boolean var44 = var12 + var18 * var40 >= 0.0;
         if (var42 < var24) {
            return var44 ? FLPVBodyPart.LEFT_FOOT : FLPVBodyPart.RIGHT_FOOT;
         } else if (var42 < var26) {
            return var44 ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
         } else if (var42 < var28) {
            return Math.abs(var12 + var18 * var40) > 0.265 ? (var44 ? FLPVBodyPart.LEFT_ARM : FLPVBodyPart.RIGHT_ARM) : FLPVBodyPart.BODY;
         } else {
            return FLPVBodyPart.HEAD;
         }
      }
   }

   private static double cast(
      double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16, double var18, double var20
   ) {
      double var22 = -0.5;
      double var24 = 1.6;

      for (int var26 = 0; var26 < 3; var26++) {
         double var27 = var26 == 0 ? var0 : (var26 == 1 ? var2 : var4);
         double var29 = var26 == 0 ? var6 : (var26 == 1 ? var8 : var10);
         double var31 = var26 == 0 ? var12 : (var26 == 1 ? var16 : -var20);
         double var33 = var26 == 0 ? var14 : (var26 == 1 ? var18 : var20);
         if (Math.abs(var29) < 1.0E-9) {
            if (var27 < var31 || var27 > var33) {
               return Double.MAX_VALUE;
            }
         } else {
            double var35 = (var31 - var27) / var29;
            double var37 = (var33 - var27) / var29;
            var22 = Math.max(var22, Math.min(var35, var37));
            var24 = Math.min(var24, Math.max(var35, var37));
            if (var22 > var24) {
               return Double.MAX_VALUE;
            }
         }
      }

      return var22;
   }

   public record Entry(Vec3 point, Vec3 dir, Vec3 feet) {
   }
}
