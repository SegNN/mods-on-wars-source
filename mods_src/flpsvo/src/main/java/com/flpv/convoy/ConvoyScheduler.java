package com.flpv.convoy;

import com.flpv.FLPV;
import com.flpv.convoy.bot.ConvoyGunnery;
import com.flpv.ivf.IvfFleet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ConvoyScheduler {
   public static final String TAG = "flpv_convoy";
   private static final long STARTUP_DELAY_TICKS = 1200L;
   private static final long RETRY_MS = 20000L;
   private static final long FAIL_RETRY_MS = 60000L;
   private static final long FORCED_MS = 300000L;
   private static final ConvoySide[] SIDES = ConvoySide.values();
   private static final Random CRATE_RANDOM = new Random();
   private static final Map<String, Long> RETRY_AT = new HashMap<>();
   private static final Map<String, Integer> FAILS = new HashMap<>();
   private static final int MAX_FAILS = 5;
   static boolean requireTicking = true;
   static volatile Predicate<double[]> chunkVeto;
   static int spawnPerStep = 1;
   static int spawnEvery = 2;
   private static final double MAX_RADIUS = 512.0;
   static long minRealTicks = 1200L;
   private static final Map<String, Long> FORCED = new HashMap<>();
   private static final int ZONE_EVERY = 5;
   private static final double MATERIALIZE_AHEAD = 16.0;
   private static final double HANDOVER_AHEAD = 6.0;
   private static final String NOT_READY = "not-ready";
   private static final long MID_JOB_RETRY_TICKS = 100L;
   private static boolean zoneHintLogged;
   private static double passSeconds = 1.0;
   private static final double MAX_PASS_SECONDS = 30.0;
   private static long lastPassMs;
   private static final int WATCH_TICKS = 60;
   private static final TicketType<ChunkPos> WATCH = TicketType.create("flpv_convoy", Comparator.comparingLong(ChunkPos::toLong), 60);
   private static final int WATCH_DISTANCE = 3;
   private static final double WATCH_AHEAD = 32.0;

   private ConvoyScheduler() {
   }

   private static String key(ConvoySide var0, String var1) {
      return var0.id() + ":" + var1.toLowerCase(Locale.ROOT);
   }

   @SubscribeEvent
   public static void onStarting(ServerStartingEvent var0) {
      ConvoyRuntime.clear();
      ConvoyMarks.clear();
      RETRY_AT.clear();
      FAILS.clear();
      FORCED.clear();
      zoneHintLogged = false;
      passSeconds = 1.0;
      lastPassMs = 0L;
      FLPVConvoys.load();
      ConvoyLinks.watchOrphans();
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      MinecraftServer var1 = var0.getServer();

      for (ConvoyRuntime.Active var5 : ConvoyRuntime.snapshot()) {
         cleanup(var1, var5, "server stops");
      }

      ConvoyRuntime.clear();
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && !(var1 instanceof GameTestServer)) {
            try {
               long var2 = System.currentTimeMillis();
               if (var1.getTickCount() % 20 == 0) {
                  passSeconds = lastPassMs == 0L ? 1.0 : Math.max(0.0, Math.min(30.0, (var2 - lastPassMs) / 1000.0));
                  lastPassMs = var2;
               }

               tick(var1, var2);
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("Convoys: the tick failed: {}", var4.toString());
            }
         }
      }
   }

   static void tick(MinecraftServer var0, long var1) {
      int var3 = var0.getTickCount();
      ConvoyRuntime.Active[] var4 = ConvoyRuntime.snapshot();

      for (ConvoyRuntime.Active var8 : var4) {
         if (!var8.dead) {
            if (var8.virt != null && var8.virt.job != null) {
               stepJobSafe(var0, var8);
            } else if (var8.drive != null) {
               try {
                  if (var3 % 5 == 0 && !var8.virtual && var8.near && watching()) {
                     watchReal(var0.getLevel(var8.dim), var8);
                  }

                  if (var3 % 5 == 0 && !var8.virtual && zoneHandOver(var0, var8)) {
                     continue;
                  }
               } catch (Throwable var10) {
                  if (var8.errors++ % 30 == 0) {
                     FLPV.LOGGER
                        .warn(
                           "Convoys: the look at the head of {} {} failed ({} so far): {}",
                           new Object[]{var8.side.id(), var8.shortId(), var8.errors, var10.toString()}
                        );
                  }
               }

               if (var8.guarding ? var8.near : !var8.stalled && (var8.near || var8.drive.halted())) {
                  step(var0, var8);
               }
            }
         }
      }

      if (var3 % 20 == 0) {
         pass(var0, var1);
      }
   }

   private static void step(MinecraftServer var0, ConvoyRuntime.Active var1) {
      try {
         ConvoyLinks.Step var2 = var1.drive.tick();
         if (var2 == ConvoyLinks.Step.FINISHED) {
            cleanup(var0, var1, "reached the end of the route");
         } else if (var2 == ConvoyLinks.Step.BROKEN) {
            stall(var0, var1);
         } else if (!var1.guarding && var1.drive.blockedTicks() > 0 && var1.drive.blockedTicks() >= FLPVConvoys.config().blockedLeaveMinutes * 1200L) {
            leave(var0, var1);
         }
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("Convoys: the column {} failed and stops: {}", var1.shortId(), var3.toString());
         stall(var0, var1);
      }
   }

   static void leave(MinecraftServer var0, ConvoyRuntime.Active var1) {
      if (!var1.dead) {
         boolean var2 = var1.crateGoods != null && (!var1.crateOut || ConvoyCrates.crateLies(var1));
         if (var2) {
            var0.getPlayerList().broadcastSystemMessage(Component.literal("§6[Конвой] §fКонвой " + var1.side.title() + " поехал другим путём."), false);
         }

         cleanup(var0, var1, "stood at an obstacle for " + FLPVConvoys.config().blockedLeaveMinutes + " min: went another way");
      }
   }

   private static void stall(MinecraftServer var0, ConvoyRuntime.Active var1) {
      if (!var1.stalled) {
         var1.stalled = true;
         var1.stalledTick = var0.getTickCount();
         FLPV.LOGGER.info("Convoys: {} {} stands (the column is broken)", var1.side.id(), var1.shortId());
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      Entity var1 = var0.getEntity();
      if (!var1.level().isClientSide && !ConvoyRuntime.spawning()) {
         boolean var2 = !var1.getTags().isEmpty() && var1.getTags().contains("flpv_convoy");
         if (var2 || ConvoyLinks.isBot(var1)) {
            if (ConvoyRuntime.knows(var1.getUUID())) {
               if (var2) {
                  ConvoyRuntime.rebindVehicle(var1);
               }
            } else {
               MinecraftServer var3 = var1.level().getServer();
               if (var3 != null) {
                  var3.tell(new TickTask(var3.getTickCount(), () -> {
                     if (!var1.isRemoved() && !ConvoyRuntime.knows(var1.getUUID())) {
                        if (IvfFleet.isIvfVehicle(var1)) {
                           IvfFleet.remove(var1);
                        } else {
                           var1.discard();
                        }
                     }
                  }));
               }
            }
         }
      }
   }

   static void pass(MinecraftServer var0, long var1) {
      for (ConvoyRuntime.Active var6 : ConvoyRuntime.snapshot()) {
         if (!var6.dead) {
            try {
               maintain(var0, var6);
            } catch (Throwable var9) {
               if (var6.errors++ % 30 == 0) {
                  FLPV.LOGGER
                     .warn("Convoys: the pass over {} {} failed ({} so far): {}", new Object[]{var6.side.id(), var6.shortId(), var6.errors, var9.toString()});
               }
            }
         }
      }

      try {
         ConvoyMarks.send(var0);
      } catch (Throwable var8) {
         FLPV.LOGGER.warn("Convoys: the map marks failed: {}", var8.toString());
      }

      if (var0.getTickCount() >= 1200L) {
         schedule(var0, var1);
      }
   }

   private static void maintain(MinecraftServer var0, ConvoyRuntime.Active var1) {
      ServerLevel var2 = var0.getLevel(var1.dim);
      if (var2 == null) {
         cleanup(var0, var1, "the dimension is gone");
      } else {
         FLPVConvoys.Config var3 = FLPVConvoys.config();
         long var4 = var0.getTickCount();
         if (!var1.guarding && var4 - var1.bornTick > var3.ttlMinutes * 1200L) {
            cleanup(var0, var1, "time to live is over");
         } else if (var1.virtual) {
            maintainVirtual(var0, var2, var1, var3, var4);
         } else {
            var1.refresh(var2);
            killDestroyed(var2, var1);
            checkCrippled(var0, var2, var1);

            try {
               ConvoyCrates.tick(var0, var2, var1);
            } catch (Throwable var12) {
               FLPV.LOGGER.warn("Convoys: the crate of {} failed: {}", var1.shortId(), var12.toString());
            }

            int var6 = 0;
            int var7 = 0;

            for (Entity var9 : var1.vehicles) {
               if (!isGone(var9)) {
                  var6++;
                  if (var9.isRemoved()) {
                     var7++;
                  }
               }
            }

            int var13 = 0;

            for (UUID var10 : var1.botIds) {
               Entity var11 = var2.getEntity(var10);
               if (var11 != null && var11.isAlive()) {
                  var13++;
               }
            }

            var1.vehiclesAlive = var6;
            var1.botsAlive = var13;
            if (var6 == 0 && var13 == 0) {
               cleanup(var0, var1, "destroyed", true);
            } else {
               if (!var1.stalled && !var1.guarding && (var6 == 0 || isGone(var1.vehicles.get(0)))) {
                  stall(var0, var1);
               }

               boolean var15 = var6 > 0 && var7 == var6;
               if (var13 == 0 && !var15) {
                  if (++var1.deadBotSeconds >= 60) {
                     cleanup(var0, var1, "all bots are dead", true);
                     return;
                  }
               } else {
                  var1.deadBotSeconds = 0;
               }

               if (var1.guarding) {
                  switch (ConvoyCrates.guardOver(var0, var1)) {
                     case TAKEN:
                        cleanup(var0, var1, "the crate is taken, burnt or delivered", true);
                        return;
                     case TIME_OVER:
                        leave(var0, var1, "waited " + (var1.waiting ? var3.waitMinutes : 70) + " min for the players");
                        return;
                     default:
                        double var17 = dematerializeRadius(var0, var3);
                        var1.near = playerNear(var2, var1, var17 * var17);
                  }
               } else if (var1.stalled && var4 - var1.stalledTick > var3.stalledMinutes * 1200L) {
                  cleanup(var0, var1, "a broken column stood long enough", true);
               } else if (!zoneHandOver(var0, var1)) {
                  double var16 = dematerializeRadius(var0, var3);
                  var1.near = playerNear(var2, var1, var16 * var16);
                  joinStraggler(var0, var2, var1, var4);
                  if (var1.near) {
                     var1.idleSeconds = 0;
                  } else if ((var1.idleSeconds = var1.idleSeconds + Math.max(1, (int)Math.round(passSeconds))) >= var3.dematerializeSeconds
                     && canDematerialize(var1, var4)) {
                     dematerialize(var0, var2, var1);
                  }
               }
            }
         }
      }
   }

   private static void maintainVirtual(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2, FLPVConvoys.Config var3, long var4) {
      ConvoyVirtual.State var6 = var2.virt;
      if (var6.job == null) {
         var6.headS = var6.headS + var3.virtualSpeed * passSeconds;
         var2.vehiclesAlive = var6.slots.size();
         var2.botsAlive = var2.botTotal();
         if (var6.headS + 1.5 >= var6.total) {
            cleanup(var0, var2, "reached the end of the route (virtual)");
         } else {
            boolean var7 = playerNearColumn(var0, var1, var6, var3);
            if (var7 && watching()) {
               watchVirtual(var1, var6);
            }

            if (var4 >= var6.retryTick) {
               if (var7) {
                  ConvoyScheduler.Outcome var8 = materialize(var0, var1, var2);
                  if (var8.result == ConvoyScheduler.Result.WAIT && "not-ready".equals(var8.note)) {
                     var6.retryTick = var4 + Math.max(0, var3.materializeRetrySeconds) * 20L;
                  } else {
                     if (var8.result == ConvoyScheduler.Result.WAIT || var8.result == ConvoyScheduler.Result.FAIL) {
                        jobFailed(var0, var2, var8);
                     }
                  }
               }
            }
         }
      }
   }

   private static void killDestroyed(ServerLevel var0, ConvoyRuntime.Active var1) {
      for (int var2 = 0; var2 < var1.vehicles.size(); var2++) {
         Entity var3 = var1.vehicles.get(var2);
         if (!var1.destroyedHandled.contains(var1.vehicleIds.get(var2))) {
            boolean var4 = !var3.isRemoved()
               ? IvfFleet.isWreck(var3) || IvfFleet.isDestroyed(var3)
               : var3.getRemovalReason() != null && var3.getRemovalReason().shouldDestroy() || IvfFleet.isWreck(var3);
            if (var4) {
               var1.destroyedHandled.add(var1.vehicleIds.get(var2));
               int var5 = ConvoyLinks.killBotsIn(var0, var1.botIds, var1.vehicleIds.get(var2));
               ConvoyGunnery.forget(var1.vehicleIds.get(var2));
               FLPV.LOGGER.info("Convoys: {} {}: a vehicle is destroyed, {} bots died with it", new Object[]{var1.side.id(), var1.shortId(), var5});
            }
         }
      }
   }

   static boolean isGone(Entity var0) {
      return var0.isRemoved() && (var0.getRemovalReason() == null || var0.getRemovalReason().shouldDestroy());
   }

   private static void leave(MinecraftServer var0, ConvoyRuntime.Active var1, String var2) {
      if (!var1.dead) {
         boolean var3 = var1.crateGoods != null && ConvoyCrates.crateLies(var1);
         if (var3) {
            var0.getPlayerList().broadcastSystemMessage(Component.literal("§6[Конвой] §fКонвой " + var1.side.title() + " поехал другим путём."), false);
         }

         cleanup(var0, var1, var2);
      }
   }

   private static void checkCrippled(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2) {
      if (!var2.guarding && !var2.waiting && var2.drive != null) {
         boolean var3 = var2.drive.crippled();
         if (!var3) {
            for (Entity var5 : var2.vehicles) {
               if (isGone(var5) || !var5.isRemoved() && IvfFleet.isCrippled(var5)) {
                  var3 = true;
                  break;
               }
            }
         }

         if (var3) {
            var2.waiting = true;
            ConvoyCrates.popForWait(var0, var1, var2);
            if (!var2.guarding) {
               var2.drive.guard(var2.drive.centre());
               var2.guarding = true;
               var2.guardTick = var0.getTickCount();
               var2.crateGoneSeconds = 0;
            }

            FLPV.LOGGER
               .info(
                  "Convoys: {} {}: a vehicle is crippled, the column stands and waits {} min (crate {})",
                  new Object[]{
                     var2.side.id(),
                     var2.shortId(),
                     FLPVConvoys.config().waitMinutes,
                     var2.crateGoods == null ? "none" : (var2.crateOut ? "out" : "still inside")
                  }
               );
         }
      }
   }

   private static boolean playerNear(ServerLevel var0, ConvoyRuntime.Active var1, double var2) {
      List<ServerPlayer> var4 = var0.players();
      if (var4.isEmpty()) {
         return false;
      } else {
         for (Entity var6 : var1.vehicles) {
            if (!var6.isRemoved()) {
               for (ServerPlayer var8 : var4) {
                  if (!var8.isSpectator() && var8.distanceToSqr(var6) <= var2) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   static double materializeRadius(MinecraftServer var0, FLPVConvoys.Config var1) {
      double var2 = var1.materializeRadius;
      if (var1.radiiFollowView && var0 != null && var0.getPlayerList() != null) {
         var2 = Math.max(var2, var0.getPlayerList().getViewDistance() * 16.0 + var1.visibleMargin);
      }

      return Math.min(var2, 512.0);
   }

   static double dematerializeRadius(MinecraftServer var0, FLPVConvoys.Config var1) {
      return Math.min(Math.max((double)var1.dematerializeRadius, materializeRadius(var0, var1) + var1.dematerializeHysteresis), 640.0);
   }

   private static boolean playerNearColumn(MinecraftServer var0, ServerLevel var1, ConvoyVirtual.State var2, FLPVConvoys.Config var3) {
      double var4 = materializeRadius(var0, var3);
      double[] var6 = var2.head();
      if (ConvoyVirtual.playerNear(var1, var6[0], var6[2], var4)) {
         return true;
      } else if (var2.slots.size() < 2) {
         return false;
      } else {
         ConvoyVirtual.Slot var7 = var2.slots.get(var2.slots.size() - 1);
         double[] var8 = slotAt(var2, var7);
         return ConvoyVirtual.playerNear(var1, var8[0], var8[2], var4);
      }
   }

   static void cleanup(MinecraftServer var0, ConvoyRuntime.Active var1, String var2) {
      cleanup(var0, var1, var2, false);
   }

   static void cleanup(MinecraftServer var0, ConvoyRuntime.Active var1, String var2, boolean var3) {
      if (!var1.dead) {
         ConvoyCrates.onCleanup(var0, var1, var3);
         ConvoyRuntime.remove(var1);
         ServerLevel var4 = var0.getLevel(var1.dim);
         if (var4 != null && (!var1.virtual || var1.virt != null && var1.virt.job != null)) {
            try {
               ConvoyLinks.discardBots(var4, var1.id);
            } catch (Throwable var8) {
               FLPV.LOGGER.warn("Convoys: the bots of {} could not be removed: {}", var1.shortId(), var8.toString());
            }

            var1.refresh(var4);

            for (Entity var6 : var1.vehicles) {
               if (!var6.isRemoved()) {
                  IvfFleet.remove(var6);
               }
            }

            for (UUID var10 : var1.vehicleIds) {
               Entity var7 = var4.getEntity(var10);
               if (var7 != null && !var7.isRemoved()) {
                  IvfFleet.remove(var7);
               }
            }
         }

         FLPV.LOGGER.info("Convoys: {} {} ({}) removed: {}", new Object[]{var1.side.id(), var1.shortId(), var1.className, var2});
      }
   }

   private static void schedule(MinecraftServer var0, long var1) {
      if (!FORCED.isEmpty()) {
         retryForced(var0, var1);
      }

      ConvoySide var3 = null;
      String var4 = null;
      synchronized (FLPVConvoys.class) {
         FLPVConvoys.Config var6 = FLPVConvoys.config();
         if (!var6.enabled) {
            return;
         }

         for (ConvoySide var10 : SIDES) {
            FLPVConvoys.Side var11 = FLPVConvoys.side(var10);
            if (var11.enabled && !var11.spawns.isEmpty()) {
               long var12 = (long)(var11.intervalHours * 3600000.0);

               for (FLPVConvoys.Spawn var15 : var11.spawns) {
                  if (var15.enabled
                     && !var15.route.isEmpty()
                     && var1 - var15.lastSpawnMs >= var12
                     && ConvoyRuntime.aliveOf(var10, var15.name) == null
                     && ConvoyRuntime.aliveOfSide(var10) < var6.maxAlivePerSide) {
                     Long var16 = RETRY_AT.get(key(var10, var15.name));
                     if (var16 == null || var16 <= var1) {
                        var3 = var10;
                        var4 = var15.name;
                        break;
                     }
                  }
               }

               if (var3 != null) {
                  break;
               }
            }
         }
      }

      if (var3 != null) {
         ConvoyScheduler.Planned var19 = plan(var3, var4, true);
         String var20 = key(var3, var4);
         if (var19.plan == null) {
            failed(var20, var1, var3, var4, var19.error);
         } else {
            ConvoyScheduler.Outcome var21 = spawn(var0, var19.plan);
            switch (var21.result) {
               case OK:
                  RETRY_AT.remove(var20);
                  FAILS.remove(var20);
                  break;
               case WAIT:
                  RETRY_AT.put(var20, var1 + 20000L);
                  break;
               default:
                  failed(var20, var1, var3, var4, var21.text);
            }
         }
      }
   }

   private static void failed(String var0, long var1, ConvoySide var3, String var4, String var5) {
      RETRY_AT.put(var0, var1 + 60000L);
      int var6 = FAILS.merge(var0, 1, Integer::sum);
      if (var6 >= 5) {
         RETRY_AT.put(var0, Long.MAX_VALUE);
         FLPV.LOGGER
            .warn(
               "Convoys: {} / {} failed {} times in a row and is switched off until /fp convoy start or reload: {}", new Object[]{var3.id(), var4, var6, var5}
            );
      } else {
         FLPV.LOGGER.warn("Convoys: {} / {} could not be made ({}/{}): {}", new Object[]{var3.id(), var4, var6, 5, var5});
      }
   }

   public static void clearFailures() {
      FAILS.clear();
      RETRY_AT.values().removeIf(var0 -> var0 == Long.MAX_VALUE);
   }

   public static boolean switchedOff(ConvoySide var0, String var1) {
      Long var2 = RETRY_AT.get(key(var0, var1));
      return var2 != null && var2 == Long.MAX_VALUE;
   }

   private static void retryForced(MinecraftServer var0, long var1) {
      for (String var4 : new ArrayList<>(FORCED.keySet())) {
         if (FORCED.get(var4) < var1) {
            FORCED.remove(var4);
         } else {
            Long var5 = RETRY_AT.get(var4);
            if (var5 == null || var5 <= var1) {
               int var6 = var4.indexOf(58);
               ConvoySide var7 = ConvoySide.byId(var4.substring(0, var6));
               String var8 = var4.substring(var6 + 1);
               if (var7 == null) {
                  FORCED.remove(var4);
               } else {
                  FLPVConvoys.Spawn var9 = FLPVConvoys.findSpawn(var7, var8);
                  if (var9 == null) {
                     FORCED.remove(var4);
                  } else if (ConvoyRuntime.aliveOf(var7, var9.name) != null) {
                     FORCED.remove(var4);
                  } else {
                     ConvoyScheduler.Planned var10 = plan(var7, var9.name, false);
                     if (var10.plan == null) {
                        FORCED.remove(var4);
                     } else {
                        ConvoyScheduler.Outcome var11 = spawn(var0, var10.plan);
                        if (var11.result == ConvoyScheduler.Result.WAIT) {
                           RETRY_AT.put(var4, var1 + 20000L);
                        } else {
                           FORCED.remove(var4);
                           if (var11.result == ConvoyScheduler.Result.FAIL) {
                              FLPV.LOGGER.warn("Convoys: {} / {} could not be made: {}", new Object[]{var7.id(), var8, var11.text});
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static ConvoyScheduler.Planned plan(ConvoySide var0, String var1, boolean var2) {
      synchronized (FLPVConvoys.class) {
         FLPVConvoys.Spawn var4 = FLPVConvoys.findSpawn(var0, var1);
         if (var4 == null) {
            return new ConvoyScheduler.Planned(null, "нет точки «" + var1 + "»");
         } else if (var4.route.isEmpty()) {
            return new ConvoyScheduler.Planned(null, "у точки нет маршрута (/fp convoy route add)");
         } else {
            FLPVConvoys.ConvoyClass var5 = FLPVConvoys.peekClass(var0, var4);
            if (var5 == null) {
               return new ConvoyScheduler.Planned(null, var4.className.isEmpty() ? "у стороны нет классов конвоя" : "нет класса «" + var4.className + "»");
            } else if (var5.vehicles.isEmpty()) {
               return new ConvoyScheduler.Planned(null, "в классе «" + var5.name + "» нет машин");
            } else {
               double[][] var6 = new double[var4.route.size() + 1][];
               var6[0] = new double[]{var4.x, var4.y, var4.z};

               for (int var7 = 0; var7 < var4.route.size(); var7++) {
                  FLPVConvoys.Pt var8 = var4.route.get(var7);
                  var6[var7 + 1] = new double[]{var8.x, var8.y, var8.z};
               }

               ArrayList var11 = new ArrayList<>(FLPVConvoys.ordered(var5));
               return new ConvoyScheduler.Planned(
                  new ConvoyScheduler.Plan(var0, var4.name, var4.dim, var6, var5.name, var5.botHp, var11, FLPVConvoys.config().vehicleGap, var2, var5.crate),
                  null
               );
            }
         }
      }
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   private static ConvoyScheduler.Outcome spawn(MinecraftServer var0, ConvoyScheduler.Plan var1) {
      ServerLevel var2 = levelOf(var0, var1.dim);
      if (var2 == null) {
         return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.FAIL, "измерение «" + var1.dim + "» не найдено");
      } else if (!IvfFleet.available()) {
         return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.FAIL, "IVF на сервере не найден");
      } else {
         ConvoyVirtual.State var3 = new ConvoyVirtual.State(var1.path);
         double[] var4 = var3.cum;
         int var5 = var1.vehicles.size();
         double[] var6 = new double[var5];
         double[] var7 = new double[var5];

         for (int var8 = 0; var8 < var5; var8++) {
            var6[var8] = IvfFleet.size(var1.vehicles.get(var8).model)[2];
         }

         var7[var5 - 1] = var6[var5 - 1] / 2.0 + 1.5;

         for (int var19 = var5 - 2; var19 >= 0; var19--) {
            var7[var19] = var7[var19 + 1] + var6[var19 + 1] / 2.0 + var1.gap + var6[var19] / 2.0;
         }

         double var20 = var7[0] + var6[0] / 2.0 + 1.0;
         if (var20 > var4[var4.length - 1]) {
            return new ConvoyScheduler.Outcome(
               ConvoyScheduler.Result.FAIL,
               String.format(Locale.ROOT, "маршрут слишком короткий: колонне нужно %.0f м, в маршруте %.0f м", var20, var4[var4.length - 1])
            );
         } else {
            var3.headS = var7[0];
            var3.botHpMax = var1.botHp;

            for (int var10 = 0; var10 < var5; var10++) {
               FLPVConvoys.Vehicle var11 = var1.vehicles.get(var10);
               float[] var12 = new float[Math.max(0, var11.bots)];
               Arrays.fill(var12, var1.botHp);
               var3.slots.add(new ConvoyVirtual.Slot(var11, FLPVConvoys.stateOf(var11), var12, var7[0] - var7[var10], var6[var10]));
            }

            UUID var21 = UUID.randomUUID();
            ResourceKey var22 = var2.dimension();
            ConvoyRuntime.Active var23 = new ConvoyRuntime.Active(
               var21,
               var1.side,
               var1.className,
               var1.spawn,
               var22,
               var0.getTickCount(),
               System.currentTimeMillis(),
               new ArrayList<>(),
               new ArrayList<>(),
               List.of()
            );
            var23.virtual = true;
            var23.virt = var3;
            String var13 = "";
            if (var1.crate) {
               try {
                  int var14 = ConvoyCrates.pickCarrier(var1.vehicles, CRATE_RANDOM);
                  if (var14 >= 0 && var14 < var5) {
                     var23.crateGoods = ConvoyCrates.goods(var1.side, CRATE_RANDOM);
                     var3.crateSlot = var14;
                     double[] var15 = var3.head();
                     var23.crateLast = new Vec3(var15[0], var15[1], var15[2]);
                     var23.crateNote = "ящик в машине места " + var1.vehicles.get(var14).slot + " (" + var1.vehicles.get(var14).model + ")";
                  } else {
                     var23.crateNote = "ящика нет: в классе нет небронированной машины";
                  }
               } catch (Throwable var18) {
                  var23.crateGoods = null;
                  var3.crateSlot = -1;
                  var23.crateNote = "ящика нет: не удалось собрать содержимое (" + var18 + ")";
                  FLPV.LOGGER.warn("Convoys: the crate could not be planned: {}", var18.toString());
               }
            }

            var23.vehiclesAlive = var5;
            var23.botsAlive = var23.botTotal();
            ConvoyRuntime.add(var23);
            var13 = var23.crateNote;
            String crateNoteFinal = var13;
            var3.onReal = () -> {
               FLPVConvoys.markSpawned(var1.side, var1.spawn, System.currentTimeMillis(), var1.rotate);
               FLPV.LOGGER
                  .info(
                     "Convoys: {} {} ({}) from {}: {} vehicles, {} bots{}",
                     new Object[]{
                        var1.side.id(),
                        ConvoyRuntime.shortId(var21),
                        var1.className,
                        var1.spawn,
                        var5,
                        var23.botTotal(),
                        crateNoteFinal.isEmpty() ? "" : ", " + crateNoteFinal
                     }
                  );
               var0.getPlayerList().broadcastSystemMessage(Component.literal("§6[Конвой] §fКонвой " + var1.side.title() + " заехал в зону карты! Метка на карте!"), false);
            };
            String var16 = "виртуальный: рядом нет игрока";
            if (playerNearColumn(var0, var2, var3, FLPVConvoys.config())) {
               ConvoyScheduler.Outcome var17 = materialize(var0, var2, var23);
               if (var17.result == ConvoyScheduler.Result.FAIL) {
                  var3.onReal = null;
                  ConvoyRuntime.remove(var23);
                  return var17;
               }

               var16 = var17.result == ConvoyScheduler.Result.OK
                  ? ""
                  : (var17.result == ConvoyScheduler.Result.PENDING ? "колонна ставится по машине за раз" : "виртуальный: чанки под колонной не загружены");
            }

            if (var3.onReal != null && var23.virt.job == null) {
               Runnable var25 = var3.onReal;
               var3.onReal = null;
               var25.run();
            }

            String var26 = var16.isEmpty() ? var13 : (var13.isEmpty() ? var16 : var13 + "; " + var16);
            return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.OK, ConvoyRuntime.shortId(var21), var26);
         }
      }
   }

   private static double[] slotAt(ConvoyVirtual.State var0, ConvoyVirtual.Slot var1) {
      return var0.at(Math.max(0.5, var0.headS - var1.back));
   }

   private static ConvoyScheduler.Outcome materialize(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2) {
      ConvoyVirtual.State var3 = var2.virt;
      int var4 = var3.slots.size();
      double[][] var5 = new double[var4][];
      boolean var6 = FLPVConvoys.config().stagedMaterialize;
      int var7 = 0;

      for (int var8 = 0; var8 < var4; var8++) {
         var5[var8] = slotAt(var3, var3.slots.get(var8));
         boolean var9 = chunkReady(var1, var5[var8]) && (var8 > 0 || chunkReady(var1, var3.at(Math.min(var3.total, var3.headS + 16.0))));
         if (!var9) {
            if (!var6) {
               return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.WAIT, "чанки под колонной не загружены", "not-ready");
            }
            break;
         }

         var7++;
      }

      if (var7 == 0) {
         return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.WAIT, "чанки под колонной не загружены", "not-ready");
      } else {
         logZoneHint(var0);
         var3.joined = 0;
         var3.job = new ConvoyVirtual.Job(var7 == var4 ? var5 : Arrays.copyOf(var5, var7));
         return stepJob(var0, var1, var2);
      }
   }

   private static boolean chunkReady(ServerLevel var0, double[] var1) {
      if (chunkVeto != null && chunkVeto.test(var1)) {
         return false;
      } else {
         int var2 = (int)Math.floor(var1[0]) >> 4;
         int var3 = (int)Math.floor(var1[2]) >> 4;
         return var0.getChunkSource().getChunkNow(var2, var3) != null && (!requireTicking || var0.isPositionEntityTicking(BlockPos.containing(var1[0], var1[1], var1[2])));
      }
   }

   private static void stepJobSafe(MinecraftServer var0, ConvoyRuntime.Active var1) {
      ServerLevel var2 = var0.getLevel(var1.dim);
      if (var2 == null) {
         cleanup(var0, var1, "the dimension is gone");
      } else {
         try {
            ConvoyScheduler.Outcome var3 = stepJob(var0, var2, var1);
            if (var3.result == ConvoyScheduler.Result.FAIL || var3.result == ConvoyScheduler.Result.WAIT) {
               jobFailed(var0, var1, var3);
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Convoys: the vehicles of {} could not be made: {}", var1.shortId(), var4.toString());
            rollbackJob(var2, var1);
            jobFailed(var0, var1, new ConvoyScheduler.Outcome(ConvoyScheduler.Result.FAIL, var4.toString()));
         }
      }
   }

   private static void jobFailed(MinecraftServer var0, ConvoyRuntime.Active var1, ConvoyScheduler.Outcome var2) {
      ConvoyVirtual.State var3 = var1.virt;
      long var4 = var0.getTickCount();
      if (var3.onReal != null && var2.result == ConvoyScheduler.Result.WAIT) {
         Runnable var6 = var3.onReal;
         var3.onReal = null;
         var3.retryTick = var4 + 100L;
         var6.run();
      } else if (var3.onReal != null) {
         var3.onReal = null;
         ConvoyRuntime.remove(var1);
         failed(key(var1.side, var1.spawnName), System.currentTimeMillis(), var1.side, var1.spawnName, var2.text);
      } else {
         if (var2.result == ConvoyScheduler.Result.WAIT) {
            var3.retryTick = var4 + 100L;
         } else {
            FLPV.LOGGER.warn("Convoys: {} {} could not be made real ({}/{}): {}", new Object[]{var1.side.id(), var1.shortId(), var3.fails + 1, 5, var2.text});
            if (++var3.fails >= 5) {
               cleanup(var0, var1, "could not be made real " + var3.fails + " times: " + var2.text);
            } else {
               var3.retryTick = var4 + 1200L;
            }
         }
      }
   }

   private static void rollbackJob(ServerLevel var0, ConvoyRuntime.Active var1) {
      ConvoyRuntime.detach(var1);

      try {
         ConvoyLinks.discardBots(var0, var1.id);
      } catch (Throwable var4) {
      }

      for (Entity var3 : var1.vehicles) {
         if (!var3.isRemoved()) {
            IvfFleet.remove(var3);
         }
      }

      var1.vehicles.clear();
      var1.vehicleIds.clear();
      var1.botIds.clear();
      if (var1.virt != null) {
         var1.virt.job = null;

         for (ConvoyVirtual.Slot var6 : var1.virt.slots) {
            var6.botIds = null;
         }
      }
   }

   private static ConvoyScheduler.Outcome stepJob(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2) {
      ConvoyVirtual.State var3 = var2.virt;
      ConvoyVirtual.Job var4 = var3.job;
      if (var4 == null) {
         return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.OK, var2.shortId());
      } else {
         long var5 = var0.getTickCount();
         if (var5 < var4.nextTick) {
            return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.PENDING, var2.shortId());
         } else {
            var4.nextTick = var5 + spawnEvery;
            int var7 = var4.at.length;
            ConvoyRuntime.spawning(true);

            try {
               for (int var8 = 0; var4.next < var7 && var8 < spawnPerStep; var8++) {
                  int var18 = var4.next;
                  double[] var10 = var4.at[var18];
                  if (!chunkReady(var1, var10)) {
                     rollbackJob(var1, var2);
                     return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.WAIT, "чанк под колонной выгрузился");
                  }

                  String var11 = placeSlot(var1, var2, var18, var10);
                  if (var11 != null) {
                     rollbackJob(var1, var2);
                     return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.FAIL, var11);
                  }

                  var4.next++;
               }

               if (var4.next < var7) {
                  return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.PENDING, var2.shortId());
               } else {
                  ArrayList var19 = new ArrayList(var3.path.length);

                  for (int var21 = 0; var21 < var3.path.length; var21++) {
                     if (!(var3.cum[var21] <= var3.headS + 0.5)) {
                        var19.add(new Vec3(var3.path[var21][0], var3.path[var21][1], var3.path[var21][2]));
                     }
                  }

                  var2.drive = ConvoyLinks.newColumn(var1, var2.id, new ArrayList<>(var2.vehicles), var19, var2.side);
                  var2.route = var19;
                  var2.virtual = false;
                  var2.stalled = false;
                  var2.near = true;
                  var2.idleSeconds = 0;
                  var2.deadBotSeconds = 0;
                  var2.destroyedHandled.clear();
                  var3.job = null;
                  var3.farSeconds = 0;
                  var3.fails = 0;
                  var3.realSince = var5;
                  var3.joined = var2.vehicles.size();
                  var3.nextJoinTick = var5 + 20L;
                  var3.joinFails = 0;
                  if (var2.crateGoods != null && !var2.crateOut && var3.crateSlot >= 0 && var3.crateSlot < var2.vehicles.size()) {
                     var2.crateCarrier = var2.vehicles.get(var3.crateSlot);
                     var2.crateLast = var2.crateCarrier.position();
                  } else if (var2.crateGoods != null && !var2.crateOut) {
                     var2.crateCarrier = null;
                     var2.crateLast = var2.vehicles.get(var2.vehicles.size() - 1).position();
                  }

                  var2.vehiclesAlive = var2.vehicles.size();
                  var2.botsAlive = var2.botIds.size();
                  FLPV.LOGGER
                     .info(
                        "Convoys: {} {} is real: {} of {} vehicles, {} bots at {} m of {}",
                        new Object[]{
                           var2.side.id(), var2.shortId(), var2.vehicles.size(), var3.slots.size(), var2.botIds.size(), (int)var3.headS, (int)var3.total
                        }
                     );
                  Runnable var22 = var3.onReal;
                  var3.onReal = null;
                  if (var22 != null) {
                     var22.run();
                  }

                  return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.OK, var2.shortId());
               }
            } catch (Throwable var16) {
               rollbackJob(var1, var2);
               return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.FAIL, var16.toString());
            } finally {
               ConvoyRuntime.spawning(false);
            }
         }
      }
   }

   private static String placeSlot(ServerLevel var0, ConvoyRuntime.Active var1, int var2, double[] var3) {
      ConvoyVirtual.State var4 = var1.virt;
      ConvoyVirtual.Slot var5 = var4.slots.get(var2);
      FLPVConvoys.Vehicle var6 = var5.def;
      Entity var7 = IvfFleet.spawn(
         var0,
         var6.model,
         var6.paint.isEmpty() ? null : var6.paint,
         var6.kits.isEmpty() ? null : var6.kits,
         var3[0],
         var3[1],
         var3[2],
         (float)var3[3],
         var5.state == null ? null : var5.state.copy()
      );
      if (var7 == null) {
         return "IVF не смог поставить «" + var6.model + "» (нет места или нет модели)";
      } else {
         var7.addTag("flpv_convoy");
         int var8 = var5.botHp.length;
         List var9 = List.of();
         if (var8 > 0) {
            var9 = ConvoyLinks.spawnBots(var0, var7, var1.side, var8, var1.id, var4.botHpMax);
            if (var9.isEmpty()) {
               IvfFleet.remove(var7);
               return "не удалось посадить ботов в «" + var6.model + "»";
            }

            for (int var10 = 0; var10 < var9.size() && var10 < var5.botHp.length; var10++) {
               ConvoyLinks.setBotHealth(var0, (UUID)var9.get(var10), var5.botHp[var10]);
            }
         }

         var1.vehicles.add(var7);
         var1.vehicleIds.add(var7.getUUID());
         var5.botIds = new ArrayList<>(var9);
         var1.botIds.addAll(var9);
         ConvoyRuntime.attachOne(var1, var7.getUUID(), var9);
         return null;
      }
   }

   private static void joinStraggler(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2, long var3) {
      ConvoyVirtual.State var5 = var2.virt;
      if (var5 != null && !var2.virtual && var5.job == null && var2.drive != null && !var2.stalled && !var2.guarding) {
         int var6 = var5.slots.size();
         int var7 = var5.joined;
         if (var7 < var6 && var7 >= 1 && var2.vehicles.size() == var7) {
            int var8 = -1;

            for (int var9 = var7 - 1; var9 >= 0; var9--) {
               if (!var2.vehicles.get(var9).isRemoved()) {
                  var8 = var9;
                  break;
               }
            }

            if (var8 >= 0) {
               Entity var25 = var2.vehicles.get(var8);
               if (var2.crateGoods != null && !var2.crateOut && var5.crateSlot >= var7) {
                  var2.crateLast = var25.position();
               }

               if (var3 >= var5.nextJoinTick) {
                  var5.nextJoinTick = var3 + 20L;
                  ConvoyVirtual.Slot var10 = var5.slots.get(var7);
                  double var11 = Math.max(0.0, var5.headS - var5.slots.get(var7 - 1).back - 30.0);
                  double var13 = ConvoyVirtual.project(var5.path, var5.cum, var25.getX(), var25.getZ(), var11);
                  double var15 = Math.max(0.5, var13 - (var10.back - var5.slots.get(var8).back));
                  double[] var17 = var5.at(var15);
                  if (var2.near && watching()) {
                     watch(var1, var17[0], var17[2], Long.MIN_VALUE);
                  }

                  if (chunkReady(var1, var17)) {
                     ConvoyRuntime.spawning(true);

                     String var18;
                     try {
                        var18 = placeSlot(var1, var2, var7, var17);
                        if (var18 == null) {
                           Entity var19 = var2.vehicles.get(var2.vehicles.size() - 1);
                           var2.drive.addTail(var19);
                           var5.joined++;
                           var5.joinFails = 0;
                           if (var2.crateGoods != null && !var2.crateOut && var5.crateSlot == var7) {
                              var2.crateCarrier = var19;
                              var2.crateLast = var19.position();
                           }

                           var2.vehiclesAlive = var2.vehicles.size();
                           var2.botsAlive = var2.botIds.size();
                           FLPV.LOGGER
                              .info(
                                 "Convoys: {} {}: vehicle {} of {} comes in at {} m of {}",
                                 new Object[]{var2.side.id(), var2.shortId(), var5.joined, var6, (int)var15, (int)var5.total}
                              );
                        }
                     } catch (Throwable var23) {
                        var18 = var23.toString();
                     } finally {
                        ConvoyRuntime.spawning(false);
                     }

                     if (var18 != null) {
                        var5.nextJoinTick = var3 + 100L;
                        if (++var5.joinFails % 6 == 1) {
                           FLPV.LOGGER
                              .warn(
                                 "Convoys: {} {}: the vehicle {} could not come in ({} tries): {}",
                                 new Object[]{var2.side.id(), var2.shortId(), var7 + 1, var5.joinFails, var18}
                              );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean dematerialize(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2) {
      ConvoyVirtual.State var3 = var2.virt;
      var2.refresh(var1);
      int var4 = var2.vehicles.size();
      if (var4 == var3.joined && var4 != 0) {
         for (int var5 = var4 - 1; var5 >= 0; var5--) {
            if (var2.vehicles.get(var5).isRemoved() && isGone(var2.vehicles.get(var5)) && var5 < var3.slots.size()) {
               var2.vehicles.remove(var5);
               var3.slots.remove(var5);
               if (var3.crateSlot == var5) {
                  var3.crateSlot = -1;
               } else if (var3.crateSlot > var5) {
                  var3.crateSlot--;
               }
            }
         }

         var4 = var2.vehicles.size();
         if (var4 != 0 && var4 == var3.slots.size()) {
            for (int var16 = 0; var16 < var4; var16++) {
               ConvoyVirtual.Slot var6 = var3.slots.get(var16);
               Entity var7 = var2.vehicles.get(var16);

               try {
                  CompoundTag var8 = IvfFleet.save(var7);
                  if (var8 != null) {
                     var6.state = var8;
                  }
               } catch (Throwable var14) {
                  FLPV.LOGGER
                     .warn(
                        "Convoys: {} {}: the vehicle {} could not be saved ({}): its earlier state is kept",
                        new Object[]{var2.side.id(), var2.shortId(), var6.def.model, var14.toString()}
                     );
               }

               boolean var23 = !var7.isRemoved()
                  && var1.getChunkSource().getChunkNow((int)Math.floor(var7.getX()) >> 4, (int)Math.floor(var7.getZ()) >> 4) != null;
               ArrayList var9 = new ArrayList();

               for (int var10 = 0; var10 < var6.botHp.length; var10++) {
                  UUID var11 = var6.botIds != null && var10 < var6.botIds.size() ? var6.botIds.get(var10) : null;
                  float var12 = var11 == null ? var6.botHp[var10] : ConvoyLinks.botHealth(var1, var11);
                  if (var12 < 0.0F) {
                     var12 = var23 ? 0.0F : var6.botHp[var10];
                  }

                  if (var12 > 0.0F) {
                     var9.add(var12);
                  }
               }

               var6.botHp = new float[var9.size()];

               for (int var25 = 0; var25 < var6.botHp.length; var25++) {
                  var6.botHp[var25] = (Float)var9.get(var25);
               }

               var6.botIds = null;
            }

            Entity var17 = var2.vehicles.get(0);
            var3.headS = ConvoyVirtual.project(
                  var3.path, var3.cum, var17.getX(), var17.getZ(), (Double.isNaN(var3.lastS) ? var3.headS : var3.lastS) - 5.0
               )
               + var3.slots.get(0).back;
            var3.lastS = Double.NaN;
            var3.offstage = 0;
            if (var2.crateGoods != null && !var2.crateOut) {
               int var18 = var2.crateCarrier == null ? -1 : var2.vehicles.indexOf(var2.crateCarrier);
               if (var18 >= 0) {
                  var3.crateSlot = var18;
               }

               if (var2.crateCarrier != null && !var2.crateCarrier.isRemoved()) {
                  var2.crateLast = var2.crateCarrier.position();
               }
            }

            ConvoyRuntime.detach(var2);

            try {
               ConvoyLinks.discardBots(var1, var2.id);
            } catch (Throwable var13) {
               FLPV.LOGGER.warn("Convoys: the bots of {} could not be removed: {}", var2.shortId(), var13.toString());
            }

            for (Entity var21 : var2.vehicles) {
               if (!var21.isRemoved()) {
                  IvfFleet.remove(var21);
               }
            }

            for (UUID var22 : var2.vehicleIds) {
               Entity var24 = var1.getEntity(var22);
               if (var24 != null && !var24.isRemoved()) {
                  IvfFleet.remove(var24);
               }

               ConvoyGunnery.forget(var22);
            }

            var2.vehicles.clear();
            var2.vehicleIds.clear();
            var2.botIds.clear();
            var2.drive = null;
            var2.route = List.of();
            var2.virtual = true;
            var2.stalled = false;
            var2.near = false;
            var2.idleSeconds = 0;
            var2.destroyedHandled.clear();
            var2.crateCarrier = null;
            var3.retryTick = 0L;
            var3.farSeconds = 0;
            var3.joined = 0;
            var2.vehiclesAlive = var3.slots.size();
            var2.botsAlive = var2.botTotal();
            FLPV.LOGGER
               .info(
                  "Convoys: {} {} is virtual again at {} m of {}: {} vehicles, {} bots kept",
                  new Object[]{var2.side.id(), var2.shortId(), (int)var3.headS, (int)var3.total, var3.slots.size(), var2.botTotal()}
               );
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean canDematerialize(ConvoyRuntime.Active var0, long var1) {
      return !var0.virtual && var0.virt.job == null && var1 - var0.virt.realSince >= minRealTicks && canHandOver(var0);
   }

   private static boolean canHandOver(ConvoyRuntime.Active var0) {
      if (!var0.virtual
         && var0.virt != null
         && var0.virt.job == null
         && var0.drive != null
         && !var0.waiting
         && !var0.guarding
         && !var0.crateOut
         && !var0.drive.escorting()) {
         String var1 = var0.drive.phaseName();
         return !"FIGHTING".equals(var1) && !"BOARDING".equals(var1);
      } else {
         return false;
      }
   }

   private static boolean zoneHandOver(MinecraftServer var0, ConvoyRuntime.Active var1) {
      ConvoyVirtual.State var2 = var1.virt;
      if (var2 == null || var1.dead || var1.virtual || !FLPVConvoys.config().zoneHandOver) {
         return false;
      } else if (!canHandOver(var1)) {
         var2.offstage = 0;
         return false;
      } else {
         ServerLevel var3 = var0.getLevel(var1.dim);
         if (var3 == null) {
            return false;
         } else if (!offstage(var3, var1)) {
            var2.offstage = 0;
            return false;
         } else if (++var2.offstage < 2) {
            return false;
         } else {
            var2.offstage = 0;
            if (!dematerialize(var0, var3, var1)) {
               return false;
            } else {
               var2.retryTick = var0.getTickCount() + 40L;
               FLPV.LOGGER
                  .info(
                     "Convoys: {} {} left the zone where IVF drives (the head's chunk is unloaded or not entity-ticking): it goes on along the route as a number",
                     var1.side.id(),
                     var1.shortId()
                  );
               return true;
            }
         }
      }
   }

   private static boolean offstage(ServerLevel var0, ConvoyRuntime.Active var1) {
      ConvoyVirtual.State var2 = var1.virt;
      Entity var3 = null;

      for (Entity var5 : var1.vehicles) {
         if (!isGone(var5)) {
            var3 = var5;
            break;
         }
      }

      if (var3 == null) {
         return false;
      } else if (var3.isRemoved()) {
         return true;
      } else if (!chunkReady(var0, new double[]{var3.getX(), var3.getY(), var3.getZ(), 0.0})) {
         return true;
      } else {
         double var8 = Math.max(0.0, (Double.isNaN(var2.lastS) ? var2.headS : var2.lastS) - 5.0);
         double var6 = ConvoyVirtual.project(var2.path, var2.cum, var3.getX(), var3.getZ(), var8, var8 + 200.0);
         var2.lastS = var6;
         return !chunkReady(var0, var2.at(Math.min(var2.total, var6 + 6.0)));
      }
   }

   private static void logZoneHint(MinecraftServer var0) {
      if (!zoneHintLogged) {
         zoneHintLogged = true;

         try {
            int var1 = var0.getPlayerList().getSimulationDistance();
            int var2 = var0.getPlayerList().getViewDistance();
            if (var1 > 0 && var2 > 0 && var1 < var2) {
               FLPV.LOGGER
                  .info(
                     "Convoys: simulation-distance {} is smaller than view-distance {} chunks: a convoy can be made only where chunks tick (about {} m from a player), so it comes out at that edge, inside what the players see; raise simulation-distance to {} or more in server.properties to move it out of sight",
                     new Object[]{var1, var2, var1 * 16, var2}
                  );
            }
         } catch (Throwable var3) {
         }
      }
   }

   private static boolean watching() {
      return requireTicking && FLPVConvoys.config().watchChunks;
   }

   private static long watch(ServerLevel var0, double var1, double var3, long var5) {
      ChunkPos var7 = new ChunkPos((int)Math.floor(var1) >> 4, (int)Math.floor(var3) >> 4);
      long var8 = var7.toLong();
      if (var8 != var5) {
         var0.getChunkSource().addRegionTicket(WATCH, var7, 3, var7);
      }

      return var8;
   }

   private static void watchVirtual(ServerLevel var0, ConvoyVirtual.State var1) {
      double[] var2 = var1.at(Math.min(var1.total, var1.headS + 32.0));
      long var3 = watch(var0, var2[0], var2[2], Long.MIN_VALUE);

      for (int var5 = 0; var5 < var1.slots.size(); var5++) {
         double[] var6 = slotAt(var1, var1.slots.get(var5));
         var3 = watch(var0, var6[0], var6[2], var3);
      }
   }

   private static void watchReal(ServerLevel var0, ConvoyRuntime.Active var1) {
      if (var0 != null) {
         long var2 = Long.MIN_VALUE;
         Entity var4 = null;

         for (Entity var6 : var1.vehicles) {
            if (!isGone(var6)) {
               if (var4 == null) {
                  var4 = var6;
               }

               var2 = watch(var0, var6.getX(), var6.getZ(), var2);
            }
         }

         if (var4 != null) {
            float var8 = IvfFleet.headingYawFast(var4);
            double var9 = Math.toRadians(Float.isNaN(var8) ? var4.getYRot() : var8);
            watch(var0, var4.getX() - Math.sin(var9) * 32.0, var4.getZ() + Math.cos(var9) * 32.0, var2);
         }
      }
   }

   private static ConvoyScheduler.Outcome abort(ServerLevel var0, UUID var1, List<Entity> var2, String var3) {
      try {
         ConvoyLinks.discardBots(var0, var1);
      } catch (Throwable var6) {
      }

      for (Entity var5 : var2) {
         if (!var5.isRemoved()) {
            IvfFleet.remove(var5);
         }
      }

      return new ConvoyScheduler.Outcome(ConvoyScheduler.Result.FAIL, var3);
   }

   public static ConvoyScheduler.Reply startNow(MinecraftServer var0, ConvoySide var1, String var2) {
      FLPVConvoys.Config var3 = FLPVConvoys.config();
      if (!var3.enabled) {
         return new ConvoyScheduler.Reply(false, "Конвои выключены (convoys.json: enabled false).");
      } else if (!FLPVConvoys.side(var1).enabled) {
         return new ConvoyScheduler.Reply(false, "Сторона " + var1.title() + " выключена (convoys.json: enabled false у стороны).");
      } else if (ConvoyRuntime.aliveOfSide(var1) >= var3.maxAlivePerSide) {
         return new ConvoyScheduler.Reply(
            false, "У стороны уже " + ConvoyRuntime.aliveOfSide(var1) + " конвоев на дороге (максимум " + var3.maxAlivePerSide + ")."
         );
      } else {
         clearFailures();
         String var4 = var2;
         if (var2 == null || var2.isBlank()) {
            var4 = null;
            synchronized (FLPVConvoys.class) {
               for (FLPVConvoys.Spawn var7 : FLPVConvoys.side(var1).spawns) {
                  if (var7.enabled && !var7.route.isEmpty() && ConvoyRuntime.aliveOf(var1, var7.name) == null) {
                     var4 = var7.name;
                     break;
                  }
               }
            }

            if (var4 == null) {
               return new ConvoyScheduler.Reply(false, "У стороны нет свободной точки спавна с маршрутом.");
            }
         }

         FLPVConvoys.Spawn var12 = FLPVConvoys.findSpawn(var1, var4);
         if (var12 == null) {
            return new ConvoyScheduler.Reply(false, "Нет точки «" + var4 + "».");
         } else {
            String var13 = var12.name;
            if (ConvoyRuntime.aliveOf(var1, var13) != null) {
               return new ConvoyScheduler.Reply(false, "Конвой с точки «" + var13 + "» уже идёт (/fp convoy stop).");
            } else {
               ConvoyScheduler.Planned var14 = plan(var1, var13, false);
               if (var14.plan == null) {
                  return new ConvoyScheduler.Reply(false, "Нельзя запустить: " + var14.error + ".");
               } else {
                  ConvoyScheduler.Outcome var8 = spawn(var0, var14.plan);
                  long var9 = System.currentTimeMillis();

                  return switch (var8.result) {
                     case OK -> new ConvoyScheduler.Reply(
                        true,
                        "Конвой "
                           + var1.title()
                           + " запущен с точки «"
                           + var13
                           + "» (id "
                           + var8.text
                           + "); интервал точки идёт заново от запуска."
                           + (var8.note.isEmpty() ? "" : " " + var8.note + ".")
                     );
                     case WAIT -> {
                        FORCED.put(key(var1, var13), var9 + 300000L);
                        RETRY_AT.put(key(var1, var13), var9 + 20000L);
                        yield new ConvoyScheduler.Reply(
                           true, "Чанки под колонной не загружены: запуск будет повторяться 5 минут, пока рядом не появится игрок."
                        );
                     }
                     default -> new ConvoyScheduler.Reply(false, "Не вышло: " + var8.text + ".");
                  };
               }
            }
         }
      }
   }

   public static int stop(MinecraftServer var0, String var1, ConvoySide var2) {
      int var3 = 0;
      if (var1 == null) {
         return 0;
      } else {
         if (var1.equalsIgnoreCase("all")) {
            for (ConvoyRuntime.Active var7 : ConvoyRuntime.snapshot()) {
               if (var2 == null || var7.side == var2) {
                  cleanup(var0, var7, "stopped by an operator");
                  var3++;
               }
            }

            FORCED.clear();
         } else {
            ConvoyRuntime.Active var8 = ConvoyRuntime.byId(var1);
            if (var8 != null) {
               cleanup(var0, var8, "stopped by an operator");
               var3 = 1;
            }
         }

         return var3;
      }
   }

   public static long nextDueMs(ConvoySide var0, FLPVConvoys.Spawn var1) {
      return var1.lastSpawnMs + (long)(FLPVConvoys.side(var0).intervalHours * 3600000.0);
   }

   private record Outcome(ConvoyScheduler.Result result, String text, String note) {
      Outcome(ConvoyScheduler.Result var1, String var2) {
         this(var1, var2, "");
      }
   }

   private record Plan(
      ConvoySide side,
      String spawn,
      String dim,
      double[][] path,
      String className,
      float botHp,
      List<FLPVConvoys.Vehicle> vehicles,
      double gap,
      boolean rotate,
      boolean crate
   ) {
   }

   private record Planned(ConvoyScheduler.Plan plan, String error) {
   }

   public record Reply(boolean ok, String text) {
   }

   private static enum Result {
      OK,
      WAIT,
      FAIL,
      PENDING;
   }
}
