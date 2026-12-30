package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.server.RespawnView;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVDroneViewFix {
   private static final String[] TAGS = new String[]{"fullfud_shahed_remote", "fullfud_fpv_remote"};
   private static final int[] STEPS = new int[]{1, 10, 40, 100};
   private static final int MAX_RADIUS = 10;
   private static final Set<UUID> FLYING = new HashSet<>();
   private static final Map<UUID, int[]> PENDING = new HashMap<>();
   private static final Map<UUID, ArrayDeque<long[]>> OUTBOX = new HashMap<>();
   private static final int PER_TICK = 40;
   private static final Map<UUID, FLPVDroneViewFix.Flight> FLIGHTS = new HashMap<>();

   private FLPVDroneViewFix() {
   }

   private static boolean flying(ServerPlayer var0) {
      for (String var4 : TAGS) {
         if (var0.getPersistentData().contains(var4, 10)) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         RespawnView.tick(var1);
         UUID var5 = var1.getUUID();
         if (flying(var1)) {
            FLYING.add(var5);
            follow(var1);
            PENDING.remove(var5);
            OUTBOX.remove(var5);
         } else {
            drain(var1);
            FLPVDroneViewFix.Flight var3 = FLIGHTS.remove(var5);
            if (var3 != null) {
               var3.tell(var1);
            }

            if (FLYING.remove(var5)) {
               PENDING.put(var5, new int[]{0, var1.tickCount + STEPS[0]});
            }

            int[] var4 = PENDING.get(var5);
            if (var4 != null && var1.tickCount >= var4[1]) {
               refresh(var1);
               if (++var4[0] >= STEPS.length) {
                  PENDING.remove(var5);
               } else {
                  var4[1] = var1.tickCount + STEPS[var4[0]] - STEPS[var4[0] - 1];
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      FLYING.remove(var1);
      PENDING.remove(var1);
      OUTBOX.remove(var1);
      FLIGHTS.remove(var1);
      RespawnView.forget(var1);
   }

   private static void follow(ServerPlayer var0) {
      Entity var1 = var0.getCamera();
      if (var1 != var0 && var1.level() == var0.level()) {
         FLPVDroneViewFix.Flight var2 = FLIGHTS.computeIfAbsent(var0.getUUID(), var0x -> new FLPVDroneViewFix.Flight());
         var2.look(var1);
         long var3 = var1.chunkPosition().toLong();
         if (var3 != var2.chunk || var0.tickCount % 5 == 0) {
            var2.chunk = var3;
            var0.serverLevel().getChunkSource().move(var0);
         }
      }
   }

   public static boolean follows(ServerPlayer var0) {
      return var0.getCamera() != var0 && FLIGHTS.containsKey(var0.getUUID());
   }

   private static void drain(ServerPlayer var0) {
      ArrayDeque var1 = OUTBOX.get(var0.getUUID());
      if (var1 != null) {
         try {
            ServerLevel var2 = var0.serverLevel();

            for (int var3 = 0; var3 < 40 && !var1.isEmpty(); var3++) {
               long[] var4 = (long[])var1.poll();
               LevelChunk var5 = var2.getChunkSource().getChunkNow((int)var4[0], (int)var4[1]);
               if (var5 != null) {
                  var0.connection.send(new ClientboundLevelChunkWithLightPacket(var5, var2.getLightEngine(), null, null));
               }
            }
         } catch (Throwable var6) {
            var1.clear();
            FLPV.LOGGER.debug("drone view send failed", var6);
         }

         if (var1.isEmpty()) {
            OUTBOX.remove(var0.getUUID());
         }
      }
   }

   private static void refresh(ServerPlayer var0) {
      try {
         ServerLevel var1 = var0.serverLevel();
         var1.getChunkSource().move(var0);
         ChunkPos var2 = var0.chunkPosition();
         var0.connection.send(new ClientboundSetChunkCacheCenterPacket(var2.x, var2.z));
         int var3 = Math.min(10, var0.server.getPlayerList().getViewDistance());
         ArrayDeque var4 = new ArrayDeque();

         for (int var5 = 0; var5 <= var3; var5++) {
            for (int var6 = -var5; var6 <= var5; var6++) {
               for (int var7 = -var5; var7 <= var5; var7++) {
                  if (Math.max(Math.abs(var6), Math.abs(var7)) == var5) {
                     var4.add(new long[]{var2.x + var6, var2.z + var7});
                  }
               }
            }
         }

         OUTBOX.put(var0.getUUID(), var4);
      } catch (Throwable var8) {
         FLPV.LOGGER.debug("drone view refresh failed", var8);
      }
   }

   private static final class Flight {
      Entity drone;
      long chunk = Long.MIN_VALUE;
      int age;
      int ticks;
      int stood;
      int longest;
      int stops;

      void look(Entity var1) {
         this.ticks++;
         if (var1 != this.drone) {
            this.drone = var1;
            this.age = var1.tickCount - 1;
         }

         if (var1.tickCount == this.age) {
            if (++this.stood == 2) {
               this.stops++;
            }

            this.longest = Math.max(this.longest, this.stood);
         } else {
            this.stood = 0;
         }

         this.age = var1.tickCount;
      }

      void tell(ServerPlayer var1) {
         if (this.drone != null) {
            FLPV.LOGGER
               .info(
                  "[drone] {} flew {} for {} ticks, {} blocks away at the end; it stood without its chunk {} times, the longest {} ticks; end: {}, a tick takes {} ms",
                  new Object[]{
                     var1.getScoreboardName(),
                     EntityType.getKey(this.drone.getType()),
                     this.ticks,
                     (int)Math.sqrt(var1.distanceToSqr(this.drone)),
                     this.stops,
                     this.longest,
                     this.drone.isRemoved() ? this.drone.getRemovalReason() : "landed or let go",
                     (int)var1.server.getAverageTickTime()
                  }
               );
         }
      }
   }
}
