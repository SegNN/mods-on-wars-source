package ivf.shaded.stephengold.joltjni;

public final class Stats extends JoltPhysicsObject {
   Stats(long statsVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(statsVa) : null;
      this.setVirtualAddress(statsVa, freeingAction);
   }

   public int getNumTriangles() {
      long statsVa = this.va();
      return getNumTriangles(statsVa);
   }

   public int getSizeBytes() {
      long statsVa = this.va();
      return getSizeBytes(statsVa);
   }

   private static native void free(long var0);

   private static native int getNumTriangles(long var0);

   private static native int getSizeBytes(long var0);
}
