package ivf.shaded.stephengold.joltjni;

public class CustomTireMaxImpulseCallback extends TireMaxImpulseCallback {
   public CustomTireMaxImpulseCallback() {
      long callbackVa = this.create();
      this.setVirtualAddressAsOwner(callbackVa);
   }

   public float maxLateralImpulse(
      int wheelIndex, float suspensionImpulse, float longitudinalFriction, float lateralFriction, float longitudinalSlip, float lateralSlip, float deltaTime
   ) {
      return lateralFriction * suspensionImpulse;
   }

   public float maxLongitudinalImpulse(
      int wheelIndex, float suspensionImpulse, float longitudinalFriction, float lateralFriction, float longitudinalSlip, float lateralSlip, float deltaTime
   ) {
      return longitudinalFriction * suspensionImpulse;
   }

   private native long create();
}
