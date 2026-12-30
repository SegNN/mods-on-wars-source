package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.template.Ref;

public final class PhysicsSceneRef extends Ref {
   public PhysicsSceneRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   PhysicsSceneRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   PhysicsSceneRef(long refVa, PhysicsScene scene) {
      assert scene != null;

      this.ptr = scene;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void addBody(ConstBodyCreationSettings body) {
      long sceneVa = this.targetVa();
      long bodyVa = body.targetVa();
      PhysicsScene.addBody(sceneVa, bodyVa);
   }

   public void addConstraint(TwoBodyConstraintSettings constraint, int body1, int body2) {
      long sceneVa = this.targetVa();
      long constraintVa = constraint.va();
      PhysicsScene.addConstraint(sceneVa, constraintVa, body1, body2);
   }

   public void addSoftBody(SoftBodyCreationSettings softBody) {
      long sceneVa = this.targetVa();
      long bodyVa = softBody.va();
      PhysicsScene.addSoftBody(sceneVa, bodyVa);
   }

   public boolean createBodies(PhysicsSystem system) {
      long sceneVa = this.targetVa();
      long systemVa = system.va();
      return PhysicsScene.createBodies(sceneVa, systemVa);
   }

   public boolean fixInvalidScales() {
      long sceneVa = this.targetVa();
      return PhysicsScene.fixInvalidScales(sceneVa);
   }

   public void fromPhysicsSystem(PhysicsSystem system) {
      long sceneVa = this.targetVa();
      long systemVa = system.va();
      PhysicsScene.fromPhysicsSystem(sceneVa, systemVa);
   }

   public BodyCreationSettings[] getBodies() {
      long sceneVa = this.targetVa();
      int numBodies = PhysicsScene.getNumBodies(sceneVa);
      BodyCreationSettings[] result = new BodyCreationSettings[numBodies];

      for (int bodyIndex = 0; bodyIndex < numBodies; bodyIndex++) {
         long settingsVa = PhysicsScene.getBody(sceneVa, bodyIndex);
         result[bodyIndex] = new BodyCreationSettings(this, settingsVa);
      }

      return result;
   }

   public SoftBodyCreationSettings[] getSoftBodies() {
      long sceneVa = this.targetVa();
      int numBodies = PhysicsScene.getNumSoftBodies(sceneVa);
      SoftBodyCreationSettings[] result = new SoftBodyCreationSettings[numBodies];

      for (int sbIndex = 0; sbIndex < numBodies; sbIndex++) {
         long settingsVa = PhysicsScene.getSoftBody(sceneVa, sbIndex);
         result[sbIndex] = new SoftBodyCreationSettings(this, settingsVa);
      }

      return result;
   }

   public void saveBinaryState(StreamOut stream, boolean saveShapes, boolean saveGroupFilter) {
      long sceneVa = this.targetVa();
      long streamVa = stream.va();
      PhysicsScene.saveBinaryState(sceneVa, streamVa, saveShapes, saveGroupFilter);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new PhysicsScene(targetVa);
      }
   }

   public PhysicsScene getPtr() {
      return (PhysicsScene)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      return getPtr(refVa);
   }

   public PhysicsSceneRef toRef() {
      PhysicsSceneRef result;
      if (this.ptr == null) {
         result = new PhysicsSceneRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         PhysicsScene scene = (PhysicsScene)this.ptr;
         result = new PhysicsSceneRef(copyVa, scene);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
