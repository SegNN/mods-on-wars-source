package com.flpv.breach;

import com.tacz.guns.entity.EntityKineticBullet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class BloodHitEffectHandler {
   private static final long DUPLICATE_WINDOW_TICKS = 3L;
   private static final Map<BloodHitEffectHandler.HitKey, Long> RECENT_HITS = new HashMap<>();

   private BloodHitEffectHandler() {
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent var0) {
      if (effectsEnabled() && var0.getEntity().level() instanceof ServerLevel var1) {
         if (!(var0.getAmount() <= 0.0F)) {
            LivingEntity var3 = var0.getEntity();
            sendFromDamageSource(var1, var0.getSource(), var3, var0.getAmount());
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent var0) {
      if (effectsEnabled() && var0.getEntity().level() instanceof ServerLevel var1 && !(var0.getAmount() <= 0.0F)) {
         sendFromDamageSource(var1, var0.getSource(), var0.getEntity(), var0.getAmount());
      }
   }

   @SubscribeEvent
   public static void onProjectileImpact(ProjectileImpactEvent var0) {
      if (effectsEnabled() && var0.getProjectile() instanceof EntityKineticBullet var1 && var1.level() instanceof ServerLevel var2) {
         if (var0.getRayTraceResult() instanceof EntityHitResult var4 && var4.getEntity() instanceof LivingEntity var5) {
            sendOnce(var2, var1, var5, var4.getLocation(), 0.0F);
         }
      }
   }

   public static void onPlayerShot(LivingEntity var0, Entity var1, Vec3 var2, float var3) {
      if (effectsEnabled() && var1 instanceof EntityKineticBullet var4 && var0.level() instanceof ServerLevel var5) {
         sendOnce(var5, var4, var0, var2 == null ? impactLocation(var4, var0) : var2, var3);
      }
   }

   private static void sendFromDamageSource(ServerLevel var0, DamageSource var1, LivingEntity var2, float var3) {
      if (var1.getDirectEntity() instanceof EntityKineticBullet var8) {
         sendOnce(var0, var8, var2, impactLocation(var8, var2), var3);
      } else if (looksLikeTaCZBulletDamage(var1)) {
         Entity var5 = var1.getEntity();
         Vec3 var6 = var2.getEyePosition().add(0.0, -var2.getBbHeight() * 0.25, 0.0);
         Vec3 var7 = var5 == null ? var2.getLookAngle().scale(-1.0) : var2.position().subtract(var5.position());
         sendGenericOnce(var0, var2, var1.getMsgId().hashCode(), var6, var7, var3);
      }
   }

   private static void sendOnce(ServerLevel var0, EntityKineticBullet var1, LivingEntity var2, Vec3 var3, float var4) {
      long var5 = var0.getGameTime();
      cleanup(var5);
      BloodHitEffectHandler.HitKey var7 = new BloodHitEffectHandler.HitKey(var1.getId(), var2.getId());
      Long var8 = RECENT_HITS.get(var7);
      if (var8 == null || var5 - var8 > 3L) {
         RECENT_HITS.put(var7, var5);
         Vec3 var9 = var1.getDeltaMovement();
         if (var9.lengthSqr() < 0.001) {
            var9 = var2.position().subtract(var3);
         }

         BloodHitEffectHandler.ArmorProfile var10 = armorProfile(var2);
         boolean var11 = BulletDamageCalculator.isHighCaliber(var1);
         boolean var12 = BulletDamageCalculator.isShotgunImpact(var1, var3);
         boolean var13 = BulletDamageCalculator.isArmorPiercing(var1);
         boolean var14 = var10.helmet && var3.y >= var2.getEyeY() - 0.35;
         float var15 = armorReduction(var10, var13, var11, var12);
         BloodHitFxNetwork.send(var0, var2, var3, var9, var11, var12, var13, var10.armored, var14, var15, var4);
      }
   }

   public static void body(ServerLevel var0, Entity var1, Vec3 var2, Vec3 var3, boolean var4, float var5) {
      if (effectsEnabled()) {
         BloodHitFxNetwork.send(var0, var1, var2, var3, var4, false, true, false, false, 1.0F, var5);
      }
   }

   private static void sendGenericOnce(ServerLevel var0, LivingEntity var1, int var2, Vec3 var3, Vec3 var4, float var5) {
      long var6 = var0.getGameTime();
      cleanup(var6);
      BloodHitEffectHandler.HitKey var8 = new BloodHitEffectHandler.HitKey(var2, var1.getId());
      Long var9 = RECENT_HITS.get(var8);
      if (var9 == null || var6 - var9 > 3L) {
         RECENT_HITS.put(var8, var6);
         BloodHitEffectHandler.ArmorProfile var10 = armorProfile(var1);
         boolean var11 = var10.helmet && var3.y >= var1.getEyeY() - 0.35;
         float var12 = var10.armored ? 0.42F : 1.0F;
         BloodHitFxNetwork.send(var0, var1, var3, var4, false, false, false, var10.armored, var11, var12, var5);
      }
   }

   private static boolean effectsEnabled() {
      return (Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get()
         && (
            (Boolean)BallisticBlockConfig.ENABLE_BLOOD_MIST.get()
               || (Boolean)BallisticBlockConfig.ENABLE_WALL_SPLATTER.get()
               || (Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()
         );
   }

   private static boolean looksLikeTaCZBulletDamage(DamageSource var0) {
      String var1 = var0.getMsgId().toLowerCase(Locale.ROOT);
      if (containsAny(var1, "tacz", "bullet", "gun", "kinetic", "projectile")) {
         return true;
      } else {
         Entity var2 = var0.getEntity();
         Entity var3 = var0.getDirectEntity();
         return entityIdContains(var2, "tacz", "bullet", "gun") || entityIdContains(var3, "tacz", "bullet", "kinetic");
      }
   }

   private static boolean entityIdContains(Entity var0, String... var1) {
      if (var0 == null) {
         return false;
      } else {
         ResourceLocation var2 = ForgeRegistries.ENTITY_TYPES.getKey(var0.getType());
         String var3 = var2 == null ? "" : var2.toString().toLowerCase(Locale.ROOT);
         return containsAny(var3, var1);
      }
   }

   private static BloodHitEffectHandler.ArmorProfile armorProfile(LivingEntity var0) {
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

      if (isArmoredEntity(var0)) {
         var1 = true;
      }

      return new BloodHitEffectHandler.ArmorProfile(var1, var2, var7);
   }

   private static boolean isShield(ItemStack var0) {
      return !var0.isEmpty() && var0.is(Items.SHIELD);
   }

   private static boolean isArmoredEntity(LivingEntity var0) {
      ResourceLocation var1 = ForgeRegistries.ENTITY_TYPES.getKey(var0.getType());
      String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
      return containsAny(var2, "armored", "armoured", "armor", "armour", "tank", "apc", "ifv", "vehicle", "turret", "mech", "drone");
   }

   private static float armorReduction(BloodHitEffectHandler.ArmorProfile var0, boolean var1, boolean var2, boolean var3) {
      if (!var0.armored) {
         return 1.0F;
      } else {
         double var4 = var1 ? 0.56 : 0.34;
         if (var2) {
            var4 += 0.16;
         }

         if (var3) {
            var4 -= 0.1;
         }

         if (var0.shield) {
            var4 -= 0.12;
         }

         return (float)Math.max(0.12, Math.min(0.82, var4));
      }
   }

   private static Vec3 impactLocation(EntityKineticBullet var0, LivingEntity var1) {
      Vec3 var2 = var0.position();
      return var2.distanceToSqr(var1.position()) <= Math.max(4.0, (double)(var1.getBbWidth() * var1.getBbWidth() + var1.getBbHeight() * var1.getBbHeight()))
         ? var2.add(0.0, var1.getBbHeight() * 0.12, 0.0)
         : var1.getEyePosition().add(0.0, -var1.getBbHeight() * 0.25, 0.0);
   }

   private static boolean containsAny(String var0, String... var1) {
      for (String var5 : var1) {
         if (var0.contains(var5)) {
            return true;
         }
      }

      return false;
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
