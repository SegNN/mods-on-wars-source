package ivf.forge.client.launcher;

import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.RocketEntity;
import ivf.physics.math.Vec3;

final class LauncherIrons {
   private static final double BACK = 3.0;
   static int range = 100;

   private LauncherIrons() {
   }

   private static Vec3 at(double line, double rear) {
      return new Vec3(0.0, line / 16.0, -(rear + 3.0) / 16.0);
   }

   static Vec3 eye(LauncherSpec spec) {
      return switch (spec) {
         case RPG18 -> at(7.7, 10.6);
         case RPG26 -> at(7.3, -1.8);
         case RPG27 -> at(7.6, -1.8);
         case RPO_A -> at(8.6, -0.9);
         case M72 -> at(8.2, 8.1);
         case AT4 -> at(7.9, -4.1);
         default -> null;
      };
   }

   static boolean drum(LauncherSpec spec) {
      return spec == LauncherSpec.AT4;
   }

   static double lowered(LauncherSpec spec) {
      double drop = RocketEntity.dropAt(spec, drum(spec) ? range : 100.0);
      return Double.isNaN(drop) ? 0.0 : drop;
   }

   static void wheel(LauncherSpec spec, int step) {
      range = Math.max(100, Math.min(spec.sightRange(), range + step * 50));
   }
}
