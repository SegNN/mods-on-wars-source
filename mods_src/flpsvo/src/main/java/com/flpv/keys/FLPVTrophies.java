package com.flpv.keys;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.exam.FLPVExams;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.hangar.FLPVHangarVehicles;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.haul.FLPVHaul;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.ivf.IvfRules;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVRental;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.ugon.FLPVUgonka;
import com.flpv.ugon.FLPVUgonkaTurnIn;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class FLPVTrophies {
   private static FLPVTrophies.FileState state;
   private static final Set<String> PAID = new LinkedHashSet<>();
   private static final Map<UUID, Long> WATCH = new ConcurrentHashMap<>();
   private static final Map<UUID, Object[]> TOLD = new ConcurrentHashMap<>();

   public static Map<String, String> defaultOverrides() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("ivf:humvee:m1114", "ARMORED");
      var0.put("ivf:maxxpro:maxxpro", "ARMORED");
      var0.put("ivf:maxxpro:maxxpro_m2", "ARMORED");
      return var0;
   }

   private FLPVTrophies() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("captured_vehicles.json");
   }

   public static void splitFile() {
      Path var0 = FLPVJson.dir().resolve("trophies.json");

      try {
         if (Files.exists(file()) || !Files.exists(var0)) {
            return;
         }

         JsonObject var1 = FLPVJson.read(var0, JsonObject.class);
         if (var1 != null && var1.has("config") && var1.has("paid")) {
            Files.move(var0, file());
         }
      } catch (Exception var2) {
         FLPV.LOGGER.warn("trophies.json: the list of the captured vehicles was not moved to {}: {}", file().getFileName(), var2.toString());
      }
   }

   private static synchronized FLPVTrophies.FileState st() {
      if (state == null) {
         splitFile();
         FLPVTrophies.FileState var0 = FLPVJson.read(file(), FLPVTrophies.FileState.class);
         if (var0 == null) {
            var0 = new FLPVTrophies.FileState();
            state = var0;
            save();
         }

         if (var0.config == null) {
            var0.config = new FLPVTrophies.Config();
         }

         if (var0.config.classOverrides == null) {
            var0.config.classOverrides = defaultOverrides();
         }

         if (var0.paid == null) {
            var0.paid = new ArrayList<>();
         }

         if (var0.personalPaid == null) {
            var0.personalPaid = new LinkedHashMap<>();
         }

         PAID.clear();
         PAID.addAll(var0.paid);
         state = var0;
      }

      return state;
   }

   private static synchronized void save() {
      FLPVTrophies.FileState var0 = state;
      if (var0 != null) {
         List<String> var1 = new ArrayList<>(PAID);
         if (var1.size() > 500) {
            var1 = var1.subList(var1.size() - 500, var1.size());
         }

         var0.paid = new ArrayList<>(var1);
         FLPVJson.write(file(), var0, true);
      }
   }

   public static FLPVTrophies.Config config() {
      return st().config;
   }

   static void clear() {
      WATCH.clear();
      TOLD.clear();
   }

   static void logout(UUID var0) {
      if (var0 != null) {
         TOLD.remove(var0);
      }
   }

   public static synchronized void resetForTests() {
      state = new FLPVTrophies.FileState();
      PAID.clear();
      clear();
      save();
   }

   public static FLPVTrophies.Kind classOf(Entity var0) {
      if (var0 == null) {
         return FLPVTrophies.Kind.LIGHT;
      } else {
         String var1 = IvfFleet.modelId(var0);
         if (var1 != null && !var1.isBlank()) {
            return classOf("ivf", var1);
         } else {
            String var2 = FLPVVehicleKeys.modelOf(var0);
            return classOf(var2, "");
         }
      }
   }

   public static FLPVTrophies.Kind classOf(String var0, String var1) {
      Map var2 = config().classOverrides;
      if (var2 != null) {
         String var3 = IvfRules.isIvfRegistry(var0) ? (String)var2.get((var0 + ":" + var1).toLowerCase(Locale.ROOT)) : null;
         if (var3 == null && var0 != null) {
            var3 = (String)var2.get(var0.toLowerCase(Locale.ROOT));
         }

         if (var3 != null) {
            try {
               return FLPVTrophies.Kind.valueOf(var3.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException var7) {
            }
         }
      }

      FLPVVehicleClass.Kind var8 = FLPVVehicleClass.of(var0, var1);
      if (var8 != FLPVVehicleClass.Kind.HEAVY && var8 != FLPVVehicleClass.Kind.AIR) {
         if (IvfRules.isIvfRegistry(var0)) {
            IvfFleetList.Model var4 = IvfFleetList.get(var1);
            if (var4 != null && ("armored".equalsIgnoreCase(var4.priceClass()) || "heavy".equalsIgnoreCase(var4.priceClass()))) {
               return FLPVTrophies.Kind.ARMORED;
            }

            IvfFleet.Model var5 = IvfFleet.model(var1);
            String var6 = var5 != null && var5.vehicleClass() != null ? var5.vehicleClass().trim().toUpperCase(Locale.ROOT) : "";
            if (var6.equals("APC") || var6.equals("ARMORED") || var6.equals("ARMOURED") || var6.equals("MRAP")) {
               return FLPVTrophies.Kind.ARMORED;
            }
         }

         return FLPVTrophies.Kind.LIGHT;
      } else {
         return FLPVTrophies.Kind.HEAVY;
      }
   }

   public static int rewardOf(FLPVTrophies.Kind var0) {
      FLPVTrophies.Config var1 = config();

      return FLPVJobIncome.money(Math.max(0, switch (var0) {
         case HEAVY -> var1.heavy;
         case ARMORED -> var1.armored;
         default -> var1.light;
      }));
   }

   public static FLPVTrophies.Verdict trophyFor(ServerPlayer var0, Entity var1) {
      if (var1 == null || var1.isRemoved()) {
         return FLPVTrophies.Verdict.NO_CAR;
      } else if (!config().enabled) {
         return FLPVTrophies.Verdict.OFF;
      } else if (FLPVUgonka.isUgonkaCar(var1.getUUID())) {
         return FLPVTrophies.Verdict.NOT_TROPHY;
      } else if (FLPVExams.isExamVehicle(var1)) {
         return FLPVTrophies.Verdict.NOT_TROPHY;
      } else if (FLPVRental.isRental(var1)) {
         return FLPVTrophies.Verdict.NOT_TROPHY;
      } else {
         FLPVTeam var2 = var0 == null ? FLPVTeam.NONE : FLPVTeams.teamOf(var0);
         FLPVVehicleKeys.Rec var3 = FLPVVehicleKeys.recordOf(var1);
         FLPVTeam var4 = var3 != null && var3.team().isPlayable() ? var3.team() : modelSide(var1);
         if (!var4.isPlayable()) {
            return FLPVTrophies.Verdict.NEVER_ENEMY;
         } else if (!var2.isPlayable()) {
            return FLPVTrophies.Verdict.NO_FACTION;
         } else if (var4 == var2) {
            return FLPVTrophies.Verdict.OWN_SIDE;
         } else if (var3 != null && var0.getUUID().toString().equals(var3.owner)) {
            return FLPVTrophies.Verdict.OWN_CALL;
         } else {
            synchronized (FLPVTrophies.class) {
               st();
               if (PAID.contains(var1.getUUID().toString())) {
                  return FLPVTrophies.Verdict.PAID;
               }

               if (var3 != null && !var3.hangarId.isBlank()) {
                  Long var6 = state.personalPaid.get(var3.hangarId);
                  if (var6 != null && System.currentTimeMillis() - var6 < Math.max(0, config().personalCooldownHours) * 3600000L) {
                     return FLPVTrophies.Verdict.COOLDOWN;
                  }
               }
            }

            return FLPVTrophies.Verdict.OK;
         }
      }
   }

   public static FLPVTeam modelSide(Entity var0) {
      try {
         IvfFleetList.Model var1 = IvfFleetList.get(IvfFleet.modelId(var0));
         return var1 == null ? FLPVTeam.NONE : FLPVTeam.parse(var1.side());
      } catch (Throwable var2) {
         return FLPVTeam.NONE;
      }
   }

   public static FLPVTrophies.Verdict check(ServerPlayer var0, Entity var1) {
      if (var1 == null || var1.isRemoved()) {
         return FLPVTrophies.Verdict.NO_CAR;
      } else if (FLPVUgonka.isUgonkaCar(var1.getUUID())) {
         return FLPVTrophies.Verdict.NOT_TROPHY;
      } else if (!IvfFleet.isDestroyed(var1) && !IvfFleet.isWreck(var1)) {
         FLPVTrophies.Verdict var2 = trophyFor(var0, var1);
         if (var2 != FLPVTrophies.Verdict.OK) {
            return var2;
         } else if (var0 != null && drives(var0, var1)) {
            List<Zone> var3 = FLPVUgonkaTurnIn.zonesAt(var1);
            if (var3.isEmpty()) {
               return FLPVTrophies.Verdict.NOT_IN_ZONE;
            } else {
               FLPVTeam var4 = FLPVTeams.teamOf(var0);
               boolean var5 = false;

               for (Zone var7 : var3) {
                  if (FLPVUgonkaTurnIn.sideOf(var7) == var4) {
                     var5 = true;
                  }
               }

               if (!var5) {
                  return FLPVTrophies.Verdict.WRONG_SIDE;
               } else {
                  return carriesCrates(var1) ? FLPVTrophies.Verdict.CARGO : FLPVTrophies.Verdict.OK;
               }
            }
         } else {
            return FLPVTrophies.Verdict.NOT_DRIVER;
         }
      } else {
         return FLPVTrophies.Verdict.WRECK;
      }
   }

   private static boolean drives(ServerPlayer var0, Entity var1) {
      if (var1.getControllingPassenger() == var0) {
         return true;
      } else {
         try {
            return FLPVHangarVehicles.drives(var0) && FLPVVehicleKeys.vehicleOf(var0.getVehicle()) == var1;
         } catch (Throwable var3) {
            return false;
         }
      }
   }

   private static boolean carriesCrates(Entity var0) {
      try {
         for (FLPVCrateEntity var2 : FLPVHaul.crates()) {
            if (!var2.isRemoved() && var2.getVehicleId() == var0.getId()) {
               return true;
            }
         }
      } catch (Throwable var3) {
      }

      return false;
   }

   public static FLPVTrophies.Verdict turnIn(ServerPlayer var0, Entity var1) {
      FLPVTrophies.Verdict var2 = check(var0, var1);
      if (var2 != FLPVTrophies.Verdict.OK) {
         return var2;
      } else {
         FLPVVehicleKeys.Rec var3 = FLPVVehicleKeys.recordOf(var1);
         FLPVTrophies.Kind var4 = classOf(var1);
         int var5 = rewardOf(var4);
         String var6 = var3 != null && !var3.name.isBlank() ? var3.name : FLPVVehicleKeys.nameOf(var1, FLPVVehicleKeys.modelOf(var1));
         UUID var7 = var1.getUUID();
         ServerLevel var8 = (ServerLevel)var1.level();
         double var9 = var1.getX();
         double var11 = var1.getY();
         double var13 = var1.getZ();
         FLPVTeam var15 = var3 != null && var3.team().isPlayable() ? var3.team() : modelSide(var1);
         markPaid(var7, var3);
         lostByCapture(var8.getServer(), var1, var0);
         WATCH.remove(var7);
         FLPVHangarVehicles.Live var16 = FLPVHangarVehicles.find(var8, var7.toString());
         if (var16 != null) {
            FLPVHangarVehicles.remove(var16);
         } else {
            IvfFleet.remove(var1);
         }

         if (!var1.isRemoved()) {
            var1.ejectPassengers();
            var1.discard();
         }

         FLPVVehicleKeys.forget(var7);
         FLPVUserDataManager.UserData var17 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var17 != null && var5 > 0) {
            FLPVBank.note(var0.getGameProfile().getName(), "Сдача трофея");
            var17.dollars = (int)Math.min(2147483647L, (long)var17.dollars + var5);
            FLPVUserDataManager.saveUserData(var0.getUUID(), var17);
            FLPVPromotion.addEarnings(var0.getUUID(), var5);
         }

         FLPVUserDataManager.triggerSync(var0);
         var8.sendParticles(ParticleTypes.HAPPY_VILLAGER, var9, var11 + 1.0, var13, 16, 1.0, 0.6, 1.0, 0.0);
         var8.playSound(null, var9, var11, var13, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 1.0F, 0.8F);
         var0.sendSystemMessage(Component.literal("§a[Трофей] Трофей сдан: +" + var5 + " $ §7— " + var6 + " (" + var4.label + ")."));
         var0.displayClientMessage(Component.literal("§aТрофей сдан: +" + var5 + " $"), true);
         FLPVActionLog.log(
            var0.getGameProfile().getName(),
            "Трофей",
            "сдал трофей",
            var6
               + " ("
               + var4.label
               + ") +"
               + var5
               + " $, сторона "
               + var15.configName()
               + (var3 != null && !var3.ownerName.isBlank() ? ", вызывал " + var3.ownerName : "")
         );
         return FLPVTrophies.Verdict.OK;
      }
   }

   private static synchronized void markPaid(UUID var0, FLPVVehicleKeys.Rec var1) {
      st();
      PAID.add(var0.toString());
      if (var1 != null && !var1.hangarId.isBlank()) {
         state.personalPaid.put(var1.hangarId, System.currentTimeMillis());
      }

      long var2 = Math.max(1, config().personalCooldownHours) * 3600000L;
      long var4 = System.currentTimeMillis();
      state.personalPaid.values().removeIf(var4x -> var4 - var4x > var2);
      save();
   }

   public static boolean enemyPersonal(ServerPlayer var0, String var1) {
      UUID var2 = FLPVUgonka.uuid(var1);
      if (var0 != null && var2 != null && !var2.equals(var0.getUUID())) {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         FLPVTeam var4 = FLPVTeams.teamOf(var2);
         return config().enabled && var3.isPlayable() && var4.isPlayable() && var3 != var4;
      } else {
         return false;
      }
   }

   public static void capturedIntoHangar(ServerPlayer var0, Entity var1) {
      if (var0 != null && var1 != null) {
         try {
            FLPVVehicleKeys.Rec var2 = FLPVVehicleKeys.recordOf(var1);
            FLPVTeam var3 = FLPVTeams.teamOf(var0);
            if (var2 == null || !var2.team().isPlayable() || var2.team() == var3) {
               return;
            }

            lostByCapture(var0.server, var1, var0);
            String var4 = var2.name.isBlank() ? FLPVVehicleKeys.nameOf(var1, FLPVVehicleKeys.modelOf(var1)) : var2.name;
            var0.sendSystemMessage(Component.literal("§a[Трофей] Трофейная «" + var4 + "» завезена в ангар вашей фракции."));
            FLPVActionLog.log(
               var0.getGameProfile().getName(),
               "Трофей",
               "завёз трофей в ангар фракции",
               var4 + ", сторона " + var2.team().configName() + (var2.ownerName.isBlank() ? "" : ", вызывал " + var2.ownerName)
            );
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("Trophy: capture into the hangar failed: {}", var5.toString());
         }
      }
   }

   public static void lostByCapture(MinecraftServer var0, Entity var1, ServerPlayer var2) {
      Entry var3 = FLPVHangarStore.personalByEntity(var1.getUUID().toString());
      if (var3 != null) {
         FLPVHangarStore.Vehicle var4 = (FLPVHangarStore.Vehicle)var3.getValue();
         UUID var5 = FLPVUgonka.uuid((String)var3.getKey());
         boolean var6 = false;
         if (config().personalLostForGood && !var4.donate && var5 != null) {
            var6 = FLPVHangarStore.personal(var5).remove(var4);
         }

         long var7 = Math.max(3600000L, Math.max(0, config().personalCooldownHours) * 3600000L);
         if (!var6) {
            var4.status = "DESTROYED";
            var4.respawnAt = FLPVHangarStore.now() + var7;
            var4.outEntity = "";
            var4.nbt = "";
         }

         FLPVHangarStore.save();
         ServerPlayer var9 = var0 != null && var5 != null ? var0.getPlayerList().getPlayer(var5) : null;
         if (var9 != null) {
            var9.sendSystemMessage(
               Component.literal(
                  "§c[Ангар] Вашу технику «"
                     + var4.name
                     + "» захватил противник"
                     + (var2 == null ? "" : " (" + var2.getGameProfile().getName() + ")")
                     + (var6 ? "." : ": она вернётся в ваш ангар через " + Math.max(1L, var7 / 3600000L) + " ч.")
               )
            );
         }
      }
   }

   public static void tick(MinecraftServer var0, long var1) {
      if (var0 != null && FLPVZones.hasCrateZone() && config().enabled) {
         long var3 = Math.max(0L, Math.round(config().turnInSeconds * 1000.0));
         HashSet var5 = new HashSet();

         for (ServerPlayer var7 : var0.getPlayerList().getPlayers()) {
            if (var7.getVehicle() != null) {
               Entity var8 = FLPVVehicleKeys.vehicleOf(var7.getVehicle());
               if (var8 != null
                  && !var8.isRemoved()
                  && !FLPVUgonkaTurnIn.zonesAt(var8).isEmpty()
                  && !FLPVUgonka.isUgonkaCar(var8.getUUID())
                  && drives(var7, var8)) {
                  FLPVTrophies.Verdict var9 = check(var7, var8);
                  if (var9 != FLPVTrophies.Verdict.OK) {
                     if (!var9.silent && !var9.text.isEmpty()) {
                        tell(var7, var1, "§c[Трофей] " + var9.text);
                     }
                  } else {
                     UUID var10 = var8.getUUID();
                     var5.add(var10);
                     Long var11 = WATCH.computeIfAbsent(var10, var2 -> var1);
                     long var12 = var3 - (var1 - var11);
                     if (var12 <= 0L) {
                        turnIn(var7, var8);
                     } else {
                        tell(
                           var7,
                           var1,
                           "§e[Трофей] Сдача трофея через "
                              + Math.max(1L, (var12 + 999L) / 1000L)
                              + " с… §7("
                              + rewardOf(classOf(var8))
                              + " $, не выезжайте из зоны)"
                        );
                     }
                  }
               }
            }
         }

         WATCH.keySet().retainAll(var5);
      } else {
         if (!WATCH.isEmpty()) {
            WATCH.clear();
         }
      }
   }

   private static void tell(ServerPlayer var0, long var1, String var3) {
      Object[] var4 = TOLD.get(var0.getUUID());
      if (var4 == null || !var3.equals(var4[0]) || var1 - (Long)var4[1] >= 1500L) {
         TOLD.put(var0.getUUID(), new Object[]{var3, var1});
         var0.displayClientMessage(Component.literal(var3), true);
      }
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int light = 300;
      public int armored = 500;
      public int heavy = 800;
      public double turnInSeconds = 3.0;
      public boolean personalLostForGood = false;
      public int personalCooldownHours = 24;
      public Map<String, String> classOverrides = FLPVTrophies.defaultOverrides();
   }

   private static final class FileState {
      FLPVTrophies.Config config = new FLPVTrophies.Config();
      List<String> paid = new ArrayList<>();
      Map<String, Long> personalPaid = new LinkedHashMap<>();
   }

   public static enum Kind {
      LIGHT("лёгкая"),
      ARMORED("бронированная"),
      HEAVY("тяжёлая");

      public final String label;

      private Kind(String var3) {
         this.label = var3;
      }
   }

   public static enum Verdict {
      OK("", false),
      NO_CAR("Машины нет.", true),
      NOT_TROPHY("", true),
      OWN_SIDE("Это техника вашей стороны: трофеем она не считается.", true),
      OWN_CALL("Эту машину вызывали вы сами: за неё трофей не платят.", false),
      NEVER_ENEMY("Эта машина не была у противника: трофеем она не считается.", true),
      WRECK("Машина разбита: такую не принимают.", false),
      NOT_DRIVER("Сдать трофей может только водитель.", false),
      NO_FACTION("Трофеи принимают только у игроков фракций.", true),
      NOT_IN_ZONE("Машина не в зоне сдачи.", true),
      WRONG_SIDE("Трофей сдают в зоне сдачи своей стороны.", false),
      CARGO("В кузове ящики: сначала выгрузите их.", false),
      COOLDOWN("За эту машину трофей уже платили недавно.", false),
      PAID("За эту машину трофей уже выплачен.", false),
      OFF("", true);

      public final String text;
      public final boolean silent;

      private Verdict(String var3, boolean var4) {
         this.text = var3;
         this.silent = var4;
      }
   }
}
