package com.flpv.hangar;

import com.flpv.data.FLPVRanks;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.ivf.IvfRules;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipeLaunch;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.jsondefs.JSONVehicle.VehicleMotorized;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVVehicleClass {
   private static final Map<String, FLPVVehicleClass.Kind> CACHE = new ConcurrentHashMap<>();
   private static final Map<String, Integer> MASS = new ConcurrentHashMap<>();
   public static boolean testIgnoreOp;

   private FLPVVehicleClass() {
   }

   private static String key(String var0, String var1) {
      return (var0 == null ? "" : var0.toLowerCase(Locale.ROOT)) + "|" + (var1 == null ? "" : var1.toLowerCase(Locale.ROOT));
   }

   public static void clearCache() {
      CACHE.clear();
      MASS.clear();
   }

   public static FLPVVehicleClass.Kind of(String var0, String var1) {
      return var0 != null && !var0.isBlank() ? CACHE.computeIfAbsent(key(var0, var1), var2 -> compute(var0, var1)) : FLPVVehicleClass.Kind.LIGHT;
   }

   private static FLPVVehicleClass.Kind compute(String var0, String var1) {
      FLPVHangar.Config var2 = FLPVHangar.config();
      if (var2.classOverrides != null) {
         String var3 = null;
         if (IvfRules.isIvfRegistry(var0) && var1 != null) {
            var3 = var2.classOverrides.get((var0 + ":" + var1).toLowerCase(Locale.ROOT));
            if (var3 == null) {
               var3 = var2.classOverrides.get(var0 + ":" + var1);
            }
         }

         if (var3 == null) {
            var3 = var2.classOverrides.get(var0.toLowerCase(Locale.ROOT));
         }

         if (var3 == null) {
            var3 = var2.classOverrides.get(var0);
         }

         if (var3 != null) {
            String var4 = var3.trim().toUpperCase(Locale.ROOT);
            switch (var4) {
               case "AIR":
               case "ВС":
               case "АВИАЦИЯ":
                  return FLPVVehicleClass.Kind.AIR;
               case "HEAVY":
               case "ТБ":
               case "ТЯЖЁЛАЯ":
               case "ТЯЖЕЛАЯ":
                  return FLPVVehicleClass.Kind.HEAVY;
               case "LIGHT":
               case "ЛЁГКАЯ":
               case "ЛЕГКАЯ":
                  return FLPVVehicleClass.Kind.LIGHT;
            }
         }
      }

      if (IvfRules.isIvfRegistry(var0)) {
         IvfFleetList.Model var10 = IvfFleetList.get(var1);
         if (var10 != null) {
            MASS.put(key(var0, var1), var10.massKg());
            if ("air".equals(var10.priceClass())) {
               return FLPVVehicleClass.Kind.AIR;
            } else {
               return var10.heavy() ? FLPVVehicleClass.Kind.HEAVY : FLPVVehicleClass.Kind.LIGHT;
            }
         } else {
            IvfFleet.Model var12 = IvfFleet.model(var1);
            String var13 = var12 != null && var12.vehicleClass() != null ? var12.vehicleClass().trim().toUpperCase(Locale.ROOT) : "";

            return switch (var13) {
               case "TANK", "IFV", "HEAVY" -> FLPVVehicleClass.Kind.HEAVY;
               case "AIR", "HELI", "HELICOPTER", "PLANE", "AIRCRAFT" -> FLPVVehicleClass.Kind.AIR;
               default -> FLPVVehicleClass.Kind.LIGHT;
            };
         }
      } else {
         try {
            if (!FLPVHangarIv.available()) {
               return FLPVVehicleClass.Kind.LIGHT;
            } else {
               ItemVehicle var9 = FLPVHangarIv.item(var0, var1);
               if (var9 != null && var9.definition != null && ((JSONVehicle)var9.definition).motorized != null) {
                  VehicleMotorized var11 = ((JSONVehicle)var9.definition).motorized;
                  MASS.put(key(var0, var1), var11.emptyMass);
                  if (!var11.isAircraft && !var11.isBlimp) {
                     return var11.emptyMass >= Math.max(1, var2.heavyMassKg) ? FLPVVehicleClass.Kind.HEAVY : FLPVVehicleClass.Kind.LIGHT;
                  } else {
                     return FLPVVehicleClass.Kind.AIR;
                  }
               } else {
                  return FLPVVehicleClass.Kind.LIGHT;
               }
            }
         } catch (Throwable var8) {
            return FLPVVehicleClass.Kind.LIGHT;
         }
      }
   }

   public static int mass(String var0, String var1) {
      of(var0, var1);
      Integer var2 = MASS.get(key(var0, var1));
      if (var2 != null) {
         return var2;
      } else {
         IvfFleetList.Model var3 = IvfRules.isIvfRegistry(var0) ? IvfFleetList.get(var1) : null;
         return var3 == null ? 0 : var3.massKg();
      }
   }

   public static FLPVRanks.Subdivision required(FLPVVehicleClass.Kind var0) {
      return switch (var0) {
         case AIR -> FLPVRanks.Subdivision.VS;
         case HEAVY -> FLPVRanks.Subdivision.TB;
         default -> FLPVRanks.Subdivision.NONE;
      };
   }

   public static String unitTag(String var0, String var1) {
      FLPVRanks.Subdivision var2 = required(of(var0, var1));
      return var2 == FLPVRanks.Subdivision.NONE ? "" : var2.getTag();
   }

   public static boolean unitFree(ServerPlayer var0) {
      if (!testIgnoreOp && var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         return var1 != null && var1.unitFree || FLPVOrgs.unitFree(var0.getUUID());
      }
   }

   public static boolean unitOk(ServerPlayer var0, String var1, String var2) {
      FLPVRanks.Subdivision var3 = required(of(var1, var2));
      if (var3 == FLPVRanks.Subdivision.NONE) {
         return true;
      } else {
         return !unitFree(var0) && !FLPVWipeLaunch.open() ? FLPVUnits.getUnit(var0.getUUID()) == var3 : true;
      }
   }

   public static String check(ServerPlayer var0, String var1, String var2) {
      if (unitOk(var0, var1, var2)) {
         return null;
      } else {
         FLPVRanks.Subdivision var3 = required(of(var1, var2));
         return "Эта техника только для подразделения "
            + var3.getTag()
            + " ("
            + var3.getFullName().toLowerCase(Locale.ROOT)
            + "). Снять ограничение можно в приложении «Маркет».";
      }
   }

   public static enum Kind {
      LIGHT("ЛЁГКАЯ"),
      HEAVY("ТЯЖЁЛАЯ"),
      AIR("АВИАЦИЯ");

      private final String label;

      private Kind(String var3) {
         this.label = var3;
      }

      public String label() {
         return this.label;
      }
   }
}
