package ivf.aircraft.mi8;

public final class Mi8DamageModel {
   private final double[] damage = new double[Mi8DamageModel.System.values().length];

   public static Mi8DamageModel.System component(String id) {
      int cut = id.indexOf(47);
      String region = cut < 0 ? id : id.substring(0, cut);
      if (region.equals("engine-left")) {
         return Mi8DamageModel.System.ENGINE_LEFT;
      } else if (region.equals("engine-right")) {
         return Mi8DamageModel.System.ENGINE_RIGHT;
      } else if (region.equals("rotor") || region.equals("mast")) {
         return Mi8DamageModel.System.ROTOR;
      } else if (region.equals("tail_rotor")) {
         return Mi8DamageModel.System.TAIL_ROTOR;
      } else if (region.equals("tail_boom") || region.equals("fin")) {
         return Mi8DamageModel.System.TAIL;
      } else if (region.equals("gear-nose")) {
         return Mi8DamageModel.System.GEAR_NOSE;
      } else if (region.equals("gear-left") || region.equals("wheel-left")) {
         return Mi8DamageModel.System.GEAR_LEFT;
      } else {
         return !region.equals("gear-right") && !region.equals("wheel-right") ? Mi8DamageModel.System.FUSELAGE : Mi8DamageModel.System.GEAR_RIGHT;
      }
   }

   public double damage(Mi8DamageModel.System system) {
      return this.damage[system.ordinal()];
   }

   public boolean failed(Mi8DamageModel.System system) {
      return this.damage(system) >= system.reserve;
   }

   public double strength(Mi8DamageModel.System system) {
      return Math.max(0.0, 1.0 - this.damage(system) / system.reserve);
   }

   public void hit(Mi8DamageModel.System system, double points, double calibre, boolean blast) {
      if (points > 0.0 && Double.isFinite(points)) {
         this.set(system, this.damage(system) + scaled(system, points, calibre, blast));
      }
   }

   public static double scaled(Mi8DamageModel.System system, double points, double calibre, boolean blast) {
      if (points > 0.0 && Double.isFinite(points)) {
         boolean light = !blast && (Double.isFinite(calibre) ? calibre < 12.0 : points < 15.0);
         double share = light
            ? (
               system != Mi8DamageModel.System.ENGINE_LEFT && system != Mi8DamageModel.System.ENGINE_RIGHT
                  ? (system == Mi8DamageModel.System.TAIL ? 0.2 : 0.5)
                  : 0.35
            )
            : 1.0;
         return points * share;
      } else {
         return 0.0;
      }
   }

   public void set(Mi8DamageModel.System system, double points) {
      this.damage[system.ordinal()] = Double.isFinite(points) ? Math.max(0.0, Math.min(system.reserve, points)) : 0.0;
   }

   public int flags() {
      int flags = 0;

      for (Mi8DamageModel.System s : Mi8DamageModel.System.values()) {
         if (this.failed(s)) {
            flags |= s.bit();
         }
      }

      return flags;
   }

   public static enum System {
      ENGINE_LEFT(75.0),
      ENGINE_RIGHT(75.0),
      TAIL(160.0),
      ROTOR(130.0),
      TAIL_ROTOR(55.0),
      GEAR_NOSE(50.0),
      GEAR_LEFT(80.0),
      GEAR_RIGHT(80.0),
      FUSELAGE(420.0);

      public final double reserve;

      private System(double reserve) {
         this.reserve = reserve;
      }

      public int bit() {
         return 1 << this.ordinal();
      }
   }
}
