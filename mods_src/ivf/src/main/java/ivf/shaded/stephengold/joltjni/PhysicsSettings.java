package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSettings;

public class PhysicsSettings extends JoltPhysicsObject implements ConstPhysicsSettings {
   public static final float cCapsuleProjectionSlop = 0.02F;
   public static final float cDefaultCollisionTolerance = 1.0E-4F;
   public static final float cDefaultInternalEdgeRemovalVertexToleranceSq = 1.0E-8F;
   public static final float cDefaultPenetrationTolerance = 1.0E-4F;

   public PhysicsSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   PhysicsSettings(long settingsVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(settingsVa) : null;
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public PhysicsSettings(ConstPhysicsSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void set(ConstPhysicsSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setAllowSleeping(boolean allow) {
      long settingsVa = this.va();
      setAllowSleeping(settingsVa, allow);
   }

   public void setBaumgarte(float fraction) {
      assert fraction >= 0.0F && fraction <= 1.0F : fraction;

      long settingsVa = this.va();
      setBaumgarte(settingsVa, fraction);
   }

   public void setBodyPairCacheCosMaxDeltaRotationDiv2(float cosineOfHalfAngle) {
      assert cosineOfHalfAngle >= 0.0F && cosineOfHalfAngle <= 1.0F : cosineOfHalfAngle;

      long settingsVa = this.va();
      setBodyPairCacheCosMaxDeltaRotationDiv2(settingsVa, cosineOfHalfAngle);
   }

   public void setBodyPairCacheMaxDeltaPositionSq(float squaredDistance) {
      assert squaredDistance >= 0.0F : squaredDistance;

      long settingsVa = this.va();
      setBodyPairCacheMaxDeltaPositionSq(settingsVa, squaredDistance);
   }

   public void setCheckActiveEdges(boolean check) {
      long settingsVa = this.va();
      setCheckActiveEdges(settingsVa, check);
   }

   public void setConstraintWarmStart(boolean enable) {
      long settingsVa = this.va();
      setConstraintWarmStart(settingsVa, enable);
   }

   public void setContactNormalCosMaxDeltaRotation(float cosine) {
      assert cosine >= -1.0F && cosine <= 1.0F : cosine;

      long settingsVa = this.va();
      setContactNormalCosMaxDeltaRotation(settingsVa, cosine);
   }

   public void setContactPointPreserveLambdaMaxDistSq(float squaredDistance) {
      assert squaredDistance >= 0.0F : squaredDistance;

      long settingsVa = this.va();
      setContactPointPreserveLambdaMaxDistSq(settingsVa, squaredDistance);
   }

   public void setInternalEdgeRemovalVertexToleranceSq(float toleranceSq) {
      long settingsVa = this.va();
      setInternalEdgeRemovalVertexToleranceSq(settingsVa, toleranceSq);
   }

   public void setLinearCastMaxPenetration(float distance) {
      assert distance >= 0.0F : distance;

      long settingsVa = this.va();
      setLinearCastMaxPenetration(settingsVa, distance);
   }

   public void setLinearCastThreshold(float threshold) {
      assert threshold >= 0.0F : threshold;

      long settingsVa = this.va();
      setLinearCastThreshold(settingsVa, threshold);
   }

   public void setManifoldTolerance(float tolerance) {
      assert tolerance >= 0.0F : tolerance;

      long settingsVa = this.va();
      setManifoldTolerance(settingsVa, tolerance);
   }

   public void setMaxInFlightBodyPairs(int maxPairs) {
      assert maxPairs >= 0 : maxPairs;

      long settingsVa = this.va();
      setMaxInFlightBodyPairs(settingsVa, maxPairs);
   }

   public void setMaxPenetrationDistance(float distance) {
      assert distance >= 0.0F : distance;

      long settingsVa = this.va();
      setMaxPenetrationDistance(settingsVa, distance);
   }

   public void setMinVelocityForRestitution(float speed) {
      assert speed >= 0.0F : speed;

      long settingsVa = this.va();
      setMinVelocityForRestitution(settingsVa, speed);
   }

   public void setNumPositionSteps(int numSteps) {
      long settingsVa = this.va();
      setNumPositionSteps(settingsVa, numSteps);
   }

   public void setNumVelocitySteps(int numSteps) {
      long settingsVa = this.va();
      setNumVelocitySteps(settingsVa, numSteps);
   }

   public void setPenetrationSlop(float slop) {
      long settingsVa = this.va();
      setPenetrationSlop(settingsVa, slop);
   }

   public void setPointVelocitySleepThreshold(float speed) {
      assert speed >= 0.0F : speed;

      long settingsVa = this.va();
      setPointVelocitySleepThreshold(settingsVa, speed);
   }

   public void setSpeculativeContactDistance(float distance) {
      assert distance >= 0.0F : distance;

      long settingsVa = this.va();
      setSpeculativeContactDistance(settingsVa, distance);
   }

   public void setStepListenerBatchesPerJob(int numBatches) {
      assert numBatches > 0 : numBatches;

      long settingsVa = this.va();
      setStepListenerBatchesPerJob(settingsVa, numBatches);
   }

   public void setStepListenersBatchSize(int numListeners) {
      assert numListeners > 0 : numListeners;

      long settingsVa = this.va();
      setStepListenersBatchSize(settingsVa, numListeners);
   }

   public void setTimeBeforeSleep(float interval) {
      assert interval >= 0.0F : interval;

      long settingsVa = this.va();
      setTimeBeforeSleep(settingsVa, interval);
   }

   public void setUseBodyPairContactCache(boolean enable) {
      long settingsVa = this.va();
      setUseBodyPairContactCache(settingsVa, enable);
   }

   public void setUseLargeIslandSplitter(boolean setting) {
      long settingsVa = this.va();
      setUseLargeIslandSplitter(settingsVa, setting);
   }

   public void setUseManifoldReduction(boolean setting) {
      long settingsVa = this.va();
      setUseManifoldReduction(settingsVa, setting);
   }

   @Override
   public boolean getAllowSleeping() {
      long settingsVa = this.va();
      return getAllowSleeping(settingsVa);
   }

   @Override
   public float getBaumgarte() {
      long settingsVa = this.va();
      float result = getBaumgarte(settingsVa);

      assert result >= 0.0F && result <= 1.0F : result;

      return result;
   }

   @Override
   public float getBodyPairCacheCosMaxDeltaRotationDiv2() {
      long settingsVa = this.va();
      float result = getBodyPairCacheCosMaxDeltaRotationDiv2(settingsVa);

      assert result >= 0.0F && result <= 1.0F : result;

      return result;
   }

   @Override
   public float getBodyPairCacheMaxDeltaPositionSq() {
      long settingsVa = this.va();
      float result = getBodyPairCacheMaxDeltaPositionSq(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public boolean getCheckActiveEdges() {
      long settingsVa = this.va();
      return getCheckActiveEdges(settingsVa);
   }

   @Override
   public boolean getConstraintWarmStart() {
      long settingsVa = this.va();
      return getConstraintWarmStart(settingsVa);
   }

   @Override
   public float getContactNormalCosMaxDeltaRotation() {
      long settingsVa = this.va();
      float result = getContactNormalCosMaxDeltaRotation(settingsVa);

      assert result >= -1.0F && result <= 1.0F : result;

      return result;
   }

   @Override
   public float getContactPointPreserveLambdaMaxDistSq() {
      long settingsVa = this.va();
      float result = getContactPointPreserveLambdaMaxDistSq(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public float getInternalEdgeRemovalVertexToleranceSq() {
      long settingsVa = this.va();
      return getInternalEdgeRemovalVertexToleranceSq(settingsVa);
   }

   @Override
   public float getLinearCastMaxPenetration() {
      long settingsVa = this.va();
      float result = getLinearCastMaxPenetration(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public float getLinearCastThreshold() {
      long settingsVa = this.va();
      float result = getLinearCastThreshold(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public float getManifoldTolerance() {
      long settingsVa = this.va();
      float result = getManifoldTolerance(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public int getMaxInFlightBodyPairs() {
      long settingsVa = this.va();
      int result = getMaxInFlightBodyPairs(settingsVa);

      assert result >= 0 : result;

      return result;
   }

   @Override
   public float getMaxPenetrationDistance() {
      long settingsVa = this.va();
      float result = getMaxPenetrationDistance(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public float getMinVelocityForRestitution() {
      long settingsVa = this.va();
      float result = getMinVelocityForRestitution(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public int getNumPositionSteps() {
      long settingsVa = this.va();
      int result = getNumPositionSteps(settingsVa);

      assert result >= 0 : result;

      return result;
   }

   @Override
   public int getNumVelocitySteps() {
      long settingsVa = this.va();
      int result = getNumVelocitySteps(settingsVa);

      assert result >= 0 : result;

      return result;
   }

   @Override
   public float getPenetrationSlop() {
      long settingsVa = this.va();
      return getPenetrationSlop(settingsVa);
   }

   @Override
   public float getPointVelocitySleepThreshold() {
      long settingsVa = this.va();
      float result = getPointVelocitySleepThreshold(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public float getSpeculativeContactDistance() {
      long settingsVa = this.va();
      float result = getSpeculativeContactDistance(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public int getStepListenerBatchesPerJob() {
      long settingsVa = this.va();
      int result = getStepListenerBatchesPerJob(settingsVa);

      assert result > 0 : result;

      return result;
   }

   @Override
   public int getStepListenersBatchSize() {
      long settingsVa = this.va();
      int result = getStepListenersBatchSize(settingsVa);

      assert result > 0 : result;

      return result;
   }

   @Override
   public float getTimeBeforeSleep() {
      long settingsVa = this.va();
      float result = getTimeBeforeSleep(settingsVa);

      assert result >= 0.0F : result;

      return result;
   }

   @Override
   public boolean getUseBodyPairContactCache() {
      long settingsVa = this.va();
      return getUseBodyPairContactCache(settingsVa);
   }

   @Override
   public boolean getUseLargeIslandSplitter() {
      long settingsVa = this.va();
      return getUseLargeIslandSplitter(settingsVa);
   }

   @Override
   public boolean getUseManifoldReduction() {
      long settingsVa = this.va();
      return getUseManifoldReduction(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native boolean getAllowSleeping(long var0);

   private static native float getBaumgarte(long var0);

   private static native float getBodyPairCacheCosMaxDeltaRotationDiv2(long var0);

   private static native float getBodyPairCacheMaxDeltaPositionSq(long var0);

   private static native boolean getCheckActiveEdges(long var0);

   private static native boolean getConstraintWarmStart(long var0);

   private static native float getContactNormalCosMaxDeltaRotation(long var0);

   private static native float getContactPointPreserveLambdaMaxDistSq(long var0);

   private static native float getInternalEdgeRemovalVertexToleranceSq(long var0);

   private static native float getLinearCastMaxPenetration(long var0);

   private static native float getLinearCastThreshold(long var0);

   private static native float getManifoldTolerance(long var0);

   private static native int getMaxInFlightBodyPairs(long var0);

   private static native float getMaxPenetrationDistance(long var0);

   private static native float getMinVelocityForRestitution(long var0);

   private static native int getNumPositionSteps(long var0);

   private static native int getNumVelocitySteps(long var0);

   private static native float getPenetrationSlop(long var0);

   private static native float getPointVelocitySleepThreshold(long var0);

   private static native float getSpeculativeContactDistance(long var0);

   private static native int getStepListenerBatchesPerJob(long var0);

   private static native int getStepListenersBatchSize(long var0);

   private static native float getTimeBeforeSleep(long var0);

   private static native boolean getUseBodyPairContactCache(long var0);

   private static native boolean getUseLargeIslandSplitter(long var0);

   private static native boolean getUseManifoldReduction(long var0);

   private static native void setAllowSleeping(long var0, boolean var2);

   private static native void setBaumgarte(long var0, float var2);

   private static native void setBodyPairCacheCosMaxDeltaRotationDiv2(long var0, float var2);

   private static native void setBodyPairCacheMaxDeltaPositionSq(long var0, float var2);

   private static native void setCheckActiveEdges(long var0, boolean var2);

   private static native void setConstraintWarmStart(long var0, boolean var2);

   private static native void setContactNormalCosMaxDeltaRotation(long var0, float var2);

   private static native void setContactPointPreserveLambdaMaxDistSq(long var0, float var2);

   private static native void setInternalEdgeRemovalVertexToleranceSq(long var0, float var2);

   private static native void setLinearCastMaxPenetration(long var0, float var2);

   private static native void setLinearCastThreshold(long var0, float var2);

   private static native void setManifoldTolerance(long var0, float var2);

   private static native void setMaxInFlightBodyPairs(long var0, int var2);

   private static native void setMaxPenetrationDistance(long var0, float var2);

   private static native void setMinVelocityForRestitution(long var0, float var2);

   private static native void setNumPositionSteps(long var0, int var2);

   private static native void setNumVelocitySteps(long var0, int var2);

   private static native void setPenetrationSlop(long var0, float var2);

   private static native void setPointVelocitySleepThreshold(long var0, float var2);

   private static native void setSpeculativeContactDistance(long var0, float var2);

   private static native void setStepListenerBatchesPerJob(long var0, int var2);

   private static native void setStepListenersBatchSize(long var0, int var2);

   private static native void setTimeBeforeSleep(long var0, float var2);

   private static native void setUseBodyPairContactCache(long var0, boolean var2);

   private static native void setUseLargeIslandSplitter(long var0, boolean var2);

   private static native void setUseManifoldReduction(long var0, boolean var2);
}
