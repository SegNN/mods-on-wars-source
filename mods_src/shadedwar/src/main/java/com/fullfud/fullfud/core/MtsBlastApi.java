package com.fullfud.fullfud.core;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.systems.LanguageSystem;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;

public final class MtsBlastApi {
   private static final MethodHandle WIDTH = optional(BoundingBox.class, "getWorldWidthRadius", double.class);
   private static final MethodHandle HEIGHT = optional(BoundingBox.class, "getWorldHeightRadius", double.class);
   private static final MethodHandle DEPTH = optional(BoundingBox.class, "getWorldDepthRadius", double.class);
   private static final MethodHandle BYPASS = optional(Damage.class, "bypassIgnoredExplosiveDamage", Damage.class);

   private MtsBlastApi() {
   }

   public static double widthRadius(BoundingBox box) {
      return radius(WIDTH, box, box.widthRadius);
   }

   public static double heightRadius(BoundingBox box) {
      return radius(HEIGHT, box, box.heightRadius);
   }

   public static double depthRadius(BoundingBox box) {
      return radius(DEPTH, box, box.depthRadius);
   }

   public static Damage explosive(Damage damage) {
      damage.setExplosive().ignoreCooldown();
      if (BYPASS == null) {
         return damage;
      } else {
         try {
            return (Damage)BYPASS.invokeExact((Damage)damage);
         } catch (Throwable var2) {
            throw propagate(var2);
         }
      }
   }

   public static LanguageEntry deathLanguage() {
      return MtsBlastApi.LanguageHolder.EXPLOSION;
   }

   private static double radius(MethodHandle accessor, BoundingBox box, double legacyRadius) {
      if (accessor == null) {
         return legacyRadius;
      } else {
         try {
            return (double)accessor.invokeExact((BoundingBox)box);
         } catch (Throwable var5) {
            throw propagate(var5);
         }
      }
   }

   private static MethodHandle optional(Class<?> owner, String name, Class<?> result) {
      try {
         return MethodHandles.publicLookup().findVirtual(owner, name, MethodType.methodType(result));
      } catch (NoSuchMethodException var4) {
         return null;
      } catch (IllegalAccessException var5) {
         throw new IllegalStateException("Cannot access IV method " + name, var5);
      }
   }

   private static RuntimeException propagate(Throwable failure) {
      if (failure instanceof Error error) {
         throw error;
      } else {
         return (RuntimeException)(failure instanceof RuntimeException runtime
            ? runtime
            : new IllegalStateException("IV explosion API invocation failed", failure));
      }
   }

   private static final class LanguageHolder {
      private static final LanguageEntry EXPLOSION = resolve();

      private static LanguageEntry resolve() {
         try {
            return (LanguageEntry)LanguageSystem.class.getField("DEATH_EXPLOSION_NULL").get(null);
         } catch (NoSuchFieldException var1) {
            return LanguageSystem.DEATH_BULLET_NULL;
         } catch (IllegalAccessException var2) {
            throw new IllegalStateException("Cannot access IV explosion language", var2);
         }
      }
   }
}
