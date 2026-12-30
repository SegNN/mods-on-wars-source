package ivf.humvee;

import ivf.physics.math.Vec3;

public final class GradPackage {
   public static final int TUBES = 40;
   private static final double PITCH_X = 0.19125;
   private static final double PITCH_Y = 0.190625;
   private static final double LOW = 0.88625;
   public static final double MUZZLE_Z = 2.125;
   public static final double BREECH_Z = -1.675;
   public static final Vec3 PIVOT = new Vec3(0.0, 0.3125, -1.53125);
   public static final Vec3 MUZZLE = new Vec3(0.0, 1.1721875, 2.125);
   public static final double CAB_SECTOR = 34.0;
   public static final double CAB_MIN_ELEVATION = 11.0;
   public static final Vec3 SIGHT = new Vec3(0.0, 1.78, 4.45);
   public static final double FIRING_SPEED = 1.2;
   public static final double INDIRECT_FROM = 200.0;
   public static final double INDIRECT_PITCH = 30.0;
   public static final double SIGMA_DEGREES = 0.35;
   public static final double SIGMA_SPEED = 0.006;

   private GradPackage() {
   }

   public static Vec3 muzzle(int tube) {
      int i = Math.max(1, Math.min(40, tube)) - 1;
      int row = i / 10;
      int place = i % 10;
      double x = (place / 2 + 0.5) * 0.19125;
      return new Vec3(place % 2 == 1 ? x : -x, 0.88625 + row * 0.190625, 2.125);
   }

   public static int tube(String mesh) {
      if (mesh.length() >= 2 && mesh.length() <= 3 && mesh.charAt(0) == 'r') {
         int n = 0;

         for (int i = 1; i < mesh.length(); i++) {
            char c = mesh.charAt(i);
            if (c < '0' || c > '9') {
               return 0;
            }

            n = n * 10 + c - 48;
         }

         return n >= 1 && n <= 40 ? n : 0;
      } else {
         return 0;
      }
   }

   public static boolean overCab(double yaw) {
      return Math.abs(HumveeTurretAim.wrap(yaw)) <= 34.0;
   }

   public static double leastElevation(double yaw) {
      return overCab(yaw) ? 11.0 : 0.0;
   }

   public static double indirectRange(double pitch, double from) {
      double far = RocketFlight.GRAD.maxRange() * 0.985;
      from = Math.max(200.0, Math.min(far * 0.8, from));
      return from + (far - from) * Math.max(0.0, Math.min(1.0, pitch / 30.0));
   }
}
