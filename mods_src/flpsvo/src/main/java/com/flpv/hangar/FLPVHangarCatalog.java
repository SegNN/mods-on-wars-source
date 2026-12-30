package com.flpv.hangar;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVTrophies;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVWipeLaunch;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVHangarCatalog {
   public static volatile boolean testQmpHangar;
   private static final Map<FLPVTeam, FLPVHangarCatalog.Kept> KEPT = new ConcurrentHashMap<>();

   private FLPVHangarCatalog() {
   }

   private static boolean hangarRegistry(String var0) {
      return IvfRules.isIvfRegistry(var0) || testQmpHangar && isQmp(var0);
   }

   public static List<FLPVHangarCatalog.Model> models(FLPVTeam var0) {
      if (!var0.isPlayable()) {
         return new ArrayList<>();
      } else {
         long var1 = System.nanoTime();
         FLPVHangar.Config var3 = FLPVHangar.config();
         FLPVHangarCatalog.Kept var4 = KEPT.get(var0);
         if (var4 == null || var4.config() != var3 || var4.qmp() != testQmpHangar || var1 - var4.at() > 5000000000L) {
            KEPT.put(var0, var4 = new FLPVHangarCatalog.Kept(var1, var3, testQmpHangar, List.copyOf(build(var0))));
         }

         return var4.list();
      }
   }

   private static List<FLPVHangarCatalog.Model> build(FLPVTeam var0) {
      ArrayList<FLPVHangarCatalog.Model> var1 = new ArrayList<>();
      FLPVHangar.Config var2 = FLPVHangar.config();

      for (FLPVFactoryCatalog.Entry var4 : FLPVFactoryCatalog.all()) {
         if ("VEHICLE".equals(var4.category)
            && var4.enabled
            && var4.vehicleRegistry != null
            && !var4.vehicleRegistry.isEmpty()
            && hangarRegistry(var4.vehicleRegistry)) {
            String var5 = FLPVFactoryCatalog.vehicleSide(var4);
            if (var5 != null && IvfRules.sideServes(var5, var0.configName()) && !FLPVFactoryCatalog.bannedFor(var4, var0)) {
               double var6 = personalFactor(var4.vehicleSub);
               var1.add(
                  new FLPVHangarCatalog.Model(
                     var4.vehicleRegistry,
                     var4.vehicleSub == null ? "" : var4.vehicleSub,
                     var4.name != null && !var4.name.isBlank() ? var4.name : var4.vehicleRegistry,
                     var4.minRank == null ? "" : var4.minRank,
                     personalDollars(var4, var2, var6),
                     FLPVTrophies.hangarPrice(var4),
                     (int)Math.min(2147483647L, Math.round(Math.max(1, var4.priceDollars) * var2.researchPriceFactor)),
                     Math.max(1, var4.priceMaterials),
                     (int)Math.min(2147483647L, Math.round(Math.max(1, var4.priceDollars) * var2.factionDollarsFactor))
                  )
               );
            }
         }
      }

      var1.sort((var0x, var1x) -> var0x.name().toLowerCase(Locale.ROOT).compareTo(var1x.name().toLowerCase(Locale.ROOT)));
      return var1;
   }

   public static List<FLPVHangarCatalog.Model> modelsFor(ServerPlayer var0, FLPVTeam var1) {
      List<FLPVHangarCatalog.Model> var2 = models(var1);
      if (!FLPVOrgs.isMemberOf(var0.getUUID(), "pmc")) {
         return var2;
      } else {
         ArrayList<FLPVHangarCatalog.Model> var3 = new ArrayList<>(var2);
         FLPVTeam var4 = var1 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;

         for (FLPVHangarCatalog.Model var6 : models(var4)) {
            boolean var7 = false;

            for (FLPVHangarCatalog.Model var9 : var3) {
               if (var9.key().equalsIgnoreCase(var6.key())) {
                  var7 = true;
               }
            }

            if (!var7) {
               var3.add(var6);
            }
         }

         var3.sort((var0x, var1x) -> var0x.name().toLowerCase(Locale.ROOT).compareTo(var1x.name().toLowerCase(Locale.ROOT)));
         return var3;
      }
   }

   public static FLPVHangarCatalog.Model findFor(ServerPlayer var0, FLPVTeam var1, String var2, String var3) {
      String var4 = var3 == null ? "" : var3;

      for (FLPVHangarCatalog.Model var6 : modelsFor(var0, var1)) {
         if (var6.registry().equalsIgnoreCase(var2) && var6.sub().equalsIgnoreCase(var4)) {
            return var6;
         }
      }

      return null;
   }

   public static List<FLPVHangarCatalog.Model> modelsFor(UUID var0, FLPVTeam var1) {
      List<FLPVHangarCatalog.Model> var2 = models(var1);
      if (var1.isPlayable() && FLPVOrgs.svoboda(var0)) {
         ArrayList<FLPVHangarCatalog.Model> var3 = new ArrayList<>(var2);
         HashSet<String> var4 = new HashSet<>();

         for (FLPVHangarCatalog.Model var6 : var2) {
            var4.add(var6.registry().toLowerCase(Locale.ROOT) + "|" + var6.sub().toLowerCase(Locale.ROOT));
         }

         for (FLPVHangarCatalog.Model var8 : models(var1 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED)) {
            if (var4.add(var8.registry().toLowerCase(Locale.ROOT) + "|" + var8.sub().toLowerCase(Locale.ROOT))) {
               var3.add(var8);
            }
         }

         return var3;
      } else {
         return var2;
      }
   }

   public static FLPVTeam sideOf(UUID var0, FLPVTeam var1, String var2, String var3) {
      if (find(var1, var2, var3) == null && FLPVOrgs.svoboda(var0)) {
         FLPVTeam var4 = var1 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;
         return find(var4, var2, var3) != null ? var4 : var1;
      } else {
         return var1;
      }
   }

   public static FLPVHangarCatalog.Model find(FLPVTeam var0, String var1, String var2) {
      String var3 = var2 == null ? "" : var2;

      for (FLPVHangarCatalog.Model var5 : models(var0)) {
         if (var5.registry().equalsIgnoreCase(var1) && var5.sub().equalsIgnoreCase(var3)) {
            return var5;
         }
      }

      return null;
   }

   public static FLPVHangarCatalog.Model findAny(FLPVTeam var0, String var1, String var2) {
      FLPVHangarCatalog.Model var3 = find(var0, var1, var2);
      if (var3 == null && var0.isPlayable()) {
         String var4 = var2 == null ? "" : var2;
         FLPVHangar.Config var5 = FLPVHangar.config();

         for (FLPVFactoryCatalog.Entry var7 : FLPVFactoryCatalog.allUnfiltered()) {
            if ("VEHICLE".equals(var7.category)
               && var7.vehicleRegistry != null
               && var7.vehicleRegistry.equalsIgnoreCase(var1)
               && (var7.vehicleSub == null || var7.vehicleSub.equalsIgnoreCase(var4))) {
               String var8 = FLPVFactoryCatalog.vehicleSide(var7);
               if (var8 != null && IvfRules.sideServes(var8, var0.configName())) {
                  return new FLPVHangarCatalog.Model(
                     var7.vehicleRegistry,
                     var7.vehicleSub == null ? "" : var7.vehicleSub,
                     var7.name != null && !var7.name.isBlank() ? var7.name : var7.vehicleRegistry,
                     var7.minRank == null ? "" : var7.minRank,
                     personalDollars(var7, var5, 1.0),
                     FLPVTrophies.hangarPrice(var7),
                     (int)Math.min(2147483647L, Math.round(Math.max(1, var7.priceDollars) * var5.researchPriceFactor)),
                     Math.max(1, var7.priceMaterials),
                     (int)Math.min(2147483647L, Math.round(Math.max(1, var7.priceDollars) * var5.factionDollarsFactor))
                  );
               }
            }
         }

         return null;
      } else {
         return var3;
      }
   }

   public static double personalFactor(String var0) {
      if (var0 == null) {
         return 1.0;
      } else {
         Double var1 = FLPVHangar.config().personalModelFactor == null ? null : FLPVHangar.config().personalModelFactor.get(var0.toLowerCase(Locale.ROOT));
         return var1 != null && !(var1 <= 0.0) ? var1 : 1.0;
      }
   }

   public static boolean personalAllowed(FLPVTeam var0, String var1, String var2) {
      if (!hangarRegistry(var1)) {
         return false;
      } else if (var2 == null) {
         return true;
      } else {
         List var3 = var0 == FLPVTeam.RED ? FLPVHangar.config().redPersonalBanned : (var0 == FLPVTeam.BLUE ? FLPVHangar.config().bluePersonalBanned : null);
         return !matches(var3, var2);
      }
   }

   static boolean matches(List<String> var0, String var1) {
      if (var0 != null && var1 != null) {
         String var2 = var1.toLowerCase(Locale.ROOT);

         for (String var4 : var0) {
            if (var4 != null
               && !var4.isBlank()
               && (var4.endsWith(":") ? var2.startsWith(var4.toLowerCase(Locale.ROOT)) : var2.equals(var4.toLowerCase(Locale.ROOT)))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean logisticsOnly(String var0) {
      return matches(FLPVHangar.config().logisticsOnly, var0);
   }

   public static String purchaseProblem(ServerPlayer var0, String var1) {
      if (!logisticsOnly(var1) || var0.hasPermissions(2) || FLPVWipeLaunch.open()) {
         return null;
      } else if (FLPVOrgs.noLimits(var0.getUUID())) {
         return null;
      } else {
         return FLPVUnits.getUnit(var0.getUUID()) == FLPVRanks.Subdivision.LB ? null : "Эту машину покупают только бойцы ЛБ (логистический батальон).";
      }
   }

   public static boolean isQmp(String var0) {
      return FLPVFactoryCatalog.qmpSide(var0) != null;
   }

   public static boolean isHangarVehicle(String var0) {
      return hangarRegistry(var0);
   }

   public static String icon(String var0) {
      return icon(var0, "");
   }

   public static String icon(String var0, String var1) {
      if (IvfRules.isIvfRegistry(var0)) {
         return IvfFleet.icon(var1);
      } else {
         int var2 = var0.indexOf(58);
         return var2 < 0 ? "" : var0.substring(0, var2) + ":textures/item/vehicles/" + var0.substring(var2 + 1) + ".png";
      }
   }

   private static int personalDollars(FLPVFactoryCatalog.Entry var0, FLPVHangar.Config var1, double var2) {
      int var4 = FLPVPriceBook.fleetPrice(var0.vehicleSub, false);
      return var4 <= 0
         ? FLPVPriceBook.scaleModelInt(
            var0.vehicleRegistry,
            var0.vehicleSub,
            Math.round(Math.max((long)var1.personalMinDollars, Math.round(Math.max(1, var0.priceDollars) * var1.personalPriceFactor * var2)) * markup(var1))
         )
         : (int)Math.max(1L, Math.round(var4 * (var1.personalFleetFactor > 0.0 && var1.personalFleetFactor <= 20.0 ? var1.personalFleetFactor : 1.5)));
   }

   static double markup(FLPVHangar.Config var0) {
      return var0.personalMarkup > 0.0 && var0.personalMarkup < 10.0 ? var0.personalMarkup : 1.0;
   }

   private record Kept(long at, FLPVHangar.Config config, boolean qmp, List<FLPVHangarCatalog.Model> list) {
   }

   public record Model(
      String registry,
      String sub,
      String name,
      String minRank,
      int personalDollars,
      int personalMaterials,
      int researchDollars,
      int spawnMaterials,
      int spawnDollars
   ) {
      public String key() {
         return this.registry + "|" + this.sub;
      }
   }
}
