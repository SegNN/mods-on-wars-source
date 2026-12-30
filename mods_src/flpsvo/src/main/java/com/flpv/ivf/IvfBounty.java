package com.flpv.ivf;

import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.exam.FLPVExams;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.server.FLPVRental;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

public final class IvfBounty {
   private static final ConcurrentLinkedQueue<IvfBounty.Wreck> PENDING = new ConcurrentLinkedQueue<>();
   private static final ConcurrentHashMap<UUID, Long> SEEN = new ConcurrentHashMap<>();
   private static final long SEEN_MS = 32400000L;
   private static int ticks;
   public static volatile boolean testNoAutoDrain;

   private IvfBounty() {
   }

   public static FLPVTeam teamOf(Entity var0) {
      if (var0 == null) {
         return FLPVTeam.NONE;
      } else {
         FLPVTeam var1 = FLPVServerEvents.VEHICLE_TEAMS.get(var0.getUUID());
         return var1 != null && var1.isPlayable() ? var1 : teamOfModel(IvfFleet.modelId(var0));
      }
   }

   public static FLPVTeam teamOfModel(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         IvfFleetList.Model var1 = IvfFleetList.get(var0);
         if (var1 != null) {
            return FLPVTeam.parse(var1.side());
         } else {
            IvfFleet.Model var2 = IvfFleet.model(var0);
            if (var2 != null && var2.side() != null) {
               String var3 = var2.side().trim().toLowerCase(Locale.ROOT);
               return !var3.equals("blue") && !var3.equals("red") ? FLPVTeam.NONE : FLPVTeam.parse(var3);
            } else {
               return FLPVTeam.NONE;
            }
         }
      } else {
         return FLPVTeam.NONE;
      }
   }

   public static FLPVVehicleClass.Kind kindOfModel(String var0) {
      return FLPVVehicleClass.of("ivf", var0 == null ? "" : var0);
   }

   @SubscribeEvent
   public static void onMount(EntityMountEvent var0) {
      try {
         if (!(var0.isMounting() && !var0.getLevel().isClientSide() && var0.getEntityMounting() instanceof ServerPlayer var1)) {
            return;
         }

         Entity var5 = var0.getEntityBeingMounted();
         if (var5 == null || !IvfFleet.isIvfVehicle(var5)) {
            return;
         }

         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         if (var3.isPlayable() && var5.getPassengers().isEmpty()) {
            FLPVServerEvents.VEHICLE_TEAMS.putIfAbsent(var5.getUUID(), var3);
         }
      } catch (Throwable var4) {
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onMounted(EntityMountEvent var0) {
      try {
         if (!(var0.isMounting() && !var0.getLevel().isClientSide() && var0.getEntityMounting() instanceof ServerPlayer var1)) {
            return;
         }

         Entity var5 = var0.getEntityBeingMounted();
         if (var5 == null || !var5.getPassengers().isEmpty()) {
            return;
         }

         ResourceLocation var3 = ForgeRegistries.ENTITY_TYPES.getKey(var5.getType());
         if (var3 != null && var3.getNamespace().equals("ivf")) {
            FLPVVehicleTeamFire.claim(var5, var1);
         }
      } catch (Throwable var4) {
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent var0) {
      try {
         if (var0.getLevel().isClientSide()) {
            return;
         }

         Entity var1 = var0.getEntity();
         if (var1 == null || !var1.isRemoved() || !FLPVUnitPerks.config().enabled) {
            return;
         }

         if (!IvfFleet.isWreck(var1)) {
            return;
         }

         if (FLPVExams.isExamVehicle(var1)) {
            return;
         }

         if (FLPVRental.isRental(var1)) {
            return;
         }

         noteWreck(var1);
      } catch (Throwable var2) {
      }
   }

   public static void noteWreck(Entity var0) {
      UUID var1 = var0.getUUID();
      long var2 = System.currentTimeMillis();
      if (SEEN.putIfAbsent(var1, var2) == null) {
         UUID var4 = IvfFleet.lastAttacker(var0);
         FLPVTeam var5 = teamOf(var0);
         FLPVServerEvents.VEHICLE_TEAMS.remove(var1);
         if (var4 != null) {
            PENDING.add(new IvfBounty.Wreck(var1, IvfFleet.modelId(var0), var4, var5, var2));
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !testNoAutoDrain && ++ticks % 20 == 0) {
         try {
            processPending(var0.getServer());
         } catch (Throwable var2) {
            LogManager.getLogger("flpv").warn("IVF bounty failed", var2);
         }
      }
   }

   public static int processPending(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();
      SEEN.values().removeIf(var2 -> var1 - var2 > 32400000L);
      ArrayList<IvfBounty.Wreck> var3 = new ArrayList<>();

      IvfBounty.Wreck var4;
      while ((var4 = PENDING.poll()) != null) {
         var3.add(var4);
      }

      int var8 = 0;

      for (IvfBounty.Wreck var6 : var3) {
         ServerPlayer var7 = var0 == null ? null : var0.getPlayerList().getPlayer(var6.attacker());
         if (var7 != null) {
            FLPVUnitPerks.onVehicleDestroyed(var7, var6.side(), kindOfModel(var6.model()), var6.vehicle());
            var8++;
         }
      }

      return var8;
   }

   public static void resetForTests() {
      PENDING.clear();
      SEEN.clear();
      ticks = 0;
      testNoAutoDrain = false;
   }

   private record Wreck(UUID vehicle, String model, UUID attacker, FLPVTeam side, long atMs) {
   }
}
