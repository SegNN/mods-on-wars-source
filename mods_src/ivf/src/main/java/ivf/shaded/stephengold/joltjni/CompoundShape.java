package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSubShape;

public abstract class CompoundShape extends Shape {
   CompoundShape() {
   }

   public int getNumSubShapes() {
      long shapeVa = this.va();
      return getNumSubShapes(shapeVa);
   }

   public ConstSubShape getSubShape(int subShapeIndex) {
      long shapeVa = this.va();
      long subShapeVa = getSubShape(shapeVa, subShapeIndex);
      return new SubShape(subShapeVa);
   }

   public SubShapeIdCreator getSubShapeIdFromIndex(int subShapeIndex, SubShapeIdCreator parent) {
      long shapeVa = this.va();
      long parentVa = parent.va();
      long creatorVa = getSubShapeIdFromIndex(shapeVa, subShapeIndex, parentVa);
      return new SubShapeIdCreator(creatorVa, true);
   }

   public ConstSubShape[] getSubShapes() {
      long shapeVa = this.va();
      int numSubShapes = this.getNumSubShapes();
      SubShape[] result = new SubShape[numSubShapes];

      for (int i = 0; i < numSubShapes; i++) {
         long subShapeVa = getSubShape(shapeVa, i);
         result[i] = new SubShape(subShapeVa);
      }

      return result;
   }

   public void restoreSubShapeState(ShapeList subshapes) {
      long shapeVa = this.va();
      long listVa = subshapes.va();
      restoreSubShapeState(shapeVa, listVa);
   }

   private static native int getNumSubShapes(long var0);

   private static native long getSubShape(long var0, int var2);

   private static native long getSubShapeIdFromIndex(long var0, int var2, long var3);

   private static native void restoreSubShapeState(long var0, long var2);
}
