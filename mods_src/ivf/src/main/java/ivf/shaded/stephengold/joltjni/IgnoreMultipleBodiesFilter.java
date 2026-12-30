package ivf.shaded.stephengold.joltjni;

public class IgnoreMultipleBodiesFilter extends BodyFilter {
   public IgnoreMultipleBodiesFilter() {
      super(true);
      long filterVa = createDefault();
      this.setVirtualAddressAsOwner(filterVa);
   }

   public void clear() {
      long filterVa = this.va();
      clear(filterVa);
   }

   public void reserve(int capacity) {
      long filterVa = this.va();
      reserve(filterVa, capacity);
   }

   public void ignoreBody(int bodyId) {
      long filterVa = this.va();
      ignoreBody(filterVa, bodyId);
   }

   private static native void clear(long var0);

   private static native long createDefault();

   private static native void ignoreBody(long var0, int var2);

   private static native void reserve(long var0, int var2);
}
