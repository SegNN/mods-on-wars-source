package ivf.shaded.stephengold.joltjni;

public class ConeConstraint extends TwoBodyConstraint {
   ConeConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public float getCosHalfConeAngle() {
      long constraintVa = this.va();
      return getCosHalfConeAngle(constraintVa);
   }

   public void setHalfConeAngle(float halfAngle) {
      long constraintVa = this.va();
      setHalfConeAngle(constraintVa, halfAngle);
   }

   private static native float getCosHalfConeAngle(long var0);

   private static native void setHalfConeAngle(long var0, float var2);
}
