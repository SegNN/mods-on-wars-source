package ivf.aircraft.ah1z;

public final class Ah1zDamageModel {
   private final double[] damage = new double[Ah1zDamageModel.System.values().length];

   public static Ah1zDamageModel.System component(String id) {
      if (id.startsWith("nacelle-left")) {
         return Ah1zDamageModel.System.ENGINE_LEFT;
      } else if (id.startsWith("nacelle-right")) {
         return Ah1zDamageModel.System.ENGINE_RIGHT;
      } else if (id.equals("rotor") || id.equals("mast")) {
         return Ah1zDamageModel.System.ROTOR;
      } else if (id.equals("tail_rotor")) {
         return Ah1zDamageModel.System.TAIL_ROTOR;
      } else if (id.equals("tail_boom") || id.equals("fin") || id.equals("stabilizer")) {
         return Ah1zDamageModel.System.TAIL;
      } else if (id.equals("wing_left")) {
         return Ah1zDamageModel.System.WING_LEFT;
      } else if (id.equals("wing_right")) {
         return Ah1zDamageModel.System.WING_RIGHT;
      } else if (id.equals("turret")) {
         return Ah1zDamageModel.System.GUN;
      } else if (id.equals("sensor")) {
         return Ah1zDamageModel.System.SENSOR;
      } else if (id.equals("skid-left")) {
         return Ah1zDamageModel.System.SKID_LEFT;
      } else if (id.equals("skid-right")) {
         return Ah1zDamageModel.System.SKID_RIGHT;
      } else {
         return id.equals("tail_skid") ? Ah1zDamageModel.System.TAIL_SKID : Ah1zDamageModel.System.FUSELAGE;
      }
   }

   public double damage(Ah1zDamageModel.System system) {
      return this.damage[system.ordinal()];
   }

   public boolean failed(Ah1zDamageModel.System system) {
      return this.damage(system) >= system.reserve;
   }

   public double strength(Ah1zDamageModel.System system) {
      return Math.max(0.0, 1.0 - this.damage(system) / system.reserve);
   }

   public void hit(Ah1zDamageModel.System system, double points, double calibre, boolean blast) {
      if (points > 0.0 && Double.isFinite(points)) {
         this.set(system, this.damage(system) + scaled(system, points, calibre, blast));
      }
   }

   public static double scaled(Ah1zDamageModel.System system, double points, double calibre, boolean blast) {
      if (points > 0.0 && Double.isFinite(points)) {
         boolean light = !blast && (Double.isFinite(calibre) ? calibre < 12.0 : points < 15.0);
         double share = light
            ? (
               system != Ah1zDamageModel.System.ENGINE_LEFT && system != Ah1zDamageModel.System.ENGINE_RIGHT
                  ? (
                     system != Ah1zDamageModel.System.TAIL && system != Ah1zDamageModel.System.WING_LEFT && system != Ah1zDamageModel.System.WING_RIGHT
                        ? 0.5
                        : 0.2
                  )
                  : 0.35
            )
            : 1.0;
         return points * share;
      } else {
         return 0.0;
      }
   }

   public void set(Ah1zDamageModel.System system, double points) {
      this.damage[system.ordinal()] = Double.isFinite(points) ? Math.max(0.0, Math.min(system.reserve, points)) : 0.0;
   }

   public int flags() {
      int flags = 0;

      for (Ah1zDamageModel.System s : Ah1zDamageModel.System.values()) {
         if (this.failed(s)) {
            flags |= s.bit();
         }
      }

      return flags;
   }

   public static enum System {
      ENGINE_LEFT(65.0),
      ENGINE_RIGHT(65.0),
      TAIL(130.0),
      ROTOR(100.0),
      TAIL_ROTOR(45.0),
      WING_LEFT(85.0),
      WING_RIGHT(85.0),
      SENSOR(35.0),
      GUN(50.0),
      SKID_LEFT(70.0),
      SKID_RIGHT(70.0),
      TAIL_SKID(35.0),
      FUSELAGE(300.0);

      public final double reserve;

      private System(double reserve) {
         this.reserve = reserve;
      }

      public int bit() {
         return 1 << this.ordinal();
      }
   }
}
