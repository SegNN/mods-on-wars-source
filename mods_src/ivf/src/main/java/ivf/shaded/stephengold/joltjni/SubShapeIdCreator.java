package ivf.shaded.stephengold.joltjni;

public class SubShapeIdCreator extends JoltPhysicsObject {
   public SubShapeIdCreator() {
      long creatorVa = createDefault();
      this.setVirtualAddress(creatorVa, () -> free(creatorVa));
   }

   SubShapeIdCreator(long creatorVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(creatorVa) : null;
      this.setVirtualAddress(creatorVa, freeingAction);
   }

   public int getId() {
      long creatorVa = this.va();
      return getId(creatorVa);
   }

   public int getNumBitsWritten() {
      long creatorVa = this.va();
      return getNumBitsWritten(creatorVa);
   }

   public SubShapeIdCreator pushId(int value, int bits) {
      long creatorVa = this.va();
      long resultVa = pushId(creatorVa, value, bits);
      return new SubShapeIdCreator(resultVa, true);
   }

   static native long createDefault();

   private static native void free(long var0);

   private static native int getId(long var0);

   private static native int getNumBitsWritten(long var0);

   private static native long pushId(long var0, int var2, int var3);
}
