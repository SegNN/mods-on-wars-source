package com.flpv.perebiv;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.hangar.FLPVHangarGraffiti;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.hangar.FLPVVehiclesApp;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.server.interaction.FLPVDummyManager;
import com.flpv.ugon.FLPVUgonka;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPerebiv {
   public static final String APP = "perebiv";
   public static final int C_STATE = 1;
   public static final int C_NEXT = 2;
   public static final int C_CONFIRM = 3;
   public static final int S_STATE = 1;
   public static final int S_DONE = 2;
   private static final Set<String> JEEP_FAMILIES = Set.of("scout", "humvee");
   private static final Set<String> TRUCK_FAMILIES = Set.of("toyota");
   private static final int FILE_VERSION = 3;
   private static FLPVPerebiv.FileState state;
   private static long nowForTests;
   private static final Map<String, Long> GRACE = new HashMap<>();
   private static final Map<String, Integer> WARNED = new HashMap<>();
   private static int ticks;

   private FLPVPerebiv() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("perebiv.json");
   }

   private static synchronized FLPVPerebiv.FileState st() {
      if (state == null) {
         FLPVPerebiv.FileState var0 = FLPVJson.read(file(), FLPVPerebiv.FileState.class);
         if (var0 == null) {
            var0 = new FLPVPerebiv.FileState();
            var0.version = 3;
         }

         if (var0.config == null) {
            var0.config = new FLPVPerebiv.Config();
         }

         if (var0.last == null) {
            var0.last = new HashMap<>();
         }

         if (var0.purge == null) {
            var0.purge = new ArrayList<>();
         }

         if (var0.version < 3) {
            if (var0.config.priceLight == 4000 && var0.config.priceMedium == 4500 && var0.config.priceHeavy == 5000) {
               var0.config.priceMedium = 4750;
               var0.config.priceHeavy = 5500;
            }

            FLPVPerebiv.Config var1 = new FLPVPerebiv.Config();
            var0.config.priceLight = var1.priceLight;
            var0.config.priceMedium = var1.priceMedium;
            var0.config.priceHeavy = var1.priceHeavy;
            var0.config.days = var1.days;
            var0.version = 3;
         }

         state = var0;
         FLPVJson.write(file(), var0, true);
      }

      return state;
   }

   private static synchronized void save() {
      if (state != null) {
         FLPVJson.write(file(), state, true);
      }
   }

   public static FLPVPerebiv.Config config() {
      return st().config;
   }

   private static long now() {
      return nowForTests > 0L ? nowForTests : System.currentTimeMillis();
   }

   public static synchronized void resetForTests() {
      state = new FLPVPerebiv.FileState();
      state.version = 3;
      GRACE.clear();
      WARNED.clear();
      nowForTests = 0L;
   }

   public static synchronized void reloadForTests() {
      state = null;
   }

   public static void setNowForTests(long var0) {
      nowForTests = var0;
   }

   public static FLPVPerebiv.Tier tierOf(String var0) {
      if (FLPVVehicleClass.of("ivf", var0) != FLPVVehicleClass.Kind.LIGHT) {
         return FLPVPerebiv.Tier.TRUCK;
      } else {
         IvfFleetList.Model var1 = IvfFleetList.get(var0);
         if (var1 == null || !var1.priceClass().equals("truck") && !var1.priceClass().equals("armored")) {
            IvfFleet.Model var2 = IvfFleet.model(var0);
            String var3 = var2 != null && var2.vehicleClass() != null ? var2.vehicleClass().trim().toUpperCase(Locale.ROOT) : "";
            if (!var3.equals("TRUCK") && !var3.equals("APC") && FLPVVehicleClass.mass("ivf", var0) <= 9000) {
               String var4 = var0 == null ? "" : (var0.contains(":") ? var0.substring(0, var0.indexOf(58)) : var0);
               if (TRUCK_FAMILIES.contains(var4)) {
                  return FLPVPerebiv.Tier.TRUCK;
               } else {
                  return JEEP_FAMILIES.contains(var4) ? FLPVPerebiv.Tier.JEEP : FLPVPerebiv.Tier.CAR;
               }
            } else {
               return FLPVPerebiv.Tier.TRUCK;
            }
         } else {
            return FLPVPerebiv.Tier.TRUCK;
         }
      }
   }

   public static int priceOf(FLPVPerebiv.Tier var0) {
      FLPVPerebiv.Config var1 = config();

      return Math.max(0, switch (var0) {
         case CAR -> var1.priceLight;
         case JEEP -> var1.priceMedium;
         case TRUCK -> var1.priceHeavy;
      });
   }

   public static int priceOf(String var0) {
      return priceOf(tierOf(var0));
   }

   public static int activeCount(UUID var0) {
      int var1 = 0;

      for (FLPVHangarStore.Vehicle var3 : FLPVHangarStore.personal(var0)) {
         if (var3.temporary()) {
            var1++;
         }
      }

      return var1;
   }

   public static long cooldownLeftMs(UUID var0) {
      Long var1 = st().last.get(var0.toString());
      return var1 == null ? 0L : Math.max(0L, var1 + Math.max(0, config().cooldownMinutes) * 60000L - now());
   }

   public static List<FLPVPerebiv.Candidate> candidates(ServerPlayer var0, FLPVDummyEntity var1) {
      ArrayList<FLPVPerebiv.Candidate> var2 = new ArrayList<>();
      if (var1.level() instanceof ServerLevel var3) {
         double var15 = Math.max(2, config().radius);
         String var6 = var3.dimension().location().toString();
         AABB var7 = new AABB(
            var1.getX() - var15, var1.getY() - 6.0, var1.getZ() - var15, var1.getX() + var15, var1.getY() + 6.0, var1.getZ() + var15
         );

         for (Entity var9 : var3.getEntities((Entity)null, var7, var0x -> var0x.isAlive() && IvfFleet.isIvfVehicle(var0x))) {
            if (FLPVUgonka.isUgonkaCar(var9.getUUID())) {
               double var10 = var9.getX() - var1.getX();
               double var12 = var9.getZ() - var1.getZ();
               if (!(var10 * var10 + var12 * var12 > var15 * var15)) {
                  String var14 = IvfFleet.modelId(var9);
                  var2.add(new FLPVPerebiv.Candidate(var9, var14, priceOf(var14), verdictFor(var0, var9, var6)));
               }
            }
         }

         var2.sort((var1x, var2x) -> Double.compare(var1x.car.distanceToSqr(var1), var2x.car.distanceToSqr(var1)));
         ArrayList<FLPVPerebiv.Candidate> var16 = new ArrayList<>();

         for (FLPVPerebiv.Candidate var18 : var2) {
            if (var18.verdict != FLPVPerebiv.Verdict.NOT_YOURS && var18.verdict != FLPVPerebiv.Verdict.LOCKED) {
               var16.add(var18);
            }
         }

         return var16.isEmpty() ? var2 : var16;
      } else {
         return var2;
      }
   }

   private static FLPVPerebiv.Verdict verdictFor(ServerPlayer var0, Entity var1, String var2) {
      FLPVUgonka.Car var3 = FLPVUgonka.car(var1.getUUID());
      if (var3 == null) {
         return FLPVPerebiv.Verdict.NO_CAR;
      } else if (FLPVUgonka.isLocked(var1.getUUID())) {
         return FLPVPerebiv.Verdict.LOCKED;
      } else if (!IvfFleet.isDestroyed(var1) && !IvfFleet.isWreck(var1)) {
         if (var3.thief == null || !var3.thief.equalsIgnoreCase(var0.getGameProfile().getName())) {
            return FLPVPerebiv.Verdict.NOT_YOURS;
         } else {
            return !IvfFleet.hasOccupants(var1) && !var1.isVehicle() ? FLPVPerebiv.Verdict.OK : FLPVPerebiv.Verdict.OCCUPIED;
         }
      } else {
         return FLPVPerebiv.Verdict.WRECK;
      }
   }

   private static FLPVPerebiv.Verdict playerVerdict(ServerPlayer var0, int var1) {
      if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return FLPVPerebiv.Verdict.NO_SIDE;
      } else if (FLPVUserDataManager.isProfileSyncPending(var0.getGameProfile().getName())) {
         return FLPVPerebiv.Verdict.SYNC;
      } else if (activeCount(var0.getUUID()) >= Math.max(1, config().maxActive)) {
         return FLPVPerebiv.Verdict.LIMIT;
      } else if (cooldownLeftMs(var0.getUUID()) > 0L) {
         return FLPVPerebiv.Verdict.COOLDOWN;
      } else {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         return var2 != null && var2.dollars >= var1 ? FLPVPerebiv.Verdict.OK : FLPVPerebiv.Verdict.NO_MONEY;
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      send(var0, var1, 0);
   }

   private static void send(ServerPlayer var0, FLPVDummyEntity var1, int var2) {
      List var3 = candidates(var0, var1);
      int var4 = var3.size();
      int var5 = var4 == 0 ? 0 : Math.floorMod(var2, var4);
      FLPVPerebiv.Candidate var6 = var4 == 0 ? null : (FLPVPerebiv.Candidate)var3.get(var5);
      int var8 = 0;
      String var9 = "";
      String var10 = "";
      FLPVPerebiv.Verdict var7;
      if (var6 == null) {
         var7 = FLPVPerebiv.Verdict.NO_CAR;
      } else {
         var7 = var6.verdict;
         var8 = var6.price;
         var9 = IvfFleet.name(var6.modelId);
         var10 = var6.car.getUUID().toString();
         if (var7 == FLPVPerebiv.Verdict.OK) {
            var7 = playerVerdict(var0, var8);
         }
      }

      FLPVPerebiv.Verdict var11 = var7;
      int var12 = var8;
      String var14 = var9;
      String var15 = var10;
      String var16 = var6 == null ? "" : tierOf(var6.modelId).label();
      int var17 = Math.min(priceOf(FLPVPerebiv.Tier.CAR), Math.min(priceOf(FLPVPerebiv.Tier.JEEP), priceOf(FLPVPerebiv.Tier.TRUCK)));
      int var18 = Math.max(priceOf(FLPVPerebiv.Tier.CAR), Math.max(priceOf(FLPVPerebiv.Tier.JEEP), priceOf(FLPVPerebiv.Tier.TRUCK)));
      FLPVUserDataManager.UserData var19 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var20 = var19 == null ? 0 : var19.dollars;
      int var21 = (int)((cooldownLeftMs(var0.getUUID()) + 59999L) / 60000L);
      int var22 = activeCount(var0.getUUID());
      FLPVApps.send(var0, "perebiv", 1, var13 -> {
         var13.writeInt(var1.getId());
         var13.writeByte(var11.ordinal());
         var13.writeUtf(var14, 60);
         var13.writeUtf(var15, 40);
         var13.writeVarInt(var12);
         var13.writeVarInt(config().days);
         var13.writeVarInt(var20);
         var13.writeVarInt(var21);
         var13.writeVarInt(var22);
         var13.writeVarInt(Math.max(1, config().maxActive));
         var13.writeVarInt(var4);
         var13.writeVarInt(var5);
         var13.writeUtf(var16, 24);
         var13.writeVarInt(var17);
         var13.writeVarInt(var18);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      int var3 = var2.readInt();
      if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var4 && var4.npcRole() == 8 && !(var0.distanceToSqr(var4) > 49.0)) {
         if (FLPVPacketLimiter.allow(var0, "perebiv", 3.0, 6.0)) {
            if (var1 == 1) {
               send(var0, var4, 0);
            } else if (var1 == 2) {
               send(var0, var4, var2.readVarInt() + 1);
            } else if (var1 == 3) {
               String var8 = var2.readUtf(40);
               int var6 = var2.readVarInt();
               FLPVPerebiv.Verdict var7 = change(var0, var4, var8, var6);
               if (var7 == FLPVPerebiv.Verdict.OK) {
                  FLPVApps.send(var0, "perebiv", 2, var1x -> {
                     var1x.writeInt(var4.getId());
                     var1x.writeLong(now() + Math.max(1, config().days) * 86400000L);
                  });
               } else {
                  send(var0, var4, 0);
                  var0.displayClientMessage(Component.literal("§c[Перебойщик] " + text(var7)), true);
               }
            }
         }
      }
   }

   public static String text(FLPVPerebiv.Verdict var0) {
      return switch (var0) {
         case OK -> "";
         case NO_CAR -> "Машины нет в круге.";
         case LOCKED -> "Машина заперта: сначала вскройте замок.";
         case NOT_YOURS -> "Эту машину вскрыл не ты.";
         case WRECK -> "Машина разбита: такую не берут.";
         case OCCUPIED -> "В машине кто-то сидит.";
         case LIMIT -> "У тебя уже " + Math.max(1, config().maxActive) + " перебитых машины.";
         case COOLDOWN -> "Рано: подожди ещё немного.";
         case NO_MONEY -> "Не хватает денег.";
         case NO_SIDE -> "Сначала вступи в сторону.";
         case SYNC -> "Профиль синхронизируется, зайди через минуту.";
         case BUSY -> "Не так быстро.";
         case CHANGED -> "Цена изменилась: посмотри ещё раз.";
      };
   }

   public static synchronized FLPVPerebiv.Verdict change(ServerPlayer var0, FLPVDummyEntity var1, String var2, int var3) {
      List<FLPVPerebiv.Candidate> var4 = candidates(var0, var1);
      FLPVPerebiv.Candidate var5 = null;

      for (FLPVPerebiv.Candidate var7 : var4) {
         if (var7.car.getUUID().toString().equals(var2)) {
            var5 = var7;
         }
      }

      if (var5 == null) {
         return FLPVPerebiv.Verdict.NO_CAR;
      } else if (var5.verdict != FLPVPerebiv.Verdict.OK) {
         return var5.verdict;
      } else if (var3 != var5.price) {
         return FLPVPerebiv.Verdict.CHANGED;
      } else {
         FLPVPerebiv.Verdict var11 = playerVerdict(var0, var5.price);
         if (var11 != FLPVPerebiv.Verdict.OK) {
            return var11;
         } else if (FLPVPvpMode.active(var0)) {
            return FLPVPerebiv.Verdict.BUSY;
         } else {
            Entity var12 = var5.car;
            if (!FLPVRecruitPath.credit(var0, -var5.price, "Перебивка номеров")) {
               return FLPVPerebiv.Verdict.SYNC;
            } else {
               FLPVTeam var8 = FLPVTeams.teamOf(var0);
               String var9 = IvfFleet.name(var5.modelId);
               FLPVUgonka.release(var12.getUUID());
               FLPVHangarStore.Vehicle var10 = FLPVHangarStore.addPersonal(var0.getUUID(), "ivf", var5.modelId, var9, "");
               var10.status = "OUT";
               var10.outEntity = var12.getUUID().toString();
               var10.outDim = var12.level().dimension().location().toString();
               var10.outX = var12.getX();
               var10.outY = var12.getY();
               var10.outZ = var12.getZ();
               var10.expiresAt = FLPVHangarStore.now() + Math.max(1, config().days) * 86400000L;
               var10.plateSwapped = true;
               FLPVHangarStore.save();
               if (var8.isPlayable()) {
                  FLPVServerEvents.VEHICLE_TEAMS.put(var12.getUUID(), var8);
               }

               FLPVVehicleKeys.calledOut(var12, var0, var8, "personal", var9, var10.id);
               st().last.put(var0.getUUID().toString(), now());
               save();
               FLPVActionLog.log(var0.getGameProfile().getName(), "Перебойщик", "перебил номера", var9 + ", " + var5.price + " $, до " + var10.expiresAt);
               if (var0.connection != null) {
                  var0.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
                  var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6НОМЕРА ПЕРЕБИТЫ")));
                  var0.connection
                     .send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + var9 + " твоя на " + Math.max(1, config().days) + " сут.")));
               }

               var0.sendSystemMessage(
                  Component.literal(
                     "§6[Перебойщик] §fГотово. Машина §e"
                        + var9
                        + "§f твоя на §e"
                        + Math.max(1, config().days)
                        + " сут.§f Она в приложении «Техника» и в личном ангаре; ключ у тебя."
                  )
               );
               FLPVVehiclesApp.sendList(var0);
               return FLPVPerebiv.Verdict.OK;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 100 == 0) {
         try {
            check(var0.getServer());
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("[FLPV] perebiv check failed: {}", var2.toString());
         }
      }
   }

   public static void check(MinecraftServer var0) {
      long var1 = FLPVHangarStore.now();
      ArrayList<Object[]> var3 = new ArrayList<>();

      for (UUID var5 : FLPVHangarStore.owners()) {
         for (FLPVHangarStore.Vehicle var7 : new ArrayList<>(FLPVHangarStore.personal(var5))) {
            if (var7.temporary()) {
               long var8 = var7.expiresAt - var1;
               ServerPlayer var10 = var0 == null ? null : var0.getPlayerList().getPlayer(var5);
               if (var8 > 0L) {
                  warn(var10, var7, var8);
               } else {
                  var3.add(new Object[]{var5, var7});
               }
            }
         }
      }

      for (Object[] var12 : var3) {
         expire(var0, (UUID)var12[0], (FLPVHangarStore.Vehicle)var12[1]);
      }
   }

   private static void warn(ServerPlayer var0, FLPVHangarStore.Vehicle var1, long var2) {
      if (var0 != null) {
         int var4 = var2 <= 300000L ? 3 : (var2 <= 3600000L ? 2 : (var2 <= 86400000L ? 1 : 0));
         int var5 = WARNED.getOrDefault(var1.id, 0);
         if (var4 > var5) {
            WARNED.put(var1.id, var4);
            String var6 = var4 == 3 ? "5 минут" : (var4 == 2 ? "часа" : "суток");
            var0.sendSystemMessage(
               Component.literal("§c[Перебойщик] Номера машины «" + var1.name + "» сгорят меньше чем через " + var6 + ". После этого её заберут.")
            );
         }
      }
   }

   private static void expire(MinecraftServer var0, UUID var1, FLPVHangarStore.Vehicle var2) {
      ServerPlayer var3 = var0 == null ? null : var0.getPlayerList().getPlayer(var1);
      if ("OUT".equals(var2.status) && var2.outEntity != null && !var2.outEntity.isEmpty() && var0 != null) {
         Entity var4 = null;

         try {
            UUID var5 = UUID.fromString(var2.outEntity);

            for (ServerLevel var7 : var0.getAllLevels()) {
               var4 = var7.getEntity(var5);
               if (var4 != null) {
                  break;
               }
            }
         } catch (IllegalArgumentException var10) {
         }

         if (var4 != null) {
            if (IvfFleet.hasOccupants(var4)) {
               long var11 = GRACE.computeIfAbsent(var2.id, var0x -> now() + 60000L);
               if (now() < var11) {
                  if (var3 != null && var11 - now() > 55000L) {
                     var3.sendSystemMessage(Component.literal("§c[Перебойщик] Номера сгорели: машину заберут через минуту, выйди."));
                  }

                  return;
               }
            }

            IvfFleet.remove(var4);
         } else {
            synchronized (FLPVPerebiv.class) {
               st().purge.add(var2.outEntity);
               save();
            }
         }
      }

      GRACE.remove(var2.id);
      WARNED.remove(var2.id);
      if (var2.graffiti != null && !var2.graffiti.isEmpty()) {
         FLPVHangarGraffiti.delete(var2.id);
      }

      FLPVHangarStore.removePersonal(var1, var2.id);
      FLPVActionLog.log(var3 == null ? var1.toString() : var3.getGameProfile().getName(), "Перебойщик", "номера сгорели", var2.name);
      if (var3 != null) {
         var3.sendSystemMessage(Component.literal("§c[Перебойщик] Номера машины «" + var2.name + "» сгорели: машину забрали."));
         FLPVVehiclesApp.sendList(var3);
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide()) {
         Entity var1 = var0.getEntity();
         FLPVPerebiv.FileState var2 = st();
         if (!var2.purge.isEmpty()) {
            String var3 = var1.getUUID().toString();
            if (var2.purge.contains(var3)) {
               synchronized (FLPVPerebiv.class) {
                  var2.purge.remove(var3);
                  save();
               }

               if (var0.getLevel() instanceof ServerLevel var7) {
                  var7.getServer().execute(() -> {
                     if (IvfFleet.isIvfVehicle(var1)) {
                        IvfFleet.remove(var1);
                     } else {
                        var1.discard();
                     }
                  });
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "perebiv"
                                       )
                                       .requires(var0x -> var0x.hasPermission(2)))
                                    .then(
                                       ((LiteralArgumentBuilder)Commands.literal("spawn")
                                             .executes(var0x -> FLPVDummyManager.spawnPerebiv((CommandSourceStack)var0x.getSource(), null)))
                                          .then(
                                             Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(
                                                   var0x -> FLPVDummyManager.spawnPerebiv(
                                                      (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")
                                                   )
                                                )
                                          )
                                    ))
                                 .then(Commands.literal("remove").executes(var0x -> remove((CommandSourceStack)var0x.getSource()))))
                              .then(
                                 Commands.literal("radius")
                                    .then(
                                       Commands.argument("blocks", IntegerArgumentType.integer(2, 40))
                                          .executes(
                                             var0x -> setInt((CommandSourceStack)var0x.getSource(), "radius", IntegerArgumentType.getInteger(var0x, "blocks"))
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("days")
                                 .then(
                                    Commands.argument("days", IntegerArgumentType.integer(1, 60))
                                       .executes(var0x -> setInt((CommandSourceStack)var0x.getSource(), "days", IntegerArgumentType.getInteger(var0x, "days")))
                                 )
                           ))
                        .then(
                           Commands.literal("cooldown")
                              .then(
                                 Commands.argument("minutes", IntegerArgumentType.integer(0, 1440))
                                    .executes(
                                       var0x -> setInt((CommandSourceStack)var0x.getSource(), "cooldown", IntegerArgumentType.getInteger(var0x, "minutes"))
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("max")
                           .then(
                              Commands.argument("cars", IntegerArgumentType.integer(1, 20))
                                 .executes(var0x -> setInt((CommandSourceStack)var0x.getSource(), "max", IntegerArgumentType.getInteger(var0x, "cars")))
                           )
                     ))
                  .then(
                     Commands.literal("price")
                        .then(
                           Commands.argument("class", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("car", "jeep", "truck"), var1))
                              .then(
                                 Commands.argument("dollars", IntegerArgumentType.integer(0, 100000))
                                    .executes(
                                       var0x -> setPrice(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "class"),
                                          IntegerArgumentType.getInteger(var0x, "dollars")
                                       )
                                    )
                              )
                        )
                  ))
               .then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource())))
         );
   }

   private static int info(CommandSourceStack var0) {
      FLPVPerebiv.Config var1 = config();
      var0.sendSuccess(
         () -> Component.literal(
            "§6[Перебойщик] §fцены: легковушка "
               + priceOf(FLPVPerebiv.Tier.CAR)
               + " $, джип "
               + priceOf(FLPVPerebiv.Tier.JEEP)
               + " $, грузовичок "
               + priceOf(FLPVPerebiv.Tier.TRUCK)
               + " $; срок "
               + var1.days
               + " сут.; не больше "
               + var1.maxActive
               + " машин; пауза "
               + var1.cooldownMinutes
               + " мин; круг "
               + var1.radius
               + " блоков. Деньги никому не идут: сервер их забирает."
         ),
         false
      );
      return 1;
   }

   private static int setInt(CommandSourceStack var0, String var1, int var2) {
      synchronized (FLPVPerebiv.class) {
         FLPVPerebiv.Config var4 = config();
         switch (var1) {
            case "radius":
               var4.radius = var2;
               break;
            case "days":
               var4.days = var2;
               break;
            case "cooldown":
               var4.cooldownMinutes = var2;
               break;
            case "max":
               var4.maxActive = var2;
         }

         save();
      }

      var0.sendSuccess(() -> Component.literal("§a[Перебойщик] " + var1 + " = " + var2), true);
      return 1;
   }

   private static int setPrice(CommandSourceStack var0, String var1, int var2) {
      synchronized (FLPVPerebiv.class) {
         FLPVPerebiv.Config var4 = config();
         String var5 = var1.toLowerCase(Locale.ROOT);
         switch (var5) {
            case "car":
            case "light":
               var4.priceLight = var2;
               break;
            case "jeep":
            case "medium":
               var4.priceMedium = var2;
               break;
            case "truck":
            case "heavy":
               var4.priceHeavy = var2;
               break;
            default:
               var0.sendFailure(Component.literal("§cКласс: car (легковушка), jeep (джип) или truck (грузовичок)."));
               return 0;
         }

         save();
      }

      var0.sendSuccess(() -> Component.literal("§a[Перебойщик] цена «" + var1 + "» = " + var2 + " $"), true);
      return 1;
   }

   private static int remove(CommandSourceStack var0) {
      try {
         ServerPlayer var1 = var0.getPlayerOrException();
         AABB var2 = var1.getBoundingBox().inflate(6.0);
         List var3 = var1.serverLevel().getEntitiesOfClass(FLPVDummyEntity.class, var2, var0x -> var0x.npcRole() == 8);
         if (var3.isEmpty()) {
            var0.sendFailure(Component.literal("§cРядом (6 блоков) нет перебойщика."));
            return 0;
         } else {
            ((FLPVDummyEntity)var3.get(0)).discard();
            var0.sendSuccess(() -> Component.literal("§a[Перебойщик] убран."), true);
            return 1;
         }
      } catch (Exception var4) {
         var0.sendFailure(Component.literal("§cКоманду вызывает игрок."));
         return 0;
      }
   }

   public static synchronized Set<String> purgeForTests() {
      return new HashSet<>(st().purge);
   }

   public record Candidate(Entity car, String modelId, int price, FLPVPerebiv.Verdict verdict) {
   }

   public static final class Config {
      public int priceLight = 650;
      public int priceMedium = 650;
      public int priceHeavy = 650;
      public int days = 3;
      public int maxActive = 2;
      public int cooldownMinutes = 30;
      public int radius = 8;
   }

   private static final class FileState {
      int version;
      FLPVPerebiv.Config config = new FLPVPerebiv.Config();
      Map<String, Long> last = new HashMap<>();
      List<String> purge = new ArrayList<>();
   }

   public static enum Tier {
      CAR("ЛЕГКОВУШКА"),
      JEEP("ДЖИП"),
      TRUCK("ГРУЗОВИЧОК");

      private final String label;

      private Tier(String var3) {
         this.label = var3;
      }

      public String label() {
         return this.label;
      }
   }

   public static enum Verdict {
      OK,
      NO_CAR,
      LOCKED,
      NOT_YOURS,
      WRECK,
      OCCUPIED,
      LIMIT,
      COOLDOWN,
      NO_MONEY,
      NO_SIDE,
      SYNC,
      BUSY,
      CHANGED;
   }
}
