package ivf.aircraft.weapons;

public final class TailpipeHit {
   public static final double REACH = 6.0;
   public static final double CERTAIN = 0.15;

   private TailpipeHit() {
   }

   public static double chance(double distance) {
      return !(distance >= 0.0) ? 0.0 : Math.max(0.0, Math.min(1.0, 1.15 - distance / 6.0));
   }
}
