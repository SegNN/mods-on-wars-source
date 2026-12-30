package com.flpv.industry;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.economy.FLPVTrophies;
import com.flpv.server.admin.FLPVActionLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVBridges {
   public static final String ROW_PREFIX = "bridge:";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static FLPVBridges.FileState state;
   private static final Map<String, FLPVBridges.Snap> SNAPS = new HashMap<>();
   private static volatile List<FLPVBridges.Box> boxes = List.of();
   private static FLPVBridges.Bridge[] order = new FLPVBridges.Bridge[0];
   private static boolean dirty;
   private static long lastSaveMs;
   private static int checkBridge;

   private FLPVBridges() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("bridges.json");
   }

   private static Path snapFile(String var0) {
      return FLPVJson.dir().resolve("bridge_snapshots").resolve(var0.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_") + ".dat");
   }

   private static synchronized FLPVBridges.FileState st() {
      if (state == null) {
         FLPVBridges.FileState var0 = null;

         try {
            Path var1 = file();
            if (Files.exists(var1)) {
               try (BufferedReader var2 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
                  var0 = (FLPVBridges.FileState)GSON.fromJson(var2, FLPVBridges.FileState.class);
               }
            }
         } catch (Exception var7) {
            FLPV.LOGGER.error("Failed to load bridges.json", var7);
         }

         state = var0 == null ? new FLPVBridges.FileState() : var0;
         if (state.config == null) {
            state.config = new FLPVBridges.Config();
         }

         if (state.bridges == null) {
            state.bridges = new LinkedHashMap<>();
         }

         rebuild();
      }

      return state;
   }

   private static void rebuild() {
      ArrayList var0 = new ArrayList();

      for (FLPVBridges.Bridge var2 : state.bridges.values()) {
         var0.add(new FLPVBridges.Box(var2.dim, var2.minX, var2.minY, var2.minZ, var2.maxX, var2.maxY, var2.maxZ));
      }

      boxes = List.copyOf(var0);
      order = state.bridges.values().toArray(new FLPVBridges.Bridge[0]);
   }

   private static synchronized void save() {
      try {
         for (FLPVBridges.Bridge var1 : st().bridges.values()) {
            FLPVBridges.Snap var2 = SNAPS.get(var1.id);
            if (var2 != null) {
               var1.missing = var2.missing.toLongArray();
            }
         }

         Path var8 = file();
         Files.createDirectories(var8.getParent());
         Path var9 = var8.resolveSibling("bridges.json.tmp");

         try (BufferedWriter var10 = Files.newBufferedWriter(var9, StandardCharsets.UTF_8)) {
            GSON.toJson(st(), var10);
         }

         Files.move(var9, var8, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         dirty = false;
         lastSaveMs = System.currentTimeMillis();
      } catch (Exception var7) {
         FLPV.LOGGER.error("Failed to save bridges.json", var7);
      }
   }

   private static void saveSnap(String var0, FLPVBridges.Snap var1) throws Exception {
      CompoundTag var2 = new CompoundTag();
      var2.putIntArray("size", new int[]{var1.sx, var1.sy, var1.sz});
      ListTag var3 = new ListTag();

      for (BlockState var5 : var1.palette) {
         var3.add(NbtUtils.writeBlockState(var5));
      }

      var2.put("palette", var3);
      var2.put("pos", new IntArrayTag(var1.pos));
      var2.put("pal", new IntArrayTag(var1.pal));
      var2.put("structure", new LongArrayTag(var1.structure.toLongArray()));
      Path var6 = snapFile(var0);
      Files.createDirectories(var6.getParent());
      Path var7 = var6.resolveSibling(var6.getFileName() + ".tmp");
      NbtIo.writeCompressed(var2, var7.toFile());
      Files.move(var7, var6, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   private static FLPVBridges.Snap snap(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = SNAPS.get(var1.id);
      if (var2 == null && var0 != null) {
         Path var3 = snapFile(var1.id);
         if (!Files.exists(var3)) {
            return null;
         } else {
            try {
               CompoundTag var4 = NbtIo.readCompressed(var3.toFile());
               int[] var5 = var4.getIntArray("size");
               if (var5.length >= 3 && var5[0] == var1.maxX - var1.minX + 1 && var5[1] == var1.maxY - var1.minY + 1 && var5[2] == var1.maxZ - var1.minZ + 1) {
                  var2 = new FLPVBridges.Snap();
                  var2.sx = var5[0];
                  var2.sy = var5[1];
                  var2.sz = var5[2];
                  RegistryLookup var6 = var0.registryAccess().lookupOrThrow(Registries.BLOCK);
                  ListTag var7 = var4.getList("palette", 10);

                  for (int var8 = 0; var8 < var7.size(); var8++) {
                     var2.palette.add(NbtUtils.readBlockState(var6, var7.getCompound(var8)));
                  }

                  int[] var15 = var4.getIntArray("pos");
                  int[] var9 = var4.getIntArray("pal");
                  int var10 = Math.min(var15.length, var9.length);
                  var2.pos = Arrays.copyOf(var15, var10);
                  var2.pal = Arrays.copyOf(var9, var10);
                  var2.structure = BitSet.valueOf(var4.getLongArray("structure"));
                  var2.structureCount = var2.structure.cardinality();
                  BitSet var11 = BitSet.valueOf(var1.missing == null ? new long[0] : var1.missing);

                  for (int var12 = var11.nextSetBit(0); var12 >= 0; var12 = var11.nextSetBit(var12 + 1)) {
                     if (var12 < var10) {
                        setMissing(var2, var12, true);
                     }
                  }

                  SNAPS.put(var1.id, var2);
                  return var2;
               } else {
                  return null;
               }
            } catch (Exception var13) {
               FLPV.LOGGER.error("Failed to read the snapshot of the bridge {}", var1.id, var13);
               return null;
            }
         }
      } else {
         return var2;
      }
   }

   private static FLPVBridges.Snap capture(ServerLevel var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = new FLPVBridges.Snap();
      var2.sx = var1.maxX - var1.minX + 1;
      var2.sy = var1.maxY - var1.minY + 1;
      var2.sz = var1.maxZ - var1.minZ + 1;
      HashMap var3 = new HashMap();
      int[] var4 = new int[4096];
      int[] var5 = new int[4096];
      int var6 = 0;
      MutableBlockPos var7 = new MutableBlockPos();

      for (int var8 = 0; var8 < var2.sy; var8++) {
         for (int var9 = 0; var9 < var2.sz; var9++) {
            for (int var10 = 0; var10 < var2.sx; var10++) {
               var7.set(var1.minX + var10, var1.minY + var8, var1.minZ + var9);
               LevelChunk var11 = var0.getChunkSource().getChunkNow(var7.getX() >> 4, var7.getZ() >> 4);
               if (var11 == null) {
                  throw new IllegalStateException("часть моста в незагруженном чанке (" + var7.getX() + " " + var7.getZ() + "): подойдите ближе");
               }

               BlockState var12 = var11.getBlockState(var7);
               if (!FLPVIndustry.ignored(var12)) {
                  Integer var13 = (Integer)var3.get(var12);
                  if (var13 == null) {
                     var13 = var2.palette.size();
                     var2.palette.add(var12);
                     var3.put(var12, var13);
                  }

                  if (var6 == var4.length) {
                     var4 = Arrays.copyOf(var4, var6 * 2);
                     var5 = Arrays.copyOf(var5, var6 * 2);
                  }

                  if (!FLPVIndustry.natural(var12) && !FLPVIndustry.minor(var12)) {
                     var2.structure.set(var6);
                  }

                  var4[var6] = var10 + var2.sx * (var9 + var2.sz * var8);
                  var5[var6] = var13;
                  var6++;
               }
            }
         }
      }

      var2.pos = Arrays.copyOf(var4, var6);
      var2.pal = Arrays.copyOf(var5, var6);
      var2.structureCount = var2.structure.cardinality();
      return var2;
   }

   private static void posOf(FLPVBridges.Bridge var0, FLPVBridges.Snap var1, int var2, MutableBlockPos var3) {
      int var4 = var1.pos[var2];
      int var5 = var4 % var1.sx;
      int var6 = var4 / var1.sx;
      int var7 = var6 % var1.sz;
      int var8 = var6 / var1.sz;
      var3.set(var0.minX + var5, var0.minY + var8, var0.minZ + var7);
   }

   private static void setMissing(FLPVBridges.Snap var0, int var1, boolean var2) {
      if (var0.missing.get(var1) != var2) {
         var0.missing.set(var1, var2);
         int var3 = var2 ? 1 : -1;
         var0.missingCount += var3;
         if (var0.structure.get(var1)) {
            var0.missingStructure += var3;
         }

         dirty = true;
      }
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         for (ServerLevel var3 : var0.getAllLevels()) {
            if (var3.dimension().location().toString().equals(var1)) {
               return var3;
            }
         }

         return null;
      }
   }

   public static boolean contains(String var0, int var1, int var2, int var3) {
      for (FLPVBridges.Box var5 : boxes) {
         if (var1 >= var5.minX
            && var1 <= var5.maxX
            && var3 >= var5.minZ
            && var3 <= var5.maxZ
            && var2 >= var5.minY
            && var2 <= var5.maxY
            && var5.dim.equals(var0)) {
            return true;
         }
      }

      return false;
   }

   public static synchronized List<FLPVBridges.Bridge> all() {
      return new ArrayList<>(st().bridges.values());
   }

   public static synchronized int materialsPerBlock() {
      return Math.max(1, st().config.materialsPerBlock) * Math.max(1, FLPVTrophies.config().dollarsPerMaterial);
   }

   public static synchronized FLPVBridges.Bridge byRowId(String var0) {
      return var0 != null && var0.startsWith("bridge:") ? st().bridges.get(var0.substring("bridge:".length()).toLowerCase(Locale.ROOT)) : null;
   }

   public static synchronized boolean ready(MinecraftServer var0, FLPVBridges.Bridge var1) {
      return snap(var0, var1) != null;
   }

   public static synchronized double intact(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      return var2 != null && var2.structureCount > 0 ? 100.0 * (var2.structureCount - var2.missingStructure) / var2.structureCount : 100.0;
   }

   public static synchronized int lostBlocks(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      return var2 == null ? 0 : var2.missingStructure;
   }

   public static synchronized int structureBlocks(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      return var2 == null ? 0 : var2.structureCount;
   }

   public static synchronized int needBlocks(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      return var2 == null ? 0 : Math.max(0, var2.missingStructure - Math.max(0, var1.credit));
   }

   public static synchronized double fundedPercent(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      return var2 != null && var2.structureCount > 0 && var1.credit > 0 ? 100.0 * Math.min(var1.credit, var2.missingStructure) / var2.structureCount : 0.0;
   }

   public static synchronized int perPercent(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      int var3 = var2 == null ? 0 : var2.structureCount;
      return Math.max(1, (int)Math.ceil((double)var3 * materialsPerBlock() / 100.0 - 1.0E-9));
   }

   public static synchronized long etaSeconds(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      if (var2 != null && var1.credit > 0) {
         int var3 = Math.min(var1.credit, var2.missingStructure);
         return (long)Math.ceil(var3 / (Math.max(1, st().config.restoreBlocksPerTick) * 20.0));
      } else {
         return 0L;
      }
   }

   public static synchronized int fund(MinecraftServer var0, FLPVBridges.Bridge var1, int var2, String var3) {
      int var4 = Math.min(var2, needBlocks(var0, var1));
      if (var4 <= 0) {
         return 0;
      } else {
         var1.credit += var4;
         var1.restoreAll = true;
         var1.lastPayer = var3 == null ? "" : var3;
         dirty = true;
         return var4;
      }
   }

   public static synchronized String statusLine(MinecraftServer var0, FLPVBridges.Bridge var1) {
      FLPVBridges.Snap var2 = snap(var0, var1);
      return var2 == null
         ? "снимка нет (/fp bridge rescan " + var1.id + ")"
         : "целостность "
            + (int)Math.floor(intact(var0, var1))
            + " %, построек "
            + var2.structureCount
            + " блоков, потеряно "
            + var2.missingStructure
            + (var2.missingCount > var2.missingStructure ? ", грунта и мелочи " + (var2.missingCount - var2.missingStructure) : "")
            + (var1.credit > 0 ? ", оплачено к возврату " + Math.min(var1.credit, var2.missingStructure) + " блоков" : "")
            + ", ремонт "
            + needBlocks(var0, var1) * materialsPerBlock()
            + " $";
   }

   private static void tickCheck(MinecraftServer var0, int var1) {
      if (order.length != 0) {
         checkBridge = (checkBridge + 1) % order.length;
         MutableBlockPos var2 = new MutableBlockPos();

         for (int var3 = 0; var3 < order.length && var1 > 0; var3++) {
            FLPVBridges.Bridge var4 = order[(checkBridge + var3) % order.length];
            FLPVBridges.Snap var5 = snap(var0, var4);
            ServerLevel var6 = var5 == null ? null : levelOf(var0, var4.dim);
            if (var6 != null && var5.pos.length != 0) {
               int var7 = Math.min(var1, var5.pos.length);
               var1 -= var7;
               long var8 = Long.MIN_VALUE;
               LevelChunk var10 = null;

               for (int var11 = 0; var11 < var7; var11++) {
                  int var12 = var5.checkCursor;
                  var5.checkCursor = (var12 + 1) % var5.pos.length;
                  posOf(var4, var5, var12, var2);
                  long var13 = ChunkPos.asLong(var2.getX() >> 4, var2.getZ() >> 4);
                  if (var13 != var8) {
                     var8 = var13;
                     var10 = var6.getChunkSource().getChunkNow(var2.getX() >> 4, var2.getZ() >> 4);
                  }

                  if (var10 != null) {
                     setMissing(var5, var12, FLPVIndustry.gone(var10.getBlockState(var2), var5.palette.get(var5.pal[var12])));
                  }
               }
            }
         }
      }
   }

   private static boolean occupied(ServerLevel var0, BlockPos var1) {
      return !var0.getEntities(
            (Entity)null, new AABB(var1), var0x -> var0x.isAlive() && !var0x.isSpectator() && !(var0x instanceof ItemEntity) && !(var0x instanceof ExperienceOrb)
         )
         .isEmpty();
   }

   private static void tickRestore(MinecraftServer var0, int var1) {
      MutableBlockPos var2 = new MutableBlockPos();

      for (FLPVBridges.Bridge var6 : order) {
         if (var1 <= 0) {
            return;
         }

         if (var6.credit > 0 || var6.restoreAll) {
            FLPVBridges.Snap var7 = snap(var0, var6);
            ServerLevel var8 = var7 == null ? null : levelOf(var0, var6.dim);
            if (var8 != null) {
               boolean var9 = var6.credit > 0 && var7.missingStructure > 0;
               boolean var10 = var6.restoreAll && var7.missingCount > var7.missingStructure;
               if (!var9 && !var10) {
                  if (var6.credit > 0 && var7.missingStructure <= 0) {
                     var6.credit = 0;
                     dirty = true;
                  }

                  if (var6.credit <= 0 && var6.restoreAll) {
                     var6.restoreAll = false;
                     dirty = true;
                  }
               } else {
                  int var11 = 64;
                  boolean var12 = false;
                  int var13 = var7.missing.nextSetBit(var7.restoreCursor);

                  while (var1 > 0 && var11-- > 0) {
                     if (var13 < 0) {
                        if (var12) {
                           break;
                        }

                        var12 = true;
                        var13 = var7.missing.nextSetBit(0);
                        if (var13 < 0) {
                           break;
                        }
                     }

                     int var14 = var7.missing.nextSetBit(var13 + 1);
                     boolean var15 = var7.structure.get(var13);
                     if (var15 ? var6.credit > 0 : var6.restoreAll) {
                        posOf(var6, var7, var13, var2);
                        LevelChunk var16 = var8.getChunkSource().getChunkNow(var2.getX() >> 4, var2.getZ() >> 4);
                        if (var16 != null) {
                           BlockState var17 = var7.palette.get(var7.pal[var13]);
                           if (!FLPVIndustry.gone(var16.getBlockState(var2), var17)) {
                              setMissing(var7, var13, false);
                           } else if (!occupied(var8, var2)) {
                              var8.setBlock(var2.immutable(), var17, 50);
                              setMissing(var7, var13, false);
                              var1--;
                              if (var15) {
                                 var6.credit--;
                                 dirty = true;
                                 if (var6.credit <= 0 || var7.missingStructure <= 0) {
                                    announceDone(var0, var6, var7);
                                 }
                              }
                           }
                        }
                     }

                     var7.restoreCursor = var14 < 0 ? 0 : var14;
                     var13 = var14;
                  }
               }
            }
         }
      }
   }

   private static void announceDone(MinecraftServer var0, FLPVBridges.Bridge var1, FLPVBridges.Snap var2) {
      int var3 = var2.structureCount <= 0 ? 100 : (int)Math.floor(100.0 * (var2.structureCount - var2.missingStructure) / var2.structureCount);
      MutableComponent var4 = Component.literal("§a§l[Мост] §r§aРемонт моста «" + var1.name + "» закончен: целостность " + var3 + " %.");

      for (ServerPlayer var6 : var0.getPlayerList().getPlayers()) {
         var6.sendSystemMessage(var4);
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      synchronized (FLPVBridges.class) {
         state = null;
         SNAPS.clear();
         st();
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         synchronized (FLPVBridges.class) {
            FLPVBridges.FileState var2 = st();
            if (order.length != 0) {
               MinecraftServer var3 = var0.getServer();
               tickCheck(var3, Math.max(1, var2.config.checkBlocksPerTick));
               tickRestore(var3, Math.max(1, var2.config.restoreBlocksPerTick));
               if (dirty && System.currentTimeMillis() - lastSaveMs > 60000L) {
                  save();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVBridges.class) {
         if (state != null) {
            save();
         }
      }
   }

   private static void ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal(var1), true);
   }

   private static FLPVBridges.Bridge find(CommandSourceStack var0, String var1) {
      FLPVBridges.Bridge var2 = st().bridges.get(var1.toLowerCase(Locale.ROOT));
      if (var2 == null) {
         var0.sendFailure(Component.literal("Нет моста «" + var1 + "» (/fp bridge list)."));
      }

      return var2;
   }

   private static int create(CommandSourceStack var0, String var1, BlockPos var2, BlockPos var3, String var4) {
      String var5 = var1.toLowerCase(Locale.ROOT);
      if (!var5.matches("[a-z0-9_\\-]{1,32}")) {
         var0.sendFailure(Component.literal("id моста: латиница, цифры, _ и -, до 32 знаков."));
         return 0;
      } else {
         synchronized (FLPVBridges.class) {
            FLPVBridges.FileState var7 = st();
            if (var7.bridges.containsKey(var5)) {
               var0.sendFailure(Component.literal("Мост «" + var5 + "» уже есть: /fp bridge rescan " + var5 + " или delete."));
               return 0;
            } else {
               FLPVBridges.Bridge var8 = new FLPVBridges.Bridge();
               var8.id = var5;
               var8.name = var4 != null && !var4.isBlank() ? var4.trim() : var5;
               var8.dim = var0.getLevel().dimension().location().toString();
               var8.minX = Math.min(var2.getX(), var3.getX());
               var8.minY = Math.min(var2.getY(), var3.getY());
               var8.minZ = Math.min(var2.getZ(), var3.getZ());
               var8.maxX = Math.max(var2.getX(), var3.getX());
               var8.maxY = Math.max(var2.getY(), var3.getY());
               var8.maxZ = Math.max(var2.getZ(), var3.getZ());
               var8.created = System.currentTimeMillis();
               return take(var0, var8, true);
            }
         }
      }
   }

   private static int take(CommandSourceStack var0, FLPVBridges.Bridge var1, boolean var2) {
      long var3 = (long)(var1.maxX - var1.minX + 1) * (var1.maxY - var1.minY + 1) * (var1.maxZ - var1.minZ + 1);
      if (var3 > st().config.maxVolume) {
         var0.sendFailure(Component.literal("Рамка моста " + var3 + " блоков, больше предела " + st().config.maxVolume + "."));
         return 0;
      } else {
         ServerLevel var5 = levelOf(var0.getServer(), var1.dim);
         if (var5 == null) {
            var0.sendFailure(Component.literal("Нет измерения " + var1.dim + "."));
            return 0;
         } else {
            FLPVBridges.Snap var6;
            try {
               var6 = capture(var5, var1);
            } catch (IllegalStateException var9) {
               var0.sendFailure(Component.literal("Снимок не взят: " + var9.getMessage() + "."));
               return 0;
            }

            if (var6.structureCount <= 0) {
               var0.sendFailure(Component.literal("В рамке нет построек (только воздух, вода, грунт или мелочь)."));
               return 0;
            } else {
               try {
                  saveSnap(var1.id, var6);
               } catch (Exception var8) {
                  FLPV.LOGGER.error("Failed to save the snapshot of the bridge {}", var1.id, var8);
                  var0.sendFailure(Component.literal("Снимок не сохранён: " + var8.getMessage()));
                  return 0;
               }

               var1.credit = 0;
               var1.restoreAll = false;
               var1.missing = new long[0];
               SNAPS.put(var1.id, var6);
               st().bridges.put(var1.id, var1);
               rebuild();
               save();
               ok(
                  var0,
                  "§a[Мост] "
                     + (var2 ? "Мост «" + var1.name + "» (" + var1.id + ") создан" : "Мост «" + var1.name + "» снят заново")
                     + ": "
                     + var6.pos.length
                     + " блоков, из них построек "
                     + var6.structureCount
                     + ". Ремонт у заводчанина: "
                     + materialsPerBlock()
                     + " $ за блок, полностью "
                     + var6.structureCount * materialsPerBlock()
                     + " $"
               );
               FLPVActionLog.log(
                  var0.getTextName(), "Мост", var2 ? "админ: мост создан" : "админ: мост снят заново", var1.id + ", " + var6.structureCount + " блоков построек"
               );
               return 1;
            }
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "bridge"
                                 )
                                 .requires(var0x -> var0x.hasPermission(2)))
                              .then(
                                 Commands.literal("create")
                                    .then(
                                       Commands.argument("id", StringArgumentType.word())
                                          .then(
                                             Commands.argument("from", BlockPosArgument.blockPos())
                                                .then(
                                                   ((RequiredArgumentBuilder)Commands.argument("to", BlockPosArgument.blockPos())
                                                         .executes(
                                                            var0x -> create(
                                                               (CommandSourceStack)var0x.getSource(),
                                                               StringArgumentType.getString(var0x, "id"),
                                                               BlockPosArgument.getBlockPos(var0x, "from"),
                                                               BlockPosArgument.getBlockPos(var0x, "to"),
                                                               null
                                                            )
                                                         ))
                                                      .then(
                                                         Commands.argument("name", StringArgumentType.greedyString())
                                                            .executes(
                                                               var0x -> create(
                                                                  (CommandSourceStack)var0x.getSource(),
                                                                  StringArgumentType.getString(var0x, "id"),
                                                                  BlockPosArgument.getBlockPos(var0x, "from"),
                                                                  BlockPosArgument.getBlockPos(var0x, "to"),
                                                                  StringArgumentType.getString(var0x, "name")
                                                               )
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("delete")
                                 .then(
                                    Commands.argument("id", StringArgumentType.word())
                                       .executes(
                                          var0x -> {
                                             synchronized (FLPVBridges.class) {
                                                FLPVBridges.Bridge var2 = find((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id"));
                                                if (var2 == null) {
                                                   return 0;
                                                } else {
                                                   st().bridges.remove(var2.id);
                                                   SNAPS.remove(var2.id);
                                                   rebuild();
                                                   save();

                                                   try {
                                                      Files.deleteIfExists(snapFile(var2.id));
                                                   } catch (Exception var5) {
                                                   }

                                                   ok(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      "§e[Мост] Мост «" + var2.name + "» (" + var2.id + ") удалён, блоки на карте остались как есть."
                                                   );
                                                   FLPVActionLog.log(((CommandSourceStack)var0x.getSource()).getTextName(), "Мост", "админ: мост удалён", var2.id);
                                                   return 1;
                                                }
                                             }
                                          }
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("list")
                              .executes(
                                 var0x -> {
                                    synchronized (FLPVBridges.class) {
                                       MinecraftServer var2 = ((CommandSourceStack)var0x.getSource()).getServer();
                                       if (st().bridges.isEmpty()) {
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(() -> Component.literal("§6[Мост] §7Мостов нет: /fp bridge create <id> <от> <до> [название]."), false);
                                          return 0;
                                       } else {
                                          for (FLPVBridges.Bridge var4 : st().bridges.values()) {
                                             String var5 = "§e"
                                                + var4.id
                                                + " §f«"
                                                + var4.name
                                                + "» §7"
                                                + var4.minX
                                                + " "
                                                + var4.minY
                                                + " "
                                                + var4.minZ
                                                + " .. "
                                                + var4.maxX
                                                + " "
                                                + var4.maxY
                                                + " "
                                                + var4.maxZ
                                                + ": "
                                                + (int)Math.floor(intact(var2, var4))
                                                + " %";
                                             ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var5), false);
                                          }

                                          return st().bridges.size();
                                       }
                                    }
                                 }
                              )
                        ))
                     .then(
                        Commands.literal("info")
                           .then(
                              Commands.argument("id", StringArgumentType.word())
                                 .executes(
                                    var0x -> {
                                       synchronized (FLPVBridges.class) {
                                          FLPVBridges.Bridge var2 = find((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id"));
                                          if (var2 == null) {
                                             return 0;
                                          } else {
                                             String var3 = "§6[Мост] §f«"
                                                + var2.name
                                                + "» ("
                                                + var2.id
                                                + ", "
                                                + var2.dim
                                                + " "
                                                + var2.minX
                                                + " "
                                                + var2.minY
                                                + " "
                                                + var2.minZ
                                                + " .. "
                                                + var2.maxX
                                                + " "
                                                + var2.maxY
                                                + " "
                                                + var2.maxZ
                                                + "): §7"
                                                + statusLine(((CommandSourceStack)var0x.getSource()).getServer(), var2)
                                                + (var2.lastPayer.isEmpty() ? "" : ", последний ремонт: " + var2.lastPayer);
                                             ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var3), false);
                                             return 1;
                                          }
                                       }
                                    }
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("repair")
                        .then(
                           Commands.argument("id", StringArgumentType.word())
                              .executes(
                                 var0x -> {
                                    synchronized (FLPVBridges.class) {
                                       FLPVBridges.Bridge var2 = find((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id"));
                                       if (var2 == null) {
                                          return 0;
                                       } else {
                                          FLPVBridges.Snap var3 = snap(((CommandSourceStack)var0x.getSource()).getServer(), var2);
                                          if (var3 == null) {
                                             ((CommandSourceStack)var0x.getSource())
                                                .sendFailure(Component.literal("У моста нет снимка: /fp bridge rescan " + var2.id + "."));
                                             return 0;
                                          } else {
                                             var2.credit = Math.max(var2.credit, var3.missingStructure);
                                             var2.restoreAll = true;
                                             dirty = true;
                                             int var4 = var3.missingCount;
                                             ok(
                                                (CommandSourceStack)var0x.getSource(),
                                                "§a[Мост] Бесплатный ремонт «"
                                                   + var2.name
                                                   + "»: вернётся "
                                                   + var4
                                                   + " блоков (загруженные чанки, по "
                                                   + st().config.restoreBlocksPerTick
                                                   + " в тик)."
                                             );
                                             FLPVActionLog.log(
                                                ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                "Мост",
                                                "админ: бесплатный ремонт моста",
                                                var2.id + ", " + var4 + " блоков"
                                             );
                                             return 1;
                                          }
                                       }
                                    }
                                 }
                              )
                        )
                  ))
               .then(Commands.literal("rescan").then(Commands.argument("id", StringArgumentType.word()).executes(var0x -> {
                  synchronized (FLPVBridges.class) {
                     FLPVBridges.Bridge var2 = find((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id"));
                     return var2 == null ? 0 : take((CommandSourceStack)var0x.getSource(), var2, false);
                  }
               }))))
            .then(Commands.literal("price").then(Commands.argument("materials", IntegerArgumentType.integer(1, 1000)).executes(var0x -> {
               synchronized (FLPVBridges.class) {
                  st().config.materialsPerBlock = IntegerArgumentType.getInteger(var0x, "materials");
                  save();
                  ok((CommandSourceStack)var0x.getSource(), "§a[Мост] Ремонт моста: " + materialsPerBlock() + " $ за блок постройки.");
                  return 1;
               }
            })))
      );
   }

   private record Box(String dim, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
   }

   public static final class Bridge {
      public String id = "";
      public String name = "";
      public String dim = "minecraft:overworld";
      public int minX;
      public int minY;
      public int minZ;
      public int maxX;
      public int maxY;
      public int maxZ;
      public int credit;
      public boolean restoreAll;
      public long[] missing = new long[0];
      public String lastPayer = "";
      public long created;
   }

   public static final class Config {
      public int version = 1;
      public int materialsPerBlock = 2;
      public int restoreBlocksPerTick = 6;
      public int checkBlocksPerTick = 2000;
      public int maxVolume = 400000;
   }

   private static final class FileState {
      FLPVBridges.Config config = new FLPVBridges.Config();
      Map<String, FLPVBridges.Bridge> bridges = new LinkedHashMap<>();
   }

   private static final class Snap {
      int sx;
      int sy;
      int sz;
      final List<BlockState> palette = new ArrayList<>();
      int[] pos = new int[0];
      int[] pal = new int[0];
      BitSet structure = new BitSet();
      int structureCount;
      BitSet missing = new BitSet();
      int missingCount;
      int missingStructure;
      int checkCursor;
      int restoreCursor;
   }
}
