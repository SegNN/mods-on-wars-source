package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBodyType;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterfaceLocking;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterfaceNoLock;
import ivf.shaded.stephengold.joltjni.readonly.ConstBroadPhaseLayerInterface;
import ivf.shaded.stephengold.joltjni.readonly.ConstBroadPhaseQuery;
import ivf.shaded.stephengold.joltjni.readonly.ConstConstraint;
import ivf.shaded.stephengold.joltjni.readonly.ConstNarrowPhaseQuery;
import ivf.shaded.stephengold.joltjni.readonly.ConstObjectLayerPairFilter;
import ivf.shaded.stephengold.joltjni.readonly.ConstObjectVsBroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSystem;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

public class PhysicsSystem extends NonCopyable implements ConstPhysicsSystem {
   private final BatchBodyInterface bodyInterface;
   private final BatchBodyInterface bodyInterfaceNoLock;
   private ConstBroadPhaseLayerInterface layerMap;
   private final ConstNarrowPhaseQuery narrowPhaseQuery;
   private final ConstNarrowPhaseQuery narrowQueryNoLock;
   private ConstObjectLayerPairFilter ovoFilter;
   private ConstObjectVsBroadPhaseLayerFilter ovbFilter;
   private ContactListener contactListener;
   private final Map<Long, PhysicsStepListener> stepListeners = new HashMap<>(16);
   private static final Map<Long, PhysicsSystem> va2ps = new HashMap<>(32);
   private SimShapeFilter simShapeFilter;
   private SoftBodyContactListener softContactListener;

   public PhysicsSystem() {
      long systemVa = createDefault();
      this.setVirtualAddressAsOwner(systemVa);
      va2ps.put(systemVa, this);
      long lockingVa = getBodyInterface(systemVa);
      this.bodyInterface = new BatchBodyInterface(this, lockingVa);
      long noLockVa = getBodyInterfaceNoLock(systemVa);
      this.bodyInterfaceNoLock = new BatchBodyInterface(this, noLockVa);
      lockingVa = getNarrowPhaseQuery(systemVa);
      this.narrowPhaseQuery = new NarrowPhaseQuery(this, lockingVa);
      noLockVa = getNarrowPhaseQueryNoLock(systemVa);
      this.narrowQueryNoLock = new NarrowPhaseQuery(this, noLockVa);
   }

   public void addConstraint(Constraint constraint) {
      long systemVa = this.va();
      long constraintVa = constraint.va();
      addConstraint(systemVa, constraintVa);
   }

   public void addConstraint(TwoBodyConstraintRef constraintRef) {
      long systemVa = this.va();
      long constraintVa = constraintRef.targetVa();
      addConstraint(systemVa, constraintVa);
   }

   public void addConstraint(VehicleConstraintRef constraintRef) {
      long systemVa = this.va();
      long constraintVa = constraintRef.targetVa();
      addConstraint(systemVa, constraintVa);
   }

   public void addStepListener(PhysicsStepListener listener) {
      long systemVa = this.va();
      long listenerVa = listener.targetVa();
      this.stepListeners.put(listenerVa, listener);
      addStepListener(systemVa, listenerVa);
   }

   public static native int cMaxContactConstraintsLimit();

   public int destroyAllBodies() {
      long systemVa = this.va();
      return destroyAllBodies(systemVa);
   }

   public void drawBodies(BodyManagerDrawSettings settings, DebugRenderer renderer) {
      long systemVa = this.va();
      long settingsVa = settings.va();
      long rendererVa = renderer.va();
      drawBodies(systemVa, settingsVa, rendererVa);
   }

   public void drawConstraints(DebugRenderer renderer) {
      long systemVa = this.va();
      long rendererVa = renderer.va();
      drawConstraints(systemVa, rendererVa);
   }

   public void drawConstraintLimits(DebugRenderer renderer) {
      long systemVa = this.va();
      long rendererVa = renderer.va();
      drawConstraintLimits(systemVa, rendererVa);
   }

   public void drawConstraintReferenceFrame(DebugRenderer renderer) {
      long systemVa = this.va();
      long rendererVa = renderer.va();
      drawConstraintReferenceFrame(systemVa, rendererVa);
   }

   public static PhysicsSystem find(long systemVa) {
      return va2ps.get(systemVa);
   }

