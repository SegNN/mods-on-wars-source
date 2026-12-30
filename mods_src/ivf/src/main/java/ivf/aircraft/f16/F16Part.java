package ivf.aircraft.f16;

import java.util.Locale;

public enum F16Part {
   FUSELAGE(null),
   TAIL(FUSELAGE),
   WING_LEFT(FUSELAGE),
   WING_RIGHT(FUSELAGE),
   STAB_LEFT(TAIL),
   STAB_RIGHT(TAIL),
   FIN(TAIL);

   public static final double TAIL_CUT = -2.9;
   private final F16Part carrier;

   private F16Part(F16Part carrier) {
      this.carrier = carrier;
   }

   public F16Part carrier() {
      return this.carrier;
   }

   public boolean left() {
      return this == WING_LEFT || this == STAB_LEFT;
   }

   public String key() {
      return "/" + this.name().toLowerCase(Locale.ROOT);
   }

   public static F16Part forObject(String object) {
      return switch (object) {
         case "wing_left", "flaperon_left", "pylon_1", "pylon_2", "pylon_3", "pylon_4" -> WING_LEFT;
         case "wing_right", "flaperon_right", "pylon_6", "pylon_7", "pylon_8", "pylon_9" -> WING_RIGHT;
         case "stab_left" -> STAB_LEFT;
         case "stab_right" -> STAB_RIGHT;
         case "fin", "rudder" -> FIN;
         case "nozzle" -> TAIL;
         case "canopy", "cockpit", "seat", "lights" -> FUSELAGE;
         default -> null;
      };
   }

   public static F16Part ofFuselage(double z) {
      return z < -2.9 ? TAIL : FUSELAGE;
   }
}
