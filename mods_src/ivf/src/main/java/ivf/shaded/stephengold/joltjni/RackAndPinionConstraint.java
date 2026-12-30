package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstConstraint;

public class RackAndPinionConstraint extends TwoBodyConstraint {
   RackAndPinionConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public void setConstraints(ConstConstraint pinion, ConstConstraint rack) {
      long randpVa = this.va();
      long pinionVa = pinion.targetVa();
      long rackVa = rack.targetVa();
      setConstraints(randpVa, pinionVa, rackVa);
   }

   private static native void setConstraints(long var0, long var2, long var4);
}
