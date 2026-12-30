package com.flpv.breach;

import com.tacz.guns.entity.EntityKineticBullet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class ArmorHitEffectHandler {
   private static final long DUPLICATE_WINDOW_TICKS = 4L;
   private static final Map<ArmorHitEffectHandler.HitKey, Long> RECENT_HITS = new HashMap<>();

   private ArmorHitEffectHandler() {
   }

   private static void livingHit(ServerLevel var0, EntityKineticBullet var1, LivingEntity var2) {
      ArmorHitEffectHandler.ArmorProfile var3 = armorProfile(var2);
      if (var3.armored) {
         Vec3 var4 = impactLocation(var1, var2);
         boolean var5 = BulletDamageCalculator.isHighCaliber(var1);
         boolean var6 = BulletDamageCalculator.isArmorPiercing(var1);
         boolean var7 = isWeakCaliber(var1);
         boolean var8 = var3.helmet && var4.y >= var2.getEyeY() - 0.35;
         boolean var9 = shouldDeflect(var0, var1, var5, var6, var7, var8, false, var3.shield);
         sendOnce(var0, var1, var2, var4, var5, var6, var7, var8, false, var9);
      }
   }

   @SubscribeEvent
   public static void onProjectileImpact(ProjectileImpactEvent var0) {
      if ((Boolean)BallisticBlockConfig.ENABLE_ARMOR_HIT_EFFECTS.get()
         && var0.getProjectile() instanceof EntityKineticBullet var1
         && var1.level() instanceof ServerLevel var2) {
         if (var0.getRayTraceResult() instanceof EntityHitResult var4) {
            if (var4.getEntity() instanceof LivingEntity var13) {
               livingHit(var2, var1, var13);
            } else {
               Entity var5 = var4.getEntity();
               if (isArmoredVehicle(var5)) {
                  Vec3 var14 = var4.getLocation();
                  boolean var7 = BulletDamageCalculator.isHighCaliber(var1);
                  boolean var8 = BulletDamageCalculator.isArmorPiercing(var1);
                  boolean var9 = isWeakCaliber(var1);
                  boolean var10 = shouldDeflect(var2, var1, var7, var8, var9, false, true, false);
                  sendOnce(var2, var1, var5, var14, var7, var8, var9, false, true, var10);
               }
            }
         }
      }
   }

   private static void sendOnce(
      ServerLevel var0, EntityKineticBullet var1, Entity var2, Vec3 var3, boolean var4, boolean var5, boolean var6, boolean var7, boolean var8, boolean var9
   ) {
      long var10 = var0.getGameTime();
      cleanup(var10);
      ArmorHitEffectHandler.HitKey var12 = new ArmorHitEffectHandler.HitKey(var1.getId(), var2.getId());
      Long var13 = RECENT_HITS.get(var12);
      if (var13 == null || var10 - var13 > 4L) {
         RECENT_HITS.put(var12, var10);
         Vec3 var14 = var1.getDeltaMovement().lengthSqr() < 0.001 ? var2.position().subtract(var3) : var1.getDeltaMovement().scale(-1.0);
         ArmorHitFxNetwork.send(var0, var2, var3, var14, var4, var5, var6, var7, var8, var9);
      }
   }

   private static ArmorHitEffectHandler.ArmorProfile armorProfile(LivingEntity var0) {
      boolean var1 = false;
      boolean var2 = false;

      for (ItemStack var4 : var0.getArmorSlots()) {
         if (!var4.isEmpty()) {
            var1 = true;
            if (var4.getItem() instanceof ArmorItem var5 && var5.getEquipmentSlot() == EquipmentSlot.HEAD && var5.getDefense() > 0) {
               var2 = true;
            }
         }
      }

      boolean var7 = isShield(var0.getUseItem()) || isShield(var0.getMainHandItem()) || isShield(var0.getOffhandItem());
      if (var0.isBlocking() && var7) {
         var1 = true;
      }

      if (isArmoredVehicle(var0)) {
         var1 = true;
      }

      return new ArmorHitEffectHandler.ArmorProfile(var1, var2, var7);
   }

   private static boolean isShield(ItemStack var0) {
      return !var0.isEmpty() && var0.is(Items.SHIELD);
   }

   private static boolean isArmoredVehicle(Entity var0) {
      ResourceLocation var1 = ForgeRegistries.ENTITY_TYPES.getKey(var0.getType());
      String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
      return containsAny(var2, "armored", "armoured", "armor", "armour", "tank", "apc", "ifv", "vehicle", "turret", "mech", "drone");
   }

   private static Vec3 impactLocation(EntityKineticBullet var0, LivingEntity var1) {
      Vec3 var2 = var0.position();
      return var2.distanceToSqr(var1.position()) <= Math.max(4.0, (double)(var1.getBbWidth() * var1.getBbWidth() + var1.getBbHeight() * var1.getBbHeight()))
         ? var2.add(0.0, var1.getBbHeight() * 0.12, 0.0)
         : var1.getEyePosition().add(0.0, -var1.getBbHeight() * 0.25, 0.0);
   }

   private static boolean shouldDeflect(
      ServerLevel var0, EntityKineticBullet var1, boolean var2, boolean var3, boolean var4, boolean var5, boolean var6, boolean var7
   ) {
      if (!(Boolean)BallisticBlockConfig.ENABLE_ARMOR_RICOCHET.get()) {
         return false;
      } else {
         double var8 = (Double)BallisticBlockConfig.ARMOR_RICOCHET_CHANCE.get();
         if (var4) {
            var8 += 0.18;
         }

         if (var5) {
            var8 += 0.08;
         }

         if (var7) {
            var8 += 0.16;
         }

         if (var6) {
            var8 += 0.12;
         }

         if (var2) {
            var8 -= 0.22;
         }

         if (var3) {
            var8 -= 0.28;
         }

         if (BulletDamageCalculator.isShotgunImpact(var1, var1.position())) {
            var8 += 0.12;
         }

         return var0.random.nextDouble() < MthClamp(var8, 0.02, 0.92);
      }
   }

   private static boolean isWeakCaliber(EntityKineticBullet var0) {
      ResourceLocation var1 = var0.getAmmoId();
      ResourceLocation var2 = var0.getGunId();
      return containsAny(path(var1), "9mm", "45acp", "380", "22lr", "57", "5_7", "pistol")
         || containsAny(path(var2), "pistol", "glock", "m1911", "m9", "smg", "vector");
   }

   private static String path(ResourceLocation var0) {
      return var0 == null ? "" : var0.getPath().toLowerCase(Locale.ROOT);
   }

   private static boolean containsAny(String var0, String... var1) {
      for (String var5 : var1) {
         if (var0.contains(var5)) {
            return true;
         }
      }

      return false;
   }

   private static double MthClamp(double var0, double var2, double var4) {
      return Math.max(var2, Math.min(var4, var0));
   }

   private static void cleanup(long var0) {
      Iterator var2 = RECENT_HITS.entrySet().iterator();

      while (var2.hasNext()) {
         if (var0 - (Long)((Entry)var2.next()).getValue() > 80L) {
            var2.remove();
         }
      }
   }

   private record ArmorProfile(boolean armored, boolean helmet, boolean shield) {
   }

   private record HitKey(int bulletId, int targetId) {
   }
}
