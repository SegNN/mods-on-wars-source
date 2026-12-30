package ivf.shaded.stephengold.joltjni;

public class StaticCompoundShape extends CompoundShape {
   StaticCompoundShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }
}
