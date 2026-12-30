package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.convoy.ConvoyRuntime;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.exam.FLPVExams;
import com.flpv.hangar.FLPVHangar;
import com.flpv.hangar.FLPVHangarLogic;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.hangar.FLPVHangarVehicles;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.haul.FLPVHaul;
import com.flpv.haul.FLPVTrucker;
import com.flpv.ivf.IvfFleet;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.lumber.LumberPieceEntity;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.ugon.FLPVUgonka;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVParking {
   private static final String TAG_DRIVER = "flpv_last_driver";
   static final int MAX_ROWS = 3;
   static final String ROW = "pk";
   private static FLPVParking.State state;
   private static final Set<UUID> GONE = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, FLPVParking.Watch> WATCH = new HashMap<>();
   private static final ConcurrentLinkedQueue<Entity> STALE = new ConcurrentLinkedQueue<>();
   private static List<Zone> places = List.of();
   private static long placesAt;
   private static long expireAt;
   private static boolean failed;

   private FLPVParking() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("parking.json");
   }

   private static synchronized FLPVParking.State state() {
      if (state == null) {
         FLPVParking.State var0 = FLPVJson.read(file(), FLPVParking.State.class);
         state = var0 == null ? new FLPVParking.State() : var0;
         if (state.config == null) {
            state.config = new FLPVParking.Config();
         }

         if (state.config.zones == null) {
            state.config.zones = (new FLPVParking.Config()).zones;
         }

         if (state.cars == null) {
            state.cars = new ArrayList<>();
         }

         if (state.gone == null) {
            state.gone = new HashMap<>();
         }

         state.config.version = 1;
         long var1 = System.currentTimeMillis() - 259200000L;
         state.gone.values().removeIf(var2 -> var2 == null || var2 < var1);
         GONE.clear();

         for (String var4 : state.gone.keySet()) {
            UUID var5 = uuid(var4);
            if (var5 != null) {
               GONE.add(var5);
            }
         }
      }

      return state;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), state(), true);
   }

   private static UUID uuid(String var0) {
      try {
         return var0 != null && !var0.isEmpty() ? UUID.fromString(var0) : null;
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   public static FLPVParking.Config config() {
      return state().config;
   }

   static void set(int var0, double var1) {
      FLPVParking.Config var3 = config();
      var3.enabled = var0 > 0;
      if (var0 > 0) {
         var3.emptySeconds = var0;
      }

      if (var1 >= 0.0) {
         var3.around = var1;
      }

      placesAt = 0L;
      WATCH.clear();
      save();
   }

   public static synchronized void resetForTests(boolean var0) {
      if (var0) {
         state = new FLPVParking.State();
      } else {
         state = null;
      }

      GONE.clear();
      WATCH.clear();
      placesAt = 0L;
      state();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            Entity var2;
            while ((var2 = STALE.poll()) != null) {
               IvfFleet.remove(var2);
               if (!var2.isRemoved()) {
                  var2.discard();
               }
            }

            if (var1.getTickCount() % 20 == 13) {
               try {
                  look(var1, System.currentTimeMillis());
               } catch (Throwable var3) {
                  if (!failed) {
                     FLPV.LOGGER.error("[FLPV] parking failed", var3);
                  }

                  failed = true;
               }
            }
         }
      }
   }

   public static void look(MinecraftServer var0, long var1) {
      FLPVParking.Config var3 = config();
      if (var3.enabled && IvfFleet.available()) {
         if (var1 >= placesAt) {
            placesAt = var1 + 10000L;
            ArrayList var4 = new ArrayList();

            for (Zone var6 : FLPVZones.all()) {
               if (var6.type != null && var3.zones.contains(var6.type.name()) && (var3.pmcZones || var6.side == null || !var6.side.startsWith("pmc:"))) {
                  var4.add(var6);
               }
            }

            places = var4;
         }

         if (var1 >= expireAt) {
            expireAt = var1 + 60000L;
            expire(var1);
         }

         if (!places.isEmpty()) {
            for (ServerLevel var11 : var0.getAllLevels()) {
               String var12 = FLPVZones.dimension(var11);
               boolean var7 = false;

               for (Zone var9 : places) {
                  var7 |= var9.dimension == null || var9.dimension.equals(var12);
               }

               if (var7) {
                  for (Entity var14 : IvfFleet.vehicles(var11)) {
                     if (var14 != null && !var14.isRemoved()) {
                        one(var11, var12, var14, var3, var1);
                     }
                  }
               }
            }

            WATCH.values().removeIf(var2 -> var1 - var2.seen > 5000L);
         }
      }
   }

   private static Zone placeAt(String var0, double var1, double var3, double var5) {
      for (Zone var8 : places) {
         if ((var8.dimension == null || var8.dimension.equals(var0))
            && var1 >= var8.minX - var5
            && var1 <= var8.maxX + var5
            && var3 >= var8.minZ - var5
            && var3 <= var8.maxZ + var5) {
            return var8;
         }
      }

      return null;
   }

   private static void one(ServerLevel var0, String var1, Entity var2, FLPVParking.Config var3, long var4) {
      UUID var6 = var2.getUUID();
      Zone var7 = placeAt(var1, var2.getX(), var2.getZ(), var3.around);
      if (var7 == null) {
         WATCH.remove(var6);
      } else if (!var2.getPassengers().isEmpty()) {
         WATCH.remove(var6);
         if (var2.getControllingPassenger() instanceof ServerPlayer var12) {
            String var15 = var12.getUUID().toString();
            if (!var15.equals(var2.getPersistentData().getString("flpv_last_driver"))) {
               var2.getPersistentData().putString("flpv_last_driver", var15);
            }
         }
      } else {
         FLPVParking.Watch var8 = WATCH.get(var6);
         if (var8 != null && !(Math.abs(var2.getX() - var8.x) + Math.abs(var2.getZ() - var8.z) > 3.0)) {
            var8.seen = var4;
            long var13 = var8.since + var3.emptySeconds * 1000L - var4;
            if (var13 <= 30000L) {
               if (var13 > 0L) {
                  if (!var8.warned) {
                     var8.warned = true;
                     ServerPlayer var11 = var3.emptySeconds > 45 && taken(var0, var2) ? player(var0, keeperOf(var2)) : null;
                     if (var11 != null) {
                        var11.sendSystemMessage(
                           Component.literal("§e[Парковщик] Через 30 секунд заберу машину «" + nameOf(var2) + "». Сядьте в неё, если она ещё нужна.")
                        );
                     }
                  }
               } else {
                  if (!taken(var0, var2) || loaded(var0, var2) || !park(var0, var2, var7, var4)) {
                     var8.since = var4;
                     var8.warned = false;
                  }
               }
            }
         } else {
            WATCH.put(var6, new FLPVParking.Watch(var2.getX(), var2.getZ(), var4));
            ServerPlayer var9 = taken(var0, var2) ? player(var0, keeperOf(var2)) : null;
            if (var9 != null && var9.level() == var0 && var9.distanceToSqr(var2) < 4096.0) {
               var9.displayClientMessage(Component.literal("§e[Парковщик] Здесь машины не стоят: пустую заберу через " + time(var3.emptySeconds)), true);
            }
         }
      }
   }

   private static String time(int var0) {
      return var0 % 60 == 0 ? var0 / 60 + (var0 == 60 ? " минуту" : (var0 < 300 ? " минуты" : " минут")) : var0 + " с";
   }

   private static ServerPlayer player(ServerLevel var0, UUID var1) {
      return var1 == null ? null : var0.getServer().getPlayerList().getPlayer(var1);
   }

   private static boolean taken(ServerLevel var0, Entity var1) {
      if (IvfFleet.isDestroyed(var1) || IvfFleet.isExhibit(var1)) {
         return false;
      } else if (!FLPVExams.isExamVehicle(var1) && !FLPVUgonka.isUgonkaCar(var1.getUUID()) && !ConvoyRuntime.knows(var1.getUUID())) {
         FLPVHangarVehicles.Live var2 = new FLPVHangarVehicles.Live(var1, true);
         return FLPVVehicleClass.of(FLPVHangarVehicles.registryOf(var2), FLPVHangarVehicles.subOf(var2)) != FLPVVehicleClass.Kind.AIR;
      } else {
         return false;
      }
   }

   private static boolean loaded(ServerLevel var0, Entity var1) {
      int var2 = var1.getId();
      if (FLPVTrucker.cargoWanted(var2)) {
         return true;
      } else {
         for (FLPVCrateEntity var4 : FLPVHaul.crates()) {
            if (!var4.isRemoved() && var4.getVehicleId() == var2) {
               return true;
            }
         }

         return !var0.getEntitiesOfClass(LumberPieceEntity.class, var1.getBoundingBox().inflate(8.0), var1x -> var1x.isAlive() && var1x.getVehicleId() == var2).isEmpty();
      }
   }

   private static UUID keeperOf(Entity var0) {
      UUID var1 = FLPVRental.renterOf(var0);
      if (var1 != null) {
         return var1;
      } else {
         FLPVVehicleKeys.Rec var2 = FLPVVehicleKeys.recordOf(var0);
         if (var2 != null && "personal".equals(var2.source)) {
            return var2.ownerId();
         } else {
            UUID var3 = uuid(var0.getPersistentData().getString("flpv_last_driver"));
            return var3 != null ? var3 : (var2 == null ? null : var2.ownerId());
         }
      }
   }

   private static String nameOf(Entity var0) {
      String var1 = FLPVRental.renterOf(var0) == null ? "" : FLPVRental.titleOf(IvfFleet.modelId(var0));
      if (!var1.isEmpty()) {
         return var1;
      } else {
         FLPVVehicleKeys.Rec var2 = FLPVVehicleKeys.record(var0.getUUID());
         if (var2 != null && var2.name != null && !var2.name.isBlank()) {
            return var2.name;
         } else {
            String var3 = IvfFleet.name(IvfFleet.modelId(var0));
            return var3 != null && !var3.isBlank() ? var3 : "Машина";
         }
      }
   }

   private static boolean park(ServerLevel var0, Entity var1, Zone var2, long var3) {
      UUID var5 = keeperOf(var1);
      if (var5 == null) {
         return false;
      } else {
         FLPVHangarVehicles.Live var6 = new FLPVHangarVehicles.Live(var1, true);
         UUID var7 = var1.getUUID();
         String var8 = nameOf(var1);
         String var9 = var2.type == ZoneType.MINE ? "у шахты" : (var2.type == ZoneType.FACTORY ? "у завода" : "у объекта");
         ServerPlayer var10 = player(var0, var5);
         Entry var11 = FLPVHangarStore.personalByEntity(var7.toString());
         if (var11 != null) {
            if (!FLPVHangarLogic.park((FLPVHangarStore.Vehicle)var11.getValue(), var6, var9, var10 != null)) {
               return false;
            }
         } else {
            FLPVVehicleKeys.Rec var12 = FLPVVehicleKeys.record(var7);
            if (var12 != null && "personal".equals(var12.source)) {
               return false;
            }

            String var13 = FLPVHangarVehicles.stateOf(var6);
            if (var13 == null) {
               return false;
            }

            FLPVParking.Car var14 = new FLPVParking.Car();
            var14.keeper = var5.toString();
            var14.keeperName = var10 == null ? "" : var10.getGameProfile().getName();
            var14.side = var12 != null && var12.side != null && !var12.side.isEmpty() ? var12.side : FLPVTeams.teamOf(var5).configName();
            var14.source = var12 != null && var12.source != null && !var12.source.isEmpty() ? var12.source : "rider";
            var14.store = FLPVHangar.storeKeyOf(var5, FLPVHangar.groupOf(var5));
            var14.registry = FLPVHangarVehicles.registryOf(var6);
            var14.model = FLPVHangarVehicles.subOf(var6);
            var14.name = var8;
            var14.paint = IvfFleet.paintId(var1);
            var14.nbt = var13;
            var14.place = var9;
            var14.at = var3;
            var14.told = var10 != null;
            var14.rentUntil = FLPVRental.renterOf(var1) == null ? 0L : FLPVRental.parked(var1);
            synchronized (FLPVParking.class) {
               FLPVParking.State var10001 = state();
               int var21 = var10001.next;
               var10001.next += 1;
               var14.id = var21;
               state().cars.add(var14);
            }

            FLPVVehicleKeys.storedInHangar(var1);
            FLPVHangarVehicles.remove(var6);
         }

         if (!var1.isRemoved()) {
            var1.discard();
         }

         WATCH.remove(var7);
         synchronized (FLPVParking.class) {
            state().gone.put(var7.toString(), var3);
            GONE.add(var7);
         }

         save();
         if (var10 != null) {
            tell(var10, var8, var9, var11 != null);
         }

         FLPV.LOGGER.info("[FLPV] parking: «{}» of {} taken away {} ({} {})", new Object[]{var8, var5, var9, (int)var1.getX(), (int)var1.getZ()});
         return true;
      }
   }

   private static void tell(ServerPlayer var0, String var1, String var2, boolean var3) {
      var0.sendSystemMessage(
         Component.literal(
            "§6[Парковщик] §fВаша машина «"
               + var1
               + "» у парковщика: она стояла пустой "
               + var2
               + ". Заберите её бесплатно у любого арендовщика"
               + (var3 ? " или в ангаре." : ".")
         )
      );
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         boolean var6 = false;
         boolean var3 = false;

         for (FLPVParking.Car var5 : mine(var1.getUUID())) {
            if (!var5.told) {
               tell(var1, var5.name, var5.place, false);
               var6 = var5.told = true;
            }
         }

         for (FLPVHangarStore.Vehicle var8 : FLPVHangarStore.personal(var1.getUUID())) {
            if (var8.parkedAt > 0L && !var8.parkedTold && "IN_HANGAR".equals(var8.status)) {
               tell(var1, var8.name, var8.parkedPlace, true);
               var3 = var8.parkedTold = true;
            }
         }

         if (var6) {
            save();
         }

         if (var3) {
            FLPVHangarStore.save();
         }
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide()) {
         if (state == null) {
            state();
         }

         if (GONE.contains(var0.getEntity().getUUID())) {
            STALE.add(var0.getEntity());
         }
      }
   }

   private static synchronized void expire(long var0) {
      FLPVParking.State var2 = state();
      boolean var3 = false;
      Iterator var4 = var2.cars.iterator();

      while (var4.hasNext()) {
         FLPVParking.Car var5 = (FLPVParking.Car)var4.next();
         if (var5.rentUntil > 0L ? var5.rentUntil <= var0 : var5.at + var2.config.keepHours * 3600000L <= var0) {
            if (var5.rentUntil <= 0L) {
               if (var5.store == null || var5.store.isEmpty() || FLPVTeam.NONE.configName().equals(var5.store)) {
                  continue;
               }

               FLPVHangarStore.Vehicle var6 = FLPVHangarStore.addStored(var5.store, var5.registry, var5.model, var5.name, var5.nbt, "Парковщик");
               var6.paint = var5.paint == null ? "" : var5.paint;
               FLPVHangarStore.save();
               FLPV.LOGGER.info("[FLPV] parking: «{}» of {} went into the hangar «{}»", new Object[]{var5.name, var5.keeper, var5.store});
            }

            var4.remove();
            var3 = true;
         }
      }

      if (var3) {
         save();
      }
   }

   private static synchronized List<FLPVParking.Car> mine(UUID var0) {
      ArrayList var1 = new ArrayList();
      String var2 = var0.toString();

      for (FLPVParking.Car var4 : state().cars) {
         if (var2.equals(var4.keeper)) {
            var1.add(var4);
         }
      }

      return var1;
   }

   private static List<FLPVHangarStore.Vehicle> own(UUID var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVHangarStore.Vehicle var3 : FLPVHangarStore.personal(var0)) {
         if (var3.parkedAt > 0L && "IN_HANGAR".equals(var3.status)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   private static String rowOf(FLPVHangarStore.Vehicle var0) {
      return "pkh" + (var0.id.length() <= 12 ? var0.id : var0.id.substring(0, 12));
   }

   static boolean rentParked(UUID var0) {
      for (FLPVParking.Car var2 : mine(var0)) {
         if (var2.rentUntil > 0L) {
            return true;
         }
      }

      return false;
   }

   static synchronized void forgetRent(UUID var0) {
      String var1 = var0.toString();
      if (state().cars.removeIf(var1x -> var1x.rentUntil > 0L && var1.equals(var1x.keeper))) {
         save();
      }
   }

   static List<String[]> rows(ServerPlayer var0) {
      ArrayList<String[]> var1 = new ArrayList<>();
      ArrayList<Object[]> var2 = new ArrayList<>();

      for (FLPVParking.Car var4 : mine(var0.getUUID())) {
         var2.add(
            new Object[]{
               var4.rentUntil > 0L ? Long.MAX_VALUE : var4.at,
               new String[]{
                  "pk" + var4.id,
                  var4.name.toUpperCase(Locale.ROOT),
                  var4.rentUntil > 0L
                     ? "Ваша аренда стоит у парковщика. Час идёт дальше."
                     : "Стояла пустой " + var4.place + ". Топливо, повреждения и багажник как были.",
                  "БЕСПЛАТНО",
                  var4.model
               }
            }
         );
      }

      for (FLPVHangarStore.Vehicle var7 : own(var0.getUUID())) {
         var2.add(
            new Object[]{
               var7.parkedAt,
               new String[]{
                  rowOf(var7),
                  var7.name.toUpperCase(Locale.ROOT),
                  "Стояла пустой " + var7.parkedPlace + ". Топливо, повреждения и багажник как были.",
                  "БЕСПЛАТНО",
                  var7.sub
               }
            }
         );
      }

      var2.sort((var0x, var1x) -> Long.compare((Long)var1x[0], (Long)var0x[0]));

      for (Object[] var8 : var2) {
         if (var1.size() < 3) {
            var1.add((String[])var8[1]);
         }
      }

      return var1;
   }

   static String take(ServerPlayer var0, String var1, double[] var2) {
      FLPVParking.Car var3 = null;
      FLPVHangarStore.Vehicle var4 = null;

      for (FLPVParking.Car var6 : mine(var0.getUUID())) {
         if (var1.equals("pk" + var6.id)) {
            var3 = var6;
         }
      }

      for (FLPVHangarStore.Vehicle var31 : own(var0.getUUID())) {
         if (var1.equals(rowOf(var31))) {
            var4 = var31;
         }
      }

      if (var3 == null && var4 == null) {
         return "Этой машины у парковщика уже нет.";
      } else {
         ServerLevel var30 = var0.serverLevel();
         if (enemyPlace(var0, FLPVZones.dimension(var30), var2[0], var2[2])) {
            return "Здесь чужой завод: заберите машину у арендовщика своей стороны.";
         } else {
            String var32 = var4 != null ? var4.registry : var3.registry;
            String var7 = var4 != null ? var4.sub : var3.model;
            String var8 = var4 != null ? var4.name : var3.name;
            boolean var9 = var3 != null && var3.rentUntil > 0L;
            if (var9 && var3.rentUntil <= System.currentTimeMillis()) {
               forgetRent(var0.getUUID());
               return "Час аренды закончился.";
            } else if (!IvfFleet.hasModel(var7)) {
               return "Эту машину сейчас нельзя выдать (нет мода техники).";
            } else {
               String var10 = var9 ? null : FLPVLicenceGates.driverRefusal(var0, var32, var7);
               if (var10 != null) {
                  return var10 + ".";
               } else {
                  double var11 = Math.toRadians(var2[3]);
                  double var13 = Math.cos(var11) * 5.0;
                  double var15 = Math.sin(var11) * 5.0;
                  double[][] var17 = new double[][]{{var2[0], var2[2]}, {var2[0] + var13, var2[2] + var15}, {var2[0] - var13, var2[2] - var15}};
                  FLPVHangarVehicles.Live var18 = null;
                  boolean var19 = false;
                  double var20 = 0.0;
                  double var22 = 0.0;

                  for (int var24 = 0; var24 < var17.length && var18 == null; var24++) {
                     var20 = var17[var24][0];
                     var22 = var17[var24][1];
                     if (occupied(var30, var20, var2[1], var22)) {
                        var19 = true;
                     } else if (var24 <= 0
                        || !(Math.abs(var30.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var20), (int)Math.floor(var22)) - var2[1]) > 1.5)) {
                        for (int var25 = 0; var25 < (var24 == 0 ? 5 : 2) && var18 == null; var25++) {
                           var18 = var4 != null
                              ? FLPVHangarVehicles.spawn(
                                 var30,
                                 var0,
                                 var32,
                                 var7,
                                 var4.fix().paint,
                                 new ArrayList<>(var4.kitsActive),
                                 var4.nbt,
                                 var20,
                                 var2[1] + var25,
                                 var22,
                                 (float)var2[3],
                                 true
                              )
                              : FLPVHangarVehicles.spawn(var30, var0, var32, var7, null, null, var3.nbt, var20, var2[1] + var25, var22, (float)var2[3], true);
                        }
                     }
                  }

                  if (var18 != null && var18.entity() != null) {
                     Entity var35 = var18.entity();
                     FLPVHangarLogic.shoveOut(var30, var35, IvfFleet.size(var7));
                     FLPVTeam var36 = var4 != null ? FLPVTeams.teamOf(var0) : FLPVTeam.parse(var3.side);
                     if (var36.isPlayable()) {
                        FLPVServerEvents.VEHICLE_TEAMS.put(var35.getUUID(), var36);
                     }

                     if (var4 != null) {
                        FLPVHangarLogic.unpark(var0, var4, var18);
                     } else {
                        if (var9) {
                           FLPVRental.unparked(var0, var35, var7, var3.rentUntil);
                        } else if ("rider".equals(var3.source)) {
                           FLPVVehicleKeys.claim(var35, var0);
                        } else {
                           FLPVVehicleKeys.calledOut(var35, var0, var36, var3.source, var8, "");
                        }

                        synchronized (FLPVParking.class) {
                           state().cars.remove(var3);
                        }

                        save();
                     }

                     IvfFleet.seatDriver(var35, var0);
                     var0.sendSystemMessage(Component.literal("§a[Парковщик] Ваша машина «" + var8 + "» снова у вас."));
                     FLPVActionLog.log(var0.getGameProfile().getName(), "Парковщик", "забрал машину «" + var8 + "»");
                     return null;
                  } else {
                     return var19
                        ? "Место выдачи занято другой машиной: подождите, пока она отъедет."
                        : "Здесь этой машине не встать: заберите её у другого арендовщика.";
                  }
               }
            }
         }
      }
   }

   private static boolean occupied(ServerLevel var0, double var1, double var3, double var5) {
      for (Entity var8 : IvfFleet.vehicles(var0)) {
         if (!var8.isRemoved() && var8.distanceToSqr(var1, var3, var5) < 20.25) {
            return true;
         }
      }

      return false;
   }

   private static boolean enemyPlace(ServerPlayer var0, String var1, double var2, double var4) {
      if (FLPVPmcFaction.isMember(var0.getUUID())) {
         return false;
      } else {
         FLPVTeam var6 = FLPVTeams.teamOf(var0);
         Zone var7 = placeAt(var1, var2, var4, 100.0);
         FLPVTeam var8 = var7 == null ? FLPVTeam.NONE : FLPVTeam.parse(var7.side);
         return var8.isPlayable() && var8 != var6;
      }
   }

   public static final class Car {
      public int id;
      public String keeper = "";
      public String keeperName = "";
      public String side = "";
      public String source = "";
      public String store = "";
      public String registry = "";
      public String model = "";
      public String name = "";
      public String paint = "";
      public String nbt = "";
      public String place = "";
      public long at;
      public long rentUntil;
      public boolean told;
   }

   public static final class Config {
      public int version;
      public boolean enabled = true;
      public int emptySeconds = 120;
      public double around = 40.0;
      public List<String> zones = new ArrayList<>(List.of("FACTORY", "MINE"));
      public boolean pmcZones;
      public int keepHours = 24;
   }

   private static final class State {
      FLPVParking.Config config = new FLPVParking.Config();
      int next = 1;
      List<FLPVParking.Car> cars = new ArrayList<>();
      Map<String, Long> gone = new HashMap<>();
   }

   private static final class Watch {
      final double x;
      final double z;
      long since;
      long seen;
      boolean warned;

      Watch(double var1, double var3, long var5) {
         this.x = var1;
         this.z = var3;
         this.since = this.seen = var5;
      }
   }
}
