package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsScene;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSystem;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class PhysicsScene extends JoltPhysicsObject implements ConstPhysicsScene, RefTarget {
   public static final int cFixedToWorld = -1;

   public PhysicsScene() {
      long sceneVa = createDefault();
      long refVa = toRef(sceneVa);
      Runnable freeingAction = () -> PhysicsSceneRef.free(refVa);
      this.setVirtualAddress(sceneVa, freeingAction);
   }

   PhysicsScene(long sceneVa) {
      long refVa = toRef(sceneVa);
      Runnable freeingAction = () -> PhysicsSceneRef.free(refVa);
      this.setVirtualAddress(sceneVa, freeingAction);
   }

   public void addBody(ConstBodyCreationSettings body) {
      long sceneVa = this.va();
      long bodyVa = body.targetVa();
      addBody(sceneVa, bodyVa);
   }

   public void addConstraint(TwoBodyConstraintSettings constraint, int body1, int body2) {
      long sceneVa = this.va();
      long constraintVa = constraint.va();
      addConstraint(sceneVa, constraintVa, body1, body2);
   }

   public void addSoftBody(ConstSoftBodyCreationSettings softBody) {
      long sceneVa = this.va();
      long bodyVa = softBody.targetVa();
      addSoftBody(sceneVa, bodyVa);
   }

   public boolean createBodies(PhysicsSystem system) {
      long sceneVa = this.va();
      long systemVa = system.va();
      return createBodies(sceneVa, systemVa);
   }

   public boolean fixInvalidScales() {
      long sceneVa = this.va();
      return fixInvalidScales(sceneVa);
   }

   public void fromPhysicsSystem(ConstPhysicsSystem system) {
      long sceneVa = this.va();
      long systemVa = system.targetVa();
      fromPhysicsSystem(sceneVa, systemVa);
   }

   public static PhysicsSceneResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new PhysicsSceneResult(resultVa, true);
   }

   public BodyCreationSettings[] getBodies() {
      long sceneVa = this.va();
      int numBodies = getNumBodies(sceneVa);
      BodyCreationSettings[] result = new BodyCreationSettings[numBodies];

      for (int bodyIndex = 0; bodyIndex < numBodies; bodyIndex++) {
         long settingsVa = getBody(sceneVa, bodyIndex);
         result[bodyIndex] = new BodyCreationSettings(this, settingsVa);
      }

      return result;
   }

   public ConnectedConstraint[] getConstraints() {
      long sceneVa = this.va();
      int numConstraints = getNumConstraints(sceneVa);
      ConnectedConstraint[] result = new ConnectedConstraint[numConstraints];

      for (int constraintI = 0; constraintI < numConstraints; constraintI++) {
         long settingsVa = getConstraint(sceneVa, constraintI);
         result[constraintI] = new ConnectedConstraint(this, settingsVa);
      }

      return result;
   }

   @Override
   public int getNumBodies() {
      long sceneVa = this.va();
      return getNumBodies(sceneVa);
   }

   @Override
   public int getNumConstraints() {
      long sceneVa = this.va();
      return getNumConstraints(sceneVa);
   }

   @Override
   public int getNumSoftBodies() {
      long sceneVa = this.va();
      return getNumSoftBodies(sceneVa);
   }

   public SoftBodyCreationSettings[] getSoftBodies() {
      long sceneVa = this.va();
      int numBodies = getNumSoftBodies(sceneVa);
      SoftBodyCreationSettings[] result = new SoftBodyCreationSettings[numBodies];

      for (int sbIndex = 0; sbIndex < numBodies; sbIndex++) {
         long settingsVa = getSoftBody(sceneVa, sbIndex);
         result[sbIndex] = new SoftBodyCreationSettings(this, settingsVa);
      }

      return result;
   }

   @Override
   public void saveBinaryState(StreamOut stream, boolean saveShapes, boolean saveGroupFilter) {
      long sceneVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(sceneVa, streamVa, saveShapes, saveGroupFilter);
   }

   @Override
   public int getRefCount() {
      long sceneVa = this.va();
      return getRefCount(sceneVa);
   }

   @Override
   public void setEmbedded() {
      long sceneVa = this.va();
      setEmbedded(sceneVa);
   }

   public PhysicsSceneRef toRef() {
      long sceneVa = this.va();
      long refVa = toRef(sceneVa);
      return new PhysicsSceneRef(refVa, this);
   }

   static native void addBody(long var0, long var2);

   static native void addConstraint(long var0, long var2, int var4, int var5);

   static native void addSoftBody(long var0, long var2);

   static native boolean createBodies(long var0, long var2);

   private static native long createDefault();

   static native boolean fixInvalidScales(long var0);

   static native void fromPhysicsSystem(long var0, long var2);

   static native long getBody(long var0, int var2);

   static native long getConstraint(long var0, int var2);

   static native int getNumBodies(long var0);

   static native int getNumConstraints(long var0);

   static native int getNumSoftBodies(long var0);

   private static native int getRefCount(long var0);

   static native long getSoftBody(long var0, int var2);

   static native void saveBinaryState(long var0, long var2, boolean var4, boolean var5);

   private static native void setEmbedded(long var0);

   private static native long sRestoreFromBinaryState(long var0);

   private static native long toRef(long var0);
}
