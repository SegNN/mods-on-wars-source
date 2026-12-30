package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSubShapeIdPair;

public final class SubShapeIdPair extends JoltPhysicsObject implements ConstSubShapeIdPair {
   public SubShapeIdPair(long pairVa) {
      this.setVirtualAddress(pairVa);
   }

   @Override
   public int getBody1Id() {
      long pairVa = this.va();
      return getBody1Id(pairVa);
   }

   @Override
   public int getBody2Id() {
      long pairVa = this.va();
      return getBody2Id(pairVa);
   }

   @Override
   public long getHash() {
      long pairVa = this.va();
      return getHash(pairVa);
   }

   @Override
   public int getSubShapeId1() {
      long pairVa = this.va();
      return getSubShapeId1(pairVa);
   }

   @Override
   public int getSubShapeId2() {
      long pairVa = this.va();
      return getSubShapeId2(pairVa);
   }

   public boolean isEqual(ConstSubShapeIdPair other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   private static native int getBody1Id(long var0);

   private static native int getBody2Id(long var0);

   private static native long getHash(long var0);

   private static native int getSubShapeId1(long var0);

   private static native int getSubShapeId2(long var0);

   private static native boolean isEqual(long var0, long var2);
}
