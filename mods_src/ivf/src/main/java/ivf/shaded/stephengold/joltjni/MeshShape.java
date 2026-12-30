package ivf.shaded.stephengold.joltjni;

public class MeshShape extends Shape {
   MeshShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public int getTriangleUserData(int subShapeId) {
      long shapeVa = this.va();
      return getTriangleUserData(shapeVa, subShapeId);
   }

   private static native int getTriangleUserData(long var0, int var2);
}
