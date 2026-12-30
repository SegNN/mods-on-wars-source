package com.flpv.economy;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;

public final class FLPVWeaponCap {
   public static final float MAX_DAMAGE = 30.0F;
   private static final Map<String, Boolean> ALLOWED = new ConcurrentHashMap<>();

   private FLPVWeaponCap() {
   }

   public static float damageOf(String var0) {
      if (var0 != null && !var0.isBlank() && var0.contains("GunId")) {
         try {
            CompoundTag var1 = TagParser.parseTag(var0);
            ResourceLocation var2 = ResourceLocation.tryParse(var1.getString("GunId"));
            return var2 == null ? -1.0F : TimelessAPI.getCommonGunIndex(var2).map(var0x -> {
               BulletData var1x = var0x.getGunData().getBulletData();
               return var1x.getDamageAmount() / Math.max(1, var1x.getBulletAmount());
            }).orElse(-1.0F);
         } catch (Throwable var3) {
            return -1.0F;
         }
      } else {
         return -1.0F;
      }
   }

   public static boolean allowed(String var0) {
      if (var0 != null && !var0.isBlank()) {
         Boolean var1 = ALLOWED.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            float var2 = damageOf(var0);
            if (var2 < 0.0F) {
               return true;
            } else {
               boolean var3 = var2 <= 30.0F || FLPVArsenal.listed(FLPVArsenal.gunIdOf(var0));
               ALLOWED.put(var0, var3);
               return var3;
            }
         }
      } else {
         return true;
      }
   }
}
