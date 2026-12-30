package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotionQuality;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import ivf.shaded.stephengold.joltjni.enumerate.EOverrideMassProperties;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstCollisionGroup;
import ivf.shaded.stephengold.joltjni.readonly.ConstMassProperties;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.streamutils.GroupFilterToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToGroupFilterMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToMaterialMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToShapeMap;
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.ShapeToIdMap;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class BodyCreationSettings extends JoltPhysicsObject implements ConstBodyCreationSettings {
   public BodyCreationSettings() {
      long bodySettingsVa = createDefault();
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   public BodyCreationSettings(ConstBodyCreationSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public BodyCreationSettings(
      ConstShape shape, double locX, double locY, double locZ, float orientX, float orientY, float orientZ, float orientW, EMotionType motionType, int objLayer
   ) {
      long shapeVa = shape.targetVa();
      int motionTypeOrdinal = motionType.ordinal();
      long bodySettingsVa = createFromShape(shapeVa, locX, locY, locZ, orientX, orientY, orientZ, orientW, motionTypeOrdinal, objLayer);
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   public BodyCreationSettings(ConstShape shape, RVec3Arg loc, QuatArg orient, EMotionType motionType, int objLayer) {
      long shapeVa = shape.targetVa();
      int motionTypeOrdinal = motionType.ordinal();
      long bodySettingsVa = createFromShape(
         shapeVa, loc.xx(), loc.yy(), loc.zz(), orient.getX(), orient.getY(), orient.getZ(), orient.getW(), motionTypeOrdinal, objLayer
      );
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   public BodyCreationSettings(
      ConstShapeSettings shapeSettings,
      double locX,
      double locY,
      double locZ,
      float orientX,
      float orientY,
      float orientZ,
      float orientW,
      EMotionType motionType,
      int objLayer
   ) {
      long shapeSettingsVa = shapeSettings.targetVa();
      int motionTypeOrdinal = motionType.ordinal();
      long bodySettingsVa = createFromShapeSettings(shapeSettingsVa, locX, locY, locZ, orientX, orientY, orientZ, orientW, motionTypeOrdinal, objLayer);
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   public BodyCreationSettings(ConstShapeSettings shapeSettings, RVec3Arg loc, QuatArg orient, EMotionType motionType, int objLayer) {
      long shapeSettingsVa = shapeSettings.targetVa();
      int motionTypeOrdinal = motionType.ordinal();
      long bodySettingsVa = createFromShapeSettings(
         shapeSettingsVa, loc.xx(), loc.yy(), loc.zz(), orient.getX(), orient.getY(), orient.getZ(), orient.getW(), motionTypeOrdinal, objLayer
      );
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   BodyCreationSettings(JoltPhysicsObject container, long bodySettingsVa) {
      super(container, bodySettingsVa);
   }

   BodyCreationSettings(long bodySettingsVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(bodySettingsVa) : null;
      this.setVirtualAddress(bodySettingsVa, freeingAction);
   }

   public BodyCreationSettings(
      ShapeRef shapeRef,
      double locX,
      double locY,
      double locZ,
      float orientX,
      float orientY,
      float orientZ,
      float orientW,
      EMotionType motionType,
      int objLayer
   ) {
      this(shapeRef.getPtr(), locX, locY, locZ, orientX, orientY, orientZ, orientW, motionType, objLayer);
   }

   public BodyCreationSettings(ShapeRef shapeRef, RVec3Arg loc, QuatArg orient, EMotionType motionType, int objLayer) {
      this(shapeRef.getPtr(), loc, orient, motionType, objLayer);
   }

   public ShapeResult convertShapeSettings() {
      long bodySettingsVa = this.va();
      long resultVa = convertShapeSettings(bodySettingsVa);
      return new ShapeResult(resultVa, true);
   }

   public void restoreBinaryState(StreamIn stream) {
      long bodySettingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(bodySettingsVa, streamVa);
   }

   public void set(ConstBodyCreationSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public BodyCreationSettings setAllowDynamicOrKinematic(boolean setting) {
      long bodySettingsVa = this.va();
      setAllowDynamicOrKinematic(bodySettingsVa, setting);
      return this;
   }

   public BodyCreationSettings setAllowedDofs(int bitmask) {
      long bodySettingsVa = this.va();
      setAllowedDofs(bodySettingsVa, bitmask);
      return this;
   }

   public BodyCreationSettings setAllowSleeping(boolean allow) {
      long bodySettingsVa = this.va();
      setAllowSleeping(bodySettingsVa, allow);
      return this;
   }

   public BodyCreationSettings setAngularDamping(float damping) {
      long bodySettingsVa = this.va();
      setAngularDamping(bodySettingsVa, damping);
      return this;
   }

   public BodyCreationSettings setAngularVelocity(float wx, float wy, float wz) {
      long bodySettingsVa = this.va();
      setAngularVelocity(bodySettingsVa, wx, wy, wz);
      return this;
   }

   public BodyCreationSettings setAngularVelocity(Vec3Arg omega) {
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      this.setAngularVelocity(wx, wy, wz);
      return this;
   }

   public BodyCreationSettings setApplyGyroscopicForce(boolean setting) {
      long bodySettingsVa = this.va();
      setApplyGyroscopicForce(bodySettingsVa, setting);
      return this;
   }

   public BodyCreationSettings setCollideKinematicVsNonDynamic(boolean setting) {
      long bodySettingsVa = this.va();
      setCollideKinematicVsNonDynamic(bodySettingsVa, setting);
      return this;
   }

   public BodyCreationSettings setCollisionGroup(ConstCollisionGroup group) {
      long bodySettingsVa = this.va();
      long groupVa = group.targetVa();
      setCollisionGroup(bodySettingsVa, groupVa);
      return this;
   }

   public BodyCreationSettings setEnhancedInternalEdgeRemoval(boolean enhance) {
      long bodySettingsVa = this.va();
      setEnhancedInternalEdgeRemoval(bodySettingsVa, enhance);
      return this;
   }

   public BodyCreationSettings setFriction(float friction) {
      long bodySettingsVa = this.va();
      setFriction(bodySettingsVa, friction);
      return this;
   }

   public BodyCreationSettings setGravityFactor(float factor) {
      long bodySettingsVa = this.va();
      setGravityFactor(bodySettingsVa, factor);
      return this;
   }

   public BodyCreationSettings setInertiaMultiplier(float factor) {
      long bodySettingsVa = this.va();
      setInertiaMultiplier(bodySettingsVa, factor);
      return this;
   }

   public BodyCreationSettings setIsSensor(boolean setting) {
      long bodySettingsVa = this.va();
      setIsSensor(bodySettingsVa, setting);
      return this;
   }

   public BodyCreationSettings setLinearDamping(float damping) {
      long bodySettingsVa = this.va();
      setLinearDamping(bodySettingsVa, damping);
      return this;
   }

   public BodyCreationSettings setLinearVelocity(float vx, float vy, float vz) {
      long bodySettingsVa = this.va();
      setLinearVelocity(bodySettingsVa, vx, vy, vz);
      return this;
   }

   public BodyCreationSettings setLinearVelocity(Vec3Arg velocity) {
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      this.setLinearVelocity(vx, vy, vz);
      return this;
   }

   public BodyCreationSettings setMassPropertiesOverride(ConstMassProperties properties) {
      long bodySettingsVa = this.va();
      long propertiesVa = properties.targetVa();
      setMassPropertiesOverride(bodySettingsVa, propertiesVa);
      return this;
   }

   public BodyCreationSettings setMaxAngularVelocity(float maxSpeed) {
      long bodySettingsVa = this.va();
      setMaxAngularVelocity(bodySettingsVa, maxSpeed);
      return this;
   }

   public BodyCreationSettings setMaxLinearVelocity(float maxSpeed) {
      long bodySettingsVa = this.va();
      setMaxLinearVelocity(bodySettingsVa, maxSpeed);
      return this;
   }

   public BodyCreationSettings setMotionQuality(EMotionQuality motionQuality) {
      long bodySettingsVa = this.va();
      int motionQualityOrdinal = motionQuality.ordinal();
      setMotionQuality(bodySettingsVa, motionQualityOrdinal);
      return this;
   }

   public BodyCreationSettings setMotionType(EMotionType motionType) {
      long bodySettingsVa = this.va();
      int motionTypeOrdinal = motionType.ordinal();
      setMotionType(bodySettingsVa, motionTypeOrdinal);
      return this;
   }

   public BodyCreationSettings setNumPositionStepsOverride(int numSteps) {
      long bodySettingsVa = this.va();
      setNumPositionStepsOverride(bodySettingsVa, numSteps);
      return this;
   }

   public BodyCreationSettings setNumVelocityStepsOverride(int numSteps) {
      long bodySettingsVa = this.va();
      setNumVelocityStepsOverride(bodySettingsVa, numSteps);
      return this;
   }

   public BodyCreationSettings setObjectLayer(int objLayer) {
      assert objLayer >= 0 && objLayer < 65536 : "objLayer = " + objLayer;

      long bodySettingsVa = this.va();
      setObjectLayer(bodySettingsVa, objLayer);
      return this;
   }

   public BodyCreationSettings setOverrideMassProperties(EOverrideMassProperties setting) {
      long bodySettingsVa = this.va();
      int ordinal = setting.ordinal();
      setOverrideMassProperties(bodySettingsVa, ordinal);
      return this;
   }

   public BodyCreationSettings setPosition(double xx, double yy, double zz) {
      long bodySettingsVa = this.va();
      setPosition(bodySettingsVa, xx, yy, zz);
      return this;
   }

   public BodyCreationSettings setPosition(RVec3Arg location) {
      long bodySettingsVa = this.va();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      setPosition(bodySettingsVa, xx, yy, zz);
      return this;
   }

   public BodyCreationSettings setRestitution(float restitution) {
      long bodySettingsVa = this.va();
      setRestitution(bodySettingsVa, restitution);
      return this;
   }

   public BodyCreationSettings setRotation(float qx, float qy, float qz, float qw) {
      long bodySettingsVa = this.va();
      setRotation(bodySettingsVa, qx, qy, qz, qw);
      return this;
   }

   public BodyCreationSettings setRotation(QuatArg quat) {
      assert quat.isNormalized() : "length =" + quat.length();

      long bodySettingsVa = this.va();
      float qw = quat.getW();
      float qx = quat.getX();
      float qy = quat.getY();
      float qz = quat.getZ();
      setRotation(bodySettingsVa, qx, qy, qz, qw);
      return this;
   }

   public BodyCreationSettings setShape(ConstShape shape) {
      long bodySettingsVa = this.va();
      long shapeVa = shape == null ? 0L : shape.targetVaOrZero();
      setShape(bodySettingsVa, shapeVa);
      return this;
   }

   public BodyCreationSettings setShapeSettings(ConstShapeSettings shapeSettings) {
      long bodySettingsVa = this.va();
      long shapeSettingsVa = shapeSettings.targetVa();
      setShapeSettings(bodySettingsVa, shapeSettingsVa);
      return this;
   }

   public BodyCreationSettings setUseManifoldReduction(boolean setting) {
      long bodySettingsVa = this.va();
      setUseManifoldReduction(bodySettingsVa, setting);
      return this;
   }

   public BodyCreationSettings setUserData(long value) {
      long bodySettingsVa = this.va();
      setUserData(bodySettingsVa, value);
      return this;
   }

   public static BcsResult sRestoreWithChildren(StreamIn stream, IdToShapeMap shapeMap, IdToMaterialMap materialMap, IdToGroupFilterMap filterMap) {
      long streamVa = stream.va();
      long shapeMapVa = shapeMap.va();
      long materialMapVa = materialMap.va();
      long filterMapVa = filterMap.va();
      long resultVa = sRestoreWithChildren(streamVa, shapeMapVa, materialMapVa, filterMapVa);
      return new BcsResult(resultVa, true);
   }

   @Override
   public boolean getAllowDynamicOrKinematic() {
      long bodySettingsVa = this.va();
      return getAllowDynamicOrKinematic(bodySettingsVa);
   }

   @Override
   public int getAllowedDofs() {
      long bodySettingsVa = this.va();
      return getAllowedDofs(bodySettingsVa);
   }

   @Override
   public boolean getAllowSleeping() {
      long bodySettingsVa = this.va();
      return getAllowSleeping(bodySettingsVa);
   }

   @Override
   public float getAngularDamping() {
      long bodySettingsVa = this.va();
      return getAngularDamping(bodySettingsVa);
   }

   @Override
   public Vec3 getAngularVelocity() {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(bodySettingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getAngularVelocity(Vec3 storeResult) {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(bodySettingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public boolean getApplyGyroscopicForce() {
      long bodySettingsVa = this.va();
      return getApplyGyroscopicForce(bodySettingsVa);
   }

   @Override
   public boolean getCollideKinematicVsNonDynamic() {
      long bodySettingsVa = this.va();
      return getCollideKinematicVsNonDynamic(bodySettingsVa);
   }

   public CollisionGroup getCollisionGroup() {
      long bodySettingsVa = this.va();
      long groupVa = getCollisionGroup(bodySettingsVa);
      return new CollisionGroup(this, groupVa);
   }

   @Override
   public boolean getEnhancedInternalEdgeRemoval() {
      long bodySettingsVa = this.va();
      return getEnhancedInternalEdgeRemoval(bodySettingsVa);
   }

   @Override
   public float getFriction() {
      long bodySettingsVa = this.va();
      return getFriction(bodySettingsVa);
   }

   @Override
   public float getGravityFactor() {
      long bodySettingsVa = this.va();
      return getGravityFactor(bodySettingsVa);
   }

   @Override
   public float getInertiaMultiplier() {
      long bodySettingsVa = this.va();
      return getInertiaMultiplier(bodySettingsVa);
   }

   @Override
   public boolean getIsSensor() {
      long bodySettingsVa = this.va();
      return getIsSensor(bodySettingsVa);
   }

   @Override
   public float getLinearDamping() {
      long bodySettingsVa = this.va();
      return getLinearDamping(bodySettingsVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(bodySettingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(bodySettingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public MassProperties getMassProperties() {
      long bodySettingsVa = this.va();
      int omp = getOverrideMassProperties(bodySettingsVa);
      MassProperties result;
      if (omp != EOverrideMassProperties.MassAndInertiaProvided.ordinal() && getShape(bodySettingsVa) == 0L) {
         result = null;
      } else {
         long propertiesVa = getMassProperties(bodySettingsVa);
         result = new MassProperties(propertiesVa, true);
      }

      return result;
   }

   public MassProperties getMassPropertiesOverride() {
      long bodySettingsVa = this.va();
      long propertiesVa = getMassPropertiesOverride(bodySettingsVa);
      return new MassProperties(this, propertiesVa);
   }

   @Override
   public float getMaxAngularVelocity() {
      long bodySettingsVa = this.va();
      return getMaxAngularVelocity(bodySettingsVa);
   }

   @Override
   public float getMaxLinearVelocity() {
      long bodySettingsVa = this.va();
      return getMaxLinearVelocity(bodySettingsVa);
   }

   @Override
   public EMotionQuality getMotionQuality() {
      long bodySettingsVa = this.va();
      int ordinal = getMotionQuality(bodySettingsVa);
      return EMotionQuality.values()[ordinal];
   }

   @Override
   public EMotionType getMotionType() {
      long bodySettingsVa = this.va();
      int ordinal = getMotionType(bodySettingsVa);
      return EMotionType.values()[ordinal];
   }

   @Override
   public int getNumPositionStepsOverride() {
      long bodySettingsVa = this.va();
      return getNumPositionStepsOverride(bodySettingsVa);
   }

   @Override
   public int getNumVelocityStepsOverride() {
      long bodySettingsVa = this.va();
      return getNumVelocityStepsOverride(bodySettingsVa);
   }

   @Override
   public int getObjectLayer() {
      long bodySettingsVa = this.va();
      return getObjectLayer(bodySettingsVa);
   }

   @Override
   public EOverrideMassProperties getOverrideMassProperties() {
      long bodySettingsVa = this.va();
      int ordinal = getOverrideMassProperties(bodySettingsVa);
      return EOverrideMassProperties.values()[ordinal];
   }

   @Override
   public RVec3 getPosition() {
      long bodySettingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodySettingsVa, storeDoubles);
      RVec3 result = new RVec3(storeDoubles);

      assert Double.isFinite(result.xx()) : "xx = " + result.xx();

      assert Double.isFinite(result.yy()) : "yy = " + result.yy();

      assert Double.isFinite(result.zz()) : "zz = " + result.zz();

      return result;
   }

   @Override
   public void getPosition(RVec3 storeResult) {
      long bodySettingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodySettingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public float getRestitution() {
      long bodySettingsVa = this.va();
      return getRestitution(bodySettingsVa);
   }

   @Override
   public Quat getRotation() {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodySettingsVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public void getRotation(Quat storeResult) {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodySettingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public ConstShape getShape() {
      long bodySettingsVa = this.va();
      long shapeVa = getShape(bodySettingsVa);
      ConstShape result = Shape.newShape(shapeVa);
      return result;
   }

   @Override
   public ConstShapeSettings getShapeSettings() {
      long bodySettingsVa = this.va();
      long shapeSettingsVa = getShapeSettings(bodySettingsVa);
      ConstShapeSettings result = ShapeSettings.newShapeSettings(shapeSettingsVa);
      return result;
   }

   @Override
   public boolean getUseManifoldReduction() {
      long bodySettingsVa = this.va();
      return getUseManifoldReduction(bodySettingsVa);
   }

   @Override
   public long getUserData() {
      long bodySettingsVa = this.va();
      return getUserData(bodySettingsVa);
   }

   @Override
   public boolean hasMassProperties() {
      long bodySettingsVa = this.va();
      return hasMassProperties(bodySettingsVa);
   }

   @Override
   public boolean isEqual(ConstBodyCreationSettings other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long bodySettingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(bodySettingsVa, streamVa);
   }

   @Override
   public void saveWithChildren(StreamOut stream, ShapeToIdMap shapeMap, MaterialToIdMap materialMap, GroupFilterToIdMap filterMap) {
      long bodySettingsVa = this.va();
      long streamVa = stream.va();
      long shapeMapVa = shapeMap == null ? 0L : shapeMap.va();
      long materialMapVa = materialMap == null ? 0L : materialMap.va();
      long filterMapVa = filterMap == null ? 0L : filterMap.va();
      saveWithChildren(bodySettingsVa, streamVa, shapeMapVa, materialMapVa, filterMapVa);
   }

   final void setVirtualAddressAsOwner(long bodySettingsVa) {
      Runnable freeingAction = () -> free(bodySettingsVa);
      this.setVirtualAddress(bodySettingsVa, freeingAction);
   }

   private static native void assign(long var0, long var2);

   private static native long convertShapeSettings(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createFromShape(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, int var12, int var13
   );

   private static native long createFromShapeSettings(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, int var12, int var13
   );

   private static native void free(long var0);

   private static native boolean getAllowDynamicOrKinematic(long var0);

   private static native int getAllowedDofs(long var0);

   private static native boolean getAllowSleeping(long var0);

   private static native float getAngularDamping(long var0);

   private static native void getAngularVelocity(long var0, FloatBuffer var2);

   private static native boolean getApplyGyroscopicForce(long var0);

   private static native boolean getCollideKinematicVsNonDynamic(long var0);

   private static native long getCollisionGroup(long var0);

   private static native boolean getEnhancedInternalEdgeRemoval(long var0);

   private static native float getFriction(long var0);

   private static native float getGravityFactor(long var0);

   private static native float getInertiaMultiplier(long var0);

   private static native boolean getIsSensor(long var0);

   private static native float getLinearDamping(long var0);

   private static native void getLinearVelocity(long var0, FloatBuffer var2);

   private static native long getMassProperties(long var0);

   private static native long getMassPropertiesOverride(long var0);

   private static native float getMaxAngularVelocity(long var0);

   private static native float getMaxLinearVelocity(long var0);

   private static native int getMotionQuality(long var0);

   private static native int getMotionType(long var0);

   private static native int getNumPositionStepsOverride(long var0);

   private static native int getNumVelocityStepsOverride(long var0);

   private static native int getObjectLayer(long var0);

   private static native int getOverrideMassProperties(long var0);

   private static native void getPosition(long var0, DoubleBuffer var2);

   private static native float getRestitution(long var0);

   private static native void getRotation(long var0, FloatBuffer var2);

   private static native long getShape(long var0);

   private static native long getShapeSettings(long var0);

   private static native boolean getUseManifoldReduction(long var0);

   private static native long getUserData(long var0);

   private static native boolean hasMassProperties(long var0);

   private static native boolean isEqual(long var0, long var2);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void saveWithChildren(long var0, long var2, long var4, long var6, long var8);

   private static native void setAllowDynamicOrKinematic(long var0, boolean var2);

   private static native void setAllowedDofs(long var0, int var2);

   private static native void setAllowSleeping(long var0, boolean var2);

   private static native void setAngularDamping(long var0, float var2);

   private static native void setAngularVelocity(long var0, float var2, float var3, float var4);

   private static native void setApplyGyroscopicForce(long var0, boolean var2);

   private static native void setCollideKinematicVsNonDynamic(long var0, boolean var2);

   private static native void setCollisionGroup(long var0, long var2);

   private static native void setEnhancedInternalEdgeRemoval(long var0, boolean var2);

   private static native void setFriction(long var0, float var2);

   private static native void setGravityFactor(long var0, float var2);

   private static native void setInertiaMultiplier(long var0, float var2);

   private static native void setIsSensor(long var0, boolean var2);

   private static native void setLinearDamping(long var0, float var2);

   private static native void setLinearVelocity(long var0, float var2, float var3, float var4);

   private static native void setMassPropertiesOverride(long var0, long var2);

   private static native void setMaxAngularVelocity(long var0, float var2);

   private static native void setMaxLinearVelocity(long var0, float var2);

   private static native void setMotionQuality(long var0, int var2);

   private static native void setMotionType(long var0, int var2);

   private static native void setNumPositionStepsOverride(long var0, int var2);

   private static native void setNumVelocityStepsOverride(long var0, int var2);

   private static native void setObjectLayer(long var0, int var2);

   private static native void setOverrideMassProperties(long var0, int var2);

   private static native void setPosition(long var0, double var2, double var4, double var6);

   private static native void setRestitution(long var0, float var2);

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5);

   private static native void setShape(long var0, long var2);

   private static native void setShapeSettings(long var0, long var2);

   private static native void setUseManifoldReduction(long var0, boolean var2);

   private static native void setUserData(long var0, long var2);

   private static native long sRestoreWithChildren(long var0, long var2, long var4, long var6);
}
