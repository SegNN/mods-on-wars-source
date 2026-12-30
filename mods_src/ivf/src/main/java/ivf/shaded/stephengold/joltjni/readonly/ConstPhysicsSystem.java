package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.AaBox;
import ivf.shaded.stephengold.joltjni.BodyActivationListener;
import ivf.shaded.stephengold.joltjni.BodyIdVector;
import ivf.shaded.stephengold.joltjni.CombineFunction;
import ivf.shaded.stephengold.joltjni.Constraints;
import ivf.shaded.stephengold.joltjni.ContactListener;
import ivf.shaded.stephengold.joltjni.DefaultBroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.DefaultObjectLayerFilter;
import ivf.shaded.stephengold.joltjni.PhysicsSettings;
import ivf.shaded.stephengold.joltjni.SoftBodyContactListener;
import ivf.shaded.stephengold.joltjni.StateRecorder;
import ivf.shaded.stephengold.joltjni.StateRecorderFilter;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EBodyType;

public interface ConstPhysicsSystem extends ConstJoltPhysicsObject {
   boolean containsConstraint(ConstConstraint var1);

   void getActiveBodies(EBodyType var1, BodyIdVector var2);

   void getBodies(BodyIdVector var1);

   BodyActivationListener getBodyActivationListener();

   ConstBodyLockInterfaceLocking getBodyLockInterface();

   ConstBodyLockInterfaceNoLock getBodyLockInterfaceNoLock();

   AaBox getBounds();

   ConstBroadPhaseQuery getBroadPhaseQuery();

   CombineFunction getCombineFriction();

   CombineFunction getCombineRestitution();

   Constraints getConstraints();

   ContactListener getContactListener();

   DefaultBroadPhaseLayerFilter getDefaultBroadPhaseLayerFilter(int var1);

   DefaultObjectLayerFilter getDefaultLayerFilter(int var1);

   Vec3 getGravity();

   int getMaxBodies();

   ConstNarrowPhaseQuery getNarrowPhaseQuery();

   ConstNarrowPhaseQuery getNarrowPhaseQueryNoLock();

   int getNumActiveBodies(EBodyType var1);

   int getNumBodies();

   ConstObjectLayerPairFilter getObjectLayerPairFilter();

   ConstObjectVsBroadPhaseLayerFilter getObjectVsBroadPhaseLayerFilter();

   PhysicsSettings getPhysicsSettings();

   SoftBodyContactListener getSoftBodyContactListener();

   void saveState(StateRecorder var1);

   void saveState(StateRecorder var1, int var2);

   void saveState(StateRecorder var1, int var2, StateRecorderFilter var3);
}
