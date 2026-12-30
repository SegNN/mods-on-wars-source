package com.flpv.compat;

import com.flpv.FLPV;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class FLPVDroneFire {
   public static final double REACH = 7.0;
   private static final double DIRECT = 1.5;
   private static final String PACKAGE = "com.fullfud.fullfud.common.entity.";
   public static final byte FIRE = 3;
   private static boolean broken;
   private static Method isP1;
   private static Method isArmed;
   private static Method destroy;

   private FLPVDroneFire() {
   }

   public static boolean ready(Object var0) {
      if (!broken && var0 != null && var0.getClass().getName().equals("com.fullfud.fullfud.common.entity.FpvDroneEntity")) {
         try {
            if (isP1 == null) {
               isArmed = var0.getClass().getMethod("isArmed");
               isP1 = var0.getClass().getMethod("isP1Sun");
            }

            return (Boolean)isP1.invoke(var0) && (Boolean)isArmed.invoke(var0);
         } catch (Throwable var2) {
            fail(var2);
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean detonate(Object var0, ServerPlayer var1) {
      if (ready(var0) && var0 instanceof Entity var2 && !var2.isRemoved() && var2.level() instanceof ServerLevel var3) {
         try {
            if (destroy == null) {
               Method var10 = Class.forName("com.fullfud.fullfud.common.entity.FpvDroneImpact").getDeclaredMethod("destroyOnImpact", var2.getClass());
               var10.setAccessible(true);
               destroy = var10;
            }

            Vec3 var11 = var2.position();

            for (Entity var6 : var3.getEntities(var2, var2.getBoundingBox().inflate(7.0), Entity::isAlive)) {
               boolean var7 = var6.getClass().getName().equals("com.fullfud.fullfud.common.entity.ShahedDroneEntity");
               if (var7 || var6.getClass().getName().equals("com.fullfud.fullfud.common.entity.Fp5FlamingoEntity")) {
                  Vec3 var8 = var6.getBoundingBox().getCenter();
                  if (!(var6.getBoundingBox().distanceToSqr(var11) > 49.0)
                     && var3.clip(new ClipContext(var11, var8, Block.COLLIDER, Fluid.NONE, var2)).getType() == Type.MISS) {
                     if (var7) {
                        var6.getClass()
                           .getMethod("interceptedAt", Vec3.class, boolean.class)
                           .invoke(var6, var11, var6.getBoundingBox().inflate(1.5).contains(var11));
                     } else {
                        var6.getClass().getMethod("interceptedAt", Vec3.class).invoke(var6, var11);
                     }
                  }
               }
            }

            destroy.invoke(null, var2);
            return true;
         } catch (Throwable var9) {
            fail(var9);
            return false;
         }
      } else {
         return false;
      }
   }

   private static void fail(Throwable var0) {
      broken = true;
      FLPV.LOGGER.warn("The P1-SUN's fire button is off (Shaded War is not the known version)", var0);
   }
}
