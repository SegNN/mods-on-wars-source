package ivf.humvee;

public final class StickResponse {
   private StickResponse() {
   }

   public static float approach(float value, float target, float rate, double dt) {
      float step = (float)(rate * dt);
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }

   public static float smooth(float value, float target, double tau, double dt) {
      return !(tau > 0.0) ? target : value + (target - value) * (float)(-Math.expm1(-dt / tau));
   }
}
