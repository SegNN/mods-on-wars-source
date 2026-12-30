package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class FixedConstraintSettings extends TwoBodyConstraintSettings {
   public FixedConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Fixed);
   }

   public FixedConstraintSettings(FixedConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Fixed);
   }

   FixedConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Fixed);
   }

   public boolean getAutoDetectPoint() {
      long settingsVa = this.va();
      return getAutoDetectPoint(settingsVa);
   }

   public Vec3 getAxisX1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisX1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getAxisX2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisX2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getAxisY1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisY1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getAxisY2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAxisY2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public RVec3 getPoint1() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPoint1(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public RVec3 getPoint2() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPoint2(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
   }

   public void set(FixedConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setAutoDetectPoint(boolean setting) {
      long settingsVa = this.va();
      setAutoDetectPoint(settingsVa, setting);
   }

   public void setAxisX1(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisX1(settingsVa, x, y, z);
   }

   public void setAxisX1(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisX1(settingsVa, x, y, z);
   }

   public void setAxisX2(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisX2(settingsVa, x, y, z);
   }

   public void setAxisX2(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisX2(settingsVa, x, y, z);
   }

   public void setAxisY1(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisY1(settingsVa, x, y, z);
   }

   public void setAxisY1(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisY1(settingsVa, x, y, z);
   }

   public void setAxisY2(float x, float y, float z) {
      long settingsVa = this.va();
      setAxisY2(settingsVa, x, y, z);
   }

   public void setAxisY2(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setAxisY2(settingsVa, x, y, z);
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

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native boolean getAutoDetectPoint(long var0);

   private static native void getAxisX1(long var0, FloatBuffer var2);

   private static native void getAxisX2(long var0, FloatBuffer var2);

   private static native void getAxisY1(long var0, FloatBuffer var2);

   private static native void getAxisY2(long var0, FloatBuffer var2);

   private static native void getPoint1(long var0, DoubleBuffer var2);

   private static native void getPoint2(long var0, DoubleBuffer var2);

   private static native int getSpace(long var0);

   private static native void setAutoDetectPoint(long var0, boolean var2);

   private static native void setAxisX1(long var0, float var2, float var3, float var4);

   private static native void setAxisX2(long var0, float var2, float var3, float var4);

   private static native void setAxisY1(long var0, float var2, float var3, float var4);

   private static native void setAxisY2(long var0, float var2, float var3, float var4);

   private static native void setPoint1(long var0, double var2, double var4, double var6);

   private static native void setPoint2(long var0, double var2, double var4, double var6);

   private static native void setSpace(long var0, int var2);
}
