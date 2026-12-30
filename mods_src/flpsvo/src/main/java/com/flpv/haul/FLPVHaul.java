package com.flpv.haul;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapMarkerType;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.industry.FLPVIndustry;
import com.flpv.network.FLPVHackStartS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgs;
import com.flpv.pvd.CrateYard;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVMarkers;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.supplier.FLPVGrid;
import com.flpv.supplier.FLPVSupplier;
import com.flpv.util.FLPVPressClock;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVHaul {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static final Random RANDOM = new Random();
   private static FLPVHaul.Config CONFIG;
   private static final List<FLPVHaul.Point> POINTS = new ArrayList<>();
   private static int nextPointId = 1;
   private static boolean pointsLoaded = false;
   private static final Set<FLPVCrateEntity> CRATES = new LinkedHashSet<>();
   private static long loadSeq = 0L;
   private static int tickCounter = 0;
   private static final Map<UUID, Long> PICKUP_LOCK = new HashMap<>();
   private static final Map<UUID, FLPVHaul.HackSession> HACKS = new HashMap<>();
   private static final Map<UUID, Long> HACK_COOLDOWN = new HashMap<>();
   private static final Map<Integer, Long> CRATE_COOLDOWN = new HashMap<>();
   private static int nextHackId = 1;
   private static final long HACK_SESSION_MS = 90000L;
   public static final int MODE_OFF = 0;
   public static final int MODE_LOAD = 1;
   public static final int MODE_DROP = 2;
   private static final Map<UUID, FLPVHaul.Loading> LOADINGS = new HashMap<>();
   private static volatile long lastPayDayMs;
   public static final int ACTIVE_PERCENT = 70;
   private static final Set<Integer> INACTIVE = ConcurrentHashMap.newKeySet();

   private FLPVHaul() {
   }

   private static Path dir() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv");
   }

   public static synchronized FLPVHaul.Config config() {
      if (CONFIG == null) {
         Path var0 = dir().resolve("haul.json");

         try {
            Files.createDirectories(var0.getParent());
            if (Files.exists(var0)) {
               try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
                  CONFIG = (FLPVHaul.Config)GSON.fromJson(var1, FLPVHaul.Config.class);
               }
            }
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to read haul.json", var6);
         }

         if (CONFIG == null) {
            CONFIG = new FLPVHaul.Config();
            saveConfig();
         } else if (CONFIG.version < (new FLPVHaul.Config()).version) {
            FLPVHaul.Config var7 = new FLPVHaul.Config();
            if (CONFIG.version < 7) {
               CONFIG.hackDifficulty = var7.hackDifficulty;
               CONFIG.hackRoundsOwner = var7.hackRoundsOwner;
               CONFIG.hackRoundsNeutral = var7.hackRoundsNeutral;
               CONFIG.hackRoundsEnemy = var7.hackRoundsEnemy;
               CONFIG.hackRoundsEnemyEasier = var7.hackRoundsEnemyEasier;
               CONFIG.hackMarkEnemySeconds = var7.hackMarkEnemySeconds;
               CONFIG.hackMarkNeutralSeconds = var7.hackMarkNeutralSeconds;
            }

            if (CONFIG.version < 8) {
               if (Arrays.equals(CONFIG.deliverDollars, new int[]{5, 15, 25})) {
                  CONFIG.deliverDollars = var7.deliverDollars;
               }

               if (Arrays.equals(CONFIG.deliverMaterials, new int[]{10, 20, 35})) {
                  CONFIG.deliverMaterials = var7.deliverMaterials;
               }

               if (Arrays.equals(CONFIG.deliverFactionMaterials, new int[]{8, 15, 20})) {
                  CONFIG.deliverFactionMaterials = var7.deliverFactionMaterials;
               }

               CONFIG.crateHourlyCap = var7.crateHourlyCap;
               CONFIG.materialDollars = var7.materialDollars;
            }

            if (CONFIG.version < 9) {
               if (CONFIG.maxCratesPerTruck == 8) {
                  CONFIG.maxCratesPerTruck = var7.maxCratesPerTruck;
               }

               CONFIG.crateUnits = var7.crateUnits;
               CONFIG.bedClasses = var7.bedClasses;
            }

            if (CONFIG.version < 10 && Math.abs(CONFIG.hackDifficulty - 2.6667F) < 0.001F) {
               CONFIG.hackDifficulty = var7.hackDifficulty;
            }

            if (CONFIG.version < 14 && Math.abs(CONFIG.crateRewardFactor - 1.3) < 1.0E-4) {
               CONFIG.crateRewardFactor = 11.7;
            }

            if (CONFIG.version < 15 && (Math.abs(CONFIG.crateRewardFactor - 3.9) < 1.0E-4 || Math.abs(CONFIG.crateRewardFactor - 1.3) < 1.0E-4)) {
               CONFIG.crateRewardFactor = 11.7;
            }

            if (CONFIG.version >= 12 && CONFIG.version < 16 && CONFIG.crateRewardFactor > 0.0) {
               CONFIG.crateRewardFactor = Math.min(60.0, CONFIG.crateRewardFactor * 2.0);
            }

            if (CONFIG.version < 18) {
               CONFIG.deliverDollars = (int[])var7.deliverDollars.clone();
               if (CONFIG.jobIncomeFactor > var7.jobIncomeFactor) {
                  CONFIG.jobIncomeFactor = var7.jobIncomeFactor;
               }
            }

            if (CONFIG.version >= 17 && CONFIG.version < 19 && CONFIG.earnMoneyFactor > 0.0) {
               CONFIG.earnMoneyFactor = Math.min(3.0, Math.round(CONFIG.earnMoneyFactor * 1.3 * 10000.0) / 10000.0);
            }

            CONFIG.version = var7.version;
            saveConfig();
         }

         if (CONFIG.tierMaterials == null || CONFIG.tierMaterials.length < 3) {
            CONFIG.tierMaterials = new int[]{100, 250, 500};
         }

         if (CONFIG.deliverFactionMaterials == null || CONFIG.deliverFactionMaterials.length < 3) {
            CONFIG.deliverFactionMaterials = new int[]{1, 2, 3};
         }

         if (CONFIG.deliverDollars == null || CONFIG.deliverDollars.length < 3) {
            CONFIG.deliverDollars = new int[]{3, 6, 9};
         }

         if (CONFIG.deliverMaterials == null || CONFIG.deliverMaterials.length < 3) {
            CONFIG.deliverMaterials = new int[]{1, 2, 3};
         }

         if (CONFIG.materialDollars < 1) {
            CONFIG.materialDollars = 5;
         }

         if (!(CONFIG.jobIncomeFactor > 0.0) || CONFIG.jobIncomeFactor > 2.0) {
            CONFIG.jobIncomeFactor = 0.9;
         }

         if (!(CONFIG.crateRewardFactor > 0.0) || CONFIG.crateRewardFactor > 60.0) {
            CONFIG.crateRewardFactor = 23.4;
         }

         if (!(CONFIG.machineIncomeFactor > 0.0) || CONFIG.machineIncomeFactor > 3.0) {
            CONFIG.machineIncomeFactor = 1.2;
         }

         if (!(CONFIG.earnMoneyFactor > 0.0) || CONFIG.earnMoneyFactor > 3.0) {
            CONFIG.earnMoneyFactor = 1.0;
         }

         if (!(CONFIG.earnMaterialFactor > 0.0) || CONFIG.earnMaterialFactor > 5.0) {
            CONFIG.earnMaterialFactor = 1.5;
         }

         if (CONFIG.crateUnits == null || CONFIG.crateUnits.length < 3) {
            CONFIG.crateUnits = new int[]{1, 2, 4};
         }

         if (CONFIG.bedClasses == null || CONFIG.bedClasses.isEmpty()) {
            CONFIG.bedClasses = (new FLPVHaul.Config()).bedClasses;
         }

         if (CONFIG.cargoVehicleKeys == null) {
            CONFIG.cargoVehicleKeys = new ArrayList<>(List.of("ural", "4320", "урал"));
         }
      }

      return CONFIG;
   }

   public static synchronized void saveConfig() {
      try {
         Path var0 = dir().resolve("haul.json");
         Files.createDirectories(var0.getParent());
         Path var1 = var0.resolveSibling("haul.json.tmp");

         try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GSON.toJson(CONFIG, var2);
         }

         Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (Exception var7) {
         FLPV.LOGGER.error("Failed to save haul.json", var7);
      }
   }

   public static synchronized void reloadConfig() {
      CONFIG = null;
      config();
   }

   private static synchronized void ensurePoints() {
      if (!pointsLoaded) {
         pointsLoaded = true;

         try {
            Path var0 = dir().resolve("crate_points.json");
            if (!Files.exists(var0)) {
               return;
            }

            try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
               FLPVHaul.PointsFile var2 = (FLPVHaul.PointsFile)GSON.fromJson(var1, FLPVHaul.PointsFile.class);
               if (var2 != null) {
                  nextPointId = Math.max(1, var2.nextId);
                  if (var2.points != null) {
                     POINTS.addAll(var2.points);
                  }
               }
            }
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to read crate_points.json", var6);
         }
      }
   }

   private static synchronized void savePoints() {
      try {
         Path var0 = dir().resolve("crate_points.json");
         Files.createDirectories(var0.getParent());
         FLPVHaul.PointsFile var1 = new FLPVHaul.PointsFile();
         var1.nextId = nextPointId;
         var1.points = new ArrayList<>(POINTS);
         Path var2 = var0.resolveSibling("crate_points.json.tmp");

         try (BufferedWriter var3 = Files.newBufferedWriter(var2, StandardCharsets.UTF_8)) {
            GSON.toJson(var1, var3);
         }

         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (Exception var8) {
         FLPV.LOGGER.error("Failed to save crate_points.json", var8);
      }
   }

   public static synchronized List<FLPVHaul.Point> points() {
      ensurePoints();
      return new ArrayList<>(POINTS);
   }

   public static synchronized FLPVHaul.Point addPoint(ServerLevel var0, Vec3 var1, int var2, String var3) {
      ensurePoints();
      FLPVHaul.Point var4 = new FLPVHaul.Point();
      var4.id = nextPointId++;
      var4.dim = var0.dimension().location().toString();
      var4.x = var1.x;
      var4.y = var1.y;
      var4.z = var1.z;
      var4.tier = Math.max(0, Math.min(3, var2));
      var4.side = var3 == null ? "any" : var3;
      var4.respawnSeconds = config().lootRespawnSeconds;
      POINTS.add(var4);
      savePoints();
      return var4;
   }

   public static synchronized boolean removePoint(int var0) {
      ensurePoints();
      boolean var1 = POINTS.removeIf(var1x -> var1x.id == var0);
      if (var1) {
         savePoints();
      }

      return var1;
   }

   public static synchronized void clearPointsForTests() {
      ensurePoints();
      POINTS.clear();
      savePoints();
   }

   public static void register(FLPVCrateEntity var0) {
      synchronized (CRATES) {
         CRATES.add(var0);
      }
   }

   public static void unregister(FLPVCrateEntity var0) {
      synchronized (CRATES) {
         CRATES.remove(var0);
      }
   }

   public static List<FLPVCrateEntity> crates() {
      synchronized (CRATES) {
         return new ArrayList<>(CRATES);
      }
   }

   public static int crateCount() {
      synchronized (CRATES) {
         return CRATES.size();
      }
   }

   public static int capacityOf(int var0) {
      int[] var1 = config().tierMaterials;
      return var1[Math.max(1, Math.min(3, var0)) - 1];
   }

   public static List<Integer> planCrates(int var0) {
      FLPVHaul.Config var1 = config();
      ArrayList var2 = new ArrayList();
      int var3 = var0;

      for (int var4 = 3; var4 >= 1; var4--) {
         for (int var5 = Math.max(1, capacityOf(var4)); var3 >= var5 && var2.size() < var1.maxCratesPerTake; var3 -= var5) {
            var2.add(var4);
         }
      }

      return var2;
   }

   public static FLPVCrateEntity spawn(ServerLevel var0, Vec3 var1, int var2, int var3, FLPVTeam var4, boolean var5, boolean var6) {
      if (crateCount() >= config().maxCratesInWorld) {
         return null;
      } else {
         FLPVCrateEntity var7 = new FLPVCrateEntity((EntityType<? extends FLPVCrateEntity>)FLPVEntities.CRATE.get(), var0);
         var7.setPos(var1.x, var1.y, var1.z);
         var7.setYRot(RANDOM.nextFloat() * 360.0F);
         var7.setup(var2, var3, var4, var5, var6);
         var0.addFreshEntity(var7);
         return var7;
      }
   }

   public static List<Integer> spawnRing(ServerLevel var0, Vec3 var1, FLPVTeam var2, List<Integer> var3) {
      ArrayList var4 = new ArrayList();
      int var5 = var3.size();

      for (int var6 = 0; var6 < var5; var6++) {
         int var7 = (Integer)var3.get(var6);
         FLPVCrateEntity var8 = null;

         for (int var9 = 0; var9 < 3 && var8 == null; var9++) {
            double var10 = 2.2 + var9 * 1.2;

            for (int var12 = 0; var12 < 12 && var8 == null; var12++) {
               double var13 = Math.toRadians(var6 * 360.0 / Math.max(1, var5) + var12 * 30.0);
               Vec3 var15 = new Vec3(var1.x + Math.cos(var13) * var10, var1.y + 0.1, var1.z + Math.sin(var13) * var10);
               AABB var16 = new AABB(
                  var15.x - 0.6, var15.y, var15.z - 0.6, var15.x + 0.6, var15.y + 0.8, var15.z + 0.6
               );
               if (var0.noCollision(var16)) {
                  var8 = spawn(var0, var15, var7, capacityOf(var7), var2, false, false);
               }
            }
         }

         if (var8 != null) {
            var4.add(var7);
         }
      }

      return var4;
   }

   private static void say(ServerPlayer var0, String var1) {
      var0.sendSystemMessage(Component.literal(var1));
   }

   private static boolean carrying(ServerPlayer var0) {
      for (FLPVCrateEntity var2 : crates()) {
         if (var2.getCarrierId() == var0.getId() && !var2.isRemoved()) {
            return true;
         }
      }

      return false;
   }

   public static boolean enemyWindowOpen() {
      FLPVHaul.Config var0 = config();
      if (var0.enemyHackAnytime) {
         return true;
      } else {
         int var1 = ZonedDateTime.now(MSK).getHour();
         return var0.enemyHackFromHourMsk <= var0.enemyHackToHourMsk
            ? var1 >= var0.enemyHackFromHourMsk && var1 < var0.enemyHackToHourMsk
            : var1 >= var0.enemyHackFromHourMsk || var1 < var0.enemyHackToHourMsk;
      }
   }

   public static void onCrateUse(ServerPlayer var0, FLPVCrateEntity var1) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable() && var2 != FLPVTeam.ADM) {
            say(var0, "§c[Груз] Сначала выбери сторону.");
         } else if (var0.isAlive() && !var0.isSpectator() && !var0.isPassenger()) {
            if (var1.cargo() == null || CrateYard.mayTake(var0, var1)) {
               if (!FLPVLoaderJob.onUse(var0, var1)) {
                  int var3 = var1.getCarrierId();
                  if (var3 == var0.getId()) {
                     var0.displayClientMessage(Component.literal("§e[Груз] Чтобы поставить ящик, зажми Shift + ПКМ."), true);
                  } else if (!inReach(var0, var1)) {
                     var0.displayClientMessage(Component.literal("§e[Груз] Подойди ближе к ящику."), true);
                  } else if (var1.isHacking()) {
                     if (!var0.getUUID().equals(var1.hackerId())) {
                        say(var0, "§c[Груз] Этот ящик уже взламывают.");
                     }
                  } else if (var1.getCarrierId() >= 0) {
                     say(var0, "§c[Груз] Этот ящик уже несут.");
                  } else if (var1.isLocked()) {
                     startHack(var0, var1, var2);
                  } else {
                     int var4 = var1.getCarrierId();
                     if (var4 >= 0) {
                        say(var0, "§c[Груз] Этот ящик уже несут.");
                     } else if (var1.getVehicleId() >= 0) {
                        unloadToHands(var0, var1);
                     } else {
                        pickUp(var0, var1);
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean inReach(ServerPlayer var0, FLPVCrateEntity var1) {
      double var2 = config().pickupReach;
      Vec3 var4 = var1.position().add(0.0, var1.getBbHeight() * 0.5, 0.0);
      Vec3 var5 = var0.getEyePosition();
      if (var5.distanceToSqr(var4) > (var2 + 0.6) * (var2 + 0.6)) {
         return false;
      } else {
         BlockHitResult var6 = var0.level().clip(new ClipContext(var5, var4, Block.COLLIDER, Fluid.NONE, var0));
         return var6.getType() == Type.MISS || var6.getLocation().distanceToSqr(var4) < 0.36;
      }
   }

   public static FLPVHaul.Terr territoryAt(FLPVTeam var0, double var1, double var3) {
      FLPVTeam var5 = FLPVGrid.ownerAt(var1, var3);
      if (!var5.isPlayable()) {
         return FLPVHaul.Terr.NEUTRAL;
      } else {
         return var5 != var0 && var0 != FLPVTeam.ADM ? FLPVHaul.Terr.ENEMY : FLPVHaul.Terr.OWN;
      }
   }

   public static FLPVHackGame.Params hackParamsFor(FLPVHaul.Config var0, FLPVHaul.Terr var1) {
      return hackParamsFor(var0, var1, 1.0);
   }

   public static FLPVHackGame.Params hackParamsFor(FLPVHaul.Config var0, FLPVHaul.Terr var1, double var2) {
      FLPVHackGame.Params var4 = var1 == FLPVHaul.Terr.OWN ? hackParams(var0, true, false) : hackParams(var0, false, true);
      double var5 = Math.max(1.0, (double)var0.hackDifficulty) * (var1 == FLPVHaul.Terr.ENEMY ? Math.max(1.0, (double)var0.hackEnemyTerritoryFactor) : 1.0);
      if (var2 > 1.0) {
         var5 = Math.max(1.0, var5 / var2);
      }

      double var7 = Math.sqrt(var5);
      int var9 = var1 == FLPVHaul.Terr.OWN ? var0.hackRoundsOwner : (var1 == FLPVHaul.Terr.NEUTRAL ? var0.hackRoundsNeutral : var0.hackRoundsEnemy);
      if (var1 == FLPVHaul.Terr.ENEMY && var2 > 1.0) {
         var9 = Math.min(var9, var0.hackRoundsEnemyEasier);
      }

      int var10 = Math.max(1, Math.min(60, var9));
      int var11 = var5 >= 6.0 ? Math.max(1, var4.lives() - 1) : var4.lives();
      float var12 = (float)Math.min(560.0, var4.speedDegPerSec() * Math.pow(var5, 0.25));
      float var13 = (float)Math.max(10.0, var4.startWidthDeg() / var7);
      float var14 = (float)Math.max(4.0, var4.minWidthDeg() / var7);
      return new FLPVHackGame.Params(var10, var11, var12, var13, Math.min(var4.shrinkDeg(), Math.max(0.5F, var13 - var14)), var14, var4.speedGrowth());
   }

   public static FLPVHackGame.Params hackParams(FLPVHaul.Config var0, boolean var1, boolean var2) {
      if (var1) {
         return new FLPVHackGame.Params(
            var0.hackRoundsOwner,
            var0.hackLivesOwner,
            var0.hackSpeedOwner,
            var0.hackStartWidthOwner,
            var0.hackShrinkOwner,
            var0.hackMinWidth,
            var0.hackSpeedGrowth
         );
      } else {
         return var2
            ? new FLPVHackGame.Params(
               var0.hackRoundsNeutral,
               var0.hackLivesNeutral,
               var0.hackSpeedNeutral,
               var0.hackStartWidthNeutral,
               var0.hackShrinkNeutral,
               var0.hackMinWidth,
               var0.hackSpeedGrowth
            )
            : new FLPVHackGame.Params(
               var0.hackRoundsEnemy,
               var0.hackLivesEnemy,
               var0.hackSpeedEnemy,
               var0.hackStartWidthEnemy,
               var0.hackShrinkEnemy,
               var0.hackMinWidth,
               var0.hackSpeedGrowth
            );
      }
   }

   private static void startHack(ServerPlayer var0, FLPVCrateEntity var1, FLPVTeam var2) {
      FLPVHaul.Config var3 = config();
      FLPVTeam var4 = var1.getSide();
      boolean var5 = var4 == FLPVTeam.NONE;
      boolean var6 = !var5 && (var2 == var4 || var2 == FLPVTeam.ADM);
      boolean var7 = !var5 && !var6;
      if (var7 && !enemyWindowOpen()) {
         say(var0, "§c[Груз] Чужие ящики можно вскрывать только с " + var3.enemyHackFromHourMsk + ":00 до " + var3.enemyHackToHourMsk + ":00 МСК.");
      } else if (carrying(var0)) {
         say(var0, "§c[Груз] Руки заняты: сначала поставь ящик.");
      } else {
         long var8 = System.currentTimeMillis();
         Long var10 = HACK_COOLDOWN.get(var0.getUUID());
         if (var10 != null && var8 < var10) {
            var0.displayClientMessage(Component.literal("§e[Взлом] Подожди " + Math.max(1L, (var10 - var8 + 999L) / 1000L) + " с."), true);
         } else {
            Long var11 = CRATE_COOLDOWN.get(var1.getId());
            if (var11 != null && var8 < var11) {
               var0.displayClientMessage(Component.literal("§e[Взлом] Ящик на перезарядке: " + Math.max(1L, (var11 - var8 + 999L) / 1000L) + " с."), true);
            } else {
               abortHack(var0.getUUID());
               FLPVHackGame.Params var12 = hackParamsFor(var3, territoryAt(var2, var1.getX(), var1.getZ()), FLPVUnitPerks.hackEasier(var0));
               long var13 = RANDOM.nextLong();
               int var15 = nextHackId++;
               HACKS.put(var0.getUUID(), new FLPVHaul.HackSession(var15, var0.getUUID(), var1.getId(), var13, var12, var7, var8));
               var1.startHack(var0, var7);
               FLPVNetwork.CHANNEL
                  .send(
                     PacketDistributor.PLAYER.with(() -> var0),
                     FLPVHackStartS2CPacket.start(
                        var15,
                        var1.getId(),
                        var12.rounds(),
                        var12.lives(),
                        var12.speedDegPerSec(),
                        var12.startWidthDeg(),
                        var12.shrinkDeg(),
                        var12.minWidthDeg(),
                        var12.speedGrowth(),
                        var7,
                        FLPVHackGame.zoneCenter(var13, 0),
                        FLPVHackGame.startAngle(var13, 0),
                        FLPVHackGame.direction(var13, 0)
                     )
                  );
               if (var7 && var0.server != null) {
                  FLPVIndustry.notifyTeam(
                     var0.server,
                     var4,
                     "§6[Груз] §cВраг вскрывает ваш ящик! §7Координаты: " + (int)var1.getX() + " " + (int)var1.getY() + " " + (int)var1.getZ()
                  );
                  FLPVActionLog.log(var0.getGameProfile().getName(), "Ящик", "начал вражеский взлом", (int)var1.getX() + " " + (int)var1.getZ());
               }
            }
         }
      }
   }

   public static void abortHack(UUID var0) {
      if (var0 != null) {
         FLPVHaul.HackSession var1 = HACKS.remove(var0);
         if (var1 != null) {
            for (FLPVCrateEntity var3 : crates()) {
               if (var3.getId() == var1.crateId && var0.equals(var3.hackerId())) {
                  var3.cancelHack();
               }
            }
         }
      }
   }

   public static boolean hackActive(UUID var0) {
      return HACKS.containsKey(var0);
   }

   public static long hackSeed(UUID var0) {
      FLPVHaul.HackSession var1 = HACKS.get(var0);
      return var1 == null ? 0L : var1.seed;
   }

   public static FLPVHackGame.Params hackParamsOf(UUID var0) {
      FLPVHaul.HackSession var1 = HACKS.get(var0);
      return var1 == null ? null : var1.params;
   }

   public static int hackSessionId(UUID var0) {
      FLPVHaul.HackSession var1 = HACKS.get(var0);
      return var1 == null ? -1 : var1.id;
   }

   public static void backdateHack(UUID var0, long var1) {
      FLPVHaul.HackSession var3 = HACKS.get(var0);
      if (var3 != null) {
         var3.clock.backdate(var1);
      }
   }

   public static long hackStartMs(UUID var0) {
      FLPVHaul.HackSession var1 = HACKS.get(var0);
      return var1 == null ? -1L : var1.clock.startMs();
   }

   public static void clearHackCooldowns() {
      HACK_COOLDOWN.clear();
      CRATE_COOLDOWN.clear();

      for (FLPVCrateEntity var1 : crates()) {
         var1.setCooldownSeconds(0);
      }
   }

   public static void clearPickupLocks() {
      PICKUP_LOCK.clear();
   }

   public static void handleHackInput(ServerPlayer var0, int var1, int var2, int var3) {
      handleHackInput(var0, var1, var2, var3, System.currentTimeMillis());
   }

   public static void handleHackInput(ServerPlayer var0, int var1, int var2, int var3, long var4) {
      FLPVHaul.HackSession var6 = HACKS.get(var0.getUUID());
      if (var6 != null && var6.id == var1) {
         Entity var7 = var0.serverLevel().getEntity(var6.crateId);
         if (var7 instanceof FLPVCrateEntity var8 && !var8.isRemoved() && var8.isLocked()) {
            long var11 = Math.max(0, config().hackCooldownSeconds) * 1000L;
            switch (var2) {
               case 0:
                  if (!var6.clock.begin(var4)) {
                     voidHack(var0, var6, var8, var4);
                  }
                  break;
               case 1:
                  if (var6.clock.press(var4, var3, 120, FLPVPressClock.toleranceFor(var0)) != FLPVPressClock.Verdict.OK) {
                     voidHack(var0, var6, var8, var4);
                     return;
                  }

                  if (FLPVHackGame.inZone(var6.seed, var6.params, var6.round, var6.roundStartMs, var3)) {
                     var6.hits++;
                     var6.round++;
                     var6.roundStartMs = var3;
                     if (var6.round >= var6.params.rounds()) {
                        hackWon(var0, var6, var8);
                        return;
                     }
                  } else {
                     var6.misses++;
                     var6.lives--;
                     if (var6.lives <= 0) {
                        endHack(var0, var6, var8);
                        sendHackState(var0, var6, 2);
                        HACK_COOLDOWN.put(var0.getUUID(), var4 + var11);
                        CRATE_COOLDOWN.put(var8.getId(), var4 + Math.max(0, config().crateHackCooldownSeconds) * 1000L);
                        var8.setCooldownSeconds(config().crateHackCooldownSeconds);
                        say(var0, "§c[Взлом] Взлом сорван: промахов " + var6.misses + ". Попробуй ещё раз через " + var11 / 1000L + " с.");
                        FLPVActionLog.log(var0.getGameProfile().getName(), "Ящик", "взлом сорван", var6.hits + " попаданий, " + var6.misses + " промахов");
                        return;
                     }
                  }

                  sendHackState(var0, var6, 0);
                  break;
               case 2:
                  endHack(var0, var6, var8);
                  HACK_COOLDOWN.put(var0.getUUID(), var4 + Math.min(var11, 2000L));
            }
         } else {
            HACKS.remove(var0.getUUID());
            if (var7 instanceof FLPVCrateEntity var9 && var0.getUUID().equals(var9.hackerId())) {
               var9.cancelHack();
            }
         }
      }
   }

   private static void endHack(ServerPlayer var0, FLPVHaul.HackSession var1, FLPVCrateEntity var2) {
      HACKS.remove(var0.getUUID());
      if (var0.getUUID().equals(var2.hackerId())) {
         var2.cancelHack();
      }
   }

   private static void voidHack(ServerPlayer var0, FLPVHaul.HackSession var1, FLPVCrateEntity var2, long var3) {
      endHack(var0, var1, var2);
      sendHackState(var0, var1, 3);
      HACK_COOLDOWN.put(var0.getUUID(), var3 + Math.max(0, config().hackCooldownSeconds) * 1000L);
      say(var0, "§c[Взлом] Партия не засчитана.");
   }

   private static void sendHackState(ServerPlayer var0, FLPVHaul.HackSession var1, int var2) {
      int var3 = Math.min(var1.round, var1.params.rounds() - 1);
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            FLPVHackStartS2CPacket.state(
               var1.id,
               var2,
               var1.clock.presses(),
               var1.round,
               Math.max(0, var1.lives),
               var1.roundStartMs,
               FLPVHackGame.zoneCenter(var1.seed, var3),
               FLPVHackGame.startAngle(var1.seed, var3),
               FLPVHackGame.direction(var1.seed, var3)
            )
         );
   }

   private static void hackWon(ServerPlayer var0, FLPVHaul.HackSession var1, FLPVCrateEntity var2) {
      endHack(var0, var1, var2);
      if (var0.distanceToSqr(var2) > 100.0) {
         sendHackState(var0, var1, 3);
         say(var0, "§c[Взлом] Вы отошли слишком далеко от ящика.");
      } else {
         sendHackState(var0, var1, 1);
         var2.unlock();
         var0.serverLevel().playSound(null, var2.getX(), var2.getY(), var2.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 1.2F);
         onHacked(var0.serverLevel(), var2, var0, var1.enemy);
         if (!carrying(var0)) {
            if (var2.getVehicleId() >= 0) {
               unloadToHands(var0, var2);
            } else {
               pickUp(var0, var2);
            }
         }
      }
   }

   public static void onHacked(ServerLevel var0, FLPVCrateEntity var1, ServerPlayer var2, boolean var3) {
      say(var2, "§a[Взлом] Ящик вскрыт (tier " + var1.getTier() + "). Теперь он у тебя в руках.");
      FLPVActionLog.log(var2.getGameProfile().getName(), "Ящик", var3 ? "вскрыл чужой ящик" : "вскрыл ящик", "tier " + var1.getTier());
      FLPVTeam var4 = FLPVTeams.teamOf(var2);
      FLPVHaul.Terr var5 = territoryAt(var4, var1.getX(), var1.getZ());
      MinecraftServer var6 = var2.server;
      switch (var5) {
         case NEUTRAL:
            long var9 = Math.max(1, config().hackMarkNeutralSeconds) * 1000L;
            FLPVMarkers.announce(var6, MapMarkerType.CRATE_HACK, var1.getX(), var1.getZ(), "ВЗЛОМ ЯЩИКА", FLPVTeam.RED, var9);
            FLPVMarkers.announce(var6, MapMarkerType.CRATE_HACK, var1.getX(), var1.getZ(), "ВЗЛОМ ЯЩИКА", FLPVTeam.BLUE, var9);
            break;
         case ENEMY:
            FLPVTeam var7 = FLPVGrid.ownerAt(var1.getX(), var1.getZ());
            if (var7.isPlayable()) {
               FLPVMarkers.announce(
                  var6, MapMarkerType.CRATE_HACK, var1.getX(), var1.getZ(), "ВЗЛОМ ЯЩИКА", var7, Math.max(1, config().hackMarkEnemySeconds) * 1000L
               );
               FLPVIndustry.notifyTeam(var6, var7, "§6[Груз] §cНа вашей территории взломан ящик! Его местоположение на карте.");
            }
      }
   }

   public static void clearRevealsForTests() {
      CRATE_COOLDOWN.clear();
   }

   private static void tickCrateCooldowns(long var0) {
      if (!CRATE_COOLDOWN.isEmpty()) {
         for (FLPVCrateEntity var3 : crates()) {
            Long var4 = CRATE_COOLDOWN.get(var3.getId());
            if (var4 != null) {
               long var5 = var4 - var0;
               if (var5 <= 0L) {
                  CRATE_COOLDOWN.remove(var3.getId());
                  var3.setCooldownSeconds(0);
               } else {
                  var3.setCooldownSeconds((int)((var5 + 999L) / 1000L));
               }
            }
         }
      }
   }

   private static void pickUp(ServerPlayer var0, FLPVCrateEntity var1) {
      if (carrying(var0)) {
         say(var0, "§c[Груз] Руки заняты: можно нести только один ящик.");
      } else if (!var0.isPassenger()) {
         if (var1.getCarrierId() < 0 && var1.getVehicleId() < 0) {
            Long var2 = PICKUP_LOCK.get(var0.getUUID());
            if (var2 != null && System.currentTimeMillis() < var2) {
               var0.displayClientMessage(Component.literal("§e[Груз] Подожди секунду: ящик только что поставили."), true);
            } else {
               var1.setCarrierId(var0.getId());
               var1.pointId = -1;
               var1.lastHandler = var0.getGameProfile().getName();
               if (var1.cargo() == null) {
                  var0.displayClientMessage(
                     Component.literal(
                        "§e[Груз] Ты несёшь ящик (tier "
                           + var1.getTier()
                           + "). Зажми ПКМ у кузова Урала — погрузить, поставь его в зоне сдачи (Shift + ПКМ) — сдать."
                     ),
                     true
                  );
                  if (!FLPVLoaderJob.isWork(var1)) {
                     try {
                        FLPVCrateZone.markFor(var0);
                     } catch (Throwable var4) {
                     }
                  }
               }
            }
         }
      }
   }

   private static void put(ServerPlayer var0, FLPVCrateEntity var1) {
      if (!FLPVLoaderJob.onPut(var0, var1)) {
         if (var1.cargo() != null || !deliverInZone(var0, var1)) {
            freeSpot(var0, var1);
            var1.setCarrierId(-1);
            var1.setDeltaMovement(Vec3.ZERO);
            PICKUP_LOCK.put(var0.getUUID(), System.currentTimeMillis() + Math.max(0, config().pickupCooldownSeconds) * 1000L);
            var0.displayClientMessage(Component.literal("§e[Груз] Ящик поставлен."), true);
         }
      }
   }

   public static void setLoading(ServerPlayer var0, int var1) {
      if (var1 == 0) {
         cancelLoading(var0.getUUID());
      } else {
         FLPVHaul.Loading var2 = LOADINGS.get(var0.getUUID());
         if (var2 != null) {
            if (var2.mode == var1) {
               return;
            }

            cancelLoading(var0.getUUID());
         }

         FLPVCrateEntity var3 = carriedBy(var0);
         if (var3 != null && var0.isAlive() && !var0.isSpectator()) {
            if (var1 == 2) {
               LOADINGS.put(var0.getUUID(), new FLPVHaul.Loading(var0.getUUID(), var3.getId(), -1, 2, System.currentTimeMillis()));
               var3.setLoadPct(101);
            } else if (FLPVLoaderJob.isWork(var3)) {
               var0.displayClientMessage(Component.literal("§e[Грузчик] Рабочий ящик носят только на руках: неси его к точке сдачи."), true);
            } else if (var3.cargo() != null) {
               var0.displayClientMessage(Component.literal("§e[Склад] Этот ящик несут на склад завода: в кузов его грузит дальнобойщик со склада."), true);
            } else {
               ServerLevel var4 = var0.serverLevel();
               FLPVHaulVehicles.Truck var5 = FLPVHaulVehicles.nearest(var4, var0.position(), config().truckReach);
               if (var5 == null) {
                  var0.displayClientMessage(Component.literal("§e[Груз] Рядом нет грузовика. Подойди к кузову грузовика (Урал, КамАЗ или M939)."), true);
               } else {
                  FLPVTeam var6 = FLPVTeams.teamOf(var0);
                  FLPVTeam var7 = FLPVHaulVehicles.team(var5);
                  if (var7.isPlayable() && var6.isPlayable() && var7 != var6) {
                     var0.displayClientMessage(Component.literal("§c[Груз] Это техника другой стороны: грузить в неё нельзя."), true);
                  } else if (!FLPVHaulVehicles.hasBody(var5)) {
                     var0.displayClientMessage(Component.literal("§c[Груз] Грузить можно только в машину с кузовом."), true);
                  } else if (FLPVHaulVehicles.speed(var5) > config().maxTruckSpeed) {
                     var0.displayClientMessage(Component.literal("§c[Груз] Машина едет: остановите её, чтобы грузить."), true);
                  } else {
                     ArrayList var8 = new ArrayList();

                     for (FLPVCrateEntity var10 : loadedOn(var4, var5.entityId())) {
                        var8.add(var10.getTier());
                     }

                     var8.add(var3.getTier());
                     if (!fits(var8, FLPVHaulVehicles.bed(var5))) {
                        var0.displayClientMessage(Component.literal("§c[Груз] В кузове нет места."), true);
                     } else {
                        LOADINGS.put(var0.getUUID(), new FLPVHaul.Loading(var0.getUUID(), var3.getId(), var5.entityId(), 1, System.currentTimeMillis()));
                        var3.setLoadPct(1);
                     }
                  }
               }
            }
         }
      }
   }

   public static void cancelLoading(UUID var0) {
      FLPVHaul.Loading var1 = LOADINGS.remove(var0);
      if (var1 != null) {
         for (FLPVCrateEntity var3 : crates()) {
            if (var3.getId() == var1.crateId) {
               var3.setLoadPct(0);
            }
         }
      }
   }

   public static boolean loadingActive(UUID var0) {
      return LOADINGS.containsKey(var0);
   }

   public static void backdateLoading(UUID var0, long var1) {
      FLPVHaul.Loading var3 = LOADINGS.get(var0);
      if (var3 != null) {
         var3.startMs -= var1;
      }
   }

   public static void tickLoadings(MinecraftServer var0, long var1) {
      if (!LOADINGS.isEmpty()) {
         long var3 = Math.max(200L, (long)(config().loadSeconds * 1000.0F));
         long var5 = Math.max(200L, (long)(config().dropSeconds * 1000.0F));

         for (FLPVHaul.Loading var8 : new ArrayList<>(LOADINGS.values())) {
            ServerPlayer var9 = var0.getPlayerList().getPlayer(var8.player);
            FLPVCrateEntity var10 = var9 == null ? null : carriedBy(var9);
            if (var9 != null && var9.isAlive() && var10 != null && var10.getId() == var8.crateId) {
               ServerLevel var11 = var9.serverLevel();
               long var12 = var8.mode == 2 ? var5 : var3;
               FLPVHaulVehicles.Truck var14 = null;
               if (var8.mode == 1) {
                  var14 = FLPVHaulVehicles.find(var11, var8.truckId);
                  if (var14 == null || !FLPVHaulVehicles.hasBody(var14) || FLPVHaulVehicles.speed(var14) > config().maxTruckSpeed) {
                     cancelLoading(var8.player);
                     continue;
                  }

                  FLPVHaul.Config var15 = config();
                  double[] var16 = FLPVHaulVehicles.bed(var14);
                  Vec3 var17 = FLPVHaulVehicles.bedPoint(var14, 0.0, var16[0], (var16[1] + var16[2]) / 2.0);
                  if (var17.distanceToSqr(var9.position()) > (var15.truckReach + 2.0) * (var15.truckReach + 2.0)) {
                     cancelLoading(var8.player);
                     continue;
                  }
               }

               long var18 = var1 - var8.startMs;
               int var19 = (int)Math.max(1L, Math.min(99L, var18 * 100L / var12));
               var10.setLoadPct(var8.mode == 2 ? 100 + var19 : var19);
               if (var18 >= var12) {
                  LOADINGS.remove(var8.player);
                  var10.setLoadPct(0);
                  if (var8.mode == 2) {
                     put(var9, var10);
                  } else if (load(var11, var10, var14)) {
                     var10.lastHandler = var9.getGameProfile().getName();
                     var9.displayClientMessage(Component.literal("§a[Груз] Погружено в кузов."), true);
                     var11.playSound(null, var10.getX(), var10.getY(), var10.getZ(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
                  } else {
                     var9.displayClientMessage(Component.literal("§c[Груз] В кузове нет места."), true);
                  }
               }
            } else {
               cancelLoading(var8.player);
            }
         }
      }
   }

   private static List<FLPVCrateEntity> loadedOn(ServerLevel var0, int var1) {
      ArrayList<FLPVCrateEntity> var2 = new ArrayList<>();

      for (FLPVCrateEntity var4 : crates()) {
         if (var4.getVehicleId() == var1 && var4.level() == var0 && !var4.isRemoved()) {
            var2.add(var4);
         }
      }

      var2.sort(Comparator.comparingLong(var0x -> var0x.loadSeq));
      return var2;
   }

   public static boolean load(ServerLevel var0, FLPVCrateEntity var1, FLPVHaulVehicles.Truck var2) {
      if (!FLPVHaulVehicles.hasBody(var2)) {
         return false;
      } else {
         List<FLPVCrateEntity> var3 = loadedOn(var0, var2.entityId());
         ArrayList<Integer> var4 = new ArrayList<>();

         for (FLPVCrateEntity var6 : var3) {
            var4.add(var6.getTier());
         }

         var4.add(var1.getTier());
         if (!fits(var4, FLPVHaulVehicles.bed(var2))) {
            return false;
         } else {
            var1.setCarrierId(-1);
            var1.setVehicleId(var2.entityId());
            var1.loadSeq = ++loadSeq;
            var1.setDeltaMovement(Vec3.ZERO);
            positionLoaded(var0, var2, loadedOn(var0, var2.entityId()));
            return true;
         }
      }
   }

   private static void unloadToHands(ServerPlayer var0, FLPVCrateEntity var1) {
      if (carrying(var0)) {
         say(var0, "§c[Груз] Руки заняты.");
      } else if (var1.getCarrierId() < 0) {
         Long var2 = PICKUP_LOCK.get(var0.getUUID());
         if (var2 != null && System.currentTimeMillis() < var2) {
            var0.displayClientMessage(Component.literal("§e[Груз] Подожди секунду: ящик только что поставили."), true);
         } else {
            var1.setVehicleId(-1);
            var1.setCarrierId(var0.getId());
            var1.lastHandler = var0.getGameProfile().getName();
            var0.displayClientMessage(Component.literal("§e[Груз] Ящик снят с кузова."), true);
         }
      }
   }

   private static void freeSpot(ServerPlayer var0, FLPVCrateEntity var1) {
      Level var2 = var1.level();
      Vec3 var3 = var1.position();

      for (double var4 = 0.0; var4 <= 0.8; var4 += 0.2) {
         Vec3 var6 = var3.add(var0.position().subtract(var3).multiply(var4, 0.0, var4));

         for (double var7 = 0.0; var7 <= 1.7; var7 += 0.125) {
            var1.setPos(var6.x, var6.y + var7, var6.z);
            if (var2.noCollision(var1, var1.getBoundingBox())) {
               return;
            }
         }
      }

      var1.setPos(var3.x, var3.y, var3.z);
   }

   public static void release(FLPVCrateEntity var0) {
      var0.setCarrierId(-1);
      var0.setVehicleId(-1);
      var0.setDeltaMovement(Vec3.ZERO);
   }

   public static void checkLoaded(ServerLevel var0, FLPVCrateEntity var1) {
      FLPVHaulVehicles.State var2 = FLPVHaulVehicles.state(var0, var1.getVehicleId());
      if (var2 == FLPVHaulVehicles.State.GONE) {
         release(var1);
      } else if (var2 == FLPVHaulVehicles.State.NO_BODY) {
         release(var1);
      } else if (var2 == FLPVHaulVehicles.State.WRECKED) {
         destroy(var1, "разбитая машина");
      }
   }

   public static void destroy(FLPVCrateEntity var0, String var1) {
      if (!var0.isRemoved()) {
         if (var0.level() instanceof ServerLevel var2) {
            var2.sendParticles(ParticleTypes.EXPLOSION, var0.getX(), var0.getY() + 0.4, var0.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
            var2.sendParticles(ParticleTypes.LARGE_SMOKE, var0.getX(), var0.getY() + 0.4, var0.getZ(), 12, 0.3, 0.2, 0.3, 0.02);
            var2.playSound(null, var0.getX(), var0.getY(), var0.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 1.0F, 1.4F);
            MinecraftServer var4 = var2.getServer();
            if (var0.cargo() != null) {
               CrateYard.lost(var0, var1);
            } else if (var0.getSupplyId() > 0) {
               FLPVSupplier.onCrateDestroyed(var0, var1);
            } else if (var0.getSide().isPlayable() && var4 != null) {
               FLPVIndustry.notifyTeam(var4, var0.getSide(), "§6[Груз] §cВаш ящик (" + var0.getMaterials() + " троф.) уничтожен: " + var1 + ".");
            }

            FLPVActionLog.log(var1, "Ящик", "уничтожен", var0.getMaterials() + " троф., " + (int)var0.getX() + " " + (int)var0.getZ());
         }

         var0.discard();
      }
   }

   public static FLPVHaul.BedClass bedClass(double var0) {
      FLPVHaul.BedClass var2 = null;

      for (FLPVHaul.BedClass var4 : config().bedClasses) {
         if (var4 != null && var0 + 1.0E-6 >= var4.minLength && (var2 == null || var4.minLength > var2.minLength)) {
            var2 = var4;
         }
      }

      return var2;
   }

   private static double bedLength(double[] var0) {
      FLPVHaul.Config var1 = config();
      return var0 == null ? var1.bedFront - var1.bedBack : var0[1] - var0[2];
   }

   public static int crateUnits(int var0) {
      int[] var1 = config().crateUnits;
      return Math.max(1, var1[Math.max(0, Math.min(2, var0 - 1))]);
   }

   public static int bedMaxCrates(double[] var0) {
      FLPVHaul.BedClass var1 = bedClass(bedLength(var0));
      return var1 == null ? 0 : Math.min(config().maxCratesPerTruck, var1.maxCrates);
   }

   public static int bedUnits(double[] var0) {
      FLPVHaul.BedClass var1 = bedClass(bedLength(var0));
      return var1 == null ? 0 : var1.units;
   }

   private static boolean canLieOn(int var0, int var1) {
      return var0 == 1 || var0 == 2 && var1 == 2;
   }

   public static List<double[]> layout(List<Integer> var0) {
      return layout(var0, null);
   }

   public static List<double[]> layout(List<Integer> var0, double[] var1) {
      FLPVHaul.Config var2 = config();
      double var3 = var1 == null ? var2.bedY : var1[0];
      double var5 = var1 == null ? var2.bedFront : var1[1];
      double var7 = var1 == null ? var2.bedBack : var1[2];
      FLPVHaul.BedClass var9 = bedClass(var5 - var7);
      double var10 = var9 == null ? 1.4 : var9.width;
      int var12 = var0.size();
      int[] var13 = new int[var12];
      boolean[] var14 = new boolean[var12];
      ArrayList<Integer> var15 = new ArrayList<>();

      for (int var16 = 0; var16 < var12; var16++) {
         int var17 = (Integer)var0.get(var16);
         int var18 = -1;

         for (int var19 = 0; var19 < 2 && var18 < 0; var19++) {
            for (int var21 : var15) {
               int var22 = (Integer)var0.get(var21);
               if (var14[var21] && canLieOn(var17, var22) && (var19 != 0 || var17 != 1 || var22 >= 2)) {
                  var18 = var21;
                  break;
               }
            }
         }

         if (var18 >= 0) {
            var14[var18] = false;
            var13[var16] = var18;
         } else {
            var13[var16] = -1;
            var14[var16] = true;
            var15.add(var16);
         }
      }

      ArrayList<List<Integer>> var38 = new ArrayList<>();
      ArrayList<Integer> var39 = null;
      double var40 = 0.0;

      for (int var43 : var15) {
         double var45 = crateWidth((Integer)var0.get(var43));
         if (var39 != null && var39.size() == 1 && var40 + var45 <= var10 + 0.5) {
            var39.add(var43);
            var40 += var45;
            var39 = null;
         } else {
            var39 = new ArrayList<>(List.of(var43));
            var40 = var45;
            var38.add(var39);
         }
      }

      int var42 = var38.size();
      double[] var44 = new double[var42];
      double[] var46 = new double[var42];
      double var23 = var5;

      for (int var25 = 0; var25 < var42; var25++) {
         for (int var27 : var38.get(var25)) {
            var44[var25] = Math.max(var44[var25], FLPVCrateEntity.bedDepth((Integer)var0.get(var27)));
         }

         var46[var25] = var23 - var44[var25] / 2.0;
         var23 -= var44[var25] + 0.05;
      }

      double[] var47 = new double[var42];
      if (var42 > 0) {
         double var48 = var46[0];
         double var28 = var7 + var44[var42 - 1] / 2.0;

         for (int var30 = 0; var30 < var42; var30++) {
            if (var46[var42 - 1] >= var28) {
               var47[var30] = var46[var30];
            } else if (var42 != 1 && !(var28 >= var48)) {
               var47[var30] = var48 + (var46[var30] - var48) * (var28 - var48) / (var46[var42 - 1] - var48);
            } else {
               var47[var30] = (var5 + var7) / 2.0;
            }
         }
      }

      double[] var49 = new double[var12];
      double[] var50 = new double[var12];

      for (int var51 = 0; var51 < var42; var51++) {
         List var29 = (List)var38.get(var51);

         for (int var54 = 0; var54 < var29.size(); var54++) {
            int var31 = (Integer)var29.get(var54);
            double var32 = crateWidth((Integer)var0.get(var31));
            double var34 = 0.0;
            if (var29.size() == 2) {
               double var36 = Math.max(0.0, var10 / 2.0 - var32 / 2.0);
               var34 = var54 == 0 ? var36 : -var36;
            }

            var49[var31] = var34;
            var50[var31] = var47[var51];
         }
      }

      ArrayList var52 = new ArrayList();

      for (int var53 = 0; var53 < var12; var53++) {
         if (var13[var53] < 0) {
            var52.add(new double[]{var49[var53], var3, var50[var53], 0.0, 1.0});
         } else {
            int var55 = var13[var53];
            var52.add(new double[]{var49[var55], var3 + FLPVCrateEntity.bedHeight((Integer)var0.get(var55)), var50[var55], 1.0, 1.0});
         }
      }

      return var52;
   }

   private static double crateWidth(int var0) {
      return switch (var0) {
         case 2 -> 1.75;
         case 3 -> 1.44;
         default -> 1.12;
      };
   }

   public static boolean fits(List<Integer> var0) {
      return fits(var0, null);
   }

   public static boolean fits(List<Integer> var0, double[] var1) {
      if (var0.size() > bedMaxCrates(var1)) {
         return false;
      } else {
         int var2 = 0;

         for (int var4 : var0) {
            var2 += crateUnits(var4);
         }

         return var2 <= bedUnits(var1);
      }
   }

   private static void positionLoaded(ServerLevel var0, FLPVHaulVehicles.Truck var1, List<FLPVCrateEntity> var2) {
      ArrayList var3 = new ArrayList();

      for (FLPVCrateEntity var5 : var2) {
         var3.add(var5.getTier());
      }

      List var10 = layout(var3, FLPVHaulVehicles.bed(var1));
      float var11 = FLPVHaulVehicles.yawOf(var1);

      for (int var6 = 0; var6 < var2.size(); var6++) {
         double[] var7 = (double[])var10.get(var6);
         Vec3 var8 = FLPVHaulVehicles.bedPoint(var1, var7[0], var7[1], var7[2]);
         FLPVCrateEntity var9 = (FLPVCrateEntity)var2.get(var6);
         var9.setPos(var8.x, var8.y, var8.z);
         var9.setYRot(var11);
         var9.setDeltaMovement(Vec3.ZERO);
         var9.setBedSlot(var1.ivf() ? -var7[0] : var7[0], var7[1], var7[2]);
      }
   }

   public static boolean tryDeliver(ServerPlayer var0, FLPVDummyEntity var1) {
      ServerLevel var2 = var0.serverLevel();
      double var3 = config().deliverRadius;
      ArrayList<FLPVCrateEntity> var5 = new ArrayList<>();

      for (FLPVCrateEntity var7 : crates()) {
         if (var7.level() == var2 && !var7.isRemoved() && !FLPVLoaderJob.isWork(var7) && var7.cargo() == null) {
            if (var7.getCarrierId() == var0.getId()) {
               var5.add(var7);
            } else if (var7.getVehicleId() >= 0 && var7.distanceToSqr(var1) <= var3 * var3) {
               FLPVHaulVehicles.Truck var8 = FLPVHaulVehicles.find(var2, var7.getVehicleId());
               FLPVTeam var9 = var8 == null ? FLPVTeam.NONE : FLPVHaulVehicles.team(var8);
               FLPVTeam var10 = FLPVTeams.teamOf(var0);
               if (!var9.isPlayable() || !var10.isPlayable() || var9 == var10) {
                  var5.add(var7);
               }
            }
         }
      }

      if (var5.isEmpty()) {
         return false;
      } else {
         FLPVTeam var11 = FLPVTeams.teamOf(var0);
         FLPVTeam var12 = FLPVTeam.byId(var1.getFactionId());
         if (!var11.isPlayable()) {
            say(var0, "§c[Завод] Груз принимают только у игроков фракций.");
            return true;
         } else if (var12.isPlayable() && var12 != var11) {
            say(var0, "§c[Завод] Это завод другой стороны: груз не принят.");
            return true;
         } else if (FLPVZones.hasCrateZone()) {
            say(var0, "§e[Завод] Ящики и поставки сдаются в зоне сдачи (зелёный цилиндр): принеси груз туда и поставь его (Shift + ПКМ).");
            return true;
         } else {
            ArrayList<FLPVCrateEntity> var13 = new ArrayList<>();

            for (FLPVCrateEntity var16 : var5) {
               if (var16.getSupplyId() > 0) {
                  var13.add(var16);
               }
            }

            if (!var13.isEmpty()) {
               var5.removeAll(var13);

               for (FLPVCrateEntity var17 : var13) {
                  FLPVSupplier.deliver(var0, var1, var17);
               }

               if (var5.isEmpty()) {
                  return true;
               }
            }

            payDelivery(var0, var5, var1.getX(), var1.getY(), var1.getZ());
            return true;
         }
      }
   }

   private static boolean deliverInZone(ServerPlayer var0, FLPVCrateEntity var1) {
      if (!FLPVCrateZone.inZone(var1)) {
         return false;
      } else if (FLPVCrateZone.zoneFor(var0, var1) == null) {
         say(var0, "§c[Завод] Это зона сдачи ЧВК: чужим груз здесь не принимают.");
         return false;
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            say(var0, "§c[Завод] Груз принимают только у игроков фракций.");
            return false;
         } else if (var1.getSupplyId() > 0) {
            return FLPVSupplier.deliverAt(var0, var1.position(), var1);
         } else {
            payDelivery(var0, new ArrayList<>(List.of(var1)), var1.getX(), var1.getY(), var1.getZ());
            return true;
         }
      }
   }

   private static void payDelivery(ServerPlayer var0, List<FLPVCrateEntity> var1, double var2, double var4, double var6) {
      ServerLevel var8 = var0.serverLevel();
      FLPVHaul.Config var9 = config();
      FLPVTeam var10 = FLPVTeams.teamOf(var0);
      double var11 = FLPVCrateEarnings.crateMultiplier(var0);
      long var13 = 0L;
      long var15 = 0L;
      long var17 = 0L;

      for (FLPVCrateEntity var20 : var1) {
         int var21 = Math.max(1, Math.min(3, var20.getTier())) - 1;
         var13 += Math.round(var9.deliverDollars[Math.min(var21, var9.deliverDollars.length - 1)] * var11);
         var15 += Math.round(var9.deliverMaterials[Math.min(var21, var9.deliverMaterials.length - 1)] * var11);
         var17 += var9.deliverFactionMaterials[Math.min(var21, var9.deliverFactionMaterials.length - 1)];
      }

      var13 = FLPVJobIncome.scale(var0.getUUID(), "crate$", var13, var9.crateRewardFactor);
      var15 = FLPVJobIncome.scale(var0.getUUID(), "crate-mat", var15, var9.crateRewardFactor);
      var17 = FLPVJobIncome.scale(var10, "crate-fmat", var17, var9.crateRewardFactor);
      long var44 = FLPVCrateEarnings.valueOf(var13, var15, var17);
      long[] var45 = FLPVCrateEarnings.fit(var13, var15, var17, FLPVCrateEarnings.room(var0));
      long var22 = var45[0];
      int var24 = (int)var45[1];
      int var25 = (int)var45[2];
      long var26 = FLPVCrateEarnings.valueOf(var22, var24, var25);
      FLPVCrateEarnings.add(var0.getUUID(), var26);
      int var28 = FLPVMaterials.add(var0, var24);
      int var29 = var24 - var28;
      FLPVOrgs.Org var30 = FLPVPoi.pmcOf(var0);
      if (var30 != null) {
         int var31 = Math.max(0, var25 + Math.max(0, var29));
         if (var31 > 0) {
            FLPVOrgs.payTreasury(var30, 0L, var31, "доставка ящиков: " + var0.getGameProfile().getName());
         }
      } else {
         int var46 = FLPVMaterials.addFaction(var10, var25 + Math.max(0, var29));
         FLPVTreasuryLog.record(var10, 0, FLPVTreasuryLog.Kind.INCOME, var0.getGameProfile().getName(), 0L, var46, "доставка ящиков");
      }

      FLPVUserDataManager.UserData var32 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var32 != null) {
         FLPVBank.note(var0.getGameProfile().getName(), "Доставка ящиков");
         var32.dollars = (int)Math.min(2147483647L, var32.dollars + var22);
         FLPVUserDataManager.saveUserData(var0.getUUID(), var32);
         FLPVPromotion.addEarnings(var0.getUUID(), var22);
      }

      FLPVUserDataManager.triggerSync(var0);
      FLPVMaterials.sync(var0);
      FLPVTreasury.syncTeam(var0.server, var10);
      int var33 = var44 <= 0L ? 0 : (int)Math.min((long)var1.size(), var1.size() * var26 / var44);
      if (var33 > 0) {
         FLPVJobUnits.done(var0, FLPVJobUnits.Job.CRATE, var33);
      }

      for (FLPVCrateEntity var35 : var1) {
         var8.sendParticles(ParticleTypes.HAPPY_VILLAGER, var35.getX(), var35.getY() + 0.5, var35.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
         var35.discard();
      }

      var8.playSound(null, var2, var4, var6, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 1.0F, 0.9F);
      String var47 = "Сдано ящиков: " + var1.size() + (var11 != 1.0 ? " (ЧВК ×" + var11 + ")" : "") + ". Тебе +" + var22 + " $";
      say(var0, "§a[Завод] " + var47);
      long var48 = FLPVCrateEarnings.cap(var0);
      long var37 = FLPVCrateEarnings.used(var0.getUUID());
      boolean var39 = FLPVCrateEarnings.unlimited();
      int var40 = FLPVCrateEarnings.minutesLeft(var0.getUUID());
      if (!var39 && var26 < var44) {
         say(
            var0,
            var26 <= 0L
               ? "§c[Завод] Лимит ящиков за час исчерпан: " + var37 + "/" + var48 + ". Ящик принят, награды за него нет; новый час через " + var40 + " мин."
               : "§e[Завод] Лимит ящиков за час: "
                  + var37
                  + "/"
                  + var48
                  + ". Выплачено "
                  + var26
                  + " из "
                  + var44
                  + " (в долларах, трофей = "
                  + FLPVCrateEarnings.materialValue()
                  + " $); новый час через "
                  + var40
                  + " мин."
         );
      }

      if (!var39) {
         var0.displayClientMessage(
            Component.literal(
               "§e[Ящики] лимит ящиков за час: "
                  + var37
                  + "/"
                  + var48
                  + " (трофей = "
                  + FLPVCrateEarnings.materialValue()
                  + " $), до нового часа "
                  + var40
                  + " мин."
            ),
            true
         );
      }

      FLPVActionLog.log(
         FLPVLogTypes.Type.HAUL_TURNIN,
         var0.getGameProfile().getName(),
         "Завод",
         var47 + (var39 ? "" : " Лимит " + var37 + "/" + var48 + (var26 < var44 ? ", урезано " + var26 + " из " + var44 : "")),
         var22,
         "$"
      );
   }

   public static FLPVCrateEntity spawnSupply(ServerLevel var0, Vec3 var1, FLPVTeam var2, int var3) {
      FLPVCrateEntity var4 = spawn(var0, var1, var3, capacityOf(var3), var2, false, true);
      if (var4 != null && var0.getServer() != null) {
         String var5 = (int)var1.x + " " + (int)var1.y + " " + (int)var1.z;
         FLPVIndustry.notifyTeam(
            var0.getServer(), FLPVTeam.NONE, "§6[Поставка] §fГруз для §e" + var2.label() + " §fждёт на координатах §e" + var5 + "§f. Маяк виден всем."
         );
      }

      return var4;
   }

   public static FLPVCrateEntity spawnSupplyCrate(ServerLevel var0, Vec3 var1, FLPVTeam var2, int var3, int var4) {
      FLPVCrateEntity var5 = spawn(var0, var1, var3, 0, var2, true, false);
      if (var5 != null) {
         var5.setSupplyId(var4);
      }

      return var5;
   }

   private static int randomTier() {
      int var0 = RANDOM.nextInt(100);
      return var0 < 60 ? 1 : (var0 < 90 ? 2 : 3);
   }

   public static void payDay(long var0) {
      ArrayList var2 = new ArrayList();

      for (FLPVHaul.Point var4 : points()) {
         var2.add(var4.id);
      }

      Collections.shuffle(var2);
      int var5 = var2.size() * 30 / 100;
      INACTIVE.clear();
      INACTIVE.addAll(var2.subList(0, var5));
      lastPayDayMs = var0;
   }

   public static boolean pointInactive(int var0) {
      return INACTIVE.contains(var0);
   }

   private static void tickPoints(MinecraftServer var0, long var1) {
      for (FLPVHaul.Point var5 : points()) {
         ServerLevel var6 = null;

         for (ServerLevel var8 : var0.getAllLevels()) {
            if (var8.dimension().location().toString().equals(var5.dim)) {
               var6 = var8;
            }
         }

         if (var6 != null
            && var6.hasChunkAt(new BlockPos((int)Math.floor(var5.x), (int)Math.floor(var5.y), (int)Math.floor(var5.z)))
            && var6.areEntitiesLoaded(ChunkPos.asLong((int)Math.floor(var5.x) >> 4, (int)Math.floor(var5.z) >> 4))) {
            boolean var11 = false;

            for (FLPVCrateEntity var9 : crates()) {
               if (var9.pointId == var5.id && var9.level() == var6 && !var9.isRemoved()) {
                  if (INACTIVE.contains(var5.id) && var9.getCarrierId() < 0 && var9.getVehicleId() < 0 && var9.getSupplyId() <= 0) {
                     var9.discard();
                  } else {
                     var11 = true;
                  }
               }
            }

            if (var11) {
               var5.vacatedMs = 0L;
            } else {
               if (var5.vacatedMs == 0L) {
                  var5.vacatedMs = var1;
               }

               if (lastPayDayMs > var5.vacatedMs && !INACTIVE.contains(var5.id)) {
                  int var13 = var5.tier == 0 ? randomTier() : var5.tier;
                  FLPVTeam var14 = "red".equals(var5.side) ? FLPVTeam.RED : ("blue".equals(var5.side) ? FLPVTeam.BLUE : FLPVTeam.NONE);
                  FLPVCrateEntity var10 = spawn(var6, new Vec3(var5.x, var5.y, var5.z), var13, capacityOf(var13), var14, true, false);
                  if (var10 != null) {
                     var10.pointId = var5.id;
                     var5.vacatedMs = 0L;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         List<FLPVCrateEntity> var2 = crates();
         HashMap<Integer, List<FLPVCrateEntity>> var3 = new HashMap<>();

         for (FLPVCrateEntity var5 : var2) {
            if (!var5.isRemoved() && var5.getVehicleId() >= 0 && var5.level() instanceof ServerLevel) {
               var3.computeIfAbsent(var5.getVehicleId(), var0x -> new ArrayList<>()).add(var5);
            }
         }

         HashMap<Integer, Integer> var10 = new HashMap<>();

         for (Entry<Integer, List<FLPVCrateEntity>> var6 : var3.entrySet()) {
            List<FLPVCrateEntity> var7 = var6.getValue();
            ServerLevel var8 = (ServerLevel)var7.get(0).level();
            FLPVHaulVehicles.Truck var9 = FLPVHaulVehicles.find(var8, var6.getKey());
            if (var9 != null) {
               var7.sort(Comparator.comparingLong(var0x -> var0x.loadSeq));
               positionLoaded(var8, var9, var7);
               if (var9.ivf()) {
                  var10.put(var6.getKey(), var7.size());
               }
            }
         }

         FLPVHaulVehicles.syncCargo(var1, var10);
         long var12 = System.currentTimeMillis();
         tickLoadings(var1, var12);
         if (var1.getTickCount() % 20 == 0) {
            tickCrateCooldowns(var12);
         }

         if (!HACKS.isEmpty()) {
            tickHackVisuals(var1);
         }

         if (!HACKS.isEmpty() && var1.getTickCount() % 40 == 0) {
            for (FLPVHaul.HackSession var14 : new ArrayList<>(HACKS.values())) {
               if (var12 - var14.startMs > 90000L) {
                  abortHack(var14.player);
               }
            }
         }

         if (++tickCounter >= 100) {
            tickCounter = 0;
            tickPoints(var1, var12);
         }
      }
   }

   private static void tickHackVisuals(MinecraftServer var0) {
      int var1 = var0.getTickCount();
      if (var1 % 4 == 0) {
         for (FLPVHaul.HackSession var3 : new ArrayList<>(HACKS.values())) {
            ServerPlayer var4 = var0.getPlayerList().getPlayer(var3.player);
            if (var4 != null && var4.isAlive()) {
               FLPVCrateEntity var5 = null;

               for (FLPVCrateEntity var7 : crates()) {
                  if (var7.getId() == var3.crateId && !var7.isRemoved()) {
                     var5 = var7;
                     break;
                  }
               }

               if (var5 != null && var5.level() == var4.level()) {
                  InteractionHand var14 = var1 / 4 % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                  var4.swing(var14, true);
                  ServerLevel var15 = var4.serverLevel();
                  double var8 = var5.getX();
                  double var10 = var5.getY() + 0.55;
                  double var12 = var5.getZ();
                  if (var1 % 8 == 0) {
                     var15.sendParticles(ParticleTypes.ELECTRIC_SPARK, var8, var10 + 0.2, var12, 4, 0.28, 0.12, 0.28, 0.35);
                     var15.playSound(
                        null, var8, var10, var12, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.get(), SoundSource.PLAYERS, 0.5F, 1.2F + 0.5F * RANDOM.nextFloat()
                     );
                  }

                  if (var1 % 24 == 0) {
                     var15.sendParticles(ParticleTypes.SMALL_FLAME, var8, var10 + 0.5, var12, 2, 0.2, 0.05, 0.2, 0.01);
                  }
               }
            }
         }
      }
   }

   public static FLPVCrateEntity carriedBy(ServerPlayer var0) {
      for (FLPVCrateEntity var2 : crates()) {
         if (var2.getCarrierId() == var0.getId() && !var2.isRemoved()) {
            return var2;
         }
      }

      return null;
   }

   public static final class BedClass {
      public double minLength;
      public int units;
      public int maxCrates;
      public double width;

      public BedClass() {
      }

      public BedClass(double var1, int var3, int var4, double var5) {
         this.minLength = var1;
         this.units = var3;
         this.maxCrates = var4;
         this.width = var5;
      }
   }

   public static final class Config {
      public int[] tierMaterials = new int[]{100, 250, 500};
      public int dollarsPerMaterial = 3;
      public int haulerSharePercent = 50;
      public int[] deliverDollars = new int[]{3, 6, 9};
      public int[] deliverMaterials = new int[]{1, 2, 3};
      public int[] deliverFactionMaterials = new int[]{1, 2, 3};
      public int crateHourlyCap = 300;
      public int materialDollars = 5;
      public double jobIncomeFactor = 0.9;
      public double crateRewardFactor = 23.4;
      public double machineIncomeFactor = 1.2;
      public double earnMoneyFactor = 1.0;
      public double earnMaterialFactor = 1.5;
      public int version = 19;
      public float hackDifficulty = 2.0513F;
      public float hackEnemyTerritoryFactor = 2.0F;
      public int crateHackCooldownSeconds = 45;
      public int hackRoundsOwner = 7;
      public int hackRoundsNeutral = 7;
      public int hackRoundsEnemy = 10;
      public int hackRoundsEnemyEasier = 7;
      public int hackMarkEnemySeconds = 20;
      public int hackMarkNeutralSeconds = 5;
      public int hackLivesOwner = 3;
      public int hackLivesNeutral = 3;
      public int hackLivesEnemy = 2;
      public float hackSpeedOwner = 230.0F;
      public float hackSpeedNeutral = 250.0F;
      public float hackSpeedEnemy = 270.0F;
      public float hackSpeedGrowth = 0.06F;
      public float hackStartWidthOwner = 46.0F;
      public float hackStartWidthNeutral = 42.0F;
      public float hackStartWidthEnemy = 38.0F;
      public float hackShrinkOwner = 3.0F;
      public float hackShrinkNeutral = 3.0F;
      public float hackShrinkEnemy = 2.5F;
      public float hackMinWidth = 12.0F;
      public int hackCooldownSeconds = 6;
      public float loadSeconds = 2.5F;
      public float dropSeconds = 1.5F;
      public double pickupReach = 3.5;
      public int pickupCooldownSeconds = 2;
      public double maxTruckSpeed = 0.1;
      public int enemyHackFromHourMsk = 14;
      public int enemyHackToHourMsk = 20;
      public boolean enemyHackAnytime = false;
      public int carrySlowness = 1;
      public int maxCratesPerTruck = 20;
      public int[] crateUnits = new int[]{1, 2, 4};
      public List<FLPVHaul.BedClass> bedClasses = new ArrayList<>(List.of(new FLPVHaul.BedClass(3.0, 40, 20, 2.2), new FLPVHaul.BedClass(0.8, 4, 4, 1.4)));
      public double truckReach = 8.0;
      public double deliverRadius = 24.0;
      public int maxCratesPerTake = 8;
      public int maxCratesInWorld = 300;
      public int lootRespawnSeconds = 600;
      public List<String> cargoVehicleKeys = new ArrayList<>(List.of("ural", "4320", "урал"));
      public double bedY = 1.19;
      public double bedFront = -0.1;
      public double bedBack = -4.7;
   }

   private static final class HackSession {
      final int id;
      final UUID player;
      final int crateId;
      final long seed;
      final FLPVHackGame.Params params;
      final boolean enemy;
      final long startMs;
      final FLPVPressClock clock;
      int round;
      int lives;
      int hits;
      int misses;
      int roundStartMs;

      HackSession(int var1, UUID var2, int var3, long var4, FLPVHackGame.Params var6, boolean var7, long var8) {
         this.id = var1;
         this.player = var2;
         this.crateId = var3;
         this.seed = var4;
         this.params = var6;
         this.enemy = var7;
         this.startMs = var8;
         this.clock = new FLPVPressClock(var8, 64);
         this.lives = var6.lives();
      }
   }

   private static final class Loading {
      final UUID player;
      final int crateId;
      final int truckId;
      final int mode;
      long startMs;

      Loading(UUID var1, int var2, int var3, int var4, long var5) {
         this.player = var1;
         this.crateId = var2;
         this.truckId = var3;
         this.mode = var4;
         this.startMs = var5;
      }
   }

   public static final class Point {
      public int id;
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;
      public int tier;
      public String side = "any";
      public int respawnSeconds;
      public transient long vacatedMs;
   }

   private static final class PointsFile {
      int nextId = 1;
      List<FLPVHaul.Point> points = new ArrayList<>();
   }

   public static enum Terr {
      NEUTRAL,
      OWN,
      ENEMY;
   }
}
