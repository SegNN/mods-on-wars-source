package ivf.shaded.stephengold.joltjni;

public class SimpleTireMaxImpulseCallback extends TireMaxImpulseCallback {
   public SimpleTireMaxImpulseCallback(float lateral, float longitudinal) {
      long callbackVa = create(lateral, longitudinal);
      this.setVirtualAddressAsOwner(callbackVa);
   }

   public float getLateralMultiplier() {
      long callbackVa = this.va();
      return getLateralMultiplier(callbackVa);
   }

   public float getLongitudinalMultiplier() {
      long callbackVa = this.va();
      return getLongitudinalMultiplier(callbackVa);
   }

   public void setLateralMultiplier(float multiplier) {
      long callbackVa = this.va();
      setLateralMultiplier(callbackVa, multiplier);
   }

   public void setLongitudinalMultiplier(float multiplier) {
      long callbackVa = this.va();
      setLongitudinalMultiplier(callbackVa, multiplier);
   }

   private static native long create(float var0, float var1);

   private static native float getLateralMultiplier(long var0);

   private static native float getLongitudinalMultiplier(long var0);

   private static native void setLateralMultiplier(long var0, float var2);

   private static native void setLongitudinalMultiplier(long var0, float var2);
}
