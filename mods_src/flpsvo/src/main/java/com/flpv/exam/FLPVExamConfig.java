package com.flpv.exam;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class FLPVExamConfig {
   public static final int VERSION = 3;
   private static FLPVExamConfig.Data data;

   public static FLPVExamConfig.Places sideOf(FLPVExamConfig.Data var0, String var1, boolean var2) {
      if (var1 == null) {
         return null;
      } else {
         FLPVExamConfig.Places var3 = var0.sides.get(var1);
         if (var3 == null && var2) {
            var0.sides.put(var1, var3 = new FLPVExamConfig.Places());
         }

         return var3;
      }
   }

   public static FLPVExamConfig.Point spot(FLPVExamConfig.Data var0, String var1, String var2) {
      FLPVExamConfig.Places var3 = sideOf(var0, var2, false);
      FLPVExamConfig.Point var10000;
      if (var3 == null) {
         var10000 = null;
      } else {
         switch (var1) {
            case "weapon":
               var10000 = var3.weaponSpot;
               break;
            case "drive":
               var10000 = var3.driveStart;
               break;
            default:
               var10000 = var3.airStart;
         }
      }

      FLPVExamConfig.Point var4 = var10000;
      if (var4 != null) {
         var10000 = var4;
      } else {
         switch (var1) {
            case "weapon":
               var10000 = var0.weaponSpot;
               break;
            case "drive":
               var10000 = var0.driveStart;
               break;
            default:
               var10000 = var0.airStart;
         }
      }

      return var10000;
   }

   public static List<FLPVExamConfig.Point> route(FLPVExamConfig.Data var0, String var1, String var2) {
      FLPVExamConfig.Places var3 = sideOf(var0, var2, false);
      List var10000;
      if (var3 == null) {
         var10000 = null;
      } else {
         switch (var1) {
            case "drive":
               var10000 = var3.driveRoute;
               break;
            case "air":
               var10000 = var3.airRoute;
               break;
            default:
               var10000 = var3.obstacleRoute;
         }
      }

      List var4 = var10000;
      if (var4 != null && !var4.isEmpty()) {
         var10000 = var4;
      } else {
         switch (var1) {
            case "drive":
               var10000 = var0.driveRoute;
               break;
            case "air":
               var10000 = var0.airRoute;
               break;
            default:
               var10000 = var0.obstacleRoute;
         }
      }

      return var10000;
   }

   public static boolean ownPlaces(FLPVExamConfig.Data var0, String var1, String var2) {
      FLPVExamConfig.Places var3 = sideOf(var0, var2, false);
      if (var3 == null) {
         return false;
      } else {
         return switch (var1) {
            case "weapon" -> var3.weaponSpot != null;
            case "drive" -> var3.driveStart != null || !var3.driveRoute.isEmpty();
            case "air" -> var3.airStart != null || !var3.airRoute.isEmpty();
            default -> !var3.obstacleRoute.isEmpty();
         };
      }
   }

   public static String sideName(String var0) {
      return "red".equals(var0) ? "РФ" : ("blue".equals(var0) ? "НАТО" : "ОБЩИЙ");
   }

   private FLPVExamConfig() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("licence_exams.json");
   }

   public static synchronized FLPVExamConfig.Data get() {
      if (data == null) {
         FLPVExamConfig.Data var0 = FLPVJson.read(file(), FLPVExamConfig.Data.class);
         boolean var1 = var0 == null;
         if (var0 == null) {
            var0 = new FLPVExamConfig.Data();
         }

         if (var0.version < 3) {
            if (var0.version < 2) {
               var0.weaponMinutes = var0.driveMinutes = var0.airMinutes = var0.obstacleMinutes = 20;
            }

            if (var0.version < 3) {
               var0.slotsDrive = 5;
               var0.slotsAir = 1;
            }

            var0.version = 3;
            var1 = true;
         }

         fix(var0);
         data = var0;
         if (var1) {
            FLPVJson.write(file(), var0, true);
         }
      }

      return data;
   }

   private static void fix(FLPVExamConfig.Data var0) {
      if (var0.driveVehicle == null) {
         var0.driveVehicle = (new FLPVExamConfig.Data()).driveVehicle;
      }

      if (var0.airVehicle == null) {
         var0.airVehicle = (new FLPVExamConfig.Data()).airVehicle;
      }

      if (var0.weaponGuns == null) {
         var0.weaponGuns = new HashMap<>();
      }

      if (var0.driveRoute == null) {
         var0.driveRoute = new ArrayList<>();
      }

      if (var0.airRoute == null) {
         var0.airRoute = new ArrayList<>();
      }

      if (var0.obstacleRoute == null) {
         var0.obstacleRoute = new ArrayList<>();
      }

      if (var0.sides == null) {
         var0.sides = new HashMap<>();
      }

      var0.sides.values().removeIf(Objects::isNull);
      ArrayList<List<FLPVExamConfig.Point>> var1 = new ArrayList<>(List.of(var0.driveRoute, var0.airRoute, var0.obstacleRoute));

      for (FLPVExamConfig.Places var3 : var0.sides.values()) {
         if (var3.driveRoute == null) {
            var3.driveRoute = new ArrayList<>();
         }

         if (var3.airRoute == null) {
            var3.airRoute = new ArrayList<>();
         }

         if (var3.obstacleRoute == null) {
            var3.obstacleRoute = new ArrayList<>();
         }

         var1.add(var3.driveRoute);
         var1.add(var3.airRoute);
         var1.add(var3.obstacleRoute);
      }

      for (List<FLPVExamConfig.Point> var5 : var1) {
         var5.removeIf(Objects::isNull);

         while (var5.size() > 64) {
            var5.remove(var5.size() - 1);
         }
      }

      var0.priceWeapon = Math.max(0, var0.priceWeapon);
      var0.priceDrive = Math.max(0, var0.priceDrive);
      var0.priceAir = Math.max(0, var0.priceAir);
      var0.slotsWeapon = Math.max(1, Math.min(16, var0.slotsWeapon));
      var0.slotsDrive = Math.max(1, Math.min(8, var0.slotsDrive));
      var0.slotsAir = Math.max(1, Math.min(4, var0.slotsAir));
      var0.failCooldownSeconds = Math.max(0, var0.failCooldownSeconds);
      var0.startGapSeconds = Math.max(0, Math.min(600, var0.startGapSeconds));
      var0.hitsPerGun = Math.max(1, Math.min(200, var0.hitsPerGun));
      var0.weaponRadius = clamp(var0.weaponRadius, 8.0, 200.0);
      var0.driveRadius = clamp(var0.driveRadius, 4.0, 100.0);
      var0.airRadius = clamp(var0.airRadius, 10.0, 300.0);
      var0.obstacleRadius = clamp(var0.obstacleRadius, 2.0, 50.0);
      var0.driveMarker = clamp(var0.driveMarker, 1.5, 20.0);
      var0.airRing = clamp(var0.airRing, 3.0, 40.0);
      var0.obstacleMarker = clamp(var0.obstacleMarker, 1.0, 10.0);
      var0.finalRadius = clamp(var0.finalRadius, 2.0, 30.0);
      var0.obstacleFinal = clamp(var0.obstacleFinal, 1.0, 10.0);
      var0.landRadius = clamp(var0.landRadius, 3.0, 40.0);
      var0.warnSeconds = Math.max(1, Math.min(60, var0.warnSeconds));
      var0.hardFactor = clamp(var0.hardFactor, 1.2, 10.0);
      var0.weaponMinutes = Math.max(1, Math.min(60, var0.weaponMinutes));
      var0.driveMinutes = Math.max(1, Math.min(60, var0.driveMinutes));
      var0.airMinutes = Math.max(1, Math.min(60, var0.airMinutes));
      var0.obstacleMinutes = Math.max(1, Math.min(60, var0.obstacleMinutes));
      var0.landSpeed = clamp(var0.landSpeed, 0.3, 10.0);
      var0.landSeconds = Math.max(0, Math.min(20, var0.landSeconds));
      var0.slotSpacing = clamp(var0.slotSpacing, 3.0, 40.0);
      var0.npcDistance = clamp(var0.npcDistance, 2.0, 12.0);
   }

   private static double clamp(double var0, double var2, double var4) {
      return Double.isNaN(var0) ? var2 : Math.max(var2, Math.min(var4, var0));
   }

   public static synchronized void save() {
      if (data != null) {
         FLPVJson.write(file(), data, true);
      }
   }

   public static synchronized void reload() {
      FLPVJson.flushForTests();
      data = null;
      get();
   }

   public static synchronized void normalize() {
      if (data != null) {
         fix(data);
      }
   }

   public static synchronized void setForTests(FLPVExamConfig.Data var0) {
      data = var0 == null ? new FLPVExamConfig.Data() : var0;
      fix(data);
   }

   public static final class Data {
      public int version = 3;
      public boolean enabled = true;
      public int priceWeapon = 240;
      public int priceDrive = 240;
      public int priceAir = 400;
      public int slotsWeapon = 4;
      public int slotsDrive = 5;
      public int slotsAir = 1;
      public int startGapSeconds = 60;
      public int failCooldownSeconds = 60;
      public int hitsPerGun = 25;
      public double weaponRadius = 40.0;
      public double driveRadius = 14.0;
      public double airRadius = 60.0;
      public double obstacleRadius = 6.0;
      public double driveMarker = 5.0;
      public double airRing = 10.0;
      public double obstacleMarker = 2.0;
      public double finalRadius = 6.0;
      public double obstacleFinal = 2.5;
      public double landRadius = 9.0;
      public int warnSeconds = 6;
      public double hardFactor = 2.0;
      public int weaponMinutes = 20;
      public int driveMinutes = 20;
      public int airMinutes = 20;
      public int obstacleMinutes = 20;
      public double landSpeed = 1.5;
      public int landSeconds = 2;
      public Map<String, String> driveVehicle = new HashMap<>(Map.of("red", "uaz469:uaz469", "blue", "humvee:m1167"));
      public Map<String, String> airVehicle = new HashMap<>(Map.of("red", "mi8:mi8", "blue", "ah1z:ah1z"));
      public Map<String, List<String>> weaponGuns = new HashMap<>();
      public double slotSpacing = 7.0;
      public double npcDistance = 6.0;
      public FLPVExamConfig.Point weaponSpot;
      public FLPVExamConfig.Point driveStart;
      public FLPVExamConfig.Point airStart;
      public List<FLPVExamConfig.Point> driveRoute = new ArrayList<>();
      public List<FLPVExamConfig.Point> airRoute = new ArrayList<>();
      public List<FLPVExamConfig.Point> obstacleRoute = new ArrayList<>();
      public Map<String, FLPVExamConfig.Places> sides = new HashMap<>();
   }

   public static final class Places {
      public FLPVExamConfig.Point weaponSpot;
      public FLPVExamConfig.Point driveStart;
      public FLPVExamConfig.Point airStart;
      public List<FLPVExamConfig.Point> driveRoute = new ArrayList<>();
      public List<FLPVExamConfig.Point> airRoute = new ArrayList<>();
      public List<FLPVExamConfig.Point> obstacleRoute = new ArrayList<>();
   }

   public static final class Point {
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;
      public float yaw;

      public Point() {
      }

      public Point(String var1, double var2, double var4, double var6, float var8) {
         this.dim = var1;
         this.x = var2;
         this.y = var4;
         this.z = var6;
         this.yaw = var8;
      }

      public FLPVExamConfig.Point copy() {
         return new FLPVExamConfig.Point(this.dim, this.x, this.y, this.z, this.yaw);
      }
   }
}
