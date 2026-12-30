package ivf.shaded.stephengold.joltjni;

public class PointConstraint extends TwoBodyConstraint {
   PointConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }
}
