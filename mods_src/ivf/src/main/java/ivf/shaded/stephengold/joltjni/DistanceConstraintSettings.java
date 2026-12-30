package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import java.nio.DoubleBuffer;

public class DistanceConstraintSettings extends TwoBodyConstraintSettings {
   public DistanceConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Distance);
   }

   public DistanceConstraintSettings(DistanceConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Distance);
   }

   DistanceConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Distance);
   }

   public SpringSettings getLimitsSpringSettings() {
      long constraintSettingsVa = this.va();
      long springSettingsVa = getLimitsSpringSettings(constraintSettingsVa);
      return new SpringSettings(this, springSettingsVa);
   }

   public float getMaxDistance() {
      long settingsVa = this.va();
      return getMaxDistance(settingsVa);
   }

   public float getMinDistance() {
      long settingsVa = this.va();
      return getMinDistance(settingsVa);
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

   public void set(DistanceConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setMaxDistance(float distance) {
      long settingsVa = this.va();
      setMaxDistance(settingsVa, distance);
   }

   public void setMinDistance(float distance) {
      long settingsVa = this.va();
      setMinDistance(settingsVa, distance);
   }

   public void setPoint1(double xx, double yy, double zz) {
      long settingsVa = this.va();
      setPoint1(settingsVa, xx, yy, zz);
   }

   public RVec3Arg setPoint1(RVec3Arg location) {
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      this.setPoint1(xx, yy, zz);
      return location;
   }

   public void setPoint2(double xx, double yy, double zz) {
      long settingsVa = this.va();
      setPoint2(settingsVa, xx, yy, zz);
   }

   public RVec3Arg setPoint2(RVec3Arg location) {
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      this.setPoint2(xx, yy, zz);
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

   private static native long getLimitsSpringSettings(long var0);

   private static native float getMaxDistance(long var0);

   private static native float getMinDistance(long var0);

   private static native void getPoint1(long var0, DoubleBuffer var2);

   private static native void getPoint2(long var0, DoubleBuffer var2);

   private static native int getSpace(long var0);

   private static native void setMaxDistance(long var0, float var2);

   private static native void setMinDistance(long var0, float var2);

   private static native void setPoint1(long var0, double var2, double var4, double var6);

   private static native void setPoint2(long var0, double var2, double var4, double var6);

   private static native void setSpace(long var0, int var2);
}
