package com.flpv.haul;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVSkills;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.ivf.IvfFleet;
import com.flpv.lumber.LumberPieceEntity;
import com.flpv.pvd.CrateYard;
import com.flpv.pvd.PvdBase;
import com.flpv.pvd.PvdCargo;
import com.flpv.pvd.PvdOwner;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVTrucker {
   public static final String APP = "truck";
   public static final int C_TAKE = 1;
   public static final int C_CANCEL = 2;
   public static final int S_OPEN = 1;
   public static final int S_STATE = 2;
   public static final int W_TAKE = 0;
   public static final int W_RUNNING = 1;
   public static final int W_INFO = 2;
   public static final int PHASE_DRIVE = 0;
   public static final int PHASE_RETURN = 1;
   public static final int PHASE_LOAD = 2;
   private static final double NPC_REACH_SQR = 36.0;
   private static FLPVTrucker.FileState state;
   private static long nowForTests;
   private static final Map<UUID, Object[]> ROLLED = new ConcurrentHashMap<>();
   private static final long ROLL_MS = 600000L;
   static boolean truckCircles = true;
   private static int ticks;

   private FLPVTrucker() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("trucker.json");
   }

   private static synchronized FLPVTrucker.FileState state() {
      if (state == null) {
         FLPVTrucker.FileState var0 = FLPVJson.read(file(), FLPVTrucker.FileState.class);
         if (var0 == null) {
            var0 = new FLPVTrucker.FileState();
            FLPVJson.write(file(), var0, true);
         }

         if (var0.config == null) {
            var0.config = new FLPVTrucker.Config();
         }

         if (var0.zones == null) {
            var0.zones = new LinkedHashMap<>();
         }

         if (var0.orders == null) {
            var0.orders = new LinkedHashMap<>();
         }

         if (var0.routeCd == null) {
            var0.routeCd = new LinkedHashMap<>();
         }

         if (var0.hour == null) {
            var0.hour = new LinkedHashMap<>();
         }

         if (var0.version < 2) {
            if (var0.config.tierDollars != null) {
               for (int var1 = 0; var1 < var0.config.tierDollars.length; var1++) {
                  var0.config.tierDollars[var1] = Math.max(0, var0.config.tierDollars[var1] - 50);
               }
            }

            if (var0.config.hourCap <= 0) {
               var0.config.hourCap = 1500;
            }

            if (var0.config.routeCooldownMinutes <= 0) {
               var0.config.routeCooldownMinutes = 35;
            }

            if (var0.config.lbMultiplier <= 0.0) {
               var0.config.lbMultiplier = 1.3;
            }

            var0.version = 2;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 3) {
            if (var0.config.hourCap == 1500) {
               var0.config.hourCap = 2000;
            }

            var0.version = 3;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 4) {
            var0.config.hourCap = 650;
            var0.version = 4;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 5) {
            var0.config.hourCap = 1800;
            var0.version = 5;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 6) {
            if (var0.config.models != null && var0.config.models.contains("ural4320") && !var0.config.models.contains("kamaz4350")) {
               var0.config.models = new ArrayList<>(var0.config.models);
               var0.config.models.add("kamaz4350");
            }

            var0.version = 6;
            FLPVJson.write(file(), var0, true);
         }

         state = var0;
      }

      return state;
   }

   private static synchronized void save() {
      if (state != null) {
         FLPVJson.write(file(), state, true);
      }
   }

   public static synchronized FLPVTrucker.Config config() {
      return state().config;
   }

   private static long now() {
      return nowForTests != 0L ? nowForTests : System.currentTimeMillis();
   }

   public static synchronized List<FLPVTrucker.DropZone> zones() {
      return new ArrayList<>(state().zones.values());
   }

   public static synchronized FLPVTrucker.DropZone zone(String var0) {
      if (var0 == null) {
         return null;
      } else {
         FLPVTrucker.DropZone var1 = state().zones.get(var0);
         return var1 != null ? var1 : PvdBase.zone(var0);
      }
   }

   public static synchronized int[] onTheWay(String var0) {
      int[] var1 = new int[2];

      for (FLPVTrucker.Order var3 : state().orders.values()) {
         if (var3.phase != 1 && var3.zone.equals(var0)) {
            var1[0] += var3.supply.size();
            var1[1] += var3.ammo.size();
         }
      }

      return var1;
   }

   private static List<String> names(List<UUID> var0) {
      ArrayList var1 = new ArrayList(var0.size());

      for (UUID var3 : var0) {
         var1.add(var3.toString());
      }

      return var1;
   }

   private static List<UUID> makers(List<String> var0) {
      ArrayList var1 = new ArrayList(var0.size());

      for (String var3 : var0) {
         var1.add(UUID.fromString(var3));
      }

      return var1;
   }

   public static boolean contains(FLPVTrucker.DropZone var0, String var1, double var2, double var4) {
      if (var0 != null && (var0.dim == null || var1 == null || var0.dim.equals(var1))) {
         double var6 = var2 - var0.x;
         double var8 = var4 - var0.z;
         return var6 * var6 + var8 * var8 <= var0.r * var0.r;
      } else {
         return false;
      }
   }

   public static synchronized void putZone(FLPVTrucker.DropZone var0) {
      state().zones.put(var0.id, var0);
      save();
   }

   public static synchronized List<Object[]> boxesFor(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVTrucker.Order var2 = state().orders.get(var0.getUUID().toString());

      for (FLPVTrucker.DropZone var4 : state().zones.values()) {
         boolean var5 = var2 != null && var2.phase == 0 && var4.id.equals(var2.zone);
         if (var5 && !truckCircles) {
            var1.add(new Object[]{var4.dim, var4.x - var4.r, var4.z - var4.r, var4.x + var4.r, var4.z + var4.r, var4.floorY});
         }
      }

      return var1;
   }

   public static synchronized List<FLPVTrucker.Offer> offers(FLPVTeam var0, String var1, double var2, double var4) {
      ArrayList var6 = new ArrayList();

      for (FLPVTrucker.DropZone var8 : state().zones.values()) {
         if (var8.dim == null || var1 == null || var8.dim.equals(var1)) {
            FLPVTeam var9 = FLPVTeam.parse(var8.side);
            if (!var9.isPlayable() || var9 == var0) {
               int var10 = (int)Math.round(Math.hypot(var8.x - var2, var8.z - var4));
               var6.add(new FLPVTrucker.Offer(var8.id, var10, rewardFor(var10)));
            }
         }
      }

      var6.sort(Comparator.comparingInt(FLPVTrucker.Offer::distance));
      return var6;
   }

   public static synchronized int cooldownMinutes(UUID var0, String var1) {
      Map var2 = var0 == null ? null : state().routeCd.get(var0.toString());
      Long var3 = var2 == null ? null : (Long)var2.get(var1);
      long var4 = var3 == null ? 0L : var3 - now();
      return var4 <= 0L ? 0 : (int)((var4 + 59999L) / 60000L);
   }

   public static List<FLPVTrucker.Offer> offersFor(ServerPlayer var0, FLPVDummyEntity var1) {
      ArrayList var2 = new ArrayList();

      for (FLPVTrucker.Offer var4 : offers(FLPVTeams.teamOf(var0), var0.level().dimension().location().toString(), var1.getX(), var1.getZ())) {
         if (cooldownMinutes(var0.getUUID(), var4.zone()) == 0) {
            var2.add(var4);
         }
      }

      List var5 = PvdBase.offers(PvdOwner.of(var0), var0.level().dimension().location().toString(), var1.getX(), var1.getZ());
      if (!var5.isEmpty()) {
         if (!var2.isEmpty()) {
            var5.add(roll(var0, var2));
         }

         return var5;
      } else {
         return (List<FLPVTrucker.Offer>)(var2.isEmpty() ? var2 : List.of(roll(var0, var2)));
      }
   }

   private static FLPVTrucker.Offer roll(ServerPlayer var0, List<FLPVTrucker.Offer> var1) {
      Object[] var2 = ROLLED.get(var0.getUUID());
      if (var2 != null && (Long)var2[1] > now()) {
         for (FLPVTrucker.Offer var4 : var1) {
            if (var4.zone().equals(var2[0])) {
               return var4;
            }
         }
      }

      FLPVTrucker.Offer var5 = (FLPVTrucker.Offer)var1.get(ThreadLocalRandom.current().nextInt(var1.size()));
      ROLLED.put(var0.getUUID(), new Object[]{var5.zone(), now() + 600000L});
      return var5;
   }

   public static synchronized boolean cargoWanted(int var0) {
      if (state == null) {
         return false;
      } else {
         for (FLPVTrucker.Order var2 : state.orders.values()) {
            if ((var2.phase == 0 || var2.phase == 2) && var2.truckId == var0) {
               return true;
            }
         }

         return false;
      }
   }

   private static void loadCargo(ServerLevel var0, Entity var1) {
      loadCargo(var0, var1, 1.0);
   }

   private static void loadCargo(ServerLevel var0, Entity var1, double var2) {
      FLPVHaulVehicles.Truck var4 = FLPVHaulVehicles.find(var0, var1.getId());
      if (var4 != null) {
         int var5 = var1.getId();
         List var6 = var0.getEntitiesOfClass(
            LumberPieceEntity.class, var1.getBoundingBox().inflate(8.0), var1x -> var1x.isAlive() && var1x.getVehicleId() == var5 && var1x.getKind() == 4
         );
         double[] var7 = FLPVHaulVehicles.bed(var4);
         if (var7 != null) {
            float var8 = FLPVHaulVehicles.yawOf(var4);
            int var9 = Math.max(1, Math.min(4, (int)((var7[1] - var7[2] - 0.1) / 1.35)));
            int var10 = (int)Math.ceil(var9 * 4 * Math.min(1.0, var2) - 1.0E-6);

            for (int var11 = 0; var11 < var9 && var10 > var11 * 4; var11++) {
               double var12 = var7[1] - 0.7 - var11 * 1.35;
               int var14 = Math.min(4, var10 - var11 * 4) + (var11 % 2 == 1 ? 8 : 0);
               LumberPieceEntity var15 = null;

               for (LumberPieceEntity var17 : (List<LumberPieceEntity>)var6) {
                  if (Math.abs(var17.getBedSlot().z - var12) < 0.5) {
                     var15 = var17;
                  }
               }

               if (var15 != null) {
                  var15.setLook(var14);
               } else {
                  Vec3 var18 = FLPVHaulVehicles.bedPoint(var4, 0.0, var7[0], var12);
                  LumberPieceEntity var19 = new LumberPieceEntity((EntityType<? extends LumberPieceEntity>)FLPVEntities.LUMBER.get(), var0);
                  var19.setKind(4);
                  var19.setLook(var14);
                  var19.setPos(var18.x, var18.y, var18.z);
                  var19.setYRot(var8);
                  var19.setNoGravity(true);
                  var19.setVehicleId(var5);
                  var19.setBedSlot(0.0, var7[0], var12);
                  var0.addFreshEntity(var19);
               }
            }
         }
      }
   }

   private static String cooldownLine(ServerPlayer var0, FLPVDummyEntity var1) {
      StringBuilder var2 = new StringBuilder();

      for (FLPVTrucker.Offer var4 : offers(FLPVTeams.teamOf(var0), var0.level().dimension().location().toString(), var1.getX(), var1.getZ())) {
         int var5 = cooldownMinutes(var0.getUUID(), var4.zone());
         if (var5 > 0) {
            var2.append(var2.length() == 0 ? "" : ", ").append("«").append(var4.zone()).append("» ").append(var5).append(" мин");
         }
      }

      return var2.length() == 0 ? "" : " Перерыв маршрутов: " + var2 + ".";
   }

   public static long hourLimit(UUID var0) {
      return Math.max(0, config().hourCap) + FLPVJobIncome.cap(FLPVSkills.limitBonus(var0, FLPVSkills.Skill.TRUCK));
   }

   public static synchronized long earnedThisHour(UUID var0) {
      long[] var1 = var0 == null ? null : state().hour.get(var0.toString());
      return var1 != null && now() - var1[0] < 3600000L ? var1[1] : 0L;
   }

   private static synchronized int hourLeftMinutes(UUID var0) {
      long[] var1 = state().hour.get(var0.toString());
      return var1 == null ? 0 : (int)Math.max(1L, (var1[0] + 3600000L - now() + 59999L) / 60000L);
   }

   public static int payout(ServerPlayer var0, int var1) {
      double var2 = FLPVSkills.multiplier(var0.getUUID(), FLPVSkills.Skill.TRUCK);
      if (config().lbMultiplier > 1.0 && FLPVUnitPerks.isUnit(var0.getUUID(), FLPVRanks.Subdivision.LB)) {
         var2 *= config().lbMultiplier;
      }

      long var4 = Math.round(var1 * var2);
      long var6 = Math.max(0L, hourLimit(var0.getUUID()) - earnedThisHour(var0.getUUID()));
      return (int)Math.min(var4, var6);
   }

   private static synchronized void addEarned(UUID var0, long var1) {
      long[] var3 = state().hour.get(var0.toString());
      if (var3 == null || now() - var3[0] >= 3600000L) {
         var3 = new long[]{now(), 0L};
         state().hour.put(var0.toString(), var3);
      }

      var3[1] += var1;
      long var4 = now();
      state().hour.values().removeIf(var3x -> var4 - var3x[0] >= 3600000L && var3x != state().hour.get(var0.toString()));
      save();
   }

   public static int rewardFor(double var0) {
      FLPVTrucker.Config var2 = config();
      int[] var3 = var2.tierDistances == null ? new int[0] : var2.tierDistances;
      int[] var4 = var2.tierDollars != null && var2.tierDollars.length != 0 ? var2.tierDollars : new int[]{250};

      for (int var5 = 0; var5 < var3.length && var5 < var4.length; var5++) {
         if (var0 <= var3[var5]) {
            return (int)FLPVJobIncome.scale(var4[var5]);
         }
      }

      return (int)FLPVJobIncome.scale(var4[Math.min(var3.length, var4.length - 1)]);
   }

   public static synchronized FLPVTrucker.Order orderOf(UUID var0) {
      return var0 == null ? null : state().orders.get(var0.toString());
   }

   public static boolean allowedTruck(FLPVHaulVehicles.Truck var0) {
      if (var0 == null) {
         return false;
      } else {
         return !var0.ivf() ? true : modelAllowed(IvfFleet.modelId(var0.builder()));
      }
   }

   public static boolean modelAllowed(String var0) {
      if (var0 == null) {
         return false;
      } else {
         int var1 = var0.indexOf(58);
         String var2 = (var1 < 0 ? var0 : var0.substring(0, var1)).toLowerCase(Locale.ROOT);
         List<String> var3 = config().models;
         if (var3 == null) {
            return true;
         } else {
            for (String var5 : var3) {
               if (var5 != null && var5.trim().equalsIgnoreCase(var2)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static FLPVHaulVehicles.Truck truckNear(ServerLevel var0, Vec3 var1) {
      return FLPVHaulVehicles.nearest(var0, var1, config().truckReach, FLPVTrucker::allowedTruck);
   }

   private static synchronized boolean truckBusy(UUID var0, UUID var1) {
      String var2 = var0.toString();

      for (FLPVTrucker.Order var4 : state().orders.values()) {
         if ((var4.phase == 0 || var4.phase == 2) && var2.equals(var4.truck) && !var4.player.equals(var1.toString())) {
            return true;
         }
      }

      return false;
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         FLPVTrucker.Order var2 = orderOf(var0.getUUID());
         if (var2 != null && var2.phase == 1) {
            if (!var2.npc.isEmpty() && !var2.npc.equals(var1.getUUID().toString()) && FLPVTeam.byId(var1.getFactionId()) != FLPVTeam.parse(var2.side)) {
               window(var0, var1, 2, "Это не наш дальнобойщик. Награду выдаёт дальнобойщик вашей стороны — метка на карте.");
            } else {
               pay(var0, var2);
            }
         } else if (var2 != null) {
            FLPVTrucker.DropZone var5 = zone(var2.zone);
            int var6 = (int)Math.max(0L, (var2.takenAt + config().minutes * 60000L - now()) / 1000L);
            window(
               var0,
               var1,
               1,
               "Груз в пути. Довезите его до зоны выгрузки «"
                  + (var5 == null ? var2.zone : var5.id)
                  + "» (метка на карте) и простойте там "
                  + config().unloadSeconds / 60
                  + " мин. Осталось "
                  + clock(var6)
                  + ". Если отказаться, заказ сгорит."
            );
         } else {
            String var3 = refusal(var0, var1);
            if (var3 != null) {
               window(var0, var1, 2, var3);
            } else {
               FLPVTrucker.Config var4 = config();
               window(
                  var0,
                  var1,
                  0,
                  "Есть груз, боец. Подгони фуру, заказ даю какой есть: чем дальше выгрузка, тем дороже. Постоишь в зоне выгрузки "
                     + var4.unloadSeconds / 60
                     + " мин и вернёшься ко мне за деньгами. На доставку "
                     + var4.minutes
                     + " мин. Взорвут фуру или в неё сядет враг — груз пропал. Один маршрут — раз в "
                     + var4.routeCooldownMinutes
                     + " мин, лимит "
                     + hourLimit(var0.getUUID())
                     + " $ в час (заработано "
                     + earnedThisHour(var0.getUUID())
                     + " $)."
                     + cooldownLine(var0, var1),
                  offersFor(var0, var1)
               );
            }
         }
      }
   }

   public static String refusal(ServerPlayer var0, FLPVDummyEntity var1) {
      FLPVTrucker.Config var2 = config();
      if (!var2.enabled) {
         return "Заказов сейчас нет.";
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         if (!var3.isPlayable()) {
            return "Сначала выберите сторону у вербовщика.";
         } else {
            FLPVTeam var4 = FLPVTeam.byId(var1.getFactionId());
            if (var4.isPlayable() && var4 != var3) {
               return "Чужим грузы не возим. Иди к своему дальнобойщику.";
            } else if (orderOf(var0.getUUID()) != null) {
               return "У вас уже есть заказ.";
            } else {
               String var5 = var0.level().dimension().location().toString();
               if (offers(var3, var5, var1.getX(), var1.getZ()).isEmpty()
                  && PvdBase.offers(PvdOwner.of(var0), var5, var1.getX(), var1.getZ()).isEmpty()) {
                  return "Заказов пока нет: зон выгрузки нет. Скажите администрации: /fp truckzone.";
               } else if (earnedThisHour(var0.getUUID()) >= hourLimit(var0.getUUID())) {
                  return "Лимит дальнобоя "
                     + hourLimit(var0.getUUID())
                     + " $ в час исчерпан. Следующий заказ — через "
                     + hourLeftMinutes(var0.getUUID())
                     + " мин.";
               } else if (offersFor(var0, var1).isEmpty()) {
                  return "Все маршруты на перерыве (один маршрут — раз в " + var2.routeCooldownMinutes + " мин)." + cooldownLine(var0, var1);
               } else {
                  FLPVHaulVehicles.Truck var6 = truckNear(var0.serverLevel(), var1.position());
                  if (var6 == null) {
                     return FLPVHaulVehicles.nearest(var0.serverLevel(), var1.position(), var2.truckReach) != null
                        ? "Эта машина для дальнобоя не годится: возим только на Урале, КамАЗе и M939."
                        : "Фуры рядом нет. Подгоните Урал, КамАЗ или M939 к дальнобойщику (не дальше " + (int)var2.truckReach + " блоков).";
                  } else if (truckBusy(var6.builder().getUUID(), var0.getUUID())) {
                     return "Эта фура уже везёт чужой заказ.";
                  } else {
                     return enemyInside(var0.serverLevel(), var6.builder(), var3) != null ? "В фуре сидит противник." : null;
                  }
               }
            }
         }
      }
   }

   public static String take(ServerPlayer var0, FLPVDummyEntity var1, String var2) {
      String var3 = refusal(var0, var1);
      if (var3 != null) {
         var0.sendSystemMessage(Component.literal("§c[Дальнобойщик] " + var3));
         return var3;
      } else {
         FLPVTrucker.Config var4 = config();
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         String var6 = var0.level().dimension().location().toString();
         FLPVTrucker.Offer var7 = null;

         for (FLPVTrucker.Offer var9 : offersFor(var0, var1)) {
            if (var9.zone().equals(var2)) {
               var7 = var9;
            }
         }

         FLPVTrucker.DropZone var18 = var7 == null ? null : zone(var7.zone());
         if (var18 == null) {
            int var20 = cooldownMinutes(var0.getUUID(), var2);
            var0.sendSystemMessage(
               Component.literal(
                  "§c[Дальнобойщик] " + (var20 > 0 ? "Маршрут «" + var2 + "» на перерыве ещё " + var20 + " мин. Выберите другой." : "Этого заказа уже нет.")
               )
            );
            return "нет заказа";
         } else {
            FLPVHaulVehicles.Truck var19 = truckNear(var0.serverLevel(), var1.position());
            if (var18 != null && var19 != null) {
               FLPVTrucker.Order var10 = new FLPVTrucker.Order();
               var10.player = var0.getUUID().toString();
               var10.name = var0.getGameProfile().getName();
               var10.side = var5.configName();
               var10.npc = var1.getUUID().toString();
               var10.npcX = var1.getX();
               var10.npcZ = var1.getZ();
               var10.dim = var6;
               var10.truck = var19.builder().getUUID().toString();
               var10.truckId = var19.builder().getId();
               var10.zone = var18.id;
               var10.takenAt = now();
               var10.reward = var7.reward();
               var10.phase = 2;
               var10.loadX = var19.builder().getX();
               var10.loadZ = var19.builder().getZ();
               var10.loadY = Mth.floor(var19.builder().getY());
               if (var7.base()) {
                  var10.yard = PvdOwner.of(var0);
                  var10.supply = names(CrateYard.take(var10.yard, PvdCargo.SUPPLY, var7.supply()));
                  var10.ammo = names(CrateYard.take(var10.yard, PvdCargo.AMMO, var7.ammo()));
               } else {
                  ROLLED.remove(var0.getUUID());
               }

               synchronized (FLPVTrucker.class) {
                  state().orders.put(var10.player, var10);
                  if (!var7.base()) {
                     state()
                        .routeCd
                        .computeIfAbsent(var10.player, var0x -> new LinkedHashMap<>())
                        .put(var18.id, now() + Math.max(0, var4.routeCooldownMinutes) * 60000L);
                  }

                  long var12 = now();

                  for (Map<String, Long> var15 : state().routeCd.values()) {
                     var15.values().removeIf(var2x -> var2x <= var12);
                  }

                  state().routeCd.values().removeIf(Map::isEmpty);
                  save();
               }

               sendState(var0, var10);
               var0.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON, SoundSource.MASTER, 0.8F, 0.8F);
               var0.sendSystemMessage(
                  Component.literal(
                     "§6[Дальнобойщик] §fЗаказ принят. Погрузка "
                        + clock(var4.loadSeconds)
                        + ": фура стоит в круге, не уезжайте. Потом груз везите в зону §e«"
                        + var18.id
                        + "»§f ("
                        + (int)Math.hypot(var18.x - var0.getX(), var18.z - var0.getZ())
                        + " м), "
                        + (var10.reward > 0 ? "награда §a" + var10.reward + " $§f." : "без оплаты: база рядом.")
                  )
               );
               FLPVActionLog.log(var10.name, "Дальнобой", "взял заказ → " + var18.id, var10.reward + " $");
               return null;
            } else {
               return "нет зоны или фуры";
            }
         }
      }
   }

   public static synchronized void cancel(ServerPlayer var0) {
      FLPVTrucker.Order var1 = state().orders.get(var0.getUUID().toString());
      if (var1 != null && var1.phase != 1) {
         drop(var0.server, var1, "вы отказались от заказа");
      }
   }

   private static void drop(MinecraftServer var0, FLPVTrucker.Order var1, String var2) {
      synchronized (FLPVTrucker.class) {
         state().orders.remove(var1.player);
         save();
      }

      if (var1.phase == 2) {
         String var7 = var1.yard != null && !var1.yard.isEmpty() ? var1.yard : var1.side;

         for (UUID var5 : makers(var1.supply)) {
            CrateYard.add(var7, PvdCargo.SUPPLY, var5);
         }

         for (UUID var10 : makers(var1.ammo)) {
            CrateYard.add(var7, PvdCargo.AMMO, var10);
         }
      }

      ServerPlayer var8 = var0 == null ? null : var0.getPlayerList().getPlayer(UUID.fromString(var1.player));
      FLPVActionLog.log(var1.name, "Дальнобой", "заказ сорван", var2);
      if (var8 != null) {
         var8.sendSystemMessage(Component.literal("§c[Дальнобойщик] Заказ сорван: " + var2 + "."));
         var8.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.MASTER, 0.8F, 1.0F);
         sendOff(var8);
         FLPVCrateZone.syncTo(var8);
      }
   }

   private static void pay(ServerPlayer var0, FLPVTrucker.Order var1) {
      synchronized (FLPVTrucker.class) {
         if (state().orders.remove(var1.player) == null) {
            return;
         }

         save();
      }

      FLPVTrucker.Config var7 = config();
      int var3 = payout(var0, var1.reward);
      if (var3 > 0) {
         addEarned(var0.getUUID(), var3);
         FLPVUnitPerks.payNowExact(var0, var3, "доставка груза", "§6[Дальнобойщик]");
      }

      FLPVSkills.add(var0, FLPVSkills.Skill.TRUCK, 1);
      FLPVJobUnits.done(var0, FLPVJobUnits.Job.TRUCK, 1);
      int var4 = var7.materials > 0 ? FLPVMaterials.add(var0, (int)FLPVJobIncome.scale(var0.getUUID(), "truck-mat", var7.materials)) : 0;
      var0.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.6F, 1.2F);
      String var5 = var3 < var1.reward ? " §7(лимит " + hourLimit(var0.getUUID()) + " $ в час)" : "";
      var0.sendSystemMessage(
         Component.literal(
            (
                  var1.reward > 0
                     ? "§a[Дальнобойщик] §fГруз доставлен, держи расчёт: §a+" + var3 + " $" + (var4 > 0 ? " и +" + var4 + " троф." : "") + var5
                     : "§a[Дальнобойщик] §fГруз доставлен."
               )
               + " §7Нужна ещё ходка — подгоняй фуру."
         )
      );
      FLPVActionLog.log(var1.name, "Дальнобой", "сдал заказ " + var1.zone, "+" + var3 + " $" + (var4 > 0 ? ", +" + var4 + " троф." : ""));
      sendOff(var0);
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         ArrayList var1;
         synchronized (FLPVTrucker.class) {
            if (state == null && !Files.exists(file())) {
               return;
            }

            var1 = new ArrayList<>(state().orders.values());
         }

         if (!var1.isEmpty()) {
            MinecraftServer var8 = var0.getServer();

            for (FLPVTrucker.Order var4 : (List<FLPVTrucker.Order>)var1) {
               try {
                  tickOrder(var8, var4);
               } catch (Throwable var6) {
                  FLPV.LOGGER.debug("Trucker order tick failed for {}", var4.name, var6);
               }
            }
         }
      }
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      for (ServerLevel var3 : var0.getAllLevels()) {
         if (var3.dimension().location().toString().equals(var1)) {
            return var3;
         }
      }

      return var0.overworld();
   }

   public static void tickOrder(MinecraftServer var0, FLPVTrucker.Order var1) {
      FLPVTrucker.Config var2 = config();
      ServerPlayer var3 = var0.getPlayerList().getPlayer(UUID.fromString(var1.player));
      if (var3 != null && now() - var1.markedAt > 150000L) {
         remark(var3, var1);
      }

      if (var1.phase != 1) {
         FLPVTeam var4 = FLPVTeam.parse(var1.side);
         if (var3 != null && FLPVTeams.teamOf(var3) != var4) {
            drop(var0, var1, "вы сменили сторону");
         } else if (now() - var1.takenAt > var2.minutes * 60000L) {
            drop(var0, var1, "груз не довезли за " + var2.minutes + " минут");
         } else {
            ServerLevel var5 = levelOf(var0, var1.dim);
            Entity var6 = var5.getEntity(UUID.fromString(var1.truck));
            if (var6 != null) {
               var1.truckId = var6.getId();
               var1.lostSince = 0L;
               var1.truckX = var6.getX();
               var1.truckZ = var6.getZ();
               var1.truckSeen = true;
               if (FLPVHaulVehicles.state(var5, var6.getId()) == FLPVHaulVehicles.State.WRECKED || IvfFleet.isIvfVehicle(var6) && IvfFleet.isWreck(var6)) {
                  drop(var0, var1, "фуру уничтожили, груз сгорел");
                  return;
               }

               ServerPlayer var7 = enemyInside(var5, var6, var4);
               if (var7 != null) {
                  drop(var0, var1, "в фуру сел противник (" + var7.getGameProfile().getName() + "), груз пропал");
                  return;
               }
            } else {
               if (var1.truckId >= 0 && FLPVHaulVehicles.state(var5, var1.truckId) == FLPVHaulVehicles.State.WRECKED) {
                  drop(var0, var1, "фуру уничтожили, груз сгорел");
                  return;
               }

               boolean var15 = !var1.truckSeen || var5.isPositionEntityTicking(BlockPos.containing(var1.truckX, 64.0, var1.truckZ));
               if (!var15) {
                  var1.lostSince = 0L;
               } else if (var3 != null) {
                  if (var1.lostSince == 0L) {
                     var1.lostSince = now();
                  } else if (now() - var1.lostSince > var2.lostSeconds * 1000L) {
                     drop(var0, var1, "фура потеряна");
                     return;
                  }
               }
            }

            FLPVTrucker.DropZone var16 = zone(var1.zone);
            if (var16 == null) {
               drop(var0, var1, "зону выгрузки убрали");
            } else if (var1.phase == 2) {
               tickLoad(var5, var3, var1, var6, var2, var16);
               if (var3 != null) {
                  sendState(var3, var1);
               }
            } else {
               if (var6 != null) {
                  loadCargo(var5, var6);
               }

               boolean var8 = false;
               if (var6 != null && contains(var16, var1.dim, var6.getX(), var6.getZ())) {
                  FLPVHaulVehicles.Truck var9 = FLPVHaulVehicles.find(var5, var6.getId());
                  double var10 = var9 == null ? 0.0 : FLPVHaulVehicles.speed(var9);
                  boolean var12 = var3 != null && var3.level() == var5 && var3.distanceToSqr(var6) <= var2.driverReach * var2.driverReach;
                  if (var10 <= var2.standSpeed && var12) {
                     var8 = true;
                     if (var1.unload == 0 && var3 != null) {
                        var3.displayClientMessage(Component.literal("§6[Дальнобойщик] §fРазгрузка началась: стойте в зоне " + clock(var2.unloadSeconds) + "."), true);
                     }

                     var1.unload++;
                  }
               }

               if (!var8 && var1.unload > 0) {
                  if (var3 != null) {
                     var3.displayClientMessage(Component.literal("§c[Дальнобойщик] Разгрузка прервана: фура должна стоять в зоне."), true);
                  }

                  var1.unload = 0;
               }

               if (var1.unload >= var2.unloadSeconds) {
                  synchronized (FLPVTrucker.class) {
                     var1.phase = 1;
                     save();
                  }

                  if (!var1.supply.isEmpty() || !var1.ammo.isEmpty()) {
                     PvdBase.deliver(var0, var1.zone, makers(var1.supply), makers(var1.ammo), var1.name);
                  }

                  if (var3 != null) {
                     var3.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.8F, 1.0F);
                     var3.sendSystemMessage(Component.literal("§a[Дальнобойщик] §fГруз выгружен. Возвращайтесь к дальнобойщику за наградой — метка на карте."));
                     mark(var3, "Дальнобойщик", var1.npcX, var1.npcZ, 1800);
                     FLPVCrateZone.syncTo(var3);
                  }

                  FLPVActionLog.log(var1.name, "Дальнобой", "выгрузил в " + var1.zone, "");
               }

               if (var3 != null) {
                  sendState(var3, var1);
               }
            }
         }
      }
   }

   static ServerPlayer enemyInside(ServerLevel var0, Entity var1, FLPVTeam var2) {
      if (var1 == null) {
         return null;
      } else {
         for (ServerPlayer var4 : var0.players()) {
            if (!var4.isSpectator() && var4.getVehicle() != null && !(var4.distanceToSqr(var1) > 144.0)) {
               Entity var5 = var4.getRootVehicle();
               boolean var6 = var5 == var1
                  || var4.getVehicle() == var1
                  || IvfFleet.ridden(var4) == var1
                  || !IvfFleet.isIvfVehicle(var1) && var4.distanceToSqr(var1) <= 25.0;
               if (var6) {
                  FLPVTeam var7 = FLPVTeams.teamOf(var4);
                  if (var7.isPlayable() && var7 != var2) {
                     return var4;
                  }
               }
            }
         }

         return null;
      }
   }

   private static void window(ServerPlayer var0, FLPVDummyEntity var1, int var2, String var3) {
      window(var0, var1, var2, var3, List.of());
   }

   private static void window(ServerPlayer var0, FLPVDummyEntity var1, int var2, String var3, List<FLPVTrucker.Offer> var4) {
      FLPVApps.send(var0, "truck", 1, var5 -> {
         var5.writeInt(var1.getId());
         var5.writeByte(var2);
         var5.writeUtf(var3, 600);
         int var6 = Math.min(32, var4.size());
         var5.writeVarInt(var6);

         for (int var7 = 0; var7 < var6; var7++) {
            var5.writeUtf(((FLPVTrucker.Offer)var4.get(var7)).zone(), 40);
            var5.writeVarInt(((FLPVTrucker.Offer)var4.get(var7)).distance());
            var5.writeVarInt(((FLPVTrucker.Offer)var4.get(var7)).reward());
         }

         var5.writeVarInt(config().unloadSeconds / 60);
         var5.writeVarInt(config().minutes);
         var5.writeVarInt(config().routeCooldownMinutes);
         var5.writeVarInt((int)hourLimit(var0.getUUID()));
         var5.writeVarInt((int)earnedThisHour(var0.getUUID()));

         for (int var8 = 0; var8 < var6; var8++) {
            var5.writeVarInt(((FLPVTrucker.Offer)var4.get(var8)).supply());
            var5.writeVarInt(((FLPVTrucker.Offer)var4.get(var8)).ammo());
         }
      });
   }

   private static void mark(ServerPlayer var0, String var1, double var2, double var4, int var6) {
      FLPVApps.send(var0, "nav", 1, var6x -> {
         var6x.writeUtf(var1.length() > 40 ? var1.substring(0, 40) : var1, 40);
         var6x.writeDouble(var2);
         var6x.writeDouble(var4);
         var6x.writeInt(var6);
      });
   }

   private static void sendState(ServerPlayer var0, FLPVTrucker.Order var1) {
      FLPVTrucker.Config var2 = config();
      FLPVTrucker.DropZone var3 = zone(var1.zone);
      int var4 = (int)Math.max(0L, (var1.takenAt + var2.minutes * 60000L - now()) / 1000L);
      FLPVApps.send(var0, "truck", 2, var4x -> {
         var4x.writeBoolean(true);
         var4x.writeByte(var1.phase);
         var4x.writeUtf(var3 == null ? var1.zone : var3.id, 40);
         var4x.writeVarInt(var4);
         var4x.writeVarInt(var1.unload);
         var4x.writeVarInt(var2.unloadSeconds);
         var4x.writeVarInt(var1.reward);
         var4x.writeDouble(var1.phase == 2 ? var1.loadX : (var1.phase != 1 && var3 != null ? var3.x : var1.npcX));
         var4x.writeDouble(var1.phase == 2 ? var1.loadZ : (var1.phase != 1 && var3 != null ? var3.z : var1.npcZ));
         var4x.writeFloat((float)(var1.phase == 2 ? var2.loadRadius : (var3 == null ? 0.0 : var3.r)));
         var4x.writeInt(var1.phase == 2 ? var1.loadY : (var3 == null ? 64 : var3.floorY));
         var4x.writeVarInt(var1.loaded);
         var4x.writeVarInt(var2.loadSeconds);
         var4x.writeVarInt(var1.supply.size());
         var4x.writeVarInt(var1.ammo.size());
      });
   }

   private static void sendOff(ServerPlayer var0) {
      FLPVApps.send(var0, "truck", 2, var0x -> var0x.writeBoolean(false));
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         int var3 = var2.readInt();
         if (!(var0.level().getEntity(var3) instanceof FLPVDummyEntity var4) || var4.npcRole() != 7 || var0.distanceToSqr(var4) > 36.0 || !var4.pmcAllows(var0)) {
            return;
         }

         String var7 = var2.readableBytes() > 0 ? var2.readUtf(40) : "";
         if (var7.isEmpty()) {
            List var6 = offersFor(var0, var4);
            if (!var6.isEmpty()) {
               var7 = ((FLPVTrucker.Offer)var6.get(0)).zone();
            }

            var0.sendSystemMessage(Component.literal("§7[Дальнобойщик] Обновите клиент мода: в новом окне можно выбрать заказ. Сейчас взят ближайший."));
         }

         take(var0, var4, var7);
      } else if (var1 == 2) {
         cancel(var0);
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         FLPVTrucker.Order var4 = orderOf(var1.getUUID());
         if (var4 != null) {
            sendState(var1, var4);
            FLPVTrucker.DropZone var3 = zone(var4.zone);
            if (var4.phase == 2) {
               mark(var1, "Погрузка", var4.loadX, var4.loadZ, 600);
            } else if (var4.phase == 1) {
               mark(var1, "Дальнобойщик", var4.npcX, var4.npcZ, 1800);
            } else if (var3 != null) {
               mark(var1, "Выгрузка: " + var3.id, var3.x, var3.z, config().minutes * 60);
            }
         }
      }
   }

   private static void remark(ServerPlayer var0, FLPVTrucker.Order var1) {
      var1.markedAt = now();
      FLPVTrucker.DropZone var2 = zone(var1.zone);
      if (var1.phase == 2) {
         mark(var0, "Погрузка", var1.loadX, var1.loadZ, 600);
      } else if (var1.phase == 1) {
         mark(var0, "Дальнобойщик", var1.npcX, var1.npcZ, 1800);
      } else if (var2 != null) {
         mark(var0, "Выгрузка: " + var2.id, var2.x, var2.z, (int)Math.max(60L, (var1.takenAt + config().minutes * 60000L - now()) / 1000L));
      }
   }

   private static void tickLoad(ServerLevel var0, ServerPlayer var1, FLPVTrucker.Order var2, Entity var3, FLPVTrucker.Config var4, FLPVTrucker.DropZone var5) {
      boolean var6 = false;
      if (var3 != null && Math.hypot(var3.getX() - var2.loadX, var3.getZ() - var2.loadZ) <= var4.loadRadius) {
         FLPVHaulVehicles.Truck var7 = FLPVHaulVehicles.find(var0, var3.getId());
         double var8 = var7 == null ? 0.0 : FLPVHaulVehicles.speed(var7);
         var6 = var8 <= var4.standSpeed && var1 != null && var1.level() == var0 && var1.distanceToSqr(var3) <= var4.driverReach * var4.driverReach;
      }

      if (!var6) {
         if (var1 != null && var2.loaded > 0 && var2.unload == 0) {
            var1.displayClientMessage(Component.literal("§c[Дальнобойщик] Погрузка на паузе: верните фуру в круг и остановитесь."), true);
         }

         var2.unload = 1;
      } else {
         var2.unload = 0;
         var2.loaded++;
         if (var3 != null) {
            loadCargo(var0, var3, (double)var2.loaded / Math.max(1, var4.loadSeconds));
         }

         if (var2.loaded >= var4.loadSeconds) {
            synchronized (FLPVTrucker.class) {
               var2.phase = 0;
               save();
            }

            if (var1 != null) {
               var1.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.8F, 0.8F);
               var1.sendSystemMessage(
                  Component.literal(
                     "§6[Дальнобойщик] §fФура загружена. Везите груз в зону выгрузки §e«"
                        + var5.id
                        + "»§f: "
                        + (int)Math.hypot(var5.x - var1.getX(), var5.z - var1.getZ())
                        + " м, метка на карте. На доставку осталось "
                        + Math.max(1L, (var2.takenAt + var4.minutes * 60000L - now()) / 60000L)
                        + " мин."
                  )
               );
               mark(var1, "Выгрузка: " + var5.id, var5.x, var5.z, (int)Math.max(60L, (var2.takenAt + var4.minutes * 60000L - now()) / 1000L));
               FLPVCrateZone.syncTo(var1);
            }
         }
      }
   }

   private static String clock(int var0) {
      return String.format(Locale.ROOT, "%d:%02d", var0 / 60, var0 % 60);
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummytrucker").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                        .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1))
                        .executes(
                           var0x -> FLPVDummyManager.spawnTrucker((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "")
                        ))
                     .then(
                        Commands.argument("name", StringArgumentType.word())
                           .executes(
                              var0x -> FLPVDummyManager.spawnTrucker(
                                 (CommandSourceStack)var0x.getSource(),
                                 StringArgumentType.getString(var0x, "side"),
                                 StringArgumentType.getString(var0x, "name")
                              )
                           )
                     )
               )
         );
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("truckzone")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.literal("here")
                           .then(
                              Commands.argument("radius", IntegerArgumentType.integer(3, 100))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("id", StringArgumentType.word())
                                          .executes(
                                             var0x -> here(
                                                (CommandSourceStack)var0x.getSource(),
                                                IntegerArgumentType.getInteger(var0x, "radius"),
                                                StringArgumentType.getString(var0x, "id"),
                                                ""
                                             )
                                          ))
                                       .then(
                                          Commands.argument("side", StringArgumentType.word())
                                             .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue", "any"), var1))
                                             .executes(
                                                var0x -> here(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   IntegerArgumentType.getInteger(var0x, "radius"),
                                                   StringArgumentType.getString(var0x, "id"),
                                                   StringArgumentType.getString(var0x, "side")
                                                )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("remove")
                        .then(
                           Commands.argument("id", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(zones().stream().map(var0xx -> var0xx.id).toList(), var1))
                              .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                        )
                  ))
               .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
            .then(
               Commands.literal("reset")
                  .then(
                     Commands.argument("player", StringArgumentType.word())
                        .executes(var0x -> reset((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "player")))
                  )
            )
      );
   }

   private static int here(CommandSourceStack var0, int var1, String var2, String var3) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("§cВстаньте в середину будущей зоны."));
         return 0;
      } else {
         String var4 = "";
         if (var3 != null && !var3.isBlank() && !var3.equalsIgnoreCase("any")) {
            FLPVTeam var5 = FLPVTeam.parse(var3);
            if (!var5.isPlayable()) {
               var0.sendFailure(Component.literal("§cСторона: red, blue или any."));
               return 0;
            }

            var4 = var5.configName();
         }

         ServerPlayer var8 = var0.getPlayer();
         FLPVTrucker.DropZone var6 = new FLPVTrucker.DropZone();
         var6.id = var2.toLowerCase(Locale.ROOT);
         var6.dim = var8.level().dimension().location().toString();
         var6.x = var8.getX();
         var6.z = var8.getZ();
         var6.r = var1;
         var6.floorY = (int)Math.floor(var8.getY() + 0.05);
         var6.side = var4;
         putZone(var6);
         FLPVCrateZone.syncAll(var0.getServer());
         String var7 = var4;
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Дальнобой] Зона выгрузки «"
                  + var6.id
                  + "»: x "
                  + (int)var6.x
                  + ", z "
                  + (int)var6.z
                  + ", радиус "
                  + var1
                  + ", пол y = "
                  + var6.floorY
                  + ", "
                  + (var7.isEmpty() ? "для обеих сторон" : "для стороны " + FLPVTeam.parse(var7).label())
                  + ". У дальнобойщика это отдельный заказ в списке; цена по расстоянию от него: до 1500 блоков 250 $, до 2500 — 500 $, дальше 750 $."
            ),
            true
         );
         return 1;
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      boolean var2;
      synchronized (FLPVTrucker.class) {
         var2 = state().zones.remove(var1.toLowerCase(Locale.ROOT)) != null;
         if (var2) {
            save();
         }
      }

      if (!var2) {
         var0.sendFailure(Component.literal("§cЗоны выгрузки «" + var1 + "» нет."));
         return 0;
      } else {
         FLPVCrateZone.syncAll(var0.getServer());
         var0.sendSuccess(() -> Component.literal("§a[Дальнобой] Зона выгрузки «" + var1 + "» убрана (заказы в неё сорвутся)."), true);
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVTrucker.DropZone> var1 = zones();
      if (var1.isEmpty()) {
         var0.sendFailure(Component.literal("§cЗон выгрузки нет: /fp truckzone here <радиус> <id> [red|blue|any]"));
         return 0;
      } else {
         for (FLPVTrucker.DropZone var3 : var1) {
            var0.sendSuccess(
               () -> Component.literal(
                  "§e"
                     + var3.id
                     + " §7x "
                     + (int)var3.x
                     + ", z "
                     + (int)var3.z
                     + ", r "
                     + (int)var3.r
                     + ", "
                     + (var3.side.isEmpty() ? "обе стороны" : var3.side)
               ),
               false
            );
         }

         ArrayList<FLPVTrucker.Order> var6;
         synchronized (FLPVTrucker.class) {
            var6 = new ArrayList<>(state().orders.values());
         }

         for (FLPVTrucker.Order var4 : var6) {
            var0.sendSuccess(
               () -> Component.literal("§7заказ: §f" + var4.name + " §7→ " + var4.zone + (var4.phase == 1 ? " (выгружен, ждёт награду)" : "")), false
            );
         }

         return var1.size();
      }
   }

   private static int reset(CommandSourceStack var0, String var1) {
      FLPVTrucker.Order var2 = null;
      synchronized (FLPVTrucker.class) {
         for (FLPVTrucker.Order var5 : state().orders.values()) {
            if (var5.name.equalsIgnoreCase(var1)) {
               var2 = var5;
            }
         }
      }

      if (var2 == null) {
         var0.sendFailure(Component.literal("§cУ «" + var1 + "» нет заказа."));
         return 0;
      } else {
         drop(var0.getServer(), var2, "заказ снят администрацией");
         var0.sendSuccess(() -> Component.literal("§a[Дальнобой] Заказ «" + var1 + "» снят."), true);
         return 1;
      }
   }

   public static synchronized void resetForTests() {
      state = new FLPVTrucker.FileState();
      nowForTests = 0L;
   }

   public static synchronized void addEarnedForTests(UUID var0, long var1) {
      addEarned(var0, var1);
   }

   public static synchronized void putRouteCooldownForTests(UUID var0, String var1, long var2) {
      state().routeCd.computeIfAbsent(var0.toString(), var0x -> new LinkedHashMap<>()).put(var1, var2);
   }

   public static void setNowForTests(long var0) {
      nowForTests = var0;
   }

   public static synchronized void putOrderForTests(FLPVTrucker.Order var0) {
      state().orders.put(var0.player, var0);
   }

   public static final class Config {
      public boolean enabled = true;
      public int minutes = 30;
      public int unloadSeconds = 120;
      public int loadSeconds = 60;
      public double loadRadius = 7.0;
      public double truckReach = 25.0;
      public int[] tierDistances = new int[]{1500, 2500};
      public int[] tierDollars = new int[]{200, 450, 700};
      public int hourCap = 1800;
      public int routeCooldownMinutes = 35;
      public double lbMultiplier = 1.3;
      public int materials = 5;
      public int lostSeconds = 90;
      public double standSpeed = 0.15;
      public double driverReach = 32.0;
      public List<String> models = new ArrayList<>(List.of("ural4320", "m939", "kamaz4350"));
   }

   public static final class DropZone {
      public String id = "";
      public String dim = "minecraft:overworld";
      public double x;
      public double z;
      public double r = 8.0;
      public int floorY = 64;
      public String side = "";
   }

   private static final class FileState {
      int version = 4;
      FLPVTrucker.Config config = new FLPVTrucker.Config();
      Map<String, FLPVTrucker.DropZone> zones = new LinkedHashMap<>();
      Map<String, FLPVTrucker.Order> orders = new LinkedHashMap<>();
      Map<String, Map<String, Long>> routeCd = new LinkedHashMap<>();
      Map<String, long[]> hour = new LinkedHashMap<>();
   }

   public record Offer(String zone, int distance, int reward, int supply, int ammo) {
      public Offer(String var1, int var2, int var3) {
         this(var1, var2, var3, 0, 0);
      }

      boolean base() {
         return this.supply + this.ammo > 0;
      }
   }

   public static final class Order {
      public String player = "";
      public String name = "";
      public String side = "";
      public String npc = "";
      public double npcX;
      public double npcZ;
      public String dim = "minecraft:overworld";
      public String truck = "";
      public int truckId = -1;
      public String zone = "";
      public long takenAt;
      public int phase = 0;
      public int reward;
      public double loadX;
      public double loadZ;
      public int loadY = 64;
      public int loaded;
      public List<String> supply = new ArrayList<>();
      public List<String> ammo = new ArrayList<>();
      public String yard = "";
      public transient int unload;
      public transient long lostSince;
      public double truckX;
      public double truckZ;
      public boolean truckSeen;
      public transient long markedAt;
   }
}
