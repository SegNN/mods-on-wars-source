package com.flpv.ugon;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.haul.FLPVHaul;
import com.flpv.industry.FLPVIndustry;
import com.flpv.item.FLPVItems;
import com.flpv.ivf.IvfFleet;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.supplier.FLPVGrid;
import com.flpv.util.FLPVPressClock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVUgonka {
   public static final String APP = "ugon";
   public static final int C_PICK = 1;
   public static final int C_CANCEL = 2;
   public static final int C_BEGIN = 3;
   public static final int C_PRESS = 4;
   public static final int C_TURN = 5;
   public static final int C_TURNED = 6;
   public static final int S_LOCKED = 1;
   public static final int S_MARKS = 2;
   public static final int S_START = 3;
   public static final int S_PICK = 4;
   public static final int PICK_PINS = 0;
   public static final int PICK_TURN = 1;
   public static final int PICK_WON = 2;
   public static final int PICK_LOST = 3;
   public static final int PICK_VOID = 4;
   public static final int KIND_OWN = 0;
   public static final int KIND_ENEMY = 1;
   public static final int KIND_NEUTRAL = 2;
   public static final String LAND_CRUISER = "landcruiser:landcruiser";
   public static final String SUBURBAN = "suburban:suburban";
   public static final List<String> DEFAULT_MODELS = List.of(
      "fordmustang69:fordmustang69", "merc230:merc230", "scout:scout", "vaz2107:vaz2107", "landcruiser:landcruiser", "suburban:suburban"
   );
   private static final Random RANDOM = new Random();
   private static FLPVUgonka.FileState state;
   private static final Set<UUID> LOCKED = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, FLPVUgonka.Car> CARS = new ConcurrentHashMap<>();
   private static final Map<Integer, FLPVUgonka.Track> TRACKS = new LinkedHashMap<>();
   private static final Map<UUID, FLPVUgonka.Session> SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> COOLDOWN = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> BEEPS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SENT_LOCKED = new HashMap<>();
   private static final Map<UUID, Integer> SENT_MARKS = new HashMap<>();
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();
   private static final Set<UUID> PURGE = ConcurrentHashMap.newKeySet();
   private static int nextTrack = 1;
   private static int nextSession = 1;
   private static int ticks;
   private static long nowForTests = -1L;
   private static boolean warnedModels;
   public static final double REPAINT_REACH = 6.0;
   private static volatile boolean lockedDirty = true;

   public static Map<String, Integer> defaultRewards() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("fordmustang69:fordmustang69", 280);
      var0.put("merc230:merc230", 190);
      var0.put("scout:scout", 120);
      var0.put("vaz2107:vaz2107", 140);
      var0.put("landcruiser:landcruiser", 240);
      var0.put("suburban:suburban", 220);
      return var0;
   }

   private static Map<String, Integer> round56Rewards() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("fordmustang69:fordmustang69", 600);
      var0.put("merc230:merc230", 400);
      var0.put("scout:scout", 250);
      return var0;
   }

   public static void migrate(FLPVUgonka.Config var0) {
      if (var0.version < 3) {
         migrateTo3(var0);
      }

      if (var0.version < 4) {
         if (var0.turnInRewards == null) {
            var0.turnInRewards = defaultRewards();
         } else {
            var0.turnInRewards.replaceAll((var0x, var1) -> cheaper(var1));
         }

         var0.turnInRewardDefault = cheaper(var0.turnInRewardDefault);
         var0.version = 4;
      }

      if (var0.version < 5) {
         if (var0.models == null) {
            var0.models = new ArrayList<>(DEFAULT_MODELS);
         }

         if (!var0.models.contains("vaz2107:vaz2107")) {
            var0.models.add("vaz2107:vaz2107");
         }

         if (var0.turnInRewards == null) {
            var0.turnInRewards = defaultRewards();
         } else {
            var0.turnInRewards.putIfAbsent("vaz2107:vaz2107", 140);
         }

         var0.version = 5;
      }

      if (var0.version < 6) {
         if (var0.cooldownMinutes == 15) {
            var0.cooldownMinutes = 9;
         }

         var0.version = 6;
      }

      if (var0.version < 7) {
         if (var0.stolenLifeMinutes <= 0) {
            var0.stolenLifeMinutes = 60;
         }

         if (var0.stolenWarnMinutes <= 0) {
            var0.stolenWarnMinutes = 5;
         }

         var0.version = 7;
      }

      if (var0.version < 8) {
         if (var0.models == null) {
            var0.models = new ArrayList<>(DEFAULT_MODELS);
         }

         if (!var0.models.contains("landcruiser:landcruiser")) {
            var0.models.add("landcruiser:landcruiser");
         }

         if (!var0.models.contains("suburban:suburban")) {
            var0.models.add("suburban:suburban");
         }

         if (var0.turnInRewards == null) {
            var0.turnInRewards = defaultRewards();
         }

         var0.turnInRewards.putIfAbsent("landcruiser:landcruiser", 240);
         var0.turnInRewards.putIfAbsent("suburban:suburban", 220);
         var0.version = 8;
      }

      if (var0.version < 9) {
         if (Math.abs(var0.activeShare - 0.4) < 1.0E-4) {
            var0.activeShare = 0.8;
         }

         if (var0.cooldownMinutes == 9) {
            var0.cooldownMinutes = 6;
         }

         var0.version = 9;
      }
   }

   static int cheaper(int var0) {
      return Math.max(10, (int)Math.round(var0 * 0.7 / 10.0) * 10);
   }

   private static void migrateTo3(FLPVUgonka.Config var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      var1.put("fordmustang69:fordmustang69", 700);
      var1.put("merc230:merc230", 550);
      var1.put("scout:scout", 450);
      if (var0.turnInRewards == null || var0.turnInRewards.equals(var1) || var0.turnInRewards.equals(round56Rewards())) {
         var0.turnInRewards = new LinkedHashMap<>();
         var0.turnInRewards.put("fordmustang69:fordmustang69", 400);
         var0.turnInRewards.put("merc230:merc230", 270);
         var0.turnInRewards.put("scout:scout", 170);
      }

      if (var0.turnInRewardDefault == 500 || var0.turnInRewardDefault == 400) {
         var0.turnInRewardDefault = 270;
      }

      var0.version = 3;
   }

   private FLPVUgonka() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("ugonka.json");
   }

   private static synchronized FLPVUgonka.FileState st() {
      if (state == null) {
         FLPVUgonka.FileState var0 = FLPVJson.read(file(), FLPVUgonka.FileState.class);
         if (var0 == null) {
            var0 = new FLPVUgonka.FileState();
         }

         if (var0.config == null) {
            var0.config = new FLPVUgonka.Config();
         }

         if (var0.points == null) {
            var0.points = new ArrayList<>();
         }

         if (var0.locked == null) {
            var0.locked = new ArrayList<>();
         }

         if (var0.config.models == null || var0.config.models.isEmpty()) {
            var0.config.models = new ArrayList<>(DEFAULT_MODELS);
         }

         var0.points.removeIf(var0x -> var0x == null || var0x.name == null || var0x.name.isBlank());

         for (FLPVUgonka.Point var2 : var0.points) {
            if (var2.vehicle == null) {
               var2.vehicle = "";
            }

            if (var2.model == null) {
               var2.model = "";
            }

            if (var2.dim == null || var2.dim.isBlank()) {
               var2.dim = "minecraft:overworld";
            }

            var2.lastX = Double.NaN;
            var2.lastZ = Double.NaN;
         }

         LOCKED.clear();

         for (String var13 : var0.locked) {
            try {
               LOCKED.add(UUID.fromString(var13));
            } catch (Exception var9) {
            }
         }

         if (var0.cars == null) {
            var0.cars = new ArrayList<>();
         }

         if (var0.purge == null) {
            var0.purge = new ArrayList<>();
         }

         PURGE.clear();

         for (String var14 : var0.purge) {
            UUID var3 = uuid(var14);
            if (var3 != null) {
               PURGE.add(var3);
            }
         }

         migrate(var0.config);
         if (var0.config.turnInRewards == null) {
            var0.config.turnInRewards = defaultRewards();
         }

         CARS.clear();
         long var12 = now();
         long var15 = Math.max(1, var0.config.stolenKeepHours) * 3600000L;

         for (FLPVUgonka.Car var6 : var0.cars) {
            UUID var7 = var6 == null ? null : uuid(var6.id);
            if (var7 != null && (var6.stolenMs <= 0L || LOCKED.contains(var7) || var12 - var6.stolenMs <= var15)) {
               if (var6.model == null) {
                  var6.model = "";
               }

               if (var6.point == null) {
                  var6.point = "";
               }

               if (var6.thief == null) {
                  var6.thief = "";
               }

               if (var6.dim == null || var6.dim.isBlank()) {
                  var6.dim = "minecraft:overworld";
               }

               CARS.put(var7, var6);
            }
         }

         for (FLPVUgonka.Point var17 : var0.points) {
            UUID var18 = uuid(var17.vehicle);
            if (var18 != null && !CARS.containsKey(var18)) {
               FLPVUgonka.Car var8 = new FLPVUgonka.Car();
               var8.id = var18.toString();
               var8.model = var17.model;
               var8.point = var17.name;
               var8.dim = var17.dim;
               var8.spawnMs = var12;
               CARS.put(var18, var8);
            }
         }

         state = var0;
      }

      return state;
   }

   private static synchronized void save() {
      FLPVUgonka.FileState var0 = st();
      var0.locked = new ArrayList<>();

      for (UUID var2 : LOCKED) {
         var0.locked.add(var2.toString());
      }

      var0.cars = new ArrayList<>(CARS.values());
      var0.purge = new ArrayList<>();

      for (UUID var4 : PURGE) {
         var0.purge.add(var4.toString());
      }

      FLPVJson.write(file(), var0, true);
   }

   public static FLPVUgonka.Config config() {
      return st().config;
   }

   public static synchronized List<FLPVUgonka.Point> points() {
      return new ArrayList<>(st().points);
   }

   public static synchronized FLPVUgonka.Point point(String var0) {
      if (var0 == null) {
         return null;
      } else {
         for (FLPVUgonka.Point var2 : st().points) {
            if (var2.name.equalsIgnoreCase(var0.trim())) {
               return var2;
            }
         }

         return null;
      }
   }

   static long now() {
      return nowForTests >= 0L ? nowForTests : System.currentTimeMillis();
   }

   public static void setNowForTests(long var0) {
      nowForTests = var0;
   }

   public static synchronized void resetForTests(boolean var0) {
      TRACKS.clear();
      SESSIONS.clear();
      COOLDOWN.clear();
      BEEPS.clear();
      SENT_LOCKED.clear();
      SENT_MARKS.clear();
      nowForTests = -1L;
      FLPVUgonkaTurnIn.clear();
      if (var0) {
         state = new FLPVUgonka.FileState();
         LOCKED.clear();
         CARS.clear();
         PURGE.clear();
         save();
      } else {
         state = null;
      }
   }

   public static synchronized FLPVUgonka.Point addPoint(String var0, String var1, double var2, double var4, double var6, float var8) {
      FLPVUgonka.FileState var9 = st();
      String var10 = var0 != null && !var0.isBlank() ? var0.trim() : defaultName(var2, var6);
      if (var10.length() > 32) {
         var10 = var10.substring(0, 32);
      }

      if (point(var10) != null) {
         return null;
      } else {
         FLPVUgonka.Point var11 = new FLPVUgonka.Point();
         var11.name = var10;
         var11.dim = var1 == null ? "minecraft:overworld" : var1;
         var11.x = var2;
         var11.y = var4;
         var11.z = var6;
         var11.yaw = var8;
         var11.nextSpawnMs = 0L;
         var9.points.add(var11);
         save();
         return var11;
      }
   }

   private static String defaultName(double var0, double var2) {
      String var4;
      try {
         var4 = FLPVGrid.inside(var0, var2) ? FLPVGrid.cellAt(var0, var2).code() : "U";
      } catch (Throwable var7) {
         var4 = "U";
      }

      int var5 = 1;

      while (true) {
         String var6 = var4 + "-" + var5;
         if (point(var6) == null) {
            return var6;
         }

         var5++;
      }
   }

   public static synchronized boolean removePoint(String var0) {
      FLPVUgonka.Point var1 = point(var0);
      if (var1 == null) {
         return false;
      } else {
         st().points.remove(var1);
         save();
         return true;
      }
   }

   public static synchronized void setActiveShare(double var0) {
      st().config.activeShare = Math.max(0.01, Math.min(1.0, var0));
      save();
   }

   public static synchronized void setCooldownMinutes(int var0) {
      st().config.cooldownMinutes = Math.max(0, var0);
      save();
   }

   public static synchronized Entity forceSpawn(MinecraftServer var0, String var1) {
      FLPVUgonka.Point var2 = point(var1);
      if (var2 == null) {
         return null;
      } else {
         ServerLevel var3 = levelOf(var0, var2.dim);
         if (var3 == null) {
            return null;
         } else {
            UUID var4 = uuid(var2.vehicle);
            if (var4 != null) {
               Entity var5 = var3.getEntity(var4);
               if (var5 != null && LOCKED.contains(var4) && !IvfFleet.hasOccupants(var5)) {
                  IvfFleet.remove(var5);
               }

               LOCKED.remove(var4);
               var2.vehicle = "";
            }

            var2.active = true;
            return spawnAt(var3, var2);
         }
      }
   }

   public static String repaint(ServerPlayer var0, String var1) {
      Entity var2 = repaintTarget(var0);
      if (var2 == null) {
         return "Рядом нет взломанной вами угонки: сядьте в неё или подойдите ближе 6 м.";
      } else {
         FLPVUgonka.Car var3 = CARS.get(var2.getUUID());
         String var4 = var3 != null && !var3.model.isBlank() ? var3.model : IvfFleet.modelId(var2);
         IvfFleet.Model var5 = IvfFleet.model(var4);
         if (var5 != null && var5.paints() != null && var5.paints().size() >= 2) {
            String var6 = var1 == null ? "" : var1.trim();
            if (var6.isEmpty()) {
               MutableComponent var11 = Component.literal("§6[Угонка] §fЦвета «" + IvfFleet.name(var4) + "»: ");

               for (String var13 : var5.paints()) {
                  String var10 = var5.paintNames().getOrDefault(var13, var13);
                  var11.append(
                     Component.literal("§e[" + var10 + "] ").withStyle(var1x -> var1x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/repaint " + var13)))
                  );
               }

               var0.sendSystemMessage(var11);
               return null;
            } else {
               String var7 = null;

               for (String var9 : var5.paints()) {
                  if (var9.equalsIgnoreCase(var6) || var5.paintNames().getOrDefault(var9, var9).equalsIgnoreCase(var6)) {
                     var7 = var9;
                  }
               }

               if (var7 == null) {
                  return "Такого цвета нет: /repaint покажет список.";
               } else if (var7.equals(IvfFleet.paintId(var2))) {
                  return "Машина уже такого цвета.";
               } else {
                  IvfFleet.setPaint(var2, var7);
                  FLPVActionLog.log(var0.getGameProfile().getName(), "Угонка", "перекраска", IvfFleet.name(var4) + " -> " + var7);
                  var0.sendSystemMessage(Component.literal("§a[Угонка] §fМашина перекрашена: §e" + var5.paintNames().getOrDefault(var7, var7) + "§f."));
                  return null;
               }
            }
         } else {
            return "У этой машины нет других цветов.";
         }
      }
   }

   private static Entity repaintTarget(ServerPlayer var0) {
      Entity var1 = IvfFleet.ridden(var0);
      if (var1 != null && CARS.containsKey(var1.getUUID()) && !LOCKED.contains(var1.getUUID())) {
         return var1;
      } else {
         Entity var2 = null;
         double var3 = 36.0;
         String var5 = var0.getGameProfile().getName();

         for (Entry var7 : CARS.entrySet()) {
            FLPVUgonka.Car var8 = (FLPVUgonka.Car)var7.getValue();
            if (var8.stolenMs > 0L && !LOCKED.contains(var7.getKey()) && var5.equals(var8.thief)) {
               Entity var9 = var0.serverLevel().getEntity((UUID)var7.getKey());
               if (var9 != null && !var9.isRemoved()) {
                  double var10 = var9.distanceToSqr(var0);
                  if (var10 <= var3) {
                     var3 = var10;
                     var2 = var9;
                  }
               }
            }
         }

         return var2;
      }
   }

   public static String describe(MinecraftServer var0, FLPVUgonka.Point var1) {
      String var2 = String.format(Locale.ROOT, "%.0f %.0f %.0f", var1.x, var1.y, var1.z);
      UUID var4 = uuid(var1.vehicle);
      String var3;
      if (var4 != null) {
         String var5 = IvfFleet.name(var1.model);
         var3 = (LOCKED.contains(var4) ? "§aстоит заперта§7 (" : "§eвзломана, ещё рядом§7 (") + var5 + ")";
      } else if (!var1.active) {
         var3 = "§8сейчас без машины (не в этом наборе PAY DAY)";
      } else {
         long var7 = var1.nextSpawnMs - now();
         var3 = var7 <= 0L ? "§7ждёт игроков рядом, чтобы поставить машину" : "§7новая машина через " + Math.max(1L, (var7 + 59999L) / 60000L) + " мин";
      }

      return "§6" + var1.name + " §7· " + var2 + " · " + var3;
   }

   static Entity spawnAt(ServerLevel var0, FLPVUgonka.Point var1) {
      long var2 = now();
      ArrayList var4 = new ArrayList();

      for (String var6 : config().models) {
         if (IvfFleet.hasModel(var6)) {
            var4.add(var6);
         }
      }

      if (var4.isEmpty()) {
         if (!warnedModels) {
            warnedModels = true;
            FLPV.LOGGER.warn("Ugonka: IVF knows none of the models {} (IVF absent or too old): no cars at the points", config().models);
         }

         var1.nextSpawnMs = var2 + 60000L;
         return null;
      } else {
         String var10 = (String)var4.get(RANDOM.nextInt(var4.size()));
         IvfFleet.Model var11 = IvfFleet.model(var10);
         String var7 = null;
         if (var11 != null && var11.paints() != null && !var11.paints().isEmpty()) {
            var7 = var11.paints().get(RANDOM.nextInt(var11.paints().size()));
         }

         Entity var8 = IvfFleet.spawn(var0, var10, var7, null, var1.x, var1.y, var1.z, var1.yaw, null);
         if (var8 == null) {
            var1.nextSpawnMs = var2 + 30000L;
            return null;
         } else {
            IvfFleet.setFuel(var8, config().fuel);
            LOCKED.add(var8.getUUID());
            FLPVUgonka.Car var9 = new FLPVUgonka.Car();
            var9.id = var8.getUUID().toString();
            var9.model = var10;
            var9.point = var1.name;
            var9.dim = var1.dim;
            var9.spawnMs = var2;
            CARS.put(var8.getUUID(), var9);
            var1.vehicle = var8.getUUID().toString();
            var1.model = var10;
            var1.missing = 0;
            var1.lastX = var8.getX();
            var1.lastZ = var8.getZ();
            save();
            pushLockedSoon();
            return var8;
         }
      }
   }

   private static void gone(FLPVUgonka.Point var0, long var1, boolean var3) {
      UUID var4 = uuid(var0.vehicle);
      if (var4 != null && var3) {
         LOCKED.remove(var4);
      }

      var0.vehicle = "";
      var0.missing = 0;
      long var5 = var1 + Math.max(0, config().cooldownMinutes) * 60000L;
      var0.nextSpawnMs = var5;
      if (rotating()) {
         var0.active = false;
         if (activeCount() < target()) {
            FLPVUgonka.Point var7 = randomFree(var0);
            FLPVUgonka.Point var8 = var7 != null ? var7 : var0;
            var8.active = true;
            var8.nextSpawnMs = var5;
         }
      }

      save();
      pushLockedSoon();
   }

   static boolean rotating() {
      return config().activeShare < 0.999;
   }

   public static synchronized int target() {
      int var0 = st().points.size();
      if (var0 == 0) {
         return 0;
      } else {
         return !rotating() ? var0 : Math.max(1, Math.min(var0, (int)Math.round(var0 * Math.max(0.0, config().activeShare))));
      }
   }

   public static synchronized int activeCount() {
      int var0 = 0;

      for (FLPVUgonka.Point var2 : st().points) {
         if (var2.active) {
            var0++;
         }
      }

      return var0;
   }

   private static FLPVUgonka.Point randomFree(FLPVUgonka.Point var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVUgonka.Point var3 : st().points) {
         if (var3 != var0 && !var3.active && uuid(var3.vehicle) == null) {
            var1.add(var3);
         }
      }

      return var1.isEmpty() ? null : (FLPVUgonka.Point)var1.get(RANDOM.nextInt(var1.size()));
   }

   private static boolean balance(long var0) {
      boolean var2 = false;
      int var3 = target();

      int var4;
      for (var4 = activeCount(); var4 < var3; var2 = true) {
         FLPVUgonka.Point var5 = randomFree(null);
         if (var5 == null) {
            break;
         }

         var5.active = true;
         var5.nextSpawnMs = var0;
         var4++;
      }

      if (var4 > var3) {
         ArrayList<FLPVUgonka.Point> var8 = new ArrayList<>();

         for (FLPVUgonka.Point var7 : st().points) {
            if (var7.active && uuid(var7.vehicle) == null) {
               var8.add(var7);
            }
         }

         Collections.shuffle(var8, RANDOM);

         for (FLPVUgonka.Point var10 : var8) {
            if (var4 <= var3) {
               break;
            }

            var10.active = false;
            var4--;
            var2 = true;
         }
      }

      return var2;
   }

   public static synchronized int rotate(MinecraftServer var0) {
      FLPVUgonka.FileState var1 = st();
      long var2 = now();
      int var4 = 0;
      HashSet var5 = new HashSet();

      for (FLPVUgonka.Point var7 : var1.points) {
         if (var7.active || uuid(var7.vehicle) != null) {
            var5.add(var7.name);
         }

         var7.vehicle = "";
         var7.missing = 0;
      }

      for (Entry var18 : new ArrayList<>(CARS.entrySet())) {
         UUID var8 = (UUID)var18.getKey();
         FLPVUgonka.Car var9 = (FLPVUgonka.Car)var18.getValue();
         ServerLevel var10 = levelOf(var0, var9.dim);
         Entity var11 = var10 == null ? null : var10.getEntity(var8);
         boolean var12 = LOCKED.contains(var8);
         if (var11 != null && !var11.isRemoved()) {
            if (!IvfFleet.hasOccupants(var11)) {
               if (!var12) {
                  FLPVUgonka.Point var13 = point(var9.point);
                  double var14 = config().leaveRadius;
                  if (var13 == null || var11.distanceToSqr(var13.x, var11.getY(), var13.z) > var14 * var14) {
                     continue;
                  }
               }

               CARS.remove(var8);
               LOCKED.remove(var8);
               IvfFleet.remove(var11);
               var4++;
            }
         } else if (var12) {
            CARS.remove(var8);
            PURGE.add(var8);
            var4++;
         }
      }

      ArrayList var17 = new ArrayList();
      ArrayList var19 = new ArrayList();

      for (FLPVUgonka.Point var22 : var1.points) {
         (var5.contains(var22.name) ? var19 : var17).add(var22);
      }

      Collections.shuffle(var17, RANDOM);
      Collections.shuffle(var19, RANDOM);
      ArrayList var21 = new ArrayList(var17);
      var21.addAll(var19);
      int var23 = target();

      for (int var24 = 0; var24 < var21.size(); var24++) {
         FLPVUgonka.Point var25 = (FLPVUgonka.Point)var21.get(var24);
         var25.active = var24 < var23;
         var25.nextSpawnMs = var2;
      }

      save();
      pushLockedSoon();
      FLPV.LOGGER.info("Ugonka: PAY DAY: {} unpicked cars taken off the points, {} of {} points get new cars", new Object[]{var4, var23, var1.points.size()});
      return var23;
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!PURGE.isEmpty() && !var0.getLevel().isClientSide()) {
         Entity var1 = var0.getEntity();
         if (var1 != null && PURGE.contains(var1.getUUID())) {
            MinecraftServer var2 = var1.getServer();
            if (var2 != null) {
               var2.execute(() -> {
                  synchronized (FLPVUgonka.class) {
                     if (PURGE.remove(var1.getUUID())) {
                        if (!var1.isRemoved() && !IvfFleet.hasOccupants(var1)) {
                           IvfFleet.remove(var1);
                        }

                        LOCKED.remove(var1.getUUID());
                        save();
                        pushLockedSoon();
                     }
                  }
               });
            }
         }
      }
   }

   public static synchronized void tickPoints(MinecraftServer var0) {
      long var1 = now();
      if (balance(var1)) {
         save();
      }

      for (FLPVUgonka.Point var4 : st().points) {
         ServerLevel var5 = levelOf(var0, var4.dim);
         if (var5 != null) {
            UUID var6 = uuid(var4.vehicle);
            if (var6 != null) {
               Entity var7 = var5.getEntity(var6);
               if (var7 != null && !var7.isRemoved()) {
                  var4.missing = 0;
                  var4.lastX = var7.getX();
                  var4.lastZ = var7.getZ();
                  if (!IvfFleet.isDestroyed(var7) && !IvfFleet.isWreck(var7)) {
                     double var12 = var7.getX() - var4.x;
                     double var13 = var7.getZ() - var4.z;
                     if (var12 * var12 + var13 * var13 > config().leaveRadius * config().leaveRadius) {
                        gone(var4, var1, false);
                     }
                  } else {
                     gone(var4, var1, true);
                  }
               } else {
                  double var8 = Double.isNaN(var4.lastX) ? var4.x : var4.lastX;
                  double var10 = Double.isNaN(var4.lastZ) ? var4.z : var4.lastZ;
                  if (entitiesLoadedAround(var5, var8, var10)) {
                     if (++var4.missing >= 5) {
                        gone(var4, var1, true);
                     }
                  } else {
                     var4.missing = 0;
                  }
               }
            } else if (var4.active && var1 >= var4.nextSpawnMs && var5.areEntitiesLoaded(ChunkPos.asLong((int)Math.floor(var4.x) >> 4, (int)Math.floor(var4.z) >> 4))
               )
             {
               spawnAt(var5, var4);
            }
         }
      }
   }

   public static synchronized void tickStolenLife(MinecraftServer var0, long var1) {
      FLPVUgonka.Config var3 = config();
      if (var3.stolenLifeMinutes > 0 && !CARS.isEmpty()) {
         long var4 = var3.stolenLifeMinutes * 60000L;
         long var6 = Math.max(0, var3.stolenWarnMinutes) * 60000L;
         boolean var8 = false;

         for (Entry var10 : new ArrayList<>(CARS.entrySet())) {
            UUID var11 = (UUID)var10.getKey();
            FLPVUgonka.Car var12 = (FLPVUgonka.Car)var10.getValue();
            if (var12.stolenMs > 0L && !LOCKED.contains(var11)) {
               long var13 = var12.stolenMs + var4 - var1;
               if (var13 > 0L) {
                  if (!var12.warned && var13 <= var6) {
                     var12.warned = true;
                     ServerPlayer var17 = var12.thief != null && !var12.thief.isBlank() ? var0.getPlayerList().getPlayerByName(var12.thief) : null;
                     if (var17 != null) {
                        var17.sendSystemMessage(
                           Component.literal(
                              "§e[Угонка] Угнанная машина пропадёт через " + Math.max(1L, (var13 + 59999L) / 60000L) + " мин: сдайте её в зоне ящиков."
                           )
                        );
                     }

                     var8 = true;
                  }
               } else {
                  ServerLevel var15 = levelOf(var0, var12.dim);
                  Entity var16 = var15 == null ? null : var15.getEntity(var11);
                  if (var16 != null && !var16.isRemoved()) {
                     if (IvfFleet.hasOccupants(var16)) {
                        continue;
                     }

                     CARS.remove(var11);
                     IvfFleet.remove(var16);
                  } else {
                     CARS.remove(var11);
                     PURGE.add(var11);
                  }

                  FLPV.LOGGER
                     .info("Ugonka: the stolen car {} ({}) was not turned in for {} min and is gone", new Object[]{var11, var12.model, var3.stolenLifeMinutes});
                  var8 = true;
               }
            }
         }

         if (var8) {
            save();
            pushLockedSoon();
         }
      }
   }

   private static boolean entitiesLoadedAround(ServerLevel var0, double var1, double var3) {
      int var5 = (int)Math.floor(var1) >> 4;
      int var6 = (int)Math.floor(var3) >> 4;

      for (int var7 = -1; var7 <= 1; var7++) {
         for (int var8 = -1; var8 <= 1; var8++) {
            if (!var0.areEntitiesLoaded(ChunkPos.asLong(var5 + var7, var6 + var8))) {
               return false;
            }
         }
      }

      return true;
   }

   public static boolean isLocked(UUID var0) {
      st();
      return var0 != null && LOCKED.contains(var0);
   }

   public static boolean isUgonkaCar(UUID var0) {
      st();
      return var0 != null && CARS.containsKey(var0);
   }

   public static FLPVUgonka.Car car(UUID var0) {
      st();
      return var0 == null ? null : CARS.get(var0);
   }

   public static List<FLPVUgonka.Car> pickedCars() {
      st();
      ArrayList var0 = new ArrayList();
      if (CARS.isEmpty()) {
         return var0;
      } else {
         for (Entry var2 : CARS.entrySet()) {
            if (!LOCKED.contains(var2.getKey())) {
               var0.add((FLPVUgonka.Car)var2.getValue());
            }
         }

         return var0;
      }
   }

   public static int rewardFor(String var0) {
      FLPVUgonka.Config var1 = config();
      Integer var2 = var0 != null && var1.turnInRewards != null ? var1.turnInRewards.get(var0) : null;
      return Math.max(0, var2 != null ? var2 : var1.turnInRewardDefault);
   }

   private static synchronized void forgetOldStolen(long var0) {
      long var2 = Math.max(1, config().stolenKeepHours) * 3600000L;
      if (CARS.entrySet().removeIf(var4 -> var4.getValue().stolenMs > 0L && !LOCKED.contains(var4.getKey()) && var0 - var4.getValue().stolenMs > var2)) {
         save();
      }
   }

   static synchronized void forgetCar(UUID var0) {
      st();
      if (var0 != null && CARS.remove(var0) != null) {
         save();
      }
   }

   public static Entity lockedVehicleOf(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         st();
         if (LOCKED.isEmpty()) {
            return null;
         } else if (LOCKED.contains(var0.getUUID())) {
            return var0;
         } else {
            Entity var1 = var0.getRootVehicle();
            if (var1 != null && var1 != var0 && LOCKED.contains(var1.getUUID())) {
               return var1;
            } else {
               Entity var2 = IvfFleet.vehicleOf(var0);
               return var2 != null && LOCKED.contains(var2.getUUID()) ? var2 : null;
            }
         }
      }
   }

   public static void lock(Entity var0) {
      if (var0 != null) {
         st();
         LOCKED.add(var0.getUUID());
         save();
         pushLockedSoon();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onMount(EntityMountEvent var0) {
      try {
         if (!var0.isMounting() || var0.getLevel().isClientSide() || var0.getEntityBeingMounted() == null) {
            return;
         }

         Entity var1 = lockedVehicleOf(var0.getEntityBeingMounted());
         if (var1 == null) {
            return;
         }

         var0.setCanceled(true);
         if (var0.getEntityMounting() instanceof ServerPlayer var2 && lockpickHand(var2) != null) {
            if (!pickActive(var2.getUUID())) {
               startPick(var2, var1);
            }

            return;
         }

         if (var0.getEntityMounting() instanceof ServerPlayer var5) {
            tellLocked(var5);
         }
      } catch (Throwable var4) {
      }
   }

   private static void tellLocked(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = TOLD.get(var0.getUUID());
      if (var3 == null || var1 - var3 > 1500L) {
         TOLD.put(var0.getUUID(), var1);
         var0.displayClientMessage(Component.literal("§c[Угонка] Машина заперта — нужна отмычка."), true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteract(EntityInteract var0) {
      pickByClick(var0, var0.getTarget());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractAt(EntityInteractSpecific var0) {
      pickByClick(var0, var0.getTarget());
   }

   private static void pickByClick(PlayerInteractEvent var0, Entity var1) {
      try {
         if (var0.getLevel().isClientSide() || !(var0.getEntity() instanceof ServerPlayer var2 && var1 != null)) {
            return;
         }

         Entity var5 = lockedVehicleOf(var1);
         if (var5 == null) {
            return;
         }

         var0.setCanceled(true);
         var0.setCancellationResult(InteractionResult.CONSUME);
         if (lockpickHand(var2) == null) {
            tellLocked(var2);
            return;
         }

         if (!pickActive(var2.getUUID())) {
            startPick(var2, var5);
         }
      } catch (Throwable var4) {
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent var0) {
      try {
         if (var0.getLevel().isClientSide()) {
            return;
         }

         Entity var1 = var0.getEntity();
         if (var1 == null) {
            return;
         }

         RemovalReason var2 = var1.getRemovalReason();
         if (var2 == null || !var2.shouldDestroy()) {
            return;
         }

         UUID var3 = var1.getUUID();
         if (!LOCKED.contains(var3) && !CARS.containsKey(var3) && !BEEPS.containsKey(var3) && !PURGE.contains(var3) && !tracked(var3)) {
            return;
         }

         vehicleRemoved(var3);
      } catch (Throwable var4) {
      }
   }

   private static synchronized boolean tracked(UUID var0) {
      if (TRACKS.isEmpty()) {
         return false;
      } else {
         for (FLPVUgonka.Track var2 : TRACKS.values()) {
            if (var2.vehicle.equals(var0)) {
               return true;
            }
         }

         return false;
      }
   }

   public static void release(UUID var0) {
      if (var0 != null) {
         forgetCar(var0);
         vehicleRemoved(var0);
      }
   }

   public static synchronized void vehicleRemoved(UUID var0) {
      if (var0 != null) {
         st();
         boolean var1 = LOCKED.remove(var0);
         if (CARS.remove(var0) != null) {
            var1 = true;
         }

         if (PURGE.remove(var0)) {
            var1 = true;
         }

         long var2 = now();

         for (FLPVUgonka.Point var5 : st().points) {
            if (var0.toString().equals(var5.vehicle)) {
               gone(var5, var2, true);
               var1 = false;
            }
         }

         if (var1) {
            save();
            pushLockedSoon();
         }

         TRACKS.values().removeIf(var1x -> var1x.vehicle.equals(var0));
         BEEPS.remove(var0);
      }
   }

   public static boolean pickActive(UUID var0) {
      return var0 != null && SESSIONS.containsKey(var0);
   }

   public static InteractionHand lockpickHand(ServerPlayer var0) {
      if (var0.getMainHandItem().is((Item)FLPVItems.LOCKPICK.get())) {
         return InteractionHand.MAIN_HAND;
      } else {
         return var0.getOffhandItem().is((Item)FLPVItems.LOCKPICK.get()) ? InteractionHand.OFF_HAND : null;
      }
   }

   public static double radiusOf(Entity var0) {
      double[] var1 = IvfFleet.size(IvfFleet.modelId(var0));
      double var2 = Math.max(var1[0], var1[2]) / 2.0;
      double var4 = Math.max((double)var0.getBbWidth(), 1.0) / 2.0;
      return Math.max(var2, var4);
   }

   public static boolean inReach(ServerPlayer var0, Entity var1, double var2) {
      double var4 = radiusOf(var1);
      double var6 = var0.getX() - var1.getX();
      double var8 = var0.getZ() - var1.getZ();
      double var10 = var0.getY() - var1.getY();
      return Math.abs(var10) > 4.0 ? false : Math.sqrt(var6 * var6 + var8 * var8) <= var4 + var2;
   }

   public static Entity lockedTargetOf(ServerPlayer var0) {
      st();
      ArrayList<UUID> var1 = new ArrayList<>(LOCKED);
      if (FLPVVehicleKeys.config().enabled && FLPVVehicleKeys.config().lockpickOpensKeyLock) {
         var1.addAll(FLPVVehicleKeys.lockedIds());
      }

      if (var1.isEmpty()) {
         return null;
      } else {
         Vec3 var2 = var0.getEyePosition();
         Vec3 var3 = Vec3.directionFromRotation(var0.getXRot(), var0.getYRot());
         Entity var4 = null;
         double var5 = Double.MAX_VALUE;
         double var7 = config().pickReach;

         for (UUID var10 : var1) {
            Entity var11 = var0.serverLevel().getEntity(var10);
            if (var11 != null && !var11.isRemoved() && inReach(var0, var11, var7)) {
               double var12 = radiusOf(var11);
               Vec3 var14 = var11.position().add(0.0, Math.max(0.6, var11.getBbHeight() / 2.0), 0.0);
               Vec3 var15 = var14.subtract(var2);
               double var16 = var15.dot(var3);
               if (!(var16 <= 0.0)) {
                  double var18 = var15.subtract(var3.scale(var16)).length();
                  if (var18 <= var12 * 0.95 + 0.5 && var16 < var5) {
                     var5 = var16;
                     var4 = var11;
                  }
               }
            }
         }

         return var4;
      }
   }

   public static String startPick(ServerPlayer var0, Entity var1) {
      String var2 = checkStart(var0, var1);
      if (var2 != null) {
         var0.displayClientMessage(Component.literal("§c[Угонка] " + var2), true);
         return var2;
      } else {
         abort(var0.getUUID());
         FLPVLockpickGame.Params var3 = FLPVLockpickGame.defaults();
         long var4 = RANDOM.nextLong();
         int var6 = nextSession++;
         SESSIONS.put(var0.getUUID(), new FLPVUgonka.Session(var6, var0.getUUID(), var1.getUUID(), var1.getId(), var4, var3, System.currentTimeMillis()));
         String var7 = IvfFleet.name(IvfFleet.modelId(var1));
         FLPVApps.send(var0, "ugon", 3, var6x -> {
            var6x.writeVarInt(var6);
            var6x.writeInt(var1.getId());
            var6x.writeFloat(FLPVLockpickGame.sweetCenter(var4, 0));
            var6x.writeDouble(FLPVLockpickGame.startPhase(var4, 0));
            var6x.writeVarInt(var3.pins());
            var6x.writeVarInt(var3.slips());
            var6x.writeVarInt(var3.periodMs());
            var6x.writeFloat(var3.periodGrowth());
            var6x.writeFloat(var3.width());
            var6x.writeFloat(var3.shrink());
            var6x.writeFloat(var3.minWidth());
            var6x.writeVarInt(var3.graceMs());
            var6x.writeVarInt(var3.turnMs());
            var6x.writeUtf(var7 == null ? "" : var7, 60);
         });
         var0.serverLevel().playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.5F, 1.8F);
         return null;
      }
   }

   private static String checkStart(ServerPlayer var0, Entity var1) {
      if (var0 == null || var1 == null || var1.isRemoved()) {
         return "Машины нет.";
      } else if (!var0.isAlive() || var0.isSpectator()) {
         return "Сейчас нельзя.";
      } else if (lockpickHand(var0) == null) {
         return "Нужна отмычка в руке.";
      } else {
         if (!isLocked(var1.getUUID())) {
            String var2 = FLPVVehicleKeys.enemyPickRefusal(var0, var1);
            if (var2 != null) {
               return var2;
            }
         }

         if (var0.isPassenger()) {
            return "Сначала выйдите из техники.";
         } else if (var1.level() == var0.level() && inReach(var0, var1, config().pickReach + 0.75)) {
            long var8 = System.currentTimeMillis();
            Long var4 = COOLDOWN.get(var0.getUUID());
            if (var4 != null && var8 < var4) {
               return "Руки дрожат: подождите " + Math.max(1L, (var4 - var8 + 999L) / 1000L) + " с.";
            } else {
               for (FLPVUgonka.Session var6 : SESSIONS.values()) {
                  if (var6.vehicle().equals(var1.getUUID()) && !var6.player().equals(var0.getUUID())) {
                     return "Этот замок уже кто-то вскрывает.";
                  }
               }

               try {
                  if (FLPVHaul.carriedBy(var0) != null) {
                     return "Руки заняты ящиком.";
                  }
               } catch (Throwable var7) {
               }

               return null;
            }
         } else {
            return "Подойдите к машине ближе.";
         }
      }
   }

   public static void abort(UUID var0) {
      if (var0 != null) {
         SESSIONS.remove(var0);
      }
   }

   public static long[] sessionForTests(UUID var0) {
      FLPVUgonka.Session var1 = SESSIONS.get(var0);
      return var1 == null ? null : new long[]{var1.id(), var1.seed(), var1.startMs()};
   }

   public static void backdateForTests(UUID var0, long var1) {
      FLPVUgonka.Session var3 = SESSIONS.get(var0);
      if (var3 != null) {
         var3.clock.backdate(var1);
      }
   }

   public static void clearCooldownsForTests() {
      COOLDOWN.clear();
   }

   public static boolean pickInput(ServerPlayer var0, int var1, int var2, int var3) {
      return pickInput(var0, var1, var2, var3, System.currentTimeMillis());
   }

   public static boolean pickInput(ServerPlayer var0, int var1, int var2, int var3, long var4) {
      FLPVUgonka.Session var6 = SESSIONS.get(var0.getUUID());
      if (var6 != null && var6.id() == var2) {
         Entity var7 = var0.serverLevel().getEntity(var6.vehicle());
         if (var7 == null || var7.isRemoved()) {
            SESSIONS.remove(var0.getUUID());
            return false;
         } else if (!isLocked(var7.getUUID()) && !FLPVVehicleKeys.isLocked(var7)) {
            SESSIONS.remove(var0.getUUID());
            var0.displayClientMessage(Component.literal("§e[Угонка] Машину уже открыли."), true);
            return false;
         } else {
            int var8 = FLPVPressClock.toleranceFor(var0);
            switch (var1) {
               case 2:
                  SESSIONS.remove(var0.getUUID());
                  COOLDOWN.put(var0.getUUID(), var4 + 1500L);
                  return false;
               case 3:
                  if (!var6.clock.begin(var4)) {
                     voidPick(var0, var6, var4);
                  }

                  return false;
               case 4:
                  if (var6.doneAtMs < 0 && var6.clock.press(var4, var3, 120, var8) == FLPVPressClock.Verdict.OK) {
                     FLPVLockpickGame.Params var11 = var6.params();
                     if (FLPVLockpickGame.inSweet(var6.seed(), var11, var6.pin, var6.pinStartMs, var3)) {
                        var6.pin++;
                        var6.pinStartMs = var3;
                        if (var6.pin >= var11.pins()) {
                           var6.doneAtMs = var3;
                        }
                     } else {
                        var6.slips++;
                        var6.pinStartMs = var3;
                        if (var6.slips >= var11.slips()) {
                           SESSIONS.remove(var0.getUUID());
                           sendPick(var0, var6, 3);
                           COOLDOWN.put(var0.getUUID(), var4 + Math.max(0, config().failCooldownSeconds) * 1000L);
                           int var12 = wearLockpick(var0);
                           var0.sendSystemMessage(
                              Component.literal(
                                 "§c[Угонка] Натяжение сорвалось: замок не поддался."
                                    + (var12 > 0 ? " §7Отмычке осталось попыток: " + var12 + "." : (var12 == 0 ? " §7Отмычка сломалась." : ""))
                              )
                           );
                           var0.serverLevel()
                              .playSound(null, var7.getX(), var7.getY(), var7.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.6F, 1.6F);
                           FLPVActionLog.log(var0.getGameProfile().getName(), "Угонка", "взлом замка сорван", var6.pin + " пинов из " + var11.pins());
                           return false;
                        }
                     }

                     sendPick(var0, var6, var6.doneAtMs >= 0 ? 1 : 0);
                     return false;
                  }

                  voidPick(var0, var6, var4);
                  return false;
               case 5:
                  if (var6.doneAtMs >= 0 && var3 >= var6.doneAtMs && var6.clock.press(var4, var3, 0, var8) == FLPVPressClock.Verdict.OK) {
                     var6.turnStartMs = var3;
                     return false;
                  }

                  voidPick(var0, var6, var4);
                  return false;
               case 6:
                  if (var6.turnStartMs >= 0
                     && var3 - var6.turnStartMs >= var6.params().turnMs() - 60
                     && var6.clock.press(var4, var3, 0, var8) == FLPVPressClock.Verdict.OK) {
                     SESSIONS.remove(var0.getUUID());
                     if (!inReach(var0, var7, config().pickReach + 3.0)) {
                        var0.displayClientMessage(Component.literal("§c[Угонка] Вы отошли от машины."), true);
                        sendPick(var0, var6, 4);
                        return false;
                     }

                     boolean var9 = !isLocked(var7.getUUID());
                     if (var9) {
                        String var10 = FLPVVehicleKeys.enemyPickRefusal(var0, var7);
                        if (var10 != null) {
                           var0.displayClientMessage(Component.literal("§c[Угонка] " + var10), true);
                           sendPick(var0, var6, 4);
                           return false;
                        }
                     }

                     sendPick(var0, var6, 2);
                     if (config().successCostsUse) {
                        wearLockpick(var0);
                     }

                     if (var9) {
                        FLPVVehicleKeys.pickedByEnemy(var0, var7);
                        COOLDOWN.put(var0.getUUID(), var4 + Math.max(0, FLPVVehicleKeys.config().enemyPickCooldownSeconds) * 1000L);
                     } else {
                        unlock(var0, var7);
                     }

                     return true;
                  }

                  voidPick(var0, var6, var4);
                  return false;
               default:
                  return false;
            }
         }
      } else {
         return false;
      }
   }

   private static void voidPick(ServerPlayer var0, FLPVUgonka.Session var1, long var2) {
      SESSIONS.remove(var0.getUUID());
      COOLDOWN.put(var0.getUUID(), var2 + Math.max(0, config().failCooldownSeconds) * 1000L);
      var0.displayClientMessage(Component.literal("§c[Угонка] Попытка не засчитана."), true);
      sendPick(var0, var1, 4);
   }

   private static void sendPick(ServerPlayer var0, FLPVUgonka.Session var1, int var2) {
      int var3 = Math.min(var1.pin, var1.params().pins() - 1);
      float var4 = FLPVLockpickGame.sweetCenter(var1.seed(), var3);
      double var5 = FLPVLockpickGame.startPhase(var1.seed(), var3);
      FLPVApps.send(var0, "ugon", 4, var5x -> {
         var5x.writeVarInt(var1.id());
         var5x.writeByte(var2);
         var5x.writeVarInt(var1.clock.presses());
         var5x.writeVarInt(var1.pin);
         var5x.writeVarInt(var1.slips);
         var5x.writeVarInt(var1.pinStartMs);
         var5x.writeFloat(var4);
         var5x.writeDouble(var5);
      });
   }

   private static int wearLockpick(ServerPlayer var0) {
      InteractionHand var1 = lockpickHand(var0);
      ItemStack var2 = var1 == null ? ItemStack.EMPTY : var0.getItemInHand(var1);
      if (var2.isEmpty()) {
         for (ItemStack var4 : var0.getInventory().items) {
            if (var4.is((Item)FLPVItems.LOCKPICK.get())) {
               var2 = var4;
               break;
            }
         }
      }

      if (var2.isEmpty()) {
         return -1;
      } else if (var0.getAbilities().instabuild) {
         return var2.getMaxDamage() - var2.getDamageValue();
      } else {
         InteractionHand var5 = var1 == null ? InteractionHand.MAIN_HAND : var1;
         var2.hurtAndBreak(1, var0, var1x -> var1x.broadcastBreakEvent(var5));
         return var2.isEmpty() ? 0 : var2.getMaxDamage() - var2.getDamageValue();
      }
   }

   public static synchronized void unlock(ServerPlayer var0, Entity var1) {
      UUID var2 = var1.getUUID();
      LOCKED.remove(var2);
      FLPVUgonka.Car var3 = CARS.get(var2);
      if (var3 != null) {
         var3.stolenMs = now();
         var3.thief = var0 == null ? "" : var0.getGameProfile().getName();
      }

      save();
      pushLockedSoon();
      ServerLevel var4 = (ServerLevel)var1.level();
      var4.playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.8F, 1.5F);
      int var5 = Math.max(0, config().alarmTicks);
      if (var5 > 0 && !IvfFleet.alarm(var1, var5)) {
         BEEPS.put(var2, var5);
      }

      FLPVTeam var6 = var0 == null ? FLPVTeam.NONE : FLPVTeams.teamOf(var0);
      startTrack(var4, var1, var6, now());
      if (var0 != null) {
         var0.sendSystemMessage(Component.literal("§a[Угонка] Замок вскрыт! §eСработала сигнализация — машина видна на карте, уезжайте."));
         FLPVActionLog.log(
            var0.getGameProfile().getName(),
            "Угонка",
            "вскрыл замок машины",
            IvfFleet.name(IvfFleet.modelId(var1)) + " у " + (int)var1.getX() + " " + (int)var1.getZ()
         );
      }
   }

   public static boolean beeping(UUID var0) {
      return var0 != null && BEEPS.containsKey(var0);
   }

   private static void tickBeeps(MinecraftServer var0) {
      if (!BEEPS.isEmpty()) {
         Iterator var1 = BEEPS.entrySet().iterator();

         while (var1.hasNext()) {
            Entry var2 = (Entry)var1.next();
            int var3 = (Integer)var2.getValue() - 1;
            if (var3 <= 0) {
               var1.remove();
            } else {
               var2.setValue(var3);
               if (var3 % 10 == 0) {
                  for (ServerLevel var5 : var0.getAllLevels()) {
                     Entity var6 = var5.getEntity((UUID)var2.getKey());
                     if (var6 != null) {
                        float var7 = var3 / 10 % 2 == 0 ? 1.7F : 1.25F;
                        var5.playSound(
                           null,
                           var6.getX(),
                           var6.getY() + 1.0,
                           var6.getZ(),
                           (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.get(),
                           SoundSource.NEUTRAL,
                           3.0F,
                           var7
                        );
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   public static synchronized FLPVUgonka.Track startTrack(ServerLevel var0, Entity var1, FLPVTeam var2, long var3) {
      TRACKS.values().removeIf(var1x -> var1x.vehicle.equals(var1.getUUID()));
      FLPVUgonka.Track var5 = new FLPVUgonka.Track(
         nextTrack++, var1.getUUID(), var0.dimension().location().toString(), var2 == null ? FLPVTeam.NONE : var2, var3
      );
      var5.x = var1.getX();
      var5.z = var1.getZ();
      FLPVTeam var6 = FLPVGrid.ownerAt(var5.x, var5.z);
      if (!var6.isPlayable()) {
         var5.kind = 2;
         var5.audience = FLPVTeam.NONE;
      } else if (var6 != var5.thief && var5.thief != FLPVTeam.ADM) {
         var5.kind = 1;
         var5.audience = var6;
         notifyDefenders(var0.getServer(), var6);
      } else {
         var5.kind = 0;
         var5.audience = var5.thief.isPlayable() ? var5.thief : var6;
      }

      var5.kindStartMs = var3;
      TRACKS.put(var5.id, var5);
      return var5;
   }

   private static void notifyDefenders(MinecraftServer var0, FLPVTeam var1) {
      try {
         FLPVIndustry.notifyTeam(var0, var1, "§6[Угонка] §cНа вашей территории угнали машину! §7Она отмечена на карте, пока не уедет с вашей земли.");
      } catch (Throwable var3) {
      }
   }

   public static synchronized void tickTracks(MinecraftServer var0, long var1) {
      if (!TRACKS.isEmpty()) {
         FLPVUgonka.Config var3 = config();
         long var4 = Math.max(1, var3.markSeconds) * 1000L;
         Iterator var6 = TRACKS.values().iterator();

         while (var6.hasNext()) {
            FLPVUgonka.Track var7 = (FLPVUgonka.Track)var6.next();
            ServerLevel var8 = levelOf(var0, var7.dim);
            Entity var9 = var8 == null ? null : var8.getEntity(var7.vehicle);
            if (var9 != null) {
               if (var9.isRemoved() || IvfFleet.isDestroyed(var9) || IvfFleet.isWreck(var9)) {
                  var6.remove();
                  continue;
               }

               var7.x = var9.getX();
               var7.z = var9.getZ();
            }

            if (var1 - var7.startMs > Math.max(1, var3.trackMaxMinutes) * 60000L) {
               var6.remove();
            } else {
               FLPVTeam var10 = FLPVGrid.ownerAt(var7.x, var7.z);
               switch (var7.kind) {
                  case 0:
                     if (var1 - var7.kindStartMs >= var4) {
                        var6.remove();
                     }
                     break;
                  case 1:
                     if (var10 != var7.audience) {
                        var6.remove();
                     }
                     break;
                  default:
                     if (var10.isPlayable()) {
                        if (var10 != var7.thief && var7.thief != FLPVTeam.ADM) {
                           var7.kind = 1;
                           var7.audience = var10;
                           var7.kindStartMs = var1;
                           notifyDefenders(var0, var10);
                        } else {
                           var6.remove();
                        }
                     }
               }
            }
         }
      }
   }

   public static boolean neutralShowing(long var0, int var2, int var3) {
      if (var0 < 0L) {
         return false;
      } else {
         long var4 = Math.max(1, var2) * 1000L;
         long var6 = Math.max(var2, Math.max(1, var3)) * 1000L;
         return var0 % var6 < var4;
      }
   }

   public static synchronized List<FLPVUgonka.Mark> marksFor(ServerPlayer var0, long var1) {
      ArrayList var3 = new ArrayList();
      if (TRACKS.isEmpty()) {
         return var3;
      } else {
         FLPVTeam var4 = FLPVTeams.teamOf(var0);
         String var5 = var0.level().dimension().location().toString();
         FLPVUgonka.Config var6 = config();

         for (FLPVUgonka.Track var8 : TRACKS.values()) {
            if (var8.dim.equals(var5)) {
               boolean var9 = switch (var8.kind) {
                  case 0 -> var4 == var8.audience && var1 - var8.kindStartMs < Math.max(1, var6.markSeconds) * 1000L;
                  case 1 -> var4 == var8.audience;
                  default -> neutralShowing(var1 - var8.kindStartMs, var6.markSeconds, var6.neutralEverySeconds);
               };
               if (var9) {
                  var3.add(new FLPVUgonka.Mark(var8.id, var8.x, var8.z, var8.kind));
               }
            }
         }

         return var3;
      }
   }

   public static synchronized List<FLPVUgonka.Track> tracksForTests() {
      return new ArrayList<>(TRACKS.values());
   }

   private static void pushLockedSoon() {
      lockedDirty = true;
   }

   public static List<float[]> lockedAround(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      if (LOCKED.isEmpty()) {
         return var1;
      } else {
         for (UUID var3 : LOCKED) {
            Entity var4 = var0.serverLevel().getEntity(var3);
            if (var4 != null && !var4.isRemoved() && !(var4.distanceToSqr(var0) > 25600.0)) {
               var1.add(new float[]{var4.getId(), (float)radiusOf(var4)});
               if (var1.size() >= 64) {
                  break;
               }
            }
         }

         return var1;
      }
   }

   private static void sync(MinecraftServer var0, boolean var1) {
      long var2 = now();

      for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
         List<float[]> var6 = lockedAround(var5);
         int var7 = 1;

         for (float[] var9 : var6) {
            var7 = var7 * 31 + (int)var9[0] * 7 + Float.floatToIntBits(var9[1]);
         }

         Integer var11 = SENT_LOCKED.get(var5.getUUID());
         if (var1 || var11 == null || var11 != var7) {
            SENT_LOCKED.put(var5.getUUID(), var7);
            FLPVApps.send(var5, "ugon", 1, var1x -> {
               var1x.writeVarInt(var6.size());

               for (float[] var3 : var6) {
                  var1x.writeInt((int)var3[0]);
                  var1x.writeFloat(var3[1]);
               }
            });
         }

         List<FLPVUgonka.Mark> var12 = marksFor(var5, var2);
         Integer var10 = SENT_MARKS.get(var5.getUUID());
         if (!var12.isEmpty() || var10 != null && var10 != 0) {
            SENT_MARKS.put(var5.getUUID(), var12.size());
            FLPVApps.send(var5, "ugon", 2, var1x -> {
               var1x.writeVarInt(var12.size());

               for (FLPVUgonka.Mark var3 : var12) {
                  var1x.writeVarInt(var3.id());
                  var1x.writeFloat((float)var3.x());
                  var1x.writeFloat((float)var3.z());
                  var1x.writeByte(var3.kind());
               }
            });
         }
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         int var3 = var2.readInt();
         Entity var4 = var0.level().getEntity(var3);
         Entity var5 = lockedVehicleOf(var4);
         if (var5 == null) {
            var0.displayClientMessage(Component.literal("§7[Угонка] Эта машина не заперта."), true);
            return;
         }

         startPick(var0, var5);
      } else if (var1 >= 2 && var1 <= 6) {
         int var6 = var2.readVarInt();
         int var7 = var2.readVarInt();
         pickInput(var0, var1, var6, var7);
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      synchronized (FLPVUgonka.class) {
         state = null;
         st();
      }

      TRACKS.clear();
      SESSIONS.clear();
      BEEPS.clear();
      SENT_LOCKED.clear();
      SENT_MARKS.clear();
      FLPVUgonkaTurnIn.clear();
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         SENT_LOCKED.remove(var1.getUUID());
         SENT_MARKS.remove(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         SESSIONS.remove(var1.getUUID());
         SENT_LOCKED.remove(var1.getUUID());
         SENT_MARKS.remove(var1.getUUID());
         TOLD.remove(var1.getUUID());
         FLPVUgonkaTurnIn.logout(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();

         try {
            tickBeeps(var1);
            tickPickers(var1);
            ticks++;
            if (ticks % 5 == 0) {
               FLPVUgonkaTurnIn.tick(var1, now());
            }

            if (ticks % 20 != 0) {
               return;
            }

            st();
            long var2 = now();
            tickPoints(var1);
            tickStolenLife(var1, var2);
            tickTracks(var1, var2);
            if (ticks % 1200 == 0) {
               forgetOldStolen(var2);
            }

            boolean var4 = ticks % 200 == 0;
            sync(var1, var4 || lockedDirty);
            lockedDirty = false;
            SESSIONS.values().removeIf(var0x -> System.currentTimeMillis() - var0x.startMs() > 120000L);
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("Ugonka tick failed: {}", var5.toString());
         }
      }
   }

   private static void tickPickers(MinecraftServer var0) {
      if (!SESSIONS.isEmpty() && ticks % 6 == 0) {
         for (FLPVUgonka.Session var2 : SESSIONS.values()) {
            ServerPlayer var3 = var0.getPlayerList().getPlayer(var2.player());
            if (var3 != null) {
               var3.swing(ticks / 6 % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
               if (ticks / 6 % 3 == 0) {
                  var3.serverLevel()
                     .playSound(null, var3.getX(), var3.getY() + 1.0, var3.getZ(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.25F, 1.9F);
               }
            }
         }
      }
   }

   static ServerLevel levelOf(MinecraftServer var0, String var1) {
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

   public static UUID uuid(String var0) {
      if (var0 != null && !var0.isBlank()) {
         try {
            return UUID.fromString(var0);
         } catch (Exception var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static synchronized Set<String> names() {
      LinkedHashSet var0 = new LinkedHashSet();

      for (FLPVUgonka.Point var2 : st().points) {
         var0.add(var2.name);
      }

      return var0;
   }

   public static final class Car {
      public String id = "";
      public String model = "";
      public String point = "";
      public String dim = "minecraft:overworld";
      public long spawnMs;
      public long stolenMs;
      public String thief = "";
      public boolean warned;
   }

   public static final class Config {
      public int version = 9;
      public int cooldownMinutes = 6;
      public double leaveRadius = 64.0;
      public double fuel = 0.5;
      public List<String> models = new ArrayList<>(FLPVUgonka.DEFAULT_MODELS);
      public int alarmTicks = 100;
      public int markSeconds = 10;
      public int neutralEverySeconds = 30;
      public int trackMaxMinutes = 30;
      public double pickReach = 3.0;
      public int failCooldownSeconds = 5;
      public boolean successCostsUse = true;
      public Map<String, Integer> turnInRewards = FLPVUgonka.defaultRewards();
      public int turnInRewardDefault = 190;
      public int turnInFactionMaterials = 10;
      public int hourlyLimitDollars = 750;
      public double turnInSeconds = 3.0;
      public int stolenKeepHours = 72;
      public int stolenLifeMinutes = 60;
      public int stolenWarnMinutes = 5;
      public double activeShare = 0.8;
   }

   private static final class FileState {
      FLPVUgonka.Config config = new FLPVUgonka.Config();
      List<FLPVUgonka.Point> points = new ArrayList<>();
      List<String> locked = new ArrayList<>();
      List<FLPVUgonka.Car> cars = new ArrayList<>();
      List<String> purge = new ArrayList<>();
   }

   public record Mark(int id, double x, double z, int kind) {
   }

   public static final class Point {
      public String name = "";
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;
      public float yaw;
      public String vehicle = "";
      public String model = "";
      public long nextSpawnMs;
      public boolean active = true;
      public transient int missing;
      public transient double lastX = Double.NaN;
      public transient double lastZ = Double.NaN;
   }

   private static final class Session {
      private final int id;
      private final UUID player;
      private final UUID vehicle;
      private final int entityId;
      private final long seed;
      private final FLPVLockpickGame.Params params;
      final FLPVPressClock clock;
      int pin;
      int slips;
      int pinStartMs;
      int doneAtMs = -1;
      int turnStartMs = -1;

      Session(int var1, UUID var2, UUID var3, int var4, long var5, FLPVLockpickGame.Params var7, long var8) {
         this.id = var1;
         this.player = var2;
         this.vehicle = var3;
         this.entityId = var4;
         this.seed = var5;
         this.params = var7;
         this.clock = new FLPVPressClock(var8, 128);
      }

      int id() {
         return this.id;
      }

      UUID player() {
         return this.player;
      }

      UUID vehicle() {
         return this.vehicle;
      }

      long seed() {
         return this.seed;
      }

      FLPVLockpickGame.Params params() {
         return this.params;
      }

      long startMs() {
         return this.clock.startMs();
      }
   }

   public static final class Track {
      public final int id;
      public final UUID vehicle;
      public final String dim;
      public final FLPVTeam thief;
      public final long startMs;
      public int kind;
      public FLPVTeam audience;
      public long kindStartMs;
      public double x;
      public double z;

      Track(int var1, UUID var2, String var3, FLPVTeam var4, long var5) {
         this.id = var1;
         this.vehicle = var2;
         this.dim = var3;
         this.thief = var4;
         this.startMs = var5;
      }
   }
}
