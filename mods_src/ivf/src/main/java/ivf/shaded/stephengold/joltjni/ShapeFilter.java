package ivf.shaded.stephengold.joltjni;

public class ShapeFilter extends NonCopyable {
   public ShapeFilter() {
      long filterVa = createDefault();
      this.setVirtualAddressAsOwner(filterVa);
   }

   final void setVirtualAddressAsOwner(long filterVa) {
      Runnable freeingAction = () -> free(filterVa);
      this.setVirtualAddress(filterVa, freeingAction);
   }

   private static native long createDefault();

   private static native void free(long var0);
}
