package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.enumerate.EBodyType;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionQuality;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import ivf.shaded.stephengold.joltjni.readonly.ConstAaBox;
import ivf.shaded.stephengold.joltjni.readonly.ConstBody;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyIdArray;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstTwoBodyConstraint;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class BodyInterface extends NonCopyable {
   BodyInterface(PhysicsSystem system, long bodyInterfaceVa) {
      super(system, bodyInterfaceVa);
   }

   public void activateBodies(ConstBodyIdArray bodyIds) {
      int numBodies = bodyIds.length();
      this.activateBodies(bodyIds, numBodies);
   }

   public void activateBodies(ConstBodyIdArray bodyIds, int numBodies) {
      long bodyInterfaceVa = this.va();
      long idArrayVa = bodyIds.targetVa();
      activateBodies(bodyInterfaceVa, idArrayVa, numBodies);
   }

   public void activateBodiesInAaBox(ConstAaBox box, BroadPhaseLayerFilter bplFilter, ObjectLayerFilter olFilter) {
      long bodyInterfaceVa = this.va();
      long boxVa = box.targetVa();
      long bplFilterVa = bplFilter.va();
      long olFilterVa = olFilter.va();
      activateBodiesInAaBox(bodyInterfaceVa, boxVa, bplFilterVa, olFilterVa);
   }

   public void activateBody(int bodyId) {
      long bodyInterfaceVa = this.va();

      assert isAdded(bodyInterfaceVa, bodyId) : "Add the body before attempting to activate it.";

      activateBody(bodyInterfaceVa, bodyId);
   }

   public void activateConstraint(ConstTwoBodyConstraint constraint) {
      long bodyInterfaceVa = this.va();
      long constraintVa = constraint.targetVa();
      activateConstraint(bodyInterfaceVa, constraintVa);
   }

   public void addAngularImpulse(int bodyId, float lx, float ly, float lz) {
      long bodyInterfaceVa = this.va();
      addAngularImpulse(bodyInterfaceVa, bodyId, lx, ly, lz);
   }

   public void addAngularImpulse(int bodyId, Vec3Arg angularImpulse) {
      long bodyInterfaceVa = this.va();
      float lx = angularImpulse.getX();
      float ly = angularImpulse.getY();
      float lz = angularImpulse.getZ();
      addAngularImpulse(bodyInterfaceVa, bodyId, lx, ly, lz);
   }

   public void addBodiesAbort(BodyIdArray bodyIds, long addState) {
      int numBodies = bodyIds.length();
      this.addBodiesAbort(bodyIds, numBodies, addState);
   }

   public void addBodiesAbort(BodyIdArray bodyIds, int numBodies, long addState) {
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.va();
      addBodiesAbort(bodyInterfaceVa, arrayVa, numBodies, addState);
   }

   public void addBodiesFinalize(BodyIdArray bodyIds, long addState, EActivation activation) {
      int numBodies = bodyIds.length();
      this.addBodiesFinalize(bodyIds, numBodies, addState, activation);
   }

   public void addBodiesFinalize(BodyIdArray bodyIds, int numBodies, long addState, EActivation activation) {
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.va();
      int activationOrdinal = activation.ordinal();
      addBodiesFinalize(bodyInterfaceVa, arrayVa, numBodies, addState, activationOrdinal);
   }

   public long addBodiesPrepare(BodyIdArray bodyIds) {
      int numBodies = bodyIds.length();
      return this.addBodiesPrepare(bodyIds, numBodies);
   }

   public long addBodiesPrepare(BodyIdArray bodyIds, int numBodies) {
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.va();
      return addBodiesPrepare(bodyInterfaceVa, arrayVa, numBodies);
   }

   public void addBody(ConstBody body, EActivation activation) {
      long bodyInterfaceVa = this.va();
      long bodyVa = body.targetVa();
      int bodyId = Body.getId(bodyVa);
      int activationOrdinal = activation.ordinal();
      addBody(bodyInterfaceVa, bodyId, activationOrdinal);
   }

   public void addBody(int bodyId, EActivation activation) {
      long bodyInterfaceVa = this.va();
      int activationOrdinal = activation.ordinal();
      addBody(bodyInterfaceVa, bodyId, activationOrdinal);
   }

   public void addForce(int bodyId, float fx, float fy, float fz) {
      long bodyInterfaceVa = this.va();
      addForce(bodyInterfaceVa, bodyId, fx, fy, fz);
   }

   public void addForce(int bodyId, float fx, float fy, float fz, double locX, double locY, double locZ) {
      long bodyInterfaceVa = this.va();
      addForce(bodyInterfaceVa, bodyId, fx, fy, fz, locX, locY, locZ);
   }

   public void addForce(int bodyId, Vec3Arg force) {
      long bodyInterfaceVa = this.va();
      float fx = force.getX();
      float fy = force.getY();
      float fz = force.getZ();
      addForce(bodyInterfaceVa, bodyId, fx, fy, fz);
   }

   public void addForce(int bodyId, Vec3Arg force, RVec3Arg location) {
      long bodyInterfaceVa = this.va();
      float fx = force.getX();
      float fy = force.getY();
      float fz = force.getZ();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      addForce(bodyInterfaceVa, bodyId, fx, fy, fz, locX, locY, locZ);
   }

   public void addImpulse(int bodyId, float jx, float jy, float jz) {
      long bodyInterfaceVa = this.va();
      addImpulse(bodyInterfaceVa, bodyId, jx, jy, jz);
   }

   public void addImpulse(int bodyId, float jx, float jy, float jz, double locX, double locY, double locZ) {
      long bodyInterfaceVa = this.va();
      addImpulse(bodyInterfaceVa, bodyId, jx, jy, jz, locX, locY, locZ);
   }

   public void addImpulse(int bodyId, Vec3Arg impulse) {
      long bodyInterfaceVa = this.va();
      float jx = impulse.getX();
      float jy = impulse.getY();
      float jz = impulse.getZ();
      addImpulse(bodyInterfaceVa, bodyId, jx, jy, jz);
   }

   public void addImpulse(int bodyId, Vec3Arg impulse, RVec3Arg location) {
      long bodyInterfaceVa = this.va();
      float jx = impulse.getX();
      float jy = impulse.getY();
      float jz = impulse.getZ();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      addImpulse(bodyInterfaceVa, bodyId, jx, jy, jz, locX, locY, locZ);
   }

   public void addTorque(int bodyId, float x, float y, float z) {
      long bodyInterfaceVa = this.va();
      addTorque(bodyInterfaceVa, bodyId, x, y, z);
   }

   public void addTorque(int bodyId, Vec3Arg torque) {
      long bodyInterfaceVa = this.va();
      float x = torque.getX();
      float y = torque.getY();
      float z = torque.getZ();
      addTorque(bodyInterfaceVa, bodyId, x, y, z);
   }

   public int createAndAddBody(ConstBodyCreationSettings settings, EActivation activationMode) {
      ConstBody body = this.createBody(settings);
      int result = body.getId();
      this.addBody(result, activationMode);
      return result;
   }

   public int createAndAddSoftBody(ConstSoftBodyCreationSettings settings, EActivation activationMode) {
      ConstBody body = this.createSoftBody(settings);
      int result = body.getId();
      this.addBody(result, activationMode);
      return result;
   }

   public Body createBody(ConstBodyCreationSettings settings) {
      PhysicsSystem system = this.getSystem();

      assert system.getMaxBodies() > 0 : "The PhysicsSystem appears to be uninitialized.";

      long bodyInterfaceVa = this.va();
      long settingsVa = settings.targetVa();
      long bodyVa = createBody(bodyInterfaceVa, settingsVa);
      if (bodyVa == 0L) {
         throw new IllegalStateException("ran out of bodies");
      } else {
         return new Body(system, bodyVa);
      }
   }

   public TwoBodyConstraint createConstraint(TwoBodyConstraintSettings settings, int rigidBody1Id, int rigidBody2Id) {
      long bodyInterfaceVa = this.va();
      long settingsVa = settings.va();

      assert getBodyType(bodyInterfaceVa, rigidBody1Id) == EBodyType.RigidBody.ordinal() : "body1 must be a rigid body.";

      assert getBodyType(bodyInterfaceVa, rigidBody2Id) == EBodyType.RigidBody.ordinal() : "body2 must be a rigid body.";

      long constraintVa = createConstraint(bodyInterfaceVa, settingsVa, rigidBody1Id, rigidBody2Id);
      return (TwoBodyConstraint)Constraint.newConstraint(constraintVa);
   }

   public Body createSoftBody(ConstSoftBodyCreationSettings settings) {
      long bodyInterfaceVa = this.va();
      long settingsVa = settings.targetVa();
      long bodyVa = createSoftBody(bodyInterfaceVa, settingsVa);
      if (bodyVa == 0L) {
         throw new IllegalStateException("ran out of bodies");
      } else {
         PhysicsSystem system = this.getSystem();
         return new Body(system, bodyVa);
      }
   }

   public void deactivateBodies(ConstBodyIdArray bodyIds) {
      int numBodies = bodyIds.length();
      this.deactivateBodies(bodyIds, numBodies);
   }

   public void deactivateBodies(ConstBodyIdArray bodyIds, int numBodies) {
      long bodyInterfaceVa = this.va();
      long idArrayVa = bodyIds.targetVa();
      deactivateBodies(bodyInterfaceVa, idArrayVa, numBodies);
   }

   public void deactivateBody(int bodyId) {
      long bodyInterfaceVa = this.va();
      deactivateBody(bodyInterfaceVa, bodyId);
   }

   public void destroyBodies(ConstBodyIdArray bodyIds) {
      int numBodies = bodyIds.length();
      this.destroyBodies(bodyIds, numBodies);
   }

   public void destroyBodies(ConstBodyIdArray bodyIds, int numBodies) {
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      destroyBodies(bodyInterfaceVa, arrayVa, numBodies);
   }

   public void destroyBody(int bodyId) {
      long bodyInterfaceVa = this.va();
      destroyBody(bodyInterfaceVa, bodyId);
   }

   public Vec3 getAngularVelocity(int bodyId) {
      long bodyInterfaceVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(bodyInterfaceVa, bodyId, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAngularVelocity(int bodyId, Vec3 storeVelocity) {
      long bodyInterfaceVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(bodyInterfaceVa, bodyId, storeFloats);
      storeVelocity.set(storeFloats);
   }

   public EBodyType getBodyType(int bodyId) {
      long bodyInterfaceVa = this.va();
      int ordinal = getBodyType(bodyInterfaceVa, bodyId);
      return EBodyType.values()[ordinal];
   }

   public RVec3 getCenterOfMassPosition(int bodyId) {
      long bodyInterfaceVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getCenterOfMassPosition(bodyInterfaceVa, bodyId, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public RMat44 getCenterOfMassTransform(int bodyId) {
      long bodyInterfaceVa = this.va();
      long matrixVa = getCenterOfMassTransform(bodyInterfaceVa, bodyId);
      return new RMat44(matrixVa, true);
   }

   public float getFriction(int bodyId) {
      long bodyInterfaceVa = this.va();
      return getFriction(bodyInterfaceVa, bodyId);
   }

   public float getGravityFactor(int bodyId) {
      long bodyInterfaceVa = this.va();
      return getGravityFactor(bodyInterfaceVa, bodyId);
   }

   public Vec3 getLinearVelocity(int bodyId) {
      long bodyInterfaceVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(bodyInterfaceVa, bodyId, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getLinearVelocity(int bodyId, Vec3 storeVelocity) {
      long bodyInterfaceVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(bodyInterfaceVa, bodyId, storeFloats);
      storeVelocity.set(storeFloats);
   }

   public Mat44 getInverseInertia(int bodyId) {
      long bodyInterfaceVa = this.va();
      long matrixVa = getInverseInertia(bodyInterfaceVa, bodyId);
      return new Mat44(matrixVa, true);
   }

   public EMotionQuality getMotionQuality(int bodyId) {
      long bodyInterfaceVa = this.va();
      int ordinal = getMotionQuality(bodyInterfaceVa, bodyId);
      return EMotionQuality.values()[ordinal];
   }

   public EMotionType getMotionType(int bodyId) {
      long bodyInterfaceVa = this.va();
      int ordinal = getMotionType(bodyInterfaceVa, bodyId);
      return EMotionType.values()[ordinal];
   }

   public int getObjectLayer(int bodyId) {
      long bodyInterfaceVa = this.va();
      return getObjectLayer(bodyInterfaceVa, bodyId);
   }

   public RVec3 getPosition(int bodyId) {
      long bodyInterfaceVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodyInterfaceVa, bodyId, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getPosition(int bodyId, RVec3 storeLocation) {
      long bodyInterfaceVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodyInterfaceVa, bodyId, storeDoubles);
      storeLocation.set(storeDoubles);
   }

   public void getPositionAndRotation(int bodyId, RVec3 storeLocation, Quat storeOrientation) {
      long bodyInterfaceVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPositionAndRotation(bodyInterfaceVa, bodyId, storeDoubles, storeFloats);
      storeLocation.set(storeDoubles);
      storeOrientation.set(storeFloats);
   }

   public float getRestitution(int bodyId) {
      long bodyInterfaceVa = this.va();
      return getRestitution(bodyInterfaceVa, bodyId);
   }

   public Quat getRotation(int bodyId) {
      long bodyInterfaceVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodyInterfaceVa, bodyId, storeFloats);
      return new Quat(storeFloats);
   }

   public void getRotation(int bodyId, Quat storeOrientation) {
      long bodyInterfaceVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodyInterfaceVa, bodyId, storeFloats);
      storeOrientation.set(storeFloats);
   }

   public ShapeRefC getShape(int bodyId) {
      long bodyInterfaceVa = this.va();
      long shapeRefVa = getShape(bodyInterfaceVa, bodyId);
      long targetVa = ShapeRef.getPtr(shapeRefVa);
      Shape shape = Shape.newShape(targetVa);
      return new ShapeRefC(shapeRefVa, shape);
   }

   public PhysicsSystem getSystem() {
      return (PhysicsSystem)this.getContainingObject();
   }

   public TransformedShape getTransformedShape(int bodyId) {
      long bodyInterfaceVa = this.va();
      long shapeVa = getTransformedShape(bodyInterfaceVa, bodyId);
      return new TransformedShape(shapeVa, true);
   }

   public boolean getUseManifoldReduction(int bodyId) {
      long bodyInterfaceVa = this.va();
      return getUseManifoldReduction(bodyInterfaceVa, bodyId);
   }

   public long getUserData(int bodyId) {
      long bodyInterfaceVa = this.va();
      return getUserData(bodyInterfaceVa, bodyId);
   }

   public boolean isActive(int bodyId) {
      long bodyInterfaceVa = this.va();
      return isActive(bodyInterfaceVa, bodyId);
   }

   public boolean isAdded(int bodyId) {
      long bodyInterfaceVa = this.va();
      return isAdded(bodyInterfaceVa, bodyId);
   }

   public boolean isSensor(int bodyId) {
      long bodyInterfaceVa = this.va();
      return isSensor(bodyInterfaceVa, bodyId);
   }

   public void moveKinematic(int bodyId, RVec3Arg location, QuatArg orientation, float deltaTime) {
      long bodyInterfaceVa = this.va();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      moveKinematic(bodyInterfaceVa, bodyId, xx, yy, zz, qx, qy, qz, qw, deltaTime);
   }

   public void notifyShapeChanged(int bodyId, Vec3Arg prevCom, boolean updateMassProperties, EActivation activation) {
      long bodyInterfaceVa = this.va();
      float x = prevCom.getX();
      float y = prevCom.getY();
      float z = prevCom.getZ();
      int activationOrdinal = activation.ordinal();
      notifyShapeChanged(bodyInterfaceVa, bodyId, x, y, z, updateMassProperties, activationOrdinal);
   }

   public void removeBodies(BodyIdArray bodyIds) {
      int numBodies = bodyIds.length();
      this.removeBodies(bodyIds, numBodies);
   }

   public void removeBodies(BodyIdArray bodyIds, int numBodies) {
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.va();
      removeBodies(bodyInterfaceVa, arrayVa, numBodies);
   }

   public void removeBody(int bodyId) {
      long bodyInterfaceVa = this.va();
      removeBody(bodyInterfaceVa, bodyId);
   }

   public void setAngularVelocity(int bodyId, float wx, float wy, float wz) {
      long bodyInterfaceVa = this.va();
      setAngularVelocity(bodyInterfaceVa, bodyId, wx, wy, wz);
   }

   public void setAngularVelocity(int bodyId, Vec3Arg omega) {
      long bodyInterfaceVa = this.va();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setAngularVelocity(bodyInterfaceVa, bodyId, wx, wy, wz);
   }

   public void setFriction(int bodyId, float friction) {
      long bodyInterfaceVa = this.va();
      setFriction(bodyInterfaceVa, bodyId, friction);
   }

   public void setGravityFactor(int bodyId, float factor) {
      long bodyInterfaceVa = this.va();
      setGravityFactor(bodyInterfaceVa, bodyId, factor);
   }

   public void setIsSensor(int bodyId, boolean setting) {
      long bodyInterfaceVa = this.va();
      setIsSensor(bodyInterfaceVa, bodyId, setting);
   }

   public void setLinearAndAngularVelocity(int bodyId, float vx, float vy, float vz, float wx, float wy, float wz) {
      long bodyInterfaceVa = this.va();
      setLinearAndAngularVelocity(bodyInterfaceVa, bodyId, vx, vy, vz, wx, wy, wz);
   }

   public void setLinearAndAngularVelocity(int bodyId, Vec3Arg linearVelocity, Vec3Arg angularVelocity) {
      long bodyInterfaceVa = this.va();
      float vx = linearVelocity.getX();
      float vy = linearVelocity.getY();
      float vz = linearVelocity.getZ();
      float wx = angularVelocity.getX();
      float wy = angularVelocity.getY();
      float wz = angularVelocity.getZ();
      setLinearAndAngularVelocity(bodyInterfaceVa, bodyId, vx, vy, vz, wx, wy, wz);
   }

   public void setLinearVelocity(int bodyId, float vx, float vy, float vz) {
      long bodyInterfaceVa = this.va();
      setLinearVelocity(bodyInterfaceVa, bodyId, vx, vy, vz);
   }

   public void setLinearVelocity(int bodyId, Vec3Arg velocity) {
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      this.setLinearVelocity(bodyId, vx, vy, vz);
   }

   public void setMotionQuality(int bodyId, EMotionQuality quality) {
      long bodyInterfaceVa = this.va();
      int ordinal = quality.ordinal();
      setMotionQuality(bodyInterfaceVa, bodyId, ordinal);
   }

   public void setMotionType(int bodyId, EMotionType motionType, EActivation activationMode) {
      long bodyInterfaceVa = this.va();
      int motionOrdinal = motionType.ordinal();
      int activationOrdinal = activationMode.ordinal();
      setMotionType(bodyInterfaceVa, bodyId, motionOrdinal, activationOrdinal);
   }

   public void setObjectLayer(int bodyId, int layer) {
      assert layer >= 0 && layer < 65536 : "layer = " + layer;

      long bodyInterfaceVa = this.va();
      setObjectLayer(bodyInterfaceVa, bodyId, layer);
   }

   public void setPosition(int bodyId, double locX, double locY, double locZ, EActivation activationMode) {
      long bodyInterfaceVa = this.va();
      int ordinal = activationMode.ordinal();
      setPosition(bodyInterfaceVa, bodyId, locX, locY, locZ, ordinal);
   }

   public void setPosition(int bodyId, RVec3Arg location, EActivation activationMode) {
      long bodyInterfaceVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      int ordinal = activationMode.ordinal();
      setPosition(bodyInterfaceVa, bodyId, locX, locY, locZ, ordinal);
   }

   public void setPositionAndRotation(int bodyId, double locX, double locY, double locZ, float qx, float qy, float qz, float qw, EActivation activationMode) {
      long bodyInterfaceVa = this.va();
      int ordinal = activationMode.ordinal();
      setPositionAndRotation(bodyInterfaceVa, bodyId, locX, locY, locZ, qx, qy, qz, qw, ordinal);
   }

   public void setPositionAndRotation(int bodyId, RVec3Arg location, QuatArg orientation, EActivation activationMode) {
      long bodyInterfaceVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      int ordinal = activationMode.ordinal();
      setPositionAndRotation(bodyInterfaceVa, bodyId, locX, locY, locZ, qx, qy, qz, qw, ordinal);
   }

   public void setRestitution(int bodyId, float restitution) {
      long bodyInterfaceVa = this.va();
      setRestitution(bodyInterfaceVa, bodyId, restitution);
   }

   public void setShape(int bodyId, ConstShape shape, boolean updateMassProperties, EActivation activation) {
      long bodyInterfaceVa = this.va();
      long shapeVa = shape.targetVa();
      int ordinal = activation.ordinal();
      setShape(bodyInterfaceVa, bodyId, shapeVa, updateMassProperties, ordinal);
   }

   public void setUserData(int bodyId, long value) {
      long bodyInterfaceVa = this.va();
      setUserData(bodyInterfaceVa, bodyId, value);
   }

   private static native void activateBodies(long var0, long var2, int var4);

   private static native void activateBodiesInAaBox(long var0, long var2, long var4, long var6);

   private static native void activateBody(long var0, int var2);

   private static native void activateConstraint(long var0, long var2);

   private static native void addAngularImpulse(long var0, int var2, float var3, float var4, float var5);

   private static native void addBodiesAbort(long var0, long var2, int var4, long var5);

   private static native void addBodiesFinalize(long var0, long var2, int var4, long var5, int var7);

   private static native long addBodiesPrepare(long var0, long var2, int var4);

   private static native void addBody(long var0, int var2, int var3);

   private static native void addForce(long var0, int var2, float var3, float var4, float var5);

   private static native void addForce(long var0, int var2, float var3, float var4, float var5, double var6, double var8, double var10);

   private static native void addImpulse(long var0, int var2, float var3, float var4, float var5);

   private static native void addImpulse(long var0, int var2, float var3, float var4, float var5, double var6, double var8, double var10);

   private static native void addTorque(long var0, int var2, float var3, float var4, float var5);

   private static native long createBody(long var0, long var2);

   private static native long createConstraint(long var0, long var2, int var4, int var5);

   private static native long createSoftBody(long var0, long var2);

   private static native void deactivateBodies(long var0, long var2, int var4);

   private static native void deactivateBody(long var0, int var2);

   private static native void destroyBodies(long var0, long var2, int var4);

   private static native void destroyBody(long var0, int var2);

   private static native void getAngularVelocity(long var0, int var2, FloatBuffer var3);

   private static native int getBodyType(long var0, int var2);

   private static native void getCenterOfMassPosition(long var0, int var2, DoubleBuffer var3);

   private static native long getCenterOfMassTransform(long var0, int var2);

   private static native float getFriction(long var0, int var2);

   private static native float getGravityFactor(long var0, int var2);

   private static native long getInverseInertia(long var0, int var2);

   private static native void getLinearVelocity(long var0, int var2, FloatBuffer var3);

   private static native int getMotionQuality(long var0, int var2);

   private static native int getMotionType(long var0, int var2);

   private static native int getObjectLayer(long var0, int var2);

   private static native void getPosition(long var0, int var2, DoubleBuffer var3);

   private static native void getPositionAndRotation(long var0, int var2, DoubleBuffer var3, FloatBuffer var4);

   private static native float getRestitution(long var0, int var2);

   private static native void getRotation(long var0, int var2, FloatBuffer var3);

   private static native long getShape(long var0, int var2);

   private static native long getTransformedShape(long var0, int var2);

   private static native long getUserData(long var0, int var2);

   private static native boolean getUseManifoldReduction(long var0, int var2);

   private static native boolean isActive(long var0, int var2);

   private static native boolean isAdded(long var0, int var2);

   private static native boolean isSensor(long var0, int var2);

   private static native void moveKinematic(
      long var0, int var2, double var3, double var5, double var7, float var9, float var10, float var11, float var12, float var13
   );

   private static native void notifyShapeChanged(long var0, int var2, float var3, float var4, float var5, boolean var6, int var7);

   private static native void removeBodies(long var0, long var2, int var4);

   private static native void removeBody(long var0, int var2);

   private static native void setAngularVelocity(long var0, int var2, float var3, float var4, float var5);

   private static native void setFriction(long var0, int var2, float var3);

   private static native void setGravityFactor(long var0, int var2, float var3);

   private static native void setIsSensor(long var0, int var2, boolean var3);

   private static native void setLinearAndAngularVelocity(long var0, int var2, float var3, float var4, float var5, float var6, float var7, float var8);

   private static native void setLinearVelocity(long var0, int var2, float var3, float var4, float var5);

   private static native void setMotionQuality(long var0, int var2, int var3);

   private static native void setMotionType(long var0, int var2, int var3, int var4);

   private static native void setObjectLayer(long var0, int var2, int var3);

   private static native void setPosition(long var0, int var2, double var3, double var5, double var7, int var9);

   private static native void setPositionAndRotation(
      long var0, int var2, double var3, double var5, double var7, float var9, float var10, float var11, float var12, int var13
   );

   private static native void setRestitution(long var0, int var2, float var3);

   private static native void setShape(long var0, int var2, long var3, boolean var5, int var6);

   private static native void setUserData(long var0, int var2, long var3);
}
