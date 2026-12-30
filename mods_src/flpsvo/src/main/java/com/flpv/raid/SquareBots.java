package com.flpv.raid;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.data.MapBase;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVEntities;
import com.flpv.housing.FLPVHousing;
import com.flpv.org.FLPVPmcZones;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import com.flpv.supplier.FLPVGrid;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

public final class SquareBots {
   public static final String LOOT_TAG = "FlpvRaidLoot";
   private static SquareBots.Config config;
   private static final Map<UUID, String> ALIVE = new HashMap<>();
   private static final ArrayDeque<SquareBots.Corpse> CORPSES = new ArrayDeque<>();
   private static long nextWaveAt;
   private static final Map<String, Long> LAST_WAVE = new HashMap<>();
   private static long idleSince;
   private static String lastSquare;
   private static String lastResult = "";
   private static int tick;
   private static long nowOverride = -1L;
   private static String squareOverride;
   private static boolean requireTicking = true;
   private static final Set<ZoneType> FORBIDDEN_ZONES = EnumSet.of(
      ZoneType.BASE,
      ZoneType.CHECKPOINT,
      ZoneType.TRAINING,
      ZoneType.FACTORY,
      ZoneType.SPAWN,
      ZoneType.CRATE_DROP,
      ZoneType.DELIVERY_CRATES,
      ZoneType.DELIVERY_VEHICLE,
      ZoneType.DELIVERY_AIR,
      ZoneType.RANGE,
      ZoneType.PMC_BASE
   );

   public static boolean isRaidLoot(ItemStack var0) {
      return var0 != null && !var0.isEmpty() && var0.hasTag() && var0.getTag().getBoolean("FlpvRaidLoot");
   }

