package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBodyType;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import ivf.shaded.stephengold.joltjni.readonly.ConstAaBox;
import ivf.shaded.stephengold.joltjni.readonly.ConstBody;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstBroadPhaseLayerInterface;
import ivf.shaded.stephengold.joltjni.readonly.ConstCollisionGroup;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class Body extends NonCopyable implements ConstBody {
   public Body(JoltPhysicsObject container, long bodyVa) {
      super(container, bodyVa);

      assert container instanceof PhysicsSystem || container instanceof BodyManager;
   }

   public Body(long bodyVa) {
      this.setVirtualAddress(bodyVa);
   }

   public void addAngularImpulse(float x, float y, float z) {
      long bodyVa = this.va();
      addAngularImpulse(bodyVa, x, y, z);
   }

   public void addAngularImpulse(Vec3Arg impulse) {
      long bodyVa = this.va();
      float x = impulse.getX();
      float y = impulse.getY();
      float z = impulse.getZ();
      addAngularImpulse(bodyVa, x, y, z);
   }

   public void addForce(float fx, float fy, float fz) {
      long bodyVa = this.va();
      addForce(bodyVa, fx, fy, fz);
   }

   public void addForce(float fx, float fy, float fz, double locX, double locY, double locZ) {
      long bodyVa = this.va();
      addForce(bodyVa, fx, fy, fz, locX, locY, locZ);
   }

   public void addForce(Vec3Arg force) {
      long bodyVa = this.va();
      float fx = force.getX();
      float fy = force.getY();
      float fz = force.getZ();
      addForce(bodyVa, fx, fy, fz);
   }

   public void addForce(Vec3Arg force, RVec3Arg location) {
      long bodyVa = this.va();
      float fx = force.getX();
      float fy = force.getY();
      float fz = force.getZ();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      addForce(bodyVa, fx, fy, fz, locX, locY, locZ);
   }

   public void addImpulse(float jx, float jy, float jz) {
      long bodyVa = this.va();
      addImpulse(bodyVa, jx, jy, jz);
   }

   public void addImpulse(Vec3Arg impulse) {
      long bodyVa = this.va();
      float jx = impulse.getX();
      float jy = impulse.getY();
      float jz = impulse.getZ();
      addImpulse(bodyVa, jx, jy, jz);
   }

   public void addImpulse(Vec3Arg impulse, RVec3Arg location) {
      long bodyVa = this.va();
      float jx = impulse.getX();
      float jy = impulse.getY();
      float jz = impulse.getZ();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      addImpulse(bodyVa, jx, jy, jz, locX, locY, locZ);
   }

   public void addTorque(float x, float y, float z) {
      long bodyVa = this.va();
      addTorque(bodyVa, x, y, z);
   }

   public void addTorque(Vec3Arg torque) {
      long bodyVa = this.va();
      float x = torque.getX();
      float y = torque.getY();
      float z = torque.getZ();
      addTorque(bodyVa, x, y, z);
   }

   public void applyBodyCreationSettings(ConstBodyCreationSettings bcs, ConstBroadPhaseLayerInterface bpli) {
      long bodyVa = this.va();
      long bcsVa = bcs.targetVa();
      long bpliVa = bpli.targetVa();
      applyBodyCreationSettings(bodyVa, bcsVa, bpliVa);
   }

   public boolean applyBuoyancyImpulse(
      RVec3Arg surfacePosition,
      Vec3Arg surfaceNormal,
      float buoyancy,
      float linearDrag,
      float angularDrag,
      Vec3Arg fluidVelocity,
      Vec3Arg gravity,
      float deltaTime
   ) {
      long bodyVa = this.va();
      double surfaceX = surfacePosition.xx();
      double surfaceY = surfacePosition.yy();
      double surfaceZ = surfacePosition.zz();
      float nx = surfaceNormal.getX();
      float ny = surfaceNormal.getY();
      float nz = surfaceNormal.getZ();
      float vx = fluidVelocity.getX();
      float vy = fluidVelocity.getY();
      float vz = fluidVelocity.getZ();
      float gravityX = gravity.getX();
      float gravityY = gravity.getY();
      float gravityZ = gravity.getZ();
      return applyBuoyancyImpulse(
         bodyVa, surfaceX, surfaceY, surfaceZ, nx, ny, nz, buoyancy, linearDrag, angularDrag, vx, vy, vz, gravityX, gravityY, gravityZ, deltaTime
      );
   }

   public void applySoftBodyCreationSettings(ConstSoftBodyCreationSettings sbcs, ConstBroadPhaseLayerInterface bpli) {
      long bodyVa = this.va();
      long sbcsVa = sbcs.targetVa();
      long bpliVa = bpli.targetVa();
      applySoftBodyCreationSettings(bodyVa, sbcsVa, bpliVa);
   }

   public void moveKinematic(double xx, double yy, double zz, float qx, float qy, float qz, float qw, float deltaTime) {
      long bodyVa = this.va();
      moveKinematic(bodyVa, xx, yy, zz, qx, qy, qz, qw, deltaTime);
   }

   public void moveKinematic(RVec3Arg location, QuatArg orientation, float deltaTime) {
      long bodyVa = this.va();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      moveKinematic(bodyVa, xx, yy, zz, qx, qy, qz, qw, deltaTime);
   }

   public void resetSleepTimer() {
      long bodyVa = this.va();
      resetSleepTimer(bodyVa);
   }

   public void setAllowSleeping(boolean allow) {
      long bodyVa = this.va();
      setAllowSleeping(bodyVa, allow);
   }

   public void setAngularVelocity(float wx, float wy, float wz) {
      long bodyVa = this.va();
      setAngularVelocity(bodyVa, wx, wy, wz);
   }

   public void setAngularVelocity(Vec3Arg omega) {
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      this.setAngularVelocity(wx, wy, wz);
   }

   public void setAngularVelocityClamped(float wx, float wy, float wz) {
      long bodyVa = this.va();
      setAngularVelocityClamped(bodyVa, wx, wy, wz);
   }

   public void setAngularVelocityClamped(Vec3Arg omega) {
      long bodyVa = this.va();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setAngularVelocityClamped(bodyVa, wx, wy, wz);
   }

   public void setCollisionGroup(ConstCollisionGroup group) {
      long bodyVa = this.va();
      long groupVa = group.targetVa();
      setCollisionGroup(bodyVa, groupVa);
   }

   public void setEnhancedInternalEdgeRemoval(boolean enhance) {
      long bodySettingsVa = this.va();
      setEnhancedInternalEdgeRemoval(bodySettingsVa, enhance);
   }

   public void setFriction(float friction) {
      long bodyVa = this.va();
      setFriction(bodyVa, friction);
   }

   public void setIsSensor(boolean setting) {
      long bodyVa = this.va();
      setIsSensor(bodyVa, setting);
   }

   public void setLinearVelocity(float vx, float vy, float vz) {
      long bodyVa = this.va();
      setLinearVelocity(bodyVa, vx, vy, vz);
   }

   public void setLinearVelocity(Vec3Arg velocity) {
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      this.setLinearVelocity(vx, vy, vz);
   }

   public void setLinearVelocityClamped(float vx, float vy, float vz) {
      long bodyVa = this.va();
      setLinearVelocityClamped(bodyVa, vx, vy, vz);
   }

   public void setLinearVelocityClamped(Vec3Arg velocity) {
      long bodyVa = this.va();
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      setLinearVelocityClamped(bodyVa, vx, vy, vz);
   }

   public void setMotionType(EMotionType motionType) {
      long bodyVa = this.va();
      if (motionType != EMotionType.Static && getMotionPropertiesUnchecked(bodyVa) == 0L) {
         throw new IllegalStateException("The body lacks motion properties.");
      } else {
         int ordinal = motionType.ordinal();
         setMotionType(bodyVa, ordinal);
      }
   }

   public void setPositionAndRotationInternal(double locX, double locY, double locZ, float qx, float qy, float qz, float qw, boolean resetSleepTimer) {
      long bodyVa = this.va();
      setPositionAndRotationInternal(bodyVa, locX, locY, locZ, qx, qy, qz, qw, resetSleepTimer);
   }

   public void setPositionAndRotationInternal(RVec3Arg location, QuatArg orientation) {
      this.setPositionAndRotationInternal(location, orientation, true);
   }

   public void setPositionAndRotationInternal(RVec3Arg location, QuatArg orientation, boolean resetSleepTimer) {
      long bodyVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setPositionAndRotationInternal(bodyVa, locX, locY, locZ, qx, qy, qz, qw, resetSleepTimer);
   }

   public void setRestitution(float restitution) {
      long bodyVa = this.va();
      setRestitution(bodyVa, restitution);
   }

   public void setUserData(long value) {
      long bodyVa = this.va();
      setUserData(bodyVa, value);
   }

   public static Body sFixedToWorld() {
      long bodyVa = createFixedToWorld();
      return new Body(bodyVa);
   }

   @Override
   public boolean canBeKinematicOrDynamic() {
      long bodyVa = this.va();
      return canBeKinematicOrDynamic(bodyVa);
   }

   @Override
   public Vec3 getAccumulatedForce() {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAccumulatedForce(bodyVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getAccumulatedForce(Vec3 storeResult) {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAccumulatedForce(bodyVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getAccumulatedTorque() {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAccumulatedTorque(bodyVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getAccumulatedTorque(Vec3 storeResult) {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAccumulatedTorque(bodyVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public boolean getAllowSleeping() {
      long bodyVa = this.va();
      return getAllowSleeping(bodyVa);
   }

   @Override
   public Vec3 getAngularVelocity() {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(bodyVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getAngularVelocity(Vec3 storeResult) {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(bodyVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public BodyCreationSettings getBodyCreationSettings() {
      long bodyVa = this.va();

      assert isRigidBody(bodyVa) : "not a rigid body";

      long bodySettingsVa = getBodyCreationSettings(bodyVa);
      return new BodyCreationSettings(bodySettingsVa, true);
   }

   @Override
   public EBodyType getBodyType() {
      long bodyVa = this.va();
      int ordinal = getBodyType(bodyVa);
      return EBodyType.values()[ordinal];
   }

   @Override
   public int getBroadPhaseLayer() {
      long bodyVa = this.va();
      return getBroadPhaseLayer(bodyVa);
   }

   @Override
   public RVec3 getCenterOfMassPosition() {
      long bodyVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getCenterOfMassPositionToBuf(bodyVa, storeDoubles);
      RVec3 result = new RVec3(storeDoubles);

      assert Double.isFinite(result.xx()) : "xx = " + result.xx();

      assert Double.isFinite(result.yy()) : "yy = " + result.yy();

      assert Double.isFinite(result.zz()) : "zz = " + result.zz();

      return result;
   }

   @Override
   public void getCenterOfMassPosition(DoubleBuffer storeResult) {
      long bodyVa = this.va();
      getCenterOfMassPositionToBuf(bodyVa, storeResult);
   }

   @Override
   public void getCenterOfMassPosition(RVec3 storeLocation) {
      long bodyVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getCenterOfMassPositionToBuf(bodyVa, storeDoubles);
      storeLocation.set(storeDoubles);

      assert Double.isFinite(storeLocation.xx()) : "xx = " + storeLocation.xx();

      assert Double.isFinite(storeLocation.yy()) : "yy = " + storeLocation.yy();

      assert Double.isFinite(storeLocation.zz()) : "zz = " + storeLocation.zz();
   }

   @Override
   public RMat44 getCenterOfMassTransform() {
      long bodyVa = this.va();
      long matrixVa = getCenterOfMassTransform(bodyVa);
      return new RMat44(matrixVa, true);
   }

   public CollisionGroup getCollisionGroup() {
      long bodyVa = this.va();
      long groupVa = getCollisionGroup(bodyVa);
      JoltPhysicsObject container = this.getContainingObject();
      return new CollisionGroup(container, groupVa);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long bodySettingsVa = this.va();
      return getEnhancedInternalEdgeRemoval(bodySettingsVa);
   }

   @Override
   public float getFriction() {
      long bodyVa = this.va();
      return getFriction(bodyVa);
   }

   @Override
   public int getId() {
      long bodyVa = this.va();
      return getId(bodyVa);
   }

   @Override
   public RMat44 getInverseCenterOfMassTransform() {
      long bodyVa = this.va();
      long matrixVa = getInverseCenterOfMassTransform(bodyVa);
      return new RMat44(matrixVa, true);
   }

   @Override
   public Vec3 getLinearVelocity() {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(bodyVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(bodyVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public MotionProperties getMotionProperties() {
      long bodyVa = this.va();
      MotionProperties result;
      if (isStatic(bodyVa)) {
         result = null;
      } else {
         long propertiesVa = getMotionProperties(bodyVa);
         JoltPhysicsObject container = this.getContainingObject();
         if (isSoftBody(bodyVa)) {
            result = new SoftBodyMotionProperties(container, propertiesVa);
         } else {
            result = new MotionProperties(container, propertiesVa);
         }
      }

      return result;
   }

   public MotionProperties getMotionPropertiesUnchecked() {
      long bodyVa = this.va();
      long propertiesVa = getMotionPropertiesUnchecked(bodyVa);
      JoltPhysicsObject container = this.getContainingObject();
      MotionProperties result;
      if (isSoftBody(bodyVa)) {
         result = new SoftBodyMotionProperties(container, propertiesVa);
      } else {
         result = new MotionProperties(container, propertiesVa);
      }

      return result;
   }

   @Override
   public EMotionType getMotionType() {
      long bodyVa = this.va();
      int ordinal = getMotionType(bodyVa);
      return EMotionType.values()[ordinal];
   }

   @Override
   public int getObjectLayer() {
      long bodyVa = this.va();
      return getObjectLayer(bodyVa);
   }

   @Override
   public RVec3 getPosition() {
      long bodyVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodyVa, storeDoubles);
      RVec3 result = new RVec3(storeDoubles);

      assert Double.isFinite(result.xx()) : "xx = " + result.xx();

      assert Double.isFinite(result.yy()) : "yy = " + result.yy();

      assert Double.isFinite(result.zz()) : "zz = " + result.zz();

      return result;
   }

   @Override
   public void getPosition(RVec3 storeResult) {
      long bodyVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodyVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public void getPositionAndRotation(RVec3 storeLocation, Quat storeOrientation) {
      long bodyVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(bodyVa, storeDoubles);
      getRotation(bodyVa, storeFloats);
      storeLocation.set(storeDoubles);
      storeOrientation.set(storeFloats);
   }

   @Override
   public float getRestitution() {
      long bodyVa = this.va();
      return getRestitution(bodyVa);
   }

   @Override
   public Quat getRotation() {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodyVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public void getRotation(Quat storeResult) {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodyVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public ConstShape getShape() {
      long bodyVa = this.va();
      long shapeVa = getShape(bodyVa);
      ConstShape result = Shape.newShape(shapeVa);
      return result;
   }

   @Override
   public void getShape(ShapeRefC storeRef) {
      long bodyVa = this.va();
      long refVa = storeRef.va();
      getShapeUpdate(bodyVa, refVa);
      storeRef.updatePtr();
   }

   @Override
   public SoftBodyCreationSettings getSoftBodyCreationSettings() {
      long bodyVa = this.va();

      assert isSoftBody(bodyVa) : "not a soft body";

      long settingsVa = getSoftBodyCreationSettings(bodyVa);
      return new SoftBodyCreationSettings(settingsVa, true);
   }

   @Override
   public TransformedShape getTransformedShape() {
      long bodyVa = this.va();
      long shapeVa = getTransformedShape(bodyVa);
      return new TransformedShape(shapeVa, true);
   }

   @Override
   public long getUserData() {
      long bodyVa = this.va();
      return getUserData(bodyVa);
   }

   @Override
   public ConstAaBox getWorldSpaceBounds() {
      long bodyVa = this.va();
      long boxVa = getWorldSpaceBounds(bodyVa);
      JoltPhysicsObject container = this.getContainingObject();
      ConstAaBox result = new AaBox(container, boxVa);
      return result;
   }

   @Override
   public Vec3 getWorldSpaceSurfaceNormal(int subShapeId, double xx, double yy, double zz) {
      Vec3 result = new Vec3();
      this.getWorldSpaceSurfaceNormal(subShapeId, xx, yy, zz, result);
      return result;
   }

   @Override
   public void getWorldSpaceSurfaceNormal(int subShapeId, double xx, double yy, double zz, Vec3 storeResult) {
      long bodyVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWorldSpaceSurfaceNormal(bodyVa, subShapeId, xx, yy, zz, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getWorldSpaceSurfaceNormal(int subShapeId, RVec3Arg location) {
      long bodyVa = this.va();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWorldSpaceSurfaceNormal(bodyVa, subShapeId, xx, yy, zz, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWorldSpaceSurfaceNormal(int subShapeId, RVec3Arg location, Vec3 storeResult) {
      this.getWorldSpaceSurfaceNormal(subShapeId, location.xx(), location.yy(), location.zz(), storeResult);
   }

   @Override
   public RMat44 getWorldTransform() {
      long bodyVa = this.va();
      long matrixVa = getWorldTransform(bodyVa);
      return new RMat44(matrixVa, true);
   }

   @Override
   public boolean isActive() {
      long bodyVa = this.va();
      return isActive(bodyVa);
   }

   @Override
   public boolean isDynamic() {
      long bodyVa = this.va();
      return isDynamic(bodyVa);
   }

   @Override
   public boolean isInBroadPhase() {
      long bodyVa = this.va();
      return isInBroadPhase(bodyVa);
   }

   @Override
   public boolean isKinematic() {
      long bodyVa = this.va();
      return isKinematic(bodyVa);
   }

   @Override
   public boolean isRigidBody() {
      long bodyVa = this.va();
      return isRigidBody(bodyVa);
   }

   @Override
   public boolean isSensor() {
      long bodyVa = this.va();
      return isSensor(bodyVa);
   }

   @Override
   public boolean isSoftBody() {
      long bodyVa = this.va();
      return isSoftBody(bodyVa);
   }

   @Override
   public boolean isStatic() {
      long bodyVa = this.va();
      return isStatic(bodyVa);
   }

   private static native void addAngularImpulse(long var0, float var2, float var3, float var4);

   private static native void addForce(long var0, float var2, float var3, float var4);

   private static native void addForce(long var0, float var2, float var3, float var4, double var5, double var7, double var9);

   private static native void addImpulse(long var0, float var2, float var3, float var4);

   private static native void addImpulse(long var0, float var2, float var3, float var4, double var5, double var7, double var9);

   private static native void addTorque(long var0, float var2, float var3, float var4);

   private static native void applyBodyCreationSettings(long var0, long var2, long var4);

   private static native boolean applyBuoyancyImpulse(
      long var0,
      double var2,
      double var4,
      double var6,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17,
      float var18,
      float var19,
      float var20
   );

   private static native void applySoftBodyCreationSettings(long var0, long var2, long var4);

   private static native boolean canBeKinematicOrDynamic(long var0);

   private static native long createFixedToWorld();

   private static native void getAccumulatedForce(long var0, FloatBuffer var2);

   private static native void getAccumulatedTorque(long var0, FloatBuffer var2);

   private static native boolean getAllowSleeping(long var0);

   private static native void getAngularVelocity(long var0, FloatBuffer var2);

   private static native long getBodyCreationSettings(long var0);

   private static native int getBodyType(long var0);

   private static native int getBroadPhaseLayer(long var0);

   private static native void getCenterOfMassPositionToBuf(long var0, DoubleBuffer var2);

   private static native long getCenterOfMassTransform(long var0);

   private static native long getCollisionGroup(long var0);

   private static native boolean getEnhancedInternalEdgeRemoval(long var0);

   private static native float getFriction(long var0);

   static native int getId(long var0);

   private static native long getInverseCenterOfMassTransform(long var0);

   private static native void getLinearVelocity(long var0, FloatBuffer var2);

   private static native long getMotionProperties(long var0);

   private static native long getMotionPropertiesUnchecked(long var0);

   private static native int getMotionType(long var0);

   private static native int getObjectLayer(long var0);

   private static native void getPosition(long var0, DoubleBuffer var2);

   private static native float getRestitution(long var0);

   private static native void getRotation(long var0, FloatBuffer var2);

   private static native long getShape(long var0);

   private static native void getShapeUpdate(long var0, long var2);

   private static native long getSoftBodyCreationSettings(long var0);

   private static native long getTransformedShape(long var0);

   private static native long getUserData(long var0);

   private static native long getWorldSpaceBounds(long var0);

   private static native void getWorldSpaceSurfaceNormal(long var0, int var2, double var3, double var5, double var7, FloatBuffer var9);

   private static native long getWorldTransform(long var0);

   private static native boolean isActive(long var0);

   private static native boolean isDynamic(long var0);

   private static native boolean isInBroadPhase(long var0);

   private static native boolean isKinematic(long var0);

   private static native boolean isRigidBody(long var0);

   private static native boolean isSensor(long var0);

   static native boolean isSoftBody(long var0);

   private static native boolean isStatic(long var0);

   private static native void moveKinematic(long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, float var12);

   private static native void resetSleepTimer(long var0);

   private static native void setAllowSleeping(long var0, boolean var2);

   private static native void setAngularVelocity(long var0, float var2, float var3, float var4);

   private static native void setAngularVelocityClamped(long var0, float var2, float var3, float var4);

   private static native void setCollisionGroup(long var0, long var2);

   private static native void setEnhancedInternalEdgeRemoval(long var0, boolean var2);

   private static native void setFriction(long var0, float var2);

   private static native void setIsSensor(long var0, boolean var2);

   private static native void setLinearVelocity(long var0, float var2, float var3, float var4);

   private static native void setLinearVelocityClamped(long var0, float var2, float var3, float var4);

   private static native void setMotionType(long var0, int var2);

   private static native void setPositionAndRotationInternal(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, boolean var12
   );

   private static native void setRestitution(long var0, float var2);

   private static native void setUserData(long var0, long var2);
}
