package com.flpv.industry;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVFactoryAreas;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.economy.FLPVTrophies;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSmoke;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipe;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVIndustry {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static FLPVIndustry.FileState state;
   private static final Map<String, FLPVIndustry.Snapshot> SNAPSHOTS = new HashMap<>();
   private static final Map<String, FLPVIndustry.Capture> CAPTURES = new LinkedHashMap<>();
   private static final ArrayDeque<FLPVIndustry.Restore> RESTORE = new ArrayDeque<>();
   private static boolean dirty;
   private static int tickCounter;
   private static int checkZone;
   private static long lastSaveMs;
   private static int lastHudHash;
   private static long testNow = -1L;
   public static final double EXPLOSION_REACH = 6.0;
   public static final double QUALITY_MARGIN = 16.0;

   private FLPVIndustry() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("industry_zones.json");
   }

   private static Path snapshotFile(String var0) {
      return FMLPaths.CONFIGDIR
         .get()
         .resolve("flpv")
         .resolve("industry_snapshots")
         .resolve(var0.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_") + ".dat");
   }

   private static synchronized FLPVIndustry.FileState st() {
      if (state == null) {
         FLPVIndustry.FileState var0 = null;

         try {
            Path var1 = file();
            if (Files.exists(var1)) {
               try (BufferedReader var2 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
                  var0 = (FLPVIndustry.FileState)GSON.fromJson(var2, FLPVIndustry.FileState.class);
               }
            }
         } catch (Exception var7) {
            FLPV.LOGGER.error("Failed to load industry_zones.json", var7);
         }

         state = var0 == null ? new FLPVIndustry.FileState() : var0;
         if (state.config == null) {
            state.config = new FLPVIndustry.Config();
         }

         if (state.zones == null) {
            state.zones = new LinkedHashMap<>();
         }

         if (state.config.configVersion < 51) {
            state.config.hpPerLostPercent = 5.0;
            state.config.configVersion = 51;
            dirty = true;
         }

         if (state.config.configVersion < 73) {
            if (state.config.checkBlocksPerTick >= 20000) {
               state.config.checkBlocksPerTick = 5000;
            }

            state.config.configVersion = 73;
            dirty = true;
         }

         if (state.config.configVersion < 79) {
            state.config.oilAmount = (int)Math.round(state.config.oilAmount * 0.75);
            state.config.configVersion = 79;
            dirty = true;
         }

         if (state.config.configVersion < 108) {
            if (state.config.oilAmount == 75) {
               state.config.oilAmount = 50;
            }

            state.config.configVersion = 108;
            dirty = true;
         }
      }

      return state;
   }

   private static synchronized void saveState() {
      try {
         Path var0 = file();
         Files.createDirectories(var0.getParent());
         Path var1 = var0.resolveSibling("industry_zones.json.tmp");

         try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GSON.toJson(st(), var2);
         }

         Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         dirty = false;
      } catch (Exception var7) {
         FLPV.LOGGER.error("Failed to save industry_zones.json", var7);
      }
   }

   private static void saveSnapshot(String var0, FLPVIndustry.Snapshot var1) {
      try {
         CompoundTag var2 = new CompoundTag();
         var2.putString("dim", var1.dim);
         var2.putIntArray("box", new int[]{var1.minX, var1.minY, var1.minZ, var1.sx, var1.sy, var1.sz});
         ListTag var3 = new ListTag();

         for (BlockState var5 : var1.palette) {
            var3.add(NbtUtils.writeBlockState(var5));
         }

         var2.put("palette", var3);
         var2.put("pos", new IntArrayTag(Arrays.copyOf(var1.pos, var1.size)));
         var2.put("pal", new IntArrayTag(Arrays.copyOf(var1.pal, var1.size)));
         var2.put("structure", new LongArrayTag(var1.structure.toLongArray()));
         var2.put("missing", new LongArrayTag(var1.missing.toLongArray()));
         Path var7 = snapshotFile(var0);
         var1.dirty = false;
         FLPVJson.later(() -> {
            try {
               Files.createDirectories(var7.getParent());
               Path var4 = var7.resolveSibling(var7.getFileName() + ".tmp");
               NbtIo.writeCompressed(var2, var4.toFile());
               Files.move(var4, var7, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception var5x) {
               var1.dirty = true;
               FLPV.LOGGER.error("Failed to save the snapshot of the industrial zone {}", var0, var5x);
            }
         });
      } catch (Exception var6) {
         FLPV.LOGGER.error("Failed to save the snapshot of the industrial zone {}", var0, var6);
      }
   }

   private static FLPVIndustry.Snapshot loadSnapshot(MinecraftServer var0, String var1) {
      Path var2 = snapshotFile(var1);
      if (Files.exists(var2) && var0 != null) {
         try {
            CompoundTag var3 = NbtIo.readCompressed(var2.toFile());
            FLPVIndustry.Snapshot var4 = new FLPVIndustry.Snapshot();
            var4.dim = var3.getString("dim");
            int[] var5 = var3.getIntArray("box");
            if (var5.length < 6) {
               return null;
            } else {
               var4.minX = var5[0];
               var4.minY = var5[1];
               var4.minZ = var5[2];
               var4.sx = var5[3];
               var4.sy = var5[4];
               var4.sz = var5[5];
               RegistryLookup var6 = var0.registryAccess().lookupOrThrow(Registries.BLOCK);
               ListTag var7 = var3.getList("palette", 10);

               for (int var8 = 0; var8 < var7.size(); var8++) {
                  var4.palette.add(NbtUtils.readBlockState(var6, var7.getCompound(var8)));
               }

               var4.pos = var3.getIntArray("pos");
               var4.pal = var3.getIntArray("pal");
               var4.size = Math.min(var4.pos.length, var4.pal.length);
               var4.structure = BitSet.valueOf(var3.getLongArray("structure"));
               var4.missing = BitSet.valueOf(var3.getLongArray("missing"));
               return var4;
            }
         } catch (Exception var9) {
            FLPV.LOGGER.error("Failed to read the snapshot of the industrial zone {}", var1, var9);
            return null;
         }
      } else {
         return null;
      }
   }

   public static synchronized void resetForTests(boolean var0) {
      if (var0) {
         for (String var2 : new ArrayList<>(st().zones.keySet())) {
            try {
               Files.deleteIfExists(snapshotFile(var2));
            } catch (Exception var4) {
            }
         }

         state = new FLPVIndustry.FileState();
         saveState();
      } else {
         state = null;
      }

      SNAPSHOTS.clear();
      CAPTURES.clear();
      RESTORE.clear();
      testNow = -1L;
   }

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   public static synchronized FLPVIndustry.Config config() {
      return st().config;
   }

   private static int boxSize(double var0, double var2) {
      return Math.max(1, (int)Math.ceil(var2) - (int)Math.floor(var0));
   }

   public static List<Zone> zones() {
      ArrayList var0 = new ArrayList();

      for (Zone var2 : FLPVZones.all()) {
         if (FLPVFactoryAreas.isIndustrial(var2.type)) {
            var0.add(var2);
         }
      }

      return var0;
   }

   public static Zone industryAt(String var0, double var1, double var3, double var5) {
      for (Zone var8 : FLPVZones.all()) {
         if (var8.type == ZoneType.INDUSTRY && var8.contains(var0, var1, var3, var5)) {
            return var8;
         }
      }

      return null;
   }

   public static Zone zoneOfBlock(String var0, int var1, int var2, int var3) {
      Zone var4 = null;

      for (Zone var6 : FLPVZones.all()) {
         if (FLPVFactoryAreas.isIndustrial(var6.type) && var6.contains(var0, var1 + 0.5, var2 + 0.5, var3 + 0.5)) {
            if (var6.type != ZoneType.INDUSTRY) {
               return var6;
            }

            var4 = var6;
         }
      }

      return var4;
   }

   public static FLPVTeam sideOf(Zone var0) {
      if (var0 == null) {
         return FLPVTeam.NONE;
      } else {
         FLPVTeam var1 = FLPVTeam.parse(var0.side);
         if (var1.isPlayable()) {
            return var1;
         } else if (var0.type == ZoneType.INDUSTRY) {
            return FLPVTeam.NONE;
         } else {
            Zone var2 = industryAt(var0.dimension, (var0.minX + var0.maxX) / 2.0, (var0.minY + var0.maxY) / 2.0, (var0.minZ + var0.maxZ) / 2.0);
            return var2 == null ? FLPVTeam.NONE : FLPVTeam.parse(var2.side);
         }
      }
   }

   public static FLPVOrgs.Org pmcOf(Zone var0) {
      return var0 != null && var0.side != null && var0.side.startsWith("pmc:") ? FLPVOrgs.byId(var0.side.substring(4)) : null;
   }

   public static synchronized FLPVIndustry.State stateOf(Zone var0) {
      return var0 == null ? null : st().zones.get(var0.id.toLowerCase(Locale.ROOT));
   }

   private static synchronized FLPVIndustry.State ensureState(Zone var0) {
      String var1 = var0.id.toLowerCase(Locale.ROOT);
      FLPVIndustry.State var2 = st().zones.get(var1);
      if (var2 == null) {
         var2 = new FLPVIndustry.State();
         var2.id = var0.id;
         st().zones.put(var1, var2);
         dirty = true;
      }

      return var2;
   }

   public static synchronized int hpPercent(String var0) {
      FLPVIndustry.State var1 = var0 == null ? null : st().zones.get(var0.toLowerCase(Locale.ROOT));
      return var1 != null && var1.captured ? (int)Math.floor(Math.max(0.0, Math.min(100.0, var1.hp)) + 1.0E-9) : 100;
   }

   public static synchronized void zoneCreated(ServerLevel var0, Zone var1, Vec3 var2) {
      FLPVIndustry.State var3 = ensureState(var1);
      var3.hp = 100.0;
      var3.captured = false;
      var3.funded = 0.0;
      var3.lostAll = 0;
      var3.lostStructure = 0;
      if (var2 != null) {
         var3.hasPoint = true;
         var3.px = var2.x;
         var3.py = var2.y;
         var3.pz = var2.z;
      } else {
         defaultPoint(var0, var1, var3);
      }

      SNAPSHOTS.remove(var1.id.toLowerCase(Locale.ROOT));
      CAPTURES.put(var1.id.toLowerCase(Locale.ROOT), new FLPVIndustry.Capture(var1.id));
      dirty = true;
      if (var0 != null) {
         excludeFromIndustry(var0.getServer(), var1);
      }
   }

   private static void defaultPoint(ServerLevel var0, Zone var1, FLPVIndustry.State var2) {
      double var3 = (var1.minX + var1.maxX) / 2.0;
      double var5 = (var1.minZ + var1.maxZ) / 2.0;
      int var7 = var0 == null ? (int)var1.minY + 1 : var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var3), (int)Math.floor(var5));
      var2.hasPoint = true;
      var2.px = var3;
      var2.py = Math.max(var1.minY, Math.min(var1.maxY, (double)var7));
      var2.pz = var5;
   }

   public static synchronized void setPoint(Zone var0, Vec3 var1) {
      FLPVIndustry.State var2 = ensureState(var0);
      var2.hasPoint = true;
      var2.px = var1.x;
      var2.py = var1.y;
      var2.pz = var1.z;
      dirty = true;
   }

   public static synchronized void zoneDeleted(String var0) {
      if (var0 != null) {
         String var1 = var0.toLowerCase(Locale.ROOT);
         st().zones.remove(var1);
         SNAPSHOTS.remove(var1);
         CAPTURES.remove(var1);
         RESTORE.removeIf(var1x -> var1x.zoneId().equalsIgnoreCase(var0));

         try {
            Files.deleteIfExists(snapshotFile(var0));
         } catch (Exception var3) {
         }

         dirty = true;
      }
   }

   public static synchronized void recapture(MinecraftServer var0, Zone var1) {
      ServerLevel var2 = var0 == null ? null : levelOf(var0, var1.dimension);
      FLPVIndustry.State var3 = ensureState(var1);
      Vec3 var4 = var3.hasPoint ? new Vec3(var3.px, var3.py, var3.pz) : null;
      zoneCreated(var2, var1, var4);
   }

   public static synchronized int adminRepair(Zone var0) {
      FLPVIndustry.State var1 = stateOf(var0);
      FLPVIndustry.Snapshot var2 = var0 == null ? null : SNAPSHOTS.get(var0.id.toLowerCase(Locale.ROOT));
      if (var1 == null) {
         return 0;
      } else {
         var1.hp = 100.0;
         var1.funded = 0.0;
         dirty = true;
         return var2 == null ? 0 : queueRestore(var0.id, var2, Integer.MAX_VALUE);
      }
   }

   static boolean natural(BlockState var0) {
      return var0.is(BlockTags.DIRT)
         || var0.is(BlockTags.BASE_STONE_OVERWORLD)
         || var0.is(BlockTags.SAND)
         || var0.is(Blocks.GRAVEL)
         || var0.is(Blocks.CLAY)
         || var0.is(Blocks.SNOW)
         || var0.is(Blocks.SNOW_BLOCK)
         || var0.is(BlockTags.ICE)
         || var0.is(BlockTags.LEAVES)
         || var0.is(Blocks.BEDROCK)
         || var0.is(net.minecraftforge.common.Tags.Blocks.ORES)
         || var0.is(BlockTags.LOGS);
   }

   static boolean ignored(BlockState var0) {
      return var0.isAir()
         || var0.getRenderShape() == RenderShape.INVISIBLE
         || var0.getBlock() instanceof LiquidBlock
         || FLPVFactoryPlant.isScenery(var0)
         || var0.is(Blocks.FIRE)
         || var0.is(Blocks.SOUL_FIRE)
         || transientBlock(var0);
   }

   static boolean transientBlock(BlockState var0) {
      Block var1 = var0.getBlock();
      return var1 instanceof ChestBlock
         || var1 instanceof BarrelBlock
         || var1 instanceof ShulkerBoxBlock
         || var1 instanceof EnderChestBlock
         || minor(var0) && !thin(var0);
   }

   public static boolean thin(BlockState var0) {
      if (minor(var0) && !var0.hasBlockEntity() && !var0.is(Blocks.SCAFFOLDING) && !var0.is(BlockTags.CLIMBABLE)) {
         ResourceLocation var1 = BuiltInRegistries.BLOCK.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath();
         return !var2.contains("crate")
            && !var2.contains("box")
            && !var2.contains("pallet")
            && !var2.contains("sack")
            && !var2.contains("barrel")
            && !var2.contains("scaffold");
      } else {
         return false;
      }
   }

   public static boolean minor(BlockState var0) {
      if (!var0.is(Blocks.SCAFFOLDING) && !var0.is(BlockTags.CLIMBABLE) && !var0.hasBlockEntity()) {
         ResourceLocation var1 = BuiltInRegistries.BLOCK.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath();
         if (var2.contains("crate")
            || var2.contains("box")
            || var2.contains("pallet")
            || var2.contains("sack")
            || var2.contains("barrel")
            || var2.contains("scaffold")) {
            return true;
         } else if (!var0.is(BlockTags.STAIRS) && !var0.is(BlockTags.SLABS) && !var0.is(BlockTags.WALLS)) {
            try {
               return !var0.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            } catch (Throwable var4) {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   static boolean gone(BlockState var0, BlockState var1) {
      return var0.getBlock() != var1.getBlock() && !transientBlock(var1)
         ? var0.isAir() || var0.canBeReplaced() || var0.getBlock() instanceof LiquidBlock || var0.is(Blocks.FIRE)
         : false;
   }

   private static void markMissing(Zone var0, FLPVIndustry.State var1, FLPVIndustry.Snapshot var2, int var3, String var4) {
      markMissing(var0, var1, var2, var3, var4, 1.0);
   }

   private static void markMissing(Zone var0, FLPVIndustry.State var1, FLPVIndustry.Snapshot var2, int var3, String var4, double var5) {
      if (!var2.missing.get(var3)) {
         var2.missing.set(var3);
         var2.dirty = true;
         var1.lostAll++;
         if (var2.structure.get(var3)) {
            var1.lostStructure++;
            if (var1.structureBlocks > 0) {
               double var7 = var1.hp;
               var1.hp = Math.max(0.0, var1.hp - config().hpPerLostPercent * 100.0 / var1.structureBlocks * var5);
               if (var7 > 0.0 && var1.hp <= 0.0) {
                  alert(var0, var1, nameOf(var0) + " разрушена: прочность 0 %! Нужен ремонт у NPC.", true);
               } else {
                  alert(var0, var1, nameOf(var0) + " атакована (" + var4 + "): прочность " + (int)Math.floor(var1.hp) + " %.", false);
               }
            }
         }

         dirty = true;
      }
   }

   private static void unmark(FLPVIndustry.State var0, FLPVIndustry.Snapshot var1, int var2) {
      if (var1.missing.get(var2)) {
         var1.missing.clear(var2);
         var1.queued.clear(var2);
         var1.dirty = true;
         var0.lostAll = Math.max(0, var0.lostAll - 1);
         if (var1.structure.get(var2)) {
            var0.lostStructure = Math.max(0, var0.lostStructure - 1);
         }

         dirty = true;
      }
   }

   private static void alert(Zone var0, FLPVIndustry.State var1, String var2, boolean var3) {
      long var4 = now();
      if (var3 || var4 - var1.lastAlertMs >= 60000L) {
         var1.lastAlertMs = var4;
         MinecraftServer var6 = server();
         if (var6 != null) {
            FLPVTeam var7 = sideOf(var0);
            String var8 = " §7[" + (int)Math.floor((var0.minX + var0.maxX) / 2.0) + " " + (int)Math.floor((var0.minZ + var0.maxZ) / 2.0) + "]";
            boolean var9 = var2.startsWith("§a");
            MutableComponent var10 = Component.literal(
               var9 ? "§a§l[Промзона] §r" + var2 + var8 : (var3 ? "§4§lВНИМАНИЕ! §r§c" : "§c§lВНИМАНИЕ! §r§e") + var2 + var8
            );
            MutableComponent var11 = Component.literal(var9 ? var2 : (var3 ? "§4§lВНИМАНИЕ: " : "§c§lВНИМАНИЕ: ") + "§r§f" + var2);

            for (ServerPlayer var13 : var6.getPlayerList().getPlayers()) {
               FLPVTeam var14 = FLPVTeams.teamOf(var13);
               FLPVOrgs.Org var15 = pmcOf(var0);
               if (var15 != null) {
                  FLPVOrgs.Org var16 = FLPVOrgs.of(var13.getUUID());
                  if (var16 == null || !var16.id.equals(var15.id)) {
                     continue;
                  }
               } else if (var7 == FLPVTeam.NONE ? !var14.isPlayable() : var14 != var7) {
                  continue;
               }

               var13.sendSystemMessage(var10);
               var13.displayClientMessage(var11, true);
               if (var9) {
                  var13.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.6F, 1.2F);
               } else {
                  var13.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.MASTER, 0.9F, var3 ? 0.5F : 0.75F);
               }
            }
         }
      }
   }

   public static String nameOf(Zone var0) {
      FLPVFactoryAreas.Kind var1 = FLPVFactoryAreas.kindOf(var0.type);
      String var2 = var1 == null ? "Зона" : var1.title();
      return var2 + " «" + (var0.name == null ? var0.id : var0.name) + "»";
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onExplosion(Detonate var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && !var0.getAffectedBlocks().isEmpty()) {
         String var22 = var1.dimension().location().toString();
         Vec3 var3 = var0.getExplosion().getPosition();
         ArrayList<Zone> var4 = new ArrayList<>();

         for (Zone var6 : zones()) {
            if ((var6.dimension == null || var6.dimension.equals(var22))
               && !(var3.x < var6.minX - 16.0)
               && !(var3.x > var6.maxX + 16.0)
               && !(var3.y < var6.minY - 16.0)
               && !(var3.y > var6.maxY + 16.0)
               && !(var3.z < var6.minZ - 16.0)
               && !(var3.z > var6.maxZ + 16.0)) {
               var4.add(var6);
            }
         }

         if (!var4.isEmpty()) {
            LivingEntity var23 = var0.getExplosion().getIndirectSourceEntity();
            String var24 = var23 != null ? var23.getName().getString() : "взрыв";
            double var7 = FLPVDroneBlast.zoneFactor(var0.getExplosion().getDirectSourceEntity());
            synchronized (FLPVIndustry.class) {
               HashSet<String> var10 = new HashSet<>();
               ArrayList<BlockPos> var11 = new ArrayList<>();

               for (BlockPos var13 : new ArrayList<>(var0.getAffectedBlocks())) {
                  Zone var14 = null;

                  for (Zone var16 : var4) {
                     if (var16.type != ZoneType.INDUSTRY && var16.contains(var22, var13.getX() + 0.5, var13.getY() + 0.5, var13.getZ() + 0.5)) {
                        var14 = var16;
                     }
                  }

                  if (var14 == null) {
                     for (Zone var33 : var4) {
                        if (var33.type == ZoneType.INDUSTRY && var33.contains(var22, var13.getX() + 0.5, var13.getY() + 0.5, var13.getZ() + 0.5)
                           )
                         {
                           var14 = var33;
                        }
                     }
                  }

                  if (var14 != null) {
                     FLPVIndustry.State var31 = stateOf(var14);
                     FLPVIndustry.Snapshot var34 = snapshot(var1.getServer(), var14);
                     if (var31 != null && var31.captured && var34 != null) {
                        int var17 = var34.indexOf(var13.getX(), var13.getY(), var13.getZ());
                        if (var17 >= 0 && !transientBlock(var34.stateOf(var17))) {
                           BlockState var18 = var1.getBlockState(var13);
                           boolean var19 = var18.getBlock() == var34.stateOf(var17).getBlock();
                           if (var19 || gone(var18, var34.stateOf(var17))) {
                              if (var19) {
                                 var1.destroyBlock(var13, false);
                              }

                              var11.add(var13);
                              markMissing(var14, var31, var34, var17, var24, var7);
                              var10.add(var14.id);
                           }
                        }
                     }
                  }
               }

               var0.getAffectedBlocks().removeAll(var11);

               for (String var27 : var10) {
                  FLPVSmoke.strike(var1, var3, FLPVZones.get(var27));
               }

               if (var23 instanceof ServerPlayer var26) {
                  for (String var29 : var10) {
                     Zone var32 = FLPVZones.get(var29);
                     if (var32 != null) {
                        FLPVUnitPerks.onIndustryHit(var26, sideOf(var32), true, hpPercent(var29));
                     }
                  }
               }
            }
         }
      }
   }

   public static synchronized void creditHitAt(ServerLevel var0, Vec3 var1, Entity var2) {
      if (var2 instanceof ServerPlayer var3 && var0 != null && var1 != null) {
         String var4 = var0.dimension().location().toString();

         for (Zone var6 : zones()) {
            if ((var6.dimension == null || var6.dimension.equals(var4))
               && !(var1.x < var6.minX - 6.0)
               && !(var1.x > var6.maxX + 6.0)
               && !(var1.y < var6.minY - 6.0)
               && !(var1.y > var6.maxY + 6.0)
               && !(var1.z < var6.minZ - 6.0)
               && !(var1.z > var6.maxZ + 6.0)) {
               FLPVIndustry.State var7 = stateOf(var6);
               if (var7 != null && var7.captured && !(var7.hp <= 0.0)) {
                  FLPVSmoke.strike(var0, var1, var6);
                  FLPVUnitPerks.onIndustryHit(var3, sideOf(var6), true, hpPercent(var6.id));
                  return;
               }
            }
         }
      }
   }

   public static int materialsPerPercent() {
      return Math.max(1, FLPVPriceBook.scaleInt(config().materialsPerPercent) * Math.max(1, FLPVTrophies.config().dollarsPerMaterial));
   }

   public static synchronized int materialsNeeded(Zone var0) {
      FLPVIndustry.State var1 = stateOf(var0);
      if (var1 != null && var1.captured) {
         double var2 = Math.max(0.0, 100.0 - var1.hp - var1.funded);
         return (int)Math.ceil(var2 * materialsPerPercent() - 1.0E-9);
      } else {
         return 0;
      }
   }

   public static synchronized int fund(Zone var0, int var1, double var2, String var4) {
      FLPVIndustry.State var5 = stateOf(var0);
      if (var5 != null && var5.captured && var1 > 0) {
         int var6 = materialsPerPercent();
         double var7 = Math.max(1.0, var2);
         double var9 = Math.max(0.0, 100.0 - var5.hp - var5.funded);
         int var11 = (int)Math.ceil(var9 * var6 / var7 - 1.0E-9);
         int var12 = Math.min(var1, var11);
         if (var12 <= 0) {
            return 0;
         } else {
            if (var5.funded <= 1.0E-9) {
               var5.lastRepairMs = now();
            }

            var5.funded = Math.min(100.0 - var5.hp, var5.funded + var12 * var7 / var6);
            var5.lastPayer = var4 == null ? "" : var4;
            dirty = true;
            return var12;
         }
      } else {
         return 0;
      }
   }

   public static synchronized long etaSeconds(Zone var0) {
      FLPVIndustry.State var1 = stateOf(var0);
      return var1 != null && !(var1.funded <= 1.0E-9) ? (long)Math.ceil(var1.funded * config().fullRepairMinutes * 60.0 / 100.0) : 0L;
   }

   private static int queueRestore(String var0, FLPVIndustry.Snapshot var1, int var2) {
      int var3 = 0;

      for (int var4 = var1.missing.nextSetBit(0); var4 >= 0 && var3 < var2; var4 = var1.missing.nextSetBit(var4 + 1)) {
         if (!var1.queued.get(var4)) {
            var1.queued.set(var4);
            RESTORE.add(new FLPVIndustry.Restore(var0, var4));
            var3++;
         }
      }

      return var3;
   }

   private static int missingNotQueued(FLPVIndustry.Snapshot var0) {
      BitSet var1 = (BitSet)var0.missing.clone();
      var1.andNot(var0.queued);
      return var1.cardinality();
   }

   private static void repairStep(MinecraftServer var0, Zone var1, FLPVIndustry.State var2, long var3) {
      if (var2.funded <= 1.0E-9) {
         var2.lastRepairMs = var3;
      } else {
         FLPVIndustry.Snapshot var5 = snapshot(var0, var1);
         double var6 = var2.hp;
         double var8 = 100.0 - var6;
         if (var8 <= 1.0E-9) {
            var2.hp = 100.0;
            var2.funded = 0.0;
            if (var5 != null) {
               queueRestore(var1.id, var5, Integer.MAX_VALUE);
            }

            dirty = true;
         } else {
            long var10 = var3 - var2.lastRepairMs;
            if (var10 > 0L) {
               var2.lastRepairMs = var3;
               double var12 = 100.0 / Math.max(1L, config().fullRepairMinutes * 60000L);
               double var14 = Math.min(Math.min(var2.funded, var10 * var12), var8);
               var2.hp = var6 + var14;
               var2.funded -= var14;
               dirty = true;
               if (var5 != null) {
                  int var16 = missingNotQueued(var5);
                  if (var2.hp >= 99.999999) {
                     queueRestore(var1.id, var5, Integer.MAX_VALUE);
                  } else if (var16 > 0 && var8 > 0.0) {
                     double var17 = var16 * var14 / var8 + var2.restoreCarry;
                     int var19 = (int)Math.floor(var17);
                     var2.restoreCarry = var17 - var19;
                     if (var19 > 0) {
                        queueRestore(var1.id, var5, var19);
                     }
                  }
               }

               if (var2.hp >= 99.999999) {
                  var2.hp = 100.0;
                  var2.funded = 0.0;
                  var2.restoreCarry = 0.0;
                  alert(var1, var2, "§a" + nameOf(var1) + " отремонтирована: прочность 100 %.", true);
               }
            }
         }
      }
   }

   private static void tickRestore(MinecraftServer var0, int var1) {
      int var2 = RESTORE.size();

      for (int var3 = 0; var3 < var2 && var1 > 0; var3++) {
         FLPVIndustry.Restore var4 = RESTORE.poll();
         if (var4 == null) {
            return;
         }

         Zone var5 = FLPVZones.get(var4.zoneId());
         FLPVIndustry.State var6 = stateOf(var5);
         FLPVIndustry.Snapshot var7 = var5 == null ? null : SNAPSHOTS.get(var5.id.toLowerCase(Locale.ROOT));
         if (var5 != null && var6 != null && var7 != null && var4.index() < var7.size) {
            ServerLevel var8 = levelOf(var0, var7.dim);
            if (var8 != null) {
               BlockPos var9 = var7.posOf(var4.index());
               if (!var8.hasChunkAt(var9)) {
                  RESTORE.add(var4);
               } else {
                  BlockState var10 = var7.stateOf(var4.index());
                  BlockState var11 = var8.getBlockState(var9);
                  if (gone(var11, var10)) {
                     var8.setBlock(var9, var10, 50);
                     var1--;
                  }

                  unmark(var6, var7, var4.index());
               }
            }
         }
      }
   }

   private static FLPVIndustry.Snapshot snapshot(MinecraftServer var0, Zone var1) {
      String var2 = var1.id.toLowerCase(Locale.ROOT);
      FLPVIndustry.Snapshot var3 = SNAPSHOTS.get(var2);
      if (var3 != null) {
         return var3;
      } else {
         FLPVIndustry.State var4 = stateOf(var1);
         if (var4 != null && var4.captured) {
            var3 = loadSnapshot(var0, var1.id);
            if (var3 != null && var3.sameBox(var1)) {
               SNAPSHOTS.put(var2, var3);
               return var3;
            } else {
               FLPV.LOGGER.warn("Industrial zone {}: no snapshot that fits the zone, it is taken again as it stands", var1.id);
               zoneCreated(var0 == null ? null : levelOf(var0, var1.dimension), var1, var4.hasPoint ? new Vec3(var4.px, var4.py, var4.pz) : null);
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static void tickCaptures(MinecraftServer var0, int var1) {
      if (!CAPTURES.isEmpty()) {
         Iterator var2 = CAPTURES.entrySet().iterator();

         while (var2.hasNext() && var1 > 0) {
            FLPVIndustry.Capture var3 = (FLPVIndustry.Capture)((Entry)var2.next()).getValue();
            Zone var4 = FLPVZones.get(var3.zoneId);
            if (var4 == null) {
               var2.remove();
            } else {
               ServerLevel var5 = levelOf(var0, var4.dimension);
               if (var5 == null) {
                  var2.remove();
               } else {
                  FLPVIndustry.Snapshot var6 = var3.snap;
                  if (var3.cursor == 0L) {
                     var6.dim = var4.dimension == null ? "" : var4.dimension;
                     var6.minX = (int)Math.floor(var4.minX);
                     var6.minY = (int)Math.floor(var4.minY);
                     var6.minZ = (int)Math.floor(var4.minZ);
                     var6.sx = boxSize(var4.minX, var4.maxX);
                     var6.sy = boxSize(var4.minY, var4.maxY);
                     var6.sz = boxSize(var4.minZ, var4.maxZ);
                  }

                  long var7 = (long)var6.sx * var6.sy * var6.sz;
                  List var9 = var4.type == ZoneType.INDUSTRY ? subZonesIn(var4) : List.of();
                  MutableBlockPos var10 = new MutableBlockPos();

                  while (var3.cursor < var7 && var1 > 0) {
                     long var11 = var3.cursor++;
                     var1--;
                     int var13 = (int)(var11 % var6.sx);
                     int var14 = (int)(var11 / var6.sx % var6.sz);
                     int var15 = (int)(var11 / ((long)var6.sx * var6.sz));
                     var10.set(var6.minX + var13, var6.minY + var15, var6.minZ + var14);
                     if (var9.isEmpty() || !insideAny(var9, var6.dim, var10)) {
                        BlockState var16 = var5.getBlockState(var10);
                        if (!ignored(var16)) {
                           Integer var17 = var3.index.get(var16);
                           if (var17 == null) {
                              var17 = var6.palette.size();
                              var6.palette.add(var16);
                              var3.index.put(var16, var17);
                           }

                           if (var3.size == var3.pos.length) {
                              var3.pos = Arrays.copyOf(var3.pos, var3.size * 2);
                              var3.pal = Arrays.copyOf(var3.pal, var3.size * 2);
                           }

                           if (!natural(var16) && !minor(var16)) {
                              var3.structure.set(var3.size);
                           }

                           var3.pos[var3.size] = FLPVIndustry.Snapshot.pack(var13, var15, var14);
                           var3.pal[var3.size] = var17;
                           var3.size++;
                        }
                     }
                  }

                  if (var3.cursor >= var7) {
                     var6.pos = Arrays.copyOf(var3.pos, var3.size);
                     var6.pal = Arrays.copyOf(var3.pal, var3.size);
                     var6.size = var3.size;
                     var6.structure = var3.structure;
                     var6.missing = new BitSet();
                     FLPVIndustry.State var18 = ensureState(var4);
                     var18.snapshotBlocks = var3.size;
                     var18.structureBlocks = var3.structure.cardinality();
                     var18.captured = true;
                     var18.hp = 100.0;
                     var18.lostAll = 0;
                     var18.lostStructure = 0;
                     var18.funded = 0.0;
                     var18.checkCursor = 0;
                     SNAPSHOTS.put(var4.id.toLowerCase(Locale.ROOT), var6);
                     saveSnapshot(var4.id, var6);
                     dirty = true;
                     var2.remove();
                     FLPV.LOGGER
                        .info(
                           "Industrial zone {}: snapshot taken, {} blocks, {} of them structure",
                           new Object[]{var4.id, var18.snapshotBlocks, var18.structureBlocks}
                        );
                  }
               }
            }
         }
      }
   }

   private static List<Zone> subZonesIn(Zone var0) {
      ArrayList var1 = new ArrayList();

      for (Zone var3 : FLPVZones.all()) {
         if (FLPVFactoryAreas.isSubZone(var3.type)
            && (var3.dimension == null || var0.dimension == null || var3.dimension.equals(var0.dimension))
            && var3.minX < var0.maxX
            && var3.maxX > var0.minX
            && var3.minY < var0.maxY
            && var3.maxY > var0.minY
            && var3.minZ < var0.maxZ
            && var3.maxZ > var0.minZ) {
            var1.add(var3);
         }
      }

      return var1;
   }

   private static boolean insideAny(List<Zone> var0, String var1, BlockPos var2) {
      for (Zone var4 : var0) {
         if (var4.contains(var1, var2.getX() + 0.5, var2.getY() + 0.5, var2.getZ() + 0.5)) {
            return true;
         }
      }

      return false;
   }

   private static void excludeFromIndustry(MinecraftServer var0, Zone var1) {
      if (var0 != null && FLPVFactoryAreas.isSubZone(var1.type)) {
         for (Zone var3 : zones()) {
            if (var3.type == ZoneType.INDUSTRY && subZonesIn(var3).contains(var1)) {
               FLPVIndustry.State var4 = stateOf(var3);
               FLPVIndustry.Snapshot var5 = var4 != null && var4.captured ? snapshot(var0, var3) : null;
               if (var5 != null) {
                  int var6 = 0;
                  BitSet var7 = new BitSet();
                  BitSet var8 = new BitSet();

                  for (int var9 = 0; var9 < var5.size; var9++) {
                     BlockPos var10 = var5.posOf(var9);
                     if (!var1.contains(var5.dim, var10.getX() + 0.5, var10.getY() + 0.5, var10.getZ() + 0.5)) {
                        var5.pos[var6] = var5.pos[var9];
                        var5.pal[var6] = var5.pal[var9];
                        if (var5.structure.get(var9)) {
                           var7.set(var6);
                        }

                        if (var5.missing.get(var9)) {
                           var8.set(var6);
                        }

                        var6++;
                     }
                  }

                  if (var6 != var5.size) {
                     var5.size = var6;
                     var5.pos = Arrays.copyOf(var5.pos, var6);
                     var5.pal = Arrays.copyOf(var5.pal, var6);
                     var5.structure = var7;
                     var5.missing = var8;
                     var5.queued = new BitSet();
                     var5.dirty = true;
                     RESTORE.removeIf(var1x -> var1x.zoneId().equalsIgnoreCase(var3.id));
                     var4.snapshotBlocks = var6;
                     var4.structureBlocks = var7.cardinality();
                     var4.lostAll = var8.cardinality();
                     BitSet var11 = (BitSet)var8.clone();
                     var11.and(var7);
                     var4.lostStructure = var11.cardinality();
                     var4.checkCursor = 0;
                     dirty = true;
                  }
               }
            }
         }
      }
   }

   public static synchronized void finishCapturesNow(MinecraftServer var0) {
      tickCaptures(var0, Integer.MAX_VALUE);
   }

   public static synchronized boolean captureNow(MinecraftServer var0, Zone var1) {
      if (var1 != null && var0 != null) {
         String var2 = var1.id.toLowerCase(Locale.ROOT);
         FLPVIndustry.State var3 = stateOf(var1);
         if (var3 == null || !var3.captured && !CAPTURES.containsKey(var2)) {
            zoneCreated(levelOf(var0, var1.dimension), var1, var3 != null && var3.hasPoint ? new Vec3(var3.px, var3.py, var3.pz) : null);
         }

         FLPVIndustry.Capture var4 = CAPTURES.remove(var2);
         if (var4 != null) {
            LinkedHashMap var5 = new LinkedHashMap<>(CAPTURES);
            CAPTURES.clear();
            CAPTURES.put(var2, var4);
            tickCaptures(var0, Integer.MAX_VALUE);
            CAPTURES.putAll(var5);
         }

         FLPVIndustry.State var6 = stateOf(var1);
         return var6 != null && var6.captured;
      } else {
         return false;
      }
   }

   public static synchronized void setHpForTests(Zone var0, double var1) {
      FLPVIndustry.State var3 = stateOf(var0);
      if (var3 != null) {
         var3.hp = Math.max(0.0, Math.min(100.0, var1));
         dirty = true;
      }
   }

   private static void tickCheck(MinecraftServer var0, int var1) {
      List var2 = zones();
      if (!var2.isEmpty()) {
         int var3 = var2.size();

         while (var1 > 0 && var3-- > 0) {
            if (checkZone >= var2.size()) {
               checkZone = 0;
            }

            Zone var4 = (Zone)var2.get(checkZone);
            FLPVIndustry.State var5 = stateOf(var4);
            FLPVIndustry.Snapshot var6 = var5 != null && var5.captured ? snapshot(var0, var4) : null;
            ServerLevel var7 = var6 == null ? null : levelOf(var0, var6.dim);
            if (var6 != null && var7 != null && var6.size != 0) {
               MutableBlockPos var8 = new MutableBlockPos();
               LevelChunk var9 = null;

               while (var1 > 0 && var5.checkCursor < var6.size) {
                  int var10 = var5.checkCursor++;
                  var1--;
                  int var11 = var6.pos[var10];
                  var8.set(var6.minX + (var11 & 1023), var6.minY + (var11 >>> 20), var6.minZ + (var11 >>> 10 & 1023));
                  if (var9 == null || var9.getPos().x != var8.getX() >> 4 || var9.getPos().z != var8.getZ() >> 4) {
                     var9 = var7.getChunkSource().getChunkNow(var8.getX() >> 4, var8.getZ() >> 4);
                  }

                  if (var9 != null) {
                     boolean var12 = gone(var9.getBlockState(var8), var6.stateOf(var10));
                     if (var12) {
                        if (!var6.missing.get(var10)) {
                           markMissing(var4, var5, var6, var10, "блоки разрушены");
                        }
                     } else if (var6.missing.get(var10) && !var6.queued.get(var10)) {
                        unmark(var5, var6, var10);
                     }
                  }
               }

               if (var5.checkCursor >= var6.size) {
                  var5.checkCursor = 0;
                  checkZone++;
               }
            } else {
               checkZone++;
            }
         }
      }
   }

   public static synchronized int breakRandom(MinecraftServer var0, Zone var1, int var2, String var3) {
      captureNow(var0, var1);
      FLPVIndustry.State var4 = stateOf(var1);
      FLPVIndustry.Snapshot var5 = var1 != null && var0 != null ? snapshot(var0, var1) : null;
      ServerLevel var6 = var5 == null ? null : levelOf(var0, var5.dim);
      if (var4 != null && var5 != null && var6 != null && var5.size != 0) {
         ArrayList<Integer> var7 = new ArrayList<>();

         for (int var8 = var5.structure.nextSetBit(0); var8 >= 0 && var8 < var5.size; var8 = var5.structure.nextSetBit(var8 + 1)) {
            if (!var5.missing.get(var8)) {
               var7.add(var8);
            }
         }

         Collections.shuffle(var7);
         int var12 = 0;

         for (int var10 : var7) {
            if (var12 >= var2) {
               break;
            }

            BlockPos var11 = var5.posOf(var10);
            if (var6.hasChunkAt(var11)) {
               if (var6.getBlockState(var11).getBlock() == var5.stateOf(var10).getBlock()) {
                  var6.destroyBlock(var11, false);
               }

               markMissing(var1, var4, var5, var10, var3 == null ? "проверка" : var3);
               var12++;
            }
         }

         return var12;
      } else {
         return 0;
      }
   }

   public static synchronized void checkNow(MinecraftServer var0, Zone var1) {
      FLPVIndustry.State var2 = stateOf(var1);
      if (var2 != null) {
         var2.checkCursor = 0;
         List<Zone> var3 = zones();
         checkZone = Math.max(0, var3.indexOf(var3.stream().filter(var1x -> var1x.id.equals(var1.id)).findFirst().orElse(null)));
         FLPVIndustry.Snapshot var4 = snapshot(var0, var1);
         if (var4 != null) {
            tickCheck(var0, var4.size);
         }
      }
   }

   static boolean wipeRunning(long var0) {
      FLPVWipe.Snapshot var2 = FLPVWipe.snapshot();
      return var2.active() && var0 >= var2.startMs() && var0 < var2.endMs();
   }

   private static void produce(MinecraftServer var0, Zone var1, FLPVIndustry.State var2, long var3) {
      FLPVIndustry.Config var5 = config();
      long var6 = Math.max(10L, (long)var5.oilIntervalSeconds) * 1000L;
      FLPVTeam var8 = sideOf(var1);
      FLPVOrgs.Org var9 = pmcOf(var1);
      if (var2.lastProduceMs > 0L && (var8.isPlayable() || var9 != null) && wipeRunning(var3)) {
         if (var2.dayStartMs <= 0L || var3 - var2.dayStartMs >= 86400000L) {
            var2.dayStartMs = var3;
            var2.dayProduced = 0;
         }

         long var10 = (var3 - var2.lastProduceMs) / var6;
         if (var10 > 0L) {
            var2.lastProduceMs += var10 * var6;
            dirty = true;
            int var12 = Math.max(1, FLPVTrophies.config().dollarsPerMaterial);
            long var13 = var10 * (long)Math.floor(var5.oilAmount * var12 * qualityOf(var1) * FLPVJobIncome.moneyFactor() + 1.0E-9);
            var2.stock = 0;
            long var15 = Math.min(var13, (long)Math.max(0, FLPVJobIncome.cap(var5.oilDailyCap) * var12 - var2.dayProduced));
            if (var15 > 0L) {
               if (var9 != null) {
                  FLPVOrgs.payTreasury(var9, Math.round(var15 * 1.5), 0, "нефтекачка " + nameOf(var1), true);
                  var2.dayProduced += (int)var15;
               } else {
                  long var17 = FLPVTreasury.addDollars(var8, var15);
                  if (var17 > 0L) {
                     var2.dayProduced += (int)var17;
                     FLPVTreasuryLog.record(var8, 0, FLPVTreasuryLog.Kind.INCOME, "Нефтекачка", var17, 0, "нефтекачка " + nameOf(var1));
                     FLPVTreasury.syncTeam(var0, var8);
                  }
               }
            }
         }
      } else {
         if (var2.lastProduceMs != var3) {
            var2.lastProduceMs = var3;
            dirty = true;
         }
      }
   }

   public static synchronized int stockOf(Zone var0) {
      FLPVIndustry.State var1 = stateOf(var0);
      return var1 == null ? 0 : var1.stock;
   }

   private static ZoneType typeOf(String var0) {
      if (var0 == null) {
         return null;
      } else {
         return switch (var0) {
            case "factory" -> ZoneType.FACTORY;
            case "mine" -> ZoneType.MINE;
            case "oil" -> ZoneType.OIL;
            case "industry" -> ZoneType.INDUSTRY;
            default -> null;
         };
      }
   }

   public static Zone zoneNear(String var0, double var1, double var3, double var5, ZoneType var7) {
      Zone var8 = null;
      double var9 = Double.MAX_VALUE;

      for (Zone var12 : FLPVZones.all()) {
         if (var12.type == var7 && (var12.dimension == null || var12.dimension.equals(var0))) {
            double var13 = Math.max(0.0, Math.max(var12.minX - var1, var1 - var12.maxX));
            double var15 = Math.max(0.0, Math.max(var12.minY - var3, var3 - var12.maxY));
            double var17 = Math.max(0.0, Math.max(var12.minZ - var5, var5 - var12.maxZ));
            double var19 = var13 * var13 + var15 * var15 + var17 * var17;
            if (var19 <= 256.0 && var19 < var9) {
               var9 = var19;
               var8 = var12;
            }
         }
      }

      return var8;
   }

   public static synchronized double qualityAt(String var0, double var1, double var3, double var5, String var7) {
      ZoneType var8 = typeOf(var7);
      Zone var9 = var8 == null ? null : zoneNear(var0, var1, var3, var5, var8);
      return var9 == null ? 1.0 : qualityOf(var9);
   }

   public static synchronized double qualityOf(Zone var0) {
      if (var0 == null) {
         return 1.0;
      } else {
         double var1 = hpPercent(var0.id) / 100.0;
         if (var0.type != ZoneType.INDUSTRY) {
            Zone var3 = industryAt(var0.dimension, (var0.minX + var0.maxX) / 2.0, (var0.minY + var0.maxY) / 2.0, (var0.minZ + var0.maxZ) / 2.0);
            if (var3 != null) {
               var1 *= hpPercent(var3.id) / 100.0;
            }
         }

         return Math.max(0.0, Math.min(1.0, var1));
      }
   }

   public static List<Zone> zonesOf(String var0) {
      ArrayList var1 = new ArrayList();

      for (Zone var3 : FLPVZones.all()) {
         if (FLPVFactoryAreas.isIndustrial(var3.type) && (var3.dimension == null || var3.dimension.equals(var0))) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static boolean blastBreaks(Level var0, BlockPos var1) {
      return var0 != null && var1 != null ? blastBreaks(zonesOf(var0.dimension().location().toString()), var0.dimension().location().toString(), var1) : false;
   }

   public static boolean blastBreaks(List<Zone> var0, String var1, BlockPos var2) {
      boolean var3 = FLPVBridges.contains(var1, var2.getX(), var2.getY(), var2.getZ());
      if ((!var0.isEmpty() || var3) && !FLPVServerEvents.isInAnyBase(var2.getX(), var2.getZ())) {
         double var4 = var2.getX() + 0.5;
         double var6 = var2.getY() + 0.5;
         double var8 = var2.getZ() + 0.5;
         if (FLPVPmcZones.inAnyBase(var1, var4, var6, var8)) {
            return false;
         } else if (var3) {
            return true;
         } else {
            for (Zone var11 : var0) {
               if (var11.contains(var1, var4, var6, var8)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean zoneAround(String var0, double var1, double var3, double var5, double var7) {
      for (Zone var10 : zones()) {
         if ((var10.dimension == null || var10.dimension.equals(var0))
            && var1 >= var10.minX - var7
            && var1 <= var10.maxX + var7
            && var3 >= var10.minY - var7
            && var3 <= var10.maxY + var7
            && var5 >= var10.minZ - var7
            && var5 <= var10.maxZ + var7) {
            return true;
         }
      }

      return false;
   }

   public static List<Zone> servedBy(FLPVDummyEntity var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         String var2 = var0.level().dimension().location().toString();
         Set var3 = var0.isMine() ? Set.of(ZoneType.MINE) : Set.of(ZoneType.FACTORY, ZoneType.OIL, ZoneType.LUMBER);
         Zone var4 = industryAt(var2, var0.getX(), var0.getY(), var0.getZ());
         FLPVTeam var5 = FLPVTeam.byId(var0.getFactionId());
         FLPVTeam var6 = var5.isPlayable() ? var5 : (var4 == null ? FLPVTeam.NONE : FLPVTeam.parse(var4.side));
         int var7 = config().serveRadius;
         FLPVOrgs.Org var8 = var0.pmcOrg() != null && !var0.pmcOrg().isEmpty() ? FLPVOrgs.byId(var0.pmcOrg()) : null;

         for (Zone var10 : zones()) {
            if (var3.contains(var10.type) && (var10.dimension == null || var10.dimension.equals(var2))) {
               FLPVOrgs.Org var11 = var8 == null ? null : pmcOf(var10);
               if (var11 != null) {
                  if (var11.id.equals(var8.id)) {
                     var1.add(var10);
                  }
               } else {
                  double var12 = (var10.minX + var10.maxX) / 2.0;
                  double var14 = (var10.minY + var10.maxY) / 2.0;
                  double var16 = (var10.minZ + var10.maxZ) / 2.0;
                  boolean var18;
                  if (!var0.isMine()
                     || var10.type != ZoneType.MINE
                     || (!var6.isPlayable() || sideOf(var10) != var6)
                        && (
                           !(Math.abs(var12 - var0.getX()) <= var7 + (var10.maxX - var10.minX) / 2.0)
                              || !(Math.abs(var16 - var0.getZ()) <= var7 + (var10.maxZ - var10.minZ) / 2.0)
                        )) {
                     if (var4 != null) {
                        var18 = var10 == var4 || var10.id.equals(var4.id) || var4.contains(var2, var12, var14, var16);
                     } else {
                        var18 = var10.type != ZoneType.INDUSTRY
                           && Math.abs(var12 - var0.getX()) <= var7 + (var10.maxX - var10.minX) / 2.0
                           && Math.abs(var16 - var0.getZ()) <= var7 + (var10.maxZ - var10.minZ) / 2.0;
                     }
                  } else {
                     var18 = true;
                  }

                  if (var18) {
                     FLPVTeam var19 = sideOf(var10);
                     if (!var6.isPlayable() || !var19.isPlayable() || var19 == var6) {
                        var1.add(var10);
                     }
                  }
               }
            }
         }

         var1.sort(Comparator.<Zone>comparingInt(var0x -> var0x.type == ZoneType.INDUSTRY ? 1 : 0).thenComparing(var0x -> var0x.id));
         return var1;
      }
   }

   public static synchronized String statusLine(Zone var0) {
      FLPVIndustry.State var1 = stateOf(var0);
      if (var1 == null) {
         return "состояние ещё не создано";
      } else if (!var1.captured) {
         FLPVIndustry.Capture var5 = CAPTURES.get(var0.id.toLowerCase(Locale.ROOT));
         long var3 = (long)boxSize(var0.minX, var0.maxX) * boxSize(var0.minY, var0.maxY) * boxSize(var0.minZ, var0.maxZ);
         return "снимается: " + (var5 == null ? 0 : (int)(100L * var5.cursor / Math.max(1L, var3))) + " %";
      } else {
         StringBuilder var2 = new StringBuilder();
         var2.append("прочность ")
            .append((int)Math.floor(var1.hp))
            .append(" %, построек ")
            .append(var1.structureBlocks)
            .append(" блоков, потеряно ")
            .append(var1.lostStructure)
            .append(" (")
            .append(String.format(Locale.ROOT, "%.1f", var1.structureBlocks <= 0 ? 0.0 : 100.0 * var1.lostStructure / var1.structureBlocks))
            .append(" %)");
         if (var1.lostAll > var1.lostStructure) {
            var2.append(", грунта ").append(var1.lostAll - var1.lostStructure);
         }

         if (var1.funded > 1.0E-9) {
            var2.append(", ремонт оплачен на ")
               .append(String.format(Locale.ROOT, "%.1f", var1.funded))
               .append(" % (")
               .append(etaSeconds(var0) / 60L)
               .append(" мин)");
         }

         if (var0.type == ZoneType.OIL) {
            var2.append(", в казну за сутки ")
               .append(var1.dayProduced)
               .append("/")
               .append(FLPVJobIncome.cap(config().oilDailyCap) * Math.max(1, FLPVTrophies.config().dollarsPerMaterial))
               .append(" $")
               .append(wipeRunning(now()) ? "" : " (вайп не идёт: не качает)");
         }

         return var2.toString();
      }
   }

   public static synchronized void process(MinecraftServer var0, long var1) {
      if (var0 != null) {
         for (Zone var4 : zones()) {
            String var5 = var4.id.toLowerCase(Locale.ROOT);
            FLPVIndustry.State var6 = st().zones.get(var5);
            if (var6 == null || !var6.captured && !CAPTURES.containsKey(var5)) {
               zoneCreated(levelOf(var0, var4.dimension), var4, var6 != null && var6.hasPoint ? new Vec3(var6.px, var6.py, var6.pz) : null);
            } else if (var6.captured) {
               repairStep(var0, var4, var6, var1);
               if (var4.type == ZoneType.OIL) {
                  produce(var0, var4, var6, var1);
               }
            }
         }

         int var9 = 1;

         for (Zone var12 : zones()) {
            var9 = var9 * 31 + var12.id.hashCode() * 7 + hpPercent(var12.id);
         }

         if (var9 != lastHudHash) {
            lastHudHash = var9;
            FLPVFactoryPlant.industryChanged();
         }

         HashSet var11 = new HashSet();

         for (Zone var16 : zones()) {
            var11.add(var16.id.toLowerCase(Locale.ROOT));
         }

         for (String var17 : new ArrayList<>(st().zones.keySet())) {
            if (!var11.contains(var17)) {
               zoneDeleted(var17);
            }
         }

         long var15 = System.currentTimeMillis();
         if (var15 - lastSaveMs > 10000L) {
            lastSaveMs = var15;

            for (Entry var8 : SNAPSHOTS.entrySet()) {
               if (((FLPVIndustry.Snapshot)var8.getValue()).dirty) {
                  saveSnapshot((String)var8.getKey(), (FLPVIndustry.Snapshot)var8.getValue());
               }
            }

            if (dirty) {
               saveState();
            }
         }
      }
   }

   public static synchronized void saveAll() {
      for (Entry var1 : SNAPSHOTS.entrySet()) {
         if (((FLPVIndustry.Snapshot)var1.getValue()).dirty) {
            saveSnapshot((String)var1.getKey(), (FLPVIndustry.Snapshot)var1.getValue());
         }
      }

      saveState();
   }

   public static synchronized void tickForTests(MinecraftServer var0) {
      FLPVIndustry.Config var1 = config();
      tickCaptures(var0, var1.captureBlocksPerTick);
      tickCheck(var0, var1.checkBlocksPerTick);
      tickRestore(var0, Integer.MAX_VALUE);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         synchronized (FLPVIndustry.class) {
            FLPVIndustry.Config var3 = config();
            tickCaptures(var1, var3.captureBlocksPerTick);
            tickCheck(var1, var3.checkBlocksPerTick);
            tickRestore(var1, var3.restoreBlocksPerTick);
         }

         if (++tickCounter >= 20) {
            tickCounter = 0;
            process(var1, now());
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVIndustry.class) {
         if (state != null) {
            saveAll();
         }
      }
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         for (ServerLevel var3 : var0.getAllLevels()) {
            if (var3.dimension().location().toString().equals(var1 == null ? "minecraft:overworld" : var1)) {
               return var3;
            }
         }

         return null;
      }
   }

   public static void notifyTeam(MinecraftServer var0, FLPVTeam var1, String var2) {
      if (var0 != null) {
         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            FLPVTeam var5 = FLPVTeams.teamOf(var4);
            if (var1 == FLPVTeam.NONE ? var5.isPlayable() : var5 == var1) {
               var4.sendSystemMessage(Component.literal(var2));
            }
         }
      }
   }

   public static void log(String var0, String var1, String var2) {
      FLPVActionLog.log(var0, "Промзона", var1, var2);
   }

   public static MinecraftServer server() {
      return ServerLifecycleHooks.getCurrentServer();
   }

   static int own(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      return var1 == null ? 0 : Math.max(0, var1.dollars);
   }

   public static boolean takeOwn(ServerPlayer var0, int var1, String var2) {
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var3 != null && var3.dollars >= var1) {
         FLPVBank.note(var0.getGameProfile().getName(), var2);
         var3.dollars = (int)Math.min(2147483647L, (long)var3.dollars - var1);
         FLPVUserDataManager.saveUserData(var0.getUUID(), var3);
         FLPVUserDataManager.triggerSync(var0);
         return true;
      } else {
         return false;
      }
   }

   public static String takeMaterials(ServerPlayer var0, FLPVTeam var1, int var2, boolean var3) {
      if (var2 <= 0) {
         return null;
      } else {
         if (var3) {
            if (!FLPVTreasury.takeDollars(var1, var2)) {
               return "Не хватает долларов в казне стороны: нужно " + var2 + " $.";
            }

            FLPVTreasuryLog.record(var1, 0, FLPVTreasuryLog.Kind.SPEND, var0.getGameProfile().getName(), -var2, 0, "ремонт промзоны");
         } else if (!takeOwn(var0, var2, "Ремонт промзоны")) {
            return "Не хватает ваших долларов: нужно " + var2 + " $.";
         }

         FLPVMaterials.sync(var0);
         return null;
      }
   }

   private static final class Capture {
      final String zoneId;
      final FLPVIndustry.Snapshot snap = new FLPVIndustry.Snapshot();
      final Map<BlockState, Integer> index = new HashMap<>();
      long cursor;
      int[] pos = new int[4096];
      int[] pal = new int[4096];
      int size;
      final BitSet structure = new BitSet();

      Capture(String var1) {
         this.zoneId = var1;
      }
   }

   public static final class Config {
      public int fullRepairMinutes = 30;
      public int materialsPerPercent = 10;
      public double hpPerLostPercent = 5.0;
      public int configVersion = 0;
      public int oilAmount = 50;
      public int oilIntervalSeconds = 900;
      public int oilStoreCap = 3000;
      public int oilDailyCap = 10000;
      public int oilMaxWaitingCrates = 6;
      public int serveRadius = 96;
      public int captureBlocksPerTick = 120000;
      public int checkBlocksPerTick = 5000;
      public int restoreBlocksPerTick = 300;
   }

   private static final class FileState {
      FLPVIndustry.Config config = new FLPVIndustry.Config();
      Map<String, FLPVIndustry.State> zones = new LinkedHashMap<>();
   }

   private record Restore(String zoneId, int index) {
   }

   static final class Snapshot {
      String dim = "";
      int minX;
      int minY;
      int minZ;
      int sx;
      int sy;
      int sz;
      final List<BlockState> palette = new ArrayList<>();
      int[] pos = new int[0];
      int[] pal = new int[0];
      int size;
      BitSet structure = new BitSet();
      BitSet missing = new BitSet();
      transient BitSet queued = new BitSet();
      transient boolean dirty;

      static int pack(int var0, int var1, int var2) {
         return var0 | var2 << 10 | var1 << 20;
      }

      int indexOf(int var1, int var2, int var3) {
         int var4 = var1 - this.minX;
         int var5 = var2 - this.minY;
         int var6 = var3 - this.minZ;
         if (var4 >= 0 && var5 >= 0 && var6 >= 0 && var4 < this.sx && var5 < this.sy && var6 < this.sz) {
            int var7 = Arrays.binarySearch(this.pos, 0, this.size, pack(var4, var5, var6));
            return var7 >= 0 ? var7 : -1;
         } else {
            return -1;
         }
      }

      BlockPos posOf(int var1) {
         int var2 = this.pos[var1];
         return new BlockPos(this.minX + (var2 & 1023), this.minY + (var2 >>> 20), this.minZ + (var2 >>> 10 & 1023));
      }

      BlockState stateOf(int var1) {
         return this.palette.get(this.pal[var1]);
      }

      boolean sameBox(Zone var1) {
         return this.dim.equals(var1.dimension == null ? "" : var1.dimension)
            && this.minX == (int)Math.floor(var1.minX)
            && this.minY == (int)Math.floor(var1.minY)
            && this.minZ == (int)Math.floor(var1.minZ)
            && this.sx == FLPVIndustry.boxSize(var1.minX, var1.maxX)
            && this.sy == FLPVIndustry.boxSize(var1.minY, var1.maxY)
            && this.sz == FLPVIndustry.boxSize(var1.minZ, var1.maxZ);
      }
   }

   public static final class State {
      public String id = "";
      public double hp = 100.0;
      public int structureBlocks;
      public int snapshotBlocks;
      public boolean captured;
      public int lostStructure;
      public int lostAll;
      public double funded;
      public long lastRepairMs;
      public String lastPayer = "";
      public int stock;
      public long lastProduceMs;
      public long dayStartMs;
      public int dayProduced;
      public boolean hasPoint;
      public double px;
      public double py;
      public double pz;
      public transient int checkCursor;
      public transient long lastAlertMs;
      public transient double restoreCarry;
   }
}
