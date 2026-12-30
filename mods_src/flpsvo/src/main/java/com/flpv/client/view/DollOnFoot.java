package com.flpv.client.view;

import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class DollOnFoot {
   private static final Field VEHICLE = ObfuscationReflectionHelper.findField(Entity.class, "f_19824_");
   public static boolean off;
   private static Entity rider;
   private static Entity vehicle;
   private static boolean ground;
   private static Vec3 motion;
   private static double xo;
   private static double yo;
   private static double zo;
   private static double xOld;
   private static double yOld;
   private static double zOld;

   private DollOnFoot() {
   }

   public static void begin(Entity var0) {
      end();
      if (!off && var0 != null && var0.getVehicle() != null && var0.level().isClientSide) {
         vehicle = var0.getVehicle();
         if (seat(var0, null)) {
            rider = var0;
            ground = var0.onGround();
            motion = var0.getDeltaMovement();
            xo = var0.xo;
            yo = var0.yo;
            zo = var0.zo;
            xOld = var0.xOld;
            yOld = var0.yOld;
            zOld = var0.zOld;
            var0.setOnGround(true);
            var0.setDeltaMovement(Vec3.ZERO);
            var0.xo = var0.xOld = var0.getX();
            var0.yo = var0.yOld = var0.getY();
            var0.zo = var0.zOld = var0.getZ();
         }
      }
   }

   public static void end() {
      if (rider != null) {
         Entity var0 = rider;
         rider = null;
         seat(var0, vehicle);
         vehicle = null;
         var0.setOnGround(ground);
         var0.setDeltaMovement(motion);
         var0.xo = xo;
         var0.yo = yo;
         var0.zo = zo;
         var0.xOld = xOld;
         var0.yOld = yOld;
         var0.zOld = zOld;
      }
   }

   private static boolean seat(Entity var0, Entity var1) {
      try {
         VEHICLE.set(var0, var1);
         return true;
      } catch (IllegalAccessException var3) {
         return false;
      }
   }
}
