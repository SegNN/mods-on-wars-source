package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstMotorSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstSpringSettings;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class SliderConstraintSettings extends TwoBodyConstraintSettings {
   public SliderConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Slider);
   }

   SliderConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Slider);
   }

   public SliderConstraintSettings(SliderConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Slider);
   }

   public boolean getAutoDetectPoint() {
      long settingsVa = this.va();
      return getAutoDetectPoint(settingsVa);
   }

   public float getLimitsMax() {
      long settingsVa = this.va();
      return getLimitsMax(settingsVa);
   }

   public float getLimitsMin() {
      long settingsVa = this.va();
      return getLimitsMin(settingsVa);
   }

   public SpringSettings getLimitsSpringSettings() {
      long constraintSettingsVa = this.va();
      long springSettingsVa = getLimitsSpringSettings(constraintSettingsVa);
      return new SpringSettings(this, springSettingsVa);
   }

   public float getMaxFrictionForce() {
      long settingsVa = this.va();
      return getMaxFrictionForce(settingsVa);
   }

   public MotorSettings getMotorSettings() {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = getMotorSettings(constraintSettingsVa);
      return new MotorSettings(this, motorSettingsVa);
   }

   public Vec3 getNormalAxis1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getNormalAxis1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getNormalAxis1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getNormalAxis1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getNormalAxis2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getNormalAxis2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getNormalAxis2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getNormalAxis2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public RVec3 getPoint1() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPoint1(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getPoint1(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPoint1(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public RVec3 getPoint2() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPoint2(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getPoint2(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPoint2(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public Vec3 getSliderAxis1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSliderAxis1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getSliderAxis1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSliderAxis1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getSliderAxis2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSliderAxis2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getSliderAxis2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSliderAxis2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
   }

   public void set(SliderConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setAutoDetectPoint(boolean setting) {
      long settingsVa = this.va();
      setAutoDetectPoint(settingsVa, setting);
   }

   public void setLimitsMax(float limit) {
      long settingsVa = this.va();
      setLimitsMax(settingsVa, limit);
   }

   public void setLimitsMin(float limit) {
      long settingsVa = this.va();
      setLimitsMin(settingsVa, limit);
   }

   public void setLimitsSpringSettings(ConstSpringSettings springSettings) {
      long constraintSettingsVa = this.va();
      long springSettingsVa = springSettings.targetVa();
      setLimitsSpringSettings(constraintSettingsVa, springSettingsVa);
   }

   public void setMaxFrictionForce(float force) {
      long settingsVa = this.va();
      setMaxFrictionForce(settingsVa, force);
   }

   public void setMotorSettings(ConstMotorSettings motorSettings) {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = motorSettings.targetVa();
      setMotorSettings(constraintSettingsVa, motorSettingsVa);
   }

   public void setNormalAxis1(float x, float y, float z) {
      long settingsVa = this.va();
      setNormalAxis1(settingsVa, x, y, z);
   }

   public Vec3Arg setNormalAxis1(Vec3Arg direction) {
      long settingsVa = this.va();
      float x = direction.getX();
      float y = direction.getY();
      float z = direction.getZ();
      setNormalAxis1(settingsVa, x, y, z);
      return direction;
   }

   public void setNormalAxis2(float x, float y, float z) {
      long settingsVa = this.va();
      setNormalAxis2(settingsVa, x, y, z);
   }

   public Vec3Arg setNormalAxis2(Vec3Arg direction) {
      long settingsVa = this.va();
      float x = direction.getX();
      float y = direction.getY();
      float z = direction.getZ();
      setNormalAxis2(settingsVa, x, y, z);
      return direction;
   }

   public void setPoint1(double x, double y, double z) {
      long settingsVa = this.va();
      setPoint1(settingsVa, x, y, z);
   }

   public RVec3Arg setPoint1(RVec3Arg location) {
      long settingsVa = this.va();
      double x = location.xx();
      double y = location.yy();
      double z = location.zz();
      setPoint1(settingsVa, x, y, z);
      return location;
   }

   public void setPoint2(double x, double y, double z) {
      long settingsVa = this.va();
      setPoint2(settingsVa, x, y, z);
   }

   public RVec3Arg setPoint2(RVec3Arg location) {
      long settingsVa = this.va();
      double x = location.xx();
      double y = location.yy();
      double z = location.zz();
      setPoint2(settingsVa, x, y, z);
      return location;
   }

   public void setSliderAxis(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setSliderAxis(settingsVa, dx, dy, dz);
   }

   public void setSliderAxis(Vec3Arg sliderAxis) {
      long settingsVa = this.va();
      float dx = sliderAxis.getX();
      float dy = sliderAxis.getY();
      float dz = sliderAxis.getZ();
      setSliderAxis(settingsVa, dx, dy, dz);
   }

   public void setSliderAxis1(float x, float y, float z) {
      long settingsVa = this.va();
      setSliderAxis1(settingsVa, x, y, z);
   }

   public Vec3Arg setSliderAxis1(Vec3Arg direction) {
      long settingsVa = this.va();
      float x = direction.getX();
      float y = direction.getY();
      float z = direction.getZ();
      setSliderAxis1(settingsVa, x, y, z);
      return direction;
   }

   public void setSliderAxis2(float x, float y, float z) {
      long settingsVa = this.va();
      setSliderAxis2(settingsVa, x, y, z);
   }

   public Vec3Arg setSliderAxis2(Vec3Arg direction) {
      long settingsVa = this.va();
      float x = direction.getX();
      float y = direction.getY();
      float z = direction.getZ();
      setSliderAxis2(settingsVa, x, y, z);
      return direction;
   }

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native boolean getAutoDetectPoint(long var0);

   private static native float getLimitsMax(long var0);

   private static native float getLimitsMin(long var0);

   private static native long getLimitsSpringSettings(long var0);

   private static native float getMaxFrictionForce(long var0);

   private static native long getMotorSettings(long var0);

   private static native void getNormalAxis1(long var0, FloatBuffer var2);

   private static native void getNormalAxis2(long var0, FloatBuffer var2);

   private static native void getPoint1(long var0, DoubleBuffer var2);

   private static native void getPoint2(long var0, DoubleBuffer var2);

   private static native void getSliderAxis1(long var0, FloatBuffer var2);

   private static native void getSliderAxis2(long var0, FloatBuffer var2);

   private static native int getSpace(long var0);

   private static native void setAutoDetectPoint(long var0, boolean var2);

   private static native void setLimitsMax(long var0, float var2);

   private static native void setLimitsMin(long var0, float var2);

   private static native void setLimitsSpringSettings(long var0, long var2);

   private static native void setMaxFrictionForce(long var0, float var2);

   private static native void setMotorSettings(long var0, long var2);

   private static native void setNormalAxis1(long var0, float var2, float var3, float var4);

   private static native void setNormalAxis2(long var0, float var2, float var3, float var4);

   private static native void setPoint1(long var0, double var2, double var4, double var6);

   private static native void setPoint2(long var0, double var2, double var4, double var6);

   private static native void setSliderAxis(long var0, float var2, float var3, float var4);

   private static native void setSliderAxis1(long var0, float var2, float var3, float var4);

   private static native void setSliderAxis2(long var0, float var2, float var3, float var4);

   private static native void setSpace(long var0, int var2);
}
