package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.enumerate.EGroundState;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacter;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public final class CharacterRef extends Ref implements ConstCharacter {
   public CharacterRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   CharacterRef(long refVa, Character character) {
      this.ptr = character;
      PhysicsSystem physicsSystem = character.getPhysicsSystem();
      Runnable freeingAction = () -> freeWithSystem(refVa, physicsSystem);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void addToPhysicsSystem() {
      this.addToPhysicsSystem(EActivation.Activate);
   }

   public void addToPhysicsSystem(EActivation activation) {
      this.addToPhysicsSystem(activation, true);
   }

   public void addToPhysicsSystem(EActivation activation, boolean lockBodies) {
      long characterVa = this.targetVa();
      int ordinal = activation.ordinal();
      Character.addToPhysicsSystem(characterVa, ordinal, lockBodies);
   }

   public void postSimulation(float maxSeparation) {
      this.postSimulation(maxSeparation, true);
   }

   public void postSimulation(float maxSeparation, boolean lockBodies) {
      long characterVa = this.targetVa();
      Character.postSimulation(characterVa, maxSeparation, lockBodies);
   }

   public void removeFromPhysicsSystem() {
      this.removeFromPhysicsSystem(true);
   }

   public void removeFromPhysicsSystem(boolean lockBodies) {
      long characterVa = this.targetVa();
      Character.removeFromPhysicsSystem(characterVa, lockBodies);
   }

   public void restoreState(StateRecorder recorder) {
      long characterVa = this.targetVa();
      long recorderVa = recorder.va();
      CharacterBase.restoreState(characterVa, recorderVa);
   }

   public void setLinearVelocity(float vx, float vy, float vz) {
      this.setLinearVelocity(vx, vy, vz, true);
   }

   public void setLinearVelocity(float vx, float vy, float vz, boolean lockBodies) {
      long characterVa = this.targetVa();
      Character.setLinearVelocity(characterVa, vx, vy, vz, lockBodies);
   }

   public void setLinearVelocity(Vec3Arg velocity) {
      this.setLinearVelocity(velocity, true);
   }

   public void setLinearVelocity(Vec3Arg velocity, boolean lockBodies) {
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      this.setLinearVelocity(vx, vy, vz, lockBodies);
   }

   public boolean setShape(ConstShape shape, float maxPenetrationDepth) {
      return this.setShape(shape, maxPenetrationDepth, true);
   }

   public boolean setShape(ConstShape shape, float maxPenetrationDepth, boolean lockBodies) {
      long characterVa = this.targetVa();
      long shapeVa = shape.targetVa();
      return Character.setShape(characterVa, shapeVa, maxPenetrationDepth, lockBodies);
   }

   public void setSupportingVolume(ConstPlane plane) {
      long characterVa = this.targetVa();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      CharacterBase.setSupportingVolume(characterVa, nx, ny, nz, c);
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
      Character target = this.getPtr();
      return target.getPhysicsSystem();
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
   public CharacterRefC toRefC() {
      long refVa = this.va();
      long copyVa = toRefC(refVa);
      Character target = this.getPtr();
      return new CharacterRefC(copyVa, target);
   }

   public Character getPtr() {
      return (Character)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public CharacterRef toRef() {
      CharacterRef result;
      if (this.ptr == null) {
         result = new CharacterRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         Character target = (Character)this.ptr;
         result = new CharacterRef(copyVa, target);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   static native void freeWithSystem(long var0, PhysicsSystem var2);

   private static native long getPtr(long var0);

   private static native long toRefC(long var0);
}
