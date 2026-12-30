package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EAxis;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.ESwingType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class SixDofConstraintSettings extends TwoBodyConstraintSettings {
   public SixDofConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.SixDof);
   }

   SixDofConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.SixDof);
   }

   public SixDofConstraintSettings(SixDofConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.SixDof);
   }

   public Vec3 getAxisX1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisX1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAxisX1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisX1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getAxisX2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisX2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAxisX2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisX2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getAxisY1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisY1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAxisY1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisY1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getAxisY2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisY2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getAxisY2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisY2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public float getLimitMax(EAxis dof) {
      int dofIndex = dof.ordinal();
      return this.getLimitMax(dofIndex);
   }

   public float getLimitMax(int dofIndex) {
      long settingsVa = this.va();
      return getLimitMax(settingsVa, dofIndex);
   }

   public float getLimitMin(EAxis dof) {
      int dofIndex = dof.ordinal();
      return this.getLimitMin(dofIndex);
   }

   public float getLimitMin(int dofIndex) {
      long settingsVa = this.va();
      return getLimitMin(settingsVa, dofIndex);
   }

   public SpringSettings getLimitsSpringSettings(EAxis translationDof) {
      long constraintSettingsVa = this.va();
      int dofIndex = translationDof.ordinal();

      assert dofIndex < 3 : dofIndex;

      long springSettingsVa = getLimitsSpringSettings(constraintSettingsVa, dofIndex);
      return new SpringSettings(this, springSettingsVa);
   }

   public float getMaxFriction(EAxis dof) {
      long settingsVa = this.va();
      int dofIndex = dof.ordinal();
      return getMaxFriction(settingsVa, dofIndex);
   }

   public MotorSettings getMotorSettings(EAxis dof) {
      int dofIndex = dof.ordinal();
      return this.getMotorSettings(dofIndex);
   }

   public MotorSettings getMotorSettings(int dofIndex) {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = getMotorSettings(constraintSettingsVa, dofIndex);
      return new MotorSettings(this, motorSettingsVa);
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

   public ESwingType getSwingType() {
      long settingsVa = this.va();
      int ordinal = getSwingType(settingsVa);
      return ESwingType.values()[ordinal];
   }

   public boolean isFixedAxis(EAxis dof) {
      long settingsVa = this.va();
      int dofIndex = dof.ordinal();
      return isFixedAxis(settingsVa, dofIndex);
   }

   public boolean isFreeAxis(EAxis dof) {
      long settingsVa = this.va();
      int dofIndex = dof.ordinal();
      return isFreeAxis(settingsVa, dofIndex);
   }

   public void makeFixedAxis(EAxis dof) {
      int dofIndex = dof.ordinal();
      this.makeFixedAxis(dofIndex);
   }

   public void makeFixedAxis(int dofIndex) {
      long settingsVa = this.va();
      makeFixedAxis(settingsVa, dofIndex);
   }

   public void makeFreeAxis(EAxis dof) {
      int dofIndex = dof.ordinal();
      this.makeFreeAxis(dofIndex);
   }

   public void makeFreeAxis(int dofIndex) {
      long settingsVa = this.va();
      makeFreeAxis(settingsVa, dofIndex);
   }

   public void set(SixDofConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setAxisX1(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisX1(settingsVa, x, y, z);
   }

   public Vec3Arg setAxisX1(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisX1(settingsVa, x, y, z);
      return axis;
   }

   public void setAxisX2(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisX2(settingsVa, x, y, z);
   }

   public Vec3Arg setAxisX2(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisX2(settingsVa, x, y, z);
      return axis;
   }

   public void setAxisY1(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisY1(settingsVa, x, y, z);
   }

   public Vec3Arg setAxisY1(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisY1(settingsVa, x, y, z);
      return axis;
   }

   public void setAxisY2(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisY2(settingsVa, x, y, z);
   }

   public Vec3Arg setAxisY2(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisY2(settingsVa, x, y, z);
      return axis;
   }

   public void setLimitedAxis(EAxis dof, float min, float max) {
      int dofIndex = dof.ordinal();
      this.setLimitedAxis(dofIndex, min, max);
   }

   public void setLimitedAxis(int dofIndex, float min, float max) {
      long settingsVa = this.va();
      setLimitedAxis(settingsVa, dofIndex, min, max);
   }

   public void setLimitMax(EAxis dof, float max) {
      long settingsVa = this.va();
      int dofIndex = dof.ordinal();
      setLimitMax(settingsVa, dofIndex, max);
   }

   public void setLimitMin(EAxis dof, float min) {
      long settingsVa = this.va();
      int dofIndex = dof.ordinal();
      setLimitMin(settingsVa, dofIndex, min);
   }

   public void setMaxFriction(EAxis dof, float friction) {
      long settingsVa = this.va();
      int dofIndex = dof.ordinal();
      setMaxFriction(settingsVa, dofIndex, friction);
   }

   public MotorSettings setMotorSettings(EAxis dof, MotorSettings motorSettings) {
      int dofIndex = dof.ordinal();
      this.setMotorSettings(dofIndex, motorSettings);
      return motorSettings;
   }

   public void setMotorSettings(int dofIndex, MotorSettings motorSettings) {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = motorSettings.va();
      setMotorSettings(constraintSettingsVa, dofIndex, motorSettingsVa);
   }

   public void setPosition1(double x, double y, double z) {
      long settingsVa = this.va();
      setPosition1(settingsVa, x, y, z);
   }

   public RVec3Arg setPosition1(RVec3Arg location) {
      long settingsVa = this.va();
      double x = location.xx();
      double y = location.yy();
      double z = location.zz();
      setPosition1(settingsVa, x, y, z);
      return location;
   }

   public void setPosition2(double x, double y, double z) {
      long settingsVa = this.va();
      setPosition2(settingsVa, x, y, z);
   }

   public RVec3Arg setPosition2(RVec3Arg location) {
      long settingsVa = this.va();
      double x = location.xx();
      double y = location.yy();
      double z = location.zz();
      setPosition2(settingsVa, x, y, z);
      return location;
   }

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   public void setSwingType(ESwingType swingType) {
      long settingsVa = this.va();
      int ordinal = swingType.ordinal();
      setSwingType(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void getAxisX1(long var0, FloatBuffer var2);

   private static native void getAxisX2(long var0, FloatBuffer var2);

   private static native void getAxisY1(long var0, FloatBuffer var2);

   private static native void getAxisY2(long var0, FloatBuffer var2);

   private static native float getLimitMax(long var0, int var2);

   private static native float getLimitMin(long var0, int var2);

   private static native long getLimitsSpringSettings(long var0, int var2);

   private static native float getMaxFriction(long var0, int var2);

   private static native long getMotorSettings(long var0, int var2);

   private static native void getPosition1(long var0, DoubleBuffer var2);

   private static native void getPosition2(long var0, DoubleBuffer var2);

   private static native int getSpace(long var0);

   private static native int getSwingType(long var0);

   private static native boolean isFixedAxis(long var0, int var2);

   private static native boolean isFreeAxis(long var0, int var2);

   private static native void makeFixedAxis(long var0, int var2);

   private static native void makeFreeAxis(long var0, int var2);

   private static native void setAxisX1(long var0, float var2, float var3, float var4);

   private static native void setAxisX2(long var0, float var2, float var3, float var4);

   private static native void setAxisY1(long var0, float var2, float var3, float var4);

   private static native void setAxisY2(long var0, float var2, float var3, float var4);

   private static native void setLimitedAxis(long var0, int var2, float var3, float var4);

   private static native void setLimitMax(long var0, int var2, float var3);

   private static native void setLimitMin(long var0, int var2, float var3);

   private static native void setMaxFriction(long var0, int var2, float var3);

   private static native void setMotorSettings(long var0, int var2, long var3);

   private static native void setPosition1(long var0, double var2, double var4, double var6);

   private static native void setPosition2(long var0, double var2, double var4, double var6);

   private static native void setSpace(long var0, int var2);

   private static native void setSwingType(long var0, int var2);
}
