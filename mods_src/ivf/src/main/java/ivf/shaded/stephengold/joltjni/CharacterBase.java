package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EGroundState;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterBase;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.RefTarget;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public abstract class CharacterBase extends NonCopyable implements ConstCharacterBase, RefTarget {
   CharacterBase() {
   }

   public void restoreState(StateRecorder recorder) {
      long characterVa = this.va();
      long recorderVa = recorder.va();
      restoreState(characterVa, recorderVa);
   }

   public void setMaxSlopeAngle(float angle) {
      long characterVa = this.va();
      setMaxSlopeAngle(characterVa, angle);
   }

   public void setSupportingVolume(ConstPlane plane) {
      long characterVa = this.va();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      setSupportingVolume(characterVa, nx, ny, nz, c);
   }

   public void setSupportingVolume(float nx, float ny, float nz, float c) {
      long characterVa = this.va();
      setSupportingVolume(characterVa, nx, ny, nz, c);
   }

   public void setUp(float x, float y, float z) {
      long characterVa = this.va();
      setUp(characterVa, x, y, z);
   }

   public void setUp(Vec3Arg up) {
      long characterVa = this.va();
      float x = up.getX();
      float y = up.getY();
      float z = up.getZ();
      setUp(characterVa, x, y, z);
   }

   @Override
   public float getCosMaxSlopeAngle() {
      long characterVa = this.va();
      return getCosMaxSlopeAngle(characterVa);
   }

   @Override
   public int getGroundBodyId() {
      long characterVa = this.va();
      return getGroundBodyId(characterVa);
   }

   @Override
   public ConstPhysicsMaterial getGroundMaterial() {
      long characterVa = this.va();
      long materialVa = getGroundMaterial(characterVa);
      ConstPhysicsMaterial result;
      if (materialVa == 0L) {
         result = null;
      } else {
         result = new PhysicsMaterial(materialVa);
      }

      return result;
   }

   @Override
   public Vec3 getGroundNormal() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGroundNormal(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getGroundNormal(Vec3 storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGroundNormal(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public RVec3 getGroundPosition() {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getGroundPosition(characterVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getGroundPosition(RVec3 storeResult) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getGroundPosition(characterVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public EGroundState getGroundState() {
      long characterVa = this.va();
      int ordinal = getGroundState(characterVa);
      return EGroundState.values()[ordinal];
   }

   @Override
   public int getGroundSubShapeId() {
      long characterVa = this.va();
      return getGroundSubShapeId(characterVa);
   }

   @Override
   public long getGroundUserData() {
      long characterVa = this.va();
      return getGroundUserData(characterVa);
   }

   @Override
   public Vec3 getGroundVelocity() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGroundVelocity(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getGroundVelocity(Vec3 storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGroundVelocity(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public ConstShape getShape() {
      long characterVa = this.va();
      long shapeVa = getShape(characterVa);
      ConstShape result = Shape.newShape(shapeVa);
      return result;
   }

   @Override
   public void getShape(ShapeRefC storeRef) {
      long characterVa = this.va();
      long refVa = storeRef.va();
      getShapeUpdate(characterVa, refVa);
      storeRef.updatePtr();
   }

   @Override
   public Plane getSupportingVolume() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSupportingVolume(characterVa, storeFloats);
      return new Plane(storeFloats);
   }

   @Override
   public void getSupportingVolume(Plane storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSupportingVolume(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getUp() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getUp(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getUp(Vec3 storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getUp(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public boolean isSlopeTooSteep(float nx, float ny, float nz) {
      long characterVa = this.va();
      return isSlopeTooSteep(characterVa, nx, ny, nz);
   }

   @Override
   public boolean isSlopeTooSteep(Vec3Arg normal) {
      long characterVa = this.va();
      float nx = normal.getX();
      float ny = normal.getY();
      float nz = normal.getZ();
      return isSlopeTooSteep(characterVa, nx, ny, nz);
   }

   @Override
   public boolean isSupported() {
      long characterVa = this.va();
      return isSupported(characterVa);
   }

   @Override
   public void saveState(StateRecorder recorder) {
      long characterVa = this.va();
      long recorderVa = recorder.va();
      saveState(characterVa, recorderVa);
   }

   @Override
   public int getRefCount() {
      long characterVa = this.va();
      return getRefCount(characterVa);
   }

   @Override
   public void setEmbedded() {
      long characterVa = this.va();
      setEmbedded(characterVa);
   }

   static native float getCosMaxSlopeAngle(long var0);

   static native int getGroundBodyId(long var0);

   static native long getGroundMaterial(long var0);

   static native void getGroundNormal(long var0, FloatBuffer var2);

   static native void getGroundPosition(long var0, DoubleBuffer var2);

   static native int getGroundState(long var0);

   static native int getGroundSubShapeId(long var0);

   static native long getGroundUserData(long var0);

   static native void getGroundVelocity(long var0, FloatBuffer var2);

   static native int getRefCount(long var0);

   static native long getShape(long var0);

   static native void getShapeUpdate(long var0, long var2);

   static native void getSupportingVolume(long var0, FloatBuffer var2);

   static native void getUp(long var0, FloatBuffer var2);

   static native boolean isSlopeTooSteep(long var0, float var2, float var3, float var4);

   static native boolean isSupported(long var0);

   static native void restoreState(long var0, long var2);

   static native void saveState(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native void setMaxSlopeAngle(long var0, float var2);

   static native void setSupportingVolume(long var0, float var2, float var3, float var4, float var5);

   static native void setUp(long var0, float var2, float var3, float var4);
}
