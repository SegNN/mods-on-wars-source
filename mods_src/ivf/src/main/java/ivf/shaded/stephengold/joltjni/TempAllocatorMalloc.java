package ivf.shaded.stephengold.joltjni;

public class TempAllocatorMalloc extends TempAllocator {
   public TempAllocatorMalloc() {
      long allocatorVa = create();
      this.setVirtualAddress(allocatorVa, () -> free(allocatorVa));
   }

   private static native long create();

   private static native void free(long var0);
}
