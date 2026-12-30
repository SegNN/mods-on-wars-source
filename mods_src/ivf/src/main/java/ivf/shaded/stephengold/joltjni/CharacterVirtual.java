package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterContact;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterVirtual;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterVirtualSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstExtendedUpdateSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class CharacterVirtual extends CharacterBase implements ConstCharacterVirtual {
   private CharacterContactListener contactListener;
   private CharacterVsCharacterCollision cvcInterface;
   private final PhysicsSystem system;

   public CharacterVirtual(ConstCharacterVirtualSettings settings, RVec3Arg location, QuatArg orientation, long userData, PhysicsSystem system) {
      this.system = system;
      long settingsVa = settings.targetVa();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      float qw = orientation.getW();
      long systemVa = system.va();
      long characterVa = createCharacterVirtual(settingsVa, locX, locY, locZ, qx, qy, qz, qw, userData, systemVa);
      long refVa = toRef(characterVa);
      this.setVirtualAddress(characterVa, () -> CharacterVirtualRef.freeWithSystem(refVa, system));
   }

   public CharacterVirtual(long characterVa, PhysicsSystem physicsSystem) {
      assert physicsSystem != null;

      this.system = physicsSystem;
      long refVa = toRef(characterVa);
      this.setVirtualAddress(characterVa, () -> CharacterVirtualRef.freeWithSystem(refVa, physicsSystem));
   }

   public void extendedUpdate(
      float deltaTime,
      Vec3Arg gravity,
      ConstExtendedUpdateSettings settings,
      BroadPhaseLayerFilter bpFilter,
      ObjectLayerFilter olFilter,
      BodyFilter bodyFilter,
      ShapeFilter shapeFilter,
      TempAllocator allocator
   ) {
      long characterVa = this.va();
      float gravityX = gravity.getX();
      float gravityY = gravity.getY();
      float gravityZ = gravity.getZ();
      long settingsVa = settings.targetVa();
      long bpFilterVa = bpFilter.va();
      long olFilterVa = olFilter.va();
      long bodyFilterVa = bodyFilter.va();
      long shapeFilterVa = shapeFilter.va();
      long allocatorVa = allocator.va();
      extendedUpdate(characterVa, deltaTime, gravityX, gravityY, gravityZ, settingsVa, bpFilterVa, olFilterVa, bodyFilterVa, shapeFilterVa, allocatorVa);
   }

   public CharacterVsCharacterCollision getCharacterVsCharacterCollision() {
      return this.cvcInterface;
   }

   public CharacterContactListener getListener() {
      return this.contactListener;
   }

   public void setCharacterVsCharacterCollision(CharacterVsCharacterCollision cvcInterface) {
      this.cvcInterface = cvcInterface;
      long characterVa = this.va();
      long interfaceVa = cvcInterface.va();
      setCharacterVsCharacterCollision(characterVa, interfaceVa);
   }

   public void setEnhancedInternalEdgeRemoval(boolean enable) {
      long characterVa = this.va();
      setEnhancedInternalEdgeRemoval(characterVa, enable);
   }

   public void setHitReductionCosMaxAngle(float cosine) {
      long characterVa = this.va();
      setHitReductionCosMaxAngle(characterVa, cosine);
   }

   public void setInnerBodyShape(ConstShape shape) {
      long characterVa = this.va();
      long shapeVa = shape.targetVa();
      setInnerBodyShape(characterVa, shapeVa);
   }

   public void setLinearVelocity(float vx, float vy, float vz) {
      long characterVa = this.va();
      setLinearVelocity(characterVa, vx, vy, vz);
   }

   public void setLinearVelocity(Vec3Arg velocity) {
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      this.setLinearVelocity(vx, vy, vz);
   }

   public void setListener(CharacterContactListener listener) {
      this.contactListener = listener;
      long characterVa = this.va();
      long listenerVa = listener == null ? 0L : listener.targetVaOrZero();
      setListener(characterVa, listenerVa);
   }

   public void setMass(float mass) {
      long characterVa = this.va();
      setMass(characterVa, mass);
   }

   public void setMaxNumHits(int maxHits) {
      long characterVa = this.va();
      setMaxNumHits(characterVa, maxHits);
   }

   public void setMaxStrength(float force) {
      long characterVa = this.va();
      setMaxStrength(characterVa, force);
   }

   public void setPenetrationRecoverySpeed(float fraction) {
      long characterVa = this.va();
      setPenetrationRecoverySpeed(characterVa, fraction);
   }

   public void setPosition(RVec3Arg location) {
      long characterVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setPosition(characterVa, locX, locY, locZ);
   }

   public void setRotation(QuatArg orientation) {
      long characterVa = this.va();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setRotation(characterVa, qx, qy, qz, qw);
   }

   public boolean setShape(
      ConstShape shape,
      float maxPenetrationDepth,
      BroadPhaseLayerFilter broadPhaseLayerFilter,
      ObjectLayerFilter objectLayerFilter,
      BodyFilter bodyFilter,
      ShapeFilter shapeFilter,
      TempAllocator allocator
   ) {
      long characterVa = this.va();
      long shapeVa = shape.targetVa();
      long bplFilterVa = broadPhaseLayerFilter.va();
      long olFilterVa = objectLayerFilter.va();
      long bodyFilterVa = bodyFilter.va();
      long shapeFilterVa = shapeFilter.va();
      long allocatorVa = allocator.va();
      return setShape(characterVa, shapeVa, maxPenetrationDepth, bplFilterVa, olFilterVa, bodyFilterVa, shapeFilterVa, allocatorVa);
   }

   public void setShapeOffset(Vec3Arg offset) {
      long characterVa = this.va();
      float dx = offset.getX();
      float dy = offset.getY();
      float dz = offset.getZ();
      setShapeOffset(characterVa, dx, dy, dz);
   }

   public void setUserData(long userData) {
      long characterVa = this.va();
      setUserData(characterVa, userData);
   }

   public void updateGroundVelocity() {
      long characterVa = this.va();
      updateGroundVelocity(characterVa);
   }

   public CharacterVirtualRef toRef() {
      long characterVa = this.va();
      long refVa = toRef(characterVa);
      return new CharacterVirtualRef(refVa, this);
   }

   @Override
   public Vec3 cancelVelocityTowardsSteepSlopes(Vec3Arg desiredVelocity) {
      long characterVa = this.va();
      FloatBuffer storeVelocity = Temporaries.floatBuffer1.get();
      desiredVelocity.copyTo(storeVelocity);
      cancelVelocityTowardsSteepSlopes(characterVa, storeVelocity);
      return new Vec3(storeVelocity);
   }

   @Override
   public boolean canWalkStairs(Vec3Arg desiredVelocity) {
      long characterVa = this.va();
      float vx = desiredVelocity.getX();
      float vy = desiredVelocity.getY();
      float vz = desiredVelocity.getZ();
      return canWalkStairs(characterVa, vx, vy, vz);
   }

   @Override
   public ConstCharacterContact[] getActiveContacts() {
      long characterVa = this.va();
      int numContacts = countActiveContacts(characterVa);
      ConstCharacterContact[] result = new ConstCharacterContact[numContacts];

      for (int i = 0; i < numContacts; i++) {
         long contactVa = getActiveContact(characterVa, i);
         result[i] = new CharacterContact(contactVa, true, this.system);
      }

      return result;
   }

   @Override
   public RVec3 getCenterOfMassPosition() {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getCenterOfMassPosition(characterVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public RMat44 getCenterOfMassTransform() {
      long characterVa = this.va();
      long matrixVa = getCenterOfMassTransform(characterVa);
      return new RMat44(matrixVa, true);
   }

   @Override
   public float getCharacterPadding() {
      long characterVa = this.va();
      return getCharacterPadding(characterVa);
   }

   @Override
   public CharacterVirtualSettings getCharacterVirtualSettings() {
      long characterVa = this.va();
      long settingsVa = getCharacterVirtualSettings(characterVa);
      return new CharacterVirtualSettings(settingsVa);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long characterVa = this.va();
      return getEnhancedInternalEdgeRemoval(characterVa);
   }

   @Override
   public float getHitReductionCosMaxAngle() {
      long characterVa = this.va();
      return getHitReductionCosMaxAngle(characterVa);
   }

   @Override
   public int getId() {
      long characterVa = this.va();
      return getId(characterVa);
   }

   @Override
   public int getInnerBodyId() {
      long characterVa = this.va();
      return getInnerBodyId(characterVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(characterVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getMass() {
      long characterVa = this.va();
      return getMass(characterVa);
   }

   @Override
   public boolean getMaxHitsExceeded() {
      long characterVa = this.va();
      return getMaxHitsExceeded(characterVa);
   }

   @Override
   public int getMaxNumHits() {
      long characterVa = this.va();
      return getMaxNumHits(characterVa);
   }

   @Override
   public float getMaxStrength() {
      long characterVa = this.va();
      return getMaxStrength(characterVa);
   }

   @Override
   public float getPenetrationRecoverySpeed() {
      long characterVa = this.va();
      return getPenetrationRecoverySpeed(characterVa);
   }

   @Override
   public PhysicsSystem getPhysicsSystem() {
      return this.system;
   }

   @Override
   public RVec3 getPosition() {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(characterVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getPosition(RVec3 storeResult) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(characterVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public void getPositionAndRotation(RVec3 storeLocation, Quat storeOrientation) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(characterVa, storeDoubles);
      storeLocation.set(storeDoubles);
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(characterVa, storeFloats);
      storeOrientation.set(storeFloats);
   }

   @Override
   public Quat getRotation() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(characterVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public Vec3 getShapeOffset() {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getShapeOffset(characterVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public TransformedShape getTransformedShape() {
      long characterVa = this.va();
      long resultVa = getTransformedShape(characterVa);
      return new TransformedShape(resultVa, true);
   }

   @Override
   public long getUserData() {
      long characterVa = this.va();
      return getUserData(characterVa);
   }

   @Override
   public RMat44 getWorldTransform() {
      long characterVa = this.va();
      long matrixVa = getWorldTransform(characterVa);
      return new RMat44(matrixVa, true);
   }

   @Override
   public boolean hasCollidedWith(int bodyId) {
      long characterVa = this.va();
      return hasCollidedWithBody(characterVa, bodyId);
   }

   @Override
   public boolean hasCollidedWith(ConstCharacterVirtual otherCharacter) {
      long characterVa = this.va();
      long otherVa = otherCharacter.targetVa();
      return hasCollidedWithCharacter(characterVa, otherVa);
   }

   @Override
   public CharacterVirtualRefC toRefC() {
      long characterVa = this.va();
      long refVa = toRefC(characterVa);
      return new CharacterVirtualRefC(refVa, this);
   }

   static native void cancelVelocityTowardsSteepSlopes(long var0, FloatBuffer var2);

   static native boolean canWalkStairs(long var0, float var2, float var3, float var4);

   static native int countActiveContacts(long var0);

   private static native long createCharacterVirtual(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, long var12, long var14
   );

   static native void extendedUpdate(
      long var0, float var2, float var3, float var4, float var5, long var6, long var8, long var10, long var12, long var14, long var16
   );

   static native long getActiveContact(long var0, int var2);

   static native void getCenterOfMassPosition(long var0, DoubleBuffer var2);

   static native long getCenterOfMassTransform(long var0);

   static native float getCharacterPadding(long var0);

   static native long getCharacterVirtualSettings(long var0);

   static native boolean getEnhancedInternalEdgeRemoval(long var0);

   static native float getHitReductionCosMaxAngle(long var0);

   static native int getId(long var0);

   static native int getInnerBodyId(long var0);

   static native void getLinearVelocity(long var0, FloatBuffer var2);

   static native float getMass(long var0);

   static native boolean getMaxHitsExceeded(long var0);

   static native int getMaxNumHits(long var0);

   static native float getMaxStrength(long var0);

   static native float getPenetrationRecoverySpeed(long var0);

   static native void getPosition(long var0, DoubleBuffer var2);

   static native void getRotation(long var0, FloatBuffer var2);

   static native void getShapeOffset(long var0, FloatBuffer var2);

   static native long getTransformedShape(long var0);

   static native long getUserData(long var0);

   static native long getWorldTransform(long var0);

   static native boolean hasCollidedWithBody(long var0, int var2);

   static native boolean hasCollidedWithCharacter(long var0, long var2);

   private static native void setCharacterVsCharacterCollision(long var0, long var2);

   private static native void setEnhancedInternalEdgeRemoval(long var0, boolean var2);

   private static native void setHitReductionCosMaxAngle(long var0, float var2);

   static native void setInnerBodyShape(long var0, long var2);

   static native void setLinearVelocity(long var0, float var2, float var3, float var4);

   private static native void setListener(long var0, long var2);

   private static native void setMass(long var0, float var2);

   private static native void setMaxNumHits(long var0, int var2);

   private static native void setMaxStrength(long var0, float var2);

   private static native void setPenetrationRecoverySpeed(long var0, float var2);

   static native void setPosition(long var0, double var2, double var4, double var6);

   static native void setRotation(long var0, float var2, float var3, float var4, float var5);

   static native boolean setShape(long var0, long var2, float var4, long var5, long var7, long var9, long var11, long var13);

   private static native void setShapeOffset(long var0, float var2, float var3, float var4);

   private static native void setUserData(long var0, long var2);

   private static native long toRef(long var0);

   private static native long toRefC(long var0);

   static native void updateGroundVelocity(long var0);
}
