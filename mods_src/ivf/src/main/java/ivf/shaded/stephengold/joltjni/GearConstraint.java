package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstConstraint;

public class GearConstraint extends TwoBodyConstraint {
   GearConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public void setConstraints(ConstConstraint hinge1, ConstConstraint hinge2) {
      long gearVa = this.va();
      long hinge1Va = hinge1.targetVa();
      long hinge2Va = hinge2.targetVa();
      setConstraints(gearVa, hinge1Va, hinge2Va);
   }

   private static native void setConstraints(long var0, long var2, long var4);
}
