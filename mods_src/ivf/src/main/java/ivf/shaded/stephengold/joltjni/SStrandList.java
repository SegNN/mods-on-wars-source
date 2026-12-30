package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Array;

public final class SStrandList extends Array<SStrand> {
   public SStrandList() {
      long listVa = createDefault();
      this.setVirtualAddress(listVa, () -> free(listVa));
   }

   public SStrandList(SStrand... strands) {
      this();

      for (SStrand strand : strands) {
         this.pushBack(strand);
      }
   }

   @Override
   public int capacity() {
      long listVa = this.va();
      return capacity(listVa);
   }

   @Override
   public void erase(int startIndex, int stopIndex) {
      long listVa = this.va();
      erase(listVa, startIndex, stopIndex);
   }

   public SStrand get(int elementIndex) {
      long listVa = this.va();
      long strandVa = getStrand(listVa, elementIndex);
      return new SStrand(this, strandVa);
   }

   @Override
   public void resize(int numStrands) {
      long listVa = this.va();
      resize(listVa, numStrands);
   }

   public void set(int elementIndex, SStrand strand) {
      long listVa = this.va();
      long strandVa = strand.va();
      setStrand(listVa, elementIndex, strandVa);
   }

   @Override
   public int size() {
      long listVa = this.va();
      return size(listVa);
   }

   private static native int capacity(long var0);

   private static native long createDefault();

   private static native void erase(long var0, int var2, int var3);

   private static native void free(long var0);

   private static native long getStrand(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setStrand(long var0, int var2, long var3);

   private static native int size(long var0);
}
