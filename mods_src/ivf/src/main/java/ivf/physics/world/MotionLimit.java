package ivf.physics.world;

public record MotionLimit(String bodyId, MotionLimit.Cause cause, double requestedSeconds, double speed, double angularSpeed) {
   public static MotionLimit fixed(double seconds) {
      return new MotionLimit("", MotionLimit.Cause.FIXED_STEP, seconds, 0.0, 0.0);
   }

   public static enum Cause {
      FIXED_STEP,
      SURFACE_SWEEP,
      ANGULAR_ADVANCE,
      LINEAR_SPEED_GUARD,
      ANGULAR_SPEED_GUARD;
   }
}
