package ivf.shaded.stephengold.joltjni;

public class ObjectLayerFilter extends NonCopyable {
   public ObjectLayerFilter() {
      long filterVa = createDefault();
      this.setVirtualAddressAsOwner(filterVa);
   }

   ObjectLayerFilter(boolean dummy) {
   }

   ObjectLayerFilter(long filterVa) {
      this.setVirtualAddress(filterVa);
   }

   public boolean shouldCollide(int objLayerIndex) {
      long filterVa = this.va();
      return shouldCollide(filterVa, objLayerIndex);
   }

   final void setVirtualAddressAsOwner(long filterVa) {
      Runnable freeingAction = () -> free(filterVa);
      this.setVirtualAddress(filterVa, freeingAction);
   }

   private static native long createDefault();

   private static native void free(long var0);

   private static native boolean shouldCollide(long var0, int var2);
}
