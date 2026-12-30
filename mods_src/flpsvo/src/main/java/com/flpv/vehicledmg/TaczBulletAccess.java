package com.flpv.vehicledmg;

import com.tacz.guns.entity.EntityKineticBullet;
import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;

public final class TaczBulletAccess {
   private static boolean resolved;
   private static Field explosion;
   private static Field explosionRadius;
   private static Field explosionDamage;
   private static Field pierce;

   private TaczBulletAccess() {
   }

   private static void resolve() {
      if (!resolved) {
         resolved = true;
         explosion = field("explosion");
         explosionRadius = field("explosionRadius");
         explosionDamage = field("explosionDamage");
         pierce = field("pierce");
      }
   }

   private static Field field(String var0) {
      try {
         Field var1 = EntityKineticBullet.class.getDeclaredField(var0);
         var1.setAccessible(true);
         return var1;
      } catch (Throwable var2) {
         return null;
      }
   }

   public static boolean isExplosive(Entity var0) {
      resolve();
      if (var0 instanceof EntityKineticBullet && explosion != null) {
         try {
            return explosion.getBoolean(var0);
         } catch (Throwable var2) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static double explosionRadius(Entity var0) {
      resolve();

      try {
         return var0 instanceof EntityKineticBullet && explosionRadius != null ? explosionRadius.getFloat(var0) : 0.0;
      } catch (Throwable var2) {
         return 0.0;
      }
   }

   public static double explosionDamage(Entity var0) {
      resolve();

      try {
         return var0 instanceof EntityKineticBullet && explosionDamage != null ? explosionDamage.getFloat(var0) : 0.0;
      } catch (Throwable var2) {
         return 0.0;
      }
   }

   public static void stop(Entity var0) {
      resolve();
      if (var0 instanceof EntityKineticBullet && pierce != null) {
         try {
            pierce.setInt(var0, 1);
         } catch (Throwable var2) {
         }
      }
   }

   public static String ammoId(Entity var0) {
      try {
         return var0 instanceof EntityKineticBullet var1 && var1.getAmmoId() != null ? var1.getAmmoId().toString() : "";
      } catch (Throwable var2) {
         return "";
      }
   }
}
