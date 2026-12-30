package ivf.shaded.stephengold.joltjni;

public abstract class TempAllocator extends NonCopyable {
   TempAllocator() {
   }

   final void setVirtualAddressAsOwner(long allocatorVa) {
      Runnable freeingAction = () -> free(allocatorVa);
      this.setVirtualAddress(allocatorVa, freeingAction);
   }

   private static native void free(long var0);
}
