package com.flpv.convoy.bot;

import com.flpv.convoy.ConvoySide;
import com.flpv.entity.FLPVEntities;
import com.flpv.ivf.IvfFleet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class ConvoyBots {
   private static final int FALLBACK_SEATS = 8;
   private static volatile Predicate<UUID> alive;

   private ConvoyBots() {
   }

   public static List<UUID> spawnAndSeat(ServerLevel var0, Entity var1, ConvoySide var2, int var3, UUID var4, float var5) {
      ArrayList var6 = new ArrayList();
      if (var0 != null && var1 != null && var2 != null && var3 > 0 && !var1.isRemoved()) {
         int var7 = seatCount(var1);
         int var8 = 0;
         List var9 = roles(var1);
         ArrayList var10 = new ArrayList();
         var10.add(0);

         for (int var11 = 1; var11 < var7; var11++) {
            if (var9 != null && var11 < var9.size() && "GUNNER".equals(var9.get(var11))) {
               var10.add(var11);
            }
         }

         for (int var14 = 1; var14 < var7; var14++) {
            if (!var10.contains(var14)) {
               var10.add(var14);
            }
         }

         for (int var12 : (List<Integer>)var10) {
            if (var8 >= var3) {
               break;
            }

            ConvoyBotEntity var13 = (ConvoyBotEntity)((EntityType)FLPVEntities.CONVOY_BOT.get()).create(var0);
            if (var13 == null) {
               break;
            }

            var13.moveTo(var1.getX(), var1.getY() + 0.3, var1.getZ(), var1.getYRot(), 0.0F);
            var13.init(var2, var4, var5, var12 == 0);
            var0.addFreshEntity(var13);
            if (!IvfFleet.seatBot(var1, var13, var12)) {
               var13.discard();
               if (var12 == 0) {
                  break;
               }
            } else {
               var13.home(var1.getUUID(), var12);
               var13.setGunner(var12 > 0 && var9 != null && var12 < var9.size() && "GUNNER".equals(var9.get(var12)) && IvfFleet.canFireBot());
               var6.add(var13.getUUID());
               var8++;
            }
         }

         return var6;
      } else {
         return var6;
      }
   }

   private static List<String> roles(Entity var0) {
      String var1 = IvfFleet.modelId(var0);
      return var1 != null && !var1.isEmpty() ? IvfFleet.seatRoles(var1) : null;
   }

   private static int seatCount(Entity var0) {
      String var1 = IvfFleet.modelId(var0);
      IvfFleet.Model var2 = var1 == null ? null : IvfFleet.model(var1);
      return var2 != null && var2.seats() > 0 ? var2.seats() : 8;
   }

   public static boolean isConvoyBot(Entity var0) {
      return var0 instanceof ConvoyBotEntity var1 && !var1.isRaider();
   }

   public static ConvoySide sideOf(Entity var0) {
      return var0 instanceof ConvoyBotEntity var1 && !var1.isRaider() ? var1.side() : null;
   }

   public static void discardAll(ServerLevel var0, UUID var1) {
      if (var0 != null && var1 != null) {
         ArrayList<ConvoyBotEntity> var2 = new ArrayList<>();

         for (Entity var4 : var0.getAllEntities()) {
            if (var4 instanceof ConvoyBotEntity var5 && var1.equals(var5.convoyId())) {
               var2.add(var5);
            }
         }

         for (ConvoyBotEntity var7 : var2) {
            var7.discard();
         }
      }
   }

   public static int killInside(ServerLevel var0, Collection<UUID> var1, UUID var2) {
      if (var0 != null && var1 != null && var2 != null) {
         int var3 = 0;

         for (UUID var5 : var1) {
            if (var0.getEntity(var5) instanceof ConvoyBotEntity var6 && var6.isAlive() && !var6.isOut() && var2.equals(var6.vehicleId())) {
               var6.hurt(var0.damageSources().explosion(null, null), Float.MAX_VALUE);
               if (var6.isAlive()) {
                  var6.kill();
               }

               if (var6.isAlive()) {
                  var6.die(var0.damageSources().generic());
               }

               var3++;
            }
         }

         return var3;
      } else {
         return 0;
      }
   }

   public static void setAlivePredicate(Predicate<UUID> var0) {
      alive = var0;
   }

   static boolean isOrphan(UUID var0) {
      Predicate var1 = alive;
      return var1 != null && !var1.test(var0);
   }

   static float headingOf(Entity var0) {
      return IvfFleet.headingYawFast(var0);
   }
}
