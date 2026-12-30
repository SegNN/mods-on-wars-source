package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class ConeConstraintSettings extends TwoBodyConstraintSettings {
   public ConeConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Cone);
   }

   public ConeConstraintSettings(ConeConstraintSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Cone);
   }

   ConeConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Cone);
   }

   public float getHalfConeAngle() {
      long settingsVa = this.va();
      return getHalfConeAngle(settingsVa);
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

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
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

   public void set(ConeConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setHalfConeAngle(float halfAngle) {
      long settingsVa = this.va();
      setHalfConeAngle(settingsVa, halfAngle);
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

   public void setTwistAxis1(float x, float y, float z) {
      long settingsVa = this.va();
      setTwistAxis1(settingsVa, x, y, z);
   }

   public Vec3Arg setTwistAxis1(Vec3Arg direction) {
      long settingsVa = this.va();
      float x = direction.getX();
      float y = direction.getY();
      float z = direction.getZ();
      setTwistAxis1(settingsVa, x, y, z);
      return direction;
   }

   public void setTwistAxis2(float x, float y, float z) {
      long settingsVa = this.va();
      setTwistAxis2(settingsVa, x, y, z);
   }

   public Vec3Arg setTwistAxis2(Vec3Arg direction) {
      long settingsVa = this.va();
      float x = direction.getX();
      float y = direction.getY();
      float z = direction.getZ();
      setTwistAxis2(settingsVa, x, y, z);
      return direction;
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getHalfConeAngle(long var0);

   private static native void getPoint1(long var0, DoubleBuffer var2);

   private static native void getPoint2(long var0, DoubleBuffer var2);

   private static native int getSpace(long var0);

   private static native void getTwistAxis1(long var0, FloatBuffer var2);

   private static native void getTwistAxis2(long var0, FloatBuffer var2);

   private static native void setHalfConeAngle(long var0, float var2);

   private static native void setPoint1(long var0, double var2, double var4, double var6);

   private static native void setPoint2(long var0, double var2, double var4, double var6);

   private static native void setSpace(long var0, int var2);

   private static native void setTwistAxis1(long var0, float var2, float var3, float var4);

   private static native void setTwistAxis2(long var0, float var2, float var3, float var4);
}
