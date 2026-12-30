package ivf.shaded.stephengold.joltjni;

public class EmptyShape extends Shape {
   public EmptyShape() {
      long shapeVa = createDefault();
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   EmptyShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   private static native long createDefault();
}
