package ivf.shaded.stephengold.joltjni;

public class FixedConstraint extends TwoBodyConstraint {
   FixedConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }
}