   public void forgetMe() {
      long systemVa = this.va();
      va2ps.remove(systemVa);
   }

   public BatchBodyInterface getBodyInterface() {
      assert this.bodyInterface != null;

      return this.bodyInterface;
   }

   public BatchBodyInterface getBodyInterfaceNoLock() {
      assert this.bodyInterfaceNoLock != null;

      return this.bodyInterfaceNoLock;
   }

   public ConstBroadPhaseLayerInterface getBroadPhaseLayerInterface() {
      return this.layerMap;
   }

   public PhysicsSystem init(
      int maxBodies,
      int numBodyMutexes,
      int maxBodyPairs,
      int maxContactConstraints,
      ConstBroadPhaseLayerInterface map,
      ConstObjectVsBroadPhaseLayerFilter ovbFilter,
      ConstObjectLayerPairFilter ovoFilter
   ) {
      this.layerMap = map;
      this.ovbFilter = ovbFilter;
      this.ovoFilter = ovoFilter;
      long systemVa = this.va();
      long mapVa = map.targetVa();
      long ovbFilterVa = ovbFilter.targetVa();
      long ovoFilterVa = ovoFilter.targetVa();
      init(systemVa, maxBodies, numBodyMutexes, maxBodyPairs, maxContactConstraints, mapVa, ovbFilterVa, ovoFilterVa);
      return this;
   }

   public void optimizeBroadPhase() {
      optimizeBroadPhase(this.va());
   }

   public int removeAllBodies() {
      long systemVa = this.va();
      return removeAllBodies(systemVa);
   }

   public int removeAllConstraints() {
      long systemVa = this.va();
      return removeAllConstraints(systemVa);
   }

   public void removeConstraint(Constraint constraint) {
      long systemVa = this.va();
      long constraintVa = constraint.va();
      removeConstraint(systemVa, constraintVa);
   }

   public void removeStepListener(PhysicsStepListener listener) {
      long systemVa = this.va();
      long listenerVa = listener.targetVa();
      this.stepListeners.remove(listenerVa, listener);
      removeStepListener(systemVa, listenerVa);
   }

   public boolean restoreState(StateRecorder recorder) {
      long systemVa = this.va();
      long recorderVa = recorder.va();
      return restoreState(systemVa, recorderVa);
   }

   public void setBodyActivationListener(BodyActivationListener listener) {
      long systemVa = this.va();
      long listenerVa = listener == null ? 0L : listener.va();
      setBodyActivationListener(systemVa, listenerVa);
   }

   public void setCombineFriction(CombineFunction function) {
      long systemVa = this.va();
      long functionVa = function.va();
      setCombineFriction(systemVa, functionVa);
   }

   public void setCombineRestitution(CombineFunction function) {
      long systemVa = this.va();
      long functionVa = function.va();
      setCombineRestitution(systemVa, functionVa);
   }

   public void setContactListener(ContactListener listener) {
      this.contactListener = listener;
      long systemVa = this.va();
      long listenerVa = listener == null ? 0L : listener.va();
      setContactListener(systemVa, listenerVa);
   }

   public void setGravity(float x, float y, float z) {
      long systemVa = this.va();
      setGravity(systemVa, x, y, z);
   }

   public void setGravity(Vec3Arg gravity) {
      long systemVa = this.va();
      float x = gravity.getX();
      float y = gravity.getY();
      float z = gravity.getZ();
      setGravity(systemVa, x, y, z);
   }

   public void setPhysicsSettings(ConstPhysicsSettings settings) {
      long systemVa = this.va();
      long settingsVa = settings.targetVa();
      setPhysicsSettings(systemVa, settingsVa);
   }

   public void setSimCollideBodyVsBody(SimCollideBodyVsBody bodyVsBody) {
      long systemVa = this.va();
      long colliderVa = bodyVsBody.va();
      setSimCollideBodyVsBody(systemVa, colliderVa);
   }

   public void setSimShapeFilter(SimShapeFilter shapeFilter) {
      this.simShapeFilter = shapeFilter;
      long systemVa = this.va();
      long filterVa = shapeFilter == null ? 0L : shapeFilter.va();
      setSimShapeFilter(systemVa, filterVa);
   }

