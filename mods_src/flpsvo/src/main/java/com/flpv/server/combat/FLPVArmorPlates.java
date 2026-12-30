package com.flpv.server.combat;

import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class FLPVArmorPlates {
   public static final String DATA = "PlateData";
   public static final String FRONT = "FrontPlate";
   public static final String BACK = "BackPlate";
   private static final Map<String, float[]> TIERS = Map.of(
      "default",
      new float[]{0.0F, 0.0F, 0.0F, 0.0F, 0.0F},
      "level_iia",
      new float[]{1.0F, 3.0F, 0.5F, 0.15F, 0.03F},
      "level_ii",
      new float[]{3.0F, 5.0F, 0.55F, 0.25F, 0.06F},
      "level_iiia",
      new float[]{5.0F, 7.0F, 0.6F, 0.3F, 0.1F},
      "level_iii",
      new float[]{7.0F, 10.0F, 0.65F, 0.4F, 0.15F},
      "level_iv",
      new float[]{10.0F, 15.0F, 0.7F, 0.5F, 0.25F}
   );
   public static final float WEAR = 1.5F;

   private FLPVArmorPlates() {
   }

   public static FLPVArmorPlates.Result absorbTorsoHit(ServerPlayer var0, @Nullable Entity var1, @Nullable Entity var2, float var3) {
      if (var0 != null && !(var3 <= 0.0F)) {
         Vec3 var4;
         if (var1 != null && var1 != var0) {
            var4 = var1.position().subtract(var0.position());
         } else {
            if (var2 == null) {
               return FLPVArmorPlates.Result.none(var3);
            }

            var4 = var2.getDeltaMovement().reverse();
         }

         return absorb(var0, isFrontHit(var0, var4), var3);
      } else {
         return FLPVArmorPlates.Result.none(var3);
      }
   }

   public static boolean isFrontHit(ServerPlayer var0, Vec3 var1) {
      double var2 = Math.toRadians(FLPVProneHitbox.lying(var0) ? FLPVProneHitbox.bodyYaw(var0) : var0.yBodyRot);
      return -Math.sin(var2) * var1.x + Math.cos(var2) * var1.z >= 0.0;
   }

   public static FLPVArmorPlates.Result absorb(ServerPlayer var0, boolean var1, float var2) {
      ItemStack var3 = var0.getItemBySlot(EquipmentSlot.CHEST);
      if (!var3.isEmpty() && var3.hasTag()) {
         CompoundTag var4 = var3.getTag();
         if (var4 != null && var4.contains("PlateData", 10)) {
            CompoundTag var5 = var4.getCompound("PlateData");
            String var6 = var1 ? "FrontPlate" : "BackPlate";
            if (!var5.contains(var6, 10)) {
               return FLPVArmorPlates.Result.none(var2);
            } else {
               CompoundTag var7 = var5.getCompound(var6);
               float var8 = var7.getFloat("MaxDurability");
               float var9 = Mth.clamp(var7.getFloat("CurrentDurability"), 0.0F, Math.max(0.0F, var8));
               if (!(var8 <= 0.0F) && !(var9 <= 0.0F)) {
                  float var10 = reduction(var7.getString("Tier"), var9 / var8, var2);
                  float var11 = Math.max(0.0F, var9 - var2 * 1.5F);
                  var7.putFloat("CurrentDurability", var11);
                  CompoundTag var12 = var5.copy();
                  var12.put(var6, var7.copy());
                  var4.put("PlateData", var12);
                  return new FLPVArmorPlates.Result(var2 * (1.0F - var10), var6, var9, var11);
               } else {
                  return FLPVArmorPlates.Result.none(var2);
               }
            }
         } else {
            return FLPVArmorPlates.Result.none(var2);
         }
      } else {
         return FLPVArmorPlates.Result.none(var2);
      }
   }

   public static float reduction(String var0, float var1, float var2) {
      if (var1 <= 0.0F) {
         return 0.0F;
      } else {
         float[] var3 = TIERS.get(var0 == null ? "" : var0.toLowerCase(Locale.ROOT));
         if (var3 == null) {
            var3 = TIERS.get("level_iii");
         }

         float var4 = var2 <= var3[0]
            ? var3[2]
            : (var2 <= var3[1] ? Mth.map(var2, var3[0], var3[1], var3[2], var3[3]) : Mth.clampedMap(var2, var3[1], 2.0F * var3[1], var3[3], var3[4]));
         return var1 >= 0.05F ? var4 : var4 * 0.2F;
      }
   }

   public record Result(float damage, @Nullable String plate, float durabilityBefore, float durabilityAfter) {
      static FLPVArmorPlates.Result none(float var0) {
         return new FLPVArmorPlates.Result(var0, null, 0.0F, 0.0F);
      }
   }
}
