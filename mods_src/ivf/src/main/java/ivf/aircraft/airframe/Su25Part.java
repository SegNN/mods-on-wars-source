package ivf.aircraft.airframe;

public enum Su25Part {
   FUSELAGE(null),
   TAIL(FUSELAGE),
   WING_LEFT(FUSELAGE),
   WING_RIGHT(FUSELAGE),
   STAB_LEFT(TAIL),
   STAB_RIGHT(TAIL),
   FIN(TAIL);

   private final Su25Part carrier;
   private static final double WING_DEPTH = 0.6;

   private Su25Part(Su25Part carrier) {
      this.carrier = carrier;
   }

   public Su25Part carrier() {
      return this.carrier;
   }

   public boolean left() {
      return this == WING_LEFT || this == STAB_LEFT;
   }

   public static Su25Part at(double x, double y, double z) {
      double ax = Math.abs(x);
      if (ax >= 1.57 && y >= 0.85 && z >= -4.2) {
         return x > 0.0 ? WING_LEFT : WING_RIGHT;
      } else if (z <= -6.3 && y >= 1.9 && y <= 2.4 && ax >= 0.33) {
         return x > 0.0 ? STAB_LEFT : STAB_RIGHT;
      } else if (ax <= 0.15 && y >= 2.36 && z <= -4.75) {
         return FIN;
      } else {
         return z < -4.9 && ax < 0.7 ? TAIL : FUSELAGE;
      }
   }

   public static Su25Part ofTriangle(double x, double y, double z, double height) {
      Su25Part part = at(x, y, z);
      return (part == WING_LEFT || part == WING_RIGHT) && height > 0.6 ? FUSELAGE : part;
   }

   public static Su25Part forObject(String object) {
      return switch (object) {
         case "w1", "w4" -> WING_LEFT;
         case "w2", "w3" -> WING_RIGHT;
         case "w5" -> STAB_LEFT;
         case "w6" -> STAB_RIGHT;
         case "w7" -> FIN;
         case "kabina", "rul", "pricel", "#serega" -> FUSELAGE;
         default -> null;
      };
   }
}
