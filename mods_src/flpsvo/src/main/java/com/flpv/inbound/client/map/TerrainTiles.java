package com.flpv.inbound.client.map;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.hud.ClientFlights;
import com.flpv.inbound.client.nuclear.ClientNuclear;
import com.flpv.inbound.registry.ModItems;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.MapColor.Brightness;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class TerrainTiles {
   static final int SIZE = 64;
   public static final int MAX_LEVEL = 4;
   private static final int MIN_TILES = 768;
   static final int PREFETCH_JOBS = 2;
   private static final long SHOWN_NS = 500000000L;
   private static final long PARTIAL_REFRESH_NS = 30000000000L;
   private static final long EMPTY_REFRESH_NS = 5000000000L;
   private static final long STALL_NS = 30000000000L;
   private static final long FRAME_BUDGET_NS = 3000000L;
   static final int PREFETCH_RADIUS = 7;
   private static final int PREFETCH_PERIOD = 10;
   static final long PREFETCH_TICK_NS = 2000000L;
   private static final int NO_HEIGHT = Integer.MIN_VALUE;
   @Nullable
   private static ExecutorService executor;
   @Nullable
   private static ClientLevel level;
   private static List<TerrainTiles.Layer> layers = List.of();
   @Nullable
   private static TerrainTiles.Layer far;
   private static volatile int generation;
   private static boolean distantHorizons;
   private static boolean lodServerSupport;
   private static boolean voxy;
   private static long frame;
   private static int ticks;
   private static TerrainTiles.Progress progress = new TerrainTiles.Progress(0, 0, "");
   private static boolean prefetching;
   private static boolean opened;
   private static long shownAt;
   private static int capacity = 768;
   private static final int IDLE_TICKS = 1200;
   private static int idleTicks = 1200;
   private static int lookClock;

   private TerrainTiles() {
   }

   static int levelFor(double var0) {
      return Mth.clamp(Mth.floor(Math.log(1.0 / var0) / Math.log(2.0)), 0, 4);
   }

   public static void render(GuiGraphics var0, MapProjection var1, int var2, int var3, int var4, int var5) {
      ClientLevel var6 = Minecraft.getInstance().level;
      if (var6 != null) {
         if (var6 != level) {
            switchTo(var6);
         }

         frame++;
         shownAt = System.nanoTime();
         int var7 = levelFor(var1.k());
         boolean var8 = var1.k() * 32.0 >= 1.0;
         double var9 = var1.worldX((var2 + var4) / 2.0);
         double var11 = var1.worldZ((var3 + var5) / 2.0);
         capacity = capacity(var4 - var2, var5 - var3);
         int var13 = 0;
         int var14 = 0;
         StringBuilder var15 = new StringBuilder();
         var0.enableScissor(var2, var3, var4, var5);
         pickFar();

         for (TerrainTiles.Layer var17 : layers) {
            collect(var17);
            if (live(var17)) {
               if (!var8) {
                  draw(var0, var1, var17, ready(var17, var1, var2, var3, var4, var5), false);
               } else {
                  for (int var18 = 4; var18 > var7; var18--) {
                     draw(var0, var1, var17, visible(var1, var18, var2, var3, var4, var5), false);
                  }

                  List<TerrainTiles.Key> var23 = visible(var1, var7, var2, var3, var4, var5);
                  if (!var17.source.offThread()) {
                     var23.removeIf(var0x -> !nearPlayer(var0x));
                  }

                  draw(var0, var1, var17, var23, true);
                  evict(var17);
                  if (!var17.broken) {
                     var23.sort(
                        Comparator.comparingDouble(
                           var4x -> Mth.square((var4x.tx + 0.5) * var4x.span() - var9) + Mth.square((var4x.tz + 0.5) * var4x.span() - var11)
                        )
                     );
                     request(var6, var17, var23, false);
                     int var19 = 0;

                     for (TerrainTiles.Key var21 : var23) {
                        TerrainTiles.Tile var22 = var17.tiles.get(var21);
                        if (var22 != null && var22.builtAt != 0L) {
                           var19++;
                        }
                     }

                     var13 += var23.size();
                     var14 += var19;
                     if (!var15.isEmpty()) {
                        var15.append(", ");
                     }

                     var15.append(var17.name).append(' ').append(var19).append('/').append(var23.size());
                  }
               }
            }
         }

         var0.disableScissor();
         progress = new TerrainTiles.Progress(var13, var14, var15.toString());
      }
   }

   private static boolean wanted(Minecraft var0, LocalPlayer var1) {
      boolean var2 = var0.screen != null && var0.screen.getClass().getName().startsWith("com.flpv.inbound.");
      if (var2 || --lookClock <= 0) {
         lookClock = 20;
         if (var2
            || !ClientFlights.all().isEmpty()
            || !ClientNuclear.detonations().isEmpty()
            || var1.getInventory().hasAnyMatching(var0x -> var0x.is((Item)ModItems.DESIGNATOR.get()))) {
            idleTicks = 0;
         }
      }

      if (idleTicks < 1200) {
         idleTicks++;
         return true;
      } else {
         if (level != null) {
            reset();
         }

         LoadedChunksTerrain.clearArrivals();
         return false;
      }
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      ClientLevel var1 = var0.level;
      LocalPlayer var2 = var0.player;
      if (var1 != null && var2 != null && wanted(var0, var2)) {
         if (var1 != level) {
            switchTo(var1);
         }

         pickFar();
         if (lodServerSupport) {
            LssTerrain.tick(var2.getX(), var2.getZ());
         }

         for (TerrainTiles.Layer var4 : layers) {
            collect(var4);
            if (live(var4)) {
               var4.source.tickNear(var2.getX(), var2.getZ());
            }

            if (var4.source.invalidated(var1)) {
               for (TerrainTiles.Tile var6 : var4.tiles.values()) {
                  var6.stale = true;
               }
            }

            if (var4.source.arrivals()) {
               var4.source.changes(var1, (var1x, var2x) -> arrived(var4, var1x, var2x));
            } else {
               var4.source.changes(var1, (var1x, var2x) -> changed(var4, var1x, var2x));
            }
         }

         if (++ticks % 10 == 0) {
            boolean var9 = shownAt != 0L && System.nanoTime() - shownAt < 500000000L;
            prefetching = prefetchWanted(
               (Boolean)InboundConfig.CLIENT.mapPrefetch.get(),
               opened,
               () -> var2.getInventory().items.stream().anyMatch(var0xx -> var0xx.is((Item)ModItems.DESIGNATOR.get()))
            );

            for (TerrainTiles.Layer var12 : layers) {
               if (!var12.broken) {
                  if (prefetching && live(var12)) {
                     List<TerrainTiles.Key> var14 = around(var2.getX(), var2.getZ());
                     if (!var12.source.offThread()) {
                        var14.removeIf(var0x -> !nearPlayer(var0x));
                     }

                     var12.prefetch = new HashSet<>(var14);
                     var12.prefetchOrder = var14;

                     for (TerrainTiles.Key var8 : var14) {
                        var12.tiles.computeIfAbsent(var8, TerrainTiles.Tile::new);
                     }

                     evict(var12);
                     if (var12.source.offThread() && !var9) {
                        request(var1, var12, var14, true);
                     }
                  } else {
                     var12.prefetch = Set.of();
                     var12.prefetchOrder = List.of();
                     dropPartial(var12);
                  }
               }
            }
         }

         if (prefetching) {
            long var10 = System.nanoTime() + 2000000L;

            for (TerrainTiles.Layer var15 : layers) {
               if (!var15.source.offThread() && !var15.broken) {
                  prefetchInGameThread(var15, true, () -> var15.source.open(var1), System::nanoTime, var10, var1x -> apply(var15, var1x, true));
               }
            }
         }
      }
   }

   static boolean prefetchWanted(boolean var0, boolean var1, BooleanSupplier var2) {
      return var0 && (var1 || var2.getAsBoolean());
   }

   static void prefetchInGameThread(
      TerrainTiles.Layer var0, boolean var1, Supplier<TerrainSource.Reader> var2, LongSupplier var3, long var4, Consumer<TerrainTiles.Built> var6
   ) {
      if (!var1) {
         dropPartial(var0);
      } else {
         if (var0.partial != null && !var0.prefetch.contains(var0.partial.key)) {
            dropPartial(var0);
         }

         if (var0.partial != null || (var0.partial = nextPartial(var0, var3.getAsLong())) != null) {
            TerrainSource.Reader var7 = (TerrainSource.Reader)var2.get();
            if (var7 != null) {
               TerrainSource.Reader var8 = var7;

               label103: {
                  label113: {
                     try {
                        while (true) {
                           if (var0.partial == null) {
                              break label113;
                           }

                           TerrainTiles.Partial var9 = var0.partial;
                           long var10 = var3.getAsLong();
                           int var12 = var9.key.tx * 64;
                           int var13 = var9.key.tz * 64;

                           boolean var14;
                           for (var14 = false; var9.next < 4096; var9.next++) {
                              if (var3.getAsLong() >= var4) {
                                 var14 = true;
                                 break;
                              }

                              int var15 = var9.next % 64;
                              int var16 = var9.next / 64;
                              TerrainSource.Column var17 = var7.column(var12 + var15, var13 + var16);
                              if (var17 != null) {
                                 var9.columns.set(var9.next, var17);
                              }
                           }

                           long var20 = var3.getAsLong();
                           var9.nanos += var20 - var10;
                           if (!var14) {
                              TerrainTiles.Tile var21 = var0.tiles.get(var9.key);
                              dropPartial(var0);
                              if (var21 != null && var21.builtAt <= var9.started) {
                                 var6.accept(new TerrainTiles.Built(var9.key, generation, var9.columns, var9.nanos));
                              }

                              if (var20 < var4 && (var0.partial = nextPartial(var0, var20)) != null) {
                                 continue;
                              }
                              break label103;
                           }
                           break;
                        }
                     } catch (Throwable var19) {
                        if (var7 != null) {
                           try {
                              var8.close();
                           } catch (Throwable var18) {
                              var19.addSuppressed(var18);
                           }
                        }

                        throw var19;
                     }

                     if (var7 != null) {
                        var7.close();
                     }

                     return;
                  }

                  if (var7 != null) {
                     var7.close();
                  }

                  return;
               }

               if (var7 != null) {
                  var7.close();
               }

               return;
            }
         }
      }
   }

   @Nullable
   private static TerrainTiles.Partial nextPartial(TerrainTiles.Layer var0, long var1) {
      for (TerrainTiles.Key var4 : var0.prefetchOrder) {
         TerrainTiles.Tile var5 = var0.tiles.get(var4);
         if (var5 != null && var5.buildingSince == 0L) {
            int var6 = urgency(false, var5.builtAt, var5.stale, var5.columns, var0.source.refreshNanos(), var1);
            if (var6 == 0 || var6 == 1 && (var5.columns == null || !var5.columns.complete())) {
               var5.stale = false;
               var5.buildingSince = var1;
               return new TerrainTiles.Partial(var4, var1);
            }
         }
      }

      return null;
   }

   private static void dropPartial(TerrainTiles.Layer var0) {
      TerrainTiles.Partial var1 = var0.partial;
      if (var1 != null) {
         var0.partial = null;
         TerrainTiles.Tile var2 = var0.tiles.get(var1.key);
         if (var2 != null && var2.buildingSince == var1.started) {
            var2.buildingSince = 0L;
         }
      }
   }

   public static void opened() {
      opened = true;
   }

   public static TerrainTiles.Progress progress() {
      return progress;
   }

   public static boolean farTerrain() {
      return far != null;
   }

   @Nullable
   public static String farPendingNote() {
      TerrainTiles.Layer var0 = far;
      return var0 != null && (var0.source.waiting() || var0.withData == 0 && var0.jobs > 0) ? var0.source.pendingNote() : null;
   }

   private static void pickFar() {
      far = pickFar(layers);
   }

   @Nullable
   static TerrainTiles.Layer pickFar(List<TerrainTiles.Layer> var0) {
      TerrainTiles.Layer var1 = null;

      for (TerrainTiles.Layer var3 : var0) {
         if (var3.far && var3.source.active()) {
            var1 = var3;
         }
      }

      return var1;
   }

   private static boolean live(TerrainTiles.Layer var0) {
      return !var0.far || var0 == far;
   }

   public static OptionalInt height(int var0, int var1) {
      return column(var0, var1, false);
   }

   public static OptionalInt waterDepth(int var0, int var1) {
      return column(var0, var1, true);
   }

   private static OptionalInt column(int var0, int var1, boolean var2) {
      for (int var3 = layers.size() - 1; var3 >= 0; var3--) {
         TerrainTiles.Layer var4 = layers.get(var3);
         if (live(var4)) {
            TerrainSource.Column var5 = var4.source.peek(var0, var1);
            if (var5 != null) {
               return OptionalInt.of(var2 ? var5.waterDepth() : var5.height());
            }

            Map var6 = var4.tiles;

            for (int var7 = 0; var7 <= 4; var7++) {
               int var8 = 64 << var7;
               TerrainTiles.Tile var9 = (TerrainTiles.Tile)var6.get(new TerrainTiles.Key(var7, Math.floorDiv(var0, var8), Math.floorDiv(var1, var8)));
               if (var9 != null && var9.columns != null) {
                  int var10 = Math.floorMod(var0, var8) >> var7;
                  int var11 = Math.floorMod(var1, var8) >> var7;
                  int var12 = var11 * 64 + var10;
                  if (var9.columns.has(var12)) {
                     return OptionalInt.of(var2 ? var9.columns.depth[var12] : var9.columns.height[var12]);
                  }
               }
            }
         }
      }

      return OptionalInt.empty();
   }

   public static int wet(int var0, int var1) {
      for (int var2 = layers.size() - 1; var2 >= 0; var2--) {
         TerrainTiles.Layer var3 = layers.get(var2);
         if (live(var3)) {
            TerrainSource.Column var4 = var3.source.peek(var0, var1);
            if (var4 != null) {
               return wetness(var4.color().id, var4.waterDepth());
            }

            Map var5 = var3.tiles;

            for (int var6 = 0; var6 <= 4; var6++) {
               int var7 = 64 << var6;
               TerrainTiles.Tile var8 = (TerrainTiles.Tile)var5.get(new TerrainTiles.Key(var6, Math.floorDiv(var0, var7), Math.floorDiv(var1, var7)));
               if (var8 != null && var8.columns != null) {
                  int var9 = Math.floorMod(var0, var7) >> var6;
                  int var10 = Math.floorMod(var1, var7) >> var6;
                  int var11 = var10 * 64 + var9;
                  if (var8.columns.has(var11)) {
                     return wetness(var8.columns.color[var11] & 63, var8.columns.depth[var11]);
                  }
               }
            }
         }
      }

      return -1;
   }

   private static int wetness(int var0, int var1) {
      return var1 <= 0 && var0 != MapColor.WATER.id && var0 != MapColor.ICE.id && var0 != MapColor.SNOW.id ? 0 : 1;
   }

   public static String stats() {
      StringBuilder var0 = new StringBuilder();
      long var1 = System.nanoTime();

      for (TerrainTiles.Layer var4 : layers) {
         long var5 = 0L;

         for (TerrainTiles.Tile var8 : var4.tiles.values()) {
            if (var8.buildingSince != 0L) {
               var5 = Math.max(var5, var1 - var8.buildingSince);
            }
         }

         if (!var0.isEmpty()) {
            var0.append("; ");
         }

         var0.append(
            String.format(
               Locale.ROOT,
               "%s: tiles %d, with terrain %d, avg %.0f ms, composed from smaller %d, in memory %d, building %d (longest %.1f s)",
               var4.name,
               var4.built,
               var4.withData,
               var4.built == 0 ? 0.0 : var4.buildNanos / 1000000.0 / var4.built,
               var4.composed,
               var4.tiles.size(),
               var4.jobs,
               var5 / 1.0E9
            )
         );
         String var9 = var4.source.describe();
         if (!var9.isEmpty()) {
            var0.append(", ").append(var9);
         }
      }

      return var0.toString();
   }

   public static void reset() {
      for (TerrainTiles.Layer var1 : layers) {
         for (TerrainTiles.Tile var3 : var1.tiles.values()) {
            release(var3);
         }

         var1.source.close();
      }

      layers = List.of();
      far = null;
      level = null;
      generation++;
      progress = new TerrainTiles.Progress(0, 0, "");
      opened = false;
      shownAt = 0L;
      prefetching = false;
      if (distantHorizons) {
         DistantHorizonsTerrain.clearChanges();
      }

      if (lodServerSupport) {
         LssTerrain.flush();
      }

      LoadedChunksTerrain.clearArrivals();
      if (executor != null) {
         executor.shutdown();
         executor = null;
      }
   }

   public static void init(IEventBus var0) {
      MinecraftForge.EVENT_BUS.addListener(LoadedChunksTerrain::onChunkLoad);
      if (ModList.get().isLoaded("lss")) {
         var0.<net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent>addListener(var0x -> subscribeLss());
      }

      if (ModList.get().isLoaded("voxy")) {
         var0.<net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent>addListener(var0x -> voxy = VoxyTerrain.init());
      }

      if (ModList.get().isLoaded("distanthorizons")) {
         try {
            distantHorizons = DistantHorizonsTerrain.supported();
            if (distantHorizons) {
               DistantHorizonsTerrain.subscribe();
            }
         } catch (LinkageError var2) {
            Inbound.LOG.warn("Distant Horizons: API differs from the one the mod was built for — far terrain on the map is off", var2);
            distantHorizons = false;
         }
      }
   }

   private static void subscribeLss() {
      try {
         LssTerrain.subscribe();
         lodServerSupport = true;
      } catch (LinkageError var1) {
         Inbound.LOG.warn("LOD Server Support: API differs from the one the mod was built for — far terrain from it is off ({})", var1.toString());
      }
   }

   private static void switchTo(ClientLevel var0) {
      reset();
      level = var0;
      layers = stack(
         distantHorizons ? new DistantHorizonsTerrain() : null,
         voxy ? new VoxyTerrain(var0) : null,
         lodServerSupport ? new LssTerrain(var0) : null,
         new LoadedChunksTerrain()
      );
      pickFar();
   }

   static List<TerrainTiles.Layer> stack(@Nullable TerrainSource var0, @Nullable TerrainSource var1, @Nullable TerrainSource var2, TerrainSource var3) {
      ArrayList var4 = new ArrayList(4);
      if (var0 != null) {
         var4.add(new TerrainTiles.Layer("dh", var0, true));
      }

      if (var1 != null) {
         var4.add(new TerrainTiles.Layer("voxy", var1, true));
      }

      if (var2 != null) {
         var4.add(new TerrainTiles.Layer("lss", var2, true));
      }

      var4.add(new TerrainTiles.Layer("chunks", var3));
      return List.copyOf(var4);
   }

   private static boolean nearPlayer(TerrainTiles.Key var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null) {
         return false;
      } else {
         int var2 = (var1.options.getEffectiveRenderDistance() + 1) * 16;
         int var3 = var0.span();
         double var4 = var1.player.getX();
         double var6 = var1.player.getZ();
         double var8 = (double)var0.tx * var3;
         double var10 = (double)var0.tz * var3;
         return var8 < var4 + var2 && var8 + var3 > var4 - var2 && var10 < var6 + var2 && var10 + var3 > var6 - var2;
      }
   }

   static List<TerrainTiles.Key> around(double var0, double var2) {
      int var4 = Math.floorDiv(Mth.floor(var0), 64);
      int var5 = Math.floorDiv(Mth.floor(var2), 64);
      byte var6 = 7;
      ArrayList<TerrainTiles.Key> var7 = new ArrayList<>((2 * var6 + 1) * (2 * var6 + 1));

      for (int var8 = var5 - var6; var8 <= var5 + var6; var8++) {
         for (int var9 = var4 - var6; var9 <= var4 + var6; var9++) {
            var7.add(new TerrainTiles.Key(0, var9, var8));
         }
      }

      var7.sort(Comparator.comparingInt(var2x -> Mth.square(var2x.tx - var4) + Mth.square(var2x.tz - var5)));
      return var7;
   }

   static int capacity(int var0, int var1) {
      int var2 = (Mth.ceil(var0 / 32.0) + 1) * (Mth.ceil(var1 / 32.0) + 1);
      return Math.max(768, 2 * var2 + Mth.square(15));
   }

   static int jobLimit(boolean var0, int var1) {
      return var0 ? 2 : Math.max(2, var1);
   }

   static List<TerrainTiles.Key> visible(MapProjection var0, int var1, int var2, int var3, int var4, int var5) {
      int var6 = 64 << var1;
      int var7 = Mth.floor(var0.worldX(var2) / var6);
      int var8 = Mth.floor(var0.worldX(var4) / var6);
      int var9 = Mth.floor(var0.worldZ(var3) / var6);
      int var10 = Mth.floor(var0.worldZ(var5) / var6);
      ArrayList var11 = new ArrayList((var8 - var7 + 1) * (var10 - var9 + 1));

      for (int var12 = var9; var12 <= var10; var12++) {
         for (int var13 = var7; var13 <= var8; var13++) {
            var11.add(new TerrainTiles.Key(var1, var13, var12));
         }
      }

      return var11;
   }

   private static List<TerrainTiles.Key> ready(TerrainTiles.Layer var0, MapProjection var1, int var2, int var3, int var4, int var5) {
      double var6 = var1.worldX(var2);
      double var8 = var1.worldX(var4);
      double var10 = var1.worldZ(var3);
      double var12 = var1.worldZ(var5);
      ArrayList var14 = new ArrayList();

      for (TerrainTiles.Key var16 : var0.tiles.keySet()) {
         double var17 = var16.span();
         if (var16.level == 4 && var16.tx * var17 < var8 && (var16.tx + 1) * var17 > var6 && var16.tz * var17 < var12 && (var16.tz + 1) * var17 > var10) {
            var14.add(var16);
         }
      }

      return var14;
   }

   private static void draw(GuiGraphics var0, MapProjection var1, TerrainTiles.Layer var2, List<TerrainTiles.Key> var3, boolean var4) {
      for (TerrainTiles.Key var6 : var3) {
         TerrainTiles.Tile var7 = var4 ? var2.tiles.computeIfAbsent(var6, TerrainTiles.Tile::new) : var2.tiles.get(var6);
         if (var7 != null) {
            var7.drawnFrame = frame;
            if (var7.id != null) {
               int var8 = var6.span();
               float var9 = (float)(var1.ox() + ((double)var6.tx * var8 - var1.cx()) * var1.k());
               float var10 = (float)(var1.oy() + ((double)var6.tz * var8 - var1.cz()) * var1.k());
               float var11 = (float)(var8 * var1.k() / 64.0);
               var0.pose().pushPose();
               var0.pose().translate(var9, var10, 0.0F);
               var0.pose().scale(var11, var11, 1.0F);
               var0.blit(var7.id, 0, 0, 0.0F, 0.0F, 64, 64, 64, 64);
               var0.pose().popPose();
            }
         }
      }
   }

   static int urgency(boolean var0, long var1, boolean var3, @Nullable TerrainTiles.Columns var4, long var5, long var7) {
      if (var0) {
         return -1;
      } else if (var1 != 0L && !var3) {
         long var9 = var4 != null && !var4.empty() ? (var4.complete() ? var5 : 30000000000L) : 5000000000L;
         return var7 - var1 >= var9 ? 1 : -1;
      } else {
         return 0;
      }
   }

   private static void request(ClientLevel var0, TerrainTiles.Layer var1, List<TerrainTiles.Key> var2, boolean var3) {
      TerrainSource var4 = var1.source;
      long var5 = System.nanoTime();
      long var7 = var5 + 3000000L;
      int var9 = var4.offThread() ? jobLimit(var3, var4.parallelism()) : 0;
      ArrayList<TerrainTiles.Tile> var10 = new ArrayList<>();
      ArrayList<TerrainTiles.Tile> var11 = new ArrayList<>();

      for (TerrainTiles.Key var13 : var2) {
         TerrainTiles.Tile var14 = var1.tiles.get(var13);
         if (var14 != null) {
            if (var14.buildingSince != 0L) {
               stalled(var1, var14, var5);
            } else {
               int var15 = urgency(false, var14.builtAt, var14.stale, var14.columns, var4.refreshNanos(), var5);
               if (var15 == 0) {
                  var10.add(var14);
               } else if (var15 == 1 && (!var3 || var14.columns == null || !var14.columns.complete())) {
                  var11.add(var14);
               }
            }
         }
      }

      var10.addAll(var11);
      HashSet<TerrainTiles.Key> var25 = new HashSet<>();

      for (TerrainTiles.Tile var28 : var10) {
         var25.add(var28.key);
      }

      TerrainSource.Reader var27 = null;

      try {
         for (int var29 = 0; var29 < var10.size(); var29++) {
            TerrainTiles.Tile var30 = (TerrainTiles.Tile)var10.get(var29);
            if (System.nanoTime() > var7) {
               return;
            }

            if (var30.buildingSince == 0L) {
               TerrainTiles.Tile[] var16 = kidsOf(var1, var30.key);
               switch (kids(var16, var4.refreshNanos(), var5)) {
                  case READY:
                     TerrainTiles.Columns var17 = new TerrainTiles.Columns();

                     for (int var32 = 0; var32 < 4; var32++) {
                        var17.putQuarter(var32, var16[var32].columns);
                     }

                     var30.stale = false;
                     var1.composed++;
                     apply(var1, new TerrainTiles.Built(var30.key, generation, var17, 0L), false);
                     break;
                  case REFRESHING:
                     for (TerrainTiles.Tile var21 : var16) {
                        if (var21.buildingSince == 0L
                           && urgency(false, var21.builtAt, var21.stale, var21.columns, var4.refreshNanos(), var5) >= 0
                           && var25.add(var21.key)) {
                           var10.add(var21);
                        }
                     }
                     break;
                  case ABSENT:
                  default:
                     if (var4.offThread()) {
                        if (var1.jobs < var9) {
                           TerrainSource.Reader var18 = var4.open(var0, var30.key.level);
                           if (var18 == null) {
                              return;
                           }

                           var30.buildingSince = var5;
                           var30.stale = false;
                           var1.jobs++;
                           int var19 = generation;
                           TerrainTiles.Key var20 = var30.key;
                           executor().execute(() -> buildOffThread(var1, var20, var19, var18, () -> var19 != generation));
                        }
                     } else {
                        if (var27 == null) {
                           var27 = var4.open(var0);
                        }

                        if (var27 == null) {
                           return;
                        }

                        var30.stale = false;
                        apply(var1, build(var30.key, generation, var27, () -> false), true);
                     }
               }
            }
         }
      } finally {
         if (var27 != null) {
            var27.close();
         }
      }
   }

   @Nullable
   private static TerrainTiles.Tile[] kidsOf(TerrainTiles.Layer var0, TerrainTiles.Key var1) {
      if (var1.level == 0) {
         return null;
      } else {
         TerrainTiles.Tile[] var2 = new TerrainTiles.Tile[4];

         for (int var3 = 0; var3 < 4; var3++) {
            var2[var3] = var0.tiles.get(new TerrainTiles.Key(var1.level - 1, var1.tx * 2 + (var3 & 1), var1.tz * 2 + (var3 >> 1)));
         }

         return var2;
      }
   }

   static TerrainTiles.Kids kids(@Nullable TerrainTiles.Tile[] var0, long var1, long var3) {
      if (var0 == null) {
         return TerrainTiles.Kids.ABSENT;
      } else {
         boolean var5 = false;

         for (TerrainTiles.Tile var9 : var0) {
            if (var9 == null) {
               return TerrainTiles.Kids.ABSENT;
            }

            if (var9.buildingSince != 0L) {
               var5 = true;
            } else {
               if (var9.columns == null) {
                  return TerrainTiles.Kids.ABSENT;
               }

               if (urgency(false, var9.builtAt, var9.stale, var9.columns, var1, var3) >= 0) {
                  var5 = true;
               }
            }
         }

         return var5 ? TerrainTiles.Kids.REFRESHING : TerrainTiles.Kids.READY;
      }
   }

   static TerrainTiles.Columns compose(TerrainTiles.Columns[] var0) {
      TerrainTiles.Columns var1 = new TerrainTiles.Columns();

      for (int var2 = 0; var2 < 4; var2++) {
         var1.putQuarter(var2, var0[var2]);
      }

      return var1;
   }

   static void buildOffThread(TerrainTiles.Layer var0, TerrainTiles.Key var1, int var2, TerrainSource.Reader var3, BooleanSupplier var4) {
      TerrainTiles.Built var5 = TerrainTiles.Built.failed(var1, var2);

      try {
         TerrainSource.Reader var6 = var3;

         try {
            var5 = build(var1, var2, var3, var4);
         } catch (Throwable var16) {
            if (var3 != null) {
               try {
                  var6.close();
               } catch (Throwable var15) {
                  var16.addSuppressed(var15);
               }
            }

            throw var16;
         }

         if (var3 != null) {
            var3.close();
         }
      } catch (RuntimeException var17) {
         Inbound.LOG.warn("Map: tile {} ({}) not built", new Object[]{var1, var0.name, var17});
      } catch (LinkageError var18) {
         Inbound.LOG.error("Map: source {} is incompatible, terrain from it is off", var0.name, var18);
         var0.broken = true;
      } finally {
         var0.done.add(var5);
      }
   }

   private static void stalled(TerrainTiles.Layer var0, TerrainTiles.Tile var1, long var2) {
      if (!var0.stallLogged && var2 - var1.buildingSince >= 30000000000L) {
         var0.stallLogged = true;
         Inbound.LOG
            .warn(
               "Map: source {} has not delivered tile {} for over {} s — far terrain will appear when it answers; {}",
               new Object[]{var0.name, var1.key, 30L, stats()}
            );
      }
   }

   private static void collect(TerrainTiles.Layer var0) {
      TerrainTiles.Built var1;
      while ((var1 = var0.done.poll()) != null) {
         if (var1.generation == generation) {
            var0.jobs--;
            apply(var0, var1, true);
         }
      }
   }

   static void changed(TerrainTiles.Layer var0, int var1, int var2) {
      for (int var3 = 0; var3 <= 4; var3++) {
         int var4 = 64 << var3;
         TerrainTiles.Tile var5 = var0.tiles.get(new TerrainTiles.Key(var3, Math.floorDiv(var1 * 16, var4), Math.floorDiv(var2 * 16, var4)));
         if (var5 != null) {
            var5.stale = true;
         }
      }
   }

   static void arrived(TerrainTiles.Layer var0, int var1, int var2) {
      for (int var3 = 0; var3 <= 4; var3++) {
         int var4 = 64 << var3;
         TerrainTiles.Tile var5 = var0.tiles.get(new TerrainTiles.Key(var3, Math.floorDiv(var1 * 16, var4), Math.floorDiv(var2 * 16, var4)));
         if (var5 != null && (var5.buildingSince != 0L || var5.builtAt != 0L && (var5.columns == null || !var5.columns.complete()))) {
            var5.stale = true;
         }
      }
   }

   private static void apply(TerrainTiles.Layer var0, TerrainTiles.Built var1, boolean var2) {
      TerrainTiles.Tile var3 = var0.tiles.get(var1.key);
      if (var3 != null) {
         var3.buildingSince = 0L;
         var3.builtAt = System.nanoTime();
         TerrainTiles.Columns var4 = var1.columns;
         if (var2) {
            var0.built++;
            var0.buildNanos = var0.buildNanos + var1.nanos;
            if (var4 != null && !var4.empty()) {
               var0.withData++;
            }

            if (var4 != null && !var4.empty() && !var0.firstLogged) {
               var0.firstLogged = true;
               Inbound.LOG.info("Map: first tile with terrain from {} — {} in {} ms; {}", new Object[]{var0.name, var1.key, var1.nanos / 1000000L, stats()});
            }
         }

         if (var4 != null) {
            var3.columns = var4;
            repaint(var0, var3);
            propagate(var0, var3);
         }
      }
   }

   private static void propagate(TerrainTiles.Layer var0, TerrainTiles.Tile var1) {
      TerrainTiles.Tile var3 = var1;

      while (var3.key.level < 4) {
         TerrainTiles.Tile var2 = var0.tiles.get(var3.key.parent());
         if (var2 == null || var2.columns == null || var2.buildingSince != 0L || var3.columns == null) {
            return;
         }

         var2.columns.putQuarter(Math.floorMod(var3.key.tz, 2) << 1 | Math.floorMod(var3.key.tx, 2), var3.columns);
         repaint(var0, var2);
         var3 = var2;
      }
   }

   private static void repaint(TerrainTiles.Layer var0, TerrainTiles.Tile var1) {
      upload(var0, var1);
      TerrainTiles.Tile var2 = var0.tiles.get(new TerrainTiles.Key(var1.key.level, var1.key.tx, var1.key.tz + 1));
      if (var2 != null && var2.columns != null) {
         upload(var0, var2);
      }
   }

   private static void upload(TerrainTiles.Layer var0, TerrainTiles.Tile var1) {
      if (var1.columns != null) {
         TerrainTiles.Tile var2 = var0.tiles.get(new TerrainTiles.Key(var1.key.level, var1.key.tx, var1.key.tz - 1));
         int[] var3 = paint(var1.columns, var1.key.level, var2 == null ? null : var2.columns);
         if (var1.texture == null) {
            var1.texture = new DynamicTexture(64, 64, false);
            var1.id = Inbound.id("map/" + var0.name + "/" + var1.key.level + "/" + var1.key.tx + "/" + var1.key.tz);
            Minecraft.getInstance().getTextureManager().register(var1.id, var1.texture);
         }

         NativeImage var4 = var1.texture.getPixels();
         if (var4 != null) {
            for (int var5 = 0; var5 < 64; var5++) {
               for (int var6 = 0; var6 < 64; var6++) {
                  var4.setPixelRGBA(var6, var5, var3[var5 * 64 + var6]);
               }
            }

            var1.texture.upload();
         }
      }
   }

   private static void evict(TerrainTiles.Layer var0) {
      Iterator var1 = var0.tiles.values().iterator();

      while (var0.tiles.size() > capacity && var1.hasNext()) {
         TerrainTiles.Tile var2 = (TerrainTiles.Tile)var1.next();
         if (var2.buildingSince == 0L && var2.drawnFrame != frame && !var0.prefetch.contains(var2.key)) {
            release(var2);
            var1.remove();
         }
      }
   }

   private static void release(TerrainTiles.Tile var0) {
      if (var0.id != null) {
         Minecraft.getInstance().getTextureManager().release(var0.id);
      }

      var0.texture = null;
      var0.id = null;
   }

   private static ExecutorService executor() {
      if (executor == null) {
         int var0 = Runtime.getRuntime().availableProcessors();
         ThreadPoolExecutor var1 = new ThreadPoolExecutor(
            var0,
            var0,
            30L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(),
            new ThreadFactoryBuilder().setNameFormat("Inbound map %d").setDaemon(true).setPriority(1).build()
         );
         var1.allowCoreThreadTimeOut(true);
         executor = var1;
      }

      return executor;
   }

   private static TerrainTiles.Built build(TerrainTiles.Key var0, int var1, TerrainSource.Reader var2, BooleanSupplier var3) {
      long var4 = System.nanoTime();
      int var6 = 1 << var0.level;
      int var7 = var0.span();
      int var8 = var6 / 2;
      int var9 = var0.tx * var7 + var8;
      int var10 = var0.tz * var7 + var8;
      TerrainTiles.Columns var11 = new TerrainTiles.Columns();

      for (int var12 = 0; var12 < 64; var12++) {
         for (int var13 = 0; var13 < 64; var13++) {
            if (var3.getAsBoolean()) {
               return TerrainTiles.Built.failed(var0, var1);
            }

            TerrainSource.Column var14 = var2.column(var9 + var13 * var6, var10 + var12 * var6);
            if (var14 != null) {
               var11.set(var12 * 64 + var13, var14);
            }
         }
      }

      return new TerrainTiles.Built(var0, var1, var11, System.nanoTime() - var4);
   }

   static int[] paint(TerrainTiles.Columns var0, int var1, @Nullable TerrainTiles.Columns var2) {
      int var3 = 1 << var1;
      int[] var4 = new int[4096];

      for (int var5 = 0; var5 < 64; var5++) {
         for (int var6 = 0; var6 < 64; var6++) {
            int var7 = var5 * 64 + var6;
            if (var0.has(var7)) {
               short var8 = var0.height[var7];
               int var9;
               if (var5 > 0) {
                  var9 = var0.has(var7 - 64) ? var0.height[var7 - 64] : Integer.MIN_VALUE;
               } else if (var2 != null && var2.has(var7 + 4032)) {
                  var9 = var2.height[var7 + 4032];
               } else {
                  var9 = var0.has(var7 + 64) ? 2 * var8 - var0.height[var7 + 64] : Integer.MIN_VALUE;
               }

               var4[var7] = MapColor.byId(var0.color[var7] & 63).calculateRGBColor(shade(var8, var0.depth[var7], var9, var3, var6 + var5));
            }
         }
      }

      return var4;
   }

   static Brightness shade(int var0, int var1, int var2, int var3, int var4) {
      double var5 = var4 & 1;
      if (var1 > 0) {
         double var9 = var1 * 0.1 + var5 * 0.2;
         return var9 < 0.5 ? Brightness.HIGH : (var9 > 0.9 ? Brightness.LOW : Brightness.NORMAL);
      } else if (var2 == Integer.MIN_VALUE) {
         return Brightness.NORMAL;
      } else {
         double var7 = (var0 - var2) * 4.0 / (var3 + 4) + (var5 - 0.5) * 0.4;
         return var7 > 0.6 ? Brightness.HIGH : (var7 < -0.6 ? Brightness.LOW : Brightness.NORMAL);
      }
   }

   record Built(TerrainTiles.Key key, int generation, @Nullable TerrainTiles.Columns columns, long nanos) {
      static TerrainTiles.Built failed(TerrainTiles.Key var0, int var1) {
         return new TerrainTiles.Built(var0, var1, (TerrainTiles.Columns)null, 0L);
      }
   }

   static final class Columns {
      static final short NONE = -32768;
      final short[] height = new short[4096];
      final byte[] color = new byte[4096];
      final byte[] depth = new byte[4096];
      int filled;

      Columns() {
         Arrays.fill(this.height, (short)-32768);
      }

      boolean has(int var1) {
         return this.height[var1] != -32768;
      }

      void set(int var1, TerrainSource.Column var2) {
         this.height[var1] = (short)Mth.clamp(var2.height(), -32767, 32767);
         this.color[var1] = (byte)var2.color().id;
         this.depth[var1] = (byte)Math.min(var2.waterDepth(), 127);
         this.filled++;
      }

      void copy(int var1, TerrainTiles.Columns var2, int var3) {
         if (this.has(var1)) {
            this.filled--;
         }

         this.height[var1] = var2.height[var3];
         this.color[var1] = var2.color[var3];
         this.depth[var1] = var2.depth[var3];
         if (this.has(var1)) {
            this.filled++;
         }
      }

      void putQuarter(int var1, TerrainTiles.Columns var2) {
         byte var3 = 32;
         int var4 = (var1 & 1) * var3;
         int var5 = (var1 >> 1) * var3;

         for (int var6 = 0; var6 < var3; var6++) {
            for (int var7 = 0; var7 < var3; var7++) {
               this.copy((var5 + var6) * 64 + var4 + var7, var2, (2 * var6 + 1) * 64 + 2 * var7 + 1);
            }
         }
      }

      boolean empty() {
         return this.filled == 0;
      }

      boolean complete() {
         return this.filled == 4096;
      }
   }

   record Key(int level, int tx, int tz) {
      int span() {
         return 64 << this.level;
      }

      TerrainTiles.Key parent() {
         return new TerrainTiles.Key(this.level + 1, Math.floorDiv(this.tx, 2), Math.floorDiv(this.tz, 2));
      }
   }

   static enum Kids {
      READY,
      REFRESHING,
      ABSENT;
   }

   static final class Layer {
      final String name;
      final TerrainSource source;
      final Map<TerrainTiles.Key, TerrainTiles.Tile> tiles = new LinkedHashMap<>(256, 0.75F, true);
      final Queue<TerrainTiles.Built> done = new ConcurrentLinkedQueue<>();
      Set<TerrainTiles.Key> prefetch = Set.of();
      List<TerrainTiles.Key> prefetchOrder = List.of();
      @Nullable
      TerrainTiles.Partial partial;
      int jobs;
      boolean stallLogged;
      boolean firstLogged;
      volatile boolean broken;
      final boolean far;
      int built;
      int withData;
      int composed;
      long buildNanos;

      Layer(String var1, TerrainSource var2) {
         this(var1, var2, false);
      }

      Layer(String var1, TerrainSource var2, boolean var3) {
         this.name = var1;
         this.source = var2;
         this.far = var3;
      }
   }

   static final class Partial {
      final TerrainTiles.Key key;
      final long started;
      final TerrainTiles.Columns columns = new TerrainTiles.Columns();
      int next;
      long nanos;

      Partial(TerrainTiles.Key var1, long var2) {
         this.key = var1;
         this.started = var2;
      }
   }

   public record Progress(int visible, int ready, String layers) {
      public boolean done() {
         return this.ready >= this.visible;
      }
   }

   static final class Tile {
      final TerrainTiles.Key key;
      @Nullable
      DynamicTexture texture;
      @Nullable
      ResourceLocation id;
      @Nullable
      TerrainTiles.Columns columns;
      long builtAt;
      long drawnFrame;
      long buildingSince;
      boolean stale;

      Tile(TerrainTiles.Key var1) {
         this.key = var1;
      }
   }
}
