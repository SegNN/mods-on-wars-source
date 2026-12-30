package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstSubShape;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class SubShape extends JoltPhysicsObject implements ConstSubShape {
   SubShape(long subshapeVa) {
      this.setVirtualAddress(subshapeVa);
   }

   public void setPositionCom(float x, float y, float z) {
      long subshapeVa = this.va();
      setPositionCom(subshapeVa, x, y, z);
   }

   public void setPositionCom(Vec3Arg location) {
      long subshapeVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      setPositionCom(subshapeVa, x, y, z);
   }

   public void setRotation(float qx, float qy, float qz, float qw) {
      long subshapeVa = this.va();
      setRotation(subshapeVa, qx, qy, qz, qw);
   }

   public void setRotation(QuatArg rotation) {
      long subshapeVa = this.va();
      float qw = rotation.getW();
      float qx = rotation.getX();
      float qy = rotation.getY();
      float qz = rotation.getZ();
      setRotation(subshapeVa, qx, qy, qz, qw);
   }

   public void setTransform(Vec3Arg offset, QuatArg rotation, Vec3Arg centerOfMass) {
      long subshapeVa = this.va();
      float ox = offset.getX();
      float oy = offset.getY();
      float oz = offset.getZ();
      float qw = rotation.getW();
      float qx = rotation.getX();
      float qy = rotation.getY();
      float qz = rotation.getZ();
      float cx = centerOfMass.getX();
      float cy = centerOfMass.getY();
      float cz = centerOfMass.getZ();
      setTransform(subshapeVa, ox, oy, oz, qx, qy, qz, qw, cx, cy, cz);
   }

   @Override
   public Mat44 getLocalTransformNoScale(Vec3Arg scale) {
      long subshapeVa = this.va();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      long resultVa = getLocalTransformNoScale(subshapeVa, sx, sy, sz);
      return new Mat44(resultVa, true);
   }

   @Override
   public Vec3 getPositionCom() {
      long subshapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPositionCom(subshapeVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getPositionCom(Vec3 storeResult) {
      long subshapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPositionCom(subshapeVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Quat getRotation() {
      long subShapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(subShapeVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public void getRotation(Quat storeResult) {
      long subShapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(subShapeVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public ConstShape getShape() {
      long subShapeVa = this.va();
      long childShapeVa = getShape(subShapeVa);
      ConstShape result = Shape.newShape(childShapeVa);
      return result;
   }

   @Override
   public boolean isValidScale(Vec3Arg scale) {
      long subshapeVa = this.va();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      return isValidScale(subshapeVa, sx, sy, sz);
   }

   @Override
   public Vec3 transformScale(Vec3Arg scale) {
      long subshapeVa = this.va();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      transformScale(subshapeVa, sx, sy, sz, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native long getLocalTransformNoScale(long var0, float var2, float var3, float var4);

   private static native void getPositionCom(long var0, FloatBuffer var2);

   private static native void getRotation(long var0, FloatBuffer var2);

   private static native long getShape(long var0);

   private static native boolean isValidScale(long var0, float var2, float var3, float var4);

   private static native void setPositionCom(long var0, float var2, float var3, float var4);

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5);

   private static native void setTransform(
      long var0, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11
   );

   private static native void transformScale(long var0, float var2, float var3, float var4, FloatBuffer var5);
}
