package com.flpv.breach;

import com.tacz.guns.entity.EntityKineticBullet;
import java.lang.reflect.Method;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

final class TaczBulletDamageCompat {
   static final String PENETRATION_DAMAGE_MULTIPLIER_KEY = "flpv:penetration_damage_multiplier";
   static final String GLASS_PASSTHROUGH_MULTIPLIER_KEY = "flpv:glass_passthrough_multiplier";
   private static boolean lookupComplete;
   private static boolean unavailableLogged;
   private static Method setShotDamageMultiplierMethod;

   private TaczBulletDamageCompat() {
   }

   static float getStoredMultiplier(EntityKineticBullet var0, String var1) {
      CompoundTag var2 = var0.getPersistentData();
      return var2.contains(var1) ? var2.getFloat(var1) : 1.0F;
   }

   static void storeMultiplierAndTryApply(EntityKineticBullet var0, String var1, float var2) {
      var0.getPersistentData().putFloat(var1, Math.max(0.0F, var2));
      tryApplyShotDamageMultiplier(var0, combinedStoredMultiplier(var0));
   }

   static float getDamageWithStoredMultipliers(EntityKineticBullet var0, Vec3 var1) {
      return Math.max(0.0F, var0.getDamage(var1) * combinedStoredMultiplier(var0));
   }

   private static float combinedStoredMultiplier(EntityKineticBullet var0) {
      CompoundTag var1 = var0.getPersistentData();
      float var2 = var1.contains("flpv:penetration_damage_multiplier") ? var1.getFloat("flpv:penetration_damage_multiplier") : 1.0F;
      float var3 = var1.contains("flpv:glass_passthrough_multiplier") ? var1.getFloat("flpv:glass_passthrough_multiplier") : 1.0F;
      return Math.max(0.0F, var2 * var3);
   }

   private static void tryApplyShotDamageMultiplier(EntityKineticBullet var0, float var1) {
      Method var2 = findSetShotDamageMultiplierMethod();
      if (var2 == null) {
         logUnavailableOnce();
      } else {
         try {
            var2.invoke(var0, var1);
         } catch (RuntimeException | ReflectiveOperationException var4) {
            logUnavailableOnce();
            FLPVBreach.LOGGER.debug("Could not invoke TaCZ bullet damage multiplier API; using fallback damage reduction.", var4);
         }
      }
   }

   private static Method findSetShotDamageMultiplierMethod() {
      if (lookupComplete) {
         return setShotDamageMultiplierMethod;
      } else {
         lookupComplete = true;

         try {
            setShotDamageMultiplierMethod = EntityKineticBullet.class.getMethod("setShotDamageMultiplier", float.class);
         } catch (NoSuchMethodException var1) {
            setShotDamageMultiplierMethod = null;
         }

         return setShotDamageMultiplierMethod;
      }
   }

   private static void logUnavailableOnce() {
      if (!unavailableLogged) {
         unavailableLogged = true;
         FLPVBreach.LOGGER.warn("TaCZ EntityKineticBullet#setShotDamageMultiplier(float) is unavailable; using internal penetration damage fallback only.");
      }
   }
}
