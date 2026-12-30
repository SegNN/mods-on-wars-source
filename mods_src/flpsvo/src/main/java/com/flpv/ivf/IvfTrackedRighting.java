package com.flpv.ivf;

import com.flpv.FLPV;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class IvfTrackedRighting {
   private IvfTrackedRighting() {
   }

   public static boolean isTracked(Entity var0) {
      return var0 != null && var0.getClass().getName().endsWith(".Bmp2Entity");
   }

   public static boolean overturned(Entity var0) {
      return isTracked(var0) && !var0.isRemoved() && IvfFleet.isOverturned(var0);
   }

   public static String rightUp(Entity var0) {
      if (!isTracked(var0) || var0.isRemoved() || var0.level().isClientSide) {
         return "Техника исчезла";
      } else if (!var0.getPassengers().isEmpty()) {
         return "В технике кто-то сидит";
      } else if (!IvfFleet.isOverturned(var0)) {
         return "Техника не перевёрнута";
      } else if (IvfFleet.speed(var0) > 1.0) {
         return "Техника ещё движется";
      } else {
         try {
            Class var1 = var0.getClass();
            ClassLoader var2 = var1.getClassLoader();
            String var3 = var1.getName().substring(0, var1.getName().lastIndexOf(46));
            Class var4 = Class.forName(var3 + ".VehicleWorld", false, var2);
            Object var5 = var4.getMethod("find", Level.class).invoke(null, var0.level());
            if (var5 == null) {
               return "Техника не готова";
            } else {
               Object var6 = var4.getMethod("physics").invoke(var5);
               if (Boolean.TRUE.equals(var6.getClass().getMethod("faulted").invoke(var6))) {
                  return "Физика техники сломана";
               } else {
                  Field var7 = field(var1, "assembly");
                  Field var8 = field(var1, "saved");
                  Field var9 = field(var1, "savedTag");
                  Field var10 = field(var1, "savedRotation");
                  if (var7 != null && var8 != null && var9 != null && var10 != null) {
                     float var11 = IvfFleet.headingYaw(var0);
                     if (!Float.isFinite(var11)) {
                        var11 = var0.getYRot();
                     }

                     double var12 = upright(var0);
                     var4.getMethod("detachAuxiliary", Entity.class, boolean.class).invoke(var5, var0, false);
                     var7.set(var0, null);
                     var8.set(var0, Map.of());
                     var9.set(var0, new CompoundTag());
                     var10.set(var0, null);
                     var0.setYRot(var11);
                     var0.setPos(var0.getX(), var12, var0.getZ());
                     var1.getMethod("assembly").invoke(var0);
                     return null;
                  } else {
                     return "Эту технику так не поставить (другая версия IVF)";
                  }
               }
            }
         } catch (Throwable var14) {
            FLPV.LOGGER.warn("An IVF tracked vehicle could not be set upright: {}", var14.toString());
            return "Не получилось поставить технику";
         }
      }
   }

   private static double upright(Entity var0) {
      AABB var1 = var0.getBoundingBox();
      double var2 = var1.minY + 0.1;
      double var4 = Math.max(var1.getXsize(), var1.getZsize()) / 2.0;
      double var6 = Math.max(1.5, Math.min(var1.getYsize(), 3.5));

      for (int var8 = 0; var8 <= 4; var8++) {
         double var9 = Math.floor(var2) + var8 + 0.05;
         if (!(var9 < var2 - 1.0)) {
            AABB var11 = new AABB(
               var0.getX() - var4 * 0.7, var9 + 0.2, var0.getZ() - var4 * 0.7, var0.getX() + var4 * 0.7, var9 + var6, var0.getZ() + var4 * 0.7
            );
            if (var0.level().noCollision(var11)) {
               return Math.max(var9, var2);
            }
         }
      }

      return var2 + 1.0;
   }

   private static Field field(Class<?> var0, String var1) {
      Class var2 = var0;

      while (var2 != null && var2 != Object.class) {
         try {
            Field var3 = var2.getDeclaredField(var1);
            var3.setAccessible(true);
            return var3;
         } catch (NoSuchFieldException var4) {
            var2 = var2.getSuperclass();
         } catch (Throwable var5) {
            return null;
         }
      }

      return null;
   }
}
