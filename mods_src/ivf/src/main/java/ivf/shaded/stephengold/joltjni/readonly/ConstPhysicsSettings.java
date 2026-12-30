package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstPhysicsSettings extends ConstJoltPhysicsObject {
   boolean getAllowSleeping();

   float getBaumgarte();

   float getBodyPairCacheCosMaxDeltaRotationDiv2();

   float getBodyPairCacheMaxDeltaPositionSq();

   boolean getCheckActiveEdges();

   boolean getConstraintWarmStart();

   float getContactNormalCosMaxDeltaRotation();

   float getContactPointPreserveLambdaMaxDistSq();

   float getInternalEdgeRemovalVertexToleranceSq();

   float getLinearCastMaxPenetration();

   float getLinearCastThreshold();

   float getManifoldTolerance();

   int getMaxInFlightBodyPairs();

   float getMaxPenetrationDistance();

   float getMinVelocityForRestitution();

   int getNumPositionSteps();

   int getNumVelocitySteps();

   float getPenetrationSlop();

   float getPointVelocitySleepThreshold();

   float getSpeculativeContactDistance();

   int getStepListenerBatchesPerJob();

   int getStepListenersBatchSize();

   float getTimeBeforeSleep();

   boolean getUseBodyPairContactCache();

   boolean getUseLargeIslandSplitter();

   boolean getUseManifoldReduction();
}
