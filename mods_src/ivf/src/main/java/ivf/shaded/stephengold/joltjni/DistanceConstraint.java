package ivf.shaded.stephengold.joltjni;

public class DistanceConstraint extends TwoBodyConstraint {
   DistanceConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public SpringSettings getLimitsSpringSettings() {
      long constraintSettingsVa = this.va();
      long springSettingsVa = getLimitsSpringSettings(constraintSettingsVa);
      return new SpringSettings(this, springSettingsVa);
   }

   public float getMaxDistance() {
      long constraintVa = this.va();
      return getMaxDistance(constraintVa);
   }

   public float getMinDistance() {
      long constraintVa = this.va();
      return getMinDistance(constraintVa);
   }

   public void setDistance(float min, float max) {
      long constraintVa = this.va();
      setDistance(constraintVa, min, max);
   }

   private static native long getLimitsSpringSettings(long var0);

   private static native float getMaxDistance(long var0);

   private static native float getMinDistance(long var0);

   private static native void setDistance(long var0, float var2, float var3);
}
