package ivf.aircraft;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.weapons.HeatSource;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class Su25Heat {
   public static final double NOZZLE = 0.42;
   public static final double PLUME = 0.08;
   public static final double SKIN = 0.03;
   public static final double SKIN_MACH = 0.7;
   public static final double ENGINE_FIRE = 0.8;
   public static final double AIRFRAME_FIRE = 1.5;
   private static final Vec3 BACK = new Vec3(0.0, 0.0, -1.0);
   private static final Vec3 AHEAD = new Vec3(0.0, 0.0, 1.0);
   private static final Vec3 PLUME_OFFSET = new Vec3(0.0, 0.0, -3.0);
   private static final Vec3 CENTRE = new Vec3(0.0, 1.2, -0.8);

   private Su25Heat() {
   }

   public static List<HeatSource> sources(double[] spool, boolean[] burning, double mach, boolean onFire) {
      ArrayList<HeatSource> out = new ArrayList<>(8);
      List<Su25Geometry.Engine> engines = List.of(Su25Geometry.ENGINE_LEFT, Su25Geometry.ENGINE_RIGHT);

      for (int i = 0; i < 2; i++) {
         double s = Math.max(0.0, Math.min(1.0, spool[i]));
         Vec3 nozzle = engines.get(i).nozzle();
         out.add(new HeatSource(nozzle, BACK, 0.42 * s * s * s, 4.0, 0.03));
         out.add(new HeatSource(nozzle.add(PLUME_OFFSET), BACK, 0.08 * s * s * s * s, 1.0, 0.5));
         if (burning[i]) {
            out.add(HeatSource.glow(nozzle.add(new Vec3(0.0, 0.3, 1.5)), 0.8));
         }
      }

      double m = mach / 0.7;
      double skin = 0.03 * m * m;
      out.add(HeatSource.glow(CENTRE, skin));
      out.add(new HeatSource(CENTRE.add(new Vec3(0.0, 0.0, 3.0)), AHEAD, skin, 2.0, 0.3));
      if (onFire) {
         out.add(HeatSource.glow(CENTRE, 1.5));
      }

      return out;
   }
}
