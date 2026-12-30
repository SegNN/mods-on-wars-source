package com.flpv.breach;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.resource.index.CommonGunIndex;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class BulletDamageCalculator {
   private BulletDamageCalculator() {
   }

   static double calculate(EntityKineticBullet var0, Vec3 var1) {
      double var2 = Math.max(var0.getDamage(var1), 0.0F);
      ResourceLocation var4 = var0.getGunId();
      ResourceLocation var5 = var0.getAmmoId();
      var2 *= BallisticBlockConfig.DAMAGE_MULTIPLIER.get();
      var2 *= BallisticBlockRules.getConfiguredMultiplier(var4, (List<? extends String>)BallisticBlockConfig.GUN_DAMAGE_MULTIPLIERS.get(), 1.0);
      var2 *= BallisticBlockRules.getConfiguredMultiplier(var5, (List<? extends String>)BallisticBlockConfig.AMMO_DAMAGE_MULTIPLIERS.get(), 1.0);
      if (isShotgun(var4, var5) && isCloseRange(var0, var1)) {
         var2 *= BallisticBlockConfig.SHOTGUN_CLOSE_RANGE_MULTIPLIER.get();
      }

      return var2;
   }

   static boolean isShotgunImpact(EntityKineticBullet var0, Vec3 var1) {
      return isShotgun(var0.getGunId(), var0.getAmmoId()) && isCloseRange(var0, var1);
   }

   static boolean isHighCaliber(EntityKineticBullet var0) {
      ResourceLocation var1 = var0.getGunId();
      ResourceLocation var2 = var0.getAmmoId();
      return containsAny(var1, "50", "bmg", "127", "m107", "m95", "338", "lapua", "762", "7_62", "7.62", "308")
         || containsAny(var2, "50", "bmg", "127", "338", "lapua", "762", "7_62", "7.62", "308");
   }

   static boolean isArmorPiercing(EntityKineticBullet var0) {
      return containsAny(var0.getAmmoId(), "ap", "armor_piercing", "armour_piercing", "fmj", "steel_core")
         || containsAny(var0.getGunId(), "ap", "anti_material", "m107", "m95");
   }

   static boolean isAutomaticWeapon(EntityKineticBullet var0) {
      return containsAny(var0.getGunId(), "smg", "lmg", "mg", "ak", "m4", "m16", "scar", "g36", "vector", "minigun", "auto");
   }

   private static boolean isShotgun(ResourceLocation var0, ResourceLocation var1) {
      try {
         if (TimelessAPI.getCommonGunIndex(var0).map(BulletDamageCalculator::isShotgunIndex).orElse(false)) {
            return true;
         }
      } catch (RuntimeException var3) {
         FLPVBreach.LOGGER.debug("Could not inspect TaCZ gun index {}", var0, var3);
      }

      return var1 != null && var1.getPath().toLowerCase(Locale.ROOT).contains("12g");
   }

   private static boolean isShotgunIndex(CommonGunIndex var0) {
      return "shotgun".equalsIgnoreCase(var0.getType()) || var0.getBulletData().getBulletAmount() > 1;
   }

   private static boolean isCloseRange(EntityKineticBullet var0, Vec3 var1) {
      Entity var2 = var0.getOwner();
      if (var2 == null) {
         return false;
      } else {
         double var3 = (Double)BallisticBlockConfig.SHOTGUN_CLOSE_RANGE.get();
         return var2.position().distanceTo(var1) <= var3;
      }
   }

   private static boolean containsAny(ResourceLocation var0, String... var1) {
      if (var0 == null) {
         return false;
      } else {
         String var2 = var0.getPath().toLowerCase(Locale.ROOT);

         for (String var6 : var1) {
            if (var2.contains(var6)) {
               return true;
            }
         }

         return false;
      }
   }
}
