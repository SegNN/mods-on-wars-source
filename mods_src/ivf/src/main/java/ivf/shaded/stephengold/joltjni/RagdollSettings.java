package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class RagdollSettings extends JoltPhysicsObject implements RefTarget {
   public RagdollSettings() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      this.setVirtualAddress(settingsVa, () -> RagdollSettingsRef.free(refVa));
   }

   RagdollSettings(long settingsVa) {
      long refVa = toRef(settingsVa);
      this.setVirtualAddress(settingsVa, () -> RagdollSettingsRef.free(refVa));
   }

   public RagdollSettings(RagdollSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      this.setVirtualAddress(copyVa, () -> RagdollSettingsRef.free(refVa));
   }

   public void addAdditionalConstraint(AdditionalConstraint constraint) {
      long settingsVa = this.va();
      long constraintVa = constraint.va();
      addAdditionalConstraint(settingsVa, constraintVa);
   }

   public void calculateBodyIndexToConstraintIndex() {
      long settingsVa = this.va();
      calculateBodyIndexToConstraintIndex(settingsVa);
   }

   public void calculateConstraintIndexToBodyIdxPair() {
      long settingsVa = this.va();
      calculateConstraintIndexToBodyIdxPair(settingsVa);
   }

   public void calculateConstraintPriorities() {
      this.calculateConstraintPriorities(0);
   }

   public void calculateConstraintPriorities(int basePriority) {
      long settingsVa = this.va();
      calculateConstraintPriorities(settingsVa, basePriority);
   }

   public Ragdoll createRagdoll(int groupId, long userData, PhysicsSystem physicsSystem) {
      long settingsVa = this.va();
      long systemVa = physicsSystem.va();
      long resultVa = createRagdoll(settingsVa, groupId, userData, systemVa);
      Ragdoll result;
      if (resultVa == 0L) {
         result = null;
      } else {
         result = new Ragdoll(resultVa, physicsSystem);
      }

      return result;
   }

   public void disableParentChildCollisions() {
      long settingsVa = this.va();
      disableParentChildCollisions(settingsVa);
   }

   public Part[] getParts() {
      long settingsVa = this.va();
      int numParts = getNumParts(settingsVa);
      Part[] result = new Part[numParts];

      for (int partIndex = 0; partIndex < numParts; partIndex++) {
         long partVa = getPart(settingsVa, partIndex);
         result[partIndex] = new Part(this, partVa);
      }

      return result;
   }

   public int getConstraintIndexForBodyIndex(int bodyIndex) {
      long settingsVa = this.va();
      return getConstraintIndexForBodyIndex(settingsVa, bodyIndex);
   }

   public Skeleton getSkeleton() {
      long settingsVa = this.va();
      long skeletonVa = getSkeleton(settingsVa);
      return new Skeleton(skeletonVa);
   }

   public void resizeParts(int numParts) {
      long settingsVa = this.va();
      resizeParts(settingsVa, numParts);
   }

   public void saveBinaryState(StreamOut stream, boolean saveShapes, boolean saveGroupFilter) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa, saveShapes, saveGroupFilter);
   }

   public void set(RagdollSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setSkeleton(Skeleton skeleton) {
      long settingsVa = this.va();
      long skeletonVa = skeleton.va();
      setSkeleton(settingsVa, skeletonVa);
   }

   public static RagdollResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new RagdollResult(resultVa, true);
   }

   public boolean stabilize() {
      long settingsVa = this.va();
      return stabilize(settingsVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public RagdollSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new RagdollSettingsRef(refVa, this);
   }

   static native void addAdditionalConstraint(long var0, long var2);

   private static native void assign(long var0, long var2);

   static native void calculateConstraintPriorities(long var0, int var2);

   static native void calculateBodyIndexToConstraintIndex(long var0);

   static native void calculateConstraintIndexToBodyIdxPair(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native long createRagdoll(long var0, int var2, long var3, long var5);

   static native void disableParentChildCollisions(long var0);

   static native int getConstraintIndexForBodyIndex(long var0, int var2);

   static native int getNumParts(long var0);

   static native long getPart(long var0, int var2);

   private static native int getRefCount(long var0);

   static native long getSkeleton(long var0);

   static native void resizeParts(long var0, int var2);

   static native void saveBinaryState(long var0, long var2, boolean var4, boolean var5);

   private static native void setEmbedded(long var0);

   static native void setSkeleton(long var0, long var2);

   static native long sRestoreFromBinaryState(long var0);

   static native boolean stabilize(long var0);

   private static native long toRef(long var0);
}