   public void setSoftBodyContactListener(SoftBodyContactListener listener) {
      this.softContactListener = listener;
      long systemVa = this.va();
      long listenerVa = listener == null ? 0L : listener.va();
      setSoftBodyContactListener(systemVa, listenerVa);
   }

   public int update(float deltaTime, int collisionSteps, TempAllocator tempAllocator, JobSystem jobSystem) {
      long physicsSystemVa = this.va();
      long allocatorVa = tempAllocator.va();
      long jobSystemVa = jobSystem.va();
      return update(physicsSystemVa, deltaTime, collisionSteps, allocatorVa, jobSystemVa);
   }

   final void setVirtualAddressAsOwner(long systemVa) {
      Runnable freeingAction = () -> free(systemVa);
      this.setVirtualAddress(systemVa, freeingAction);
   }

   @Override
   public boolean containsConstraint(ConstConstraint constraint) {
      long systemVa = this.va();
      long constraintVa = constraint.targetVa();
      return containsConstraint(systemVa, constraintVa);
   }

   @Override
   public void getActiveBodies(EBodyType bodyType, BodyIdVector storeResult) {
      long systemVa = this.va();
      int ordinal = bodyType.ordinal();
      long vectorVa = storeResult.va();
      getActiveBodies(systemVa, ordinal, vectorVa);
   }

   @Override
   public void getBodies(BodyIdVector storeResult) {
      long systemVa = this.va();
      long resultVa = storeResult.va();
      getBodies(systemVa, resultVa);
   }

   @Override
   public BodyActivationListener getBodyActivationListener() {
      long systemVa = this.va();
      long listenerVa = getBodyActivationListener(systemVa);
      BodyActivationListener result;
      if (listenerVa == 0L) {
         result = null;
      } else {
         result = new BodyActivationListener(listenerVa);
      }

      return result;
   }

   @Override
   public ConstBodyLockInterfaceLocking getBodyLockInterface() {
      long systemVa = this.va();
      long interfaceVa = getBodyLockInterface(systemVa);
      return new BodyLockInterfaceLocking(this, interfaceVa);
   }

   @Override
   public ConstBodyLockInterfaceNoLock getBodyLockInterfaceNoLock() {
      long systemVa = this.va();
      long interfaceVa = getBodyLockInterfaceNoLock(systemVa);
      return new BodyLockInterfaceNoLock(this, interfaceVa);
   }

   @Override
   public AaBox getBounds() {
      long systemVa = this.va();
      long boxVa = getBounds(systemVa);
      return new AaBox(boxVa, true);
   }

   @Override
   public ConstBroadPhaseQuery getBroadPhaseQuery() {
      long systemVa = this.va();
      long broadVa = getBroadPhaseQuery(systemVa);
      BroadPhaseQuery result;
      if (broadVa == 0L) {
         result = null;
      } else {
         result = new BroadPhaseQuery(this, broadVa);
      }

      return result;
   }

   @Override
   public CombineFunction getCombineFriction() {
      long systemVa = this.va();
      long functionVa = getCombineFriction(systemVa);
      return new CombineFunction(functionVa);
   }

   @Override
   public CombineFunction getCombineRestitution() {
      long systemVa = this.va();
      long functionVa = getCombineRestitution(systemVa);
      return new CombineFunction(functionVa);
   }

   @Override
   public Constraints getConstraints() {
      long systemVa = this.va();
      long resultVa = getConstraints(systemVa);
      return new Constraints(resultVa, true);
   }

   @Override
   public ContactListener getContactListener() {
      return this.contactListener;
   }

   @Override
   public DefaultBroadPhaseLayerFilter getDefaultBroadPhaseLayerFilter(int objectLayer) {
      return new DefaultBroadPhaseLayerFilter(this.ovbFilter, objectLayer);
   }

   @Override
   public DefaultObjectLayerFilter getDefaultLayerFilter(int objectLayer) {
      return new DefaultObjectLayerFilter(this.ovoFilter, objectLayer);
   }

