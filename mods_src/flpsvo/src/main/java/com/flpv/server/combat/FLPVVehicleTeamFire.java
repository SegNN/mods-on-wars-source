package com.flpv.server.combat;

import com.flpv.convoy.ConvoyProtection;
import com.flpv.convoy.ConvoyRuntime;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVShadedWar;
import com.flpv.server.FLPVExplosions;
import com.flpv.server.FLPVLoginShield;
import com.flpv.server.FLPVServerEvents;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVVehicleTeamFire {
   private static final ThreadLocal<FLPVVehicleTeamFire.Blast> BLAST = new ThreadLocal<>();
   private static final ThreadLocal<UUID> PACKET_SENDER = new ThreadLocal<>();
   private static Field shrapnelOwner;
   private static boolean shrapnelOwnerResolved;
   private static final String TAG_FACTION = "flpv_faction";

   private FLPVVehicleTeamFire() {
   }

   private static long tickNow() {
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      return var0 == null ? 0L : var0.getTickCount();
   }

   public static void enterBlast(UUID var0) {
      if (var0 == null) {
         BLAST.remove();
      } else {
         BLAST.set(new FLPVVehicleTeamFire.Blast(var0, tickNow()));
      }
   }

   public static void exitBlast() {
      BLAST.remove();
   }

   public static UUID blastShooter() {
      FLPVVehicleTeamFire.Blast var0 = BLAST.get();
      if (var0 == null) {
         return null;
      } else if (var0.tick() != tickNow()) {
         BLAST.remove();
         return null;
      } else {
         return var0.shooter();
      }
   }

   public static void asBlastOf(UUID var0, Runnable var1) {
      FLPVVehicleTeamFire.Blast var2 = BLAST.get();
      enterBlast(var0);

      try {
         var1.run();
      } finally {
         if (var2 == null) {
            BLAST.remove();
         } else {
            BLAST.set(var2);
         }
      }
   }

   public static void notePacketSender(ServerPlayer var0) {
      if (var0 == null) {
         PACKET_SENDER.remove();
      } else {
         PACKET_SENDER.set(var0.getUUID());
      }
   }

   public static UUID packetSender() {
      return PACKET_SENDER.get();
   }

   public static UUID attackerId(DamageSource var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            FLPVServerEvents.AttackerInfo var1 = FLPVServerEvents.resolveAttackerInfo(var0);
            if (var1 != null && var1.uuid() != null) {
               return var1.uuid();
            }
         } catch (Throwable var2) {
         }

         UUID var3 = operatorOf(var0.getEntity());
         if (var3 == null) {
            var3 = operatorOf(var0.getDirectEntity());
         }

         if (var3 == null) {
            var3 = blastShooter();
         }

         return var3;
      }
   }

   public static UUID operatorOf(Entity var0) {
      return operatorOf(var0, 0);
   }

   private static UUID operatorOf(Entity var0, int var1) {
      if (var0 == null || var1 > 3) {
         return null;
      } else if (var0 instanceof Player var6) {
         return var6.getUUID();
      } else {
         try {
            if (FLPVShadedWar.kindOf(var0) != null) {
               return FLPVShadedWar.operatorOf(var0);
            }
         } catch (Throwable var5) {
         }

         if (var0 instanceof Projectile var2) {
            Entity var3 = var2.getOwner();
            if (var3 != null && var3 != var0) {
               UUID var4 = operatorOf(var3, var1 + 1);
               if (var4 != null) {
                  return var4;
               }
            }

            if ("ExplosionShrapnelEntity".equals(var0.getClass().getSimpleName())) {
               return shrapnelOwner(var0);
            }
         }

         return null;
      }
   }

   private static UUID shrapnelOwner(Entity var0) {
      try {
         if (!shrapnelOwnerResolved) {
            shrapnelOwnerResolved = true;
            Field var1 = var0.getClass().getDeclaredField("damageOwner");
            var1.setAccessible(true);
            shrapnelOwner = var1;
         }

         return shrapnelOwner != null && shrapnelOwner.get(var0) instanceof UUID var4 ? var4 : null;
      } catch (Throwable var3) {
         return null;
      }
   }

   public static List<ServerPlayer> passengersOf(Entity var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         for (Entity var3 : var0.getIndirectPassengers()) {
            if (var3 instanceof ServerPlayer var4 && !var1.contains(var4)) {
               var1.add(var4);
            }
         }

         return var1;
      }
   }

   public static boolean refusesCrew(Collection<ServerPlayer> var0, UUID var1) {
      if (FLPVLoginShield.active(var1)) {
         return true;
      } else if (var1 != null && var0 != null && !var0.isEmpty()) {
         String var2 = FLPVFriendlyFire.factionOf(var1);
         boolean var3 = false;

         for (ServerPlayer var5 : var0) {
            String var6 = FLPVFriendlyFire.factionOf(var5.getUUID());
            if (!var6.isEmpty()) {
               if (!own(var6, var2)) {
                  return false;
               }

               if (!var1.equals(var5.getUUID())) {
                  var3 = true;
               }
            }
         }

         return var3;
      } else {
         return false;
      }
   }

   private static boolean own(String var0, String var1) {
      return var0.equals(var1) || FLPVFriendlyFire.truce(var0, var1);
   }

   public static void claim(Entity var0, ServerPlayer var1) {
      String var2 = var1 == null ? "" : FLPVFriendlyFire.factionOf(var1.getUUID());
      if (var0 != null && !var2.isEmpty() && !var2.equals(var0.getPersistentData().getString("flpv_faction"))) {
         var0.getPersistentData().putString("flpv_faction", var2);
      }
   }

   public static String factionOfEmpty(Entity var0) {
      String var1 = var0.getPersistentData().getString("flpv_faction");
      return var1.isEmpty() ? sideName(var0.getUUID()) : var1;
   }

   private static String sideName(UUID var0) {
      FLPVTeam var1 = FLPVServerEvents.VEHICLE_TEAMS.get(var0);
      return var1 != null && var1.isPlayable() ? var1.name() : "";
   }

   public static boolean refusesEmpty(String var0, UUID var1) {
      if (FLPVLoginShield.active(var1)) {
         return true;
      } else if (var1 != null && var0 != null && !var0.isEmpty() && own(var0, FLPVFriendlyFire.factionOf(var1))) {
         ServerPlayer var2 = online(var1);
         return var2 == null || !var2.hasPermissions(2);
      } else {
         return false;
      }
   }

   public static boolean refusesEmpty(UUID var0, UUID var1) {
      return refusesEmpty(sideName(var0), var1);
   }

   private static ServerPlayer online(UUID var0) {
      MinecraftServer var1 = var0 == null ? null : ServerLifecycleHooks.getCurrentServer();
      return var1 == null ? null : var1.getPlayerList().getPlayer(var0);
   }

   public static boolean refusesEntityVehicle(Entity var0, DamageSource var1) {
      if (FLPVExplosions.refuses(var1)) {
         return true;
      } else {
         try {
            if (var0 == null || var1 == null || var0.level().isClientSide) {
               return false;
            } else if (FLPVBlastZones.refusesVehicleBlast(var0, var1)) {
               return true;
            } else if (ConvoyProtection.refusesVehicle(var0, var1)) {
               return true;
            } else if (!var1.is(DamageTypes.PLAYER_ATTACK) && !var1.is(DamageTypes.MOB_ATTACK)) {
               List var2 = passengersOf(var0);
               UUID var3 = attackerId(var1);
               boolean var4 = var2.isEmpty() && ConvoyRuntime.sideOfVehicle(var0) != null;
               boolean var5 = !var2.isEmpty() ? refusesCrew(var2, var3) : (var4 ? FLPVLoginShield.active(var3) : refusesEmpty(factionOfEmpty(var0), var3));
               if (var5) {
                  ServerPlayer var6 = online(var3);
                  if (var6 != null && var6.getRootVehicle() != var0 && !FLPVLoginShield.active(var3)) {
                     FLPVFriendlyFire.tellRefused(var6, "Это техника союзников: урон по ней не проходит");
                  }
               }

               return var5;
            } else {
               return false;
            }
         } catch (Throwable var7) {
            return false;
         }
      }
   }

   private record Blast(UUID shooter, long tick) {
   }
}
