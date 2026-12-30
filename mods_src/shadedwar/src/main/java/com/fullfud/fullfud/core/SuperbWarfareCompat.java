package com.fullfud.fullfud.core;

import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

public final class SuperbWarfareCompat {
   private static final String VEHICLE_ENTITY_CLASS = "com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity";
   private static final String MOD_DAMAGE_TYPES_CLASS = "com.atsuishio.superbwarfare.init.ModDamageTypes";
   @Nullable
   private static Class<?> vehicleClass;
   private static boolean vehicleClassLoaded;
   @Nullable
   private static Method customExplosionDamageFactory;
   private static boolean customExplosionFactoryLoaded;

   private SuperbWarfareCompat() {
   }

   public static boolean isVehicle(@Nullable Entity entity) {
      if (entity == null) {
         return false;
      } else {
         Class<?> resolvedVehicleClass = resolveVehicleClass();
         if (resolvedVehicleClass != null) {
            return resolvedVehicleClass.isInstance(entity);
         } else {
            try {
               for (Class<?> clazz = entity.getClass(); clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
                  String className = clazz.getName();
                  if (className.contains("superbwarfare") && className.contains("vehicle")) {
                     return true;
                  }
               }

               return false;
            } catch (Exception var4) {
               return false;
            }
         }
      }
   }

   public static DamageSource explosionDamageSource(ServerLevel level, Entity directEntity, @Nullable Entity attacker) {
      Method factory = resolveCustomExplosionFactory();
      if (factory != null) {
         try {
            if (factory.invoke(null, level.registryAccess(), directEntity, attacker) instanceof DamageSource damageSource) {
               return damageSource;
            }
         } catch (Exception var6) {
         }
      }

      return level.damageSources().explosion(directEntity, attacker != null ? attacker : directEntity);
   }

   @Nullable
   private static Class<?> resolveVehicleClass() {
      if (!vehicleClassLoaded) {
         vehicleClassLoaded = true;

         try {
            vehicleClass = Class.forName("com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity");
         } catch (Exception var1) {
            vehicleClass = null;
         }
      }

      return vehicleClass;
   }

   @Nullable
   private static Method resolveCustomExplosionFactory() {
      if (!customExplosionFactoryLoaded) {
         customExplosionFactoryLoaded = true;

         try {
            customExplosionDamageFactory = Class.forName("com.atsuishio.superbwarfare.init.ModDamageTypes")
               .getMethod("causeCustomExplosionDamage", RegistryAccess.class, Entity.class, Entity.class);
         } catch (Exception var1) {
            customExplosionDamageFactory = null;
         }
      }

      return customExplosionDamageFactory;
   }
}
