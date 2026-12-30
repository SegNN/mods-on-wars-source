package com.fullfud.fullfud.core;

public final class MtsVehicleDamageModel {
   public static final double STRIKE_RPG_DAMAGE = 115.0;

   private MtsVehicleDamageModel() {
   }

   public static double directDamage(byte type, double maxHp) {
      return switch (type) {
         case 1, 5 -> 115.0;
         case 2 -> Math.max(180.0, maxHp * 0.9);
         case 3 -> Math.max(400.0, maxHp * 1.5);
         case 4 -> Math.max(198.0, maxHp * 0.99);
         default -> 0.0;
      };
   }

   public static double radius(byte type) {
      return switch (type) {
         case 2 -> 20.0;
         case 3 -> 32.0;
         case 4 -> 22.0;
         default -> 5.0;
      };
   }

   public static double blastDamage(byte type, double maxHp, double distance) {
      double radius = radius(type);
      if (distance >= radius) {
         return 0.0;
      } else {
         double centerDamage = switch (type) {
            case 0 -> 25.0;
            case 1, 5 -> 30.0;
            case 2, 3, 4 -> directDamage(type, maxHp);
            default -> 0.0;
         };
         double falloff = 1.0 - Math.max(0.0, distance) / radius;
         return centerDamage * falloff * falloff;
      }
   }
}
