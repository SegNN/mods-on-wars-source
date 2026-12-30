package com.flpv.server.combat;

import com.flpv.medical.FLPVBodyPart;
import java.lang.reflect.Method;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FLPVProneHitbox {
   public static final double SHIFT = 0.55;
   public static final double FEET = -1.0;
   public static final double HEAD_TOP = 0.9;
   public static final double NECK = 0.4;
   public static final double HALF_WIDTH = 0.35;
   public static final double HEIGHT = 0.6;
   private static Method proneState;
   private static Method statePhase;
   private static Method stateAnchor;
   private static Method stateTarget;
   private static Method stateStart;
   private static Method stateDuration;
   private static boolean proneChecked;

   private FLPVProneHitbox() {
   }

   public static boolean lying(Entity var0) {
      return var0 instanceof Player var1 && var1.getPose() == Pose.SWIMMING && !var1.isPassenger() && !var1.isFallFlying() && !var1.isSpectator();
   }

   public static float bodyYaw(Player var0) {
      try {
         if (!proneChecked) {
            proneChecked = true;
            Class var1 = Class.forName("com.locknar.taczammocheck.prone.ProneServer");
            Class var2 = Class.forName("com.locknar.taczammocheck.prone.ProneServer$State");
            proneState = var1.getMethod("state", Player.class);
            statePhase = var2.getMethod("phase");
            stateAnchor = var2.getMethod("anchor");
            stateTarget = var2.getMethod("target");
            stateStart = var2.getMethod("start");
            stateDuration = var2.getMethod("duration");
         }

         if (proneState == null) {
            return var0.yBodyRot;
         } else {
            Object var8 = proneState.invoke(null, var0);
            if (var8 == null) {
               return var0.yBodyRot;
            } else {
               float var9 = (Float)stateAnchor.invoke(var8);
               if ((Integer)statePhase.invoke(var8) != 4) {
                  return var9;
               } else {
                  double var3 = Mth.clamp(
                     (double)(var0.level().getGameTime() - (Long)stateStart.invoke(var8)) / Math.max(1, (Integer)stateDuration.invoke(var8)), 0.0, 1.0
                  );
                  double var5 = Mth.clamp((var3 - 0.16) / 0.84, 0.0, 1.0);
                  var5 = var5 * var5 * (3.0 - 2.0 * var5);
                  return var9 + Mth.wrapDegrees((Float)stateTarget.invoke(var8) - var9) * (float)var5;
               }
            }
         }
      } catch (Throwable var7) {
         proneState = null;
         return var0.yBodyRot;
      }
   }

   public static double shift(Player var0) {
      return var0.isInWater() ? 0.0 : 0.55;
   }

   public static FLPVProneHitbox.Hit clip(Player var0, Vec3 var1, Vec3 var2, Vec3 var3) {
      float var4 = bodyYaw(var0) * (float) (Math.PI / 180.0);
      double var5 = -Mth.sin(var4);
      double var7 = Mth.cos(var4);
      double var11 = -var5;
      double var13 = shift(var0);
      Vec3 var15 = toLocal(var2.subtract(var1), var5, var7, var7, var11);
      Vec3 var16 = toLocal(var3.subtract(var1), var5, var7, var7, var11);
      AABB var17 = new AABB(-0.35, 0.0, -1.0 + var13, 0.35, 0.6, 0.9 + var13);
      Vec3 var18 = (Vec3)var17.clip(var15, var16).orElse(null);
      if (var18 == null) {
         return null;
      } else {
         double var19 = var18.x;
         double var21 = var18.z;
         Vec3 var23 = var1.add(var7 * var19 + var5 * var21, var18.y, var11 * var19 + var7 * var21);
         return new FLPVProneHitbox.Hit(var23, var21 - var13, var19, var21 - var13 >= 0.4);
      }
   }

   private static Vec3 toLocal(Vec3 var0, double var1, double var3, double var5, double var7) {
      return new Vec3(var0.x * var5 + var0.z * var7, var0.y, var0.x * var1 + var0.z * var3);
   }

   public static FLPVBodyPart part(FLPVProneHitbox.Hit var0) {
      boolean var1 = var0.side() >= 0.0;
      if (var0.head()) {
         return FLPVBodyPart.HEAD;
      } else if (var0.along() > -0.3) {
         if (Math.abs(var0.side()) > 0.22) {
            return var1 ? FLPVBodyPart.LEFT_ARM : FLPVBodyPart.RIGHT_ARM;
         } else {
            return FLPVBodyPart.BODY;
         }
      } else if (var0.along() > -0.85) {
         return var1 ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
      } else {
         return var1 ? FLPVBodyPart.LEFT_FOOT : FLPVBodyPart.RIGHT_FOOT;
      }
   }

   public record Hit(Vec3 pos, double along, double side, boolean head) {
   }
}
