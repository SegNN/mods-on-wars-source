package ivf.forge.aircraft.f16.client;

import ivf.aircraft.ah1z.ThermalSignature;
import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.physics.math.Vec3;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class F16Thermal {
   private static final double BRAKE_GAIN = 0.012;
   private static final double BRAKE_COOLING = 120.0;
   private static final double BRAKE_MOST = 0.7;
   private static final Map<F16Entity, double[]> BRAKES = new WeakHashMap<>();

   private F16Thermal() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         BRAKES.clear();
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof F16Entity f) {
               F16Network.State s = f.shown();
               double[] h = BRAKES.computeIfAbsent(f, k -> new double[1]);
               double speed = 0.0;
               if (s != null && !s.poses().isEmpty()) {
                  Vec3 v = s.poses().get(s.poses().size() - 1).velocity();
                  speed = Math.hypot(v.x(), v.z());
               }

               double heat = h[0] * Math.exp(-4.166666666666667E-4) + (s == null ? 0.0 : s.brakes() * speed * 0.05 * 0.012);
               h[0] = Math.min(0.7, heat);
            }
         }
      }
   }

   public static double brakes(F16Entity e) {
      double[] h = BRAKES.get(e);
      return h == null ? 0.0 : h[0];
   }

   public static double heat(double x, double y, double z, double rpm, double afterburner, double mach, double brakes) {
      Vec3 n = F16Points.NOZZLE_EXIT;
      double hot = Math.pow(Math.max(0.0, Math.min(1.0, rpm)), 6.0);
      double ab = Math.max(0.0, Math.min(1.0, afterburner));
      double heat = ThermalSignature.hotspot(x, y, z, n.x(), n.y(), n.z() + 0.3, 0.75 * hot, 0.9)
         + ThermalSignature.hotspot(x, y, z, n.x(), n.y(), n.z() - 2.0, 0.12 * hot + 0.5 * ab, 1.6 + 1.6 * ab);
      double m = mach / 0.9;
      double skin = 0.06 * m * m;
      if (skin > 0.0) {
         heat += ThermalSignature.hotspot(x, y, z, F16Points.INTAKE.x(), F16Points.INTAKE.y(), F16Points.INTAKE.z(), skin, 0.6);
         double ax = Math.abs(x);
         double le = -0.72 + 0.839 * (5.56 - ax);
         if (ax > 1.0 && ax < 5.6 && Math.abs(y - 2.5) < 0.3 && z > le - 0.25 && z < le + 0.05) {
            heat += skin;
         }
      }

      if (brakes > 0.0) {
         for (Vec3 w : new Vec3[]{F16Points.MAIN_WHEEL_LEFT, F16Points.MAIN_WHEEL_RIGHT}) {
            heat += ThermalSignature.hotspot(x, y, z, w.x(), w.y(), w.z(), brakes, 0.45);
         }
      }

      return heat;
   }
}
