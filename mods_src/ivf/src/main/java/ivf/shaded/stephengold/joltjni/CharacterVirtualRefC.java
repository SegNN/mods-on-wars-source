package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EGroundState;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterContact;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterVirtual;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSystem;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public final class CharacterVirtualRefC extends JoltPhysicsObject implements ConstCharacterVirtual {
   private final ConstCharacterVirtual ptr;

   CharacterVirtualRefC(long refVa, ConstCharacterVirtual target) {
      this.ptr = target;
      ConstPhysicsSystem physicsSystem = target.getPhysicsSystem();
      Runnable freeingAction = () -> freeWithSystem(refVa, physicsSystem);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ConstCharacterVirtual getPtr() {
      return this.ptr;
   }

   @Override
   public Vec3 cancelVelocityTowardsSteepSlopes(Vec3Arg desiredVelocity) {
      long characterVa = this.targetVa();
      FloatBuffer storeVelocity = Temporaries.floatBuffer1.get();
      desiredVelocity.copyTo(storeVelocity);
      CharacterVirtual.cancelVelocityTowardsSteepSlopes(characterVa, storeVelocity);
      return new Vec3(storeVelocity);
   }

   @Override
   public boolean canWalkStairs(Vec3Arg desiredVelocity) {
      long characterVa = this.targetVa();
      float vx = desiredVelocity.getX();
      float vy = desiredVelocity.getY();
      float vz = desiredVelocity.getZ();
      return CharacterVirtual.canWalkStairs(characterVa, vx, vy, vz);
   }

   @Override
   public ConstCharacterContact[] getActiveContacts() {
      long characterVa = this.targetVa();
      int numContacts = CharacterVirtual.countActiveContacts(characterVa);
      ConstCharacterContact[] result = new ConstCharacterContact[numContacts];
      PhysicsSystem system = this.getPhysicsSystem();

      for (int i = 0; i < numContacts; i++) {
         long contactVa = CharacterVirtual.getActiveContact(characterVa, i);
         result[i] = new CharacterContact(contactVa, true, system);
      }

      return result;
   }

   @Override
   public RVec3 getCenterOfMassPosition() {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      CharacterVirtual.getCenterOfMassPosition(characterVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public RMat44 getCenterOfMassTransform() {
      long characterVa = this.targetVa();
      long matrixVa = CharacterVirtual.getCenterOfMassTransform(characterVa);
      return new RMat44(matrixVa, true);
   }

   @Override
   public float getCharacterPadding() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getCharacterPadding(characterVa);
   }

   @Override
   public CharacterVirtualSettings getCharacterVirtualSettings() {
      long characterVa = this.targetVa();
      long settingsVa = CharacterVirtual.getCharacterVirtualSettings(characterVa);
      return new CharacterVirtualSettings(settingsVa);
   }

   @Override
   public float getCosMaxSlopeAngle() {
      long characterVa = this.targetVa();
      return CharacterBase.getCosMaxSlopeAngle(characterVa);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getEnhancedInternalEdgeRemoval(characterVa);
   }

   @Override
   public int getGroundBodyId() {
      long characterVa = this.targetVa();
      return CharacterBase.getGroundBodyId(characterVa);
   }

   @Override
   public ConstPhysicsMaterial getGroundMaterial() {
      long characterVa = this.targetVa();
      long materialVa = CharacterBase.getGroundMaterial(characterVa);
      ConstPhysicsMaterial result;
      if (materialVa == 0L) {
         result = null;
      } else {
         result = new PhysicsMaterial(materialVa);
      }

      return result;
   }

   @Override
   public Vec3 getGroundNormal() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getGroundNormal(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getGroundNormal(Vec3 storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getGroundNormal(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public RVec3 getGroundPosition() {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      CharacterBase.getGroundPosition(characterVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getGroundPosition(RVec3 storeResult) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      CharacterBase.getGroundPosition(characterVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public EGroundState getGroundState() {
      long characterVa = this.targetVa();
      int ordinal = CharacterBase.getGroundState(characterVa);
      return EGroundState.values()[ordinal];
   }

   @Override
   public int getGroundSubShapeId() {
      long characterVa = this.targetVa();
      return CharacterBase.getGroundSubShapeId(characterVa);
   }

   @Override
   public long getGroundUserData() {
      long characterVa = this.targetVa();
      return CharacterBase.getGroundUserData(characterVa);
   }

   @Override
   public Vec3 getGroundVelocity() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getGroundVelocity(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getGroundVelocity(Vec3 storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getGroundVelocity(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getHitReductionCosMaxAngle() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getHitReductionCosMaxAngle(characterVa);
   }

   @Override
   public int getId() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getId(characterVa);
   }

   @Override
   public int getInnerBodyId() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getInnerBodyId(characterVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterVirtual.getLinearVelocity(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterVirtual.getLinearVelocity(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getMass() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getMass(characterVa);
   }

   @Override
   public boolean getMaxHitsExceeded() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getMaxHitsExceeded(characterVa);
   }

   @Override
   public int getMaxNumHits() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getMaxNumHits(characterVa);
   }

   @Override
   public float getMaxStrength() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getMaxStrength(characterVa);
   }

   @Override
   public PhysicsSystem getPhysicsSystem() {
      return this.ptr.getPhysicsSystem();
   }

   @Override
   public float getPenetrationRecoverySpeed() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getPenetrationRecoverySpeed(characterVa);
   }

   @Override
   public RVec3 getPosition() {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      CharacterVirtual.getPosition(characterVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getPosition(RVec3 storeResult) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      CharacterVirtual.getPosition(characterVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public void getPositionAndRotation(RVec3 storeLocation, Quat storeOrientation) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      CharacterVirtual.getPosition(characterVa, storeDoubles);
      storeLocation.set(storeDoubles);
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterVirtual.getRotation(characterVa, storeFloats);
      storeOrientation.set(storeFloats);
   }

   @Override
   public int getRefCount() {
      long characterVa = this.targetVa();
      return CharacterBase.getRefCount(characterVa);
   }

   @Override
   public Quat getRotation() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterVirtual.getRotation(characterVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public ConstShape getShape() {
      long characterVa = this.targetVa();
      long shapeVa = CharacterBase.getShape(characterVa);
      ConstShape result = Shape.newShape(shapeVa);
      return result;
   }

   @Override
   public void getShape(ShapeRefC storeRef) {
      long characterVa = this.targetVa();
      long refVa = storeRef.va();
      CharacterBase.getShapeUpdate(characterVa, refVa);
      storeRef.updatePtr();
   }

   @Override
   public Vec3 getShapeOffset() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterVirtual.getShapeOffset(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public Plane getSupportingVolume() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getSupportingVolume(characterVa, storeFloats);
      return new Plane(storeFloats);
   }

   @Override
   public void getSupportingVolume(Plane storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getSupportingVolume(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public TransformedShape getTransformedShape() {
      long characterVa = this.targetVa();
      long resultVa = CharacterVirtual.getTransformedShape(characterVa);
      return new TransformedShape(resultVa, true);
   }

   @Override
   public Vec3 getUp() {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getUp(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getUp(Vec3 storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      CharacterBase.getUp(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public long getUserData() {
      long characterVa = this.targetVa();
      return CharacterVirtual.getUserData(characterVa);
   }

   @Override
   public RMat44 getWorldTransform() {
      long characterVa = this.targetVa();
      long matrixVa = CharacterVirtual.getWorldTransform(characterVa);
      return new RMat44(matrixVa, true);
   }

   @Override
   public boolean hasCollidedWith(int bodyId) {
      long characterVa = this.targetVa();
      return CharacterVirtual.hasCollidedWithBody(characterVa, bodyId);
   }

   @Override
   public boolean hasCollidedWith(ConstCharacterVirtual otherCharacter) {
      long characterVa = this.targetVa();
      long otherVa = otherCharacter.targetVa();
      return CharacterVirtual.hasCollidedWithCharacter(characterVa, otherVa);
   }

   @Override
   public boolean isSlopeTooSteep(float nx, float ny, float nz) {
      long characterVa = this.targetVa();
      return CharacterBase.isSlopeTooSteep(characterVa, nx, ny, nz);
   }

   @Override
   public boolean isSlopeTooSteep(Vec3Arg normal) {
      long characterVa = this.targetVa();
      float nx = normal.getX();
      float ny = normal.getY();
      float nz = normal.getZ();
      return CharacterBase.isSlopeTooSteep(characterVa, nx, ny, nz);
   }

   @Override
   public boolean isSupported() {
      long characterVa = this.targetVa();
      return CharacterBase.isSupported(characterVa);
   }

   @Override
   public void saveState(StateRecorder recorder) {
      long characterVa = this.targetVa();
      long recorderVa = recorder.va();
      CharacterBase.saveState(characterVa, recorderVa);
   }

   @Override
   public long targetVa() {
      assert this.ptr != null;

      long result = this.targetVaOrZero();

      assert result != 0L;

      return result;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.ptr.targetVaOrZero());

      return result;
   }

   @Override
   public CharacterVirtualRefC toRefC() {
      long refVa = this.va();
      long copyVa = copy(refVa);
      return new CharacterVirtualRefC(copyVa, this.ptr);
   }

   private static native long copy(long var0);

   private static native void freeWithSystem(long var0, ConstPhysicsSystem var2);

   private static native long getPtr(long var0);
}
