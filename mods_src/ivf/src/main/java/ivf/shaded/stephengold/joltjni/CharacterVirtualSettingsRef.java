package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterVirtualSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.FloatBuffer;

public final class CharacterVirtualSettingsRef extends Ref implements ConstCharacterVirtualSettings {
   public CharacterVirtualSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   CharacterVirtualSettingsRef(long refVa, CharacterVirtualSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void setBackFaceMode(EBackFaceMode mode) {
      long settingsVa = this.targetVa();
      int ordinal = mode.ordinal();
      CharacterVirtualSettings.setBackFaceMode(settingsVa, ordinal);
   }

   public void setCharacterPadding(float padding) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setCharacterPadding(settingsVa, padding);
   }

   public void setCollisionTolerance(float tolerance) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setCollisionTolerance(settingsVa, tolerance);
   }

   public void setEnhancedInternalEdgeRemoval(boolean remove) {
      long settingsVa = this.targetVa();
      CharacterBaseSettings.setEnhancedInternalEdgeRemoval(settingsVa, remove);
   }

   public void setHitReductionCosMaxAngle(float cosine) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setHitReductionCosMaxAngle(settingsVa, cosine);
   }

   public void setInnerBodyLayer(int objectLayer) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setInnerBodyLayer(settingsVa, objectLayer);
   }

   public void setInnerBodyShape(ConstShape shape) {
      long settingsVa = this.targetVa();
      long shapeVa = shape == null ? 0L : shape.targetVaOrZero();
      CharacterVirtualSettings.setInnerBodyShape(settingsVa, shapeVa);
   }

   public void setMass(float mass) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setMass(settingsVa, mass);
   }

   public void setMaxCollisionIterations(int numIterations) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setMaxCollisionIterations(settingsVa, numIterations);
   }

   public void setMaxConstraintIterations(int numIterations) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setMaxConstraintIterations(settingsVa, numIterations);
   }

   public void setMaxNumHits(int numHits) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setMaxNumHits(settingsVa, numHits);
   }

   public void setMaxSlopeAngle(float angle) {
      long settingsVa = this.targetVa();
      CharacterBaseSettings.setMaxSlopeAngle(settingsVa, angle);
   }

   public void setMaxStrength(float force) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setMaxStrength(settingsVa, force);
   }

   public void setMinTimeRemaining(float interval) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setMinTimeRemaining(settingsVa, interval);
   }

   public void setPenetrationRecoverySpeed(float fraction) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setPenetrationRecoverySpeed(settingsVa, fraction);
   }

   public void setPredictiveContactDistance(float distance) {
      long settingsVa = this.targetVa();
      CharacterVirtualSettings.setPredictiveContactDistance(settingsVa, distance);
   }

   public void setShape(ConstShape shape) {
      long settingsVa = this.targetVa();
      long shapeVa = shape.targetVa();
      CharacterBaseSettings.setShape(settingsVa, shapeVa);
   }

   public void setShapeOffset(Vec3Arg offset) {
      long settingsVa = this.targetVa();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      CharacterVirtualSettings.setShapeOffset(settingsVa, x, y, z);
   }

   public void setSupportingVolume(ConstPlane plane) {
      long settingsVa = this.targetVa();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      CharacterBaseSettings.setSupportingVolume(settingsVa, nx, ny, nz, c);
   }

   public void setUp(Vec3Arg direction) {
      long settingsVa = this.targetVa();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      CharacterBaseSettings.setUp(settingsVa, dx, dy, dz);
   }

   @Override
   public EBackFaceMode getBackFaceMode() {
      long settingsVa = this.targetVa();
      int ordinal = CharacterVirtualSettings.getBackFaceMode(settingsVa);
      return EBackFaceMode.values()[ordinal];
   }

   @Override
   public float getCharacterPadding() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getCharacterPadding(settingsVa);
   }

   @Override
   public float getCollisionTolerance() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getCollisionTolerance(settingsVa);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long settingsVa = this.targetVa();
      return CharacterBaseSettings.getEnhancedInternalEdgeRemoval(settingsVa);
   }

   @Override
   public float getHitReductionCosMaxAngle() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getHitReductionCosMaxAngle(settingsVa);
   }

   @Override
   public int getInnerBodyLayer() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getInnerBodyLayer(settingsVa);
   }

   @Override
   public ConstShape getInnerBodyShape() {
      long settingsVa = this.targetVa();
      long shapeVa = CharacterVirtualSettings.getInnerBodyShape(settingsVa);
      ConstShape result = Shape.newShape(shapeVa);
      return result;
   }

   @Override
   public float getMass() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getMass(settingsVa);
   }

   @Override
   public int getMaxCollisionIterations() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getMaxCollisionIterations(settingsVa);
   }

   @Override
   public int getMaxConstraintIterations() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getMaxConstraintIterations(settingsVa);
   }

   @Override
   public int getMaxNumHits() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getMaxNumHits(settingsVa);
   }

   @Override
   public float getMaxSlopeAngle() {
      long settingsVa = this.targetVa();
      return CharacterBaseSettings.getMaxSlopeAngle(settingsVa);
   }

   @Override
   public float getMaxStrength() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getMaxStrength(settingsVa);
   }

   @Override
   public float getMinTimeRemaining() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getMinTimeRemaining(settingsVa);
   }

   @Override
   public float getPenetrationRecoverySpeed() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getPenetrationRecoverySpeed(settingsVa);
   }

   @Override
   public float getPredictiveContactDistance() {
      long settingsVa = this.targetVa();
      return CharacterVirtualSettings.getPredictiveContactDistance(settingsVa);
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
   public Vec3 getShapeOffset() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterVirtualSettings.getShapeOffset(settingsVa, storeFloats);
      return new Vec3(storeFloats);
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

   public CharacterVirtualSettings getPtr() {
      return (CharacterVirtualSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public CharacterVirtualSettingsRef toRef() {
      CharacterVirtualSettingsRef result;
      if (this.ptr == null) {
         result = new CharacterVirtualSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         CharacterVirtualSettings target = (CharacterVirtualSettings)this.ptr;
         result = new CharacterVirtualSettingsRef(copyVa, target);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
