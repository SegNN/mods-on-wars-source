package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class RagdollSettingsRef extends Ref {
   public RagdollSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   RagdollSettingsRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   RagdollSettingsRef(long refVa, RagdollSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void addAdditionalConstraint(AdditionalConstraint constraint) {
      long settingsVa = this.targetVa();
      long constraintVa = constraint.va();
      RagdollSettings.addAdditionalConstraint(settingsVa, constraintVa);
   }

   public void calculateBodyIndexToConstraintIndex() {
      long settingsVa = this.targetVa();
      RagdollSettings.calculateBodyIndexToConstraintIndex(settingsVa);
   }

   public void calculateConstraintIndexToBodyIdxPair() {
      long settingsVa = this.targetVa();
      RagdollSettings.calculateConstraintIndexToBodyIdxPair(settingsVa);
   }

   public void calculateConstraintPriorities() {
      this.calculateConstraintPriorities(0);
   }

   public void calculateConstraintPriorities(int basePriority) {
      long settingsVa = this.targetVa();
      RagdollSettings.calculateConstraintPriorities(settingsVa, basePriority);
   }

   public Ragdoll createRagdoll(int groupId, long userData, PhysicsSystem physicsSystem) {
      long settingsVa = this.targetVa();
      long systemVa = physicsSystem.va();
      long resultVa = RagdollSettings.createRagdoll(settingsVa, groupId, userData, systemVa);
      Ragdoll result;
      if (resultVa == 0L) {
         result = null;
      } else {
         result = new Ragdoll(resultVa, physicsSystem);
      }

      return result;
   }

   public void disableParentChildCollisions() {
      long settingsVa = this.targetVa();
      RagdollSettings.disableParentChildCollisions(settingsVa);
   }

   public Part[] getParts() {
      long settingsVa = this.targetVa();
      int numParts = RagdollSettings.getNumParts(settingsVa);
      Part[] result = new Part[numParts];

      for (int partIndex = 0; partIndex < numParts; partIndex++) {
         long partVa = RagdollSettings.getPart(settingsVa, partIndex);
         result[partIndex] = new Part(this, partVa);
      }

      return result;
   }

   public int getConstraintIndexForBodyIndex(int bodyIndex) {
      long settingsVa = this.targetVa();
      return RagdollSettings.getConstraintIndexForBodyIndex(settingsVa, bodyIndex);
   }

   public Skeleton getSkeleton() {
      long settingsVa = this.targetVa();
      long skeletonVa = RagdollSettings.getSkeleton(settingsVa);
      return new Skeleton(skeletonVa);
   }

   public void resizeParts(int numParts) {
      long settingsVa = this.targetVa();
      RagdollSettings.resizeParts(settingsVa, numParts);
   }

   public void saveBinaryState(StreamOut stream, boolean saveShapes, boolean saveGroupFilter) {
      long settingsVa = this.targetVa();
      long streamVa = stream.va();
      RagdollSettings.saveBinaryState(settingsVa, streamVa, saveShapes, saveGroupFilter);
   }

   public void setSkeleton(Skeleton skeleton) {
      long settingsVa = this.targetVa();
      long skeletonVa = skeleton.va();
      RagdollSettings.setSkeleton(settingsVa, skeletonVa);
   }

   public static RagdollResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.targetVa();
      long resultVa = RagdollSettings.sRestoreFromBinaryState(streamVa);
      return new RagdollResult(resultVa, true);
   }

   public boolean stabilize() {
      long settingsVa = this.targetVa();
      return RagdollSettings.stabilize(settingsVa);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new RagdollSettings(targetVa);
      }
   }

   public RagdollSettings getPtr() {
      return (RagdollSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public RagdollSettingsRef toRef() {
      RagdollSettingsRef result;
      if (this.ptr == null) {
         result = new RagdollSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         RagdollSettings settings = (RagdollSettings)this.ptr;
         result = new RagdollSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
