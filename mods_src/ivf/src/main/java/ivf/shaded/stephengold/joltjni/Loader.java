package ivf.shaded.stephengold.joltjni;

public class Loader extends NonCopyable {
   Loader() {
   }

   final void setVirtualAddressAsOwner(long loaderVa) {
      Runnable freeingAction = () -> free(loaderVa);
      this.setVirtualAddress(loaderVa, freeingAction);
   }

   private static native void free(long var0);
}
