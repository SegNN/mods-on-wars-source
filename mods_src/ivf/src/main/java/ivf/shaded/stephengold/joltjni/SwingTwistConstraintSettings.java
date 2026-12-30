package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.ESwingType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class SwingTwistConstraintSettings extends TwoBodyConstraintSettings {
   public SwingTwistConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.SwingTwist);
   }

   SwingTwistConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.SwingTwist);
   }

   public SwingTwistConstraintSettings(SwingTwistConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.SwingTwist);
   }

   public float getMaxFrictionTorque() {
      long settingsVa = this.va();
      return getMaxFrictionTorque(settingsVa);
   }

   public float getNormalHalfConeAngle() {
      long settingsVa = this.va();
      return getNormalHalfConeAngle(settingsVa);
   }

   public Vec3 getPlaneAxis1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPlaneAxis1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getPlaneAxis1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPlaneAxis1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getPlaneAxis2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPlaneAxis2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getPlaneAxis2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPlaneAxis2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public float getPlaneHalfConeAngle() {
      long settingsVa = this.va();
      return getPlaneHalfConeAngle(settingsVa);
   }

   public RVec3 getPosition1() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition1(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getPosition1(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition1(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public RVec3 getPosition2() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition2(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getPosition2(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition2(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
   }

   public MotorSettings getSwingMotorSettings() {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = getSwingMotorSettings(constraintSettingsVa);
      return new MotorSettings(this, motorSettingsVa);
   }

   public ESwingType getSwingType() {
      long settingsVa = this.va();
      int ordinal = getSwingType(settingsVa);
      return ESwingType.values()[ordinal];
   }

   public Vec3 getTwistAxis1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTwistAxis1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTwistAxis1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTwistAxis1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getTwistAxis2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTwistAxis2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTwistAxis2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTwistAxis2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public float getTwistMaxAngle() {
      long settingsVa = this.va();
      return getTwistMaxAngle(settingsVa);
   }

   public float getTwistMinAngle() {
      long settingsVa = this.va();
      return getTwistMinAngle(settingsVa);
   }

   public MotorSettings getTwistMotorSettings() {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = getTwistMotorSettings(constraintSettingsVa);
      return new MotorSettings(this, motorSettingsVa);
   }

   public void set(SwingTwistConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setMaxFrictionTorque(float torque) {
      long settingsVa = this.va();
      setMaxFrictionTorque(settingsVa, torque);
   }

   public void setNormalHalfConeAngle(float angle) {
      long settingsVa = this.va();
      setNormalHalfConeAngle(settingsVa, angle);
   }

   public void setPlaneAxis1(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setPlaneAxis1(settingsVa, dx, dy, dz);
   }

   public Vec3Arg setPlaneAxis1(Vec3Arg axisDirection) {
      long settingsVa = this.va();
      float dx = axisDirection.getX();
      float dy = axisDirection.getY();
      float dz = axisDirection.getZ();
      setPlaneAxis1(settingsVa, dx, dy, dz);
      return axisDirection;
   }

   public void setPlaneAxis2(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setPlaneAxis2(settingsVa, dx, dy, dz);
   }

   public Vec3Arg setPlaneAxis2(Vec3Arg axisDirection) {
      long settingsVa = this.va();
      float dx = axisDirection.getX();
      float dy = axisDirection.getY();
      float dz = axisDirection.getZ();
      setPlaneAxis2(settingsVa, dx, dy, dz);
      return axisDirection;
   }

   public void setPlaneHalfConeAngle(float angle) {
      long settingsVa = this.va();
      setPlaneHalfConeAngle(settingsVa, angle);
   }

   public void setPosition1(double locX, double locY, double locZ) {
      long settingsVa = this.va();
      setPosition1(settingsVa, locX, locY, locZ);
   }

   public RVec3Arg setPosition1(RVec3Arg location) {
      long settingsVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setPosition1(settingsVa, locX, locY, locZ);
      return location;
   }

   public void setPosition2(double locX, double locY, double locZ) {
      long settingsVa = this.va();
      setPosition2(settingsVa, locX, locY, locZ);
   }

   public RVec3Arg setPosition2(RVec3Arg location) {
      long settingsVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setPosition2(settingsVa, locX, locY, locZ);
      return location;
   }

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   public MotorSettings setSwingMotorSettings(MotorSettings motorSettings) {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = motorSettings.va();
      setSwingMotorSettings(constraintSettingsVa, motorSettingsVa);
      return motorSettings;
   }

   public void setSwingType(ESwingType swingType) {
      long settingsVa = this.va();
      int ordinal = swingType.ordinal();
      setSwingType(settingsVa, ordinal);
   }

   public void setTwistAxis1(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setTwistAxis1(settingsVa, dx, dy, dz);
   }

   public Vec3Arg setTwistAxis1(Vec3Arg axisDirection) {
      long settingsVa = this.va();
      float dx = axisDirection.getX();
      float dy = axisDirection.getY();
      float dz = axisDirection.getZ();
      setTwistAxis1(settingsVa, dx, dy, dz);
      return axisDirection;
   }

   public void setTwistAxis2(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setTwistAxis2(settingsVa, dx, dy, dz);
   }

   public Vec3Arg setTwistAxis2(Vec3Arg axisDirection) {
      long settingsVa = this.va();
      float dx = axisDirection.getX();
      float dy = axisDirection.getY();
      float dz = axisDirection.getZ();
      setTwistAxis2(settingsVa, dx, dy, dz);
      return axisDirection;
   }

   public void setTwistMaxAngle(float angle) {
      long settingsVa = this.va();
      setTwistMaxAngle(settingsVa, angle);
   }

   public void setTwistMinAngle(float angle) {
      long settingsVa = this.va();
      setTwistMinAngle(settingsVa, angle);
   }

   public MotorSettings setTwistMotorSettings(MotorSettings motorSettings) {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = motorSettings.va();
      setTwistMotorSettings(constraintSettingsVa, motorSettingsVa);
      return motorSettings;
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getMaxFrictionTorque(long var0);

   private static native float getNormalHalfConeAngle(long var0);

   private static native void getPlaneAxis1(long var0, FloatBuffer var2);

   private static native void getPlaneAxis2(long var0, FloatBuffer var2);

   private static native float getPlaneHalfConeAngle(long var0);

   private static native void getPosition1(long var0, DoubleBuffer var2);

   private static native void getPosition2(long var0, DoubleBuffer var2);

   private static native int getSpace(long var0);

   private static native long getSwingMotorSettings(long var0);

   private static native int getSwingType(long var0);

   private static native void getTwistAxis1(long var0, FloatBuffer var2);

   private static native void getTwistAxis2(long var0, FloatBuffer var2);

   private static native float getTwistMaxAngle(long var0);

   private static native float getTwistMinAngle(long var0);

   private static native long getTwistMotorSettings(long var0);

   private static native void setMaxFrictionTorque(long var0, float var2);

   private static native void setNormalHalfConeAngle(long var0, float var2);

   private static native void setPlaneAxis1(long var0, float var2, float var3, float var4);

   private static native void setPlaneAxis2(long var0, float var2, float var3, float var4);

   private static native void setPlaneHalfConeAngle(long var0, float var2);

   private static native void setPosition1(long var0, double var2, double var4, double var6);

   private static native void setPosition2(long var0, double var2, double var4, double var6);

   private static native void setSpace(long var0, int var2);

   private static native void setSwingMotorSettings(long var0, long var2);

   private static native void setSwingType(long var0, int var2);

   private static native void setTwistAxis1(long var0, float var2, float var3, float var4);

   private static native void setTwistAxis2(long var0, float var2, float var3, float var4);

   private static native void setTwistMaxAngle(long var0, float var2);

   private static native void setTwistMinAngle(long var0, float var2);

   private static native void setTwistMotorSettings(long var0, long var2);
}
