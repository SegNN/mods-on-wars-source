package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterVirtualSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.RefTarget;
import java.nio.FloatBuffer;

public class CharacterVirtualSettings extends CharacterBaseSettings implements ConstCharacterVirtualSettings, RefTarget {
   public CharacterVirtualSettings() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> CharacterVirtualSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public CharacterVirtualSettings(ConstCharacterVirtualSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> CharacterVirtualSettingsRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   CharacterVirtualSettings(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> CharacterVirtualSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public void set(ConstCharacterVirtualSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setBackFaceMode(EBackFaceMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setBackFaceMode(settingsVa, ordinal);
   }

   public void setCharacterPadding(float padding) {
      long settingsVa = this.va();
      setCharacterPadding(settingsVa, padding);
   }

   public void setCollisionTolerance(float tolerance) {
      long settingsVa = this.va();
      setCollisionTolerance(settingsVa, tolerance);
   }

   public void setHitReductionCosMaxAngle(float cosine) {
      long settingsVa = this.va();
      setHitReductionCosMaxAngle(settingsVa, cosine);
   }

   public void setInnerBodyLayer(int objectLayer) {
      long settingsVa = this.va();
      setInnerBodyLayer(settingsVa, objectLayer);
   }

   public void setInnerBodyShape(ConstShape shape) {
      long settingsVa = this.va();
      long shapeVa = shape == null ? 0L : shape.targetVaOrZero();
      setInnerBodyShape(settingsVa, shapeVa);
   }

   public void setMass(float mass) {
      long settingsVa = this.va();
      setMass(settingsVa, mass);
   }

   public void setMaxCollisionIterations(int numIterations) {
      long settingsVa = this.va();
      setMaxCollisionIterations(settingsVa, numIterations);
   }

   public void setMaxConstraintIterations(int numIterations) {
      long settingsVa = this.va();
      setMaxConstraintIterations(settingsVa, numIterations);
   }

   public void setMaxNumHits(int numHits) {
      long settingsVa = this.va();
      setMaxNumHits(settingsVa, numHits);
   }

   public void setMaxStrength(float force) {
      long settingsVa = this.va();
      setMaxStrength(settingsVa, force);
   }

   public void setMinTimeRemaining(float interval) {
      long settingsVa = this.va();
      setMinTimeRemaining(settingsVa, interval);
   }

   public void setPenetrationRecoverySpeed(float fraction) {
      long settingsVa = this.va();
      setPenetrationRecoverySpeed(settingsVa, fraction);
   }

   public void setPredictiveContactDistance(float distance) {
      long settingsVa = this.va();
      setPredictiveContactDistance(settingsVa, distance);
   }

   public void setShapeOffset(Vec3Arg offset) {
      long settingsVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      setShapeOffset(settingsVa, x, y, z);
   }

   @Override
   public EBackFaceMode getBackFaceMode() {
      long settingsVa = this.va();
      int ordinal = getBackFaceMode(settingsVa);
      return EBackFaceMode.values()[ordinal];
   }

   @Override
   public float getCharacterPadding() {
      long settingsVa = this.va();
      return getCharacterPadding(settingsVa);
   }

   @Override
   public float getCollisionTolerance() {
      long settingsVa = this.va();
      return getCollisionTolerance(settingsVa);
   }

   @Override
   public float getHitReductionCosMaxAngle() {
      long settingsVa = this.va();
      return getHitReductionCosMaxAngle(settingsVa);
   }

   @Override
   public int getInnerBodyLayer() {
      long settingsVa = this.va();
      return getInnerBodyLayer(settingsVa);
   }

   @Override
   public ConstShape getInnerBodyShape() {
      long settingsVa = this.va();
      long shapeVa = getInnerBodyShape(settingsVa);
      ConstShape result = Shape.newShape(shapeVa);
      return result;
   }

   @Override
   public float getMass() {
      long settingsVa = this.va();
      return getMass(settingsVa);
   }

   @Override
   public int getMaxCollisionIterations() {
      long settingsVa = this.va();
      return getMaxCollisionIterations(settingsVa);
   }

   @Override
   public int getMaxConstraintIterations() {
      long settingsVa = this.va();
      return getMaxConstraintIterations(settingsVa);
   }

   @Override
   public int getMaxNumHits() {
      long settingsVa = this.va();
      return getMaxNumHits(settingsVa);
   }

   @Override
   public float getMaxStrength() {
      long settingsVa = this.va();
      return getMaxStrength(settingsVa);
   }

   @Override
   public float getMinTimeRemaining() {
      long settingsVa = this.va();
      return getMinTimeRemaining(settingsVa);
   }

   @Override
   public float getPenetrationRecoverySpeed() {
      long settingsVa = this.va();
      return getPenetrationRecoverySpeed(settingsVa);
   }

   @Override
   public float getPredictiveContactDistance() {
      long settingsVa = this.va();
      return getPredictiveContactDistance(settingsVa);
   }

   @Override
   public Vec3 getShapeOffset() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getShapeOffset(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public CharacterVirtualSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new CharacterVirtualSettingsRef(refVa, this);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native int getBackFaceMode(long var0);

   static native float getCharacterPadding(long var0);

   static native float getCollisionTolerance(long var0);

   static native float getHitReductionCosMaxAngle(long var0);

   static native int getInnerBodyLayer(long var0);

   static native long getInnerBodyShape(long var0);

   static native float getMass(long var0);

   static native int getMaxCollisionIterations(long var0);

   static native int getMaxConstraintIterations(long var0);

   static native int getMaxNumHits(long var0);

   static native float getMaxStrength(long var0);

   static native float getMinTimeRemaining(long var0);

   static native float getPenetrationRecoverySpeed(long var0);

   static native float getPredictiveContactDistance(long var0);

   static native void getShapeOffset(long var0, FloatBuffer var2);

   static native void setBackFaceMode(long var0, int var2);

   static native void setCharacterPadding(long var0, float var2);

   static native void setCollisionTolerance(long var0, float var2);

   private static native void setEmbedded(long var0);

   static native void setHitReductionCosMaxAngle(long var0, float var2);

   static native void setInnerBodyLayer(long var0, int var2);

   static native void setInnerBodyShape(long var0, long var2);

   static native void setMass(long var0, float var2);

   static native void setMaxCollisionIterations(long var0, int var2);

   static native void setMaxConstraintIterations(long var0, int var2);

   static native void setMaxNumHits(long var0, int var2);

   static native void setMaxStrength(long var0, float var2);

   static native void setMinTimeRemaining(long var0, float var2);

   static native void setPenetrationRecoverySpeed(long var0, float var2);

   static native void setPredictiveContactDistance(long var0, float var2);

   static native void setShapeOffset(long var0, float var2, float var3, float var4);

   private static native long toRef(long var0);
}
