package ivf.shaded.stephengold.joltjni.streamutils;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public final class ShapeToIdMap extends JoltPhysicsObject {
   public ShapeToIdMap() {
      long mapVa = createDefault();
      this.setVirtualAddress(mapVa, () -> free(mapVa));
   }

   private static native long createDefault();

   private static native void free(long var0);
}
