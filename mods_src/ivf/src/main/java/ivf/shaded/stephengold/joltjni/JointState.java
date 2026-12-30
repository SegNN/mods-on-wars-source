package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstJointState;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class JointState extends JoltPhysicsObject implements ConstJointState {
   JointState(JoltPhysicsObject container, long stateVa) {
      super(container, stateVa);
   }

   public void set(ConstJointState source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setRotation(float qx, float qy, float qz, float qw) {
      long stateVa = this.va();
      setRotation(stateVa, qx, qy, qz, qw);
   }

   public void setRotation(QuatArg rotation) {
      long stateVa = this.va();
      float qw = rotation.getW();
      float qx = rotation.getX();
      float qy = rotation.getY();
      float qz = rotation.getZ();
      setRotation(stateVa, qx, qy, qz, qw);
   }

   public void setTranslation(float x, float y, float z) {
      long stateVa = this.va();
      setTranslation(stateVa, x, y, z);
   }

   public void setTranslation(Vec3Arg offset) {
      long stateVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      setTranslation(stateVa, x, y, z);
   }

   @Override
   public Quat getRotation() {
      long stateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(stateVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public void getRotation(Quat storeResult) {
      long stateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(stateVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getTranslation() {
      long stateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslation(stateVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getTranslation(Vec3 storeResult) {
      long stateVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslation(stateVa, storeFloats);
      storeResult.set(storeFloats);
   }

   private static native void assign(long var0, long var2);

   private static native void getRotation(long var0, FloatBuffer var2);

   private static native void getTranslation(long var0, FloatBuffer var2);

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5);

   private static native void setTranslation(long var0, float var2, float var3, float var4);
}
