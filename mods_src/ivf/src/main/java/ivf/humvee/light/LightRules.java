package ivf.humvee.light;

public final class LightRules {
   public static final int ENGINE_OFF_TICKS = 1;
   public static final int NO_DRIVER_TICKS = 2400;

   private LightRules() {
   }

   public static LightMode tick(LightMode mode, int ticksEngineOff, int ticksWithoutDriver, boolean display) {
      if (mode == LightMode.OFF) {
         return mode;
      } else {
         return !display && ticksEngineOff < 1 && ticksWithoutDriver < 2400 ? mode : LightMode.OFF;
      }
   }

   public static boolean accepts(int seat, boolean engineRunning, boolean display, LightMode requested) {
      return seat == 0 && !display ? requested == LightMode.OFF || engineRunning : false;
   }
}