   private SquareBots() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("square_bots.json");
   }

   public static synchronized SquareBots.Config config() {
      if (config == null) {
         SquareBots.Config var0 = FLPVJson.read(file(), SquareBots.Config.class);
         if (var0 == null) {
            var0 = new SquareBots.Config();
         }

         if (var0.guns == null) {
            var0.guns = (new SquareBots.Config()).guns;
         }

         if (var0.version < 2) {
            var0.version = 2;
            var0.corpseMinutes = 3.0;
         }

         var0.checkSeconds = Math.max(1, var0.checkSeconds);
         config = var0;
         FLPVJson.write(file(), var0, true);
      }

      return config;
   }

   public static synchronized void reload() {
      config = null;
      config();
   }

   public static synchronized void setForTests(SquareBots.Config var0) {
      config = var0;
   }

   public static long now() {
      return nowOverride >= 0L ? nowOverride : System.currentTimeMillis();
   }

   public static void setNowForTests(long var0) {
      nowOverride = var0;
   }

   public static synchronized void setSquareForTests(String var0, boolean var1) {
      squareOverride = var0;
      requireTicking = var1;
   }

   public static synchronized void resetForTests() {
      ALIVE.clear();
      CORPSES.clear();
      LAST_WAVE.clear();
      idleSince = 0L;
      nextWaveAt = 0L;
      lastSquare = null;
      lastResult = "";
      nowOverride = -1L;
      squareOverride = null;
      requireTicking = true;
      config = null;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         SquareBots.Config var1 = config();
         if (++tick % (var1.checkSeconds * 20) == 0) {
            try {
               pass(var0.getServer());
            } catch (RuntimeException var3) {
               FLPV.LOGGER.warn("SquareBots: the pass failed: {}", var3.toString());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent var0) {
      synchronized (SquareBots.class) {
         ALIVE.clear();
         CORPSES.clear();
         LAST_WAVE.clear();
         idleSince = 0L;
         nextWaveAt = 0L;
         lastSquare = null;
      }
   }

   public static synchronized void pass(MinecraftServer var0) {
      if (var0 != null) {
         ServerLevel var1 = var0.overworld();
         SquareBots.Config var2 = config();
         prune(var1);
         String var3 = var2.enabled ? activeSquare(var0) : null;
         long var4 = now();
         long var6 = (long)(Math.max(0.1, var2.waveMinutes) * 60000.0);
         if (var3 == null) {
            if (idleSince == 0L) {
               idleSince = var4;
            }

            if (var2.removeWhenIdle && !ALIVE.isEmpty() && var4 - idleSince >= Math.max(0, var2.idleGraceSeconds) * 1000L) {
               removeLive(var1, null);
            }

            nextWaveAt = 0L;
         } else {
            idleSince = 0L;
            if (!var3.equals(lastSquare)) {
               if (lastSquare != null) {
                  removeLive(var1, var3);
               }

               lastSquare = var3;
               nextWaveAt = 0L;
            }

            if (nextWaveAt == 0L) {
               nextWaveAt = Math.max(var4 + Math.max(0, var2.firstWaveSeconds) * 1000L, LAST_WAVE.getOrDefault(var3, -2305843009213693952L) + var6);
            }

            if (var4 >= nextWaveAt) {
               SquareBots.Wave var8 = wave(var1, var3, true);
               lastResult = var8.text();
               if (var8.spawned() > 0) {
                  LAST_WAVE.put(var3, var4);
               }

               if (var8.spawned() > 0 || var8.full()) {
                  nextWaveAt = var4 + var6;
               }
            }
         }
      }
   }

   public static synchronized String activeSquare(MinecraftServer var0) {
      String var1 = squareOverride;
      if (var1 == null) {
         FLPVCapture.Active var2 = FLPVCapture.active();
         if (var2 == null || var2.cell == null || var2.cell.isEmpty()) {
            return null;
         }

         if (!FLPVCapture.phase(System.currentTimeMillis()).fighting() || FLPVCapture.isBaseCell(var2.cell)) {
            return null;
         }

         var1 = var2.cell;
      }

      if (FLPVGrid.parse(var1) == null) {
         return null;
      } else {
         return var0 != null && playersIn(var0, var1) < Math.max(0, config().minPlayersInSquare) ? null : var1;
      }
   }

   private static int playersIn(MinecraftServer var0, String var1) {
      int var2 = 0;

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (var4.isAlive()
            && !var4.isSpectator()
            && !var4.isCreative()
            && var4.level().dimension() == Level.OVERWORLD
            && FLPVGrid.inside(var4.getX(), var4.getZ())
            && var1.equals(FLPVGrid.cellAt(var4.getX(), var4.getZ()).code())) {
            var2++;
         }
      }

      return var2;
   }

   private static double[] areaOf(String var0) {
      int[] var1 = FLPVGrid.parse(var0);
      return var1 == null ? null : FLPVGrid.area(new FLPVGrid.Cell(var1[0], var1[1]));
   }

   public static synchronized SquareBots.Wave wave(ServerLevel var0, String var1, boolean var2) {
      SquareBots.Config var3 = config();
      prune(var0);
      int var4 = 0;

      for (String var6 : ALIVE.values()) {
         if (var1.equals(var6)) {
            var4++;
         }
      }

      int var17 = 0;

      for (String var7 : ALIVE.values()) {
         if ("#crash".equals(var7)) {
            var17++;
         }
      }

      int var19 = Math.min(var3.maxPerSquare - var4, var3.maxTotal - (ALIVE.size() - var17));
      if (var19 <= 0) {
         return new SquareBots.Wave(0, true, "лимит живых (" + var4 + " в квадрате, " + ALIVE.size() + " всего)");
      } else {
         double[] var20 = areaOf(var1);
         if (var20 == null) {
            return new SquareBots.Wave(0, false, "нет квадрата " + var1);
         } else {
            RandomSource var8 = var0.getRandom();
            int var9 = Math.max(1, Math.min(var3.groupMin, var3.groupMax));
            int var10 = Math.max(var9, Math.max(var3.groupMin, var3.groupMax));
            int var11 = Math.min(var19, var9 + var8.nextInt(var10 - var9 + 1));
            Vec3 var12 = findSpot(var0, var20, playerSpots(var0), var3.minPlayerDistance, var3.edgeMargin, var3.spotTries, var8);
            if (var12 == null) {
               return new SquareBots.Wave(0, false, "нет места дальше " + (int)var3.minPlayerDistance + " м от игроков в загруженных чанках");
            } else {
               int var13 = 0;
               SquareBots.Squad var14 = new SquareBots.Squad(var0, var1, var12);

               for (int var15 = 0; var15 < var11; var15++) {
                  Vec3 var16 = var15 == 0 ? var12 : near(var0, var12, var8);
                  if (var14.takes(spawnOne(var0, var16, var12, var1, var2))) {
                     var13++;
                  }
               }

               FLPV.LOGGER
                  .info(
                     "[FLPV] square raiders: {} out in {} at {} {} {}",
                     new Object[]{var13, var1, (int)var12.x, (int)var12.y, (int)var12.z}
                  );
               return new SquareBots.Wave(
                  var13, false, var13 + " вышли в " + var1 + " у " + (int)var12.x + " " + (int)var12.y + " " + (int)var12.z
               );
            }
         }
      }
   }

   private static Vec3 near(ServerLevel var0, Vec3 var1, RandomSource var2) {
      for (int var3 = 0; var3 < 6; var3++) {
         double var4 = var2.nextDouble() * Math.PI * 2.0;
         double var6 = 2.0 + var2.nextDouble() * 3.0;
         double var8 = var1.x + Math.cos(var4) * var6;
         double var10 = var1.z + Math.sin(var4) * var6;
         LevelChunk var12 = var0.getChunkSource().getChunkNow((int)Math.floor(var8) >> 4, (int)Math.floor(var10) >> 4);
         if (var12 != null) {
            double var13 = ground(var0, var12, var8, var10);
            if (!Double.isNaN(var13) && Math.abs(var13 - var1.y) <= 3.0) {
               return new Vec3(var8, var13, var10);
            }
         }
      }

      return var1;
   }

   public static synchronized SquareBotEntity spawnOne(ServerLevel var0, Vec3 var1, Vec3 var2, String var3, boolean var4) {
      SquareBotEntity var5 = (SquareBotEntity)((EntityType)FLPVEntities.SQUARE_BOT.get()).create(var0);
      if (var5 == null) {
         return null;
      } else {
         var5.moveTo(var1.x, var1.y, var1.z, var0.getRandom().nextFloat() * 360.0F, 0.0F);
         var5.setup(var3, var4, var2.x, var2.y, var2.z);
         if (!var0.addFreshEntity(var5)) {
            return null;
         } else {
            ALIVE.put(var5.getUUID(), var3 == null ? "" : var3);
            return var5;
         }
      }
   }

   static void roam(SquareBots.Squad var0) {
      long var1 = var0.level.getGameTime();
      if (var1 >= var0.nextMoveAt) {
         SquareBots.Config var3 = config();
         var0.nextMoveAt = var1 + 100L;
         if (!(var3.roamMeters <= 0.0)) {
            var0.men.removeIf(var0x -> var0x.isRemoved() || var0x.isCorpse());
            if (!var0.men.isEmpty()) {
               for (SquareBotEntity var5 : var0.men) {
                  if (var5.isNoAi() || var5.getTarget() != null || var5.suspects()) {
                     return;
                  }
               }

               RandomSource var29 = var0.level.getRandom();
               ServerPlayer var30 = null;
               double var6 = 25600.0;

               for (ServerPlayer var9 : var0.level.players()) {
                  if (!var9.isCreative()
                     && !var9.isSpectator()
                     && var9.isAlive()
                     && !(var9.getX() < var0.area[0])
                     && !(var9.getX() > var0.area[2])
                     && !(var9.getZ() < var0.area[1])
                     && !(var9.getZ() > var0.area[3])) {
                     double var10 = var9.distanceToSqr(var0.x, var0.y, var0.z);
                     if (var10 < var6) {
                        var6 = var10;
                        var30 = var9;
                     }
                  }
               }

               boolean var31 = var30 != null && var6 > 900.0 && var29.nextFloat() < 0.65F;
               double var32 = var31 ? Math.atan2(var30.getZ() - var0.z, var30.getX() - var0.x) : 0.0;
               int var11 = 0;

               for (int var12 = 0; var12 < 10 && var11 < 2; var12++) {
                  double var13 = var31 ? var32 + (var29.nextDouble() - 0.5) * (1.2 + var12 * 0.4) : var29.nextDouble() * Math.PI * 2.0;
                  double var15 = var3.roamMeters * (0.6 + var29.nextDouble() * 0.4);
                  double var17 = Math.floor(var0.x + Math.cos(var13) * var15) + 0.5;
                  double var19 = Math.floor(var0.z + Math.sin(var13) * var15) + 0.5;
                  if (!(var17 < var0.area[0] + 8.0) && !(var17 > var0.area[2] - 8.0) && !(var19 < var0.area[1] + 8.0) && !(var19 > var0.area[3] - 8.0)) {
                     LevelChunk var21 = var0.level.getChunkSource().getChunkNow((int)Math.floor(var17) >> 4, (int)Math.floor(var19) >> 4);
                     if (var21 != null && (!requireTicking || var0.level.isPositionEntityTicking(BlockPos.containing(var17, 64.0, var19)))) {
                        double var22 = ground(var0.level, var21, var17, var19);
                        if (!Double.isNaN(var22)
                           && !(Math.abs(var22 - var0.y) > 8.0)
                           && !FLPVCapture.inAnyPoint(var17, var19)
                           && !noPlace(var0.level, var17, var22, var19)) {
                           var11++;
                           net.minecraft.world.level.pathfinder.Path var24 = var0.men.get(0).getNavigation().createPath(var17, var22, var19, 1);
                           if (var24 != null && var24.canReach()) {
                              var0.x = var17;
                              var0.y = var22;
                              var0.z = var19;
                              double var25 = Math.max(6.0, var3.leashRadius);

                              for (SquareBotEntity var28 : var0.men) {
                                 var28.hold(var17, var22, var19, var25);
                                 var28.restrictTo(BlockPos.containing(var17, var22, var19), (int)var25);
                              }

                              var0.nextMoveAt = var1 + Math.max(5, var3.roamSeconds) * (16L + var29.nextInt(9));
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static List<Vec3> playerSpots(ServerLevel var0) {
      ArrayList var1 = new ArrayList();

      for (ServerPlayer var3 : var0.players()) {
         if (!var3.isSpectator()) {
            var1.add(var3.position());
         }
      }

      return var1;
   }

   public static Vec3 findSpot(ServerLevel var0, double[] var1, List<Vec3> var2, double var3, double var5, int var7, RandomSource var8) {
      if (var0 != null && var1 != null) {
         double var9 = var1[0] + var5;
         double var11 = var1[1] + var5;
         double var13 = var1[2] - var5;
         double var15 = var1[3] - var5;
         if (!(var13 <= var9) && !(var15 <= var11)) {
            String var17 = var0.dimension().location().toString();
            ArrayList var18 = new ArrayList();

            for (Zone var20 : FLPVZones.all()) {
               if (var20.type != null && FORBIDDEN_ZONES.contains(var20.type)) {
                  var18.add(var20);
               }
            }

            List var37 = FLPVBases.all();
            double var38 = Math.max(6.0, config().leashRadius);
            double var22 = var3 * var3;

            label85:
            for (int var24 = 0; var24 < Math.max(1, var7); var24++) {
               double var25 = Math.floor(var9 + var8.nextDouble() * (var13 - var9)) + 0.5;
               double var27 = Math.floor(var11 + var8.nextDouble() * (var15 - var11)) + 0.5;

               for (Vec3 var30 : var2) {
                  double var31 = var30.x - var25;
                  double var33 = var30.z - var27;
                  if (var31 * var31 + var33 * var33 < var22) {
                     continue label85;
                  }
               }

               LevelChunk var39 = var0.getChunkSource().getChunkNow((int)Math.floor(var25) >> 4, (int)Math.floor(var27) >> 4);
               if (var39 != null && (!requireTicking || var0.isPositionEntityTicking(BlockPos.containing(var25, 64.0, var27)))) {
                  double var40 = ground(var0, var39, var25, var27);
                  if (!Double.isNaN(var40) && !forbidden(var0, var17, var18, var37, var25, var40, var27) && !FLPVCapture.inAnyPoint(var25, var27)) {
                     for (int var32 = 0; var32 < 4; var32++) {
                        double var41 = var25 + (var32 == 0 ? var38 : (var32 == 1 ? -var38 : 0.0));
                        double var35 = var27 + (var32 == 2 ? var38 : (var32 == 3 ? -var38 : 0.0));
                        if (forbidden(var0, var17, var18, var37, var41, var40, var35)) {
                           continue label85;
                        }
                     }

                     return new Vec3(var25, var40, var27);
                  }
               }
            }

            return null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static boolean noPlace(ServerLevel var0, double var1, double var3, double var5) {
      String var7 = var0.dimension().location().toString();
      ArrayList var8 = new ArrayList();

      for (Zone var10 : FLPVZones.all()) {
         if (var10.type != null && FORBIDDEN_ZONES.contains(var10.type)) {
            var8.add(var10);
         }
      }

      return forbidden(var0, var7, var8, FLPVBases.all(), var1, var3, var5)
         || FLPVHousing.isApartmentChunk(var7, (int)Math.floor(var1) >> 4, (int)Math.floor(var5) >> 4);
   }

   private static boolean forbidden(ServerLevel var0, String var1, List<Zone> var2, List<MapBase> var3, double var4, double var6, double var8) {
      for (MapBase var11 : var3) {
         if (var4 >= var11.minX() && var4 <= var11.maxX() && var8 >= var11.minZ() && var8 <= var11.maxZ()) {
            return true;
         }
      }

      for (Zone var15 : var2) {
         if (var15.contains(var1, var4, var6, var8)) {
            return true;
         }
      }

      try {
         if (!FLPVAreas.allAt(var1, var4, var6, var8).isEmpty()) {
            return true;
         }
      } catch (RuntimeException var13) {
      }

      try {
         if (FLPVSpawnZone.inZone(var0, var4, var6, var8)) {
            return true;
         }
      } catch (RuntimeException var12) {
      }

      return FLPVPmcZones.inAnyBase(var1, var4, var6, var8);
   }

   static double ground(ServerLevel var0, LevelChunk var1, double var2, double var4) {
      int var6 = (int)Math.floor(var2);
      int var7 = (int)Math.floor(var4);
      int var8 = var1.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var6 & 15, var7 & 15);
      if (var8 <= var0.getMinBuildHeight()) {
         return Double.NaN;
      } else {
         BlockPos var9 = new BlockPos(var6, var8, var7);
         BlockState var10 = var1.getBlockState(var9);
         if (var10.getFluidState().isEmpty()
            && !var10.is(BlockTags.LEAVES)
            && !var10.is(BlockTags.FIRE)
            && !var10.is(BlockTags.CAMPFIRES)
            && !var10.is(Blocks.MAGMA_BLOCK)
            && !var10.is(Blocks.CACTUS)
            && !var10.is(Blocks.SWEET_BERRY_BUSH)
            && !var10.is(Blocks.POWDER_SNOW)) {
            VoxelShape var11 = var10.getCollisionShape(var0, var9);
            if (var11.isEmpty()) {
               return Double.NaN;
            } else {
               double var12 = var8 + var11.max(Axis.Y);
               AABB var14 = ((EntityType)FLPVEntities.SQUARE_BOT.get()).getDimensions().makeBoundingBox(var2, var12, var4);
               return var0.noCollision(var14) && !var0.containsAnyLiquid(var14) ? var12 : Double.NaN;
            }
         } else {
            return Double.NaN;
         }
      }
   }

   static synchronized void track(SquareBotEntity var0) {
      if (var0.isCorpse()) {
         for (SquareBots.Corpse var2 : CORPSES) {
            if (var2.id().equals(var0.getUUID())) {
               return;
            }
         }

         CORPSES.addLast(new SquareBots.Corpse(var0.getUUID(), var0.deathAt()));
         trimCorpses(var0.level());
      } else {
         ALIVE.putIfAbsent(var0.getUUID(), var0.square());
      }
   }

   static synchronized void noteCorpse(SquareBotEntity var0) {
      ALIVE.remove(var0.getUUID());
      CORPSES.addLast(new SquareBots.Corpse(var0.getUUID(), var0.deathAt()));
      trimCorpses(var0.level());
   }

   private static void trimCorpses(Level var0) {
      int var1 = Math.max(1, config().corpseCap);

      while (CORPSES.size() > var1) {
         SquareBots.Corpse var2 = CORPSES.pollFirst();
         if (var2 != null && var0 instanceof ServerLevel var3) {
            Entity var4 = var3.getEntity(var2.id());
            if (var4 instanceof SquareBotEntity var5) {
               var5.expireNow();
            } else if (var4 instanceof RagdollEntity var6) {
               var6.setDespawnTicks(1);
            }
         }
      }
   }

   public static synchronized void swapForRagdoll(ConvoyBotEntity var0, Entity var1) {
      var0.setInvisible(true);
      CORPSES.removeIf(var1x -> var1x.id().equals(var0.getUUID()));
      CORPSES.addLast(new SquareBots.Corpse(var1.getUUID(), now()));
      trimCorpses(var0.level());
      MinecraftServer var2 = var0.level().getServer();
      if (var2 != null) {
         var2.tell(new TickTask(var2.getTickCount(), var0::discard));
      } else {
         var0.discard();
      }
   }

   private static void prune(ServerLevel var0) {
      Iterator var1 = ALIVE.entrySet().iterator();

      while (var1.hasNext()) {
         if (!(var0.getEntity((UUID)((Entry)var1.next()).getKey()) instanceof SquareBotEntity var3 && !var3.isRemoved() && !var3.isCorpse())) {
            var1.remove();
         }
      }

      long var8 = (long)(Math.max(0.05, config().corpseMinutes) * 60000.0);
      long var9 = now();
      Iterator var5 = CORPSES.iterator();

      while (var5.hasNext()) {
         SquareBots.Corpse var6 = (SquareBots.Corpse)var5.next();
         Entity var7 = var0.getEntity(var6.id());
         if (var9 - var6.deathAt() >= var8 || var7 != null && var7.isRemoved()) {
            var5.remove();
         }
      }
   }

   private static int removeLive(ServerLevel var0, String var1) {
      ArrayList<SquareBotEntity> var2 = new ArrayList<>();

      for (Entry var4 : ALIVE.entrySet()) {
         if ((var1 == null || !var1.equals(var4.getValue()))
            && !"#crash".equals(var4.getValue())
            && var0.getEntity((UUID)var4.getKey()) instanceof SquareBotEntity var5
            && !var5.isCorpse()) {
            var2.add(var5);
         }
      }

      for (SquareBotEntity var8 : var2) {
         var8.discard();
         ALIVE.remove(var8.getUUID());
      }

      return var2.size();
   }

   public static synchronized int aliveCount() {
      return ALIVE.size();
   }

   public static synchronized int corpseCount() {
      return CORPSES.size();
   }

   static void onDeath(SquareBotEntity var0, DamageSource var1) {
      List var2 = var0.isRewarded() ? lootFor(var0) : List.of();
      RagdollEntity var3 = config().ragdollCorpse ? SquareRagdoll.spawn(var0, var0.position(), var1, var2) : null;
      if (var3 != null) {
         var0.setRagdoll(var3);
      } else {
         dropLoot(var0, var2);
      }

      if (var0.isRewarded() && !var0.isPaid()) {
         MinecraftServer var4 = var0.level().getServer();
         UUID var5 = FLPVVehicleTeamFire.attackerId(var1);
         if (var5 == null) {
            var5 = var0.lastPlayerAttacker();
         }

         ServerPlayer var6 = var5 != null && var4 != null ? var4.getPlayerList().getPlayer(var5) : null;
         if (var6 != null && !var6.isCreative() && !var6.isSpectator()) {
            int var7 = Math.max(0, config().killDollars);
            var0.markPaid();
            FLPVPromotion.onEnemyKill(var6);
            FLPVJobUnits.task(var6, FLPVJobUnits.Job.BOT, 1);
            if (var7 > 0) {
               String var8 = var0.square().isEmpty() ? "" : ("#crash".equals(var0.square()) ? " у сбитого Ми-8" : " в квадрате " + var0.square());
               FLPVUnitPerks.payNow(var6, var7, "ликвидация мародёра" + var8, "§6[Бой]");

               try {
                  FLPVActionLog.log(
                     FLPVLogTypes.Type.WALLET_CHANGE,
                     var6.getGameProfile().getName(),
                     "Мародёр",
                     String.format(Locale.ROOT, "Ликвидация мародёра%s: +%d $ (бот активного квадрата).", var8, var7),
                     var7,
                     "$"
                  );
               } catch (Throwable var10) {
               }
            }
         }
      }
   }

   public static List<ItemStack> lootFor(SquareBotEntity var0) {
      ArrayList var1 = new ArrayList();
      ResourceLocation var2 = var0.gunId();
      if (var2 == null) {
         return var1;
      } else {
         int var3 = TimelessAPI.getCommonGunIndex(var2).map(var0x -> var0x.getGunData().getAmmoAmount()).filter(var0x -> var0x > 0).orElse(30);
         RandomSource var4 = var0.getRandom();
         ItemStack var5 = GunItemBuilder.create()
            .setId(var2)
            .setCount(1)
            .setAmmoCount(var4.nextInt(Math.max(1, var3 / 3) + 1))
            .setFireMode(FireMode.AUTO)
            .forceBuild();
         if (IGun.getIGunOrNull(var5) == null) {
            return var1;
         } else {
            var5.getOrCreateTag().putBoolean("FlpvRaidLoot", true);
            var1.add(var5);
            ResourceLocation var6 = TimelessAPI.getCommonGunIndex(var2).map(var0x -> var0x.getGunData().getAmmoId()).orElse(null);
            if (var6 == null) {
               return var1;
            } else {
               SquareBots.Config var7 = config();
               int var8 = Math.max(0, Math.min(var7.lootMagazinesMin, var7.lootMagazinesMax));
               int var9 = Math.max(var8, Math.max(var7.lootMagazinesMin, var7.lootMagazinesMax));
               int var10 = var3 * (var8 + var4.nextInt(var9 - var8 + 1));

               while (var10 > 0) {
                  ItemStack var11 = AmmoItemBuilder.create().setId(var6).setCount(1).build();
                  int var12 = Math.min(var10, Math.max(1, var11.getMaxStackSize()));
                  var1.add(AmmoItemBuilder.create().setId(var6).setCount(var12).build());
                  var10 -= var12;
               }

               return var1;
            }
         }
      }
   }

   private static void dropLoot(SquareBotEntity var0, List<ItemStack> var1) {
      try {
         for (ItemStack var3 : var1) {
            if (!var3.isEmpty()) {
               ItemEntity var4 = var0.spawnAtLocation(var3);
               if (var4 != null) {
                  var4.setDeltaMovement((var0.getRandom().nextDouble() - 0.5) * 0.15, 0.2, (var0.getRandom().nextDouble() - 0.5) * 0.15);
               }
            }
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("SquareBots: the loot of a raider could not be dropped: {}", var5.toString());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onBotBullet(Pre var0) {
      if (var0.getAttacker() instanceof SquareBotEntity && var0.getLogicalSide() == LogicalSide.SERVER) {
         if (var0.getHurtEntity() instanceof SquareBotEntity) {
            var0.setCanceled(true);
         } else {
            SquareBots.Config var1 = config();
            var0.setBaseAmount((float)Math.min(var1.maxHitDamage, var0.getBaseAmount() * var1.damageFactor));
            if (var0.getHeadshotMultiplier() > var1.headshotMax) {
               var0.setHeadshotMultiplier((float)var1.headshotMax);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "raiders"
                              )
                              .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                           .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource()))))
                        .then(Commands.literal("on").executes(var0x -> enable((CommandSourceStack)var0x.getSource(), true))))
                     .then(Commands.literal("off").executes(var0x -> enable((CommandSourceStack)var0x.getSource(), false))))
                  .then(Commands.literal("wave").executes(var0x -> forceWave((CommandSourceStack)var0x.getSource()))))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("spawn").executes(var0x -> spawnTest((CommandSourceStack)var0x.getSource(), 1)))
                     .then(
                        Commands.argument("n", IntegerArgumentType.integer(1, 4))
                           .executes(var0x -> spawnTest((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "n")))
                     )
               ))
            .then(Commands.literal("clear").executes(var0x -> clear((CommandSourceStack)var0x.getSource()))))
         .then(Commands.literal("reload").executes(var0x -> {
            reload();
            ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Мародёры] §fconfig/flpv/square_bots.json перечитан."), true);
            return 1;
         }));
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2))).then(var1));
   }

   private static int status(CommandSourceStack var0) {
      MinecraftServer var1 = var0.getServer();
      SquareBots.Config var2 = config();
      String var3;
      long var4;
      int var6;
      int var7;
      synchronized (SquareBots.class) {
         prune(var1.overworld());
         var3 = activeSquare(var1);
         var4 = nextWaveAt == 0L ? -1L : Math.max(0L, nextWaveAt - now()) / 1000L;
         var6 = ALIVE.size();
         var7 = CORPSES.size();
      }

      String var11 = var4 < 0L ? "-" : var4 / 60L + " мин " + var4 % 60L + " с";
      String var9 = lastResult;
      var0.sendSuccess(
         () -> Component.literal(
            "§6[Мародёры] §f"
               + (var2.enabled ? "§aвключены" : "§cвыключены")
               + "§f, квадрат: "
               + (var3 == null ? "§7нет (нет боя, база или пусто)" : "§e" + var3)
               + "§f, живых: "
               + var6
               + "/"
               + var2.maxTotal
               + " (в квадрате до "
               + var2.maxPerSquare
               + "), тел: "
               + var7
               + "/"
               + var2.corpseCap
               + "\n§7Следующая группа: "
               + var11
               + " (каждые "
               + var2.waveMinutes
               + " мин, "
               + var2.groupMin
               + "-"
               + var2.groupMax
               + " бота, от игроков "
               + (int)var2.minPlayerDistance
               + " м); награда "
               + var2.killDollars
               + " $; тело "
               + var2.corpseMinutes
               + " мин"
               + (var9.isEmpty() ? "" : "\n§7Последняя попытка: " + var9)
         ),
         false
      );
      return 1;
   }

   private static int enable(CommandSourceStack var0, boolean var1) {
      int var2 = 0;
      synchronized (SquareBots.class) {
         config().enabled = var1;
         FLPVJson.write(file(), config(), true);
         if (!var1) {
            var2 = removeLive(var0.getServer().overworld(), null);
         }

         nextWaveAt = 0L;
      }

      int var6 = var2;
      var0.sendSuccess(() -> Component.literal("§6[Мародёры] §f" + (var1 ? "Включены." : "Выключены, убрано живых: " + var6 + ".")), true);
      return 1;
   }

   private static int forceWave(CommandSourceStack var0) {
      MinecraftServer var1 = var0.getServer();
      SquareBots.Wave var2;
      synchronized (SquareBots.class) {
         String var4 = activeSquare(var1);
         if (var4 == null) {
            var0.sendFailure(Component.literal("§c[Мародёры] Нет активного квадрата: бой захвата не идёт, квадрат базовый или в нём нет игроков."));
            return 0;
         }

         var2 = wave(var1.overworld(), var4, true);
         lastResult = var2.text();
         if (var2.spawned() > 0) {
            nextWaveAt = now() + (long)(Math.max(0.1, config().waveMinutes) * 60000.0);
            LAST_WAVE.put(var4, now());
         }
      }

      if (var2.spawned() > 0) {
         var0.sendSuccess(() -> Component.literal("§6[Мародёры] §f" + var2.text()), true);
      } else {
         var0.sendFailure(Component.literal("§c[Мародёры] Группа не вышла: " + var2.text()));
      }

      return var2.spawned();
   }

   private static int spawnTest(CommandSourceStack var0, int var1) {
      ServerPlayer var2 = var0.getPlayer();
      if (var2 != null && var2.level() instanceof ServerLevel var3) {
         Vec3 var20 = var2.getLookAngle();
         double var5 = var2.getX() + var20.x * 6.0;
         double var7 = var2.getZ() + var20.z * 6.0;
         LevelChunk var9 = var3.getChunkSource().getChunkNow((int)Math.floor(var5) >> 4, (int)Math.floor(var7) >> 4);
         double var10 = var9 == null ? Double.NaN : ground(var3, var9, var5, var7);
         Vec3 var12 = new Vec3(var5, Double.isNaN(var10) ? var2.getY() : var10, var7);
         String var13 = FLPVGrid.inside(var5, var7) ? FLPVGrid.cellAt(var5, var7).code() : "";
         int var14 = 0;
         synchronized (SquareBots.class) {
            SquareBots.Squad var16 = new SquareBots.Squad(var3, var13, var12);

            for (int var17 = 0; var17 < var1; var17++) {
               if (var16.takes(spawnOne(var3, var17 == 0 ? var12 : near(var3, var12, var3.getRandom()), var12, var13, false))) {
                  var14++;
               }
            }
         }

         int var21 = var14;
         var0.sendSuccess(() -> Component.literal("§6[Мародёры] §fТестовых мародёров: " + var21 + " (без награды и лута). Убрать: §e/fp raiders clear"), true);
         return var14;
      } else {
         var0.sendFailure(Component.literal("§c[Мародёры] Только игроком."));
         return 0;
      }
   }

   private static int clear(CommandSourceStack var0) {
      ServerLevel var1 = var0.getServer().overworld();
      ArrayList<SquareBotEntity> var2 = new ArrayList<>();

      for (Entity var4 : var1.getAllEntities()) {
         if (var4 instanceof SquareBotEntity var5) {
            var2.add(var5);
         }
      }

      for (SquareBotEntity var10 : var2) {
         var10.discard();
      }

      synchronized (SquareBots.class) {
         ALIVE.clear();
         CORPSES.clear();
      }

      var0.sendSuccess(() -> Component.literal("§6[Мародёры] §fУбрано: " + var2.size() + " (живые и тела)."), true);
      return var2.size();
   }

   public static final class Config {
      public int version = 2;
      public boolean enabled = true;
      public int checkSeconds = 5;
      public double waveMinutes = 6.0;
      public int firstWaveSeconds = 90;
      public int groupMin = 2;
      public int groupMax = 4;
      public int maxPerSquare = 8;
      public int maxTotal = 16;
      public double minPlayerDistance = 80.0;
      public double edgeMargin = 24.0;
      public int spotTries = 24;
      public int minPlayersInSquare = 1;
      public boolean removeWhenIdle = true;
      public double leashRadius = 22.0;
      public double roamMeters = 20.0;
      public int roamSeconds = 20;
      public double detectRadius = 60.0;
      public double shootRange = 48.0;
      public double dormantRange = 112.0;
      public double health = 30.0;
      public double damageFactor = 0.7;
      public double maxHitDamage = 7.0;
      public double headshotMax = 1.5;
      public double spreadBase = 1.6;
      public double spreadPerBlock = 0.1;
      public double spreadMax = 4.5;
      public int reactionMinTicks = 15;
      public int reactionMaxTicks = 30;
      public int burstMin = 2;
      public int burstMax = 4;
      public int pauseMinTicks = 20;
      public int pauseMaxTicks = 40;
      public int killDollars = 30;
      public int lootMagazinesMin = 1;
      public int lootMagazinesMax = 2;
      public double corpseMinutes = 3.0;
      public int corpseCap = 24;
      public List<String> guns = new ArrayList<>(List.of("maxstuff:ak74", "maxstuff:aks74u", "tacz:ak47", "tacz:m16a4", "tacz:m4a1"));
      public int idleGraceSeconds = 60;
      public boolean ragdollCorpse = true;
   }

   private record Corpse(UUID id, long deathAt) {
   }

   static final class Squad {
      private final ServerLevel level;
      private final double[] area;
      private final List<SquareBotEntity> men = new ArrayList<>();
      private double x;
      private double y;
      private double z;
      private long nextMoveAt;

      Squad(ServerLevel var1, String var2, Vec3 var3) {
         this.level = var1;
         double[] var4 = var2 != null && !var2.isEmpty() ? SquareBots.areaOf(var2) : null;
         this.area = var4 != null ? var4 : new double[]{var3.x - 80.0, var3.z - 80.0, var3.x + 80.0, var3.z + 80.0};
         this.x = var3.x;
         this.y = var3.y;
         this.z = var3.z;
         this.nextMoveAt = var1.getGameTime() + 200L;
      }

      boolean takes(SquareBotEntity var1) {
         if (var1 == null) {
            return false;
         } else {
            var1.join(this);
            this.men.add(var1);
            return true;
         }
      }
   }

   public record Wave(int spawned, boolean full, String text) {
   }
}
