package ivf.shaded.stephengold.joltjni;

public class BodyFilter extends NonCopyable {
   public BodyFilter() {
      long filterVa = createDefault();
      this.setVirtualAddressAsOwner(filterVa);
   }

   BodyFilter(boolean dummy) {
   }

   BodyFilter(long filterVa) {
      this.setVirtualAddress(filterVa);
   }

   public boolean shouldCollide(int bodyId) {
      long filterVa = this.va();
      return shouldCollide(filterVa, bodyId);
   }

   final void setVirtualAddressAsOwner(long filterVa) {
      Runnable freeingAction = () -> free(filterVa);
      this.setVirtualAddress(filterVa, freeingAction);
   }

   private static native long createDefault();

   private static native void free(long var0);

   private static native boolean shouldCollide(long var0, int var2);
}
