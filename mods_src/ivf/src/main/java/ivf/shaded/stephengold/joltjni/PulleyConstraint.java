package ivf.shaded.stephengold.joltjni;

public class PulleyConstraint extends TwoBodyConstraint {
   PulleyConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }
}
