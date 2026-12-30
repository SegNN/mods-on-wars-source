package ivf.shaded.stephengold.joltjni;

public class TempAllocatorImplWithMallocFallback extends TempAllocator {
   public TempAllocatorImplWithMallocFallback(int numBytes) {
      long allocatorVa = create(numBytes);
      this.setVirtualAddressAsOwner(allocatorVa);
   }

   private static native long create(int var0);
}
