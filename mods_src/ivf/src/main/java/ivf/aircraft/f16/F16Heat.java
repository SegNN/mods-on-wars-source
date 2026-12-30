package ivf.aircraft.f16;

import ivf.aircraft.weapons.HeatSource;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class F16Heat {
   public static final double NOZZLE = 0.8;
   public static final double PLUME = 0.2;
   public static final double AFTERBURNER_NOZZLE = 1.5;
   public static final double AFTERBURNER_PLUME_NEAR = 4.5;
   public static final double AFTERBURNER_PLUME_FAR = 3.0;
   public static final double SKIN = 0.03;
   public static final double SKIN_MACH = 0.7;
   public static final double GUN = 0.03;
   public static final double GUN_COOLING = 30.0;
   public static final double ROUNDS_TO_HEAT = 200.0;
   public static final double ENGINE_FIRE = 0.8;
   public static final double AIRFRAME_FIRE = 1.5;
   private static final Vec3 BACK = new Vec3(0.0, 0.0, -1.0);
   private static final Vec3 AHEAD = new Vec3(0.0, 0.0, 1.0);
   private static final Vec3 CENTRE = new Vec3(0.0, 2.4, 0.0);
   private static final Vec3 NOZZLE_EXIT = F16Points.NOZZLE_EXIT;
   private static final Vec3 PLUME_NEAR = NOZZLE_EXIT.add(new Vec3(0.0, 0.0, -4.0));
   private static final Vec3 PLUME_FAR = NOZZLE_EXIT.add(new Vec3(0.0, 0.0, -10.0));
   private static final Vec3 DRY_PLUME = NOZZLE_EXIT.add(new Vec3(0.0, 0.0, -3.0));
   private static final double SKIN_REFERENCE = Math.pow(1.08722, 4.0) - 1.0;

   private F16Heat() {
   }

   public static List<HeatSource> sources(double spool, double afterburner, boolean burning, double mach, double gunHeat, boolean onFire) {
      ArrayList<HeatSource> out = new ArrayList<>(10);
      double s = Math.max(0.0, Math.min(1.0, spool));
      double s4 = s * s * s * s;
      double ab = Math.max(0.0, Math.min(1.0, afterburner));
      out.add(new HeatSource(NOZZLE_EXIT, BACK, 0.8 * s4 + 1.5 * ab, 4.0, 0.03));
      out.add(new HeatSource(DRY_PLUME, BACK, 0.2 * s4, 1.0, 0.15));
      if (ab > 0.0) {
         out.add(new HeatSource(PLUME_NEAR, BACK, 4.5 * ab, 1.6, 0.05));
         out.add(new HeatSource(PLUME_FAR, BACK, 3.0 * ab, 1.6, 0.05));
      }

      if (burning) {
         out.add(HeatSource.glow(NOZZLE_EXIT.add(new Vec3(0.0, 0.3, 1.5)), 0.8));
      }

      double skin = 0.03 * (Math.pow(1.0 + 0.178 * mach * mach, 4.0) - 1.0) / SKIN_REFERENCE;
      out.add(HeatSource.glow(CENTRE, skin));
      out.add(new HeatSource(CENTRE.add(new Vec3(0.0, 0.0, 3.0)), AHEAD, skin, 2.0, 0.3));
      if (gunHeat > 0.0) {
         out.add(HeatSource.glow(F16Points.GUN_MUZZLE, 0.03 * Math.min(1.0, gunHeat)));
      }

      if (onFire) {
         out.add(HeatSource.glow(CENTRE, 1.5));
      }

      return out;
   }

   public static double gunHeat(double heat, double rounds, double dt) {
      return Math.min(1.0, heat * Math.exp(-dt / 30.0) + rounds / 200.0);
   }
}
