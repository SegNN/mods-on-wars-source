package ivf.physics.tracks;

import ivf.physics.math.Vec3;

public final class TosPackage {
   public static final int ROCKETS = 24;
   public static final int PER_ROW = 8;
   private static final double[] X = new double[]{-1.075, -0.76, -0.447, -0.135, 0.184, 0.49, 0.809, 1.115};
   private static final double[] Y = new double[]{1.652, 1.297, 0.947};
   public static final double NOSE_Z = 2.169;
   public static final double MUZZLE_Z = 2.219;
   private static final String[] ROWS = new String[]{"r", "l", "km"};
   private static final Vec3[] MUZZLES = new Vec3[25];

   private TosPackage() {
   }

   public static Vec3 muzzle(int n) {
      return MUZZLES[Math.max(0, Math.min(24, n))];
   }

   public static String mesh(int n) {
      int i = Math.max(1, Math.min(24, n)) - 1;
      return ROWS[i / 8] + (i % 8 + 1);
   }

   public static int tube(String mesh) {
      for (int row = 0; row < ROWS.length; row++) {
         String prefix = ROWS[row];
         if (mesh.length() == prefix.length() + 1 && mesh.startsWith(prefix)) {
            int c = mesh.charAt(prefix.length()) - '0';
            if (c >= 1 && c <= 8) {
               return row * 8 + c;
            }
         }
      }

      return 0;
   }

   static {
      for (int n = 1; n <= 24; n++) {
         MUZZLES[n] = new Vec3(X[(n - 1) % 8], Y[(n - 1) / 8], 2.219);
      }

      MUZZLES[0] = new Vec3(0.0, Y[1], 2.219);
   }
}
