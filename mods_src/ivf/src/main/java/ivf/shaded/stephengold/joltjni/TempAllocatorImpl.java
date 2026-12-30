package ivf.shaded.stephengold.joltjni;

public class TempAllocatorImpl extends TempAllocator {
   public TempAllocatorImpl(int numBytes) {
      long allocatorVa = create(numBytes);
      this.setVirtualAddressAsOwner(allocatorVa);
   }

   public int getSize() {
      long allocatorVa = this.va();
      return getSize(allocatorVa);
   }

   public int getUsage() {
      long allocatorVa = this.va();
      return getUsage(allocatorVa);
   }

   public boolean isEmpty() {
      long allocatorVa = this.va();
      return isEmpty(allocatorVa);
   }

   private static native long create(int var0);

   private static native int getSize(long var0);

   private static native int getUsage(long var0);

   private static native boolean isEmpty(long var0);
}