   @Override
   public Vec3 getGravity() {
      long systemVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGravity(systemVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public int getMaxBodies() {
      long systemVa = this.va();
      return getMaxBodies(systemVa);
   }

   @Override
   public ConstNarrowPhaseQuery getNarrowPhaseQuery() {
      return this.narrowPhaseQuery;
   }

   @Override
   public ConstNarrowPhaseQuery getNarrowPhaseQueryNoLock() {
      return this.narrowQueryNoLock;
   }

   @Override
   public int getNumActiveBodies(EBodyType bodyType) {
      long systemVa = this.va();
      int typeOrdinal = bodyType.ordinal();
      return getNumActiveBodies(systemVa, typeOrdinal);
   }

   @Override
   public int getNumBodies() {
      long systemVa = this.va();
      return getNumBodies(systemVa);
   }

   @Override
   public ConstObjectLayerPairFilter getObjectLayerPairFilter() {
      return this.ovoFilter;
   }

   @Override
   public ConstObjectVsBroadPhaseLayerFilter getObjectVsBroadPhaseLayerFilter() {
      return this.ovbFilter;
   }

   @Override
   public PhysicsSettings getPhysicsSettings() {
      long systemVa = this.va();
      long settingsVa = getPhysicsSettings(systemVa);
      return new PhysicsSettings(settingsVa, true);
   }

   @Override
   public SoftBodyContactListener getSoftBodyContactListener() {
      return this.softContactListener;
   }

   @Override
   public void saveState(StateRecorder recorder) {
      this.saveState(recorder, 15);
   }

   @Override
   public void saveState(StateRecorder recorder, int bitmask) {
      this.saveState(recorder, bitmask, null);
   }

   @Override
   public void saveState(StateRecorder recorder, int bitmask, StateRecorderFilter filter) {
      long systemVa = this.va();
      long recorderVa = recorder.va();
      long filterVa = filter == null ? 0L : filter.va();
      saveState(systemVa, recorderVa, bitmask, filterVa);
   }

   private static native void addConstraint(long var0, long var2);

   private static native void addStepListener(long var0, long var2);

   private static native boolean containsConstraint(long var0, long var2);

   private static native long createDefault();

   private static native int destroyAllBodies(long var0);

   private static native void drawBodies(long var0, long var2, long var4);

   private static native void drawConstraints(long var0, long var2);

   private static native void drawConstraintLimits(long var0, long var2);

   private static native void drawConstraintReferenceFrame(long var0, long var2);

   private static native void free(long var0);

   private static native void getActiveBodies(long var0, int var2, long var3);

   private static native void getBodies(long var0, long var2);

   private static native long getBodyActivationListener(long var0);

   private static native long getBodyInterface(long var0);

   private static native long getBodyInterfaceNoLock(long var0);

   private static native long getBodyLockInterface(long var0);

   private static native long getBodyLockInterfaceNoLock(long var0);

   private static native long getBounds(long var0);

   private static native long getBroadPhaseQuery(long var0);

   private static native long getCombineFriction(long var0);

   private static native long getCombineRestitution(long var0);

   private static native long getConstraints(long var0);

   private static native void getGravity(long var0, FloatBuffer var2);

   private static native long getNarrowPhaseQuery(long var0);

   private static native long getNarrowPhaseQueryNoLock(long var0);

   private static native int getMaxBodies(long var0);

   private static native int getNumActiveBodies(long var0, int var2);

   private static native int getNumBodies(long var0);

   private static native long getPhysicsSettings(long var0);

   private static native void init(long var0, int var2, int var3, int var4, int var5, long var6, long var8, long var10);

   private static native void optimizeBroadPhase(long var0);

   private static native int removeAllBodies(long var0);

   private static native int removeAllConstraints(long var0);

   private static native void removeConstraint(long var0, long var2);

   private static native void removeStepListener(long var0, long var2);

   private static native boolean restoreState(long var0, long var2);

   private static native void saveState(long var0, long var2, int var4, long var5);

   private static native void setBodyActivationListener(long var0, long var2);

   private static native void setCombineFriction(long var0, long var2);

   private static native void setCombineRestitution(long var0, long var2);

   private static native void setContactListener(long var0, long var2);

   private static native void setGravity(long var0, float var2, float var3, float var4);

   private static native void setPhysicsSettings(long var0, long var2);

   private static native void setSimCollideBodyVsBody(long var0, long var2);

   private static native void setSimShapeFilter(long var0, long var2);

   private static native void setSoftBodyContactListener(long var0, long var2);

   private static native int update(long var0, float var2, int var3, long var4, long var6);
}
