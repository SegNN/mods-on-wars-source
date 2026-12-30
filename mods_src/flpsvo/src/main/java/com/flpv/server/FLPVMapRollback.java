package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.housing.FLPVHousing;
import com.flpv.industry.FLPVIndustry;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVMapRollback {
   private static final Map<ResourceKey<Level>, Map<Long, Map<Long, BlockState>>> JOURNAL = new HashMap<>();
   private static final Map<ResourceKey<Level>, Set<Long>> ARMED = new HashMap<>();
   private static final Map<ResourceKey<Level>, Map<Long, CompoundTag>> TILES = new HashMap<>();
   private static final Map<ResourceKey<Level>, Map<Long, List<CompoundTag>>> ENTITIES = new HashMap<>();
   private static final Map<ResourceKey<Level>, Set<Long>> ENTITY_WAIT = new HashMap<>();
   private static final int MAX_ENTITIES = 50000;
   private static final String[] ITEM_KEYS = new String[]{"Items", "Inventory", "inventory", "items", "Item", "Book", "RecordItem"};
   private static int entityEntries;
   private static final ArrayDeque<Object[]> WORK = new ArrayDeque<>();
   private static int entries;
   private static boolean dirty;
   private static FLPVMapRollback.Config config = new FLPVMapRollback.Config();
   private static String lastAutoDay = "";
   private static long restoredTotal;
   private static boolean full;
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "FLPV map rollback IO");
      var1.setDaemon(true);
      return var1;
   });

   private FLPVMapRollback() {
   }

   private static Path dataFile() {
      return FLPVJson.dir().resolve("map_rollback.nbt");
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("map_rollback.json");
   }

   public static synchronized void remember(Level var0, BlockPos var1, BlockState var2) {
      if (var0 instanceof ServerLevel var3 && var2 != null && allowed(var3, var1)) {
         long var4 = ChunkPos.asLong(var1.getX() >> 4, var1.getZ() >> 4);
         Map var6 = JOURNAL.computeIfAbsent(var3.dimension(), var0x -> new HashMap<>()).computeIfAbsent(var4, var0x -> new HashMap<>());
         long var7 = var1.asLong();
         if (!var6.containsKey(var7)) {
            if (entries >= config.maxEntries) {
               if (!full) {
                  FLPV.LOGGER.warn("[FLPV] map rollback: the journal is full ({} blocks), further broken blocks are not remembered until a rollback", entries);
               }

               full = true;
            } else {
               var6.put(var7, var2);
               entries++;
               dirty = true;
               if (var2.hasBlockEntity()) {
                  CompoundTag var9 = tileTag(var3, var1);
                  if (var9 != null) {
                     TILES.computeIfAbsent(var3.dimension(), var0x -> new HashMap<>()).put(var7, var9);
                  }
               }
            }
         }
      }
   }

   private static CompoundTag tileTag(ServerLevel var0, BlockPos var1) {
      try {
         BlockEntity var2 = var0.getBlockEntity(var1);
         if (var2 == null) {
            return null;
         } else {
            CompoundTag var3 = var2.saveWithoutMetadata();
            if (var2 instanceof Container || var2.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent()) {
               for (String var7 : ITEM_KEYS) {
                  var3.remove(var7);
               }
            }

            return var3.isEmpty() ? null : var3;
         }
      } catch (Throwable var8) {
         return null;
      }
   }

   public static synchronized void rememberEntity(ServerLevel var0, Entity var1) {
      if (var1 != null && !var1.isRemoved() && entityEntries < 50000 && allowed(var0, var1.blockPosition())) {
         long var2 = ChunkPos.asLong(var1.blockPosition().getX() >> 4, var1.blockPosition().getZ() >> 4);
         List<CompoundTag> var4 = ENTITIES.computeIfAbsent(var0.dimension(), var0x -> new HashMap<>()).computeIfAbsent(var2, var0x -> new ArrayList<>());

         for (CompoundTag var6 : var4) {
            if (var6.hasUUID("UUID") && var6.getUUID("UUID").equals(var1.getUUID())) {
               return;
            }
         }

         CompoundTag var8 = new CompoundTag();

         try {
            if (!var1.save(var8)) {
               return;
            }
         } catch (Throwable var7) {
            return;
         }

         var8.remove("Item");
         var8.remove("ArmorItems");
         var8.remove("HandItems");
         var8.remove("Passengers");
         var4.add(var8);
         entityEntries++;
         dirty = true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDetonate(Detonate var0) {
      if (var0.getLevel() instanceof ServerLevel var1) {
         for (Entity var3 : var0.getAffectedEntities()) {
            if (var3 instanceof HangingEntity || var3 instanceof ArmorStand) {
               rememberEntity(var1, var3);
            }
         }
      }
   }

   private static boolean allowed(ServerLevel var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();
      double var3 = var1.getX() + 0.5;
      double var5 = var1.getY() + 0.5;
      double var7 = var1.getZ() + 0.5;
      if (FLPVHousing.isApartmentChunk(var2, var1.getX() >> 4, var1.getZ() >> 4)) {
         return false;
      } else {
         try {
            for (FLPVAreas.Area var10 : FLPVAreas.allAt(var2, var3, var5, var7)) {
               if (var10.kind() == FLPVAreas.Kind.NOGO) {
                  return false;
               }
            }

            return !FLPVIndustry.blastBreaks(FLPVIndustry.zonesOf(var2), var2, var1);
         } catch (RuntimeException var11) {
            return true;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBreak(BreakEvent var0) {
      if (!var0.isCanceled() && var0.getPlayer() instanceof ServerPlayer var1 && !var1.isCreative() && !var1.hasPermissions(2)) {
         if (var0.getLevel() instanceof Level var4) {
            remember(var4, var0.getPos(), var0.getState());
         }
      }
   }

   public static synchronized int start(MinecraftServer var0) {
      int var1 = 0;

      for (Entry var3 : JOURNAL.entrySet()) {
         Set var4 = ARMED.computeIfAbsent((ResourceKey<Level>)var3.getKey(), var0x -> new HashSet<>());
         ServerLevel var5 = var0.getLevel((ResourceKey)var3.getKey());

         for (Entry<Long, Map<Long, BlockState>> var7 : ((Map<Long, Map<Long, BlockState>>)var3.getValue()).entrySet()) {
            if (!var7.getValue().isEmpty()
               && !FLPVHousing.isApartmentChunk(
                  ((ResourceKey)var3.getKey()).location().toString(), ChunkPos.getX(var7.getKey()), ChunkPos.getZ(var7.getKey())
               )) {
               var1 += var7.getValue().size();
               if (var4.add(var7.getKey()) && var5 != null && loaded(var5, var7.getKey())) {
                  WORK.add(new Object[]{var3.getKey(), var7.getKey()});
               }
            }
         }
      }

      for (Entry var9 : ENTITIES.entrySet()) {
         Set var10 = ENTITY_WAIT.computeIfAbsent((ResourceKey<Level>)var9.getKey(), var0x -> new HashSet<>());

         for (Entry<Long, List<CompoundTag>> var12 : ((Map<Long, List<CompoundTag>>)var9.getValue()).entrySet()) {
            if (!((List)var12.getValue()).isEmpty()
               && !FLPVHousing.isApartmentChunk(
                  ((ResourceKey)var9.getKey()).location().toString(), ChunkPos.getX((Long)var12.getKey()), ChunkPos.getZ((Long)var12.getKey())
               )) {
               var10.add((Long)var12.getKey());
            }
         }
      }

      full = false;
      return var1;
   }

   private static boolean loaded(ServerLevel var0, long var1) {
      return var0.getChunkSource().getChunkNow(ChunkPos.getX(var1), ChunkPos.getZ(var1)) != null;
   }

   @SubscribeEvent
   public static void onChunkLoad(Load var0) {
      if (var0.getLevel() instanceof ServerLevel var1) {
         long var8 = var0.getChunk().getPos().toLong();
         synchronized (FLPVMapRollback.class) {
            Set var5 = ARMED.get(var1.dimension());
            if (var5 != null && var5.contains(var8)) {
               WORK.add(new Object[]{var1.dimension(), var8});
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();

         try {
            if (var1.getTickCount() % 20 == 7) {
               autoCheck(var1);
            }

            if (var1.getTickCount() % 6000 == 1234) {
               saveAsync();
            }

            synchronized (FLPVMapRollback.class) {
               if (!WORK.isEmpty()) {
                  work(var1);
               }

               if (var1.getTickCount() % 20 == 13 && !ENTITY_WAIT.isEmpty()) {
                  entities(var1);
               }
            }
         } catch (Throwable var5) {
            FLPV.LOGGER.error("[FLPV] map rollback tick failed", var5);
         }
      }
   }

   private static void work(MinecraftServer var0) {
      int var1 = Math.max(50, config.blocksPerTick);

      while (var1 > 0 && !WORK.isEmpty()) {
         Object[] var2 = WORK.peek();
         ResourceKey<Level> var3 = (ResourceKey<Level>)var2[0];
         long var4 = (Long)var2[1];
         ServerLevel var6 = var0.getLevel(var3);
         Map<Long, Map<Long, BlockState>> var7 = JOURNAL.get(var3);
         Map<Long, BlockState> var8 = var7 == null ? null : var7.get(var4);
         LevelChunk var9 = var6 == null ? null : var6.getChunkSource().getChunkNow(ChunkPos.getX(var4), ChunkPos.getZ(var4));
         if (var8 != null && !var8.isEmpty() && var9 != null) {
            Long[] var10 = var8.keySet().toArray(new Long[0]);
            Arrays.sort(var10, Comparator.comparingInt(BlockPos::getY));
            Map<Long, CompoundTag> var11 = TILES.get(var3);
            MutableBlockPos var12 = new MutableBlockPos();

            for (int var13 = 0; var13 < var10.length && var1 > 0; var13++) {
               long var14 = var10[var13];
               BlockState var16 = (BlockState)var8.remove(var14);
               CompoundTag var17 = var11 == null ? null : (CompoundTag)var11.remove(var14);
               var12.set(var14);
               if (var16 != null && !var6.getBlockState(var12).equals(var16)) {
                  var6.setBlock(var12, var16, 18);
                  if (var17 != null) {
                     loadTile(var6, var12, var16, var17);
                  }

                  restoredTotal++;
               }

               entries--;
               var1--;
            }

            dirty = true;
            if (var8.isEmpty()) {
               WORK.poll();
               disarm(var3, var4, var7);
               liftPlayers(var6, var4);
            }
         } else {
            WORK.poll();
            if (var8 == null || var8.isEmpty()) {
               disarm(var3, var4, var7);
            }
         }
      }

      if (WORK.isEmpty()) {
         FLPV.LOGGER.info("[FLPV] map rollback: the loaded part is restored ({} blocks so far), {} blocks wait for their chunks", restoredTotal, entries);
      }
   }

   private static void loadTile(ServerLevel var0, BlockPos var1, BlockState var2, CompoundTag var3) {
      try {
         BlockEntity var4 = var0.getBlockEntity(var1);
         if (var4 == null) {
            return;
         }

         var4.load(var3.copy());
         var4.setChanged();
         var0.sendBlockUpdated(var1, var2, var2, 2);
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("[FLPV] map rollback: the data of {} at {} did not come back: {}", new Object[]{var2, var1, var5.toString()});
      }
   }

   private static void entities(MinecraftServer var0) {
      int var1 = 8;

      for (Entry var3 : ENTITY_WAIT.entrySet()) {
         ServerLevel var4 = var0.getLevel((ResourceKey)var3.getKey());
         Map var5 = ENTITIES.get(var3.getKey());
         Map var6 = JOURNAL.get(var3.getKey());
         Iterator var7 = ((Set)var3.getValue()).iterator();

         label87:
         while (var7.hasNext() && var1 > 0) {
            long var8 = (Long)var7.next();
            List var10 = var5 == null ? null : (List)var5.get(var8);
            if (var10 != null && !var10.isEmpty() && var4 != null) {
               Map var11 = var6 == null ? null : (Map)var6.get(var8);
               if ((var11 == null || var11.isEmpty()) && loaded(var4, var8) && var4.areEntitiesLoaded(var8)) {
                  var1--;
                  Iterator var12 = var10.iterator();

                  while (true) {
                     while (true) {
                        if (!var12.hasNext()) {
                           var5.remove(var8);
                           var7.remove();
                           dirty = true;
                           continue label87;
                        }

                        CompoundTag var13 = (CompoundTag)var12.next();

                        try {
                           if (!var13.hasUUID("UUID") || var4.getEntity(var13.getUUID("UUID")) == null) {
                              EntityType.create(var13, var4).ifPresent(var4::addFreshEntity);
                              break;
                           }
                        } catch (Throwable var15) {
                           FLPV.LOGGER.warn("[FLPV] map rollback: an entity did not come back: {}", var15.toString());
                           break;
                        }
                     }

                     entityEntries--;
                  }
               }
            } else {
               var7.remove();
            }
         }
      }

      ENTITY_WAIT.values().removeIf(Set::isEmpty);
   }

   private static void disarm(ResourceKey<Level> var0, long var1, Map<Long, Map<Long, BlockState>> var3) {
      Set var4 = ARMED.get(var0);
      if (var4 != null) {
         var4.remove(var1);
      }

      if (var3 != null) {
         Map var5 = (Map)var3.get(var1);
         if (var5 != null && var5.isEmpty()) {
            var3.remove(var1);
         }
      }
   }

   public static void liftPlayers(ServerLevel var0, long var1) {
      int var3 = ChunkPos.getX(var1);
      int var4 = ChunkPos.getZ(var1);

      for (ServerPlayer var6 : var0.players()) {
         if (var6.blockPosition().getX() >> 4 == var3 && var6.blockPosition().getZ() >> 4 == var4 && !var6.isSpectator() && !var0.noCollision(var6)) {
            int var7 = var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var6.blockPosition().getX(), var6.blockPosition().getZ());
            var6.teleportTo(var6.getX(), var7 + 0.1, var6.getZ());
         }
      }
   }

   private static void autoCheck(MinecraftServer var0) {
      if (config.autoRestore) {
         LocalDateTime var1 = LocalDateTime.ofInstant(Instant.now(), FLPVCapture.MOSCOW);
         if (var1.getHour() == config.hour && var1.getMinute() == config.minute) {
            String var2 = var1.toLocalDate().toString();
            if (!var2.equals(lastAutoDay)) {
               lastAutoDay = var2;
               int var3;
               synchronized (FLPVMapRollback.class) {
                  var3 = start(var0);
               }

               if (var3 > 0) {
                  var0.getPlayerList()
                     .broadcastSystemMessage(
                        Component.literal(
                           "§6[Карта] §fЕжедневное восстановление карты: возвращаются " + var3 + " разрушенных блоков, возможна короткая задержка."
                        ),
                        false
                     );
                  FLPVActionLog.log("Сервер", "Карта", "восстановление карты (ежедневное)", var3 + " блоков");
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      synchronized (FLPVMapRollback.class) {
         JOURNAL.clear();
         ARMED.clear();
         WORK.clear();
         TILES.clear();
         ENTITIES.clear();
         ENTITY_WAIT.clear();
         entries = 0;
         entityEntries = 0;
         FLPVMapRollback.Config var2 = Files.exists(configFile()) ? FLPVJson.read(configFile(), FLPVMapRollback.Config.class) : null;
         config = var2 == null ? new FLPVMapRollback.Config() : var2;
         if (var2 == null) {
            FLPVJson.write(configFile(), config, true);
         }

         load();
      }
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      CompoundTag var1;
      synchronized (FLPVMapRollback.class) {
         if (!dirty) {
            return;
         }

         var1 = toTag();
         dirty = false;
      }

      write(var1);
   }

   private static void saveAsync() {
      CompoundTag var0;
      synchronized (FLPVMapRollback.class) {
         if (!dirty) {
            return;
         }

         var0 = toTag();
         dirty = false;
      }

      IO.execute(() -> write(var0));
   }

   private static CompoundTag toTag() {
      CompoundTag var0 = new CompoundTag();
      ListTag var1 = new ListTag();
      HashMap<BlockState, Integer> var2 = new HashMap<>();
      CompoundTag var3 = new CompoundTag();

      for (Entry var5 : JOURNAL.entrySet()) {
         int var6 = 0;

         for (Map var8 : ((Map<?, Map<?, ?>>)var5.getValue()).values()) {
            var6 += var8.size();
         }

         long[] var20 = new long[var6];
         int[] var23 = new int[var6];
         int var9 = 0;

         for (Map<Long, BlockState> var11 : ((Map<?, Map<Long, BlockState>>)var5.getValue()).values()) {
            for (Entry<Long, BlockState> var13 : var11.entrySet()) {
               var20[var9] = var13.getKey();
               var23[var9] = var2.computeIfAbsent(var13.getValue(), var1x -> {
                  var1.add(NbtUtils.writeBlockState(var1x));
                  return var1.size() - 1;
               });
               var9++;
            }
         }

         CompoundTag var28 = new CompoundTag();
         var28.put("pos", new LongArrayTag(var20));
         var28.put("state", new IntArrayTag(var23));
         var28.put("armed", new LongArrayTag(ARMED.getOrDefault(var5.getKey(), Set.of()).stream().mapToLong(Long::longValue).toArray()));
         var3.put(((ResourceKey)var5.getKey()).location().toString(), var28);
      }

      for (Entry var16 : TILES.entrySet()) {
         ListTag var18 = new ListTag();

         for (Entry<Long, CompoundTag> var24 : ((Map<Long, CompoundTag>)var16.getValue()).entrySet()) {
            CompoundTag var26 = new CompoundTag();
            var26.putLong("p", var24.getKey());
            var26.put("t", var24.getValue());
            var18.add(var26);
         }

         dimTag(var3, (ResourceKey<Level>)var16.getKey()).put("tiles", var18);
      }

      for (Entry var17 : ENTITIES.entrySet()) {
         ListTag var19 = new ListTag();

         for (Entry<Long, List<CompoundTag>> var25 : ((Map<Long, List<CompoundTag>>)var17.getValue()).entrySet()) {
            for (CompoundTag var29 : var25.getValue()) {
               CompoundTag var30 = new CompoundTag();
               var30.putLong("c", (Long)var25.getKey());
               var30.put("e", var29);
               var19.add(var30);
            }
         }

         dimTag(var3, (ResourceKey<Level>)var17.getKey()).put("entities", var19);
         dimTag(var3, (ResourceKey<Level>)var17.getKey())
            .put("entityWait", new LongArrayTag(ENTITY_WAIT.getOrDefault(var17.getKey(), Set.of()).stream().mapToLong(Long::longValue).toArray()));
      }

      var0.put("palette", var1);
      var0.put("dims", var3);
      return var0;
   }

   private static CompoundTag dimTag(CompoundTag var0, ResourceKey<Level> var1) {
      String var2 = var1.location().toString();
      if (!var0.contains(var2, 10)) {
         var0.put(var2, new CompoundTag());
      }

      return var0.getCompound(var2);
   }

   private static void write(CompoundTag var0) {
      try {
         Path var1 = dataFile();
         Path var2 = var1.resolveSibling(var1.getFileName() + ".tmp");
         Files.createDirectories(var1.getParent());
         NbtIo.writeCompressed(var0, var2.toFile());
         Files.move(var2, var1, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (Exception var3) {
         FLPV.LOGGER.error("[FLPV] map rollback: the journal was not saved", var3);
      }
   }

   private static void load() {
      Path var0 = dataFile();
      if (Files.exists(var0)) {
         try {
            CompoundTag var1 = NbtIo.readCompressed(var0.toFile());
            ListTag var2 = var1.getList("palette", 10);
            BlockState[] var3 = new BlockState[var2.size()];
            RegistryLookup var4 = BuiltInRegistries.BLOCK.asLookup();

            for (int var5 = 0; var5 < var3.length; var5++) {
               var3[var5] = NbtUtils.readBlockState(var4, var2.getCompound(var5));
            }

            CompoundTag var24 = var1.getCompound("dims");

            for (String var7 : var24.getAllKeys()) {
               ResourceKey<Level> var8 = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var7));
               CompoundTag var9 = var24.getCompound(var7);
               long[] var10 = var9.getLongArray("pos");
               int[] var11 = var9.getIntArray("state");
               Map<Long, Map<Long, BlockState>> var12 = JOURNAL.computeIfAbsent(var8, var0x -> new HashMap<>());

               for (int var13 = 0; var13 < var10.length && var13 < var11.length; var13++) {
                  if (var11[var13] >= 0 && var11[var13] < var3.length) {
                     BlockPos var14 = BlockPos.of(var10[var13]);
                     var12.computeIfAbsent(ChunkPos.asLong(var14.getX() >> 4, var14.getZ() >> 4), var0x -> new HashMap<>())
                        .put(var10[var13], var3[var11[var13]]);
                     entries++;
                  }
               }

               Set var25 = ARMED.computeIfAbsent(var8, var0x -> new HashSet<>());

               for (long var17 : var9.getLongArray("armed")) {
                  var25.add(var17);
               }

               ListTag var27 = var9.getList("tiles", 10);

               for (int var28 = 0; var28 < var27.size(); var28++) {
                  CompoundTag var30 = var27.getCompound(var28);
                  TILES.computeIfAbsent(var8, var0x -> new HashMap<>()).put(var30.getLong("p"), var30.getCompound("t"));
               }

               ListTag var29 = var9.getList("entities", 10);

               for (int var31 = 0; var31 < var29.size(); var31++) {
                  CompoundTag var33 = var29.getCompound(var31);
                  ENTITIES.computeIfAbsent(var8, var0x -> new HashMap<>())
                     .computeIfAbsent(var33.getLong("c"), var0x -> new ArrayList<>())
                     .add(var33.getCompound("e"));
                  entityEntries++;
               }

               Set var32 = ENTITY_WAIT.computeIfAbsent(var8, var0x -> new HashSet<>());

               for (long var20 : var9.getLongArray("entityWait")) {
                  var32.add(var20);
               }
            }

            FLPV.LOGGER.info("[FLPV] map rollback: {} broken blocks remembered", entries);
         } catch (Exception var23) {
            FLPV.LOGGER.error("[FLPV] map rollback: {} is unreadable, it is moved aside", var0.getFileName(), var23);

            try {
               Files.move(var0, var0.resolveSibling(var0.getFileName() + ".corrupt-" + System.currentTimeMillis()));
            } catch (Exception var22) {
            }
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("rollback").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
               .then(
                  Commands.literal("now")
                     .executes(
                        var0x -> {
                           int var1;
                           synchronized (FLPVMapRollback.class) {
                              var1 = start(((CommandSourceStack)var0x.getSource()).getServer());
                           }

                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "§a[Карта] Откат запущен: " + var1 + " блоков. Загруженные чанки восстанавливаются сейчас, остальные при загрузке."
                                 ),
                                 true
                              );
                           if (var1 > 0) {
                              FLPVActionLog.log(((CommandSourceStack)var0x.getSource()).getTextName(), "Карта", "админ: откат карты", var1 + " блоков");
                           }

                           return 1;
                        }
                     )
               ))
            .then(
               Commands.literal("clear")
                  .executes(
                     var0x -> {
                        int var1;
                        synchronized (FLPVMapRollback.class) {
                           var1 = entries;
                           JOURNAL.clear();
                           ARMED.clear();
                           WORK.clear();
                           TILES.clear();
                           ENTITIES.clear();
                           ENTITY_WAIT.clear();
                           entries = 0;
                           entityEntries = 0;
                           dirty = true;
                        }

                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal("§e[Карта] Журнал отката очищен (" + var1 + " блоков): текущее состояние карты теперь исходное."), true
                           );
                        FLPVActionLog.log(((CommandSourceStack)var0x.getSource()).getTextName(), "Карта", "админ: журнал отката очищен", var1 + " блоков");
                        return 1;
                     }
                  )
            )
      );
   }

   private static int status(CommandSourceStack var0) {
      int var1 = 0;
      int var2 = 0;
      synchronized (FLPVMapRollback.class) {
         for (Set var5 : ARMED.values()) {
            var1 += var5.size();
         }

         for (Map var11 : JOURNAL.values()) {
            var2 += var11.size();
         }
      }

      int var8 = var1;
      int var10 = var2;
      var0.sendSuccess(
         () -> Component.literal(
            "§6[Карта] §fРазрушенных блоков в журнале: §e"
               + entries
               + "§f в "
               + var10
               + " чанках, ждут отката чанков: "
               + var8
               + ". Автовосстановление: "
               + (config.autoRestore ? String.format("%02d:%02d МСК", config.hour, config.minute) : "выключено")
               + "."
         ),
         false
      );
      return 1;
   }

   public static synchronized int entriesForTests() {
      return entries;
   }

   public static void restoreNowForTests(MinecraftServer var0) {
      synchronized (FLPVMapRollback.class) {
         start(var0);
         int var2 = config.blocksPerTick;
         config.blocksPerTick = 1073741823;

         try {
            work(var0);
         } finally {
            config.blocksPerTick = var2;
         }
      }
   }

   public static final class Config {
      public int version = 1;
      public boolean autoRestore = true;
      public int hour = 4;
      public int minute = 0;
      public int blocksPerTick = 1500;
      public int maxEntries = 1500000;
   }
}
