package com.flpv.schematic;

import com.flpv.FLPV;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVBuilder {
   public static final int MAX_PER_JOB_TICK = 96;
   public static final int MAX_PER_TICK = 240;
   private static final int SAVE_EVERY_TICKS = 100;
   private static final int PLACE_FLAGS = 50;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final List<FLPVBuildJob> JOBS = new ArrayList<>();
   private static int nextId = 1;
   private static boolean loaded = false;
   private static boolean dirty = false;
   private static int tickCounter = 0;
   private static int lastTickPlaced = 0;
   private static int maxTickPlaced = 0;

   private FLPVBuilder() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("build_jobs.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = file();
            Files.createDirectories(var0.getParent());
            if (!Files.exists(var0)) {
               return;
            }

            try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
               FLPVBuilder.FileState var2 = (FLPVBuilder.FileState)GSON.fromJson(var1, FLPVBuilder.FileState.class);
               if (var2 != null) {
                  nextId = Math.max(1, var2.nextId);
                  if (var2.jobs != null) {
                     JOBS.addAll(var2.jobs);
                  }
               }
            }
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to load build_jobs.json", var6);
         }
      }
   }

   private static synchronized void save() {
      try {
         Path var0 = file();
         Files.createDirectories(var0.getParent());
         FLPVBuilder.FileState var1 = new FLPVBuilder.FileState();
         var1.nextId = nextId;
         var1.jobs = new ArrayList<>(JOBS);
         Path var2 = var0.resolveSibling("build_jobs.json.tmp");

         try (BufferedWriter var3 = Files.newBufferedWriter(var2, StandardCharsets.UTF_8)) {
            GSON.toJson(var1, var3);
         }

         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         dirty = false;
      } catch (Exception var8) {
         FLPV.LOGGER.error("Failed to save build_jobs.json", var8);
      }
   }

   public static synchronized List<FLPVBuildJob> jobs() {
      ensureLoaded();
      return new ArrayList<>(JOBS);
   }

   public static synchronized FLPVBuildJob find(int var0) {
      ensureLoaded();

      for (FLPVBuildJob var2 : JOBS) {
         if (var2.id == var0) {
            return var2;
         }
      }

      return null;
   }

   public static synchronized FLPVBuildJob start(ServerLevel var0, String var1, BlockPos var2, int var3, boolean var4, long var5, String var7) {
      ensureLoaded();
      FLPVSchematic var8 = FLPVSchematicStore.get(var1);
      if (var8 == null) {
         return null;
      } else {
         FLPVBuildJob var9 = new FLPVBuildJob();
         var9.id = nextId++;
         var9.dim = var0.dimension().location().toString();
         var9.ox = var2.getX();
         var9.oy = var2.getY();
         var9.oz = var2.getZ();
         var9.schematic = var1;
         var9.rotation = (var3 % 4 + 4) % 4;
         var9.mirror = var4;
         var9.startMs = System.currentTimeMillis();
         var9.durationMs = Math.max(0L, var5);
         var9.tag = var7 == null ? "" : var7;
         resolve(var9);
         JOBS.add(var9);
         forceChunks(var0, var9, true);
         save();
         return var9;
      }
   }

   public static synchronized boolean startDemolish(FLPVBuildJob var0, long var1, float var3) {
      if (var0 != null && resolve(var0)) {
         var0.mode = "DEMOLISH";
         var0.keepFraction = Math.max(0.0F, Math.min(1.0F, var3));
         var0.finished = false;
         var0.placed = var0.order.length;
         var0.startMs = System.currentTimeMillis();
         var0.durationMs = Math.max(0L, var1);
         var0.forced = false;
         dirty = true;
         return true;
      } else {
         return false;
      }
   }

   public static synchronized boolean restartBuild(FLPVBuildJob var0, long var1) {
      if (var0 != null && resolve(var0)) {
         var0.mode = "BUILD";
         var0.finished = false;
         var0.placed = 0;
         var0.startMs = System.currentTimeMillis();
         var0.durationMs = Math.max(0L, var1);
         var0.forced = false;
         dirty = true;
         return true;
      } else {
         return false;
      }
   }

   public static synchronized int[] countMissing(ServerLevel var0, FLPVBuildJob var1) {
      if (var0 != null && var1 != null && resolve(var1)) {
         FLPVSchematic var2 = var1.resolved;
         int var3 = 0;
         MutableBlockPos var4 = new MutableBlockPos();

         for (int var8 : var1.order) {
            var4.set(var1.ox + var2.xOf(var8), var1.oy + var2.yOf(var8), var1.oz + var2.zOf(var8));
            if (var0.hasChunkAt(var4)) {
               BlockState var9 = var0.getBlockState(var4);
               if (var9.isAir() || var9.getBlock() instanceof LiquidBlock && !(var2.state(var8).getBlock() instanceof LiquidBlock)) {
                  var3++;
               }
            }
         }

         return new int[]{var3, var1.order.length};
      } else {
         return new int[]{0, 0};
      }
   }

   public static synchronized boolean ownsBlock(FLPVBuildJob var0, BlockPos var1) {
      if (var0 != null && resolve(var0)) {
         FLPVSchematic var2 = var0.resolved;
         int var3 = var1.getX() - var0.ox;
         int var4 = var1.getY() - var0.oy;
         int var5 = var1.getZ() - var0.oz;
         return var3 >= 0 && var4 >= 0 && var5 >= 0 && var3 < var2.sizeX && var4 < var2.sizeY && var5 < var2.sizeZ
            ? !var2.stateAt(var3, var4, var5).isAir()
            : false;
      } else {
         return false;
      }
   }

   public static synchronized void setFraction(FLPVBuildJob var0, float var1) {
      var0.startMs = System.currentTimeMillis() - (long)(Math.max(0.0F, Math.min(1.0F, var1)) * (float)var0.durationMs);
      dirty = true;
   }

   public static synchronized void speedUp(FLPVBuildJob var0, long var1) {
      var0.startMs = var0.startMs - Math.max(0L, var1);
      dirty = true;
   }

   public static synchronized boolean cancel(MinecraftServer var0, int var1) {
      ensureLoaded();
      FLPVBuildJob var2 = find(var1);
      if (var2 == null) {
         return false;
      } else {
         ServerLevel var3 = levelOf(var0, var2);
         if (var3 != null) {
            forceChunks(var3, var2, false);
         }

         JOBS.remove(var2);
         save();
         return true;
      }
   }

   public static synchronized int cancelAll(MinecraftServer var0) {
      ensureLoaded();
      int var1 = JOBS.size();

      for (FLPVBuildJob var3 : new ArrayList<>(JOBS)) {
         ServerLevel var4 = levelOf(var0, var3);
         if (var4 != null) {
            forceChunks(var4, var3, false);
         }
      }

      JOBS.clear();
      save();
      return var1;
   }

   public static synchronized void forgetFinished() {
      ensureLoaded();
      if (JOBS.removeIf(var0 -> var0.finished)) {
         save();
      }
   }

   public static synchronized int lastTickPlaced() {
      return lastTickPlaced;
   }

   public static synchronized int maxTickPlaced() {
      return maxTickPlaced;
   }

   public static synchronized void resetStats() {
      lastTickPlaced = 0;
      maxTickPlaced = 0;
   }

   public static synchronized void reloadFromDisk() {
      JOBS.clear();
      nextId = 1;
      loaded = false;
      ensureLoaded();
   }

   private static ServerLevel levelOf(MinecraftServer var0, FLPVBuildJob var1) {
      ResourceKey var2 = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var1.dim));
      return var0.getLevel(var2);
   }

   private static boolean resolve(FLPVBuildJob var0) {
      if (var0.resolved != null && var0.order != null) {
         return true;
      } else {
         FLPVSchematic var1 = FLPVSchematicStore.get(var0.schematic);
         if (var1 == null) {
            return false;
         } else {
            var0.resolved = var1.transformed(FLPVSchematic.rotationOf(var0.rotation), var0.mirror ? Mirror.LEFT_RIGHT : Mirror.NONE);
            var0.order = var0.resolved.buildOrder();
            var0.placed = Math.min(var0.placed, var0.order.length);
            return true;
         }
      }
   }

   private static void forceChunks(ServerLevel var0, FLPVBuildJob var1, boolean var2) {
      if (var1.resolved != null) {
         int var3 = Math.floorDiv(var1.ox, 16);
         int var4 = Math.floorDiv(var1.ox + var1.resolved.sizeX - 1, 16);
         int var5 = Math.floorDiv(var1.oz, 16);
         int var6 = Math.floorDiv(var1.oz + var1.resolved.sizeZ - 1, 16);

         for (int var7 = var3; var7 <= var4; var7++) {
            for (int var8 = var5; var8 <= var6; var8++) {
               var0.setChunkForced(var7, var8, var2);
            }
         }

         var1.forced = var2;
      }
   }

   private static void place(ServerLevel var0, FLPVBuildJob var1, int var2) {
      FLPVSchematic var3 = var1.resolved;
      int var4 = var3.xOf(var2);
      int var5 = var3.yOf(var2);
      int var6 = var3.zOf(var2);
      BlockPos var7 = new BlockPos(var1.ox + var4, var1.oy + var5, var1.oz + var6);
      if (var0.isInWorldBounds(var7)) {
         BlockState var8 = var3.state(var2);
         var0.setBlock(var7, var8, 50);
         CompoundTag var9 = var3.blockEntityAt(var4, var5, var6);
         if (var9 != null) {
            BlockEntity var10 = var0.getBlockEntity(var7);
            if (var10 != null) {
               CompoundTag var11 = var9.copy();
               var11.putInt("x", var7.getX());
               var11.putInt("y", var7.getY());
               var11.putInt("z", var7.getZ());
               var10.load(var11);
               var10.setChanged();
            }
         }
      }
   }

   private static boolean keepsStanding(FLPVBuildJob var0, int var1) {
      if (var0.keepFraction <= 0.0F) {
         return false;
      } else {
         int var2 = var1 * -1640531535;
         var2 ^= var2 >>> 15;
         var2 *= -2048144789;
         var2 ^= var2 >>> 13;
         return (var2 & 65535) / 65536.0F < var0.keepFraction;
      }
   }

   public static synchronized void step(MinecraftServer var0) {
      ensureLoaded();
      long var1 = System.currentTimeMillis();
      int var3 = 240;
      int var4 = 0;

      for (FLPVBuildJob var6 : JOBS) {
         if (!var6.finished) {
            ServerLevel var7 = levelOf(var0, var6);
            if (var7 != null) {
               if (!resolve(var6)) {
                  if (!var6.brokenLogged) {
                     var6.brokenLogged = true;
                     FLPV.LOGGER.error("[Build] job {}: schematic '{}' is missing or broken, the job waits", var6.id, var6.schematic);
                  }
               } else {
                  if (!var6.forced) {
                     forceChunks(var7, var6, true);
                  }

                  int var8 = var6.order.length;
                  if (var6.demolishing()) {
                     float var15 = var6.fraction(var1);
                     int var16 = var15 >= 1.0F ? 0 : (int)((1.0F - var15) * var8);
                     int var17 = Math.min(Math.min(96, var6.placed - var16), var3);

                     int var18;
                     for (var18 = 0; var18 < var17; var18++) {
                        int var19 = var6.order[var6.placed - 1];
                        BlockPos var14 = new BlockPos(
                           var6.ox + var6.resolved.xOf(var19), var6.oy + var6.resolved.yOf(var19), var6.oz + var6.resolved.zOf(var19)
                        );
                        if (!var7.hasChunkAt(var14)) {
                           break;
                        }

                        if (!keepsStanding(var6, var19)) {
                           var7.setBlock(var14, Blocks.AIR.defaultBlockState(), 50);
                        }

                        var6.placed--;
                     }

                     if (var18 > 0) {
                        var3 -= var18;
                        var4 += var18;
                        dirty = true;
                     }

                     if (var6.placed <= 0) {
                        var6.finished = true;
                        forceChunks(var7, var6, false);
                        dirty = true;
                     }

                     if (var3 <= 0) {
                        break;
                     }
                  } else {
                     int var9 = var6.fraction(var1) >= 1.0F ? var8 : (int)(var6.fraction(var1) * var8);
                     int var10 = Math.min(Math.min(96, var9 - var6.placed), var3);

                     int var11;
                     for (var11 = 0; var11 < var10; var11++) {
                        int var12 = var6.order[var6.placed];
                        BlockPos var13 = new BlockPos(
                           var6.ox + var6.resolved.xOf(var12), var6.oy + var6.resolved.yOf(var12), var6.oz + var6.resolved.zOf(var12)
                        );
                        if (!var7.hasChunkAt(var13)) {
                           break;
                        }

                        place(var7, var6, var12);
                        var6.placed++;
                     }

                     if (var11 > 0) {
                        var3 -= var11;
                        var4 += var11;
                        dirty = true;
                     }

                     if (var6.placed >= var8) {
                        var6.finished = true;
                        forceChunks(var7, var6, false);
                        dirty = true;
                        FLPV.LOGGER.info("[Build] job {} ({}) is finished: {} blocks", new Object[]{var6.id, var6.schematic, var8});
                     }

                     if (var3 <= 0) {
                        break;
                     }
                  }
               }
            }
         }
      }

      lastTickPlaced = var4;
      maxTickPlaced = Math.max(maxTickPlaced, var4);
      if (dirty && ++tickCounter >= 100) {
         tickCounter = 0;
         save();
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         step(var0.getServer());
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVBuilder.class) {
         if (loaded) {
            save();
         }
      }
   }

   private static final class FileState {
      int nextId = 1;
      List<FLPVBuildJob> jobs = new ArrayList<>();
   }
}
