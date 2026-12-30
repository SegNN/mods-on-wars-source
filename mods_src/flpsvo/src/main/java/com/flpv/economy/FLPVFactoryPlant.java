package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.block.DryGrassBlock;
import com.flpv.block.LatheBlock;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.industry.FLPVIndustry;
import com.flpv.industry.FLPVIndustryQuality;
import com.flpv.network.FLPVFactorySyncS2CPacket;
import com.flpv.network.FLPVMachineModeS2CPacket;
import com.flpv.network.FLPVMachineStartS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVNpcResultS2CPacket;
import com.flpv.network.FLPVRepairStartS2CPacket;
import com.flpv.pvd.CrateYard;
import com.flpv.pvd.PvdCargo;
import com.flpv.pvd.PvdOwner;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.util.FLPVPressClock;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVFactoryPlant {
   public static final int REPAIR_MS = 30000;
   public static final int MACHINE_MS = 32000;
   public static final long MACHINE_COOLDOWN_MS = 10000L;
   public static final int FACTION_SHARE_PERCENT = 50;
   public static final int QUOTA_SHIFTS = 10;
   public static final int TREASURY_DOLLARS = 20;
   public static final int TREASURY_MATERIALS = 5;
   public static final int QUOTA_DOLLARS = 110;
   public static final int QUOTA_MATERIALS = 12;
   public static final int NORM_PLAYER_DOLLARS = 100;
   public static final int NORM_PLAYER_MATERIALS = 9;
   public static final long HOUR_CAP = 833L;
   public static final long HOUR_MS = 3600000L;
   public static final long MACHINE_COOLDOWN_FAST_MS = 5000L;
   public static final int ST_DAMAGED = 0;
   public static final int ST_REPAIRING = 1;
   public static final int ST_RESTORED = 2;
   public static final int M_FREE = 0;
   public static final int M_WORKING = 1;
   public static final int M_DONE = 2;
   public static final int FAULT_STRUCTURE = 0;
   public static final int FAULT_ELECTRIC = 1;
   public static final int FAULT_HYDRAULIC = 2;
   public static final int FAULT_SEAL = 3;
   public static final int FAULT_DESTRUCTION = 4;
   public static final int DESTRUCTION_BLOCKS = 18;
   public static final int POWER_MIN_INTEGRITY = 25;
   public static final String TEST_ZONE_ID = "test_factory";
   private static final int MERGE_RADIUS = 3;
   private static final int MAX_SPAN = 14;
   private static final int MAX_POINTS_PER_ZONE = 16;
   private static final int MAX_POINTS_TOTAL = 160;
   private static final long RESTORED_SHOW_MS = 3000L;
   private static final int SAVED_PER_POINT = 400;
   private static final int RESTORE_PER_TICK = 40;
   public static final long DONE_SHOW_MS = 3000L;
   private static final long REPAIR_SESSION_MS = 120000L;
   private static final long MACHINE_GRACE_MS = 20000L;
   private static final double INTERACT_DIST = 6.0;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<Integer, FLPVFactoryPlant.Point> POINTS = new LinkedHashMap<>();
   private static final Map<Integer, FLPVFactoryPlant.Machine> MACHINES = new LinkedHashMap<>();
   private static final Map<UUID, FLPVFactoryPlant.RepairSession> REPAIR_SESSIONS = new HashMap<>();
   private static final Map<UUID, FLPVFactoryPlant.MachineSession> MACHINE_SESSIONS = new HashMap<>();
   private static final Map<UUID, Integer> LAST_GAME = new HashMap<>();
   private static final Map<UUID, Long> LAST_INTERACT = new HashMap<>();
   private static final Map<UUID, Long> MACHINE_COOLDOWN = new HashMap<>();
   private static final Map<UUID, Integer> LAST_SYNC_VERSION = new HashMap<>();
   private static final Map<UUID, double[]> LAST_SYNC_POS = new HashMap<>();
   static final Map<UUID, long[]> EARNED = new HashMap<>();
   private static final Random RANDOM = new Random();
   private static int nextPointId = 1;
   private static int nextMachineId = 1;
   private static int nextSessionId = 1;
   private static int version = 1;
   private static boolean loaded = false;
   private static boolean saveDirty = false;
   private static Path file;
   private static volatile boolean industryDirty;
   private static final ArrayDeque<FLPVFactoryPlant.Restore> RESTORE = new ArrayDeque<>();
   private static int tickCounter = 0;
   private static final int SYNC_EVERY_TICKS = 5;

   public static long cooldownMsFor(UUID var0) {
      return FLPVWeaponAssembly.knowsShiftModes(var0) ? 5000L : 10000L;
   }

   public static long fullNormMs() {
      return 420000L;
   }

   public static double fullPaceHourDollars() {
      return 3600000.0 / fullNormMs() * 100.0;
   }

   public static int normDollars(int var0) {
      return FLPVShiftModes.scaled(100, var0);
   }

   public static int normMaterials(int var0) {
      return FLPVShiftModes.scaled(9, var0);
   }

   public static int treasuryDollars(int var0) {
      return FLPVShiftModes.scaled(20, var0);
   }

   public static int treasuryMaterials(int var0) {
      return FLPVShiftModes.scaled(5, var0);
   }

   public static synchronized boolean machineActive(UUID var0) {
      return var0 != null && MACHINE_SESSIONS.containsKey(var0);
   }

   public static synchronized long earnedInHour(UUID var0) {
      long[] var1 = EARNED.get(var0);
      return var1 != null && System.currentTimeMillis() - var1[0] < 3600000L ? var1[1] : 0L;
   }

   public static synchronized long hourRoom(UUID var0) {
      return Math.max(0L, hourCap(var0) - earnedInHour(var0));
   }

   public static long hourCap(UUID var0) {
      return 833L + FLPVSkills.limitBonus(var0, FLPVSkills.Skill.MACHINE);
   }

   private static long hourMinutesLeft(UUID var0) {
      long[] var1 = EARNED.get(var0);
      if (var1 == null) {
         return 0L;
      } else {
         long var2 = var1[0] + 3600000L - System.currentTimeMillis();
         return var2 <= 0L ? 0L : (var2 + 59999L) / 60000L;
      }
   }

   private static void addEarned(UUID var0, long var1) {
      long var3 = System.currentTimeMillis();
      EARNED.compute(var0, (var4, var5) -> var5 != null && var3 - var5[0] < 3600000L ? new long[]{var5[0], var5[1] + var1} : new long[]{var3, var1});
   }

   public static synchronized void testResetEarned() {
      EARNED.clear();
   }

   private FLPVFactoryPlant() {
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("factory_plant.json");
            if (Files.exists(file)) {
               try (BufferedReader var1 = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  FLPVFactoryPlant.FileState var2 = (FLPVFactoryPlant.FileState)GSON.fromJson(var1, FLPVFactoryPlant.FileState.class);
                  if (var2 != null) {
                     nextPointId = Math.max(1, var2.nextPointId);
                     nextMachineId = Math.max(1, var2.nextMachineId);
                     if (var2.points != null && !var2.points.isEmpty()) {
                        saveDirty = true;
                     }

                     if (var2.machines != null) {
                        for (FLPVFactoryPlant.Machine var4 : var2.machines) {
                           if (var4 != null && var4.dim != null) {
                              var4.state = 0;
                              MACHINES.put(var4.id, var4);
                              nextMachineId = Math.max(nextMachineId, var4.id + 1);
                           }
                        }
                     }

                     return;
                  }
               }
            }
         } catch (Exception var7) {
            FLPV.LOGGER.error("Failed to load factory_plant.json", var7);
         }
      }
   }

   private static synchronized void save() {
      if (file != null) {
         saveDirty = false;

         try {
            FLPVFactoryPlant.FileState var0 = new FLPVFactoryPlant.FileState();
            var0.nextPointId = nextPointId;
            var0.nextMachineId = nextMachineId;
            var0.points.addAll(POINTS.values());
            var0.machines.addAll(MACHINES.values());
            FLPVJson.writeText(file, GSON.toJson(var0));
         } catch (Exception var1) {
            FLPV.LOGGER.error("Failed to save factory_plant.json", var1);
         }
      }
   }

   private static void touch() {
      version++;
      saveDirty = true;
   }

   private static String dimOf(Level var0) {
      return var0.dimension().location().toString();
   }

   public static Zone zoneAt(String var0, double var1, double var3, double var5) {
      for (Zone var8 : FLPVZones.all()) {
         if (var8.type == ZoneType.FACTORY && var8.contains(var0, var1, var3, var5)) {
            return var8;
         }
      }

      return null;
   }

   private static Zone zoneById(String var0) {
      return var0 == null ? null : FLPVZones.get(var0);
   }

   public static synchronized int integrity(String var0) {
      return FLPVIndustry.hpPercent(var0);
   }

   private static boolean powered(FLPVFactoryPlant.Machine var0) {
      Zone var1 = zoneAt(var0.dim, var0.x, var0.y, var0.z);
      return var1 == null || FLPVIndustryQuality.machineWorks(var0.id, quality(var1), 25);
   }

   public static double quality(Zone var0) {
      return FLPVIndustry.qualityOf(var0);
   }

   public static void industryChanged() {
      industryDirty = true;
   }

   private static int axisDist(int var0, int var1, int var2) {
      return var0 < var1 ? var1 - var0 : (var0 > var2 ? var0 - var2 : 0);
   }

   public static boolean isDestruction(FLPVFactoryPlant.Point var0) {
      return var0.blocks > 18;
   }

   public static int effectiveFault(FLPVFactoryPlant.Point var0) {
      return isDestruction(var0) ? 4 : var0.fault;
   }

   public static int repairMs(FLPVFactoryPlant.Point var0) {
      return isDestruction(var0) ? 60000 : 30000;
   }

   private static int severityOf(int var0) {
      return Math.min(5, 1 + (var0 - 1) / 3);
   }

   public static int faultOf(BlockState var0) {
      if (var0 == null) {
         return 0;
      } else {
         ResourceLocation var1 = ForgeRegistries.BLOCKS.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
         if (var2.contains("redstone")
            || var2.contains("copper")
            || var2.contains("lightning")
            || var2.contains("lamp")
            || var2.contains("repeater")
            || var2.contains("comparator")
            || var2.contains("observer")
            || var2.contains("torch")
            || var2.contains("lantern")
            || var2.contains("rail")
            || var2.contains("lever")
            || var2.contains("button")) {
            return 1;
         } else if (var2.contains("piston")
            || var2.contains("hopper")
            || var2.contains("dispenser")
            || var2.contains("dropper")
            || var2.contains("cauldron")
            || var2.contains("anvil")
            || var2.contains("furnace")
            || var2.contains("smithing")
            || var2.contains("grindstone")
            || var2.contains("iron_block")) {
            return 2;
         } else {
            return !var2.contains("glass") && !var2.contains("pane") && !var2.contains("bars") && !var2.contains("door") && !var2.contains("trapdoor") ? 0 : 3;
         }
      }
   }

   private static FLPVFactoryPlant.Point addDamage(ServerLevel var0, Zone var1, BlockPos var2, int var3) {
      ensureLoaded();
      String var4 = dimOf(var0);
      FLPVFactoryPlant.Point var5 = null;
      double var6 = Double.MAX_VALUE;
      int var8 = 0;
      FLPVFactoryPlant.Point var9 = null;
      double var10 = Double.MAX_VALUE;

      for (FLPVFactoryPlant.Point var13 : POINTS.values()) {
         if (var1.id.equals(var13.zone) && var4.equals(var13.dim) && var13.state != 2) {
            var8++;
            if (var13.state == 0) {
               int var14 = axisDist(var2.getX(), var13.minX, var13.maxX);
               int var15 = axisDist(var2.getY(), var13.minY, var13.maxY);
               int var16 = axisDist(var2.getZ(), var13.minZ, var13.maxZ);
               double var17 = var14 * var14 + var15 * var15 + var16 * var16;
               if (var17 < var10) {
                  var10 = var17;
                  var9 = var13;
               }

               if (var17 <= 9.0 && fitsSpan(var13, var2) && var17 < var6) {
                  var5 = var13;
                  var6 = var17;
               }
            }
         }
      }

      if (var5 == null && var8 >= 16) {
         var5 = var9;
      }

      if (var5 == null && POINTS.size() >= 160) {
         return null;
      } else if (var5 != null) {
         var5.minX = Math.min(var5.minX, var2.getX());
         var5.minY = Math.min(var5.minY, var2.getY());
         var5.minZ = Math.min(var5.minZ, var2.getZ());
         var5.maxX = Math.max(var5.maxX, var2.getX());
         var5.maxY = Math.max(var5.maxY, var2.getY());
         var5.maxZ = Math.max(var5.maxZ, var2.getZ());
         var5.blocks++;
         var5.severity = severityOf(var5.blocks);
         return var5;
      } else {
         FLPVFactoryPlant.Point var19 = new FLPVFactoryPlant.Point();
         var19.id = nextPointId++;
         var19.zone = var1.id;
         var19.dim = var4;
         var19.minX = var19.maxX = var2.getX();
         var19.minY = var19.maxY = var2.getY();
         var19.minZ = var19.maxZ = var2.getZ();
         var19.fault = var3;
         var19.createdMs = System.currentTimeMillis();
         POINTS.put(var19.id, var19);
         return var19;
      }
   }

   private static boolean fitsSpan(FLPVFactoryPlant.Point var0, BlockPos var1) {
      return Math.max(var0.maxX, var1.getX()) - Math.min(var0.minX, var1.getX()) < 14
         && Math.max(var0.maxY, var1.getY()) - Math.min(var0.minY, var1.getY()) < 14
         && Math.max(var0.maxZ, var1.getZ()) - Math.min(var0.minZ, var1.getZ()) < 14;
   }

   public static boolean isScenery(BlockState var0) {
      return var0 == null
         ? false
         : var0.is(Blocks.COBWEB)
            || var0.is(Blocks.GRASS)
            || var0.is(Blocks.TALL_GRASS)
            || var0.is(Blocks.FERN)
            || var0.is(Blocks.LARGE_FERN)
            || var0.is(Blocks.DEAD_BUSH)
            || var0.is(Blocks.VINE)
            || var0.is(BlockTags.FLOWERS)
            || var0.is(BlockTags.SAPLINGS)
            || var0.getBlock() instanceof DryGrassBlock;
   }

   public static synchronized void onBlocksBroken(ServerLevel var0, List<BlockPos> var1, List<BlockState> var2) {
      ensureLoaded();
      if (!var1.isEmpty()) {
         String var3 = dimOf(var0);
         ArrayList<Zone> var4 = new ArrayList<>();

         for (Zone var6 : FLPVZones.all()) {
            if (var6.type == ZoneType.FACTORY && var3.equals(var6.dimension)) {
               var4.add(var6);
            }
         }

         if (!var4.isEmpty()) {
            boolean var12 = false;
            ArrayList<FLPVFactoryPlant.Point> var13 = new ArrayList<>();

            for (int var7 = 0; var7 < var1.size(); var7++) {
               BlockPos var8 = (BlockPos)var1.get(var7);
               Zone var9 = null;

               for (Zone var11 : var4) {
                  if (var11.contains(var3, var8.getX() + 0.5, var8.getY() + 0.5, var8.getZ() + 0.5)) {
                     var9 = var11;
                     break;
                  }
               }

               if (var9 != null) {
                  BlockState var16 = var7 < var2.size() ? (BlockState)var2.get(var7) : null;
                  if ((var16 == null || !var16.isAir()) && !isScenery(var16)) {
                     FLPVFactoryPlant.Point var17 = addDamage(var0, var9, var8, faultOf(var16));
                     if (var17 != null) {
                        if (var16 != null) {
                           remember(var0, var17, var8, var16);
                        }

                        var12 = true;
                        if (!var13.contains(var17)) {
                           var13.add(var17);
                        }
                     }
                  }
               }
            }

            if (var12) {
               touch();

               for (FLPVFactoryPlant.Point var15 : var13) {
                  var0.sendParticles(ParticleTypes.LARGE_SMOKE, var15.cx(), var15.cy(), var15.cz(), 6, 0.5, 0.4, 0.5, 0.02);
                  var0.sendParticles(ParticleTypes.ELECTRIC_SPARK, var15.cx(), var15.cy(), var15.cz(), 8, 0.5, 0.4, 0.5, 0.15);
               }
            }
         }
      }
   }

   private static void remember(ServerLevel var0, FLPVFactoryPlant.Point var1, BlockPos var2, BlockState var3) {
      if (var1.saved.size() < 400) {
         for (FLPVFactoryPlant.Saved var5 : var1.saved) {
            if (var5.x == var2.getX() && var5.y == var2.getY() && var5.z == var2.getZ()) {
               return;
            }
         }

         FLPVFactoryPlant.Saved var8 = new FLPVFactoryPlant.Saved();
         var8.x = var2.getX();
         var8.y = var2.getY();
         var8.z = var2.getZ();
         var8.state = NbtUtils.writeBlockState(var3).toString();
         BlockEntity var9 = var0.getBlockEntity(var2);
         if (var9 != null) {
            try {
               var8.nbt = var9.saveWithoutMetadata().toString();
            } catch (Throwable var7) {
            }
         }

         var1.saved.add(var8);
      }
   }

   private static void queueRestore(FLPVFactoryPlant.Point var0) {
      long var1 = System.currentTimeMillis();

      for (FLPVFactoryPlant.Saved var4 : var0.saved) {
         RESTORE.add(new FLPVFactoryPlant.Restore(var0.dim, var4.x, var4.y, var4.z, var4.state, var4.nbt, var1));
      }

      var0.saved = new ArrayList<>();
   }

   private static void tickRestore(MinecraftServer var0, int var1) {
      int var2 = RESTORE.size();
      long var3 = System.currentTimeMillis();

      for (int var5 = 0; var5 < var2 && var1 > 0; var5++) {
         FLPVFactoryPlant.Restore var6 = RESTORE.poll();
         if (var6 == null) {
            return;
         }

         ServerLevel var7 = levelOf(var0, var6.dim());
         if (var7 != null) {
            BlockPos var8 = new BlockPos(var6.x(), var6.y(), var6.z());
            if (!var7.hasChunkAt(var8)) {
               if (var3 - var6.since() < 300000L) {
                  RESTORE.add(var6);
               }
            } else {
               try {
                  BlockState var9 = var7.getBlockState(var8);
                  if (var9.isAir() || var9.liquid() || var9.canBeReplaced()) {
                     BlockState var10 = NbtUtils.readBlockState(var7.holderLookup(Registries.BLOCK), TagParser.parseTag(var6.state()));
                     if (!var10.isAir()) {
                        var7.setBlock(var8, var10, 50);
                        if (var6.nbt() != null && !var6.nbt().isEmpty()) {
                           BlockEntity var11 = var7.getBlockEntity(var8);
                           if (var11 != null) {
                              var11.load(TagParser.parseTag(var6.nbt()));
                           }
                        }

                        var1--;
                     }
                  }
               } catch (Throwable var12) {
                  FLPV.LOGGER.warn("Factory plant: cannot put the block back at {}: {}", var8, var12.toString());
               }
            }
         }
      }
   }

   private static boolean throttled(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_INTERACT.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 400L) {
         return true;
      } else {
         LAST_INTERACT.put(var0.getUUID(), var1);
         return false;
      }
   }

   private static double distanceToBox(Vec3 var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      double var13 = Math.max(Math.max(var1 - var0.x, 0.0), var0.x - var7);
      double var15 = Math.max(Math.max(var3 - var0.y, 0.0), var0.y - var9);
      double var17 = Math.max(Math.max(var5 - var0.z, 0.0), var0.z - var11);
      return Math.sqrt(var13 * var13 + var15 * var15 + var17 * var17);
   }

   private static boolean near(ServerPlayer var0, FLPVFactoryPlant.Point var1, double var2) {
      Vec3 var4 = var0.getEyePosition();
      double var5 = distanceToBox(var4, var1.minX, var1.minY, var1.minZ, var1.maxX + 1, var1.maxY + 1, var1.maxZ + 1);
      double var7 = var4.distanceTo(new Vec3(var1.cx(), var1.cy(), var1.cz()));
      return Math.min(var5, var7) <= var2;
   }

   static synchronized int cooldownLeft(UUID var0, long var1) {
      Long var3 = MACHINE_COOLDOWN.get(var0);
      return var3 == null ? 0 : (int)Math.max(0L, Math.min(2147483647L, var3 - var1));
   }

   private static void reply(ServerPlayer var0, boolean var1, String var2) {
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVNpcResultS2CPacket(
               var1, var2, var3 != null ? var3.dollars : 0, FLPVMaterials.get(var0), var4.isPlayable() ? FLPVMaterials.faction(var4) : 0
            )
         );
   }

   private static boolean basicChecks(ServerPlayer var0) {
      if (var0 == null || !var0.isAlive() || var0.isSpectator()) {
         return false;
      } else {
         return !FLPVAuthStorage.isAuthenticated(var0.getUUID()) ? false : !throttled(var0);
      }
   }

   public static synchronized void interact(ServerPlayer var0, int var1, int var2) {
      ensureLoaded();
      if (basicChecks(var0)) {
         if (var1 == 0) {
            startRepair(var0, var2);
         } else if (var1 == 1) {
            startMachine(var0, var2);
         }
      }
   }

   private static void startRepair(ServerPlayer var0, int var1) {
      FLPVFactoryPlant.Point var2 = POINTS.get(var1);
      if (var2 == null || !dimOf(var0.level()).equals(var2.dim)) {
         var0.displayClientMessage(Component.literal("§7[Завод] Эта неисправность уже устранена."), true);
      } else if (!near(var0, var2, 6.0)) {
         var0.displayClientMessage(Component.literal("§e[Завод] Подойдите ближе к неисправности."), true);
      } else {
         long var3 = System.currentTimeMillis();
         if (var2.state == 1) {
            long var9 = Math.max(1L, (var2.repairEndMs - var3 + 999L) / 1000L);
            var0.displayClientMessage(
               Component.literal("§e[Завод] Ремонт уже идёт: осталось " + var9 + " с" + (var2.repairerName.isEmpty() ? "" : " (" + var2.repairerName + ")")),
               true
            );
         } else if (var2.state == 0) {
            if (var2.lockedBy != null && !var2.lockedBy.equals(var0.getUUID()) && var3 < var2.lockedUntilMs) {
               var0.displayClientMessage(Component.literal("§e[Завод] Этой неисправностью уже занимается другой игрок."), true);
            } else {
               releaseRepair(var0.getUUID());
               long var5 = RANDOM.nextLong();
               int var7 = FLPVRepairPuzzle.wiresFor(var2.severity);
               int var8 = nextSessionId++;
               REPAIR_SESSIONS.put(var0.getUUID(), new FLPVFactoryPlant.RepairSession(var8, var0.getUUID(), var2.id, var5, var7, var3));
               var2.lockedBy = var0.getUUID();
               var2.lockedUntilMs = var3 + 120000L;
               touch();
               FLPVNetwork.CHANNEL
                  .send(PacketDistributor.PLAYER.with(() -> var0), new FLPVRepairStartS2CPacket(var8, var2.id, var5, var7, var2.fault, var2.severity));
            }
         }
      }
   }

   private static void releaseRepair(UUID var0) {
      FLPVFactoryPlant.RepairSession var1 = REPAIR_SESSIONS.remove(var0);
      if (var1 != null) {
         FLPVFactoryPlant.Point var2 = POINTS.get(var1.pointId);
         if (var2 != null && var0.equals(var2.lockedBy)) {
            var2.lockedBy = null;
            var2.lockedUntilMs = 0L;
            touch();
         }
      }
   }

   public static synchronized void repairResult(ServerPlayer var0, int var1, int var2, boolean var3, int[] var4) {
      ensureLoaded();
      if (var0 != null) {
         FLPVFactoryPlant.RepairSession var5 = REPAIR_SESSIONS.get(var0.getUUID());
         if (var5 != null && var5.id == var1) {
            if (!var3) {
               releaseRepair(var0.getUUID());
            } else {
               long var6 = System.currentTimeMillis();
               FLPVFactoryPlant.Point var8 = POINTS.get(var5.pointId);
               if (var8 != null && var8.state == 0) {
                  if (var6 - var5.startMs < FLPVRepairPuzzle.minSolveMs(var5.wires)) {
                     releaseRepair(var0.getUUID());
                     reply(var0, false, "Слишком быстро: схема не засчитана.");
                  } else if (!FLPVRepairPuzzle.verify(var5.seed, var2, var5.wires, var4)) {
                     releaseRepair(var0.getUUID());
                     reply(var0, false, "Схема собрана неверно: ремонт не начат.");
                  } else if (!near(var0, var8, 10.0)) {
                     releaseRepair(var0.getUUID());
                     reply(var0, false, "Вы отошли слишком далеко от неисправности.");
                  } else {
                     REPAIR_SESSIONS.remove(var0.getUUID());
                     var8.lockedBy = null;
                     var8.lockedUntilMs = 0L;
                     var8.state = 1;
                     var8.repairEndMs = var6 + repairMs(var8);
                     var8.repairerName = var0.getGameProfile().getName();
                     touch();
                     FLPVActionLog.log(var0.getGameProfile().getName(), "Завод", "начал ремонт", describe(var8));
                     reply(
                        var0,
                        true,
                        "Схема восстановлена. Идёт ремонт: "
                           + repairMs(var8) / 1000
                           + " с."
                           + (isDestruction(var8) ? " Блоки вернутся на место сразу после ремонта." : "")
                     );
                  }
               } else {
                  releaseRepair(var0.getUUID());
                  reply(var0, false, "Неисправность уже устранена.");
               }
            }
         }
      }
   }

   public static String faultName(int var0) {
      return switch (var0) {
         case 1 -> "ЭЛЕКТРОСХЕМА";
         case 2 -> "ГИДРАВЛИКА";
         case 3 -> "ГЕРМЕТИЧНОСТЬ";
         case 4 -> "РАЗРУШЕНИЕ";
         default -> "КОНСТРУКЦИЯ";
      };
   }

   private static String describe(FLPVFactoryPlant.Point var0) {
      return faultName(effectiveFault(var0)) + " [" + (int)var0.cx() + " " + (int)var0.cy() + " " + (int)var0.cz() + "] тяжесть " + var0.severity;
   }

   public static synchronized int weaponOf(FLPVFactoryPlant.Machine var0) {
      Zone var1 = var0 == null ? null : zoneAt(var0.dim, var0.x, var0.y, var0.z);
      return FLPVWeaponAssembly.weaponFor(var1 == null ? FLPVTeam.NONE : FLPVIndustry.sideOf(var1), RANDOM.nextInt(65536));
   }

   public static synchronized int weaponOf(FLPVFactoryPlant.Machine var0, ServerPlayer var1) {
      Zone var2 = var0 == null ? null : zoneAt(var0.dim, var0.x, var0.y, var0.z);
      FLPVTeam var3 = var2 == null ? FLPVTeam.NONE : FLPVIndustry.sideOf(var2);
      if (!var3.isPlayable() && var1 != null) {
         var3 = FLPVTeams.teamOf(var1);
      }

      boolean var4 = var1 == null || FLPVWeaponAssembly.knowsAllWeapons(var1.getUUID());
      return FLPVWeaponAssembly.weaponFor(var3, var4, RANDOM.nextInt(65536));
   }

   private static void startMachine(ServerPlayer var0, int var1) {
      startMachine(var0, var1, false);
   }

   private static void startMachine(ServerPlayer var0, int var1, boolean var2) {
      FLPVFactoryPlant.Machine var3 = MACHINES.get(var1);
      if (var3 != null && dimOf(var0.level()).equals(var3.dim)) {
         if (var0.getEyePosition().distanceTo(new Vec3(var3.x, var3.y + 0.5, var3.z)) > 7.0) {
            var0.displayClientMessage(Component.literal("§e[Станок] Подойдите ближе к станку."), true);
         } else {
            long var4 = System.currentTimeMillis();
            if (!powered(var3)) {
               Zone var15 = zoneAt(var3.dim, var3.x, var3.y, var3.z);
               int var16 = var15 == null ? 0 : FLPVIndustryQuality.percent(quality(var15));
               var0.displayClientMessage(
                  Component.literal(
                     "§c[Станок] Нет питания: завод работает на "
                        + var16
                        + "%"
                        + (var16 >= 25 ? " (часть станков стоит)" : "")
                        + ". Отремонтируйте завод и промзону за доллары у заводчанина."
                  ),
                  true
               );
            } else if (!machineBusy(var3, var0)) {
               Long var6 = MACHINE_COOLDOWN.get(var0.getUUID());
               if (var6 != null && var4 < var6) {
                  var0.displayClientMessage(Component.literal("§e[Станок] Подождите " + (var6 - var4 + 999L) / 1000L + " с."), true);
               } else {
                  boolean var7 = FLPVWeaponAssembly.knowsShiftModes(var0.getUUID());
                  FLPVUserDataManager.UserData var8 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                  if (var7 && !var2 && var8 != null && var8.machineShifts == 0 && !FLPVShiftGames.onlyAssembly()) {
                     askMode(var0, var3, var8);
                  } else if (FLPVWorkGuard.allow(var0, "Станок", var4)) {
                     cancelMachineSession(var0.getUUID());
                     if (hourRoom(var0.getUUID()) <= 0L) {
                        var0.sendSystemMessage(
                           Component.literal(
                              "§e[Станок] Лимит "
                                 + FLPVJobIncome.capMachine(hourCap(var0.getUUID()))
                                 + " $ в час за станки выбран: ещё "
                                 + hourMinutesLeft(var0.getUUID())
                                 + " мин норма платит "
                                 + FLPVJobIncome.overCapPercent()
                                 + " % денег."
                           )
                        );
                     }

                     int var9 = weaponOf(var3, var0);
                     int var10 = var8 == null ? 0 : FLPVShiftModes.clamp(var8.machineMode);
                     Integer var11 = LAST_GAME.get(var0.getUUID());
                     int var12 = var7 && !FLPVShiftGames.onlyAssembly()
                        ? FLPVShiftGames.pick(
                           var11 == null ? -1 : var11, RANDOM.nextInt(65536), var10, var8 == null ? 0 : var8.machineShifts, FLPVShiftModes.quota(var10)
                        )
                        : 0;
                     LAST_GAME.put(var0.getUUID(), var12);
                     int var13;
                     if (var12 != 0) {
                        var13 = 0;
                     } else if (var7) {
                        var13 = FLPVWeaponAssembly.glueWeighted(var9, FLPVShiftModes.timePermille(var10));
                     } else {
                        var13 = FLPVWeaponAssembly.glueFor(var9, 2000 + RANDOM.nextInt(3001));
                     }

                     int var14 = nextSessionId++;
                     MACHINE_SESSIONS.put(
                        var0.getUUID(), new FLPVFactoryPlant.MachineSession(var14, var0.getUUID(), var3.id, var9, var13, var4, var12, var10, var7)
                     );
                     var3.state = 1;
                     var3.user = var0.getUUID();
                     var3.userName = var0.getGameProfile().getName();
                     var3.startMs = var4;
                     var3.endMs = var4 + 32000L;
                     touch();
                     FLPVNetwork.CHANNEL
                        .send(
                           PacketDistributor.PLAYER.with(() -> var0),
                           new FLPVMachineStartS2CPacket(
                              var14, var3.id, var9, var13, 180000, var12, var10, var8 == null ? 0 : var8.machineShifts, FLPVShiftModes.quota(var10), var7
                           )
                        );
                  }
               }
            }
         }
      } else {
         var0.displayClientMessage(Component.literal("§7[Станок] Станок недоступен."), true);
      }
   }

   private static void askMode(ServerPlayer var0, FLPVFactoryPlant.Machine var1, FLPVUserDataManager.UserData var2) {
      byte var3 = 3;
      int[] var4 = new int[var3];
      int[] var5 = new int[var3];
      int[] var6 = new int[var3];
      int[] var7 = new int[var3];
      long var8 = cooldownMsFor(var0.getUUID());

      for (int var10 = 0; var10 < var3; var10++) {
         var4[var10] = FLPVShiftModes.quota(var10);
         var5[var10] = (int)FLPVJobIncome.scaleMachine(normDollars(var10));
         var6[var10] = (int)FLPVJobIncome.scaleMachineMat(normMaterials(var10));
         var7[var10] = (int)(FLPVShiftModes.normMs(var10, var8) / 1000L);
      }

      int[] var20 = new int[12];
      String var11 = PvdOwner.of(var0);

      for (int var12 = 0; var12 < 2; var12++) {
         int var13 = 3 + var12;
         int var14 = var12 * 6;
         PvdCargo var15 = FLPVShiftModes.cargo(var13);
         boolean var16 = CrateYard.at(var11) != null;
         boolean var17 = var16 && CrateYard.wanted(var11, var15);
         double var18 = var17 ? 1.15 : 1.0;
         var20[var14] = (int)Math.round(FLPVJobIncome.scaleMachine(normDollars(var13)) * var18);
         var20[var14 + 1] = (int)Math.round(FLPVJobIncome.scaleMachine(storeDollars()) * var18);
         var20[var14 + 2] = CrateYard.stock(var11, var15);
         var20[var14 + 3] = 120;
         var20[var14 + 4] = (int)(FLPVShiftModes.normMs(var13, var8) / 1000L);
         var20[var14 + 5] = !var16 ? 3 : (CrateYard.full(var11, var15) ? 2 : (var17 ? 1 : 0));
      }

      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVMachineModeS2CPacket(
               var1.id,
               FLPVShiftModes.clamp(var2.machineMode),
               var4,
               var5,
               var6,
               var7,
               (int)FLPVJobIncome.capMachine(hourCap(var0.getUUID())),
               (int)FLPVJobIncome.capMachine(hourRoom(var0.getUUID())),
               var20
            )
         );
   }

   public static synchronized void chooseMode(ServerPlayer var0, int var1, int var2) {
      ensureLoaded();
      if (var0 != null && var0.isAlive() && !var0.isSpectator() && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var3 != null && FLPVShiftModes.valid(var2)) {
            if (var3.machineShifts > 0) {
               int var6 = FLPVShiftModes.clamp(var3.machineMode);
               var0.displayClientMessage(
                  Component.literal(
                     "§e[Станок] Норма уже начата ("
                        + var3.machineShifts
                        + " из "
                        + FLPVShiftModes.quota(var6)
                        + ", "
                        + FLPVShiftModes.title(var6).toLowerCase(Locale.ROOT)
                        + " смена): объём можно выбрать только перед новой нормой."
                  ),
                  true
               );
            } else {
               PvdCargo var4 = FLPVShiftModes.cargo(var2);
               if (var4 != null) {
                  String var5 = PvdOwner.of(var0);
                  if (CrateYard.at(var5) == null || CrateYard.full(var5, var4)) {
                     var0.displayClientMessage(
                        Component.literal(
                           CrateYard.at(var5) == null ? "§e[Станок] У вашей стороны ещё нет склада ящиков." : "§e[Станок] Склад полон: выберите другую работу."
                        ),
                        true
                     );
                     return;
                  }
               }

               var3.machineMode = var2;
               FLPVUserDataManager.saveUserData(var0.getUUID(), var3);
               startMachine(var0, var1, true);
            }
         }
      }
   }

   public static int modeOf(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      return var1 == null ? 0 : FLPVShiftModes.clamp(var1.machineMode);
   }

   private static boolean machineBusy(FLPVFactoryPlant.Machine var0, ServerPlayer var1) {
      if (var0.state == 1) {
         var1.displayClientMessage(Component.literal("§e[Станок] Станок занят" + (var0.userName.isEmpty() ? "" : " (" + var0.userName + ")") + "."), true);
         return true;
      } else if (var0.state == 2) {
         long var2 = Math.max(1L, (var0.doneUntilMs - System.currentTimeMillis() + 999L) / 1000L);
         var1.displayClientMessage(Component.literal("§e[Станок] Смена закончена: подождите " + var2 + " с."), true);
         return true;
      } else {
         return false;
      }
   }

   private static void cancelMachineSession(UUID var0) {
      FLPVFactoryPlant.MachineSession var1 = MACHINE_SESSIONS.remove(var0);
      if (var1 != null) {
         FLPVFactoryPlant.Machine var2 = MACHINES.get(var1.machineId);
         if (var2 != null && var2.state == 1 && var0.equals(var2.user)) {
            var2.state = 0;
            var2.user = null;
            var2.userName = "";
            touch();
         }
      }
   }

   public static void assemblyInput(ServerPlayer var0, int var1, int var2, int var3, int var4) {
      assemblyInput(var0, var1, var2, var3, var4, System.currentTimeMillis());
   }

   public static synchronized void assemblyInput(ServerPlayer var0, int var1, int var2, int var3, int var4, long var5) {
      ensureLoaded();
      if (var0 != null) {
         FLPVFactoryPlant.MachineSession var7 = MACHINE_SESSIONS.get(var0.getUUID());
         if (var7 != null && var7.id == var1) {
            FLPVFactoryPlant.Machine var8 = MACHINES.get(var7.machineId);
            if (var2 == 3) {
               cancelMachineSession(var0.getUUID());
               var0.displayClientMessage(Component.literal("§7[Станок] Смена прервана: награда не выдана."), true);
            } else if (var8 == null) {
               MACHINE_SESSIONS.remove(var0.getUUID());
               reply(var0, false, "Станок удалён: смена не засчитана.");
            } else if (var2 == 0) {
               if (!var7.clock.begin(var5, 20000)) {
                  refuseAssembly(
                     var0, var7, var8, "Сборка не засчитана: станок не получил начало смены вовремя.", "begin " + (var5 - var7.startMs) + " ms after the start"
                  );
               }
            } else if (!var7.job.accepts(var2)) {
               refuseAssembly(var0, var7, var8, "Сборка не засчитана: неизвестное действие.");
            } else if (var4 <= 180000 && var5 - var7.startMs <= 195000L) {
               int var9 = FLPVPressClock.toleranceFor(var0) + 12000;
               String var10 = var7.clock.describe(var5, var4);
               FLPVPressClock.Verdict var11 = var7.clock.press(var5, var4, var7.job.minGapMs(var2, var3), var9);
               if (var11 != FLPVPressClock.Verdict.OK) {
                  String var13 = (var2 == 2 ? "seam " : (var2 == 4 ? "step " : "part "))
                     + var3
                     + " at client "
                     + var4
                     + " ms: "
                     + var11
                     + ", "
                     + var10
                     + ", window "
                     + var9
                     + " ms";
                  refuseAssembly(
                     var0,
                     var7,
                     var8,
                     var11 == FLPVPressClock.Verdict.OUT_OF_TIME
                        ? "Сборка не засчитана: сильная задержка связи с сервером. Попробуйте ещё раз."
                        : (var2 == 2 ? "Сварка не засчитана: шов проварен слишком быстро." : "Сборка не засчитана: детали установлены слишком быстро."),
                     var13
                  );
               } else {
                  boolean var12 = var7.job.step(var2, var3);
                  if (!var12) {
                     refuseAssembly(
                        var0, var7, var8, "Сборка не засчитана: нарушен порядок сборки.", (var2 == 2 ? "seam " : (var2 == 4 ? "step " : "part ")) + var3
                     );
                  } else {
                     if (var7.job.done()) {
                        finishAssembly(var0, var7, var8, var5);
                     }
                  }
               }
            } else {
               refuseAssembly(var0, var7, var8, "Время смены вышло: сборка не засчитана.", "client " + var4 + " ms, server " + (var5 - var7.startMs) + " ms");
            }
         }
      }
   }

   private static void refuseAssembly(ServerPlayer var0, FLPVFactoryPlant.MachineSession var1, FLPVFactoryPlant.Machine var2, String var3) {
      refuseAssembly(var0, var1, var2, var3, "");
   }

   private static void refuseAssembly(ServerPlayer var0, FLPVFactoryPlant.MachineSession var1, FLPVFactoryPlant.Machine var2, String var3, String var4) {
      MACHINE_SESSIONS.remove(var0.getUUID());
      freeMachine(var2);
      reply(var0, false, var3);
      FLPVActionLog.log(var0.getGameProfile().getName(), "Станок", "сборка отклонена", var3);
      FLPV.LOGGER
         .info(
            "[Станок] {}: {} refused after {} ms: {} {}",
            new Object[]{var0.getGameProfile().getName(), var1.job.title(), System.currentTimeMillis() - var1.startMs, var3, var4}
         );
   }

   private static void finishAssembly(ServerPlayer var0, FLPVFactoryPlant.MachineSession var1, FLPVFactoryPlant.Machine var2, long var3) {
      long var5 = var3 - var1.startMs;
      if (var5 < var1.job.minTotalMs() - 300L) {
         refuseAssembly(var0, var1, var2, "Слишком быстро: сборка не засчитана.", "elapsed " + var5 + " ms < " + var1.job.minTotalMs());
      } else if (dimOf(var0.level()).equals(var2.dim) && !(var0.getEyePosition().distanceTo(new Vec3(var2.x, var2.y + 0.5, var2.z)) > 12.0)) {
         MACHINE_SESSIONS.remove(var0.getUUID());
         payShift(var0, var2, var1.game == 0 ? FLPVWeaponAssembly.title(var1.weapon) : var1.job.title());
      } else {
         refuseAssembly(
            var0,
            var1,
            var2,
            "Вы отошли от станка: сборка не засчитана.",
            "distance " + Math.round(var0.getEyePosition().distanceTo(new Vec3(var2.x, var2.y + 0.5, var2.z)))
         );
      }
   }

   public static synchronized long[] assemblyForTests(UUID var0) {
      FLPVFactoryPlant.MachineSession var1 = MACHINE_SESSIONS.get(var0);
      return var1 == null ? null : new long[]{var1.id, var1.startMs, var1.weapon, var1.glueMs};
   }

   public static synchronized long[] shiftForTests(UUID var0) {
      FLPVFactoryPlant.MachineSession var1 = MACHINE_SESSIONS.get(var0);
      return var1 == null ? null : new long[]{var1.id, var1.startMs, var1.game, var1.mode, var1.weighted ? 1L : 0L, var1.glueMs, var1.weapon};
   }

   private static void payShift(ServerPlayer var0, FLPVFactoryPlant.Machine var1, String var2) {
      long var3 = System.currentTimeMillis();
      long var5 = cooldownMsFor(var0.getUUID());
      MACHINE_COOLDOWN.put(var0.getUUID(), var3 + var5);
      FLPVWorkGuard.paid(var0);
      FLPVWorkGuard.ready(var0, var3 + var5);
      FLPVRecruitPath.onFactoryShift(var0);
      FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var8 = var7 == null ? 0 : FLPVShiftModes.clamp(var7.machineMode);
      int var9 = FLPVShiftModes.quota(var8);
      int var10 = normDollars(var8);
      int var11 = normMaterials(var8);
      int var12 = treasuryDollars(var8);
      int var13 = treasuryMaterials(var8);
      int var14 = var7 == null ? var9 : ++var7.machineShifts;
      FLPVSkills.add(var0, FLPVSkills.Skill.MACHINE, 1);
      if (var14 < var9) {
         if (var7 != null) {
            FLPVUserDataManager.saveUserData(var0.getUUID(), var7);
         }

         CrateYard.sendNorm(var0);
         var1.state = 2;
         var1.doneUntilMs = var3 + 3000L;
         var1.rewardDollars = 0;
         var1.rewardMaterials = 0;
         touch();
         FLPVActionLog.log(
            var0.getGameProfile().getName(),
            "Станок",
            "смена засчитана",
            var2 + ", " + var14 + "/" + var9 + (var8 == 0 ? "" : ", " + FLPVShiftModes.title(var8).toLowerCase(Locale.ROOT))
         );
         var0.sendSystemMessage(Component.literal("§a[Станок] §fСмена засчитана: §e" + var14 + " из " + var9 + "§f. Выплата — когда будет норма."));
         reply(
            var0,
            true,
            "Готово: "
               + var2
               + ". Смена засчитана: "
               + var14
               + " из "
               + var9
               + " до нормы. Выплата после нормы: +"
               + FLPVJobIncome.scaleMachine(var10)
               + " $ (в казну фракции "
               + FLPVJobIncome.scale(var12)
               + " $; не больше "
               + FLPVJobIncome.capMachine(hourCap(var0.getUUID()))
               + " $ в час)."
         );
      } else {
         if (var7 != null) {
            var7.machineShifts = 0;
         }

         long var15 = hourRoom(var0.getUUID());
         long var17 = Math.max(0L, Math.min((long)var10, var15));
         boolean var19 = var17 < var10;
         FLPVTeam var20 = FLPVTeams.teamOf(var0);
         long var21 = var20.isPlayable() && var17 > 0L ? FLPVTreasury.addDollars(var20, FLPVJobIncome.scale(var12 * var17 / var10)) : 0L;
         long var23 = earnedInHour(var0.getUUID());
         if (var17 > 0L) {
            addEarned(var0.getUUID(), var17);
         }

         double var25 = FLPVUnitPerks.workMultiplier(var0) * FLPVSkills.multiplier(var0.getUUID(), FLPVSkills.Skill.MACHINE);
         double var27 = var25 * FLPVJobIncome.factor() * FLPVJobIncome.machineFactor() * FLPVRecruitPath.factoryQuestFactor(var0);
         double var29 = var27 * FLPVJobIncome.earnMats();
         var27 *= FLPVJobIncome.earnMoney();
         PvdCargo var31 = FLPVShiftModes.cargo(var8);
         if (var31 != null && CrateYard.wanted(PvdOwner.of(var0), var31)) {
            var27 *= 1.15;
         }

         int var32 = var17 <= 0L ? 0 : (int)(Math.round((var23 + var17) * var27) - Math.round(var23 * var27));
         if (var19) {
            var32 += (int)Math.round((var10 - var17) * var27 * 0.3);
         }

         FLPVUserDataManager.UserData var33 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var33 != null) {
            FLPVBank.note(var0.getGameProfile().getName(), "Работа на станке");
            var33.dollars = (int)Math.min(2147483647L, (long)var33.dollars + var32);
            FLPVUserDataManager.saveUserData(var0.getUUID(), var33);
            FLPVPromotion.addEarnings(var0.getUUID(), var32);
         }

         if (var32 > 0) {
            FLPVJobUnits.done(var0, FLPVJobUnits.Job.SHIFT, var9);
         }

         if (var21 > 0L) {
            FLPVTreasury.syncTeam(var0.server, var20);
         }

         FLPVTeam var34 = FLPVTeams.teamOf(var0);
         int var35 = var34.isPlayable() ? (int)FLPVJobIncome.scale(var34, "plant-mat", var13) : 0;
         int var36 = var35 > 0 ? FLPVMaterials.addFaction(var34, var35) : 0;
         FLPVTreasuryLog.record(var34, 0, FLPVTreasuryLog.Kind.INCOME, var0.getGameProfile().getName(), var21, var36, "работа на станке");
         int var37 = FLPVMaterials.add(var0, (int)Math.round(var11 * var29 + (var35 - var36) * var25));
         FLPVUserDataManager.triggerSync(var0);
         FLPVMaterials.sync(var0);
         var1.state = 2;
         var1.doneUntilMs = var3 + 3000L;
         var1.rewardDollars = var32;
         var1.rewardMaterials = var37;
         touch();
         FLPVActionLog.log(
            FLPVLogTypes.Type.MACHINE_NORM,
            var0.getGameProfile().getName(),
            "Станок",
            "Норма смен выполнена"
               + (var8 == 0 ? "" : " (" + FLPVShiftModes.title(var8).toLowerCase(Locale.ROOT) + ", " + var9 + " смен)")
               + ": игроку +"
               + var32
               + " $; в казну фракции +"
               + var21
               + " $"
               + (var19 ? " Часовой лимит выбран: деньги выплачены частично." : ""),
            var32,
            "$"
         );
         var0.sendSystemMessage(
            Component.literal(
               "§a[Станок] §fНорма выполнена ("
                  + var9
                  + " из "
                  + var9
                  + "). Выплата: §e+"
                  + var32
                  + " $§f"
                  + (
                     var19
                        ? " §c(лимит "
                           + FLPVJobIncome.capMachine(hourCap(var0.getUUID()))
                           + " $ в час выбран: сверх него "
                           + FLPVJobIncome.overCapPercent()
                           + " % ещё "
                           + hourMinutesLeft(var0.getUUID())
                           + " мин)"
                        : ""
                  )
                  + " Счётчик смен сброшен."
            )
         );
         reply(
            var0,
            true,
            "Готово: "
               + var2
               + ". Вы сделали норму ("
               + var9
               + " смен) и получили выплату: +"
               + var32
               + " $"
               + (var36 <= 0 && var21 <= 0L ? "" : " (ещё +" + var21 + " $ ушло в казну фракции)")
               + (
                  var19
                     ? ". Лимит "
                        + FLPVJobIncome.capMachine(hourCap(var0.getUUID()))
                        + " $ в час за станки выбран, ещё "
                        + hourMinutesLeft(var0.getUUID())
                        + " мин сверх лимита платится "
                        + FLPVJobIncome.overCapPercent()
                        + " %"
                     : ""
               )
               + ". Счётчик сброшен."
               + (var31 == null ? "" : " " + var31.crate + " у вас в руках: отнесите его на склад завода.")
         );
         if (var31 != null && !CrateYard.give(var0, var31)) {
            int var38 = payCrate(var0, 1.0);
            var0.sendSystemMessage(Component.literal("§a[Станок] §fСклада ящиков у стороны нет: ящик забрал завод, §e+" + var38 + " $"));
         }

         CrateYard.sendNorm(var0);
      }
   }

   public static int storeDollars() {
      return (int)Math.round(55.6);
   }

   public static synchronized int payCrate(ServerPlayer var0, double var1) {
      ensureLoaded();
      UUID var3 = var0.getUUID();
      int var4 = storeDollars();
      long var5 = Math.max(0L, Math.min((long)var4, hourRoom(var3)));
      long var7 = earnedInHour(var3);
      if (var5 > 0L) {
         addEarned(var3, var5);
      }

      double var9 = FLPVUnitPerks.workMultiplier(var0)
         * FLPVSkills.multiplier(var3, FLPVSkills.Skill.MACHINE)
         * FLPVJobIncome.factor()
         * FLPVJobIncome.machineFactor()
         * FLPVJobIncome.earnMoney()
         * var1;
      int var11 = var5 <= 0L ? 0 : (int)(Math.round((var7 + var5) * var9) - Math.round(var7 * var9));
      if (var5 < var4) {
         var11 += (int)Math.round((var4 - var5) * var9 * 0.3);
      }

      FLPVUserDataManager.UserData var12 = FLPVUserDataManager.getUserData(var3, var0.getGameProfile().getName());
      if (var12 != null && var11 > 0) {
         FLPVBank.note(var0.getGameProfile().getName(), "Ящик сдан на склад завода");
         var12.dollars = (int)Math.min(2147483647L, (long)var12.dollars + var11);
         FLPVUserDataManager.saveUserData(var3, var12);
         FLPVPromotion.addEarnings(var3, var11);
         FLPVUserDataManager.triggerSync(var0);
         return var11;
      } else {
         return 0;
      }
   }

   private static void freeMachine(FLPVFactoryPlant.Machine var0) {
      var0.state = 0;
      var0.user = null;
      var0.userName = "";
      touch();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         synchronized (FLPVFactoryPlant.class) {
            ensureLoaded();
            tickCounter++;
            if (!RESTORE.isEmpty()) {
               try {
                  tickRestore(var1, 40);
               } catch (Throwable var9) {
                  FLPV.LOGGER.error("Factory plant restore failed", var9);
               }
            }

            if (tickCounter % 10 == 0) {
               try {
                  processTimers(var1);
               } catch (Throwable var8) {
                  FLPV.LOGGER.error("Factory plant timers failed", var8);
               }

               try {
                  FLPVLathes.sync(var1, MACHINES.values());
               } catch (Throwable var7) {
                  FLPV.LOGGER.error("Factory lathes failed", var7);
               }
            }

            if (tickCounter % 40 == 0) {
               try {
                  spawnAmbientParticles(var1);
               } catch (Throwable var6) {
                  FLPV.LOGGER.error("Factory plant particles failed", var6);
               }
            }

            if (saveDirty && tickCounter % 100 == 0) {
               save();
            }

            try {
               syncPlayers(var1);
            } catch (Throwable var5) {
               FLPV.LOGGER.error("Factory plant sync failed", var5);
            }
         }
      }
   }

   static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   private static void processTimers(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();
      boolean var3 = false;
      Iterator var4 = POINTS.values().iterator();

      while (var4.hasNext()) {
         FLPVFactoryPlant.Point var5 = (FLPVFactoryPlant.Point)var4.next();
         if (var5.state == 0) {
            if (var5.lockedBy != null && var1 >= var5.lockedUntilMs) {
               REPAIR_SESSIONS.remove(var5.lockedBy);
               var5.lockedBy = null;
               var3 = true;
            }
         } else if (var5.state == 1) {
            if (var1 >= var5.repairEndMs) {
               var5.state = 2;
               var5.restoredUntilMs = var1 + 3000L;
               queueRestore(var5);
               var3 = true;
               ServerLevel var6 = levelOf(var0, var5.dim);
               if (var6 != null && var6.hasChunkAt(BlockPos.containing(var5.cx(), var5.cy(), var5.cz()))) {
                  var6.sendParticles(ParticleTypes.HAPPY_VILLAGER, var5.cx(), var5.cy(), var5.cz(), 14, 0.6, 0.5, 0.6, 0.02);
                  var6.playSound(null, var5.cx(), var5.cy(), var5.cz(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.4F);
                  var6.playSound(null, var5.cx(), var5.cy(), var5.cz(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.5F, 1.6F);
               }

               ServerPlayer var7 = findByName(var0, var5.repairerName);
               if (var7 != null) {
                  var7.sendSystemMessage(Component.literal("§a[Завод] Ремонт завершён: " + faultName(var5.fault) + " восстановлена."));
               }

               FLPVActionLog.log(var5.repairerName.isEmpty() ? "Завод" : var5.repairerName, "Завод", "ремонт завершён", describe(var5));
            }
         } else if (var5.state == 2 && var1 >= var5.restoredUntilMs) {
            var4.remove();
            var3 = true;
         }
      }

      for (FLPVFactoryPlant.Machine var9 : MACHINES.values()) {
         if (var9.state == 1 && var1 > var9.startMs + 180000L + 20000L) {
            FLPVFactoryPlant.MachineSession var10 = var9.user == null ? null : MACHINE_SESSIONS.get(var9.user);
            if (var10 != null && var10.machineId == var9.id) {
               MACHINE_SESSIONS.remove(var9.user);
            }

            var9.state = 0;
            var9.user = null;
            var9.userName = "";
            var3 = true;
         } else if (var9.state == 2 && var1 >= var9.doneUntilMs) {
            var9.state = 0;
            var9.user = null;
            var9.userName = "";
            var9.rewardDollars = 0;
            var9.rewardMaterials = 0;
            var3 = true;
         }
      }

      REPAIR_SESSIONS.entrySet().removeIf(var2 -> var1 - var2.getValue().startMs > 125000L);
      if (var3) {
         touch();
      }
   }

   private static ServerPlayer findByName(MinecraftServer var0, String var1) {
      return var1 != null && !var1.isEmpty() ? var0.getPlayerList().getPlayerByName(var1) : null;
   }

   private static void spawnAmbientParticles(MinecraftServer var0) {
      for (FLPVFactoryPlant.Point var2 : POINTS.values()) {
         if (var2.state == 0 || var2.state == 1) {
            ServerLevel var3 = levelOf(var0, var2.dim);
            if (var3 != null) {
               BlockPos var4 = BlockPos.containing(var2.cx(), var2.cy(), var2.cz());
               if (var3.hasChunkAt(var4)) {
                  boolean var5 = false;

                  for (ServerPlayer var7 : var3.players()) {
                     if (var7.distanceToSqr(var2.cx(), var2.cy(), var2.cz()) < 2304.0) {
                        var5 = true;
                        break;
                     }
                  }

                  if (var5) {
                     if (var2.state == 0) {
                        var3.sendParticles(ParticleTypes.ELECTRIC_SPARK, var2.cx(), var2.cy(), var2.cz(), 3 + var2.severity, 0.35, 0.3, 0.35, 0.12);
                        if (var2.severity >= 3) {
                           var3.sendParticles(ParticleTypes.SMOKE, var2.cx(), var2.cy() + 0.3, var2.cz(), 2, 0.25, 0.2, 0.25, 0.01);
                        }
                     } else {
                        var3.sendParticles(ParticleTypes.WAX_ON, var2.cx(), var2.cy(), var2.cz(), 3, 0.4, 0.3, 0.4, 0.0);
                     }
                  }
               }
            }
         }
      }
   }

   private static void syncPlayers(MinecraftServer var0) {
      if (tickCounter % 5 == 0) {
         if (industryDirty) {
            industryDirty = false;
            version++;
         }

         boolean var1 = MACHINES.size() > 32;
         HashMap var2 = null;

         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            Integer var5 = LAST_SYNC_VERSION.get(var4.getUUID());
            if (var5 != null && var5 == version) {
               double[] var6 = LAST_SYNC_POS.get(var4.getUUID());
               if (!var1 || var6 == null || Math.abs(var4.getX() - var6[0]) + Math.abs(var4.getZ() - var6[1]) < 24.0) {
                  continue;
               }
            }

            if (var2 == null) {
               var2 = new HashMap();
            }

            sendSnapshot(var4, var2);
         }
      }
   }

   private static List<FLPVFactoryPlant.Machine> nearestMachines(ServerPlayer var0) {
      String var1 = dimOf(var0.level());
      ArrayList<FLPVFactoryPlant.Machine> var2 = new ArrayList<>();

      for (FLPVFactoryPlant.Machine var4 : MACHINES.values()) {
         if (var1.equals(var4.dim)) {
            var2.add(var4);
         }
      }

      var2.sort(Comparator.comparingDouble(var1x -> var0.distanceToSqr(var1x.x, var1x.y, var1x.z)));
      return var2;
   }

   public static synchronized List<Integer> sentMachineIdsForTests(ServerPlayer var0) {
      ensureLoaded();
      ArrayList var1 = new ArrayList();

      for (FLPVFactoryPlant.Machine var3 : nearestMachines(var0)) {
         if (var1.size() >= 32) {
            break;
         }

         var1.add(var3.id);
      }

      return var1;
   }

   public static synchronized int addMachineForTests(String var0, double var1, double var3, double var5) {
      ensureLoaded();
      FLPVFactoryPlant.Machine var7 = new FLPVFactoryPlant.Machine();
      var7.id = nextMachineId++;
      var7.name = "ТЕСТ";
      var7.dim = var0;
      var7.x = var1;
      var7.y = var3;
      var7.z = var5;
      MACHINES.put(var7.id, var7);
      touch();
      return var7.id;
   }

   public static synchronized void removeMachineForTests(int var0) {
      MACHINES.remove(var0);
      touch();
   }

   private static FLPVFactoryPlant.Shared build(String var0, long var1) {
      FLPVFactoryPlant.Shared var3 = new FLPVFactoryPlant.Shared();

      for (Zone var5 : FLPVZones.all()) {
         int var6 = FLPVFactorySyncS2CPacket.kindOf(var5.type);
         if (var6 >= 0 && (var5.dimension == null || var0.equals(var5.dimension))) {
            if (var3.zones.size() >= 32) {
               break;
            }

            FLPVTeam var7 = FLPVIndustry.sideOf(var5);
            var3.zones
               .add(
                  new FLPVFactorySyncS2CPacket.ZoneView(
                     var5.id,
                     var5.name == null ? var5.id : var5.name,
                     (int)Math.floor(var5.minX),
                     (int)Math.floor(var5.minY),
                     (int)Math.floor(var5.minZ),
                     (int)Math.ceil(var5.maxX),
                     (int)Math.ceil(var5.maxY),
                     (int)Math.ceil(var5.maxZ),
                     integrity(var5.id),
                     var6,
                     FLPVIndustryQuality.percent(quality(var5)),
                     var7.isPlayable() ? var7.configName() : ""
                  )
               );
         }
      }

      for (FLPVFactoryPlant.Point var16 : POINTS.values()) {
         if (var0.equals(var16.dim)) {
            if (var3.points.size() >= 96) {
               break;
            }

            int var18 = 0;
            int var20 = 0;
            if (var16.state == 1) {
               var18 = (int)Math.max(0L, Math.min((long)repairMs(var16), var16.repairEndMs - var1));
               var20 = repairMs(var16);
            } else if (var16.state == 2) {
               var18 = (int)Math.max(0L, var16.restoredUntilMs - var1);
               var20 = 3000;
            }

            boolean var8 = var16.state == 0 && var16.lockedBy != null && var1 < var16.lockedUntilMs;
            var3.points
               .add(
                  new FLPVFactorySyncS2CPacket.PointView(
                     var16.id,
                     var16.zone,
                     (float)var16.cx(),
                     (float)var16.cy(),
                     (float)var16.cz(),
                     var16.minX,
                     var16.minY,
                     var16.minZ,
                     var16.maxX + 1,
                     var16.maxY + 1,
                     var16.maxZ + 1,
                     var16.severity,
                     effectiveFault(var16),
                     var16.state,
                     var18,
                     var20,
                     var16.repairerName == null ? "" : var16.repairerName,
                     var8
                  )
               );
         }
      }

      HashMap<Zone, Double> var15 = new HashMap<>();

      for (FLPVFactoryPlant.Machine var19 : MACHINES.values()) {
         if (var0.equals(var19.dim)) {
            int var21 = 0;
            short var22 = 0;
            if (var19.state == 1) {
               var21 = (int)Math.max(0L, Math.min(32000L, var19.endMs - var1));
               var22 = 32000;
            } else if (var19.state == 2) {
               var21 = (int)Math.max(0L, var19.doneUntilMs - var1);
               var22 = 3000;
            }

            Zone var9 = zoneAt(var19.dim, var19.x, var19.y, var19.z);
            double var10 = var9 == null ? 1.0 : var15.computeIfAbsent(var9, FLPVFactoryPlant::quality);
            boolean var12 = var9 == null || FLPVIndustryQuality.machineWorks(var19.id, var10, 25);
            int var13 = var9 == null ? 100 : FLPVIndustryQuality.percent(var10);
            var3.machines.add(var19);
            var3.views
               .add(
                  new FLPVFactorySyncS2CPacket.MachineView(
                     var19.id,
                     var19.name,
                     (float)var19.x,
                     (float)var19.y,
                     (float)var19.z,
                     var19.state,
                     var21,
                     var22,
                     var19.userName == null ? "" : var19.userName,
                     var12,
                     var13,
                     var19.rewardDollars,
                     var19.rewardMaterials
                  )
               );
         }
      }

      return var3;
   }

   private static void sendSnapshot(ServerPlayer var0, Map<String, FLPVFactoryPlant.Shared> var1) {
      LAST_SYNC_VERSION.put(var0.getUUID(), version);
      String var2 = dimOf(var0.level());
      long var3 = System.currentTimeMillis();
      FLPVFactoryPlant.Shared var5 = var1.computeIfAbsent(var2, var2x -> build(var2x, var3));
      LAST_SYNC_POS.put(var0.getUUID(), new double[]{var0.getX(), var0.getZ()});
      List<FLPVFactorySyncS2CPacket.MachineView> var6;
      if (var5.views.size() <= 32) {
         var6 = var5.views;
      } else {
         Integer[] var7 = new Integer[var5.machines.size()];
         double[] var8 = new double[var7.length];

         for (int var9 = 0; var9 < var7.length; var9++) {
            var7[var9] = var9;
            FLPVFactoryPlant.Machine var10 = var5.machines.get(var9);
            var8[var9] = var0.distanceToSqr(var10.x, var10.y, var10.z);
         }

         Arrays.sort(var7, Comparator.comparingDouble(var1x -> var8[var1x]));
         var6 = new ArrayList<>(32);

         for (int var11 = 0; var11 < 32; var11++) {
            var6.add(var5.views.get(var7[var11]));
         }
      }

      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVFactorySyncS2CPacket(var5.zones, var5.points, var6, cooldownLeft(var0.getUUID(), var3))
         );
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      LAST_SYNC_VERSION.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onDimensionChange(PlayerChangedDimensionEvent var0) {
      LAST_SYNC_VERSION.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      LAST_SYNC_POS.remove(var1);
      synchronized (FLPVFactoryPlant.class) {
         releaseRepair(var1);
         cancelMachineSession(var1);
         LAST_SYNC_VERSION.remove(var1);
         LAST_INTERACT.remove(var1);
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVFactoryPlant.class) {
         if (loaded) {
            tickRestore(var0.getServer(), Integer.MAX_VALUE);
            save();
         }
      }
   }

   private static ServerPlayer playerOf(CommandSourceStack var0) {
      try {
         return var0.getPlayerOrException();
      } catch (Exception var2) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return null;
      }
   }

   public static synchronized int createTestZone(CommandSourceStack var0, int var1) {
      ServerPlayer var2 = playerOf(var0);
      if (var2 == null) {
         return 0;
      } else {
         ensureLoaded();
         removeZonePoints("test_factory");
         FLPVZones.delete("test_factory");
         String var3 = dimOf(var2.level());
         double var4 = Math.floor(var2.getX());
         double var6 = Math.floor(var2.getY());
         double var8 = Math.floor(var2.getZ());
         Zone var10 = FLPVZones.create(
            "test_factory",
            ZoneType.FACTORY,
            var3,
            var4 - var1,
            var6 - 3.0,
            var8 - var1,
            var4 + var1 + 1.0,
            var6 + 9.0,
            var8 + var1 + 1.0,
            "ТЕСТОВАЯ ЗОНА ЗАВОДА"
         );
         FLPVIndustry.zoneCreated(var2.serverLevel(), var10, var2.position());
         FLPVIndustry.captureNow(var2.server, var10);
         touch();
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Завод] Тестовая зона создана: радиус "
                  + var1
                  + ", центр ["
                  + (int)var4
                  + " "
                  + (int)var6
                  + " "
                  + (int)var8
                  + "]. Блоки снимаются как целое состояние; взрывайте их или §e/fp factory testzone damage§a. Прочность падает (1 % блоков = 5 %), ремонт за доллары у заводчанина (/dummyzavod)."
            ),
            true
         );
         return 1;
      }
   }

   public static synchronized void zoneDeleted(String var0) {
      ensureLoaded();
      removeZonePoints(var0);
      touch();
   }

   public static synchronized void zonesChanged() {
      ensureLoaded();
      touch();
   }

   public static synchronized int[] faultsOf(String var0) {
      ensureLoaded();
      int var1 = 0;
      int var2 = 0;

      for (FLPVFactoryPlant.Point var4 : POINTS.values()) {
         if (var0.equals(var4.zone)) {
            if (var4.state == 0) {
               var1++;
            } else if (var4.state == 1) {
               var2++;
            }
         }
      }

      return new int[]{var1, var2};
   }

   public static synchronized int machinesIn(Zone var0) {
      ensureLoaded();
      int var1 = 0;

      for (FLPVFactoryPlant.Machine var3 : MACHINES.values()) {
         if (var0.contains(var3.dim, var3.x, var3.y, var3.z)) {
            var1++;
         }
      }

      return var1;
   }

   public static synchronized double[] machineFor(Zone var0, ServerPlayer var1) {
      ensureLoaded();
      FLPVFactoryPlant.Machine var2 = null;
      double var3 = Double.MAX_VALUE;

      for (FLPVFactoryPlant.Machine var6 : MACHINES.values()) {
         if (var0.contains(var6.dim, var6.x, var6.y, var6.z)) {
            double var7 = var6.x - var1.getX();
            double var9 = var6.z - var1.getZ();
            double var11 = var7 * var7 + var9 * var9 + (var6.state != 0 && !var1.getUUID().equals(var6.user) ? 1.0E9 : 0.0);
            if (var11 < var3) {
               var3 = var11;
               var2 = var6;
            }
         }
      }

      return var2 == null ? null : new double[]{var2.x, var2.y, var2.z};
   }

   public static synchronized double[] machineBox(Zone var0) {
      ensureLoaded();
      double[] var1 = null;

      for (FLPVFactoryPlant.Machine var3 : MACHINES.values()) {
         if (var0.contains(var3.dim, var3.x, var3.y, var3.z)) {
            if (var1 == null) {
               var1 = new double[]{var3.x - 1.0, var3.z - 1.0, var3.x + 1.0, var3.z + 1.0};
            }

            var1[0] = Math.min(var1[0], var3.x - 1.0);
            var1[1] = Math.min(var1[1], var3.z - 1.0);
            var1[2] = Math.max(var1[2], var3.x + 1.0);
            var1[3] = Math.max(var1[3], var3.z + 1.0);
         }
      }

      return var1;
   }

   private static void removeZonePoints(String var0) {
      boolean var1 = POINTS.values().removeIf(var1x -> var0.equals(var1x.zone));
      if (var1) {
         REPAIR_SESSIONS.clear();
         touch();
      }
   }

   public static synchronized int removeTestZone(CommandSourceStack var0) {
      ensureLoaded();
      removeZonePoints("test_factory");
      boolean var1 = FLPVZones.delete("test_factory");
      touch();
      if (!var1) {
         var0.sendFailure(Component.literal("§c[Завод] Тестовой зоны нет."));
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§a[Завод] Тестовая зона и все её неисправности удалены."), true);
         return 1;
      }
   }

   private static Zone zoneForCommand(ServerPlayer var0) {
      Zone var1 = zoneAt(dimOf(var0.level()), var0.getX(), var0.getY(), var0.getZ());
      if (var1 != null) {
         return var1;
      } else {
         Zone var2 = FLPVZones.get("test_factory");
         return var2 != null && dimOf(var0.level()).equals(var2.dimension) ? var2 : null;
      }
   }

   public static synchronized int info(CommandSourceStack var0) {
      ensureLoaded();
      int var1 = 0;

      for (Zone var3 : FLPVZones.all()) {
         if (var3.type == ZoneType.FACTORY) {
            var1++;
            int var4 = 0;
            int var5 = 0;

            for (FLPVFactoryPlant.Point var7 : POINTS.values()) {
               if (var3.id.equals(var7.zone)) {
                  if (var7.state == 0) {
                     var4++;
                  } else if (var7.state == 1) {
                     var5++;
                  }
               }
            }

            int var8 = var4;
            int var9 = var5;
            var0.sendSuccess(
               () -> Component.literal(
                  "§e[Завод] Зона §f"
                     + var3.id
                     + " §7("
                     + var3.dimension
                     + ") §eцелостность: §f"
                     + integrity(var3.id)
                     + "% §7| неисправностей: "
                     + var8
                     + ", в ремонте: "
                     + var9
               ),
               false
            );
         }
      }

      if (var1 == 0) {
         var0.sendFailure(Component.literal("§c[Завод] Зон завода нет. Создайте: /factoryzone create <радиус> (или /fp factory testzone create для проверки)"));
      }

      var0.sendSuccess(() -> Component.literal("§e[Завод] Станков: §f" + MACHINES.size()), false);
      return var1;
   }

   public static synchronized int damage(CommandSourceStack var0, int var1) {
      ServerPlayer var2 = playerOf(var0);
      if (var2 == null) {
         return 0;
      } else {
         Zone var3 = zoneForCommand(var2);
         if (var3 == null) {
            var0.sendFailure(
               Component.literal("§c[Завод] Встаньте в зону завода (/factoryzone create <радиус>) или создайте тестовую: /fp factory testzone create")
            );
            return 0;
         } else {
            int var4 = FLPVIndustry.breakRandom(var2.server, var3, var1, var2.getGameProfile().getName());
            var0.sendSuccess(() -> Component.literal("§a[Завод] Разрушено блоков: " + var4 + ". Прочность зоны: " + integrity(var3.id) + "%."), true);
            return var4;
         }
      }
   }

   public static synchronized int repairAll(CommandSourceStack var0) {
      ServerPlayer var1 = playerOf(var0);
      if (var1 == null) {
         return 0;
      } else {
         Zone var2 = zoneForCommand(var1);
         if (var2 == null) {
            var0.sendFailure(Component.literal("§c[Завод] Встаньте в зону завода."));
            return 0;
         } else {
            int var3 = FLPVIndustry.adminRepair(var2);
            var0.sendSuccess(() -> Component.literal("§a[Завод] Зона отремонтирована мгновенно: прочность 100 %, возвращается блоков: " + var3 + "."), true);
            return var3;
         }
      }
   }

   public static synchronized int createMachine(CommandSourceStack var0, String var1) {
      ServerPlayer var2 = playerOf(var0);
      if (var2 == null) {
         return 0;
      } else {
         ensureLoaded();
         HitResult var4 = var2.pick(6.0, 0.0F, false);
         Vec3 var3;
         if (var4 instanceof BlockHitResult var5 && var4.getType() == Type.BLOCK) {
            BlockPos var6 = var5.getBlockPos().above();
            var3 = new Vec3(var6.getX() + 0.5, var6.getY(), var6.getZ() + 0.5);
         } else {
            var3 = new Vec3(Math.floor(var2.getX()) + 0.5, var2.getY(), Math.floor(var2.getZ()) + 0.5);
         }

         FLPVFactoryPlant.Machine var8 = new FLPVFactoryPlant.Machine();
         var8.id = nextMachineId++;
         var8.name = var1 != null && !var1.isBlank() ? var1.trim().toUpperCase(Locale.ROOT) : "СТАНОК";
         var8.dim = dimOf(var2.level());
         var8.x = var3.x;
         var8.y = var3.y;
         var8.z = var3.z;
         MACHINES.put(var8.id, var8);
         touch();
         ServerLevel var9 = var2.serverLevel();
         Direction var7 = FLPVLathes.side(var9, FLPVLathes.posOf(var8), var2.getDirection().getOpposite());
         if (var7 != null) {
            FLPVLathes.put(var9, FLPVLathes.posOf(var8), var7);
         }

         var0.sendSuccess(
            () -> Component.literal(
               var7 == null
                  ? "§e[Станок] Для модели нужно 3 свободных блока в ряд: пока это голограмма. Освободите место и напишите /machine model."
                  : "§a[Станок] Модель стоит лицом на " + FLPVLathes.name(var7) + ". Повернуть: /machine turn."
            ),
            false
         );
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Станок] «"
                  + var8.name
                  + "» №"
                  + var8.id
                  + " создан на ["
                  + (int)Math.floor(var8.x)
                  + " "
                  + (int)Math.floor(var8.y)
                  + " "
                  + (int)Math.floor(var8.z)
                  + "]. ПКМ по голограмме — смена на 60 с; норма 10 смен, выплата рабочему "
                  + FLPVJobIncome.scaleMachine(100L)
                  + " $, в казну фракции "
                  + FLPVJobIncome.scale(20L)
                  + " $ (не больше "
                  + FLPVJobIncome.capMachine(833L)
                  + " $ в час на рабочего, +"
                  + FLPVSkills.limitPerLevel()
                  + " $ за уровень навыка)."
            ),
            true
         );
         return 1;
      }
   }

   public static synchronized int removeMachine(CommandSourceStack var0) {
      ServerPlayer var1 = playerOf(var0);
      if (var1 == null) {
         return 0;
      } else {
         ensureLoaded();
         FLPVFactoryPlant.Machine var2 = null;
         double var3 = 64.0;

         for (FLPVFactoryPlant.Machine var6 : MACHINES.values()) {
            if (dimOf(var1.level()).equals(var6.dim)) {
               double var7 = var1.distanceToSqr(var6.x, var6.y, var6.z);
               if (var7 < var3) {
                  var3 = var7;
                  var2 = var6;
               }
            }
         }

         if (var2 == null) {
            var0.sendFailure(Component.literal("§c[Станок] В радиусе 8 блоков станка нет."));
            return 0;
         } else {
            FLPVFactoryPlant.Machine var9 = var2;
            MACHINES.remove(var9.id);
            FLPVLathes.clear(var1.serverLevel(), FLPVLathes.posOf(var9));
            if (var9.user != null) {
               MACHINE_SESSIONS.remove(var9.user);
            }

            touch();
            var0.sendSuccess(() -> Component.literal("§a[Станок] «" + var9.name + "» №" + var9.id + " удалён."), true);
            return 1;
         }
      }
   }

   public static synchronized String removeMachineLookedAt(ServerPlayer var0) {
      ensureLoaded();
      Vec3 var1 = var0.getEyePosition();
      BlockHitResult var2 = var0.level().clip(new ClipContext(var1, var1.add(var0.getLookAngle().scale(6.0)), Block.COLLIDER, Fluid.NONE, var0));
      if (var2.getType() == Type.BLOCK && var0.level().getBlockState(var2.getBlockPos()).getBlock() instanceof LatheBlock) {
         BlockPos var22 = LatheBlock.middle(var0.level().getBlockState(var2.getBlockPos()), var2.getBlockPos());
         String var23 = "без точки";

         for (FLPVFactoryPlant.Machine var25 : new ArrayList<>(MACHINES.values())) {
            if (dimOf(var0.level()).equals(var25.dim) && FLPVLathes.posOf(var25).equals(var22)) {
               MACHINES.remove(var25.id);
               if (var25.user != null) {
                  MACHINE_SESSIONS.remove(var25.user);
               }

               touch();
               var23 = "«" + var25.name + "» №" + var25.id;
            }
         }

         FLPVLathes.clear(var0.serverLevel(), var22);
         return var23;
      } else {
         Vec3 var3 = var0.getEyePosition();
         Vec3 var4 = var0.getLookAngle();
         FLPVFactoryPlant.Machine var5 = null;
         double var6 = Double.MAX_VALUE;

         for (FLPVFactoryPlant.Machine var9 : MACHINES.values()) {
            if (dimOf(var0.level()).equals(var9.dim)) {
               double var10 = var9.x - var3.x;
               double var12 = var9.y + 0.5 - var3.y;
               double var14 = var9.z - var3.z;
               double var16 = var10 * var4.x + var12 * var4.y + var14 * var4.z;
               if (!(var16 < -0.5) && !(var16 > 6.0)) {
                  double var18 = var10 * var10 + var12 * var12 + var14 * var14 - var16 * var16;
                  if (!(var18 > 2.25)) {
                     double var20 = var18 + var16 * 0.01;
                     if (var20 < var6) {
                        var6 = var20;
                        var5 = var9;
                     }
                  }
               }
            }
         }

         if (var5 == null) {
            return null;
         } else {
            MACHINES.remove(var5.id);
            FLPVLathes.clear(var0.serverLevel(), FLPVLathes.posOf(var5));
            if (var5.user != null) {
               MACHINE_SESSIONS.remove(var5.user);
            }

            touch();
            return "«" + var5.name + "» №" + var5.id;
         }
      }
   }

   public static synchronized int removeMachineById(CommandSourceStack var0, int var1) {
      ensureLoaded();
      FLPVFactoryPlant.Machine var2 = MACHINES.remove(var1);
      if (var2 == null) {
         var0.sendFailure(Component.literal("§c[Станок] Нет станка №" + var1 + " (/machine list)."));
         return 0;
      } else {
         FLPVLathes.clear(levelOf(var0.getServer(), var2.dim), FLPVLathes.posOf(var2));
         if (var2.user != null) {
            MACHINE_SESSIONS.remove(var2.user);
         }

         touch();
         var0.sendSuccess(() -> Component.literal("§a[Станок] «" + var2.name + "» №" + var2.id + " удалён."), true);
         return 1;
      }
   }

   public static synchronized int modelMachines(CommandSourceStack var0, boolean var1) {
      ServerPlayer var2 = playerOf(var0);
      if (var2 == null) {
         return 0;
      } else {
         ensureLoaded();
         int var3 = 0;
         int var4 = 0;
         int var5 = 0;
         ArrayList var6 = new ArrayList();
         FLPVFactoryPlant.Machine var7 = var1 ? null : nearestTo(var2, 8.0);
         if (!var1 && var7 == null) {
            var0.sendFailure(Component.literal("§c[Станок] В радиусе 8 блоков станка нет."));
            return 0;
         } else {
            for (FLPVFactoryPlant.Machine var9 : var1 ? new ArrayList<>(MACHINES.values()) : List.of(var7)) {
               ServerLevel var10 = levelOf(var0.getServer(), var9.dim);
               BlockPos var11 = FLPVLathes.posOf(var9);
               if (var10 == null || var10.getChunkSource().getChunkNow(var11.getX() >> 4, var11.getZ() >> 4) == null) {
                  var5++;
               } else if (FLPVLathes.at(var10, var11) != null) {
                  var4++;
               } else {
                  Direction var12 = FLPVLathes.side(var10, var11, var1 ? null : var2.getDirection().getOpposite());
                  if (var12 == null) {
                     var6.add("№" + var9.id + " [" + var11.getX() + " " + var11.getY() + " " + var11.getZ() + "]");
                  } else {
                     FLPVLathes.put(var10, var11, var12);
                     var3++;
                  }
               }
            }

            String var13 = "[Станок] Модель поставлена: "
               + var3
               + (var4 > 0 ? ", уже была: " + var4 : "")
               + (var5 > 0 ? ", в незагруженных чанках: " + var5 + " (подойдите к ним)" : "");
            var0.sendSuccess(() -> Component.literal("§a" + var13), true);
            if (!var6.isEmpty()) {
               var0.sendSuccess(() -> Component.literal("§e[Станок] Нет трёх свободных блоков в ряд, осталась голограмма: " + String.join(", ", var6)), false);
            }

            return var3;
         }
      }
   }

   public static synchronized int turnMachine(CommandSourceStack var0) {
      ServerPlayer var1 = playerOf(var0);
      if (var1 == null) {
         return 0;
      } else {
         ensureLoaded();
         FLPVFactoryPlant.Machine var2 = nearestTo(var1, 8.0);
         if (var2 != null && FLPVLathes.at(var1.serverLevel(), FLPVLathes.posOf(var2)) != null) {
            Direction var3 = FLPVLathes.turn(var1.serverLevel(), FLPVLathes.posOf(var2));
            if (var3 == null) {
               var0.sendFailure(Component.literal("§c[Станок] Повернуть некуда: вокруг нет трёх свободных блоков в ряд."));
               return 0;
            } else {
               var0.sendSuccess(
                  () -> Component.literal("§a[Станок] «" + var2.name + "» №" + var2.id + " повёрнут лицом на " + FLPVLathes.name(var3) + "."), true
               );
               return 1;
            }
         } else {
            var0.sendFailure(Component.literal("§c[Станок] Рядом нет станка с моделью (/machine model поставит её)."));
            return 0;
         }
      }
   }

   private static FLPVFactoryPlant.Machine nearestTo(ServerPlayer var0, double var1) {
      FLPVFactoryPlant.Machine var3 = null;
      double var4 = var1 * var1;

      for (FLPVFactoryPlant.Machine var7 : MACHINES.values()) {
         if (dimOf(var0.level()).equals(var7.dim)) {
            double var8 = var0.distanceToSqr(var7.x, var7.y, var7.z);
            if (var8 < var4) {
               var4 = var8;
               var3 = var7;
            }
         }
      }

      return var3;
   }

   public static synchronized void latheBroken(ServerPlayer var0, BlockPos var1) {
      ensureLoaded();
      String var2 = dimOf(var0.level());

      for (FLPVFactoryPlant.Machine var4 : new ArrayList<>(MACHINES.values())) {
         if (var2.equals(var4.dim) && FLPVLathes.posOf(var4).equals(var1)) {
            MACHINES.remove(var4.id);
            if (var4.user != null) {
               MACHINE_SESSIONS.remove(var4.user);
            }

            touch();
            var0.sendSystemMessage(Component.literal("§e[Станок] «" + var4.name + "» №" + var4.id + " удалён вместе с моделью."));
         }
      }
   }

   public static synchronized int listMachines(CommandSourceStack var0) {
      ensureLoaded();
      var0.sendSuccess(() -> Component.literal("§e[Станок] Всего: " + MACHINES.size()), false);

      for (FLPVFactoryPlant.Machine var2 : MACHINES.values()) {
         var0.sendSuccess(
            () -> Component.literal(
               "§7- §f№"
                  + var2.id
                  + " "
                  + var2.name
                  + " §7["
                  + (int)Math.floor(var2.x)
                  + " "
                  + (int)Math.floor(var2.y)
                  + " "
                  + (int)Math.floor(var2.z)
                  + "] "
                  + var2.dim
                  + (powered(var2) ? "" : " §c(нет питания)")
            ),
            false
         );
      }

      return MACHINES.size();
   }

   private static final class FileState {
      int version = 1;
      int nextPointId = 1;
      int nextMachineId = 1;
      List<FLPVFactoryPlant.Point> points = new ArrayList<>();
      List<FLPVFactoryPlant.Machine> machines = new ArrayList<>();
   }

   public static final class Machine {
      public int id;
      public String name = "СТАНОК";
      public String dim;
      public double x;
      public double y;
      public double z;
      public transient int state = 0;
      public transient UUID user;
      public transient String userName = "";
      public transient long startMs;
      public transient long endMs;
      public transient long doneUntilMs;
      public transient int rewardDollars;
      public transient int rewardMaterials;
   }

   private static final class MachineSession {
      final int id;
      final UUID player;
      final int machineId;
      final int weapon;
      final int glueMs;
      final long startMs;
      final FLPVPressClock clock;
      final int game;
      final int mode;
      final boolean weighted;
      final FLPVShiftGames.Job job;

      MachineSession(int var1, UUID var2, int var3, int var4, int var5, long var6, int var8, int var9, boolean var10) {
         this.id = var1;
         this.player = var2;
         this.machineId = var3;
         this.weapon = var4;
         this.glueMs = var5;
         this.startMs = var6;
         this.game = var8;
         this.mode = var9;
         this.weighted = var10;
         this.job = FLPVShiftGames.job(var8, var4, var5, var10, var9);
         this.clock = new FLPVPressClock(var6, this.job.maxSteps());
      }
   }

   public static final class Point {
      public int id;
      public String zone;
      public String dim;
      public int minX;
      public int minY;
      public int minZ;
      public int maxX;
      public int maxY;
      public int maxZ;
      public int blocks = 1;
      public int severity = 1;
      public int fault = 0;
      public int state = 0;
      public long createdMs;
      public long repairEndMs;
      public String repairerName = "";
      public long restoredUntilMs;
      public List<FLPVFactoryPlant.Saved> saved = new ArrayList<>();
      public transient UUID lockedBy;
      public transient long lockedUntilMs;

      public double cx() {
         return (this.minX + this.maxX + 1) / 2.0;
      }

      public double cy() {
         return (this.minY + this.maxY + 1) / 2.0;
      }

      public double cz() {
         return (this.minZ + this.maxZ + 1) / 2.0;
      }
   }

   private static final class RepairSession {
      final int id;
      final UUID player;
      final int pointId;
      final long seed;
      final int wires;
      final long startMs;

      RepairSession(int var1, UUID var2, int var3, long var4, int var6, long var7) {
         this.id = var1;
         this.player = var2;
         this.pointId = var3;
         this.seed = var4;
         this.wires = var6;
         this.startMs = var7;
      }
   }

   private record Restore(String dim, int x, int y, int z, String state, String nbt, long since) {
   }

   public static final class Saved {
      public int x;
      public int y;
      public int z;
      public String state = "";
      public String nbt = "";
   }

   private static final class Shared {
      final List<FLPVFactorySyncS2CPacket.ZoneView> zones = new ArrayList<>();
      final List<FLPVFactorySyncS2CPacket.PointView> points = new ArrayList<>();
      final List<FLPVFactoryPlant.Machine> machines = new ArrayList<>();
      final List<FLPVFactorySyncS2CPacket.MachineView> views = new ArrayList<>();
   }
}
