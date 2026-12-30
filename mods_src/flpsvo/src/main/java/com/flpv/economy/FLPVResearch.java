package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipeLaunch;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.fpsvo.campaign.SvoPhases;
import com.fpsvo.campaign.SvoTree;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVResearch {
   public static final String APP = "res";
   public static final int C_STATE = 1;
   public static final int C_UNLOCK = 2;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int BRANCH_VEHICLES = 0;
   public static final int BRANCH_WEAPONS = 1;
   public static final int BRANCH_ATTACH = 2;
   public static final int ST_FREE = 0;
   public static final int ST_OPEN = 1;
   public static final int ST_LOCKED = 2;
   static final List<String> ARMED_START = List.of(
      "humvee:m1167_m2",
      "humvee:m1167_mk19",
      "humvee:m1036_tow",
      "humvee:m1167_crows",
      "humvee:m1046_tow",
      "humvee:m1114_m2",
      "tigr:gaz_tiger_m",
      "brdm2:brdm2",
      "sprutb:sprutb",
      "scorpion:scorpion_ags",
      "scorpion:scorpion_kord",
      "bm21:bm21",
      "himars:himars"
   );
   static final Map<String, Integer> ARMOUR_RED = Map.of("btr80:btr80up", 75, "bmp2:bmp2", 113, "t72:t72a", 150, "t72:t72av", 150);
   static final Map<String, Integer> ARMOUR_BLUE = Map.of("bradley:m2a3", 113, "abrams:m1a2", 150);
   private static final Pattern GUN_ID = Pattern.compile("GunId\\s*:\\s*\"([^\"]+)\"");
   private static FLPVResearch.FileState state = new FLPVResearch.FileState();
   private static boolean loaded;
   private static boolean dirty;
   public static final String START_GUN_RED = "maxstuff:ak107";
   public static final String START_GUN_BLUE = "tacz:urgi";
   public static final int UAZ469_RED = 8;
   static final List<String> FREE_UNARMED = List.of("uaz469:uaz469", "uaz452:uaz452", "humvee:m1167", "humvee:m1114");
   static final Map<String, Integer> TOWED_POINTS = Map.of("ivf:tow_m220", 30, "ivf:mortar_2b14", 20, "ivf:mortar_2b11", 35);
   public static volatile int gateEpoch;
   public static final double EARN_FACTOR = earnFactor();
   private static final Map<String, Object[]> NODE_CACHE = new ConcurrentHashMap<>();
   private static final long NODE_CACHE_MS = 5000L;
   public static final String FPV_BATTERY = "fullfud:fpv_battery";
   public static final List<String> FPV_DRONES = List.of("fullfud:fpv_drone_rpg26", "fullfud:fpv_drone_strike_x4");
   public static final String FPV_BATTERY_DENIED = "Сначала исследуйте FPV-дрон (КПК, Фракции, Прокачка).";
   public static final String CAMERA_DRONE = "fullfud:camera_drone";
   public static final String CAMERA_CONTROLLER = "fullfud:camera_drone_controller";
   public static final String CAMERA_BATTERY = "fullfud:camera_drone_battery";

   private static Map<String, Map<String, Integer>> defaultSideVehiclePoints() {
      HashMap<String, Integer> var0 = new HashMap<>(Map.of("toyota:toyota", 15, "paz3205:paz3205", 20, "tigr:gaz_tiger_m", 25));
      var0.putAll(ARMOUR_RED);
      return new HashMap<>(Map.of("red", var0, "blue", new HashMap<>(ARMOUR_BLUE)));
   }

   private FLPVResearch() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("research.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVResearch.FileState var0 = FLPVJson.read(file(), FLPVResearch.FileState.class);
         if (var0 != null) {
            if (var0.config == null) {
               var0.config = new FLPVResearch.Config();
            }

            int var1 = var0.config.version;
            if (var0.config.version < 3) {
               FLPVResearch.Config var2 = new FLPVResearch.Config();
               var0.config.version = 3;
               var0.config.freeWeaponDollars = var2.freeWeaponDollars;
               var0.config.dollarsFactor = var2.dollarsFactor;
               var0.config.maxVehicleDollars = var2.maxVehicleDollars;
               var0.config.weaponDollarsFactor = var2.weaponDollarsFactor;
               var0.config.weaponMaterialsFactor = var2.weaponMaterialsFactor;
               var0.config.weaponPointsDivisor = var2.weaponPointsDivisor;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 4) {
               var0.config.version = 4;
               var0.config.freeWeaponDollars = Math.max(var0.config.freeWeaponDollars, (new FLPVResearch.Config()).freeWeaponDollars);
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 5
               || var0.config.weaponTierDollars == null
               || var0.config.weaponTierMaterials == null
               || var0.config.weaponTierPoints == null) {
               FLPVResearch.Config var7 = new FLPVResearch.Config();
               if (var0.config.version < 5) {
                  var0.config.freeWeaponTier = var7.freeWeaponTier;
                  var0.config.weaponTierChain = var7.weaponTierChain;
               }

               if (var0.config.weaponTierDollars == null) {
                  var0.config.weaponTierDollars = var7.weaponTierDollars;
               }

               if (var0.config.weaponTierMaterials == null) {
                  var0.config.weaponTierMaterials = var7.weaponTierMaterials;
               }

               if (var0.config.weaponTierPoints == null) {
                  var0.config.weaponTierPoints = var7.weaponTierPoints;
               }

               var0.config.version = 5;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 6) {
               FLPVResearch.Config var8 = new FLPVResearch.Config();
               var0.config.pointsPerScore = var8.pointsPerScore;
               var0.config.pointsPerSquare = var8.pointsPerSquare;
               var0.config.hourLeadPoints = var8.hourLeadPoints;
               var0.config.hourTrailPoints = var8.hourTrailPoints;
               var0.config.losePoints = var8.losePoints;
               var0.config.orgPointsPerScore = var8.orgPointsPerScore;
               var0.config.version = 6;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 7) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>()).putIfAbsent("toyota:toyota", 15);
               var0.config.version = 7;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 8) {
               if (var0.config.attachmentPoints == null) {
                  var0.config.attachmentPoints = FLPVAttachmentTree.defaultPoints();
               }

               for (String var3 : FLPVAttachmentTree.ROUND83) {
                  FLPVAttachmentTree.Att var4 = FLPVAttachmentTree.att(var3);
                  if (var4 != null) {
                     var0.config.attachmentPoints.putIfAbsent(var3, var4.points());
                  }
               }

               var0.config.version = 8;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 9) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               Map var10 = var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>());
               Integer var23 = (Integer)var10.get("toyota:toyota");
               if (var23 == null || var23 == 15) {
                  var10.put("toyota:toyota", 20);
               }

               var0.config.version = 9;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 10) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>()).putIfAbsent("uaz452:uaz452", 15);
               var0.config.version = 10;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 11) {
               if (var0.config.itemPoints == null) {
                  var0.config.itemPoints = new HashMap<>();
               }

               var0.config.itemPoints.putIfAbsent("fullfud:fpv_drone_rpg26", 15);
               var0.config.itemPoints.putIfAbsent("fullfud:fpv_drone_strike_x4", 10);
               var0.config.version = 11;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 12) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               Map var11 = var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>());
               Integer var24 = (Integer)var11.get("toyota:toyota");
               if (var24 == null || var24 == 20) {
                  var11.put("toyota:toyota", 10);
               }

               Integer var38 = (Integer)var11.get("uaz452:uaz452");
               if (var38 == null || var38 == 15) {
                  var11.put("uaz452:uaz452", 20);
               }

               var0.config.version = 12;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 13) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               Map var12 = var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>());
               Integer var25 = (Integer)var12.get("toyota:toyota");
               if (var25 == null || var25 == 10 || var25 == 15 || var25 == 20) {
                  var12.put("toyota:toyota", 15);
               }

               Integer var39 = (Integer)var12.get("uaz452:uaz452");
               if (var39 == null || var39 == 15 || var39 == 20 || var39 == 25) {
                  var12.put("uaz452:uaz452", 25);
               }

               if (var0.config.sideFreeGuns == null) {
                  var0.config.sideFreeGuns = new HashMap<>();
               }

               List var5 = var0.config.sideFreeGuns.computeIfAbsent("red", var0x -> new ArrayList<>());
               if (!var5.contains("tacz:rpg7")) {
                  var5.add("tacz:rpg7");
               }

               var0.config.version = 13;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 14) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>()).putIfAbsent("paz3205:paz3205", 20);
               var0.config.version = 14;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 15) {
               if (var0.config.attachmentPoints == null) {
                  var0.config.attachmentPoints = FLPVAttachmentTree.defaultPoints();
               }

               for (String var26 : FLPVAttachmentTree.ROUND112) {
                  FLPVAttachmentTree.Att var40 = FLPVAttachmentTree.att(var26);
                  if (var40 != null) {
                     var0.config.attachmentPoints.putIfAbsent(var26, var40.points());
                  }
               }

               var0.config.version = 15;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 16) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>()).putIfAbsent("tigr:gaz_tiger_m", 25);
               if (var0.config.vehiclePointsAir > 0 && var0.config.vehiclePointsAir != (new FLPVResearch.Config()).vehiclePointsAir) {
                  var0.config.vehiclePointsAir = Math.max(1, Math.round(var0.config.vehiclePointsAir / 1.3F));
               }

               var0.config.version = 16;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 17) {
               if (var0.config.itemPoints == null) {
                  var0.config.itemPoints = new HashMap<>();
               }

               var0.config.itemPoints.putIfAbsent("fullfud:camera_drone", 6);
               var0.config.itemPoints.putIfAbsent("lrtactical:throwable", 3);
               var0.config.version = 17;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 18) {
               if (var0.config.itemPoints == null) {
                  var0.config.itemPoints = new HashMap<>();
               }

               var0.config.itemPoints.putIfAbsent("fullfud:camera_drone_controller", 10);
               var0.config.itemPoints.putIfAbsent("fullfud:shahed_strike_planner", 30);
               var0.config.version = 18;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 19) {
               if (var0.config.itemPoints == null) {
                  var0.config.itemPoints = new HashMap<>();
               }

               var0.config.itemPoints.put("fullfud:shahed_136", 100);
               var0.config.itemPoints.put("fullfud:shahed_launcher", 10);
               var0.config.version = 19;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 20) {
               if (var0.config.itemPoints == null) {
                  var0.config.itemPoints = new HashMap<>();
               }

               var0.config.itemPoints.put("fullfud:p1_sun", 75);
               var0.config.pointsFactor = 0.8;
               var0.config.version = 20;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 21) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               Map var14 = var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>());

               for (Entry var41 : ARMOUR_RED.entrySet()) {
                  var14.putIfAbsent((String)var41.getKey(), (Integer)var41.getValue());
               }

               Map var28 = var0.config.sideVehiclePoints.computeIfAbsent("blue", var0x -> new HashMap<>());

               for (Entry var47 : ARMOUR_BLUE.entrySet()) {
                  var28.putIfAbsent((String)var47.getKey(), (Integer)var47.getValue());
               }

               var0.config.version = 21;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 22) {
               if (var0.config.itemPoints == null) {
                  var0.config.itemPoints = new HashMap<>();
               }

               var0.config.itemPoints.putAll(TOWED_POINTS);
               var0.config.version = 22;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 24) {
               if (var0.config.sideFreeGuns == null) {
                  var0.config.sideFreeGuns = new HashMap<>();
               }

               List var15 = var0.config.sideFreeGuns.computeIfAbsent("red", var0x -> new ArrayList<>());
               if (!var15.contains("maxstuff:ak107")) {
                  var15.add("maxstuff:ak107");
               }

               List var29 = var0.config.sideFreeGuns.computeIfAbsent("blue", var0x -> new ArrayList<>());
               if (!var29.contains("tacz:urgi")) {
                  var29.add("tacz:urgi");
               }

               if (!(var0.config.sniperResearchFactor > 0.0)) {
                  var0.config.sniperResearchFactor = 2.0;
               }
            }

            if (var0.config.version < 23) {
               if (var0.config.sideVehiclePoints == null) {
                  var0.config.sideVehiclePoints = new HashMap<>();
               }

               var0.config.sideVehiclePoints.computeIfAbsent("red", var0x -> new HashMap<>()).putIfAbsent("uaz469:uaz469", 8);
               var0.config.version = 23;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 25) {
               var0.config.version = 25;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 26) {
               if (var0.config.attachmentPoints == null) {
                  var0.config.attachmentPoints = FLPVAttachmentTree.defaultPoints();
               }

               for (String var30 : FLPVAttachmentTree.ROUND167) {
                  FLPVAttachmentTree.Att var43 = FLPVAttachmentTree.att(var30);
                  if (var43 != null) {
                     var0.config.attachmentPoints.putIfAbsent(var30, var43.points());
                  }
               }

               var0.config.version = 26;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 27) {
               if (var0.config.attachmentPoints == null) {
                  var0.config.attachmentPoints = FLPVAttachmentTree.defaultPoints();
               }

               for (String var31 : FLPVAttachmentTree.ROUND167) {
                  FLPVAttachmentTree.Att var44 = FLPVAttachmentTree.att(var31);
                  if (var44 != null) {
                     var0.config.attachmentPoints.putIfAbsent(var31, var44.points());
                  }
               }

               var0.config.version = 27;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 28) {
               if (var0.config.itemPoints != null) {
                  var0.config
                     .itemPoints
                     .keySet()
                     .removeIf(var0x -> var0x.startsWith("fracturepoint:") && FLPVFractureArmor.OPEN_167B.contains(var0x.substring(14)));
               }

               var0.config.version = 28;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 29) {
               var0.config.freeWeaponTier = Math.max(2, var0.config.freeWeaponTier);
               if (var0.points != null) {
                  var0.points.clear();
               }

               var0.config.version = 29;
               FLPVJson.write(file(), var0, true);

               try {
                  FLPVOrgResearch.resetPoints();
               } catch (Throwable var6) {
                  log("the points of the ЧВК / ССО were not reset: " + var6);
               }
            }

            if (var0.config.version < 30) {
               if (var0.config.notFreeVehicles == null) {
                  var0.config.notFreeVehicles = new ArrayList<>();
               }

               for (String var32 : ARMED_START) {
                  if (!var0.config.notFreeVehicles.contains(var32)) {
                     var0.config.notFreeVehicles.add(var32);
                  }
               }

               var0.config.version = 30;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 31) {
               if (var0.config.vehiclePointsHeavy == 150) {
                  var0.config.vehiclePointsHeavy = 50;
               }

               if (var0.config.vehiclePointsAir == 154) {
                  var0.config.vehiclePointsAir = 51;
               }

               if (var0.config.killPoints == 0.03) {
                  var0.config.killPoints = 0.06;
               }

               if (var0.config.vehiclePoints == 0.06) {
                  var0.config.vehiclePoints = 0.12;
               }

               if (var0.config.sectorPoints == 0.001) {
                  var0.config.sectorPoints = 0.002;
               }

               if (var0.config.executionPoints == 0.06) {
                  var0.config.executionPoints = 0.12;
               }

               var0.config.version = 31;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 32) {
               if (Math.abs(var0.config.pointsFactor - 0.8) < 1.0E-9) {
                  var0.config.pointsFactor = 1.2;
               }

               var0.config.version = 32;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 33) {
               if (var0.config.sideVehiclePoints != null) {
                  for (Map var33 : var0.config.sideVehiclePoints.values()) {
                     if (var33 != null) {
                        var33.remove("uaz469:uaz469");
                        var33.remove("uaz452:uaz452");
                     }
                  }
               }

               if (var0.config.notFreeVehicles != null) {
                  var0.config.notFreeVehicles.removeAll(FREE_UNARMED);
               }

               var0.config.version = 33;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 34) {
               if (var1 >= 29) {
                  var0.config.killPoints *= 2.0;
                  var0.config.vehiclePoints *= 2.0;
                  var0.config.sectorPoints *= 2.0;
                  var0.config.executionPoints *= 2.0;
               }

               var0.config.version = 34;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 35) {
               if (Math.abs(var0.config.pmcPointsDiv - 3.0) < 1.0E-9) {
                  var0.config.pmcPointsDiv = 1.0;
               }

               var0.config.version = 35;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 36) {
               if (var0.config.notFreeVehicles == null) {
                  var0.config.notFreeVehicles = new ArrayList<>();
               }

               for (String var34 : List.of("brdm2:brdm2", "sprutb:sprutb")) {
                  if (!var0.config.notFreeVehicles.contains(var34)) {
                     var0.config.notFreeVehicles.add(var34);
                  }
               }

               var0.config.version = 36;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 37) {
               if (var0.config.notFreeVehicles == null) {
                  var0.config.notFreeVehicles = new ArrayList<>();
               }

               for (String var35 : List.of("scorpion:scorpion_ags", "scorpion:scorpion_kord")) {
                  if (!var0.config.notFreeVehicles.contains(var35)) {
                     var0.config.notFreeVehicles.add(var35);
                  }
               }

               var0.config.version = 37;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 38) {
               if (var0.config.itemPoints != null) {
                  var0.config.itemPoints.keySet().removeIf(var0x -> var0x.startsWith("fracturepoint:") || FLPVFractureArmor.ISIS_GEAR.contains(var0x));
               }

               var0.config.version = 38;
               FLPVJson.write(file(), var0, true);
            }

            boolean var22 = var0.config.version < 39;
            if (var22) {
               var0.config.version = 39;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 40) {
               if (var0.config.attachmentPoints == null) {
                  var0.config.attachmentPoints = FLPVAttachmentTree.defaultPoints();
               }

               for (String var45 : FLPVAttachmentTree.ROUND256) {
                  FLPVAttachmentTree.Att var48 = FLPVAttachmentTree.att(var45);
                  if (var48 != null) {
                     var0.config.attachmentPoints.putIfAbsent(var45, var48.points());
                  }
               }

               var0.config.version = 40;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.unlocked == null) {
               var0.unlocked = new HashMap<>();
            }

            for (List var46 : var0.unlocked.values()) {
               for (int var49 = 0; var49 < var46.size(); var49++) {
                  if ("w:maxstuff:spr15hb".equals(var46.get(var49))) {
                     var46.set(var49, "w:tacz:spr15hb");
                  }
               }
            }

            if (var0.points == null) {
               var0.points = new HashMap<>();
            }

            state = var0;
            if (var22) {
               closeTier6();
            }
         } else {
            state.config.version = 40;
            state.config.itemPoints.put("fullfud:p1_sun", 75);
            state.config.itemPoints.putAll(TOWED_POINTS);
            FLPVJson.write(file(), state, true);
         }
      }
   }

   private static void closeTier6() {
      try {
         for (FLPVArsenal.Gun var1 : FLPVArsenal.GUNS) {
            if (var1.tier() >= 6) {
               String var2 = gunKey("tacz:modern_kinetic_gun", var1.nbt());
               FLPVResearch.Node var3 = new FLPVResearch.Node(
                  var2, 1, var1.name(), "tacz:modern_kinetic_gun", var1.nbt(), "", "", var1.tier(), var1.label(), 0L, 0, 0, false
               );
               if (SvoPhases.blocked(var3) != null) {
                  int var4 = SvoPhases.dayOf(var3);

                  for (FLPVTeam var8 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
                     if (close(var8, var2)) {
                        log("closed till day " + var4 + ": " + var8.configName() + " " + var2);
                     }
                  }

                  FLPVOrgResearch.closeEverywhere(var2, var1.name(), var4);
               }
            }
         }
      } catch (Throwable var9) {
         log("the guns of tier 6 were not closed: " + var9);
      }
   }

   public static synchronized void resetForTests() {
      loaded = true;
      state = new FLPVResearch.FileState();
      state.config.version = 6;
      dirty = false;
      gateEpoch++;
      NODE_CACHE.clear();
   }

   public static synchronized FLPVResearch.Config config() {
      ensureLoaded();
      return state.config;
   }

   public static synchronized boolean enabled() {
      ensureLoaded();
      return state.config.enabled;
   }

   public static synchronized void setEnabled(boolean var0) {
      ensureLoaded();
      state.config.enabled = var0;
      dirty = true;
      gateEpoch++;
      flush();
   }

   public static synchronized boolean blockUnresearchedUse() {
      ensureLoaded();
      return state.config.blockUnresearchedUse;
   }

   public static synchronized void setBlockUnresearchedUse(boolean var0) {
      ensureLoaded();
      state.config.blockUnresearchedUse = var0;
      dirty = true;
      gateEpoch++;
      flush();
   }

   public static synchronized void flush() {
      if (loaded && dirty) {
         dirty = false;
         FLPVJson.write(file(), state, true);
      }
   }

   public static synchronized int points(FLPVTeam var0) {
      ensureLoaded();
      return !var0.isPlayable() ? 0 : FLPVMaterials.faction(var0);
   }

   static synchronized double takeOldPoints(FLPVTeam var0) {
      ensureLoaded();
      Double var1 = state.points.remove(var0.configName());
      dirty = true;
      flush();
      return var1 == null ? 0.0 : Math.max(0.0, var1);
   }

   private static double earnFactor() {
      try {
         String var0 = System.getProperty("flpv.pointFactor");
         return var0 != null && !var0.isBlank() ? Double.parseDouble(var0.trim()) : 1.0;
      } catch (RuntimeException var1) {
         return 1.0;
      }
   }

   public static void earnPoints(FLPVTeam var0, double var1) {
      addPoints(var0, var1 * EARN_FACTOR);
   }

   public static void earnFor(ServerPlayer var0, double var1) {
      if (var0 != null && var1 > 0.0) {
         FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
         if (var3 != null) {
            FLPVOrgResearch.earnPoints(var3, var1);
         } else {
            FLPVTeam var4 = FLPVTeams.teamOf(var0);
            if (var4.isPlayable()) {
               earnPoints(var4, var1);
            }
         }
      }
   }

   public static synchronized void addPoints(FLPVTeam var0, double var1) {
      ensureLoaded();
      if (var0.isPlayable() && var1 != 0.0) {
         double var3 = state.points.getOrDefault(var0.configName(), 0.0) + var1;
         int var5 = (int)(var3 < 0.0 ? Math.floor(var3) : Math.floor(var3 + 1.0E-9));
         state.points.put(var0.configName(), Math.max(0.0, var3 - var5));
         if (var5 > 0) {
            FLPVMaterials.addFaction(var0, var5);
         } else if (var5 < 0) {
            FLPVMaterials.setFaction(var0, Math.max(0, FLPVMaterials.faction(var0) + var5));
         }

         dirty = true;
      }
   }

   public static void addScore(FLPVTeam var0, double var1) {
   }

   public static synchronized int givePoints(FLPVTeam var0, int var1) {
      ensureLoaded();
      if (!var0.isPlayable()) {
         return 0;
      } else {
         addPoints(var0, var1);
         return points(var0);
      }
   }

   public static synchronized void setPoints(FLPVTeam var0, int var1) {
      ensureLoaded();
      if (var0.isPlayable()) {
         FLPVMaterials.setFaction(var0, Math.max(0, var1));
      }
   }

   public static String gunKey(String var0, String var1) {
      if (var1 != null) {
         Matcher var2 = GUN_ID.matcher(var1);
         if (var2.find()) {
            return "w:" + var2.group(1).toLowerCase(Locale.ROOT);
         }
      }

      return "w:" + (var0 == null ? "" : var0.toLowerCase(Locale.ROOT));
   }

   public static String compactNbt(String var0) {
      if (var0 == null) {
         return "";
      } else {
         Matcher var1 = GUN_ID.matcher(var0);
         if (var1.find()) {
            return var1.group(1).length() < 100 ? "{GunId:\"" + var1.group(1) + "\"}" : "";
         } else {
            String var2 = FLPVAttachmentTree.idOf(var0);
            return var2 != null && var2.length() < 100 ? "{AttachmentId:\"" + var2 + "\"}" : "";
         }
      }
   }

   public static String attachmentKey(String var0) {
      return "a:" + (var0 == null ? "" : var0.toLowerCase(Locale.ROOT));
   }

   public static boolean attachmentUnlocked(FLPVTeam var0, String var1) {
      if (enabled() && var0.isPlayable() && !FLPVWipeLaunch.open()) {
         String var2 = FLPVAttachmentTree.idOf(var1);
         return FLPVAttachmentTree.points(var2) <= 0 ? true : isOpen(var0, attachmentKey(var2));
      } else {
         return true;
      }
   }

   public static String vehicleKey(String var0, String var1) {
      return "v:" + (var0 == null ? "" : var0.toLowerCase(Locale.ROOT)) + "|" + (var1 == null ? "" : var1.toLowerCase(Locale.ROOT));
   }

   private static boolean sideAllowed(FLPVFactoryCatalog.Entry var0, FLPVTeam var1) {
      if (FLPVFactoryCatalog.bannedFor(var0, var1)) {
         return false;
      } else {
         String var2 = var0.side == null ? "any" : var0.side.toLowerCase(Locale.ROOT);
         return var2.equals("any") || var2.isEmpty() || var2.equals(var1.configName());
      }
   }

   public static FLPVResearch.Node nodeOf(FLPVFactoryCatalog.Entry var0, FLPVTeam var1) {
      FLPVResearch.Node var2 = nodeOf(var0);
      if (var2 != null && var2.branch() == 1 && !var2.free() && var1 != null) {
         Map var3 = config().sideFreeGuns;
         List var4 = var3 == null ? null : (List)var3.get(var1.configName());
         if (var4 != null && var4.contains(var2.key().substring(2))) {
            return new FLPVResearch.Node(
               var2.key(),
               var2.branch(),
               var2.name(),
               var2.itemId(),
               var2.nbt(),
               var2.registry(),
               var2.sub(),
               var2.cls(),
               var2.unit(),
               var2.dollars(),
               var2.materials(),
               var2.points(),
               true
            );
         }
      }

      if (var2 != null && var2.branch() == 0 && var1 != null) {
         Map var6 = config().sideVehiclePoints;
         Map var7 = var6 == null ? null : (Map)var6.get(var1.configName());
         Integer var5 = var7 != null && var2.sub() != null ? (Integer)var7.get(var2.sub()) : null;
         return var5 != null && var5 >= 0
            ? new FLPVResearch.Node(
               var2.key(),
               var2.branch(),
               var2.name(),
               var2.itemId(),
               var2.nbt(),
               var2.registry(),
               var2.sub(),
               var2.cls(),
               var2.unit(),
               0L,
               0,
               scalePoints(var5),
               false
            )
            : var2;
      } else {
         return var2;
      }
   }

   public static int scalePoints(int var0) {
      if (var0 <= 0) {
         return var0;
      } else {
         double var1 = config().pointsFactor;
         if (!(var1 > 0.0) || !Double.isFinite(var1)) {
            var1 = 1.0;
         }

         return (int)Math.max(1L, Math.round(var0 * var1));
      }
   }

   private static FLPVResearch.Node scaled(FLPVResearch.Node var0) {
      return var0 != null && var0.points() > 0
         ? new FLPVResearch.Node(
            var0.key(),
            var0.branch(),
            var0.name(),
            var0.itemId(),
            var0.nbt(),
            var0.registry(),
            var0.sub(),
            var0.cls(),
            var0.unit(),
            var0.dollars(),
            var0.materials(),
            scalePoints(var0.points()),
            var0.free()
         )
         : var0;
   }

   public static FLPVResearch.Node nodeOf(FLPVFactoryCatalog.Entry var0) {
      return scaled(rawNodeOf(var0));
   }

   private static FLPVResearch.Node rawNodeOf(FLPVFactoryCatalog.Entry var0) {
      if (var0 == null || !var0.enabled) {
         return null;
      } else if (isFpvBattery(var0.itemId)) {
         return null;
      } else {
         FLPVResearch.Config var1 = config();
         if (!"VEHICLE".equals(var0.category) || var0.vehicleRegistry == null || var0.vehicleRegistry.isBlank()) {
            Integer var7 = var1.itemPoints != null
                  && var0.itemId != null
                  && !var0.itemId.startsWith("fracturepoint:")
                  && !FLPVFractureArmor.ISIS_GEAR.contains(var0.itemId)
                  && !"VEHICLE".equals(var0.category)
               ? var1.itemPoints.get(var0.itemId)
               : null;
            if (var7 != null && var7 > 0) {
               return new FLPVResearch.Node(gunKey(var0.itemId, ""), 1, var0.name, var0.itemId, "", "", "", -1, "", 0L, 0, var7, false);
            } else if ("ATTACHMENT".equals(var0.category)) {
               String var9 = FLPVAttachmentTree.idOf(var0.nbt);
               int var12 = FLPVAttachmentTree.points(var9);
               if (var12 <= 0) {
                  return null;
               } else {
                  int var15 = FLPVAttachmentTree.kindOf(var9);
                  return new FLPVResearch.Node(
                     attachmentKey(var9),
                     2,
                     var0.name,
                     var0.itemId,
                     "{AttachmentId:\"" + var9 + "\"}",
                     "",
                     "",
                     var15,
                     FLPVAttachmentTree.KIND_LABEL[var15],
                     0L,
                     0,
                     var12,
                     false
                  );
               }
            } else {
               FLPVArsenal.Gun var8 = "WEAPON".equals(var0.category) ? FLPVArsenal.of(var0) : null;
               if (var8 != null) {
                  int var11 = var8.tier();
                  double var14 = "sniper".equals(var8.cls()) && var1.sniperResearchFactor > 0.0 ? var1.sniperResearchFactor : 1.0;
                  return new FLPVResearch.Node(
                     gunKey(var0.itemId, var0.nbt),
                     1,
                     var0.name,
                     var0.itemId,
                     var0.nbt == null ? "" : var0.nbt,
                     "",
                     "",
                     var11,
                     var8.label(),
                     Math.round(FLPVPriceBook.scale(tierDollars(var11)) * var14),
                     (int)Math.round(FLPVPriceBook.scaleInt(tierMaterials(var11)) * var14),
                     (int)Math.round(tierPoints(var11) * var14),
                     var11 <= var1.freeWeaponTier
                  );
               } else if ("WEAPON".equals(var0.category) && var0.itemId != null && !var0.itemId.isBlank()) {
                  String var10 = FLPVPriceBook.weaponClass(var0);
                  boolean var13 = "rpg".equals(var10)
                     || "launcher".equals(var10)
                     || "disposable".equals(var10)
                     || "mine".equals(var10)
                     || "mine_at".equals(var10);
                  boolean var6 = var0.priceDollars <= var1.freeWeaponDollars && !var13;
                  return new FLPVResearch.Node(
                     gunKey(var0.itemId, var0.nbt),
                     1,
                     var0.name,
                     var0.itemId,
                     var0.nbt == null ? "" : var0.nbt,
                     "",
                     "",
                     -1,
                     "",
                     FLPVPriceBook.scale(Math.round(Math.max(1, var0.priceDollars) * var1.weaponDollarsFactor)),
                     FLPVPriceBook.scaleInt(Math.round(Math.max(1, var0.priceMaterials) * var1.weaponMaterialsFactor)),
                     Math.max(5, var0.priceDollars / Math.max(1, var1.weaponPointsDivisor)),
                     var6
                  );
               } else {
                  return null;
               }
            }
         } else if (FLPVFactoryCatalog.civil(var0)) {
            return null;
         } else {
            FLPVVehicleClass.Kind var2 = FLPVVehicleClass.of(var0.vehicleRegistry, var0.vehicleSub);
            int var3 = FLPVVehicleClass.mass(var0.vehicleRegistry, var0.vehicleSub);
            int var4 = var2 == FLPVVehicleClass.Kind.AIR
               ? var1.vehiclePointsAir
               : (var2 == FLPVVehicleClass.Kind.HEAVY ? var1.vehiclePointsHeavy : var1.vehiclePointsLight);
            boolean var5 = var2 == FLPVVehicleClass.Kind.LIGHT
               && var3 <= var1.freeVehicleMassKg
               && (var1.notFreeVehicles == null || var0.vehicleSub == null || !var1.notFreeVehicles.contains(var0.vehicleSub.toLowerCase(Locale.ROOT)));
            return new FLPVResearch.Node(
               vehicleKey(var0.vehicleRegistry, var0.vehicleSub),
               0,
               var0.name,
               var0.itemId,
               "",
               var0.vehicleRegistry,
               var0.vehicleSub == null ? "" : var0.vehicleSub,
               var2.ordinal(),
               FLPVVehicleClass.unitTag(var0.vehicleRegistry, var0.vehicleSub),
               FLPVPriceBook.scaleModel(
                  var0.vehicleRegistry,
                  var0.vehicleSub,
                  Math.min(Math.max(1L, var1.maxVehicleDollars), Math.round(Math.max(1, var0.priceDollars) * var1.dollarsFactor))
               ),
               FLPVPriceBook.scaleModelInt(var0.vehicleRegistry, var0.vehicleSub, Math.round(Math.max(1, var0.priceMaterials) * var1.materialsFactor)),
               var4,
               var5
            );
         }
      }
   }

   private static long pick(long[] var0, int var1) {
      return var0 != null && var0.length != 0 ? var0[Math.max(0, Math.min(var0.length - 1, var1))] : 0L;
   }

   private static int pick(int[] var0, int var1) {
      return var0 != null && var0.length != 0 ? var0[Math.max(0, Math.min(var0.length - 1, var1))] : 0;
   }

   public static long tierDollars(int var0) {
      return Math.max(1L, pick(config().weaponTierDollars, var0));
   }

   public static int tierMaterials(int var0) {
      return Math.max(0, pick(config().weaponTierMaterials, var0));
   }

   public static int tierPoints(int var0) {
      return Math.max(0, pick(config().weaponTierPoints, var0));
   }

   public static boolean treeNode(FLPVResearch.Node var0) {
      return var0 != null && var0.branch() == 1 && var0.cls() >= 0;
   }

   public static String chainMissing(FLPVResearch.Node var0, List<FLPVResearch.Node> var1, Predicate<FLPVResearch.Node> var2) {
      return treeNode(var0) && var0.cls() >= 2 && config().weaponTierChain ? tierMissing(var0, var1, var2) : null;
   }

   public static String tierMissing(FLPVResearch.Node var0, List<FLPVResearch.Node> var1, Predicate<FLPVResearch.Node> var2) {
      int var3 = var0.cls() - 1;
      boolean var4 = false;
      boolean var5 = false;

      for (FLPVResearch.Node var7 : var1) {
         if (treeNode(var7) && var7.cls() == var3) {
            boolean var8 = var7.unit().equals(var0.unit());
            if (var2.test(var7)) {
               if (var8) {
                  return null;
               }

               var5 = true;
            }

            var4 |= var8;
         }
      }

      return !var4 && var5 ? null : "Сначала изучите оружие уровня " + var3 + (var4 ? " (" + var0.unit().toLowerCase(Locale.ROOT) + ")." : ".");
   }

   public static void clearNodeCache() {
      gateEpoch++;
      NODE_CACHE.clear();
      FLPVAttachmentTree.clearCache();
   }

   public static List<FLPVResearch.Node> nodes(FLPVTeam var0) {
      if (!var0.isPlayable()) {
         return new ArrayList<>();
      } else {
         long var1 = System.currentTimeMillis();
         Object[] var3 = NODE_CACHE.get(var0.configName());
         if (var3 != null && var1 - (Long)var3[0] < 5000L) {
            return (List<FLPVResearch.Node>)var3[1];
         } else {
            List var4 = List.copyOf(buildNodes(var0));
            NODE_CACHE.put(var0.configName(), new Object[]{var1, var4});
            return var4;
         }
      }
   }

   public static List<FLPVResearch.Node> nodesFor(ServerPlayer var0, FLPVTeam var1) {
      if (var0 != null && var1.isPlayable() && FLPVOrgs.svoboda(var0.getUUID())) {
         String var2 = "svoboda:" + var1.configName();
         long var3 = System.currentTimeMillis();
         Object[] var5 = NODE_CACHE.get(var2);
         if (var5 != null && var3 - (Long)var5[0] < 5000L) {
            return (List<FLPVResearch.Node>)var5[1];
         } else {
            ArrayList<FLPVResearch.Node> var6 = new ArrayList<>(nodes(var1));
            HashSet<String> var7 = new HashSet<>();

            for (FLPVResearch.Node var9 : var6) {
               var7.add(var9.key());
            }

            FLPVTeam var11 = var1 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;

            for (FLPVResearch.Node var10 : nodes(var11)) {
               if (var10.branch() == 0 && var7.add(var10.key())) {
                  var6.add(var10);
               }
            }

            var6.sort(
               (var0x, var1x) -> var0x.branch() != var1x.branch()
                  ? Integer.compare(var0x.branch(), var1x.branch())
                  : (
                     var0x.cls() != var1x.cls()
                        ? Integer.compare(var0x.cls(), var1x.cls())
                        : (var0x.dollars() != var1x.dollars() ? Long.compare(var0x.dollars(), var1x.dollars()) : var0x.name().compareToIgnoreCase(var1x.name()))
                  )
            );
            List<FLPVResearch.Node> var13 = List.copyOf(var6);
            NODE_CACHE.put(var2, new Object[]{var3, var13});
            return var13;
         }
      } else {
         return nodes(var1);
      }
   }

   static String treeKey(ServerPlayer var0, FLPVTeam var1) {
      return var0 != null && FLPVOrgs.svoboda(var0.getUUID()) ? "svoboda:" + var1.configName() : var1.configName();
   }

   private static List<FLPVResearch.Node> buildNodes(FLPVTeam var0) {
      ArrayList<FLPVResearch.Node> var1 = new ArrayList<>();
      HashSet<String> var2 = new HashSet<>();

      for (FLPVFactoryCatalog.Entry var4 : FLPVFactoryCatalog.all()) {
         if (sideAllowed(var4, var0)) {
            FLPVResearch.Node var5 = nodeOf(var4, var0);
            if ((var5 == null || var5.branch() != 2 || FLPVAttachmentTree.offeredTo(var0, FLPVAttachmentTree.idOf(var4.nbt)))
               && var5 != null
               && var2.add(var5.key())) {
               var1.add(var5);
            }
         }
      }

      var1.sort((var0x, var1x) -> {
         if (var0x.branch() != var1x.branch()) {
            return Integer.compare(var0x.branch(), var1x.branch());
         } else if (var0x.cls() != var1x.cls()) {
            return Integer.compare(var0x.cls(), var1x.cls());
         } else {
            return var0x.dollars() != var1x.dollars() ? Long.compare(var0x.dollars(), var1x.dollars()) : var0x.name().compareToIgnoreCase(var1x.name());
         }
      });
      return var1;
   }

   public static synchronized boolean isOpen(FLPVTeam var0, String var1) {
      ensureLoaded();
      List var2 = state.unlocked.get(var0.configName());
      return var2 != null && var2.contains(var1);
   }

   public static boolean nodeOpen(FLPVTeam var0, FLPVResearch.Node var1) {
      return !enabled() || var1.free() || isOpen(var0, var1.key());
   }

   public static boolean isFpvBattery(String var0) {
      return "fullfud:fpv_battery".equals(var0) || "fullfud:camera_drone_battery".equals(var0);
   }

   public static List<String> dronesOf(String var0) {
      return "fullfud:camera_drone_battery".equals(var0) ? List.of("fullfud:camera_drone") : FPV_DRONES;
   }

   public static String deniedFor(String var0) {
      return "fullfud:camera_drone_battery".equals(var0)
         ? "Сначала исследуйте Mavic (КПК, Фракции, Прокачка)."
         : "Сначала исследуйте FPV-дрон (КПК, Фракции, Прокачка).";
   }

   public static boolean fpvBatteryUnlocked(FLPVTeam var0) {
      return followerUnlocked(var0, "fullfud:fpv_battery");
   }

   public static boolean followerUnlocked(FLPVTeam var0, String var1) {
      if (enabled() && var0 != null && var0.isPlayable()) {
         List<FLPVResearch.Node> var2 = nodes(var0);
         boolean var3 = false;

         for (String var5 : dronesOf(var1)) {
            String var6 = gunKey(var5, "");

            for (FLPVResearch.Node var8 : var2) {
               if (var8.key().equals(var6)) {
                  var3 = true;
                  if (nodeOpen(var0, var8)) {
                     return true;
                  }
               }
            }
         }

         return !var3;
      } else {
         return true;
      }
   }

   public static boolean droneItemUnlocked(FLPVTeam var0, String var1) {
      return weaponUnlocked(var0, var1, "");
   }

   public static boolean entryUnlocked(FLPVTeam var0, FLPVFactoryCatalog.Entry var1) {
      if (enabled() && var0.isPlayable() && !FLPVWipeLaunch.open()) {
         FLPVResearch.Node var2 = nodeOf(var1, var0);
         if (var2 == null && isFpvBattery(var1.itemId)) {
            return followerUnlocked(var0, var1.itemId);
         } else {
            return var2 == null ? !"AMMO".equals(var1.category) || FLPVAmmoRules.allowedTo(var0, var1.itemId, var1.nbt) : nodeOpen(var0, var2) && onSale(var2);
         }
      } else {
         return true;
      }
   }

   private static boolean onSale(FLPVResearch.Node var0) {
      return SvoPhases.saleBlocked(var0) == null;
   }

   public static boolean entryUnlocked(ServerPlayer var0, FLPVTeam var1, FLPVFactoryCatalog.Entry var2) {
      return entryUnlockedFor(var0, var1, var2) || FLPVOrgResearch.allows(var0, var2);
   }

   public static boolean vehicleUnlocked(ServerPlayer var0, FLPVTeam var1, String var2, String var3) {
      if (enabled() && var1.isPlayable() && !FLPVWipeLaunch.open()) {
         String var4 = vehicleKey(var2, var3);

         for (FLPVResearch.Node var6 : nodesFor(var0, var1)) {
            if (var6.key().equals(var4)) {
               return var6.free() || (isOpen(var1, var4) || personalOpen(var0, var4) || FLPVOrgResearch.vehicleOpen(var0, var2, var3)) && onSale(var6);
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean entryUnlockedFor(ServerPlayer var0, FLPVTeam var1, FLPVFactoryCatalog.Entry var2) {
      return var2 != null && "VEHICLE".equals(var2.category) && var2.vehicleRegistry != null && !var2.vehicleRegistry.isBlank()
         ? vehicleUnlocked(var0, var1, var2.vehicleRegistry, var2.vehicleSub)
         : entryUnlocked(var1, var2);
   }

   public static boolean personalOpen(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         return var2 != null && var2.researchedVehicles != null && var2.researchedVehicles.contains(var1);
      } else {
         return false;
      }
   }

   public static boolean weaponUnlocked(ServerPlayer var0, FLPVTeam var1, String var2, String var3) {
      return weaponUnlocked(var1, var2, var3) || FLPVOrgResearch.weaponOpen(var0, var2, var3);
   }

   public static boolean vehicleUnlocked(FLPVTeam var0, String var1, String var2) {
      if (enabled() && var0.isPlayable() && !FLPVWipeLaunch.open()) {
         String var3 = vehicleKey(var1, var2);

         for (FLPVResearch.Node var5 : nodes(var0)) {
            if (var5.key().equals(var3)) {
               return nodeOpen(var0, var5) && onSale(var5);
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean gunInTree(FLPVTeam var0, String var1, String var2) {
      if (enabled() && var0 != null && var0.isPlayable()) {
         String var3 = gunKey(var1, var2);

         for (FLPVResearch.Node var5 : nodes(var0)) {
            if (var5.key().equals(var3)) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public static boolean weaponUnlocked(FLPVTeam var0, String var1, String var2) {
      if (enabled() && var0.isPlayable() && !FLPVWipeLaunch.open()) {
         String var3 = gunKey(var1, var2);

         for (FLPVResearch.Node var5 : nodes(var0)) {
            if (var5.key().equals(var3)) {
               return nodeOpen(var0, var5) && onSale(var5);
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public static synchronized boolean open(FLPVTeam var0, String var1) {
      ensureLoaded();
      if (!var0.isPlayable()) {
         return false;
      } else {
         List var2 = state.unlocked.computeIfAbsent(var0.configName(), var0x -> new ArrayList<>());
         if (var2.contains(var1)) {
            return false;
         } else {
            var2.add(var1);
            dirty = true;
            gateEpoch++;
            flush();
            return true;
         }
      }
   }

   public static synchronized int openAll(FLPVTeam var0) {
      int var1 = 0;

      for (FLPVResearch.Node var3 : nodes(var0)) {
         if (!var3.free() && open(var0, var3.key())) {
            var1++;
         }
      }

      return var1;
   }

   public static synchronized boolean close(FLPVTeam var0, String var1) {
      ensureLoaded();
      List var2 = state.unlocked.get(var0.configName());
      if (var2 != null && var2.remove(var1)) {
         dirty = true;
         gateEpoch++;
         flush();
         return true;
      } else {
         return false;
      }
   }

   public static int[] rollbackAll() {
      int var0 = 0;
      synchronized (FLPVResearch.class) {
         ensureLoaded();

         for (List var3 : state.unlocked.values()) {
            var0 += var3 == null ? 0 : var3.size();
         }

         state.unlocked.clear();
         state.points.clear();

         for (FLPVTeam var5 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            FLPVMaterials.setFaction(var5, 0);
         }

         dirty = true;
         gateEpoch++;
         flush();
      }

      int var8 = FLPVOrgResearch.rollback();
      int var10 = FLPVUserDataManager.clearResearchedVehicles();
      clearNodeCache();
      log("rollback: sides " + var0 + ", orgs " + var8 + ", players " + var10);
      return new int[]{var0, var8, var10};
   }

   public static synchronized void closeAll(FLPVTeam var0) {
      ensureLoaded();
      state.unlocked.remove(var0.configName());
      dirty = true;
      gateEpoch++;
      flush();
   }

   public static String unlock(ServerPlayer var0, String var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (!var2.isPlayable()) {
         return "Сначала вступите в сторону.";
      } else if (!enabled()) {
         return "Прокачка выключена: всё уже открыто.";
      } else {
         FLPVResearch.Node var3 = null;

         for (FLPVResearch.Node var5 : nodesFor(var0, var2)) {
            if (var5.key().equals(var1)) {
               var3 = var5;
            }
         }

         if (!FLPVTrophies.canResearch(var0)) {
            return "Прокачивать могут генерал, его замы и командиры подразделений.";
         } else if (var3 == null) {
            return "Такой позиции нет.";
         } else if (!var3.free() && !isOpen(var2, var1)) {
            String var11 = var0.hasPermissions(2) ? null : SvoPhases.blocked(var3);
            if (var11 != null) {
               return var11;
            } else {
               String var12 = chainMissing(var3, nodes(var2), var1x -> nodeOpen(var2, var1x));
               if (var12 != null) {
                  return var12;
               } else {
                  String var6 = var0.hasPermissions(2)
                     ? null
                     : SvoTree.missing(
                        var3,
                        treeKey(var0, var2),
                        nodesFor(var0, var2),
                        var2x -> nodeOpen(var2, var2x) || var2x.branch() == 0 && personalOpen(var0, var2x.key())
                     );
                  if (var6 != null) {
                     return var6;
                  } else {
                     int var7;
                     synchronized (FLPVResearch.class) {
                        var7 = var0.hasPermissions(2) ? 0 : FLPVTrophies.nodePrice(var3);
                        if (points(var2) < var7) {
                           return "Не хватает трофеев в фонде: нужно " + var7 + ", есть " + points(var2) + ".";
                        }

                        if (var7 > 0 && !FLPVMaterials.takeFaction(var2, var7)) {
                           return "Фонд трофеев изменился: попробуйте ещё раз.";
                        }

                        open(var2, var1);
                     }

                     FLPVTreasuryLog.record(var2, 0, FLPVTreasuryLog.Kind.SPEND, var0.getGameProfile().getName(), 0L, -var7, "прокачка: " + var3.name());
                     FLPVFactionLog.record(var2, FLPVFactionLog.Kind.OTHER, var0.getGameProfile().getName(), "", "Прокачка: открыто «" + var3.name() + "»");
                     FLPVTreasury.syncTeam(var0.server, var2);
                     log(
                        var2.configName()
                           + ": "
                           + var0.getGameProfile().getName()
                           + " opened "
                           + var1
                           + " for "
                           + var7
                           + " trophies"
                           + (var0.hasPermissions(2) ? " (operator)" : "")
                     );
                     FLPVActionLog.log(
                        FLPVLogTypes.Type.RESEARCH_OPEN,
                        var0.getGameProfile().getName(),
                        "Прокачка",
                        var0.getGameProfile().getName() + " открыл «" + var3.name() + "» за " + var7 + " троф.",
                        -var7,
                        "троф"
                     );

                     for (ServerPlayer var9 : var0.server.getPlayerList().getPlayers()) {
                        if (FLPVTeams.teamOf(var9) == var2 && !FLPVPmcFaction.isMember(var9.getUUID())) {
                           var9.sendSystemMessage(
                              Component.literal(
                                 "§6[Прокачка] §e" + var0.getGameProfile().getName() + "§f открыл §e«" + var3.name() + "»§f за " + var7 + " трофеев."
                              )
                           );
                        }
                     }

                     return null;
                  }
               }
            }
         } else {
            return "Уже открыто.";
         }
      }
   }

   static String unlockPersonal(ServerPlayer var0, FLPVResearch.Node var1) {
      if (!var1.free() && !personalOpen(var0, var1.key())) {
         String var2 = var0.hasPermissions(2) ? null : SvoPhases.blocked(var1);
         if (var2 != null) {
            return var2;
         } else {
            FLPVTeam var3 = FLPVTeams.teamOf(var0);
            String var4 = var0.hasPermissions(2)
               ? null
               : SvoTree.missing(
                  var1,
                  treeKey(var0, var3),
                  nodesFor(var0, var3),
                  var1x -> var1x.free() || personalOpen(var0, var1x.key()) || FLPVOrgResearch.vehicleOpen(var0, var1x.registry(), var1x.sub())
               );
            if (var4 != null) {
               return var4;
            } else {
               int var5 = Math.max(1, var1.points());
               synchronized (FLPVResearch.class) {
                  FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                  if (var7 == null) {
                     return "Данные игрока недоступны.";
                  }

                  boolean var8 = FLPVBattleCoins.exempt(var0);
                  if (!var8 && FLPVBattleCoins.balance(var0) < var5) {
                     return "Не хватает БО: нужно "
                        + var5
                        + ", у вас "
                        + FLPVBattleCoins.balance(var0)
                        + ". БО дают за убийства врага ("
                        + FLPVBattleCoins.award(FLPVBattleCoins.config().killCoins)
                        + " за убийство, "
                        + FLPVBattleCoins.award(FLPVBattleCoins.config().vehicleKillCoins)
                        + " за технику, "
                        + FLPVBattleCoins.award(FLPVBattleCoins.config().sectorCoins)
                        + " за сектор).";
                  }

                  if (!var8 && !FLPVBattleCoins.take(var0, var5)) {
                     return "Не удалось списать БО.";
                  }

                  if (var7.researchedVehicles == null) {
                     var7.researchedVehicles = new ArrayList<>();
                  }

                  var7.researchedVehicles.add(var1.key());
                  FLPVUserDataManager.saveUserData(var0.getUUID(), var7);
               }

               gateEpoch++;
               FLPVActionLog.log(
                  FLPVLogTypes.Type.RESEARCH_OPEN,
                  var0.getGameProfile().getName(),
                  "Прокачка",
                  var0.getGameProfile().getName() + " исследовал для себя «" + var1.name() + "» за " + var5 + " БО.",
                  0L,
                  "БО"
               );
               return null;
            }
         }
      } else {
         return "Уже открыто.";
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendState(var0);
            break;
         case 2:
            String var3 = var2.readUtf(120);
            String var4 = unlock(var0, var3);
            FLPVApps.send(var0, "res", 2, var1x -> {
               var1x.writeBoolean(var4 == null);
               var1x.writeUtf(var4 == null ? "Открыто!" : var4, 120);
            });
            sendState(var0);
      }
   }

   public static void sendState(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      List<FLPVResearch.Node> var2 = nodesFor(var0, var1);
      boolean var3 = FLPVTrophies.canResearch(var0);
      int var4 = FLPVBattleCoins.balance(var0);
      FLPVApps.send(var0, "res", 1, var5 -> {
         var5.writeBoolean(enabled());
         var5.writeBoolean(var3);
         var5.writeLong(FLPVTreasury.dollars(var1));
         var5.writeInt(0);
         var5.writeInt(points(var1));
         var5.writeVarInt(Math.min(var2.size(), 600));
         int var6 = 0;

         for (FLPVResearch.Node var8 : var2) {
            if (var6++ >= 600) {
               break;
            }

            var5.writeUtf(var8.key(), 120);
            var5.writeByte(var8.branch());
            var5.writeUtf(var8.name() == null ? "" : var8.name(), 60);
            var5.writeUtf(var8.itemId() == null ? "" : var8.itemId(), 80);
            var5.writeUtf(compactNbt(var8.nbt()), 160);
            var5.writeByte(var8.cls());
            var5.writeUtf(var8.unit(), 8);
            boolean var9 = var8.branch() == 0;
            var5.writeByte(var8.free() ? 0 : (!isOpen(var1, var8.key()) && (!var9 || !personalOpen(var0, var8.key())) ? 2 : 1));
            var5.writeLong(0L);
            var5.writeInt(0);
            var5.writeInt(FLPVTrophies.nodePrice(var8));
         }

         var5.writeInt(var4);
         var5.writeBoolean(false);
         long var19 = System.currentTimeMillis();
         int var20 = SvoPhases.wipeDay(var19);
         var5.writeInt(var20);
         String var10 = SvoPhases.phaseName(SvoPhases.phaseOf(var20));
         var5.writeUtf(var10.length() > 40 ? var10.substring(0, 40) : var10, 40);
         Map<String, SvoTree.Place> var11 = SvoTree.layout(treeKey(var0, var1), var2);
         int var12 = Math.min(var2.size(), 600);
         HashMap<String, Integer> var13 = new HashMap<>();

         for (int var14 = 0; var14 < var12; var14++) {
            var13.put(var2.get(var14).key(), var14);
         }

         var5.writeVarInt(var12);

         for (int var21 = 0; var21 < var12; var21++) {
            SvoTree.Place var15 = var11.get(var2.get(var21).key());
            if (var15 == null) {
               var5.writeByte(-1);
            } else {
               var5.writeByte(var15.col());
               var5.writeByte(var15.tier());
               var5.writeByte(Math.min(127, var15.day()));
               var5.writeInt(var15.massKg());
               var5.writeByte(Math.min(127, var15.seats()));
               var5.writeBoolean(var15.all());
               List<Integer> var16 = new ArrayList<>();

               for (String var18 : var15.parents()) {
                  if (var13.containsKey(var18)) {
                     var16.add(var13.get(var18));
                  }
               }

               if (var16.size() > 64) {
                  var16 = var16.subList(0, 64);
               }

               var5.writeVarInt(var16.size());

               for (int var23 : var16) {
                  var5.writeVarInt(var23);
               }
            }
         }
      });
   }

   public static void log(String var0) {
      FLPV.LOGGER.info("[Research] {}", var0);
   }

   public static final class Config {
      public int version;
      public boolean enabled = true;
      public int freeWeaponDollars = 120;
      public int freeVehicleMassKg = 9000;
      public double dollarsFactor = 0.5;
      public long maxVehicleDollars = 6000L;
      public double materialsFactor = 1.0;
      public double weaponDollarsFactor = 10.0;
      public double weaponMaterialsFactor = 10.0;
      public int vehiclePointsLight = 40;
      public int vehiclePointsHeavy = 50;
      public int vehiclePointsAir = 51;
      public int weaponPointsDivisor = 5;
      public double pointsPerScore = 0.0;
      public int pointsPerSquare = 15;
      public int hourLeadPoints = 5;
      public int hourTrailPoints = 3;
      public int losePoints = 5;
      public double orgPointsPerScore = 1.0;
      public int freeWeaponTier = 2;
      public boolean weaponTierChain = true;
      public long[] weaponTierDollars = new long[]{0L, 300L, 600L, 1200L, 2000L, 2800L, 3500L, 5000L};
      public int[] weaponTierMaterials = new int[]{0, 30, 60, 120, 200, 280, 350, 500};
      public int[] weaponTierPoints = new int[]{0, 0, 10, 25, 40, 60, 80, 120};
      public Map<String, Map<String, Integer>> sideVehiclePoints = FLPVResearch.defaultSideVehiclePoints();
      public Map<String, List<String>> sideFreeGuns = new HashMap<>(
         Map.of("red", new ArrayList<>(List.of("tacz:rpg7", "maxstuff:ak107")), "blue", new ArrayList<>(List.of("tacz:urgi")))
      );
      public double sniperResearchFactor = 2.0;
      public Map<String, Integer> attachmentPoints = FLPVAttachmentTree.defaultPoints();
      public Map<String, Integer> itemPoints = new HashMap<>(
         Map.of(
            "fullfud:fpv_drone_rpg26",
            15,
            "fullfud:fpv_drone_strike_x4",
            10,
            "fullfud:camera_drone",
            6,
            "lrtactical:throwable",
            3,
            "fullfud:camera_drone_controller",
            10,
            "fullfud:shahed_strike_planner",
            30,
            "fullfud:shahed_136",
            100,
            "fullfud:shahed_launcher",
            10
         )
      );
      public boolean blockUnresearchedUse = true;
      public double pointsFactor = 1.2;
      public double pmcPointsDiv = 1.0;
      public double killPoints = 0.12;
      public double vehiclePoints = 0.24;
      public double sectorPoints = 0.004;
      public double executionPoints = 0.24;
      public List<String> notFreeVehicles = new ArrayList<>(FLPVResearch.ARMED_START);
   }

   private static final class FileState {
      FLPVResearch.Config config = new FLPVResearch.Config();
      Map<String, List<String>> unlocked = new HashMap<>();
      Map<String, Double> points = new HashMap<>();
   }

   public record Node(
      String key,
      int branch,
      String name,
      String itemId,
      String nbt,
      String registry,
      String sub,
      int cls,
      String unit,
      long dollars,
      int materials,
      int points,
      boolean free
   ) {
   }
}
