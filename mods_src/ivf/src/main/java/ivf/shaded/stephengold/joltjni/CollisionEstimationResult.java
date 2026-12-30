package ivf.shaded.stephengold.joltjni;

import java.nio.FloatBuffer;

public class CollisionEstimationResult extends JoltPhysicsObject {
   public CollisionEstimationResult() {
      long estimateVa = createDefault();
      this.setVirtualAddress(estimateVa, () -> free(estimateVa));
   }

   public Vec3 getAngularVelocity1() {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity1(estimateVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAngularVelocity1(Vec3 storeResult) {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity1(estimateVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getAngularVelocity2() {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity2(estimateVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAngularVelocity2(Vec3 storeResult) {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity2(estimateVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public float[] getContactImpulses() {
      long estimateVa = this.va();
      int numImpulses = countContactImpulses(estimateVa);
      float[] result = new float[numImpulses];

      for (int index = 0; index < numImpulses; index++) {
         result[index] = getContactImpulse(estimateVa, index);
      }

      return result;
   }

   public Vec3 getLinearVelocity1() {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity1(estimateVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getLinearVelocity1(Vec3 storeResult) {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity1(estimateVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getLinearVelocity2() {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity2(estimateVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getLinearVelocity2(Vec3 storeResult) {
      long estimateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity2(estimateVa, storeFloats);
      storeResult.set(storeFloats);
   }

   private static native int countContactImpulses(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native void getAngularVelocity1(long var0, FloatBuffer var2);

   private static native void getAngularVelocity2(long var0, FloatBuffer var2);

   private static native float getContactImpulse(long var0, int var2);

   private static native void getLinearVelocity1(long var0, FloatBuffer var2);

   private static native void getLinearVelocity2(long var0, FloatBuffer var2);
}
