package com.flpv.vehicledmg.model;

import java.util.Locale;
import java.util.regex.Pattern;

public final class VehicleClassifier {
   private static final Pattern TANK_NAME = Pattern.compile(
      "(^|[^a-z])(t-?(54|55|62|64|72|80|90|14)|abrams|m1a\\d|leopard|leclerc|leo2|challenger|merkava|m60|type\\d+|tank|mbt)"
   );
   private static final Pattern APC_NAME = Pattern.compile(
      "(btr|brdm|bmp|bmd|bredly|bradley|cv90|cv9035|maxxpro|maxpro|mrap|stryker|tigr|tiger|scorpion|varta|sprut|kamaz_?armor|piranha|boxer|lav|ifv|apc|2s\\d+|nona|nonas)"
   );
   private static final Pattern TRUCK_NAME = Pattern.compile("(ural|kamaz|zil|gaz_?66|truck|lorry|van|bus|tractor)");
   private static final Pattern CAR_NAME = Pattern.compile("(sedan|coupe|hatch|golf|vaz|lada|uaz|car|taxi|police|ambulance)");

   private VehicleClassifier() {
   }

   public static VehicleClass classify(VehicleClassifier.Input var0) {
      String var1 = (var0.packId + ":" + var0.systemName).toLowerCase(Locale.ROOT);
      if (var0.aircraft) {
         return VehicleClass.AIR;
      } else if (!TANK_NAME.matcher(var1).find() && (!var0.tracked || !(var0.massKg >= 32000.0) && !(var0.maxPackArmor >= 300.0))) {
         if (var0.tracked || APC_NAME.matcher(var1).find()) {
            return VehicleClass.APC;
         } else if (var0.massKg >= 8000.0 && var0.maxPackArmor >= 40.0 && var0.turrets > 0) {
            return VehicleClass.APC;
         } else if (TRUCK_NAME.matcher(var1).find() || var0.massKg >= 5000.0) {
            return VehicleClass.TRUCK;
         } else if (CAR_NAME.matcher(var1).find() || var0.massKg < 1900.0) {
            return VehicleClass.CAR;
         } else {
            return var0.maxPackArmor <= 0.0 && var0.turrets == 0 && var0.wheels <= 4 ? VehicleClass.CAR : VehicleClass.SUV;
         }
      } else {
         return VehicleClass.TANK;
      }
   }

   public static final class Input {
      public final String packId;
      public final String systemName;
      public final double massKg;
      public final double maxPackArmor;
      public final boolean aircraft;
      public final boolean tracked;
      public final int wheels;
      public final int turrets;
      public final double health;

      public Input(String var1, String var2, double var3, double var5, boolean var7, boolean var8, int var9, int var10, double var11) {
         this.packId = var1 == null ? "" : var1;
         this.systemName = var2 == null ? "" : var2;
         this.massKg = var3;
         this.maxPackArmor = var5;
         this.aircraft = var7;
         this.tracked = var8;
         this.wheels = var9;
         this.turrets = var10;
         this.health = var11;
      }
   }
}
