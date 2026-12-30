package com.flpv.vehicledmg.model;

public enum VehicleClass {
   CAR("легковая"),
   SUV("внедорожник"),
   TRUCK("грузовик"),
   APC("БТР/БМП"),
   TANK("танк"),
   AIR("авиация");

   private final String russian;

   private VehicleClass(String var3) {
      this.russian = var3;
   }

   public String russian() {
      return this.russian;
   }

   public static VehicleClass parse(String var0, VehicleClass var1) {
      if (var0 == null) {
         return var1;
      } else {
         for (VehicleClass var5 : values()) {
            if (var5.name().equalsIgnoreCase(var0.trim())) {
               return var5;
            }
         }

         return var1;
      }
   }
}
