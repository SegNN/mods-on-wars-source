package ivf.forge.vehicle;

public final class TickProfile {
   public static final String[] PHASES = new String[]{
      "availability", "terrain", "physics", "bind+scene", "publish", "air:load-ahead", "air:tracked", "air:terrain", "prepare-bounds", "mark-clear-air"
   };
   public static final int AVAILABILITY = 0;
   public static final int TERRAIN = 1;
   public static final int PHYSICS = 2;
   public static final int BIND = 3;
   public static final int PUBLISH = 4;
   public static final int LOAD_AHEAD = 5;
   public static final int TRACKED = 6;
   public static final int AIR_TERRAIN = 7;
   public static final int PREPARE = 8;
   public static final int MARK_CLEAR = 9;
   public static final boolean ENABLED = Boolean.getBoolean("ivf.tickProfile");
   private static final double[] SUM = new double[PHASES.length];
   private static long ticks;

   private TickProfile() {
   }

   static long start() {
      return ENABLED ? System.nanoTime() : 0L;
   }

   static synchronized void add(int phase, long started) {
      if (ENABLED) {
         SUM[phase] = SUM[phase] + (System.nanoTime() - started) / 1000000.0;
      }
   }

   static synchronized void tick() {
      if (ENABLED) {
         ticks++;
      }
   }

   public static synchronized double[] takeMeans() {
      double[] mean = new double[PHASES.length];

      for (int i = 0; i < mean.length; i++) {
         mean[i] = ticks == 0L ? 0.0 : SUM[i] / ticks;
         SUM[i] = 0.0;
      }

      ticks = 0L;
      return mean;
   }
}
