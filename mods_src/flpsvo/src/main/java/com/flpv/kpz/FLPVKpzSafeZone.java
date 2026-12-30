package com.flpv.kpz;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVKpzSafeZone {
   public static final double HEIGHT = 12.0;

   private FLPVKpzSafeZone() {
   }

   private static boolean inside(FLPVKpz.Spot var0, double var1, String var3, double var4, double var6, double var8) {
      return var0 != null && var0.isSet() && var0.dim.equals(var3)
         ? Math.hypot(var4 - var0.x, var8 - var0.z) <= var1 && Math.abs(var6 - var0.y) <= 12.0
         : false;
   }

   public static boolean inZone(String var0, double var1, double var3, double var5) {
      if (var0 == null) {
         return false;
      } else {
         FLPVKpz.Config var7 = FLPVKpz.config();
         return var7.red != null && inside(var7.red.cell, var7.red.radius, var0, var1, var3, var5)
            || var7.blue != null && inside(var7.blue.cell, var7.blue.radius, var0, var1, var3, var5)
            || var7.pmc != null && inside(var7.pmc.cell, var7.pmc.radius, var0, var1, var3, var5);
      }
   }

   public static boolean inZone(Entity var0) {
      return var0 != null && inZone(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ());
   }

   public static boolean protects(Entity var0, DamageSource var1) {
      if (!(var0 instanceof Player) || var0.level().isClientSide) {
         return false;
      } else if (var1 != null && var1.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return false;
      } else {
         return var1 != null && var1.getEntity() instanceof Player var2 && var2 != var0 && inZone(var2) ? true : inZone(var0);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void attack(LivingAttackEvent var0) {
      if (protects(var0.getEntity(), var0.getSource())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hurt(LivingHurtEvent var0) {
      if (protects(var0.getEntity(), var0.getSource())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void gun(Pre var0) {
      Entity var1 = var0.getHurtEntity();
      if (var1 != null && !var1.level().isClientSide) {
         if (var1 instanceof Player && (inZone(var1) || var0.getAttacker() instanceof Player var2 && var2 != var1 && inZone(var2))) {
            var0.setCanceled(true);
         }
      }
   }
}
