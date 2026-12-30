package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacter;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class Character extends CharacterBase implements ConstCharacter {
   private final PhysicsSystem system;

   public Character(ConstCharacterSettings settings, RVec3Arg location, QuatArg orientation, long userData, PhysicsSystem system) {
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
      long characterVa = createCharacter(settingsVa, locX, locY, locZ, qx, qy, qz, qw, userData, systemVa);
      long refVa = toRef(characterVa);
      this.setVirtualAddress(characterVa, () -> CharacterRef.freeWithSystem(refVa, system));
   }

   public void activate() {
      this.activate(true);
   }

   public void activate(boolean lockBodies) {
      long characterVa = this.va();
      activate(characterVa, lockBodies);
   }

   public void addImpulse(float impulseX, float impulseY, float impulseZ) {
      this.addImpulse(impulseX, impulseY, impulseZ, true);
   }

   public void addImpulse(float impulseX, float impulseY, float impulseZ, boolean lockBodies) {
      long characterVa = this.va();
      addImpulse(characterVa, impulseX, impulseY, impulseZ, lockBodies);
   }

   public void addImpulse(Vec3Arg impulse) {
      this.addImpulse(impulse, true);
   }

   public void addImpulse(Vec3Arg impulse, boolean lockBodies) {
      long characterVa = this.va();
      float x = impulse.getX();
      float y = impulse.getY();
      float z = impulse.getZ();
      addImpulse(characterVa, x, y, z, lockBodies);
   }

   public void addLinearVelocity(float deltaVX, float deltaVY, float deltaVZ) {
      this.addLinearVelocity(deltaVX, deltaVY, deltaVZ, true);
   }

   public void addLinearVelocity(float deltaVX, float deltaVY, float deltaVZ, boolean lockBodies) {
      long characterVa = this.va();
      addLinearVelocity(characterVa, deltaVX, deltaVY, deltaVZ, lockBodies);
   }

   public void addLinearVelocity(Vec3Arg deltaV) {
      this.addLinearVelocity(deltaV, true);
   }

   public void addLinearVelocity(Vec3Arg deltaV, boolean lockBodies) {
      long characterVa = this.va();
      float vx = deltaV.getX();
      float vy = deltaV.getY();
      float vz = deltaV.getZ();
      addLinearVelocity(characterVa, vx, vy, vz, lockBodies);
   }

   public void addToPhysicsSystem() {
      this.addToPhysicsSystem(EActivation.Activate);
   }

   public void addToPhysicsSystem(EActivation activation) {
      this.addToPhysicsSystem(activation, true);
   }

   public void addToPhysicsSystem(EActivation activation, boolean lockBodies) {
      long characterVa = this.va();
      int ordinal = activation.ordinal();
      addToPhysicsSystem(characterVa, ordinal, lockBodies);
   }

   public void postSimulation(float maxSeparation) {
      this.postSimulation(maxSeparation, true);
   }

   public void postSimulation(float maxSeparation, boolean lockBodies) {
      long characterVa = this.va();
      postSimulation(characterVa, maxSeparation, lockBodies);
   }

   public void removeFromPhysicsSystem() {
      this.removeFromPhysicsSystem(true);
   }

   public void removeFromPhysicsSystem(boolean lockBodies) {
      long characterVa = this.va();
      removeFromPhysicsSystem(characterVa, lockBodies);
   }

   public void setLayer(int layer) {
      this.setLayer(layer, true);
   }

   public void setLayer(int layer, boolean lockBodies) {
      long characterVa = this.va();
      setLayer(characterVa, layer, lockBodies);
   }

   public void setLinearAndAngularVelocity(float vx, float vy, float vz, float wx, float wy, float wz) {
      this.setLinearAndAngularVelocity(vx, vy, vz, wx, wy, wz, true);
   }

   public void setLinearAndAngularVelocity(float vx, float vy, float vz, float wx, float wy, float wz, boolean lockBodies) {
      long characterVa = this.va();
      setLinearAndAngularVelocity(characterVa, vx, vy, vz, wx, wy, wz, lockBodies);
   }

   public void setLinearAndAngularVelocity(Vec3Arg linearVelocity, Vec3Arg omega) {
      this.setLinearAndAngularVelocity(linearVelocity, omega, true);
   }

   public void setLinearAndAngularVelocity(Vec3Arg linearVelocity, Vec3Arg omega, boolean lockBodies) {
      long characterVa = this.va();
      float vx = linearVelocity.getX();
      float vy = linearVelocity.getY();
      float vz = linearVelocity.getZ();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setLinearAndAngularVelocity(characterVa, vx, vy, vz, wx, wy, wz, lockBodies);
   }

   public void setLinearVelocity(float vx, float vy, float vz) {
      this.setLinearVelocity(vx, vy, vz, true);
   }

   public void setLinearVelocity(float vx, float vy, float vz, boolean lockBodies) {
      long characterVa = this.va();
      setLinearVelocity(characterVa, vx, vy, vz, lockBodies);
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

   public void setPosition(double locX, double locY, double locZ) {
      this.setPosition(locX, locY, locZ, EActivation.Activate, true);
   }

   public void setPosition(double locX, double locY, double locZ, EActivation activation) {
      long characterVa = this.va();
      int ordinal = activation.ordinal();
      setPosition(characterVa, locX, locY, locZ, ordinal, true);
   }

   public void setPosition(double locX, double locY, double locZ, EActivation activation, boolean lockBodies) {
      long characterVa = this.va();
      int ordinal = activation.ordinal();
      setPosition(characterVa, locX, locY, locZ, ordinal, lockBodies);
   }

   public void setPosition(RVec3Arg location) {
      this.setPosition(location, EActivation.Activate, true);
   }

   public void setPosition(RVec3Arg location, EActivation activation) {
      this.setPosition(location, activation, true);
   }

   public void setPosition(RVec3Arg location, EActivation activation, boolean lockBodies) {
      long characterVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      int ordinal = activation.ordinal();
      setPosition(characterVa, locX, locY, locZ, ordinal, lockBodies);
   }

   public void setPositionAndRotation(double locX, double locY, double locZ, float qx, float qy, float qz, float qw, EActivation activation) {
      this.setPositionAndRotation(locX, locY, locZ, qx, qy, qz, qw, activation, true);
   }

   public void setPositionAndRotation(double locX, double locY, double locZ, float qx, float qy, float qz, float qw, EActivation activation, boolean lockBodies) {
      long characterVa = this.va();
      int ordinal = activation.ordinal();
      setPositionAndRotation(characterVa, locX, locY, locZ, qx, qy, qz, qw, ordinal, lockBodies);
   }

   public void setPositionAndRotation(RVec3Arg location, QuatArg orientation) {
      this.setPositionAndRotation(location, orientation, EActivation.Activate);
   }

   public void setPositionAndRotation(RVec3Arg location, QuatArg orientation, EActivation activation) {
      this.setPositionAndRotation(location, orientation, activation, true);
   }

   public void setPositionAndRotation(RVec3Arg location, QuatArg orientation, EActivation activation, boolean lockBodies) {
      long characterVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      float qw = orientation.getW();
      int ordinal = activation.ordinal();
      setPositionAndRotation(characterVa, locX, locY, locZ, qx, qy, qz, qw, ordinal, lockBodies);
   }

   public void setRotation(float qx, float qy, float qz, float qw) {
      this.setRotation(qx, qy, qz, qw, EActivation.Activate);
   }

   public void setRotation(float qx, float qy, float qz, float qw, EActivation activation) {
      long characterVa = this.va();
      setRotation(characterVa, qx, qy, qz, qw, activation.ordinal(), true);
   }

   public void setRotation(QuatArg orientation) {
      this.setRotation(orientation, EActivation.Activate);
   }

   public void setRotation(QuatArg orientation, EActivation activation) {
      this.setRotation(orientation, activation, true);
   }

   public void setRotation(QuatArg orientation, EActivation activation, boolean lockBodies) {
      long characterVa = this.va();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      float qw = orientation.getW();
      int ordinal = activation.ordinal();
      setRotation(characterVa, qx, qy, qz, qw, ordinal, lockBodies);
   }

   public boolean setShape(ConstShape shape, float maxPenetrationDepth) {
      return this.setShape(shape, maxPenetrationDepth, true);
   }

   public boolean setShape(ConstShape shape, float maxPenetrationDepth, boolean lockBodies) {
      long characterVa = this.va();
      long shapeVa = shape.targetVa();
      return setShape(characterVa, shapeVa, maxPenetrationDepth, lockBodies);
   }

   public CharacterRef toRef() {
      long characterVa = this.va();
      long refVa = toRef(characterVa);
      return new CharacterRef(refVa, this);
   }

   @Override
   public int getBodyId() {
      long characterVa = this.va();
      return getBodyId(characterVa);
   }

   @Override
   public RVec3 getCenterOfMassPosition() {
      return this.getCenterOfMassPosition(true);
   }

   @Override
   public RVec3 getCenterOfMassPosition(boolean lockBodies) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getCenterOfMassPosition(characterVa, storeDoubles, lockBodies);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getCenterOfMassPosition(boolean lockBodies, RVec3 storeResult) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getCenterOfMassPosition(characterVa, storeDoubles, lockBodies);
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
      long characterVa = this.va();
      long settingsVa = getCharacterSettings(characterVa, lockBodies);
      return new CharacterSettings(settingsVa);
   }

   @Override
   public int getLayer() {
      return this.getLayer(true);
   }

   @Override
   public int getLayer(boolean lockBodies) {
      long characterVa = this.va();
      return getLayer(characterVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      return this.getLinearVelocity(true);
   }

   @Override
   public Vec3 getLinearVelocity(boolean lockBodies) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(characterVa, storeFloats, lockBodies);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(boolean lockBodies, Vec3 storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(characterVa, storeFloats, lockBodies);
      storeResult.set(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      this.getLinearVelocity(true, storeResult);
   }

   @Override
   public PhysicsSystem getPhysicsSystem() {
      return this.system;
   }

   @Override
   public RVec3 getPosition() {
      return this.getPosition(true);
   }

   @Override
   public RVec3 getPosition(boolean lockBodies) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(characterVa, storeDoubles, lockBodies);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getPosition(boolean lockBodies, RVec3 storeResult) {
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(characterVa, storeDoubles, lockBodies);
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
      long characterVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPositionAndRotation(characterVa, storeDoubles, storeFloats, lockBodies);
      storeLocation.set(storeDoubles);
      storeOrientation.set(storeFloats);
   }

   @Override
   public Quat getRotation() {
      return this.getRotation(true);
   }

   @Override
   public Quat getRotation(boolean lockBodies) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(characterVa, storeFloats, lockBodies);
      return new Quat(storeFloats);
   }

   @Override
   public void getRotation(boolean lockBodies, Quat storeResult) {
      long characterVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(characterVa, storeFloats, lockBodies);
      storeResult.set(storeFloats);
   }

   @Override
   public void getRotation(Quat storeResult) {
      this.getRotation(true, storeResult);
   }

   @Override
   public TransformedShape getTransformedShape() {
      return this.getTransformedShape(true);
   }

   @Override
   public TransformedShape getTransformedShape(boolean lockBodies) {
      long characterVa = this.va();
      long resultVa = getTransformedShape(characterVa, lockBodies);
      return new TransformedShape(resultVa, true);
   }

   @Override
   public RMat44 getWorldTransform() {
      return this.getWorldTransform(true);
   }

   @Override
   public RMat44 getWorldTransform(boolean lockBodies) {
      long characterVa = this.va();
      long matrixVa = getWorldTransform(characterVa, lockBodies);
      return new RMat44(matrixVa, true);
   }

   @Override
   public CharacterRefC toRefC() {
      long characterVa = this.va();
      long refVa = toRefC(characterVa);
      return new CharacterRefC(refVa, this);
   }

   private static native void activate(long var0, boolean var2);

   private static native void addImpulse(long var0, float var2, float var3, float var4, boolean var5);

   private static native void addLinearVelocity(long var0, float var2, float var3, float var4, boolean var5);

   static native void addToPhysicsSystem(long var0, int var2, boolean var3);

   private static native long createCharacter(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, long var12, long var14
   );

   static native int getBodyId(long var0);

   static native void getCenterOfMassPosition(long var0, DoubleBuffer var2, boolean var3);

   static native long getCharacterSettings(long var0, boolean var2);

   static native int getLayer(long var0);

   static native void getLinearVelocity(long var0, FloatBuffer var2, boolean var3);

   static native void getPosition(long var0, DoubleBuffer var2, boolean var3);

   static native void getPositionAndRotation(long var0, DoubleBuffer var2, FloatBuffer var3, boolean var4);

   static native void getRotation(long var0, FloatBuffer var2, boolean var3);

   static native long getTransformedShape(long var0, boolean var2);

   static native long getWorldTransform(long var0, boolean var2);

   static native void postSimulation(long var0, float var2, boolean var3);

   static native void removeFromPhysicsSystem(long var0, boolean var2);

   private static native void setLayer(long var0, int var2, boolean var3);

   private static native void setLinearAndAngularVelocity(long var0, float var2, float var3, float var4, float var5, float var6, float var7, boolean var8);

   static native void setLinearVelocity(long var0, float var2, float var3, float var4, boolean var5);

   private static native void setPosition(long var0, double var2, double var4, double var6, int var8, boolean var9);

   private static native void setPositionAndRotation(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, int var12, boolean var13
   );

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5, int var6, boolean var7);

   static native boolean setShape(long var0, long var2, float var4, boolean var5);

   private static native long toRef(long var0);

   private static native long toRefC(long var0);
}
