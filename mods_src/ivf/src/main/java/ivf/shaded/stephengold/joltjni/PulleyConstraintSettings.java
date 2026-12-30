package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import java.nio.DoubleBuffer;

public class PulleyConstraintSettings extends TwoBodyConstraintSettings {
   public PulleyConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Pulley);
   }

   PulleyConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Pulley);
   }

   public PulleyConstraintSettings(PulleyConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Pulley);
   }

   public RVec3 getBodyPoint1() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBodyPoint1(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getBodyPoint1(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBodyPoint1(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public RVec3 getBodyPoint2() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBodyPoint2(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getBodyPoint2(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBodyPoint2(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public RVec3 getFixedPoint1() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getFixedPoint1(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getFixedPoint1(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getFixedPoint1(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public RVec3 getFixedPoint2() {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getFixedPoint2(settingsVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public void getFixedPoint2(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getFixedPoint2(settingsVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   public float getMaxLength() {
      long settingsVa = this.va();
      return getMaxLength(settingsVa);
   }

   public float getMinLength() {
      long settingsVa = this.va();
      return getMinLength(settingsVa);
   }

   public float getRatio() {
      long settingsVa = this.va();
      return getRatio(settingsVa);
   }

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
   }

   public void set(PulleyConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setBodyPoint1(double x, double y, double z) {
      long settingsVa = this.va();
      setBodyPoint1(settingsVa, x, y, z);
   }

   public void setBodyPoint1(RVec3Arg location) {
      long settingsVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setBodyPoint1(settingsVa, locX, locY, locZ);
   }

   public void setBodyPoint2(double x, double y, double z) {
      long settingsVa = this.va();
      setBodyPoint2(settingsVa, x, y, z);
   }

   public void setBodyPoint2(RVec3Arg location) {
      long settingsVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setBodyPoint2(settingsVa, locX, locY, locZ);
   }

   public void setFixedPoint1(double x, double y, double z) {
      long settingsVa = this.va();
      setFixedPoint1(settingsVa, x, y, z);
   }

   public void setFixedPoint1(RVec3Arg location) {
      long settingsVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setFixedPoint1(settingsVa, locX, locY, locZ);
   }

   public void setFixedPoint2(double x, double y, double z) {
      long settingsVa = this.va();
      setFixedPoint2(settingsVa, x, y, z);
   }

   public void setFixedPoint2(RVec3Arg location) {
      long settingsVa = this.va();
      double locX = location.xx();
      double locY = location.yy();
      double locZ = location.zz();
      setFixedPoint2(settingsVa, locX, locY, locZ);
   }

   public float setMaxLength(float length) {
      long settingsVa = this.va();
      setMaxLength(settingsVa, length);
      return length;
   }

   public float setMinLength(float length) {
      long settingsVa = this.va();
      setMinLength(settingsVa, length);
      return length;
   }

   public void setRatio(float ratio) {
      long settingsVa = this.va();
      setRatio(settingsVa, ratio);
   }

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void getBodyPoint1(long var0, DoubleBuffer var2);

   private static native void getBodyPoint2(long var0, DoubleBuffer var2);

   private static native void getFixedPoint1(long var0, DoubleBuffer var2);

   private static native void getFixedPoint2(long var0, DoubleBuffer var2);

   private static native float getMaxLength(long var0);

   private static native float getMinLength(long var0);

   private static native float getRatio(long var0);

   private static native int getSpace(long var0);

   private static native void setBodyPoint1(long var0, double var2, double var4, double var6);

   private static native void setBodyPoint2(long var0, double var2, double var4, double var6);

   private static native void setFixedPoint1(long var0, double var2, double var4, double var6);

   private static native void setFixedPoint2(long var0, double var2, double var4, double var6);

   private static native void setMaxLength(long var0, float var2);

   private static native void setMinLength(long var0, float var2);

   private static native void setRatio(long var0, float var2);

   private static native void setSpace(long var0, int var2);
}
