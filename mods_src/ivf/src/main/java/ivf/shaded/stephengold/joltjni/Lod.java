package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstLod;

public class Lod extends JoltPhysicsObject implements ConstLod {
   public Lod() {
      long lodVa = createDefault();
      this.setVirtualAddress(lodVa, () -> free(lodVa));
   }

   public Lod(ConstLod original) {
      long originalVa = original.targetVa();
      long lodVa = createCopy(originalVa);
      this.setVirtualAddress(lodVa, () -> free(lodVa));
   }

   Lod(JoltPhysicsObject container, long lodVa) {
      super(container, lodVa);
   }

   public void setDistance(float distance) {
      long lodVa = this.va();
      setDistance(lodVa, distance);
   }

   @Override
   public float getDistance() {
      long lodVa = this.va();
      return getDistance(lodVa);
   }

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getDistance(long var0);

   private static native void setDistance(long var0, float var2);
}
