package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.hangar.FLPVHangarIv;
import com.flpv.hangar.FLPVHangarVehicles;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.ivf.IvfRules;
import com.flpv.supplier.FLPVSupplierCatalog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tacz.guns.api.TimelessAPI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class FLPVPriceBook {
   public static final int VERSION = 2;
   public static final int BOOK_VERSION = 2;
   public static final int RANK_VERSION = 1;
   public static final int GRENADE_VERSION = 1;
   public static final int RPG7_VERSION = 1;
   public static final int VEHICLE_VERSION = 1;
   public static final float VEHICLE_FACTOR = 1.2F;
   public static final int AIR_VERSION = 1;
   public static final float AIR_FACTOR = 0.7692308F;
   public static final int FLEET_TUNE_VERSION = 2;
   private static final Map<String, Float> FLEET_TUNE_V2 = Map.ofEntries(
      Map.entry("humvee:m1167", 0.8F),
      Map.entry("humvee:m1167_m2", 0.8F),
      Map.entry("humvee:m1036_tow", 0.8F),
      Map.entry("humvee:m1167_mk19", 0.8F),
      Map.entry("humvee:m1114", 0.8F),
      Map.entry("t72:t72a", 0.8F),
      Map.entry("t72:t72av", 0.8F)
   );
   private static final Map<String, Float> FLEET_TUNE = Map.ofEntries(
      Map.entry("abrams:m1a2", 0.7F),
      Map.entry("bradley:m2a3", 0.7F),
      Map.entry("bradley:m2a3_brat", 0.7F),
      Map.entry("t72:t72a", 0.56F),
      Map.entry("t72:t72av", 0.56F),
      Map.entry("bmp2:bmp2", 0.7F),
      Map.entry("bmp2:bmp2d", 0.7F),
      Map.entry("brdm2:brdm2", 0.7F),
      Map.entry("humvee:m1167", 0.8F),
      Map.entry("humvee:m1114", 0.8F),
      Map.entry("humvee:m1167_m2", 1.04F),
      Map.entry("humvee:m1036_tow", 1.04F),
      Map.entry("humvee:m1167_mk19", 1.04F)
   );
   private static final Map<String, Integer> PINNED_SHOP = Map.of("tigr:gaz_tiger_m", 1100, "brdm2:brdm2", 2500);
   private static final Map<String, Integer> PINNED_PMC = Map.of("tigr:gaz_tiger_m", 900);
   public static final double US_PMC_VEHICLE_FACTOR = 1.15;
   public static final int TIGR_FINAL = 3000;
   public static final int TIGR_FINAL_PMC = 2500;
   static final List<String> BEST_TANKS = List.of("t72:t72av", "t64:t64bm2", "t84:t84oplot", "abrams:m1a2", "leopard:leopard2a6", "leclerc:leclerc");
   static final double BEST_TANKS_FACTOR = 1.4;
   private static FLPVPriceBook.Config config;
   private static final Double FACTOR_OVERRIDE = factorOverride();
   public static volatile Double factorForTests;
   private static final Pattern GUN_ID = Pattern.compile("GunId:\"([^\"]+)\"");

   public static int tigrFinal(String var0, boolean var1) {
      if (var0 == null) {
         return 0;
      } else {
         String var2 = var0.toLowerCase(Locale.ROOT);
         return !var2.startsWith("tigr:gaz_tiger") && !var2.startsWith("qmp_s:gaz_tiger") ? 0 : (var1 ? 2500 : 3000);
      }
   }

   private static Map<String, Integer> defaultVehiclePrices() {
      TreeMap var0 = new TreeMap();
      String[] var1 = new String[]{
         "pitbike:pitbike 300",
         "quad:quad 300",
         "vaz2107:vaz2107 500",
         "uaz469:uaz469 600",
         "uaz452:uaz452 600",
         "toyota:toyota 600",
         "gazelle:gazelle 600",
         "suburban:suburban 600",
         "landcruiser:landcruiser 600",
         "ural4320:ural4320 800",
         "kamaz4350:kamaz4350 800",
         "m939:m939 800",
         "paz3205:paz3205 800",
         "humvee:m1167 700",
         "humvee:m1114 700",
         "humvee:m1167_m2 1000",
         "humvee:m1167_mk19 1000",
         "humvee:m1167_crows 1000",
         "humvee:m1114_m2 1000",
         "humvee:m1036_tow 1200",
         "humvee:m1046_tow 1200",
         "maxxpro:maxxpro 900",
         "maxxpro:maxxpro_m2 1200",
         "maxxpro:maxxpro_mk19 1200",
         "tigr:gaz_tiger_m1 1000",
         "tigr:gaz_tiger_m 1200",
         "scorpion:scorpion_ags 1000",
         "scorpion:scorpion_kord 1000",
         "varta:varta2 1200",
         "varta:varta2_m2 1300",
         "brdm2:brdm2 1200",
         "sprutb:sprutb 1200",
         "ural4320_s60:ural4320_s60 1200",
         "bmp2:bmp2 1400",
         "bmp2:bmp2d 1400",
         "btr80:btr80up 1400",
         "btr80:btr80a 1500",
         "bmp2:bmp2m 1600",
         "bmd4:bmd4m 1600",
         "bradley:m2a3 1700",
         "bradley:m2a3_brat 1700",
         "cv90:cv9035 1800",
         "t72:t72a 1700",
         "t72:t72av 2520",
         "t64:t64bv 1800",
         "t64:t64bm2 2660",
         "t84:t84oplot 2660",
         "abrams:m1a2 2800",
         "leopard:leopard2a6 2800",
         "leclerc:leclerc 2800",
         "t72:tos1a 2300",
         "bm21:bm21 2000",
         "himars:himars 2000",
         "mi8:mi8 2400",
         "mi8:mi8amtsh 2600",
         "f16:f16 3000",
         "su25:su25 2700",
         "ah1z:ah1z 2700"
      };

      for (String var5 : var1) {
         var0.put(var5.substring(0, var5.indexOf(32)), Integer.parseInt(var5.substring(var5.indexOf(32) + 1)));
      }

      return var0;
   }

   public static int fleetPrice(String var0, boolean var1) {
      if (var0 != null && factorForTests == null && FACTOR_OVERRIDE == null) {
         Map var2 = config().vehiclePrices;
         Integer var3 = var2 == null ? null : (Integer)var2.get(var0.toLowerCase(Locale.ROOT));
         if (var3 != null && var3 > 0) {
            return var1 ? (int)Math.max(1L, Math.round(var3.intValue() * 1.15 / 1.3)) : var3;
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static double gearFactor() {
      if (factorForTests == null && FACTOR_OVERRIDE == null) {
         double var0 = config().gearFactor;
         return var0 > 0.0 && var0 <= 10.0 ? var0 : 0.4;
      } else {
         return 1.0;
      }
   }

   public static int pinnedPmc(String var0) {
      Integer var1 = var0 == null ? null : PINNED_PMC.get(var0.toLowerCase(Locale.ROOT));
      return var1 == null ? 0 : var1;
   }

   public static int pinned(String var0, int var1) {
      Integer var2 = var0 == null ? null : PINNED_SHOP.get(var0.toLowerCase(Locale.ROOT));
      return var2 == null ? var1 : (int)Math.max(1L, Math.round(var2.intValue() / priceFactor()));
   }

   public static float fleetTune(String var0) {
      Float var1 = var0 == null ? null : FLEET_TUNE.get(var0.toLowerCase(Locale.ROOT));
      float var2 = var1 == null ? 1.0F : var1;
      IvfFleetList.Model var3 = var0 == null ? null : IvfFleetList.get(var0);
      return var3 != null && "blue".equals(var3.side()) ? var2 * 1.15F : var2;
   }

   public static int tuned(String var0, int var1) {
      float var2 = fleetTune(var0);
      return var2 != 1.0F && var1 > 0 ? Math.max(1, Math.round(var1 * var2)) : var1;
   }

   private static Double factorOverride() {
      try {
         String var0 = System.getProperty("flpv.priceFactor");
         return var0 != null && !var0.isBlank() ? Double.valueOf(var0.trim()) : null;
      } catch (RuntimeException var1) {
         return null;
      }
   }

   private FLPVPriceBook() {
   }

   public static double priceFactor() {
      Double var0 = factorForTests;
      double var1 = var0 != null ? var0 : (FACTOR_OVERRIDE != null ? FACTOR_OVERRIDE : config().priceFactor);
      return var1 > 0.0 && var1 <= 10.0 ? var1 : 1.0;
   }

   public static double factoryFactor() {
      if (factorForTests == null && FACTOR_OVERRIDE == null) {
         double var0 = config().factoryFactor;
         return var0 > 0.0 && var0 <= 10.0 ? var0 : 1.0;
      } else {
         return 1.0;
      }
   }

   public static long scale(long var0) {
      if (var0 <= 0L) {
         return var0;
      } else {
         double var2 = priceFactor();
         return var2 == 1.0 ? var0 : Math.max(1L, Math.round(var0 * var2));
      }
   }

   public static int scaleInt(long var0) {
      return (int)Math.min(2147483647L, scale(var0));
   }

   public static double modelFactor(String var0, String var1) {
      Map<String, Double> var2 = config().modelFactors;
      if (var2 != null && var0 != null && !var0.isBlank()) {
         String var3 = (var0 + ":" + (var1 == null ? "" : var1)).toLowerCase(Locale.ROOT);
         String var4 = null;

         for (String var6 : var2.keySet()) {
            if (var6 != null && var3.startsWith(var6.toLowerCase(Locale.ROOT)) && (var4 == null || var6.length() > var4.length())) {
               var4 = var6;
            }
         }

         Double var7 = var4 == null ? null : (Double)var2.get(var4);
         return var7 != null && var7 > 0.0 && var7 <= 10.0 ? var7 : 1.0;
      } else {
         return 1.0;
      }
   }

   public static long scaleModel(String var0, String var1, long var2) {
      double var4 = modelFactor(var0, var1);
      return scale(var4 != 1.0 && var2 > 0L ? Math.max(1L, Math.round(var2 * var4)) : var2);
   }

   public static int scaleModelInt(String var0, String var1, long var2) {
      return (int)Math.min(2147483647L, scaleModel(var0, var1, var2));
   }

   private static FLPVPriceBook.Config fresh() {
      FLPVPriceBook.Config var0 = new FLPVPriceBook.Config();
      var0.bookVersion = 2;
      var0.rankVersion = 1;
      var0.grenadeVersion = 1;
      var0.rpg7Version = 1;
      scaleVehicles(var0);
      var0.vehicleVersion = 1;
      var0.airDollars = airScaled(var0.airDollars);
      var0.airMaterials = airScaled(var0.airMaterials);
      var0.airVersion = 1;
      return var0;
   }

   public static int vehicleScaled(int var0) {
      return var0 <= 0 ? var0 : Math.max(1, Math.round(var0 * 1.2F));
   }

   private static void scaleVehicles(FLPVPriceBook.Config var0) {
      var0.carDollars = vehicleScaled(var0.carDollars);
      var0.carMaterials = vehicleScaled(var0.carMaterials);
      var0.truckDollars = vehicleScaled(var0.truckDollars);
      var0.truckMaterials = vehicleScaled(var0.truckMaterials);
      var0.bikeDollars = vehicleScaled(var0.bikeDollars);
      var0.bikeMaterials = vehicleScaled(var0.bikeMaterials);
      var0.armoredDollars = vehicleScaled(var0.armoredDollars);
      var0.armoredMaterials = vehicleScaled(var0.armoredMaterials);
      var0.heavyDollars = vehicleScaled(var0.heavyDollars);
      var0.heavyMaterials = vehicleScaled(var0.heavyMaterials);
      var0.airDollars = vehicleScaled(var0.airDollars);
      var0.airMaterials = vehicleScaled(var0.airMaterials);
   }

   private static Map<String, Integer> defaultFpArmor() {
      LinkedHashMap var0 = new LinkedHashMap();

      for (FLPVFractureArmor.Item var2 : FLPVFractureArmor.ITEMS) {
         var0.put(var2.id(), var2.price());
      }

      return var0;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("price_book.json");
   }

   public static synchronized FLPVPriceBook.Config config() {
      if (config == null) {
         FLPVPriceBook.Config var0 = FLPVJson.read(file(), FLPVPriceBook.Config.class);
         if (var0 == null) {
            var0 = fresh();
            FLPVJson.write(file(), var0, true);
         } else if (var0.bookVersion < 2) {
            FLPVPriceBook.Config var1 = fresh();
            var1.rankVersion = var0.rankVersion;
            var1.appliedVersion = var0.appliedVersion;
            var1.arsenalVersion = var0.arsenalVersion;
            var1.grenadeApplied = var0.grenadeApplied;
            var1.rpg7Applied = var0.rpg7Applied;
            var1.vehicleApplied = var0.vehicleApplied;
            var1.airApplied = var0.airApplied;
            if (var0.truckWords != null) {
               var1.truckWords = var0.truckWords;
            }

            if (var0.armoredWords != null) {
               var1.armoredWords = var0.armoredWords;
            }

            var0 = var1;
            FLPVJson.write(file(), var1, true);
         }

         if (var0.grenadeVersion < 1) {
            var0.grenade = Math.max(1, Math.round(var0.grenade * 1.3F));
            var0.grenadeLight = Math.max(1, Math.round(var0.grenadeLight * 1.3F));
            var0.grenadeVersion = 1;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.rpg7Version < 1) {
            var0.rpg7 = 450;
            if (var0.rocket == 20) {
               var0.rocket = 150;
            }

            var0.rpg7Version = 1;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.vehicleVersion < 1) {
            scaleVehicles(var0);
            var0.vehicleVersion = 1;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.airVersion < 1) {
            var0.airDollars = airScaled(var0.airDollars);
            var0.airMaterials = airScaled(var0.airMaterials);
            var0.airVersion = 1;
            FLPVJson.write(file(), var0, true);
         }

         int var4 = var0.factorVersion;
         if (var0.factorVersion < 1) {
            if (Math.abs(var0.priceFactor - 0.8) < 1.0E-9) {
               var0.priceFactor = 0.96;
            }

            var0.factorVersion = 1;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 2) {
            if (Math.abs(var0.priceFactor - 0.96) < 1.0E-9) {
               var0.priceFactor = 0.768;
            }

            var0.factorVersion = 2;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 3) {
            if (var0.factoryFactor <= 0.0 || Math.abs(var0.factoryFactor - 1.0) < 1.0E-9) {
               var0.factoryFactor = 1.2;
            }

            var0.factorVersion = 3;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 4) {
            if (var0.fpArmor == null) {
               var0.fpArmor = defaultFpArmor();
            }

            for (FLPVFractureArmor.Item var3 : FLPVFractureArmor.ITEMS) {
               if (var3.id().equals("ru_helmet_pnv") || var3.id().equals("nato_ukr_helmet_woodland") || var3.id().equals("nato_sqad_leader_helmet_woodland")) {
                  var0.fpArmor.put(var3.id(), var3.price());
               }
            }

            var0.factorVersion = 4;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 5) {
            var0.vehiclePrices = defaultVehiclePrices();
            var0.gearFactor = 0.4;
            var0.factorVersion = 5;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 6) {
            if (var0.vehiclePrices != null) {
               defaultVehiclePrices().forEach(var0.vehiclePrices::putIfAbsent);
            }

            var0.factorVersion = 6;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 7) {
            if (var0.vehiclePrices != null) {
               defaultVehiclePrices().forEach(var0.vehiclePrices::putIfAbsent);
            }

            var0.factorVersion = 7;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 8) {
            if (var0.vehiclePrices != null && var4 >= 5) {
               for (String var8 : BEST_TANKS) {
                  var0.vehiclePrices.computeIfPresent(var8, (var0x, var1x) -> (int)(Math.round(var1x.intValue() * 1.4 / 10.0) * 10L));
               }
            }

            var0.factorVersion = 8;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 9) {
            if (var0.vehiclePrices != null) {
               Integer var6 = var0.vehiclePrices.get("humvee:m1167_m2");
               int var9 = var6 != null && var6 > 0 ? var6 : 1000;
               var0.vehiclePrices.computeIfPresent("scorpion:scorpion_ags", (var1x, var2) -> var2 == 1300 ? var9 : var2);
               var0.vehiclePrices.computeIfPresent("scorpion:scorpion_kord", (var1x, var2) -> var2 == 1350 ? var9 : var2);
            }

            var0.factorVersion = 9;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 10) {
            if (var0.vehiclePrices != null) {
               defaultVehiclePrices().forEach(var0.vehiclePrices::putIfAbsent);
            }

            var0.factorVersion = 10;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 11) {
            if (var0.vehiclePrices != null) {
               defaultVehiclePrices().forEach(var0.vehiclePrices::putIfAbsent);
            }

            var0.factorVersion = 11;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.factorVersion < 12) {
            if (var0.fpArmor != null) {
               for (FLPVFractureArmor.Item var10 : FLPVFractureArmor.ITEMS) {
                  if ("backpack".equals(var10.kind()) && var10.price() >= 150) {
                     var0.fpArmor.computeIfPresent(var10.id(), (var1x, var2) -> var2 == 50 ? var10.price() : var2);
                  }
               }
            }

            var0.factorVersion = 12;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.fpArmor == null) {
            var0.fpArmor = defaultFpArmor();
         }

         config = var0;
      }

      return config;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), config(), true);
   }

   public static synchronized void saveConfig() {
      save();
   }

   public static synchronized void resetForTests() {
      config = fresh();
      config.vehicleApplied = 1;
      config.airApplied = 1;
      config.fleetTuneApplied = 2;
   }

   private static String blob(FLPVFactoryCatalog.Entry var0) {
      return ((var0.id == null ? "" : var0.id)
            + " "
            + (var0.name == null ? "" : var0.name)
            + " "
            + (var0.itemId == null ? "" : var0.itemId)
            + " "
            + (var0.nbt == null ? "" : var0.nbt)
            + " "
            + (var0.vehicleRegistry == null ? "" : var0.vehicleRegistry)
            + " "
            + (var0.vehicleSub == null ? "" : var0.vehicleSub))
         .toLowerCase(Locale.ROOT);
   }

   private static boolean has(String var0, String... var1) {
      for (String var5 : var1) {
         if (var0.contains(var5)) {
            return true;
         }
      }

      return false;
   }

   private static String taczType(FLPVFactoryCatalog.Entry var0) {
      try {
         Matcher var1 = GUN_ID.matcher(var0.nbt == null ? "" : var0.nbt);
         if (!var1.find()) {
            return "";
         } else {
            ResourceLocation var2 = ResourceLocation.tryParse(var1.group(1));
            if (var2 == null) {
               return "";
            } else {
               String var3 = TimelessAPI.getCommonGunIndex(var2).map(var0x -> var0x.getType()).orElse("");
               return var3 == null ? "" : var3.toLowerCase(Locale.ROOT);
            }
         }
      } catch (Throwable var4) {
         return "";
      }
   }

   public static String weaponClass(FLPVFactoryCatalog.Entry var0) {
      FLPVArsenal.Gun var1 = FLPVArsenal.of(var0);
      if (var1 != null) {
         return FLPVArsenal.bookClass(var1);
      } else {
         String var2 = blob(var0);
         String var3 = var0.id == null ? "" : var0.id.toLowerCase(Locale.ROOT);
         if (has(var2, "tm_62", "tm62", "тм-62")) {
            return "mine_at";
         } else if (has(var2, "pmn_1", "pmn-", "lepestok", "пмн", "лепесток")) {
            return "mine";
         } else if (var3.contains("grenade") && !var3.contains("grenadier") && !has(var3, "m79", "m320")) {
            return "grenade";
         } else if (has(var2, "rgd5", "rgo", "dm51", "m67", "l109", "frag")) {
            return "grenade";
         } else if (has(
            var2,
            "rpg18",
            "rpg-18",
            "rpg26",
            "rpg-26",
            "rpg27",
            "rpg-27",
            "rpo_a",
            "rpo-a",
            "rpo.",
            "shmel",
            "шмел",
            "m72",
            "at4",
            "at-4",
            "kpg",
            "кпг",
            "nlaw",
            "panzerfaust",
            "pzf"
         )) {
            return "disposable";
         } else if (has(var2, "rpg", "javelin", "smaw", "bazooka", "stinger", "igla")) {
            return "rpg";
         } else if (has(var2, "m79", "m320", "gp-25", "gp25", "grenade_launcher", "grenadier")) {
            return "launcher";
         } else {
            String var4 = taczType(var0);
            switch (var4) {
               case "pistol":
                  return "pistol";
               case "smg":
                  return "smg";
               case "shotgun":
                  return "shotgun";
               case "sniper":
                  return "sniper";
               case "mg":
               case "lmg":
                  return "mg";
               case "rpg":
               case "launcher":
                  return "rpg";
               case "rifle":
               case "assault":
                  return "rifle";
               default:
                  if (var3.contains("pistol") || has(var2, "m1911", "p99", "hk45", "deagle", "p320", "m9a4", "mk23", "glock", "makarov", "pm_", "usp")) {
                     return "pistol";
                  } else if (var3.contains("sniper")
                     || var3.contains("_snp_")
                     || has(var2, "svd", "awp", "m700", "spr15", "dragonuv", "barrett", "m82", "m24", "kar98", "sv-98", "vss")) {
                     return "sniper";
                  } else if (var3.contains("_mg_") || var3.contains("gunner") || has(var2, "rpk", "m249", "hamr", "quatro", "pkm", "m60", "ultimax", "minimi")) {
                     return "mg";
                  } else if (var3.contains("shotgun") || has(var2, "m870", "spas", "saiga", "mossberg", "remington_870")) {
                     return "shotgun";
                  } else {
                     return !var3.contains("engineer")
                           && !var3.contains("_eng_")
                           && !has(var2, "mp5", "ump", "mp7", "aks74u", "aks-74u", "vector", "p90", "uzi", "mac10", "pp-19", "bizon", "aug_para")
                        ? "rifle"
                        : "smg";
                  }
            }
         }
      }
   }

   private static int weaponDollars(String var0, FLPVFactoryCatalog.Entry var1, FLPVPriceBook.Config var2) {
      return switch (var0) {
         case "pistol" -> var2.pistol;
         case "smg" -> var2.smg;
         case "shotgun" -> var2.shotgun;
         case "mg" -> var2.mg;
         case "sniper" -> var2.sniper;
         case "launcher" -> var2.launcher;
         case "rpg" -> isRpg7(var1) ? var2.rpg7 : var2.rpg;
         case "disposable" -> var2.disposable;
         case "grenade" -> has(blob(var1), "rgd5", "m67", "frag") ? var2.grenadeLight : var2.grenade;
         case "mine" -> Math.max(1, var2.mineAp);
         case "mine_at" -> Math.max(1, var2.mineAt);
         default -> var2.rifle;
      };
   }

   public static boolean isRpg7(FLPVFactoryCatalog.Entry var0) {
      return var0 != null && "WEAPON".equals(var0.category) && has(blob(var0), "tacz:rpg7");
   }

   public static boolean isRocket(FLPVFactoryCatalog.Entry var0) {
      return has(blob(var0), "rpg_rocket", "rocket", "pg7", "pg-7", "og7", "og-7");
   }

   private static int ammoRate(FLPVFactoryCatalog.Entry var0, FLPVPriceBook.Config var1) {
      String var2 = blob(var0);
      if (has(var2, "9mm", "45acp", "9x19", "357", "38", "22lr", "5.7", "57x28", "46x30")) {
         return var1.ammoPistol;
      } else {
         return has(var2, "762x51", "762x54", "50bmg", "338", "12g", "300blk", "308", "50ae", "127x", "792x57", "30_06", "3006")
            ? var1.ammoHeavy
            : var1.ammoRifle;
      }
   }

   private static int attachmentDollars(FLPVFactoryCatalog.Entry var0, FLPVPriceBook.Config var1) {
      String var2 = blob(var0);
      if (has(var2, "thermal", "тепловиз", "flir")) {
         return var1.thermal;
      } else if (has(var2, "silencer", "suppressor", "muzzle", "brake", "compensator", "глушит")) {
         return var1.muzzle;
      } else if (has(var2, "grip", "foregrip", "рукоят")) {
         return var1.grip;
      } else if (has(var2, "laser", "peq", "лазер")) {
         return var1.laser;
      } else if (has(var2, "mag", "магазин")) {
         return var1.magazine;
      } else if (has(var2, "red_dot", "reddot", "okp7", "okp-7", "sight_rmr", "rmr", "красная точка", "коллимат")) {
         return has(var2, "okp7", "okp-7", "red_dot", "reddot", "rmr", "красная точка") ? var1.redDot : var1.collimator;
      } else if (has(var2, "holo", "eotech", "exp3", "kobra", "collimator", "micro")) {
         return var1.collimator;
      } else if (has(var2, "acog", "scope", "optic", "прицел", "pso", "pu_", "x4", "x6", "x8", "x10", "4x", "6x", "8x", "10x", "sight")) {
         return has(var2, "x6", "x8", "x10", "6x", "8x", "10x", "sniper", "long") ? var1.scopeHigh : var1.scopeLow;
      } else {
         return var1.otherAttachment;
      }
   }

   private static int armorDollars(FLPVFactoryCatalog.Entry var0, FLPVPriceBook.Config var1) {
      String var2 = blob(var0);
      if (has(var2, "helmet", "helm", "шлем", "ssh", "6b47", "6b7", "pasgt")) {
         return var1.helmet;
      } else if (has(var2, "pants", "leggings", "trousers", "штаны", "поножи")) {
         return var1.pants;
      } else if (has(var2, "backpack", "bag", "рюкзак")) {
         return var1.backpack;
      } else if (has(var2, "heavy", "plate", "6b43", "6b45", "тяж", "ratnik", "iotv", "crye")) {
         return var1.vestHeavy;
      } else {
         return has(var2, "light", "lite", "легк") ? var1.vestLight : var1.vestMedium;
      }
   }

   public static String vehicleClass(FLPVFactoryCatalog.Entry var0, FLPVPriceBook.Config var1) {
      if (IvfRules.isIvfRegistry(var0.vehicleRegistry)) {
         IvfFleetList.Model var4 = IvfFleetList.get(var0.vehicleSub);
         if (var4 != null) {
            return "car".equals(var4.priceClass()) ? "light" : var4.priceClass();
         } else {
            IvfFleet.Model var5 = IvfFleet.model(var0.vehicleSub);
            return IvfRules.priceClass(var5 == null ? "" : var5.vehicleClass());
         }
      } else {
         FLPVVehicleClass.Kind var2 = FLPVVehicleClass.of(var0.vehicleRegistry, var0.vehicleSub);
         if (var2 == FLPVVehicleClass.Kind.AIR) {
            return "air";
         } else if (var2 == FLPVVehicleClass.Kind.HEAVY) {
            return "heavy";
         } else {
            String var3 = blob(var0);
            return has(var3, var1.armoredWords.toArray(new String[0])) ? "armored" : "light";
         }
      }
   }

   private static void set(FLPVFactoryCatalog.Entry var0, int var1, int var2) {
      var0.priceDollars = Math.max(1, var1);
      var0.priceMaterials = Math.max(0, var2);
   }

   private static int mats(int var0, int var1, FLPVPriceBook.Config var2) {
      return Math.max(var1, var0 / Math.max(1, var2.dollarsPerMaterial));
   }

   public static String rankString(int var0) {
      return "#" + Math.max(0, Math.min(14, var0));
   }

   public static boolean price(FLPVFactoryCatalog.Entry var0, FLPVPriceBook.Config var1) {
      if (var0 != null && var0.category != null) {
         if (!"VEHICLE".equals(var0.category) && FLPVUnitPerks.gateOf(var0.itemId, var0.nbt) == FLPVUnitPerks.Gate.DRONE) {
            return false;
         } else {
            FLPVArsenal.Gun var2 = "WEAPON".equals(var0.category) ? FLPVArsenal.of(var0) : null;
            if (var2 != null) {
               return FLPVArsenal.priceFactory(var0, var2);
            } else {
               int var3 = var0.priceDollars;
               int var4 = var0.priceMaterials;
               int var5 = var0.count;
               String var6 = var0.minRank;
               String var7 = var0.side;
               String var8 = var0.post;
               String var9 = var0.category;
               switch (var9) {
                  case "WEAPON":
                     int var20 = weaponDollars(weaponClass(var0), var0, var1);
                     set(var0, var20, mats(var20, 2, var1));
                     break;
                  case "AMMO":
                     if (isRocket(var0)) {
                        var0.count = 1;
                        set(var0, Math.max(1, var1.rocket), 1);
                     } else {
                        int var19 = Math.max(1, var1.ammoPack);
                        var0.count = var19;
                        int var22 = Math.max(1, ammoRate(var0, var1));
                        set(var0, var22, 1);
                     }
                     break;
                  case "ATTACHMENT":
                     int var18 = attachmentDollars(var0, var1);
                     set(var0, var18, mats(var18, 1, var1));
                     break;
                  case "ARMOR":
                     FLPVFractureArmor.Item var17 = FLPVFractureArmor.of(var0.itemId);
                     int var21 = var17 != null ? FLPVFractureArmor.price(var17, var1) : armorDollars(var0, var1);
                     set(var0, var21, mats(var21, 2, var1));
                     if (var17 != null) {
                        var0.side = var17.side();
                        var0.post = var17.post();
                     }
                     break;
                  case "VEHICLE":
                     if (!FLPVHangarVehicles.available(var0.vehicleRegistry)) {
                        return false;
                     }

                     String var11 = vehicleClass(var0, var1);
                     String var12 = blob(var0);
                     boolean var13 = IvfRules.isIvfRegistry(var0.vehicleRegistry);
                     byte var15 = -1;
                     switch (var11.hashCode()) {
                        case -738649570:
                           if (var11.equals("armored")) {
                              var15 = 2;
                           }
                           break;
                        case 96586:
                           if (var11.equals("air")) {
                              var15 = 0;
                           }
                           break;
                        case 99152071:
                           if (var11.equals("heavy")) {
                              var15 = 1;
                           }
                     }

                     label167: {
                        switch (var15) {
                           case 0:
                              set(var0, var1.airDollars, var1.airMaterials);
                              var0.minRank = rankString(var1.rankAir);
                              break label167;
                           case 1:
                              set(var0, var1.heavyDollars, var1.heavyMaterials);
                              var0.minRank = rankString(var1.rankHeavy);
                              break label167;
                           case 2:
                              set(var0, var1.armoredDollars, var1.armoredMaterials);
                              var0.minRank = rankString(var1.rankArmored);
                              break label167;
                        }

                        if (!var13 || var0.vehicleSub == null || !var0.vehicleSub.startsWith("pitbike:") && !var0.vehicleSub.startsWith("quad:")) {
                           boolean var16 = var13 ? var11.equals("truck") : has(var12, var1.truckWords.toArray(new String[0]));
                           set(var0, var16 ? var1.truckDollars : var1.carDollars, var16 ? var1.truckMaterials : var1.carMaterials);
                           var0.minRank = rankString(var1.rankLight);
                        } else {
                           set(var0, var1.bikeDollars, var1.bikeMaterials);
                           var0.minRank = rankString(var1.rankBike);
                        }
                     }

                     if (var13 && fleetTune(var0.vehicleSub) != 1.0F) {
                        set(var0, tuned(var0.vehicleSub, var0.priceDollars), tuned(var0.vehicleSub, var0.priceMaterials));
                     }

                     if (var13) {
                        var0.priceDollars = pinned(var0.vehicleSub, var0.priceDollars);
                     }
                     break;
                  default:
                     return false;
               }

               return var3 != var0.priceDollars
                  || var4 != var0.priceMaterials
                  || var5 != var0.count
                  || (var6 == null ? var0.minRank != null : !var6.equals(var0.minRank))
                  || !Objects.equals(var7, var0.side)
                  || !Objects.equals(var8, var0.post);
            }
         }
      } else {
         return false;
      }
   }

   private static boolean priceDrone(FLPVFactoryCatalog.Entry var0) {
      if (var0 != null && var0.id != null && var0.id.startsWith("drone:")) {
         String var1 = var0.id.substring("drone:".length());

         for (String[] var5 : FLPVSupplierCatalog.DRONES) {
            if (var5[0].equals(var1)) {
               int var6 = Integer.parseInt(var5[1]);
               int var7 = Math.max(1, var6 / 20);
               if (var0.priceDollars == var6 && var0.priceMaterials == var7) {
                  return false;
               }

               var0.priceDollars = var6;
               var0.priceMaterials = var7;
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static int priceAll(List<FLPVFactoryCatalog.Entry> var0) {
      FLPVPriceBook.Config var1 = config();
      int var2 = 0;

      for (FLPVFactoryCatalog.Entry var4 : var0) {
         if (price(var4, var1)) {
            var2++;
         }

         if (priceDrone(var4)) {
            var2++;
         }
      }

      return var2;
   }

   public static synchronized boolean migrate(List<FLPVFactoryCatalog.Entry> var0) {
      FLPVPriceBook.Config var1 = config();
      boolean var2 = migrateRanks(var0, var1) | migrateGrenades(var0, var1) | migrateRpg7(var0, var1);
      if (var1.appliedVersion >= 2) {
         return var2;
      } else {
         int var3 = priceAll(var0);
         boolean var4 = false;

         for (FLPVFactoryCatalog.Entry var6 : var0) {
            if (var6 != null && "VEHICLE".equals(var6.category)) {
               var4 = true;
            }
         }

         if (var4 && !FLPVHangarIv.available()) {
            FLPV.LOGGER.info("Price book v{}: {} catalog entries priced, the vehicles wait for Immersive Vehicles", 2, var3);
            return var3 > 0;
         } else {
            var1.appliedVersion = 2;
            save();
            FLPV.LOGGER.info("Price book v{}: {} catalog entries priced", 2, var3);
            return var3 > 0 || var2;
         }
      }
   }

   private static boolean migrateRanks(List<FLPVFactoryCatalog.Entry> var0, FLPVPriceBook.Config var1) {
      if (var1.rankVersion >= 1) {
         return false;
      } else {
         boolean var2 = false;

         for (FLPVFactoryCatalog.Entry var4 : var0) {
            if (var4 != null && "VEHICLE".equals(var4.category)) {
               var2 = true;
            }
         }

         if (var2 && !FLPVHangarIv.available()) {
            return false;
         } else {
            var1.rankLight = 3;
            var1.rankArmored = 6;
            var1.rankHeavy = 9;
            var1.rankAir = 9;
            int var7 = 0;

            for (FLPVFactoryCatalog.Entry var5 : var0) {
               if (var5 != null && "VEHICLE".equals(var5.category) && var5.vehicleRegistry != null && FLPVHangarVehicles.available(var5.vehicleRegistry)) {
                  String var6 = vehicleRank(var5, var1);
                  if (!var6.equals(var5.minRank)) {
                     var5.minRank = var6;
                     var7++;
                  }
               }
            }

            var1.rankVersion = 1;
            save();
            FLPV.LOGGER.info("Price book ranks v{}: {} vehicles got the new rank", 1, var7);
            return var7 > 0;
         }
      }
   }

   private static boolean migrateGrenades(List<FLPVFactoryCatalog.Entry> var0, FLPVPriceBook.Config var1) {
      if (var1.grenadeApplied >= 1) {
         return false;
      } else {
         int var2 = 0;

         for (FLPVFactoryCatalog.Entry var4 : var0) {
            if (var4 != null && "WEAPON".equals(var4.category) && "grenade".equals(weaponClass(var4)) && price(var4, var1)) {
               var2++;
            }
         }

         var1.grenadeApplied = 1;
         save();
         FLPV.LOGGER.info("Price book grenades v{}: {} grenades got the new price", 1, var2);
         return var2 > 0;
      }
   }

   private static boolean migrateRpg7(List<FLPVFactoryCatalog.Entry> var0, FLPVPriceBook.Config var1) {
      if (var1.rpg7Applied >= 1) {
         return false;
      } else {
         int var2 = 0;

         for (FLPVFactoryCatalog.Entry var4 : var0) {
            if (var4 != null) {
               boolean var5 = isRpg7(var4);
               boolean var6 = "AMMO".equals(var4.category) && "tacz:ammo".equals(var4.itemId) && var4.nbt != null && var4.nbt.contains("tacz:rpg_rocket");
               if ((var5 || var6) && price(var4, var1)) {
                  var2++;
               }
            }
         }

         var1.rpg7Applied = 1;
         save();
         FLPV.LOGGER.info("Price book RPG-7 v{}: {} lines got the new price", 1, var2);
         return var2 > 0;
      }
   }

   public static synchronized boolean migrateVehicleLines(List<FLPVFactoryCatalog.Entry> var0, boolean var1) {
      FLPVPriceBook.Config var2 = config();
      if (var2.vehicleApplied >= 1) {
         return false;
      } else {
         int var3 = 0;
         if (var1) {
            for (FLPVFactoryCatalog.Entry var5 : var0) {
               if (var5 != null && "VEHICLE".equals(var5.category)) {
                  var5.priceDollars = vehicleScaled(var5.priceDollars);
                  var5.priceMaterials = vehicleScaled(var5.priceMaterials);
                  var3++;
               }
            }
         }

         var2.vehicleApplied = 1;
         save();
         FLPV.LOGGER.info("Price book vehicles v{}: {} lines of the catalog grew x{}", new Object[]{1, var3, 1.2F});
         return var3 > 0;
      }
   }

   public static int airScaled(int var0) {
      return var0 <= 0 ? var0 : Math.max(1, Math.round(var0 * 0.7692308F));
   }

   public static int air(String var0, int var1) {
      return "air".equals(var0) ? airScaled(var1) : var1;
   }

   public static synchronized boolean migrateAirLines(List<FLPVFactoryCatalog.Entry> var0, boolean var1) {
      FLPVPriceBook.Config var2 = config();
      if (var2.airApplied >= 1) {
         return false;
      } else {
         ArrayList<FLPVFactoryCatalog.Entry> var3 = new ArrayList<>();
         if (var1) {
            for (FLPVFactoryCatalog.Entry var5 : var0) {
               if (var5 != null && "VEHICLE".equals(var5.category)) {
                  if (!IvfRules.isIvfRegistry(var5.vehicleRegistry) && !FLPVHangarVehicles.available(var5.vehicleRegistry)) {
                     return false;
                  }

                  if ("air".equals(vehicleClass(var5, var2))) {
                     var3.add(var5);
                  }
               }
            }
         }

         for (FLPVFactoryCatalog.Entry var7 : var3) {
            var7.priceDollars = airScaled(var7.priceDollars);
            var7.priceMaterials = airScaled(var7.priceMaterials);
         }

         var2.airApplied = 1;
         save();
         FLPV.LOGGER.info("Price book aircraft v{}: {} lines of the catalog got / 1.3", 1, var3.size());
         return !var3.isEmpty();
      }
   }

   public static synchronized boolean tuneFleetLines(List<FLPVFactoryCatalog.Entry> var0, boolean var1) {
      FLPVPriceBook.Config var2 = config();
      if (var2.fleetTuneApplied >= 2) {
         return false;
      } else {
         int var3 = 0;
         if (var1) {
            for (FLPVFactoryCatalog.Entry var5 : var0) {
               if (var5 != null && "VEHICLE".equals(var5.category) && IvfRules.isIvfRegistry(var5.vehicleRegistry)) {
                  Float var6 = var2.fleetTuneApplied >= 1 ? FLEET_TUNE_V2.get(var5.vehicleSub == null ? "" : var5.vehicleSub.toLowerCase(Locale.ROOT)) : null;
                  float var7 = var2.fleetTuneApplied >= 1 ? (var6 == null ? 1.0F : var6) : fleetTune(var5.vehicleSub);
                  if (var7 != 1.0F) {
                     if (var5.priceDollars > 0) {
                        var5.priceDollars = Math.max(1, Math.round(var5.priceDollars * var7));
                     }

                     if (var5.priceMaterials > 0) {
                        var5.priceMaterials = Math.max(1, Math.round(var5.priceMaterials * var7));
                     }

                     var3++;
                  }
               }
            }
         }

         var2.fleetTuneApplied = 2;
         save();
         FLPV.LOGGER.info("Price book fleet tune v{}: {} lines of the catalog changed", 2, var3);
         return var3 > 0;
      }
   }

   public static String vehicleRank(FLPVFactoryCatalog.Entry var0, FLPVPriceBook.Config var1) {
      String var2 = vehicleClass(var0, var1);
      boolean var3 = IvfRules.isIvfRegistry(var0.vehicleRegistry);

      return switch (var2) {
         case "air" -> rankString(var1.rankAir);
         case "heavy" -> rankString(var1.rankHeavy);
         case "armored" -> rankString(var1.rankArmored);
         default -> !var3 || var0.vehicleSub == null || !var0.vehicleSub.startsWith("pitbike:") && !var0.vehicleSub.startsWith("quad:")
            ? rankString(var1.rankLight)
            : rankString(var1.rankBike);
      };
   }

   public static synchronized int applyNow() {
      int var0 = priceAll(FLPVFactoryCatalog.allUnfiltered());
      config().appliedVersion = 2;
      save();
      FLPVFactoryCatalog.saveNow();
      FLPVSupplierCatalog.reload(true);
      return var0;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pricebook").requires(var0x -> var0x.hasPermission(3)))
               .executes(
                  var0x -> {
                     for (String var2 : summary()) {
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Цены] §f" + var2), false);
                     }

                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(
                           () -> Component.literal(
                              "§7Таблица цен: config/flpv/price_book.json. Пересчитать каталоги завода и поставщика по ней: /fp pricebook apply"
                           ),
                           false
                        );
                     return 1;
                  }
               ))
            .then(
               Commands.literal("apply")
                  .executes(
                     var0x -> {
                        int var1 = applyNow();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal(
                                 "§a[Цены] Каталоги пересчитаны по таблице: изменено позиций завода " + var1 + ", каталог поставщика собран заново."
                              ),
                              true
                           );
                        return 1;
                     }
                  )
            )
      );
      FLPVArsenal.attach(var0);
   }

   public static List<String> summary() {
      ArrayList var0 = new ArrayList();

      for (String var4 : new String[]{"WEAPON", "AMMO", "ATTACHMENT", "ARMOR", "VEHICLE"}) {
         int var5 = 0;
         int var6 = Integer.MAX_VALUE;
         int var7 = 0;

         for (FLPVFactoryCatalog.Entry var9 : FLPVFactoryCatalog.allUnfiltered()) {
            if (var4.equals(var9.category)) {
               var5++;
               var6 = Math.min(var6, var9.priceDollars);
               var7 = Math.max(var7, var9.priceDollars);
            }
         }

         if (var5 > 0) {
            var0.add(var4 + ": " + var5 + " шт., от " + var6 + " до " + var7 + " $");
         }
      }

      return var0;
   }

   public static final class Config {
      public int appliedVersion;
      public int bookVersion;
      public int arsenalVersion;
      public int pistol = 30;
      public int smg = 70;
      public int shotgun = 80;
      public int rifle = 120;
      public int mg = 250;
      public int sniper = 300;
      public int launcher = 150;
      public int rpg = 200;
      public int disposable = 70;
      public int grenade = 20;
      public int grenadeLight = 10;
      public int grenadeVersion;
      public int grenadeApplied;
      public int rpg7 = 450;
      public int rpg7Version;
      public int rpg7Applied;
      public int vehicleVersion;
      public int vehicleApplied;
      public int airVersion;
      public int airApplied;
      public int fleetTuneApplied;
      public int mineAp = 40;
      public int mineAt = 150;
      public int ammoPack = 32;
      public int ammoPistol = 4;
      public int ammoRifle = 6;
      public int ammoHeavy = 10;
      public int rocket = 150;
      public int redDot = 20;
      public int collimator = 30;
      public int scopeLow = 60;
      public int scopeHigh = 140;
      public int thermal = 400;
      public int muzzle = 40;
      public int grip = 20;
      public int magazine = 35;
      public int laser = 25;
      public int otherAttachment = 25;
      public int helmet = 70;
      public int vestLight = 75;
      public int vestMedium = 110;
      public int vestHeavy = 180;
      public int pants = 40;
      public int backpack = 40;
      public Map<String, Integer> fpArmor = FLPVPriceBook.defaultFpArmor();
      public int carDollars = 1200;
      public int carMaterials = 150;
      public int truckDollars = 1800;
      public int truckMaterials = 250;
      public int bikeDollars = 450;
      public int bikeMaterials = 40;
      public int rankBike = 3;
      public int armoredDollars = 5000;
      public int armoredMaterials = 400;
      public int heavyDollars = 12000;
      public int heavyMaterials = 900;
      public int airDollars = 15000;
      public int airMaterials = 1000;
      public int rankLight = 3;
      public int rankArmored = 6;
      public int rankHeavy = 9;
      public int rankAir = 9;
      public int rankVersion;
      public double priceFactor = 0.768;
      public int factorVersion;
      public double factoryFactor = 1.2;
      public double gearFactor = 0.4;
      public Map<String, Integer> vehiclePrices = FLPVPriceBook.defaultVehiclePrices();
      public Map<String, Double> modelFactors = new LinkedHashMap<>(Map.of("tigr:", 0.7, "qmp_s:gaz_tiger", 0.7, "humvee:", 1.1));
      public int dollarsPerMaterial = 10;
      public List<String> truckWords = new ArrayList<>(
         List.of("ural", "kamaz", "kraz", "zil", "gaz-66", "gaz66", "truck", "m35", "m923", "hemtt", "tatra", "mtlb-t", "урал", "камаз", "зил")
      );
      public List<String> armoredWords = new ArrayList<>(
         List.of(
            "btr",
            "bmp",
            "bmd",
            "brdm",
            "bradley",
            "stryker",
            "m113",
            "lav",
            "tigr",
            "mrap",
            "cv90",
            "marder",
            "boxer",
            "piranha",
            "warrior",
            "asu",
            "sprut",
            "mtlb",
            "vbci",
            "ifv",
            "apc",
            "bumerang",
            "kurganets",
            "typhoon",
            "tiger",
            "бтр",
            "бмп",
            "бмд",
            "брдм",
            "тигр"
         )
      );
   }
}
