package com.fullfud.fullfud.core;

import java.lang.reflect.Field;
import mcinterface1201.BuilderEntityExisting;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.PartGun;

public final class MtsVehicleAccess {
   private static final Field ENTITY = field(BuilderEntityExisting.class, "entity");

   private MtsVehicleAccess() {
   }

   public static AEntityB_Existing entity(BuilderEntityExisting builder) {
      try {
         return (AEntityB_Existing)ENTITY.get(builder);
      } catch (IllegalAccessException var2) {
         throw new IllegalStateException("Cannot read IV vehicle entity", var2);
      }
   }

   public static int loadedBulletCount(PartGun gun) {
      try {
         return MtsVehicleAccess.GunHolder.LOADED_BULLETS.getInt(gun);
      } catch (IllegalAccessException var2) {
         throw new IllegalStateException("Cannot read IV loaded ammunition", var2);
      }
   }

   private static Field field(Class<?> owner, String name) {
      try {
         Field field = owner.getDeclaredField(name);
         field.setAccessible(true);
         return field;
      } catch (ReflectiveOperationException var3) {
         throw new IllegalStateException("Cannot access IV field " + name, var3);
      }
   }

   private static final class GunHolder {
      private static final Field LOADED_BULLETS = MtsVehicleAccess.field(PartGun.class, "loadedBulletCount");
   }
}
