package ivf.forge.launcher;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class LauncherWind {
   public static final double MAX = 6.0;
   public static final int BURN_TICKS = 8;
   public static final double PUSH = 0.005;
   public static boolean calm;

   private LauncherWind() {
   }

   public static Vec3 at(long gameTime) {
      if (calm) {
         return Vec3.ZERO;
      } else {
         double t = gameTime / 2400.0;
         double speed = 6.0 * smooth(t, 17);
         double dir = (Math.PI * 4) * smooth(t * 0.37, 91);
         return new Vec3(Math.cos(dir) * speed, 0.0, Math.sin(dir) * speed);
      }
   }

   public static Vec3 across(Vec3 wind, Vec3 dir) {
      return wind.subtract(dir.scale(wind.dot(dir)));
   }

   public static Vec3 push(long gameTime, Vec3 velocity, int tick) {
      if (tick <= 8 && !(velocity.lengthSqr() < 1.0E-8)) {
         Vec3 a = across(at(gameTime), velocity.normalize());
         return new Vec3(-a.x * 0.005, 0.0, -a.z * 0.005);
      } else {
         return Vec3.ZERO;
      }
   }

   public static double driftAt(LauncherSpec spec, double range, double crossMs) {
      double speed = spec.speed / 20.0;
      double side = 0.0;
      double vs = 0.0;
      double x = 0.0;

      for (int t = 1; t <= spec.lifeTicks; t++) {
         if (t <= 8) {
            vs += 0.005 * crossMs;
         }

         double nx = x + speed;
         if (nx >= range) {
            return side + vs * (range - x) / speed;
         }

         x = nx;
         side += vs;
      }

      return Double.NaN;
   }

   private static double smooth(double t, int salt) {
      long i = (long)Math.floor(t);
      double f = t - i;
      f = f * f * (3.0 - 2.0 * f);
      return Mth.lerp(f, hash(i, salt), hash(i + 1L, salt));
   }

   private static double hash(long i, int salt) {
      long h = i * -7046029254386353131L + salt * -4417276706812531889L;
      h ^= h >>> 31;
      h *= -4658895280553007687L;
      h ^= h >>> 29;
      return (h >>> 11) * 1.110223E-16F;
   }
}
