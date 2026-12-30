package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterBaseSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public abstract class CharacterBaseSettings extends JoltPhysicsObject implements ConstCharacterBaseSettings {
   CharacterBaseSettings() {
   }

   public void setEnhancedInternalEdgeRemoval(boolean remove) {
      long settingsVa = this.va();
      setEnhancedInternalEdgeRemoval(settingsVa, remove);
   }

   public void setMaxSlopeAngle(float angle) {
      long settingsVa = this.va();
      setMaxSlopeAngle(settingsVa, angle);
   }

   public void setShape(ConstShape shape) {
      long settingsVa = this.va();
      long shapeVa = shape.targetVa();
      setShape(settingsVa, shapeVa);
   }

   public void setSupportingVolume(ConstPlane plane) {
      long settingsVa = this.va();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      setSupportingVolume(settingsVa, nx, ny, nz, c);
   }

   public void setUp(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setUp(settingsVa, dx, dy, dz);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long settingsVa = this.va();
      return getEnhancedInternalEdgeRemoval(settingsVa);
   }

   @Override
   public float getMaxSlopeAngle() {
      long settingsVa = this.va();
      return getMaxSlopeAngle(settingsVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public ConstShape getShape() {
      long bodySettingsVa = this.va();
      long shapeSettingsVa = getShape(bodySettingsVa);
      ConstShape result = Shape.newShape(shapeSettingsVa);
      return result;
   }

   @Override
   public Plane getSupportingVolume() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSupportingVolume(settingsVa, storeFloats);
      return new Plane(storeFloats);
   }

   @Override
   public void getSupportingVolume(Plane storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSupportingVolume(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getUp() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getUp(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getUp(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   static native boolean getEnhancedInternalEdgeRemoval(long var0);

   static native float getMaxSlopeAngle(long var0);

   static native int getRefCount(long var0);

   static native long getShape(long var0);

   static native void getSupportingVolume(long var0, FloatBuffer var2);

   static native void getUp(long var0, FloatBuffer var2);

   static native void setEnhancedInternalEdgeRemoval(long var0, boolean var2);

   static native void setMaxSlopeAngle(long var0, float var2);

   static native void setShape(long var0, long var2);

   static native void setSupportingVolume(long var0, float var2, float var3, float var4, float var5);

   static native void setUp(long var0, float var2, float var3, float var4);
}
