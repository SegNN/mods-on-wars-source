package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EGroundState;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacter;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSystem;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public final class CharacterRefC extends JoltPhysicsObject implements ConstCharacter {
   private final ConstCharacter ptr;

   CharacterRefC(long refVa, ConstCharacter character) {
      this.ptr = character;
      ConstPhysicsSystem physicsSystem = character.getPhysicsSystem();
      Runnable freeingAction = () -> freeWithSystem(refVa, physicsSystem);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ConstCharacter getPtr() {
      return this.ptr;
   }

   @Override
   public int getBodyId() {
      long characterVa = this.targetVa();
      return Character.getBodyId(characterVa);
   }

   @Override
   public RVec3 getCenterOfMassPosition() {
      return this.getCenterOfMassPosition(true);
   }

   @Override
   public RVec3 getCenterOfMassPosition(boolean lockBodies) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      Character.getCenterOfMassPosition(characterVa, storeDoubles, lockBodies);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getCenterOfMassPosition(boolean lockBodies, RVec3 storeResult) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      Character.getCenterOfMassPosition(characterVa, storeDoubles, lockBodies);
      storeResult.set(storeDoubles);
   }

   @Override
   public void getCenterOfMassPosition(RVec3 storeResult) {
      this.getCenterOfMassPosition(true, storeResult);
   }

   @Override
   public CharacterSettings getCharacterSettings() {
      return this.getCharacterSettings(true);
   }

   @Override
   public CharacterSettings getCharacterSettings(boolean lockBodies) {
      long characterVa = this.targetVa();
      long settingsVa = Character.getCharacterSettings(characterVa, lockBodies);
      return new CharacterSettings(settingsVa);
   }

   @Override
   public float getCosMaxSlopeAngle() {
      long characterVa = this.targetVa();
      return CharacterBase.getCosMaxSlopeAngle(characterVa);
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
   public int getLayer() {
      return this.getLayer(true);
   }

   @Override
   public int getLayer(boolean lockBodies) {
      long characterVa = this.targetVa();
      return Character.getLayer(characterVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      return this.getLinearVelocity(true);
   }

   @Override
   public Vec3 getLinearVelocity(boolean lockBodies) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Character.getLinearVelocity(characterVa, storeFloats, lockBodies);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(boolean lockBodies, Vec3 storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Character.getLinearVelocity(characterVa, storeFloats, lockBodies);
      storeResult.set(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      this.getLinearVelocity(true, storeResult);
   }

   @Override
   public PhysicsSystem getPhysicsSystem() {
      return this.ptr.getPhysicsSystem();
   }

   @Override
   public RVec3 getPosition() {
      return this.getPosition(true);
   }

   @Override
   public RVec3 getPosition(boolean lockBodies) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      Character.getPosition(characterVa, storeDoubles, lockBodies);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getPosition(boolean lockBodies, RVec3 storeResult) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      Character.getPosition(characterVa, storeDoubles, lockBodies);
      storeResult.set(storeDoubles);
   }

   @Override
   public void getPosition(RVec3 storeResult) {
      this.getPosition(true, storeResult);
   }

   @Override
   public void getPositionAndRotation(RVec3 storeLocation, Quat storeOrientation) {
      this.getPositionAndRotation(storeLocation, storeOrientation, true);
   }

   @Override
   public void getPositionAndRotation(RVec3 storeLocation, Quat storeOrientation, boolean lockBodies) {
      long characterVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Character.getPositionAndRotation(characterVa, storeDoubles, storeFloats, lockBodies);
      storeLocation.set(storeDoubles);
      storeOrientation.set(storeFloats);
   }

   @Override
   public int getRefCount() {
      long characterVa = this.targetVa();
      return CharacterBase.getRefCount(characterVa);
   }

   @Override
   public Quat getRotation() {
      return this.getRotation(true);
   }

   @Override
   public Quat getRotation(boolean lockBodies) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Character.getRotation(characterVa, storeFloats, lockBodies);
      return new Quat(storeFloats);
   }

   @Override
   public void getRotation(boolean lockBodies, Quat storeResult) {
      long characterVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Character.getRotation(characterVa, storeFloats, lockBodies);
      storeResult.set(storeFloats);
   }

   @Override
   public void getRotation(Quat storeResult) {
      this.getRotation(true, storeResult);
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
      return this.getTransformedShape(true);
   }

   @Override
   public TransformedShape getTransformedShape(boolean lockBodies) {
      long characterVa = this.targetVa();
      long resultVa = Character.getTransformedShape(characterVa, lockBodies);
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
   public RMat44 getWorldTransform() {
      return this.getWorldTransform(true);
   }

   @Override
   public RMat44 getWorldTransform(boolean lockBodies) {
      long characterVa = this.targetVa();
      long matrixVa = Character.getWorldTransform(characterVa, lockBodies);
      return new RMat44(matrixVa, true);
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
   public CharacterRefC toRefC() {
      long refVa = this.va();
      long copyVa = copy(refVa);
      return new CharacterRefC(copyVa, this.ptr);
   }

   private static native long copy(long var0);

   private static native void freeWithSystem(long var0, ConstPhysicsSystem var2);

   private static native long getPtr(long var0);
}
