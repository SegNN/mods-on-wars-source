package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.FloatBuffer;

public final class CharacterSettingsRef extends Ref implements ConstCharacterSettings {
   public CharacterSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   CharacterSettingsRef(long refVa, CharacterSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void setEnhancedInternalEdgeRemoval(boolean remove) {
      long settingsVa = this.targetVa();
      CharacterBaseSettings.setEnhancedInternalEdgeRemoval(settingsVa, remove);
   }

   public void setFriction(float friction) {
      long settingsVa = this.targetVa();
      CharacterSettings.setFriction(settingsVa, friction);
   }

   public void setGravityFactor(float factor) {
      long settingsVa = this.targetVa();
      CharacterSettings.setGravityFactor(settingsVa, factor);
   }

   public void setLayer(int objLayer) {
      long settingsVa = this.targetVa();
      CharacterSettings.setLayer(settingsVa, objLayer);
   }

   public void setMass(float mass) {
      long settingsVa = this.targetVa();
      CharacterSettings.setMass(settingsVa, mass);
   }

   public void setMaxSlopeAngle(float angle) {
      long settingsVa = this.targetVa();
      CharacterBaseSettings.setMaxSlopeAngle(settingsVa, angle);
   }

   public void setShape(ConstShape shape) {
      long settingsVa = this.targetVa();
      long shapeVa = shape.targetVa();
      CharacterBaseSettings.setShape(settingsVa, shapeVa);
   }

   public void setSupportingVolume(ConstPlane plane) {
      long settingsVa = this.targetVa();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      CharacterBaseSettings.setSupportingVolume(settingsVa, nx, ny, nz, c);
   }

   public void setSupportingVolume(float nx, float ny, float nz, float c) {
      long settingsVa = this.targetVa();
      CharacterBaseSettings.setSupportingVolume(settingsVa, nx, ny, nz, c);
   }

   public void setUp(float dx, float dy, float dz) {
      long settingsVa = this.targetVa();
      CharacterBaseSettings.setUp(settingsVa, dx, dy, dz);
   }

   public void setUp(Vec3Arg direction) {
      long settingsVa = this.targetVa();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      CharacterBaseSettings.setUp(settingsVa, dx, dy, dz);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long settingsVa = this.targetVa();
      return CharacterBaseSettings.getEnhancedInternalEdgeRemoval(settingsVa);
   }

   @Override
   public float getFriction() {
      long settingsVa = this.targetVa();
      return CharacterSettings.getFriction(settingsVa);
   }

   @Override
   public float getGravityFactor() {
      long settingsVa = this.targetVa();
      return CharacterSettings.getGravityFactor(settingsVa);
   }

   @Override
   public int getLayer() {
      long settingsVa = this.targetVa();
      return CharacterSettings.getLayer(settingsVa);
   }

   @Override
   public float getMass() {
      long settingsVa = this.targetVa();
      return CharacterSettings.getMass(settingsVa);
   }

   @Override
   public float getMaxSlopeAngle() {
      long settingsVa = this.targetVa();
      return CharacterBaseSettings.getMaxSlopeAngle(settingsVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.targetVa();
      return CharacterBaseSettings.getRefCount(settingsVa);
   }

   @Override
   public ConstShape getShape() {
      long bodySettingsVa = this.targetVa();
      long shapeSettingsVa = CharacterBaseSettings.getShape(bodySettingsVa);
      ConstShape result = Shape.newShape(shapeSettingsVa);
      return result;
   }

   @Override
   public Plane getSupportingVolume() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBaseSettings.getSupportingVolume(settingsVa, storeFloats);
      return new Plane(storeFloats);
   }

   @Override
   public void getSupportingVolume(Plane storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBaseSettings.getSupportingVolume(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getUp() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBaseSettings.getUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getUp(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBaseSettings.getUp(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public CharacterSettings getPtr() {
      return (CharacterSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public CharacterSettingsRef toRef() {
      CharacterSettingsRef result;
      if (this.ptr == null) {
         result = new CharacterSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         CharacterSettings settings = (CharacterSettings)this.ptr;
         result = new CharacterSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
