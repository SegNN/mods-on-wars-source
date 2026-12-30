package ivf.shaded.stephengold.joltjni.streamutils;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public final class IdToMaterialMap extends JoltPhysicsObject {
   public IdToMaterialMap() {
      long mapVa = createDefault();
      this.setVirtualAddress(mapVa, () -> free(mapVa));
   }

   private static native long createDefault();

   private static native void free(long var0);
}
