package com.flpv.convoy.bot;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import it.unimi.dsi.fastutil.Pair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

public final class BotSense {
   public static final double SHOT = 70.0;
   public static final double QUIET = 14.0;
   public static final double CALL = 32.0;
   public static final double BLAST_NEAR = 15.0;
   public static final double BLAST_FAR = 60.0;
   private static final int SHOT_EVERY = 10;
   private static final List<ConvoyBotEntity> LIVE = new ArrayList<>();
   private static final Map<Integer, Long> SHOTS = new HashMap<>();
   private static long coverTick = -1L;

   private BotSense() {
   }

   static void add(ConvoyBotEntity var0) {
      if (!LIVE.contains(var0)) {
         LIVE.add(var0);
      }
   }

   static void remove(ConvoyBotEntity var0) {
      LIVE.remove(var0);
   }

   public static int count() {
      return LIVE.size();
   }

   static boolean turn(Level var0) {
      long var1 = var0.getGameTime();
      if (coverTick == var1) {
         return false;
      } else {
         coverTick = var1;
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onShotHeard(GunShootEvent var0) {
      if (!LIVE.isEmpty() && var0.getLogicalSide() == LogicalSide.SERVER && !var0.isCanceled()) {
         LivingEntity var1 = var0.getShooter();
         if (var1 != null && !var1.level().isClientSide) {
            long var2 = var1.level().getGameTime();
            Long var4 = SHOTS.get(var1.getId());
            if (var4 == null || var2 - var4 < 0L || var2 - var4 >= 10L) {
               if (SHOTS.size() > 256) {
                  SHOTS.clear();
               }

               SHOTS.put(var1.getId(), var2);
               ConvoyBotEntity var5 = var1 instanceof ConvoyBotEntity var6 ? var6 : null;
               double var10 = var5 == null && silenced(var1) ? 14.0 : 70.0;

               for (int var8 = 0; var8 < LIVE.size(); var8++) {
                  ConvoyBotEntity var9 = LIVE.get(var8);
                  if (var9 != var1 && var9.level() == var1.level() && !(var9.distanceToSqr(var1) > var10 * var10) && var9.minds()) {
                     if (var5 == null) {
                        var9.hears(var1, var1.getX(), var1.getY(), var1.getZ());
                     } else if (var9.isMate(var5) && var5.getTarget() != null) {
                        var9.hears(var5.getTarget(), var5.getTarget().getX(), var5.getTarget().getY(), var5.getTarget().getZ());
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean silenced(LivingEntity var0) {
      try {
         AttachmentCacheProperty var1 = IGunOperator.fromLivingEntity(var0).getCacheProperty();
         Pair var2 = var1 == null ? null : (Pair)var1.getCache(SilenceModifier.ID);
         return var2 != null && Boolean.TRUE.equals(var2.right());
      } catch (LinkageError | RuntimeException var3) {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBlastHeard(Detonate var0) {
      if (!LIVE.isEmpty() && !var0.getLevel().isClientSide) {
         Vec3 var1 = var0.getExplosion().getPosition();

         for (int var2 = 0; var2 < LIVE.size(); var2++) {
            ConvoyBotEntity var3 = LIVE.get(var2);
            if (var3.level() == var0.getLevel() && var3.minds()) {
               double var4 = var3.distanceToSqr(var1);
               if (var4 <= 225.0) {
                  var3.startled(var1);
               } else if (var4 <= 3600.0 && var3.getTarget() == null) {
                  var3.getLookControl().setLookAt(var1.x, var1.y + 1.0, var1.z);
               }
            }
         }
      }
   }

   static void hit(ConvoyBotEntity var0, LivingEntity var1) {
      boolean var2 = var0.distanceToSqr(var1) < 19600.0;
      Vec3 var3 = var2 ? var1.position() : var0.position().add(var0.getLookAngle().scale(6.0));
      var0.danger(var3);
      if (var2) {
         LivingEntity var4 = var0.getTarget();
         if (var4 == null || !var4.isAlive() || var4 != var1 && (!var0.hasFireLine(var4) || var0.distanceToSqr(var1) < 0.5 * var0.distanceToSqr(var4))) {
            var0.setTarget(var1);
         }

         for (int var5 = 0; var5 < LIVE.size(); var5++) {
            ConvoyBotEntity var6 = LIVE.get(var5);
            if (var6 != var0 && var0.isMate(var6) && !(var6.distanceToSqr(var0) > 1024.0) && var6.minds()) {
               var6.hears(var1, var3.x, var3.y, var3.z);
            }
         }
      }
   }

   static void fell(ConvoyBotEntity var0, Entity var1) {
      Vec3 var2 = var1 instanceof ServerPlayer && var0.distanceToSqr(var1) < 19600.0 ? var1.position() : var0.position();

      for (int var3 = 0; var3 < LIVE.size(); var3++) {
         ConvoyBotEntity var4 = LIVE.get(var3);
         if (var4 != var0 && var0.isMate(var4) && !(var4.distanceToSqr(var0) > 1024.0) && var4.minds()) {
            if (var1 instanceof LivingEntity var5) {
               var4.hears(var5, var2.x, var2.y, var2.z);
            } else {
               var4.suspect(var2.x, var2.y, var2.z);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerGone(ServerStoppedEvent var0) {
      LIVE.clear();
      SHOTS.clear();
   }
}
