package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.work.UnitQueue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraftforge.event.server.ServerStoppingEvent;
import org.jetbrains.annotations.Nullable;

public final class StrikeWorld {
   private final List<Timeline> timelines = new ArrayList<>();
   private final List<Timeline> pending = new ArrayList<>();
   private final AreaLoader areas = new AreaLoader();
   private final ImpactCost impactCost = new ImpactCost();
   private final FlightLog flightLog = new FlightLog();
   private final UnitQueue impacts = new UnitQueue();
   private final Map<ChunkPos, Set<UUID>> approach = new HashMap<>();
   private final Map<String, Long> noLaunchSite = new HashMap<>();
   private final NuclearKeys keys = new NuclearKeys();

   public static StrikeWorld get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.STRIKE_WORLD);
   }

   public AreaLoader areas() {
      return this.areas;
   }

   NuclearKeys keys() {
      return this.keys;
   }

   Map<ChunkPos, Set<UUID>> approach() {
      return this.approach;
   }

   public ImpactCost impactCost() {
      return this.impactCost;
   }

   public UnitQueue impacts() {
      return this.impacts;
   }

   public void workImpacts(ServerLevel var1, WorkClock var2) {
      if (!this.impacts.isEmpty()) {
         long var3 = System.nanoTime();
         this.impacts.work(var1, var2);
         this.impactCost.step(System.nanoTime() - var3);
      }
   }

   public void endImpactTick(ServerLevel var1) {
      this.impactCost.endTick(var1, this.impacts);
   }

   boolean noLaunchSite(@Nullable UUID var1, WeaponType var2, ChunkPos var3) {
      Long var4 = this.noLaunchSite.get(noSiteKey(var1, var2));
      return var4 != null && var4 == var3.toLong();
   }

   boolean rememberNoLaunchSite(@Nullable UUID var1, WeaponType var2, ChunkPos var3) {
      return this.noLaunchSite.put(noSiteKey(var1, var2), var3.toLong()) == null;
   }

   void newOrder(@Nullable UUID var1, WeaponType var2) {
      this.noLaunchSite.remove(noSiteKey(var1, var2));
   }

   private static String noSiteKey(@Nullable UUID var0, WeaponType var1) {
      return var0 + " " + var1.getSerializedName();
   }

   public FlightLog flightLog() {
      return this.flightLog;
   }

   public void add(Timeline var1) {
      this.pending.add(var1);
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         if (var2.players().isEmpty() && busy(var2)) {
            var2.resetEmptyTime();
         }

         if (ModAttachments.has(var2, ModAttachments.STRIKE_WORLD)) {
            get(var2).areas.tick(var2);
         }

         SalvoData.get(var2).tick(var2);
         VirtualFlights.get(var2).tick(var2);
         if (ModAttachments.has(var2, ModAttachments.STRIKE_WORLD)) {
            StrikeWorld var3 = get(var2);
            var3.keys.tick(var2, var2.getServer().getPlayerList().getPlayers());
            var3.tick(var2);
            var3.flightLog.flush();
         }
      }
   }

   private static boolean busy(ServerLevel var0) {
      if (SalvoData.get(var0).size() <= 0 && VirtualFlights.get(var0).size() <= 0) {
         if (ModAttachments.has(var0, ModAttachments.STRIKE_WORLD) && !get(var0).idle()) {
            return true;
         } else {
            for (StrikeProjectile var2 : StrikeProjectile.live()) {
               if (var2.level() == var0 && !var2.isRemoved()) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return true;
      }
   }

   public boolean idle() {
      return this.timelines.isEmpty() && this.pending.isEmpty() && this.impacts.isEmpty();
   }

   private void tick(ServerLevel var1) {
      this.timelines.addAll(this.pending);
      this.pending.clear();
      long var2 = System.nanoTime();
      this.timelines.removeIf(var1x -> {
         boolean var2x;
         try {
            var2x = !var1x.tick(var1);
         } catch (RuntimeException var4) {
            Inbound.LOG.error("Strike timeline failed with an exception and was removed", var4);
            var2x = true;
         }

         if (var2x) {
            var1x.end(var1);
         }

         return var2x;
      });
      this.impactCost.step(System.nanoTime() - var2);
   }

   public void dropAll(ServerLevel var1) {
      this.timelines.addAll(this.pending);
      this.pending.clear();
      ArrayList<Timeline> var2 = new ArrayList<>(this.timelines);
      this.timelines.clear();

      for (Timeline var4 : var2) {
         var4.end(var1);
      }

      this.impacts.clear(var1);
   }

   public static List<StrikeProjectile> projectiles(ServerLevel var0) {
      ArrayList<StrikeProjectile> var1 = new ArrayList<>();

      for (StrikeProjectile var3 : StrikeProjectile.live()) {
         if (var3.level() == var0 && !var3.isRemoved()) {
            var1.add(var3);
         }
      }

      var1.addAll(VirtualFlights.get(var0).flights());
      return var1;
   }

   public static int active(MinecraftServer var0, UUID var1) {
      int var2 = 0;

      for (ServerLevel var4 : var0.getAllLevels()) {
         var2 += SalvoData.get(var4).remaining(var1);
         var2 += get(var4).keys().waiting(var1);

         for (StrikeProjectile var6 : projectiles(var4)) {
            if (var1.equals(var6.ownerId())) {
               var2++;
            }
         }
      }

      return var2;
   }

   public static int clearSalvos(ServerLevel var0, boolean var1) {
      return SalvoData.get(var0).cancel(var0, (UUID)null, var0.getServer().getPlayerList().getPlayers(), var1);
   }

   public static void onServerStopping(ServerStoppingEvent var0) {
      NuclearKeys.cancelAll(var0.getServer(), var0.getServer().getPlayerList().getPlayers(), (Component)null, "server stopping");

      for (ServerLevel var2 : var0.getServer().getAllLevels()) {
         if (ModAttachments.has(var2, ModAttachments.STRIKE_WORLD)) {
            get(var2).impacts.finish(var2);
         }

         for (StrikeProjectile var4 : var2.getEntities(EntityTypeTest.forClass(StrikeProjectile.class), var0x -> !var0x.isRemoved())) {
            var4.parkForShutdown(var2);
         }

         releaseAreas(var2);
      }

      StrikeProjectile.forgetLive();
   }

   public static void releaseAreas(ServerLevel var0) {
      if (ModAttachments.has(var0, ModAttachments.STRIKE_WORLD)) {
         get(var0).areas.releaseAll(var0);
      }
   }
}
