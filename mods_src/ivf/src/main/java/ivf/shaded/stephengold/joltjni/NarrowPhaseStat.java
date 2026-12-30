package ivf.shaded.stephengold.joltjni;

public final class NarrowPhaseStat extends JoltPhysicsObject {
   private NarrowPhaseStat() {
   }

   public static native boolean isCollecting();

   public static native void sReportStats();
}
