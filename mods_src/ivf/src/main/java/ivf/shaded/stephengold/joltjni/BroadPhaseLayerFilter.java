package ivf.shaded.stephengold.joltjni;

public class BroadPhaseLayerFilter extends NonCopyable {
   public BroadPhaseLayerFilter() {
      long filterVa = createDefault();
      this.setVirtualAddressAsOwner(filterVa);
   }

   BroadPhaseLayerFilter(boolean dummy) {
   }

   BroadPhaseLayerFilter(long filterVa) {
      this.setVirtualAddress(filterVa);
   }

   public boolean shouldCollide(int bpLayerIndex) {
      long filterVa = this.va();
      return shouldCollide(filterVa, bpLayerIndex);
   }

   final void setVirtualAddressAsOwner(long filterVa) {
      Runnable freeingAction = () -> free(filterVa);
      this.setVirtualAddress(filterVa, freeingAction);
   }

   private static native long createDefault();

   private static native void free(long var0);

   private static native boolean shouldCollide(long var0, int var2);
}
