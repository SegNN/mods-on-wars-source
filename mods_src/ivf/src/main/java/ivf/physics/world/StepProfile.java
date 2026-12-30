package ivf.physics.world;

public record StepProfile(
   long step,
   int microsteps,
   long elapsedNanos,
   long forcesNanos,
   long refinementNanos,
   long solverNanos,
   long guardsNanos,
   long snapshotNanos,
   MotionLimit limitingMotion,
   long cacheMaintenanceNanos,
   NativeStepCounters nativeCounters,
   long sliceHookNanos
) {
   public StepProfile(
      long step, int microsteps, long elapsedNanos, long forcesNanos, long refinementNanos, long solverNanos, long guardsNanos, long snapshotNanos
   ) {
      this(step, microsteps, elapsedNanos, forcesNanos, refinementNanos, solverNanos, guardsNanos, snapshotNanos, null, 0L, null, 0L);
   }

   public long otherNanos() {
      return this.elapsedNanos
         - this.forcesNanos
         - this.refinementNanos
         - this.solverNanos
         - this.guardsNanos
         - this.snapshotNanos
         - this.cacheMaintenanceNanos;
   }
}
