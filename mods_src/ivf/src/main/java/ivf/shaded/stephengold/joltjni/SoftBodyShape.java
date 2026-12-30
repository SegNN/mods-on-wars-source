package ivf.shaded.stephengold.joltjni;

public class SoftBodyShape extends Shape {
   SoftBodyShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }
}
