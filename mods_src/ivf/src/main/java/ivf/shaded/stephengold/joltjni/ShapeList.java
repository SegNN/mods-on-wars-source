package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.template.Array;

public final class ShapeList extends Array<ShapeRefC> {
   public ShapeList() {
      long listVa = createDefault();
      this.setVirtualAddress(listVa, () -> free(listVa));
   }

   public ShapeList(ShapeRefC shapeRef) {
      this();
      this.pushBack(shapeRef);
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

   public ShapeRefC get(int elementIndex) {
      long listVa = this.va();
      long refVa = getShapeRefC(listVa, elementIndex);
      long targetVa = ShapeRefC.getPtr(refVa);
      ShapeRefC result;
      if (targetVa == 0L) {
         result = new ShapeRefC(refVa);
      } else {
         ConstShape target = Shape.newShape(targetVa);
         result = new ShapeRefC(refVa, target);
      }

      return result;
   }

   @Override
   public void resize(int numElements) {
      long listVa = this.va();
      resize(listVa, numElements);
   }

   public void set(int elementIndex, ShapeRefC shapeRef) {
      long listVa = this.va();
      long refVa = shapeRef.va();
      setShapeRefC(listVa, elementIndex, refVa);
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

   private static native long getShapeRefC(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setShapeRefC(long var0, int var2, long var3);

   private static native int size(long var0);
}
