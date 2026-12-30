package ivf.humvee;

public final class RiverIce {
   public static final double BREAKING_KG = 500.0;
   public static final double LEAD = 0.1;
   public static final int PATCH = 64;
   public static final int SHARDS = 8;
   public static final int LAYERS = 4;
   public static final double REACH = 16.0;
   public static final int REFUSED_TICKS = 1200;

   private RiverIce() {
   }

   public static boolean breaks(double massKg) {
      return massKg >= 500.0;
   }
}
