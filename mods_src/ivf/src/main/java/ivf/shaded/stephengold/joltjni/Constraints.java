package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Array;

public class Constraints extends Array<ConstraintRef> {
   Constraints(long arrayVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(arrayVa) : null;
      this.setVirtualAddress(arrayVa, freeingAction);
   }

   @Override
   public int capacity() {
      long arrayVa = this.va();
      return capacity(arrayVa);
   }

   @Override
   public void erase(int startIndex, int stopIndex) {
      long vectorVa = this.va();
      erase(vectorVa, startIndex, stopIndex);
   }

   public ConstraintRef get(int elementIndex) {
      long arrayVa = this.va();
      long refVa = get(arrayVa, elementIndex);
      long targetVa = ConstraintRef.getPtr(refVa);
      ConstraintRef result;
      if (targetVa == 0L) {
         result = new ConstraintRef(refVa);
      } else {
         Constraint target = Constraint.newConstraint(targetVa);
         result = new ConstraintRef(refVa, target);
      }

      return result;
   }

   @Override
   public void resize(int numReferences) {
      long arrayVa = this.va();
      resize(arrayVa, numReferences);
   }

   public void set(int elementIndex, ConstraintRef reference) {
      long arrayVa = this.va();
      long refVa = reference.va();
      setRef(arrayVa, elementIndex, refVa);
   }

   @Override
   public int size() {
      long arrayVa = this.va();
      return size(arrayVa);
   }

   private static native int capacity(long var0);

   private static native void free(long var0);

   private static native void erase(long var0, int var2, int var3);

   private static native long get(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setRef(long var0, int var2, long var3);

   private static native int size(long var0);
}
