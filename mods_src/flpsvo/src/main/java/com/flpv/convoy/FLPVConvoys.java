package com.flpv.convoy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.ivf.IvfFleet;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;

public final class FLPVConvoys {
   public static final int VERSION = 11;
   public static final int MAX_SPAWNS = 4;
   public static final int MAX_ROUTE = 200;
   public static final int MAX_CLASSES = 32;
   public static final int MAX_VEHICLES = 12;
   public static final int MAX_BOTS = 8;
   public static final int MAX_NAME = 32;
   public static final float DEFAULT_BOT_HP = 15.0F;
   static final float OLD_DEFAULT_BOT_HP = 40.0F;
   public static final double DEFAULT_INTERVAL_HOURS = 2.0;
   private static FLPVConvoys.Config config;

   private FLPVConvoys() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("convoys.json");
   }

   public static synchronized FLPVConvoys.Config config() {
      if (config == null) {
         load();
      }

      return config;
   }

   public static synchronized void load() {
      FLPVConvoys.Config var0 = null;

      try {
         var0 = FLPVJson.read(file(), FLPVConvoys.Config.class);
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("Convoys: the file could not be read, starting with the defaults: {}", var3.toString());
      }

      boolean var1 = var0 == null;
      if (var1) {
         var0 = new FLPVConvoys.Config();
      }

      boolean var2 = migrate(var0);
      config = var0;
      if (var1 || var2) {
         save();
      }
   }

   private static void save() {
      FLPVJson.write(file(), config(), true);
   }

   static boolean migrate(FLPVConvoys.Config var0) {
      boolean var1 = false;
      if (var0.sides == null) {
         var0.sides = new LinkedHashMap<>();
         var1 = true;
      }

      for (ConvoySide var5 : ConvoySide.values()) {
         if (var0.sides.get(var5.id()) == null) {
            var0.sides.put(var5.id(), new FLPVConvoys.Side());
            var1 = true;
         }
      }

      for (FLPVConvoys.Side var11 : var0.sides.values()) {
         if (var11.classes == null) {
            var11.classes = new ArrayList<>();
         }

         if (var11.spawns == null) {
            var11.spawns = new ArrayList<>();
         }

         if (!(var11.intervalHours > 0.0)) {
            var11.intervalHours = 2.0;
         }

         for (FLPVConvoys.ConvoyClass var18 : var11.classes) {
            if (var18.vehicles == null) {
               var18.vehicles = new ArrayList<>();
            }

            if (!(var18.botHp > 0.0F)) {
               var18.botHp = 15.0F;
            }

            for (FLPVConvoys.Vehicle var7 : var18.vehicles) {
               if (var7.kits == null) {
                  var7.kits = new ArrayList<>();
               }

               if (var7.state == null) {
                  var7.state = "";
               }

               if (var7.paint == null) {
                  var7.paint = "";
               }

               var7.bots = Math.max(1, var7.bots);
            }
         }

         for (FLPVConvoys.Spawn var19 : var11.spawns) {
            if (var19.route == null) {
               var19.route = new ArrayList<>();
            }

            if (var19.className == null) {
               var19.className = "";
            }

            if (var19.dim == null || var19.dim.isBlank()) {
               var19.dim = "minecraft:overworld";
            }
         }
      }

      if (var0.ttlMinutes < 1) {
         var0.ttlMinutes = 40;
      }

      if (var0.activeRadius < 32) {
         var0.activeRadius = 256;
      }

      if (var0.idleSeconds < 10) {
         var0.idleSeconds = 300;
      }

      if (!(var0.vehicleGap >= 0.0)) {
         var0.vehicleGap = 3.0;
      }

      if (var0.stalledMinutes < 1) {
         var0.stalledMinutes = 10;
      }

      if (var0.blockedLeaveMinutes < 1) {
         var0.blockedLeaveMinutes = 5;
      }

      if (var0.maxAlivePerSide < 1) {
         var0.maxAlivePerSide = 4;
      }

      if (var0.version < 3) {
         for (FLPVConvoys.Side var12 : var0.sides.values()) {
            for (FLPVConvoys.ConvoyClass var20 : var12.classes) {
               if (var20.botHp == 40.0F) {
                  var20.botHp = 15.0F;
               }
            }
         }
      }

      if (var0.waitMinutes < 1) {
         var0.waitMinutes = 60;
      }

      if (var0.reboardSeconds < 1) {
         var0.reboardSeconds = 30;
      }

      if (var0.materializeRadius < 16) {
         var0.materializeRadius = 192;
      }

      if (var0.dematerializeRadius < var0.materializeRadius) {
         var0.dematerializeRadius = Math.max(256, var0.materializeRadius + 32);
      }

      if (var0.dematerializeSeconds < 5) {
         var0.dematerializeSeconds = 60;
      }

      if (!(var0.virtualSpeed >= 1.0) || var0.virtualSpeed > 40.0) {
         var0.virtualSpeed = 10.0;
      }

      if (var0.crateRewardDollars < 0) {
         var0.crateRewardDollars = 400;
      }

      if (var0.crateRewardMaterials < 0) {
         var0.crateRewardMaterials = 200;
      }

      if (var0.crateExtraGunKindsMin < 0) {
         var0.crateExtraGunKindsMin = 2;
      }

      if (var0.crateExtraGunKindsMax < var0.crateExtraGunKindsMin) {
         var0.crateExtraGunKindsMax = Math.max(4, var0.crateExtraGunKindsMin);
      }

      if (var0.crateCigarettesMin < 0) {
         var0.crateCigarettesMin = 40;
      }

      if (var0.crateCigarettesMax < var0.crateCigarettesMin) {
         var0.crateCigarettesMax = Math.max(80, var0.crateCigarettesMin);
      }

      if (var0.escortDetectRadius < 20 || var0.escortDetectRadius > 256) {
         var0.escortDetectRadius = 100;
      }

      if (var0.escortOrbitMin < 8) {
         var0.escortOrbitMin = 25;
      }

      if (var0.escortOrbitMax < var0.escortOrbitMin + 5) {
         var0.escortOrbitMax = Math.max(60, var0.escortOrbitMin + 5);
      }

      if (!(var0.escortJinkSeconds >= 0.5) || var0.escortJinkSeconds > 30.0) {
         var0.escortJinkSeconds = 4.0;
      }

      if (var0.escortRetreatExtra < 0) {
         var0.escortRetreatExtra = 40;
      }

      if (var0.escortLoseSeconds < 1) {
         var0.escortLoseSeconds = 8;
      }

      if (var0.version < 8) {
         if (var0.materializeRadius == 192) {
            var0.materializeRadius = 256;
         }

         if (var0.dematerializeRadius == 256) {
            var0.dematerializeRadius = 320;
         }
      }

      if (var0.visibleMargin < 0 || var0.visibleMargin > 512) {
         var0.visibleMargin = 64;
      }

      if (var0.dematerializeHysteresis < 0 || var0.dematerializeHysteresis > 512) {
         var0.dematerializeHysteresis = 64;
      }

      if (var0.materializeRetrySeconds < 0 || var0.materializeRetrySeconds > 120) {
         var0.materializeRetrySeconds = 1;
      }

      if (var0.version < 10) {
         for (FLPVConvoys.Side var13 : var0.sides.values()) {
            if (var13.intervalHours == 4.0) {
               var13.intervalHours = 2.0;
            }

            for (FLPVConvoys.ConvoyClass var21 : var13.classes) {
               if (var21.botHp == 25.0F) {
                  var21.botHp = 15.0F;
               }
            }
         }
      }

      if (var0.version < 11 && var0.reboardSeconds == 20) {
         var0.reboardSeconds = 30;
      }

      if (var0.version != 11) {
         var0.version = 11;
         var1 = true;
      }

      return var1;
   }

   public static synchronized void setForTests(FLPVConvoys.Config var0) {
      config = var0 == null ? new FLPVConvoys.Config() : var0;
      migrate(config);
   }

   public static synchronized FLPVConvoys.Side side(ConvoySide var0) {
      FLPVConvoys.Config var1 = config();
      return var1.sides.computeIfAbsent(var0.id(), var0x -> new FLPVConvoys.Side());
   }

   public static synchronized FLPVConvoys.ConvoyClass findClass(ConvoySide var0, String var1) {
      if (var1 == null) {
         return null;
      } else {
         for (FLPVConvoys.ConvoyClass var3 : side(var0).classes) {
            if (var3.name.equalsIgnoreCase(var1.trim())) {
               return var3;
            }
         }

         return null;
      }
   }

   public static synchronized FLPVConvoys.Spawn findSpawn(ConvoySide var0, String var1) {
      if (var1 == null) {
         return null;
      } else {
         for (FLPVConvoys.Spawn var3 : side(var0).spawns) {
            if (var3.name.equalsIgnoreCase(var1.trim())) {
               return var3;
            }
         }

         return null;
      }
   }

   public static List<FLPVConvoys.Vehicle> ordered(FLPVConvoys.ConvoyClass var0) {
      ArrayList<FLPVConvoys.Vehicle> var1 = new ArrayList<>(var0.vehicles);
      var1.sort((var0x, var1x) -> Integer.compare(var0x.slot, var1x.slot));
      return var1;
   }

   private static String cleanName(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim();
         if (!var1.isEmpty() && var1.length() <= 32) {
            for (int var2 = 0; var2 < var1.length(); var2++) {
               if (Character.isISOControl(var1.charAt(var2)) || var1.charAt(var2) == '"' || var1.charAt(var2) == '\\') {
                  return null;
               }
            }

            return var1;
         } else {
            return null;
         }
      }
   }

   public static synchronized String addClass(ConvoySide var0, String var1) {
      String var2 = cleanName(var1);
      if (var2 == null) {
         return "Имя класса: 1-32 символов без кавычек.";
      } else {
         FLPVConvoys.Side var3 = side(var0);
         if (findClass(var0, var2) != null) {
            return "Класс «" + var2 + "» уже есть.";
         } else if (var3.classes.size() >= 32) {
            return "Не больше 32 классов на сторону.";
         } else {
            FLPVConvoys.ConvoyClass var4 = new FLPVConvoys.ConvoyClass();
            var4.name = var2;
            var3.classes.add(var4);
            save();
            return null;
         }
      }
   }

   public static synchronized String removeClass(ConvoySide var0, String var1) {
      FLPVConvoys.ConvoyClass var2 = findClass(var0, var1);
      if (var2 == null) {
         return "Нет класса «" + var1 + "».";
      } else {
         FLPVConvoys.Side var3 = side(var0);
         var3.classes.remove(var2);

         for (FLPVConvoys.Spawn var5 : var3.spawns) {
            if (var2.name.equalsIgnoreCase(var5.className)) {
               var5.className = "";
            }
         }

         save();
         return null;
      }
   }

   public static synchronized String setClassHp(ConvoySide var0, String var1, double var2) {
      FLPVConvoys.ConvoyClass var4 = findClass(var0, var1);
      if (var4 == null) {
         return "Нет класса «" + var1 + "».";
      } else if (var2 >= 1.0 && var2 <= 1000.0) {
         var4.botHp = (float)var2;
         save();
         return null;
      } else {
         return "HP бота: от 1 до 1000.";
      }
   }

   public static synchronized String setClassCrate(ConvoySide var0, String var1, boolean var2) {
      FLPVConvoys.ConvoyClass var3 = findClass(var0, var1);
      if (var3 == null) {
         return "Нет класса «" + var1 + "».";
      } else {
         var3.crate = var2;
         save();
         return null;
      }
   }

   public static int maxBots(String var0) {
      IvfFleet.Model var1 = IvfFleet.model(var0);
      return var1 == null ? 0 : Math.min(8, var1.seats());
   }

   public static synchronized String addVehicle(ConvoySide var0, String var1, String var2, int var3, int var4, String var5, List<String> var6, String var7) {
      FLPVConvoys.ConvoyClass var8 = findClass(var0, var1);
      if (var8 == null) {
         return "Нет класса «" + var1 + "».";
      } else if (!IvfFleet.available()) {
         return "IVF на сервере не найден: техники нет.";
      } else if (!IvfFleet.hasModel(var2)) {
         return "IVF не знает модель «" + var2 + "» (/fp convoy class vehicle add подсказывает по Tab).";
      } else if (var3 >= 1 && var3 <= 99) {
         for (FLPVConvoys.Vehicle var10 : var8.vehicles) {
            if (var10.slot == var3) {
               return "Место " + var3 + " уже занято (" + var10.model + "). Сначала уберите ту машину.";
            }
         }

         if (var8.vehicles.size() >= 12) {
            return "Не больше 12 машин в классе.";
         } else {
            int var12 = maxBots(var2);
            if (var4 < 1 || var4 > var12) {
               return "Ботов в машине «" + var2 + "»: от 1 до " + var12 + " (мест " + var12 + ").";
            } else {
               if (var7 != null && !var7.isEmpty()) {
                  try {
                     TagParser.parseTag(var7);
                  } catch (Exception var11) {
                     return "Сохранённая машина не читается как NBT.";
                  }
               }

               FLPVConvoys.Vehicle var13 = new FLPVConvoys.Vehicle();
               var13.model = var2;
               var13.paint = var5 == null ? "" : var5;
               var13.kits = var6 == null ? new ArrayList<>() : new ArrayList<>(var6);
               var13.state = var7 == null ? "" : var7;
               var13.slot = var3;
               var13.bots = var4;
               var8.vehicles.add(var13);
               save();
               return null;
            }
         }
      } else {
         return "Место в колонне: от 1 (голова) до 99.";
      }
   }

   public static synchronized String removeVehicle(ConvoySide var0, String var1, int var2) {
      FLPVConvoys.ConvoyClass var3 = findClass(var0, var1);
      if (var3 == null) {
         return "Нет класса «" + var1 + "».";
      } else {
         boolean var4 = var3.vehicles.removeIf(var1x -> var1x.slot == var2);
         if (!var4) {
            return "В классе нет машины на месте " + var2 + ".";
         } else {
            save();
            return null;
         }
      }
   }

   public static synchronized String addSpawn(ConvoySide var0, String var1, String var2, double var3, double var5, double var7, float var9) {
      String var10 = cleanName(var1);
      if (var10 == null) {
         return "Имя точки: 1-32 символов без кавычек.";
      } else {
         FLPVConvoys.Side var11 = side(var0);
         if (findSpawn(var0, var10) != null) {
            return "Точка «" + var10 + "» уже есть.";
         } else if (var11.spawns.size() >= 4) {
            return "Не больше 4 точек спавна на сторону.";
         } else {
            FLPVConvoys.Spawn var12 = new FLPVConvoys.Spawn();
            var12.name = var10;
            var12.dim = var2;
            var12.x = var3;
            var12.y = var5;
            var12.z = var7;
            var12.yaw = var9;
            var12.lastSpawnMs = System.currentTimeMillis();
            var11.spawns.add(var12);
            save();
            return null;
         }
      }
   }

   public static synchronized String removeSpawn(ConvoySide var0, String var1) {
      FLPVConvoys.Spawn var2 = findSpawn(var0, var1);
      if (var2 == null) {
         return "Нет точки «" + var1 + "».";
      } else {
         side(var0).spawns.remove(var2);
         save();
         return null;
      }
   }

   public static synchronized String setSpawnClass(ConvoySide var0, String var1, String var2) {
      FLPVConvoys.Spawn var3 = findSpawn(var0, var1);
      if (var3 == null) {
         return "Нет точки «" + var1 + "».";
      } else {
         if (var2 != null && !var2.isBlank() && !var2.equalsIgnoreCase("auto")) {
            FLPVConvoys.ConvoyClass var4 = findClass(var0, var2);
            if (var4 == null) {
               return "Нет класса «" + var2 + "».";
            }

            var3.className = var4.name;
         } else {
            var3.className = "";
         }

         save();
         return null;
      }
   }

   public static synchronized String setSpawnEnabled(ConvoySide var0, String var1, boolean var2) {
      FLPVConvoys.Spawn var3 = findSpawn(var0, var1);
      if (var3 == null) {
         return "Нет точки «" + var1 + "».";
      } else {
         var3.enabled = var2;
         save();
         return null;
      }
   }

   public static synchronized String routeAdd(ConvoySide var0, String var1, double var2, double var4, double var6) {
      FLPVConvoys.Spawn var8 = findSpawn(var0, var1);
      if (var8 == null) {
         return "Нет точки «" + var1 + "».";
      } else if (var8.route.size() >= 200) {
         return "Не больше 200 точек в маршруте.";
      } else {
         if (!var8.route.isEmpty()) {
            FLPVConvoys.Pt var9 = var8.route.get(var8.route.size() - 1);
            if (Math.abs(var9.x - var2) < 0.5 && Math.abs(var9.z - var6) < 0.5) {
               return "Эта точка совпадает с прошлой.";
            }
         }

         var8.route.add(new FLPVConvoys.Pt(var2, var4, var6));
         save();
         return null;
      }
   }

   public static synchronized String routeClear(ConvoySide var0, String var1) {
      FLPVConvoys.Spawn var2 = findSpawn(var0, var1);
      if (var2 == null) {
         return "Нет точки «" + var1 + "».";
      } else {
         var2.route.clear();
         save();
         return null;
      }
   }

   public static synchronized String setInterval(ConvoySide var0, double var1) {
      if (var1 >= 0.05 && var1 <= 720.0) {
         side(var0).intervalHours = var1;
         save();
         return null;
      } else {
         return "Интервал: от 0,05 до 720 часов.";
      }
   }

   public static synchronized String setSideEnabled(ConvoySide var0, boolean var1) {
      side(var0).enabled = var1;
      save();
      return null;
   }

   public static synchronized void setEnabled(boolean var0) {
      config().enabled = var0;
      save();
   }

   static synchronized void markSpawned(ConvoySide var0, String var1, long var2, boolean var4) {
      FLPVConvoys.Spawn var5 = findSpawn(var0, var1);
      if (var5 != null) {
         var5.lastSpawnMs = var2;
         if (var4 && (var5.className == null || var5.className.isEmpty())) {
            var5.nextClass = Math.floorMod(var5.nextClass + 1, Math.max(1, side(var0).classes.size()));
         }

         save();
      }
   }

   static synchronized FLPVConvoys.ConvoyClass peekClass(ConvoySide var0, FLPVConvoys.Spawn var1) {
      if (var1.className != null && !var1.className.isEmpty()) {
         return findClass(var0, var1.className);
      } else {
         List var2 = side(var0).classes;
         return var2.isEmpty() ? null : (FLPVConvoys.ConvoyClass)var2.get(Math.floorMod(var1.nextClass, var2.size()));
      }
   }

   static CompoundTag stateOf(FLPVConvoys.Vehicle var0) {
      if (var0.state != null && !var0.state.isEmpty()) {
         try {
            CompoundTag var1 = TagParser.parseTag(var0.state);
            var1.remove("IvfTrunk");
            return var1;
         } catch (Exception var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static String describe(FLPVConvoys.ConvoyClass var0) {
      StringBuilder var1 = new StringBuilder(var0.name)
         .append(" (HP бота ")
         .append(String.format(Locale.ROOT, "%.0f", var0.botHp))
         .append(var0.crate ? ", ящик" : "")
         .append("):");
      if (var0.vehicles.isEmpty()) {
         return var1.append(" пусто").toString();
      } else {
         for (FLPVConvoys.Vehicle var3 : ordered(var0)) {
            var1.append(" [").append(var3.slot).append("] ").append(var3.model).append(" x").append(var3.bots);
         }

         return var1.toString();
      }
   }

   public static final class Config {
      public int version = 11;
      public boolean enabled = true;
      public int ttlMinutes = 40;
      public int activeRadius = 256;
      public int idleSeconds = 300;
      public double vehicleGap = 3.0;
      public int stalledMinutes = 10;
      public int blockedLeaveMinutes = 5;
      public int maxAlivePerSide = 4;
      public int waitMinutes = 60;
      public int reboardSeconds = 30;
      public int materializeRadius = 256;
      public int dematerializeRadius = 320;
      public int dematerializeSeconds = 60;
      public double virtualSpeed = 10.0;
      public int crateRewardDollars = 400;
      public int crateRewardMaterials = 200;
      public int crateExtraGunKindsMin = 2;
      public int crateExtraGunKindsMax = 4;
      public int crateCigarettesMin = 40;
      public int crateCigarettesMax = 80;
      public Map<String, FLPVConvoys.Side> sides = new LinkedHashMap<>();
      public boolean escortEnabled = true;
      public int escortDetectRadius = 100;
      public int escortOrbitMin = 25;
      public int escortOrbitMax = 60;
      public double escortJinkSeconds = 4.0;
      public int escortRetreatExtra = 40;
      public int escortLoseSeconds = 8;
      public boolean radiiFollowView = true;
      public int visibleMargin = 64;
      public int dematerializeHysteresis = 64;
      public boolean stagedMaterialize = true;
      public boolean zoneHandOver = true;
      public int materializeRetrySeconds = 1;
      public boolean watchChunks = true;
   }

   public static final class ConvoyClass {
      public String name = "";
      public float botHp = 15.0F;
      public boolean crate = true;
      public List<FLPVConvoys.Vehicle> vehicles = new ArrayList<>();
   }

   public static final class Pt {
      public double x;
      public double y;
      public double z;

      public Pt() {
      }

      public Pt(double var1, double var3, double var5) {
         this.x = var1;
         this.y = var3;
         this.z = var5;
      }
   }

   public static final class Side {
      public boolean enabled = true;
      public double intervalHours = 2.0;
      public List<FLPVConvoys.ConvoyClass> classes = new ArrayList<>();
      public List<FLPVConvoys.Spawn> spawns = new ArrayList<>();
   }

   public static final class Spawn {
      public String name = "";
      public boolean enabled = true;
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;
      public float yaw;
      public String className = "";
      public int nextClass;
      public long lastSpawnMs;
      public List<FLPVConvoys.Pt> route = new ArrayList<>();
   }

   public static final class Vehicle {
      public String model = "";
      public String paint = "";
      public List<String> kits = new ArrayList<>();
      public String state = "";
      public int slot = 1;
      public int bots = 1;
   }
}
