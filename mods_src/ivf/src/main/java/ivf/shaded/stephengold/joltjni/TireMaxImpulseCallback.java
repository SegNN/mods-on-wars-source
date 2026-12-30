package ivf.shaded.stephengold.joltjni;

import java.nio.FloatBuffer;

public abstract class TireMaxImpulseCallback extends JoltPhysicsObject {
   TireMaxImpulseCallback() {
   }

   public void calculate(
      int wheelIndex,
      FloatBuffer storeFloats,
      float suspensionImpulse,
      float longitudinalFriction,
      float lateralFriction,
      float longitudinalSlip,
      float lateralSlip,
      float deltaTime
   ) {
      long callbackVa = this.va();
      calculate(callbackVa, wheelIndex, storeFloats, suspensionImpulse, longitudinalFriction, lateralFriction, longitudinalSlip, lateralSlip, deltaTime);
   }

   final void setVirtualAddressAsOwner(long callbackVa) {
      Runnable freeingAction = () -> free(callbackVa);
      this.setVirtualAddress(callbackVa, freeingAction);
   }

   private static native void calculate(long var0, int var2, FloatBuffer var3, float var4, float var5, float var6, float var7, float var8, float var9);

   private static native void free(long var0);
}
