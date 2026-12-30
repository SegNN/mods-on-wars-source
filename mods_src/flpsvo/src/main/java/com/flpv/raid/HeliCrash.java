package com.flpv.raid;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.Zone;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVAttachmentTree;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.economy.FLPVResearch;
import com.flpv.ivf.IvfFleet;
import com.flpv.medical.FLPVMedicine;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVFieldFires;
import com.flpv.server.FLPVMapRollback;
import com.flpv.server.FLPVWipeLaunch;
import com.flpv.server.FLPVZones;
import com.flpv.supplier.FLPVGrid;
import com.flpv.supplier.FLPVSupplier;
import com.fpsvo.campaign.SvoPhases;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tacz.guns.api.TimelessAPI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HeliCrash {
   static final String CRASH = "#crash";
   private static final int PLACES = 60;
   private static final int LAND_TICKS = 200;
   private static final long SITE_MAX_MS = 4500000L;
   private static final long RETRY_MS = 600000L;
   private static final TicketType<ChunkPos> TICKET = TicketType.create("flpv_heli_crash", Comparator.comparingLong(ChunkPos::toLong), 200);
   private static HeliCrash.Config config;
   private static HeliCrash.State state;
   private static HeliCrash.Step step = HeliCrash.Step.IDLE;
   private static int ticks;
   private static int waited;
   private static int placesLeft;
   private static int flight = -1;
   private static int lastPhase;
   private static int flightTicks;
   private static double[] place;
   private static double dirX;
   private static double dirZ;
   private static Vec3 hit;
   private static boolean forced;
   private static final List<SquareBotEntity> BOTS = new ArrayList<>();
   private static int emptySeconds;

   private static List<HeliCrash.Loot> startLoot() {
      ArrayList var0 = new ArrayList();
      var0.add(new HeliCrash.Loot("fracturepoint:ceramic_plate_level_iv", 2, 4, 1.0));
      var0.add(new HeliCrash.Loot("fracturepoint:composite_plate_level_iv", 1, 2, 0.6));
      var0.add(new HeliCrash.Loot("flpv:kit_vest_6b45", 1, 1, 0.3));
      var0.add(new HeliCrash.Loot("flpv:kit_vest_iotv", 1, 1, 0.3));
      var0.add(new HeliCrash.Loot("ivf:rpg29", 1, 1, 0.35));
      var0.add(new HeliCrash.Loot("ivf:launcher:pg29v", 1, 3, 0.6));
      var0.add(new HeliCrash.Loot("fullfud:fpv_drone", 1, 2, 0.5));
      var0.add(new HeliCrash.Loot("fullfud:fpv_controller", 1, 1, 0.3));
      var0.add(new HeliCrash.Loot("tacz:scope_mk5hd", 1, 1, 0.4));
      var0.add(new HeliCrash.Loot("tacz:muzzle_silencer_phantom_s1", 1, 1, 0.4));
      var0.add(new HeliCrash.Loot("flpv:bandage", 8, 16, 1.0));
      var0.add(new HeliCrash.Loot("flpv:medkit", 1, 2, 1.0));
      var0.add(new HeliCrash.Loot("flpv:cigarette", 40, 80, 1.0));
      return var0;
   }

   private HeliCrash() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("heli_crash.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("heli_crash_state.json");
   }

   public static synchronized HeliCrash.Config config() {
      if (config == null) {
         HeliCrash.Config var0 = FLPVJson.read(file(), HeliCrash.Config.class);
         if (var0 == null) {
            var0 = new HeliCrash.Config();
            FLPVJson.write(file(), var0, true);
         }

         if (var0.loot == null) {
            var0.loot = startLoot();
         }

         if (var0.version < 2) {
            for (HeliCrash.Loot var2 : var0.loot) {
               if (var2 != null && var2.id != null) {
                  String var3 = var2.id;

                  var2.id = switch (var3) {
                     case "fracturepoint:elite_frontline_russian_armor_chestplate" -> "flpv:kit_vest_6b45";
                     case "fracturepoint:elite_frontline_nato_armor_chestplate" -> "flpv:kit_vest_iotv";
                     case "ivf:launcher:rpg29" -> "ivf:rpg29";
                     default -> var2.id;
                  };
               }
            }

            var0.version = 2;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 3) {
            boolean var5 = false;

            for (HeliCrash.Loot var7 : var0.loot) {
               if (var7 != null) {
                  var5 |= "marbledsfirstaid:bandages".equals(var7.id);
                  var7.id = FLPVMedicine.modernId(var7.id);
               }
            }

            if (var5) {
               var0.loot.add(new HeliCrash.Loot("flpv:medkit", 1, 2, 1.0));
            }

            var0.version = 3;
            FLPVJson.write(file(), var0, true);
         }

         config = var0;
      }

      return config;
   }

   private static synchronized HeliCrash.State st() {
      if (state == null) {
         HeliCrash.State var0 = FLPVJson.read(stateFile(), HeliCrash.State.class);
         state = var0 == null ? new HeliCrash.State() : var0;
         if (state.site) {
            step = HeliCrash.Step.SITE;
         }
      }

      return state;
   }

   private static void save() {
      FLPVJson.write(stateFile(), st(), true);
   }

   private static void plan(long var0) {
      HeliCrash.Config var2 = config();
      int var3 = Math.max(5, Math.min(var2.everyMinMinutes, var2.everyMaxMinutes));
      int var4 = Math.max(var3, Math.max(var2.everyMinMinutes, var2.everyMaxMinutes));
      st().nextMs = var0 + (var3 + new Random().nextInt(var4 - var3 + 1)) * 60000L;
      save();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && !(var1 instanceof GameTestServer)) {
            ticks++;
            if (step != HeliCrash.Step.IDLE || state == null || ticks % 100 == 0) {
               try {
                  tick(var1, System.currentTimeMillis());
               } catch (Throwable var3) {
                  FLPV.LOGGER.warn("Heli crash: {}", var3.toString(), var3);
                  abort(System.currentTimeMillis());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent var0) {
      step = HeliCrash.Step.IDLE;
      state = null;
      config = null;
      BOTS.clear();
      flight = -1;
   }

   private static synchronized void abort(long var0) {
      if (flight > 0) {
         IvfFleet.stopCrashFlight(flight);
      }

      flight = -1;
      forced = false;
      step = st().site ? HeliCrash.Step.SITE : HeliCrash.Step.IDLE;
      st().nextMs = var0 + 600000L;
      save();
   }

   private static synchronized void tick(MinecraftServer var0, long var1) {
      ServerLevel var3 = var0.overworld();
      HeliCrash.State var4 = st();
      switch (step) {
         case IDLE:
            HeliCrash.Config var5 = config();
            if (!var5.enabled) {
               return;
            }

            if (var4.nextMs <= 0L) {
               plan(var1);
               return;
            }

            if (var1 < var4.nextMs || var0.getPlayerList().getPlayerCount() < var5.minPlayers || FLPVWipeLaunch.beforeStart()) {
               return;
            }

            begin(false);
            break;
         case SEARCH:
            search(var3, var1);
            break;
         case FLIGHT:
            if (ticks % 5 == 0) {
               follow(var0, var3, var1);
            }
            break;
         case SETTLE:
            if (++waited >= 120) {
               build(var0, var3, var1);
            }
            break;
         case SITE:
            if (ticks % 20 == 0) {
               guard(var0, var3, var1);
            }
      }
   }

   private static void begin(boolean var0) {
      forced = var0;
      place = null;
      placesLeft = 60;
      step = HeliCrash.Step.SEARCH;
   }

   private static void search(ServerLevel var0, long var1) {
      if (place == null) {
         if (placesLeft-- <= 0) {
            FLPV.LOGGER.info("Heli crash: no place found, again in 10 minutes");
            abort(var1);
         } else {
            double[] var17 = candidate(var0);
            if (var17 != null) {
               place = var17;
               waited = 0;
               ChunkPos var4 = new ChunkPos((int)var17[0] >> 4, (int)var17[1] >> 4);
               var0.getChunkSource().addRegionTicket(TICKET, var4, 2, var4);
            }
         }
      } else if (!landLoaded(var0, place[0], place[1], 1)) {
         if (++waited > 200) {
            place = null;
         }
      } else {
         double var3 = field(var0, (int)place[0], (int)place[1], placesLeft < 40 ? 12 : 4);
         if (!Double.isNaN(var3) && !SquareBots.noPlace(var0, place[0], var3, place[1])) {
            HeliCrash.Config var5 = config();
            double var6 = Math.max(250, var5.flightDistance);
            double var8 = var0.getRandom().nextDouble() * Math.PI * 2.0;

            for (int var10 = 0; var10 < 12; var10++) {
               double var11 = var8 + var10 * Math.PI / 6.0;
               double var13 = place[0] - Math.cos(var11) * var6;
               double var15 = place[1] - Math.sin(var11) * var6;
               if (FLPVGrid.inside(var13, var15) && var0.getWorldBorder().isWithinBounds(var13, var15)) {
                  flight = IvfFleet.crashFlight(var0, var13, var15, place[0], place[1], var5.height, var5.speed);
                  if (flight <= 0) {
                     FLPV.LOGGER.warn("Heli crash: IVF on the server has no crash flight (API 22 is needed), the event is put off");
                     abort(var1);
                     return;
                  }

                  dirX = Math.cos(var11);
                  dirZ = Math.sin(var11);
                  lastPhase = 0;
                  flightTicks = 0;
                  hit = null;
                  step = HeliCrash.Step.FLIGHT;
                  FLPV.LOGGER.info("Heli crash: a Mi-8 goes from {} {} to {} {}", new Object[]{(int)var13, (int)var15, (int)place[0], (int)place[1]});
                  return;
               }
            }

            place = null;
         } else {
            place = null;
         }
      }
   }

   private static double[] candidate(ServerLevel var0) {
      HeliCrash.Config var1 = config();
      FLPVGrid.Cell var2 = FLPVGrid.randomIn(var1.from, var1.to);
      if (var2 == null) {
         var2 = FLPVGrid.randomIn("A1", "Z99");
      }

      if (var2 == null) {
         return null;
      } else {
         double[] var3 = FLPVGrid.area(var2);
         RandomSource var4 = var0.getRandom();
         double var5 = Math.floor(var3[0] + 32.0 + var4.nextDouble() * Math.max(1.0, var3[2] - var3[0] - 64.0)) + 0.5;
         double var7 = Math.floor(var3[1] + 32.0 + var4.nextDouble() * Math.max(1.0, var3[3] - var3[1] - 64.0)) + 0.5;
         String var9 = var0.dimension().location().toString();
         double var10 = Math.max(16, var1.zoneMargin);

         for (Zone var13 : FLPVZones.all()) {
            if (var13 != null
               && var9.equals(var13.dimension)
               && var5 >= var13.minX - var10
               && var5 <= var13.maxX + var10
               && var7 >= var13.minZ - var10
               && var7 <= var13.maxZ + var10) {
               return null;
            }
         }

         if (FLPVCapture.inAnyPoint(var5, var7)) {
            return null;
         } else {
            double var16 = forced ? 25.0 : Math.max(20, var1.playerDistance);

            for (ServerPlayer var15 : var0.players()) {
               if (!var15.isSpectator() && var15.distanceToSqr(var5, var15.getY(), var7) < var16 * var16) {
                  return null;
               }
            }

            return new double[]{var5, var7};
         }
      }
   }

   private static boolean landLoaded(ServerLevel var0, double var1, double var3, int var5) {
      int var6 = (int)Math.floor(var1) >> 4;
      int var7 = (int)Math.floor(var3) >> 4;

      for (int var8 = -var5; var8 <= var5; var8++) {
         for (int var9 = -var5; var9 <= var5; var9++) {
            if (var0.getChunkSource().getChunkNow(var6 + var8, var7 + var9) == null) {
               return false;
            }
         }
      }

      return true;
   }

   private static double field(ServerLevel var0, int var1, int var2, int var3) {
      int var4 = var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var1, var2) - 1;
      int var5 = 0;

      for (byte var6 = -12; var6 <= 12; var6 += 4) {
         for (byte var7 = -12; var7 <= 12; var7 += 4) {
            int var8 = var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var1 + var6, var2 + var7) - 1;
            BlockPos var9 = new BlockPos(var1 + var6, var8, var2 + var7);
            BlockState var10 = var0.getBlockState(var9);
            boolean var11 = Math.abs(var8 - var4) <= 4
               && var0.getHeight(Types.MOTION_BLOCKING, var1 + var6, var2 + var7) - 1 - var8 <= 3
               && var0.getFluidState(var9).isEmpty()
               && (FLPVFieldFires.naturalGround(var10) || var10.is(Blocks.FARMLAND));
            if (!var11) {
               var5++;
               if (var5 > var3 || Math.abs((int)var6) <= 4 && Math.abs((int)var7) <= 4) {
                  return Double.NaN;
               }
            }
         }
      }

      return var4 + 1;
   }

   private static void follow(MinecraftServer var0, ServerLevel var1, long var2) {
      double[] var4 = IvfFleet.crashFlightState(flight);
      flightTicks += 5;
      if (var4 != null && var4.length >= 4 && !(var4[0] >= 5.0) && flightTicks <= 3600) {
         int var5 = (int)var4[0];
         if (var5 != lastPhase) {
            String var6 = FLPVGrid.inside(var4[1], var4[3]) ? FLPVGrid.cellAt(var4[1], var4[3]).code() : "?";
            if (var5 >= 1 && lastPhase < 1) {
               say(var0, "§6[Эфир] §fГрузовой Ми-8 идёт над квадратом §e" + var6 + "§f курсом на §e" + FLPVGrid.cellAt(place[0], place[1]).code() + "§f.");
            }

            if (var5 >= 2 && lastPhase < 2) {
               say(var0, "§c[Эфир] §fБорт Ми-8 горит и теряет высоту! Падает в квадрате §e" + FLPVGrid.cellAt(place[0], place[1]).code() + "§f.");
            }

            lastPhase = var5;
            if (var5 == 4) {
               hit = new Vec3(var4[1], var4[2], var4[3]);
               waited = 0;
               step = HeliCrash.Step.SETTLE;
            }
         }
      } else {
         FLPV.LOGGER.info("Heli crash: the flight did not come to its end ({})", var4 == null ? "lost" : "phase " + (int)var4[0]);
         abort(var2);
      }
   }

   private static void say(MinecraftServer var0, String var1) {
      var0.getPlayerList().broadcastSystemMessage(Component.literal(var1), false);
   }

   private static void build(MinecraftServer var0, ServerLevel var1, long var2) {
      Entity var4 = IvfFleet.crashFlightEntity(flight);
      Vec3 var5 = var4 != null && !var4.isRemoved() ? var4.position() : hit;
      flight = -1;
      if (!landLoaded(var1, var5.x, var5.z, 1)) {
         abort(var2);
      } else {
         RandomSource var6 = var1.getRandom();
         HeliCrash.Config var7 = config();
         double var8 = var1.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var5.x), (int)Math.floor(var5.z));
         boolean var10 = !SquareBots.noPlace(var1, var5.x, var8, var5.z);
         if (var10 && var7.scorch) {
            scorch(var1, var5, var6);
         }

         int var11 = Math.max(0, var7.fireMinutes) * 60;
         if (var11 > 0) {
            IvfFleet.startFire(var1, var5.x - dirX * 2.5, var8, var5.z - dirZ * 2.5, 2, var11, false);

            for (int var12 = 0; var12 < 2; var12++) {
               double var13 = var6.nextDouble() * Math.PI * 2.0;
               double var15 = 11.0 + var6.nextDouble() * 3.0;
               Vec3 var17 = stand(var1, var5.x + Math.cos(var13) * var15, var5.z + Math.sin(var13) * var15);
               if (var17 != null) {
                  IvfFleet.startFire(var1, var17.x, var17.y, var17.z, 1, var11 * 2 / 3, true);
               }
            }
         }

         Vec3 var20 = null;

         for (int var21 = 0; var21 < 40 && var20 == null; var21++) {
            double var14 = var21 % 2 == 0 ? 1.0 : -1.0;
            double var16 = 7.0 + var6.nextDouble() * 3.0 + var21 * 0.1;
            double var18 = 2.0 + var6.nextDouble() * 7.0;
            var20 = stand(var1, var5.x - dirZ * var16 * var14 + dirX * var18, var5.z + dirX * var16 * var14 + dirZ * var18);
            if (var20 != null && Math.abs(var20.y - var8) > 4.0) {
               var20 = null;
            }
         }

         int var22 = var20 == null ? 0 : FLPVSupplier.makeCrashCrate(var0, var1, var20.add(0.0, 0.3, 0.0), goods(new Random()));
         if (var22 <= 0) {
            FLPV.LOGGER.warn("Heli crash: the crate could not be put at {} {} {}", new Object[]{(int)var5.x, (int)var5.y, (int)var5.z});
            abort(var2);
         } else {
            int var23 = Math.max(0, Math.min(var7.botsMin, var7.botsMax));
            int var24 = Math.max(var23, Math.max(var7.botsMin, var7.botsMax));
            HeliCrash.State var25 = st();
            var25.site = true;
            var25.siteMs = var2;
            var25.x = var5.x;
            var25.y = var8;
            var25.z = var5.z;
            var25.crateX = var20.x;
            var25.crateY = var20.y;
            var25.crateZ = var20.z;
            var25.order = var22;
            var25.botsLeft = var23 + var6.nextInt(var24 - var23 + 1);
            BOTS.clear();
            emptySeconds = 0;
            step = HeliCrash.Step.SITE;
            plan(var2);
            FLPV.LOGGER
               .info(
                  "Heli crash: the wreck lies at {} {} {}, crate (order {}) at {} {} {}, {} raiders",
                  new Object[]{
                     (int)var5.x,
                     (int)var5.y,
                     (int)var5.z,
                     var22,
                     (int)var20.x,
                     (int)var20.y,
                     (int)var20.z,
                     var25.botsLeft
                  }
               );
         }
      }
   }

   private static Vec3 stand(ServerLevel var0, double var1, double var3) {
      LevelChunk var5 = var0.getChunkSource().getChunkNow((int)Math.floor(var1) >> 4, (int)Math.floor(var3) >> 4);
      if (var5 == null) {
         return null;
      } else {
         double var6 = SquareBots.ground(var0, var5, var1, var3);
         return Double.isNaN(var6) ? null : new Vec3(var1, var6, var3);
      }
   }

   private static void set(ServerLevel var0, BlockPos var1, BlockState var2) {
      BlockState var3 = var0.getBlockState(var1);
      if (var3 != var2) {
         FLPVMapRollback.remember(var0, var1, var3);
         var0.setBlock(var1, var2, 18);
      }
   }

   private static void scorch(ServerLevel var0, Vec3 var1, RandomSource var2) {
      int var3 = (int)Math.floor(var1.x);
      int var4 = (int)Math.floor(var1.z);
      Vec3 var5 = hit == null ? var1 : hit;
      double var6 = Math.min(26.0, Math.max(10.0, Math.hypot(var1.x - var5.x, var1.z - var5.z) + 8.0));
      byte var8 = 28;
      MutableBlockPos var9 = new MutableBlockPos();

      for (int var10 = -var8; var10 <= var8; var10++) {
         for (int var11 = -var8; var11 <= var8; var11++) {
            double var12 = Math.sqrt(var10 * var10 + var11 * var11);
            double var14 = -(var10 * dirX + var11 * dirZ);
            double var16 = Math.abs(var10 * -dirZ + var11 * dirX);
            boolean var18 = var14 > 7.0 && var14 < var6 && var16 < 1.6 + 0.5 * Math.sin(var14 * 0.9);
            boolean var19 = var14 > 5.0 && var14 < var6 + 2.0 && var16 < 3.4 && var2.nextInt(100) < 55;
            double var20 = var12 - var2.nextDouble() * 2.5;
            if (!(var20 > 11.0) || var18 || var19) {
               int var22 = var3 + var10;
               int var23 = var4 + var11;
               LevelChunk var24 = var0.getChunkSource().getChunkNow(var22 >> 4, var23 >> 4);
               if (var24 != null) {
                  int var25 = var24.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var22 & 15, var23 & 15);
                  BlockState var26 = var24.getBlockState(var9.set(var22, var25, var23));
                  if (!(Math.abs(var25 - var1.y) > 8.0) && FLPVFieldFires.naturalGround(var26)) {
                     for (int var27 = 2; var27 >= 1; var27--) {
                        BlockPos var28 = new BlockPos(var22, var25 + var27, var23);
                        BlockState var29 = var24.getBlockState(var28);
                        if (!var29.isAir() && var29.getFluidState().isEmpty() && var29.getCollisionShape(var0, var28).isEmpty() || var29.is(Blocks.SNOW)) {
                           set(var0, var28, Blocks.AIR.defaultBlockState());
                        }
                     }

                     BlockPos var38 = new BlockPos(var22, var25, var23);
                     int var39 = var2.nextInt(100);
                     if (var18) {
                        BlockPos var40 = var38.below();
                        if (FLPVFieldFires.naturalGround(var0.getBlockState(var40))) {
                           set(var0, var40, (var39 < 60 ? Blocks.COARSE_DIRT : (var39 < 85 ? Blocks.ROOTED_DIRT : Blocks.COAL_BLOCK)).defaultBlockState());
                           set(var0, var38, Blocks.AIR.defaultBlockState());
                        }
                     } else if (var20 <= 5.0) {
                        set(
                           var0,
                           var38,
                           (var39 < 42 ? Blocks.COAL_BLOCK : (var39 < 70 ? Blocks.BLACKSTONE : (var39 < 92 ? Blocks.COARSE_DIRT : Blocks.MAGMA_BLOCK))).defaultBlockState()
                        );
                     } else if (var20 <= 8.5) {
                        set(
                           var0,
                           var38,
                           (var39 < 18 ? Blocks.COAL_BLOCK : (var39 < 36 ? Blocks.BLACKSTONE : (var39 < 85 ? Blocks.COARSE_DIRT : Blocks.TUFF))).defaultBlockState()
                        );
                     } else if (var39 < 70) {
                        set(var0, var38, (var39 < 55 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState());
                     }
                  }
               }
            }
         }
      }

      Block[] var30 = new Block[]{
         Blocks.IRON_TRAPDOOR, Blocks.IRON_BARS, Blocks.IRON_TRAPDOOR, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE, Blocks.CHAIN, Blocks.IRON_BARS, Blocks.STONE_BUTTON, Blocks.IRON_TRAPDOOR
      };

      for (Block var33 : var30) {
         double var15 = var2.nextDouble() * Math.PI * 2.0;
         double var17 = 10.0 + var2.nextDouble() * 9.0;
         Vec3 var34 = stand(var0, var1.x + Math.cos(var15) * var17, var1.z + Math.sin(var15) * var17);
         if (var34 != null) {
            BlockPos var35 = BlockPos.containing(var34.x, var34.y + 0.01, var34.z);
            BlockState var21 = var0.getBlockState(var35.below());
            BlockState var36 = var0.getBlockState(var35);
            if (FLPVFieldFires.naturalGround(var21) && (var36.isAir() || var36.is(Blocks.SNOW))) {
               BlockState var37 = var33 == Blocks.STONE_BUTTON
                  ? (BlockState)var33.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                  : var33.defaultBlockState();
               set(var0, var35, var37);
            }
         }
      }
   }

   private static FLPVFactoryCatalog.Entry line(String var0) {
      FLPVFactoryCatalog.Entry var1 = FLPVFactoryCatalog.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         for (FLPVFactoryCatalog.Entry var3 : FLPVFactoryCatalog.all()) {
            if (!"VEHICLE".equals(var3.category)
               && ("ATTACHMENT".equals(var3.category) ? var0.equals(FLPVAttachmentTree.idOf(var3.nbt)) : var0.equals(var3.itemId))) {
               return var3;
            }
         }

         return null;
      }
   }

   private static boolean early(FLPVFactoryCatalog.Entry var0) {
      try {
         return SvoPhases.blocked(FLPVResearch.nodeOf(var0)) != null;
      } catch (Throwable var2) {
         return false;
      }
   }

   private static void put(List<ItemStack> var0, ItemStack var1, int var2) {
      if (var1 != null && !var1.isEmpty()) {
         int var3 = var2;

         while (var3 > 0) {
            ItemStack var4 = var1.copy();
            var4.setCount(Math.min(var3, var4.getMaxStackSize()));
            var3 -= var4.getCount();
            var0.add(var4);
         }
      }
   }

   static List<ItemStack> goods(Random var0) {
      HeliCrash.Config var1 = config();
      ArrayList var2 = new ArrayList();
      ArrayList var3 = new ArrayList();

      for (FLPVArsenal.Gun var5 : FLPVArsenal.GUNS) {
         if (var5.tier() >= var1.gunTierMin && var5.tier() <= var1.gunTierMax) {
            ResourceLocation var6 = ResourceLocation.tryParse(var5.gunId());
            if (var6 != null && !TimelessAPI.getCommonGunIndex(var6).isEmpty() && !early(FLPVArsenal.factoryEntry(var5))) {
               var3.add(var5);
            }
         }
      }

      Collections.shuffle(var3, var0);
      int var12 = Math.max(0, var1.gunsMin) + (var1.gunsMax > var1.gunsMin ? var0.nextInt(var1.gunsMax - var1.gunsMin + 1) : 0);
      ArrayList<String> var13 = new ArrayList<>();

      for (int var14 = 0; var14 < var12 && var14 < var3.size(); var14++) {
         FLPVArsenal.Gun var7 = (FLPVArsenal.Gun)var3.get(var14);
         ItemStack var8 = FLPVFactoryCatalog.buildStack(FLPVArsenal.factoryEntry(var7), 1);
         if (!var8.isEmpty()) {
            var8.setCount(1);
            var2.add(var8);
            if (!var13.contains(var7.ammo())) {
               var13.add(var7.ammo());
            }
         }
      }

      for (String var17 : var13) {
         put(
            var2,
            FLPVFactoryCatalog.buildStack(FLPVArsenal.ammoEntry(var17, var17), 1),
            Math.max(1, var1.ammoMin) + (var1.ammoMax > var1.ammoMin ? var0.nextInt(var1.ammoMax - var1.ammoMin + 1) : 0)
         );
      }

      for (HeliCrash.Loot var18 : var1.loot) {
         if (var18 != null && var18.id != null && !var18.id.isBlank() && !(var0.nextDouble() >= var18.chance) && !FLPVFractureArmor.gone(var18.id)) {
            FLPVFactoryCatalog.Entry var19 = line(var18.id);
            if (var19 == null || !early(var19)) {
               ItemStack var9 = var19 == null ? ItemStack.EMPTY : FLPVFactoryCatalog.buildStack(var19, 1);
               if (var9.isEmpty()) {
                  ResourceLocation var10 = ResourceLocation.tryParse(var18.id);
                  if (var10 == null || !BuiltInRegistries.ITEM.containsKey(var10)) {
                     continue;
                  }

                  var9 = ((Item)BuiltInRegistries.ITEM.get(var10)).getDefaultInstance();
               }

               int var20 = Math.max(1, Math.min(var18.min, var18.max));
               int var11 = Math.max(var20, Math.max(var18.min, var18.max));
               put(var2, var9, var20 + var0.nextInt(var11 - var20 + 1));
            }
         }
      }

      return var2;
   }

   private static void guard(MinecraftServer var0, ServerLevel var1, long var2) {
      HeliCrash.State var4 = st();

      for (int var5 = BOTS.size() - 1; var5 >= 0; var5--) {
         SquareBotEntity var6 = BOTS.get(var5);
         if (!var6.isCorpse() && (!var6.isRemoved() || var6.getRemovalReason() != RemovalReason.KILLED)) {
            if (var6.isRemoved()) {
               BOTS.remove(var5);
            }
         } else {
            BOTS.remove(var5);
            var4.botsLeft = Math.max(0, var4.botsLeft - 1);
            save();
         }
      }

      boolean var15 = FLPVSupplier.convoyCrateState(var4.order) == 1;
      boolean var16 = var1.getNearestPlayer(var4.x, var4.y, var4.z, Math.max(64, config().botsWakeRange), var0x -> !var0x.isSpectator()) != null;
      if (!var15) {
         emptySeconds++;
      } else {
         emptySeconds = 0;
      }

      if ((var15 || emptySeconds <= 30 || var16 && var4.botsLeft != 0 && emptySeconds <= 600) && (var2 - var4.siteMs <= 4500000L || var16)) {
         if (var16
            && var15
            && BOTS.size() < var4.botsLeft
            && landLoaded(var1, var4.crateX, var4.crateZ, 1)
            && var1.isPositionEntityTicking(BlockPos.containing(var4.crateX, 64.0, var4.crateZ))) {
            RandomSource var7 = var1.getRandom();

            for (int var8 = 0; var8 < 40 && BOTS.size() < var4.botsLeft; var8++) {
               double var9 = var7.nextDouble() * Math.PI * 2.0;
               double var11 = 3.0 + var7.nextDouble() * 11.0;
               Vec3 var13 = stand(var1, var4.crateX + Math.cos(var9) * var11, var4.crateZ + Math.sin(var9) * var11);
               if (var13 != null && !(Math.abs(var13.y - var4.crateY) > 4.0)) {
                  SquareBotEntity var14 = SquareBots.spawnOne(var1, var13, new Vec3(var4.crateX, var4.crateY, var4.crateZ), "#crash", true);
                  if (var14 != null) {
                     BOTS.add(var14);
                  }
               }
            }
         }
      } else {
         end();
      }
   }

   private static void end() {
      for (SquareBotEntity var1 : BOTS) {
         if (!var1.isRemoved() && !var1.isCorpse()) {
            var1.discard();
         }
      }

      BOTS.clear();
      st().site = false;
      save();
      step = HeliCrash.Step.IDLE;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "helicrash"
                                    )
                                    .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                                 .then(Commands.literal("now").executes(var0x -> now((CommandSourceStack)var0x.getSource()))))
                              .then(Commands.literal("stop").executes(var0x -> stop((CommandSourceStack)var0x.getSource()))))
                           .then(Commands.literal("on").executes(var0x -> enable((CommandSourceStack)var0x.getSource(), true))))
                        .then(Commands.literal("off").executes(var0x -> enable((CommandSourceStack)var0x.getSource(), false))))
                     .then(Commands.literal("reload").executes(var0x -> {
                        synchronized (HeliCrash.class) {
                           config = null;
                           config();
                        }

                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Ми-8] §fconfig/flpv/heli_crash.json перечитан."), true);
                        return 1;
                     }))
               )
         );
   }

   private static synchronized int now(CommandSourceStack var0) {
      HeliCrash.State var1 = st();
      if (step != HeliCrash.Step.IDLE && step != HeliCrash.Step.SITE) {
         var0.sendFailure(Component.literal("[Ми-8] Вертолёт уже в пути: " + name() + "."));
         return 0;
      } else {
         if (var1.site) {
            end();
         }

         begin(true);
         var0.sendSuccess(() -> Component.literal("§6[Ми-8] §fИщу поле; вертолёт взлетит через несколько секунд. Где он — §e/fp helicrash§f."), true);
         return 1;
      }
   }

   private static synchronized int stop(CommandSourceStack var0) {
      st();
      if (flight > 0) {
         IvfFleet.stopCrashFlight(flight);
      }

      flight = -1;
      if (st().site && st().order > 0 && FLPVSupplier.convoyCrateFree(st().order)) {
         FLPVSupplier.removeConvoyCrate(var0.getServer(), st().order);
      }

      end();
      plan(System.currentTimeMillis());
      var0.sendSuccess(() -> Component.literal("§6[Ми-8] §fСобытие снято: вертолёт в воздухе, охрана и нетронутый ящик убраны."), true);
      return 1;
   }

   private static synchronized int enable(CommandSourceStack var0, boolean var1) {
      config().enabled = var1;
      FLPVJson.write(file(), config(), true);
      if (var1 && st().nextMs <= 0L) {
         plan(System.currentTimeMillis());
      }

      var0.sendSuccess(() -> Component.literal("§6[Ми-8] §fПадение вертолёта по расписанию: " + (var1 ? "§aвключено" : "§cвыключено") + "§f."), true);
      return 1;
   }

   private static String name() {
      return switch (step) {
         case IDLE -> "ждёт срока";
         case SEARCH -> "ищет поле";
         case FLIGHT -> "летит";
         case SETTLE -> "упал";
         case SITE -> "лежит, груз на месте падения";
      };
   }

   private static synchronized int status(CommandSourceStack var0) {
      HeliCrash.State var1 = st();
      HeliCrash.Config var2 = config();
      StringBuilder var3 = new StringBuilder(
         "§6[Ми-8] §fПадение вертолёта: "
            + (var2.enabled ? "§aвкл" : "§cвыкл")
            + "§f, раз в "
            + var2.everyMinMinutes
            + "-"
            + var2.everyMaxMinutes
            + " мин, от "
            + var2.minPlayers
            + " игроков, квадраты "
            + var2.from
            + "-"
            + var2.to
            + ". Сейчас: §e"
            + name()
            + "§f."
      );
      if (step == HeliCrash.Step.FLIGHT) {
         double[] var4 = IvfFleet.crashFlightState(flight);
         if (var4 != null && var4.length > 3) {
            var3.append("\n§fБорт: ")
               .append((int)var4[1])
               .append(" ")
               .append((int)var4[2])
               .append(" ")
               .append((int)var4[3])
               .append(", упадёт у ")
               .append((int)place[0])
               .append(" ")
               .append((int)place[1]);
         }
      }

      if (var1.site) {
         var3.append("\n§fОбломки: ")
            .append((int)var1.x)
            .append(" ")
            .append((int)var1.y)
            .append(" ")
            .append((int)var1.z)
            .append(", охраны осталось ")
            .append(var1.botsLeft)
            .append(", ящик №")
            .append(var1.order);
      }

      if (var2.enabled && step == HeliCrash.Step.IDLE) {
         long var6 = var1.nextMs - System.currentTimeMillis();
         var3.append("\n§fСледующий: ").append(var6 <= 0L ? "как наберётся игроков" : "через " + (var6 + 59999L) / 60000L + " мин");
      }

      var3.append("\n§7/fp helicrash now | stop | on | off | reload; настройки: config/flpv/heli_crash.json");
      var0.sendSuccess(() -> Component.literal(var3.toString()), false);
      return 1;
   }

   public static final class Config {
      public int version = 3;
      public boolean enabled = true;
      public int everyMinMinutes = 150;
      public int everyMaxMinutes = 270;
      public int minPlayers = 8;
      public String from = "B3";
      public String to = "G6";
      public int flightDistance = 700;
      public int height = 60;
      public int speed = 38;
      public int zoneMargin = 60;
      public int playerDistance = 70;
      public int botsMin = 5;
      public int botsMax = 8;
      public int botsWakeRange = 140;
      public boolean scorch = true;
      public int fireMinutes = 25;
      public int gunsMin = 2;
      public int gunsMax = 3;
      public int gunTierMin = 4;
      public int gunTierMax = 6;
      public int ammoMin = 90;
      public int ammoMax = 180;
      public List<HeliCrash.Loot> loot = HeliCrash.startLoot();
   }

   public static final class Loot {
      public String id = "";
      public int min = 1;
      public int max = 1;
      public double chance = 1.0;

      public Loot() {
      }

      Loot(String var1, int var2, int var3, double var4) {
         this.id = var1;
         this.min = var2;
         this.max = var3;
         this.chance = var4;
      }
   }

   static final class State {
      long nextMs;
      boolean site;
      double x;
      double y;
      double z;
      double crateX;
      double crateY;
      double crateZ;
      int order;
      int botsLeft;
      long siteMs;
   }

   private static enum Step {
      IDLE,
      SEARCH,
      FLIGHT,
      SETTLE,
      SITE;
   }
}
