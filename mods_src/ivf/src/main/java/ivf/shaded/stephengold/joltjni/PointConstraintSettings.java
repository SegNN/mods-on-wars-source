package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import java.nio.DoubleBuffer;

public class PointConstraintSettings extends TwoBodyConstraintSettings {
   public PointConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Point);
   }

   PointConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Point);
   }

   public PointConstraintSettings(PointConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Point);
   }

   public RVec3 getPoint1() {
      long settingsVa = this.va();
      DoubleBuffer storeFloats = Temporaries.doubleBuffer1.get();
      getPoint1(settingsVa, storeFloats);
      return new RVec3(storeFloats);
   }

   public void getPoint1(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeFloats = Temporaries.doubleBuffer1.get();
      getPoint1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public RVec3 getPoint2() {
      long settingsVa = this.va();
      DoubleBuffer storeFloats = Temporaries.doubleBuffer1.get();
      getPoint2(settingsVa, storeFloats);
      return new RVec3(storeFloats);
   }

   public void getPoint2(RVec3 storeResult) {
      long settingsVa = this.va();
      DoubleBuffer storeFloats = Temporaries.doubleBuffer1.get();
      getPoint2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
   }

   public void set(PointConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setPoint1(double xx, double yy, double zz) {
      long settingsVa = this.va();
      setPoint1(settingsVa, xx, yy, zz);
   }

   public RVec3Arg setPoint1(RVec3Arg location) {
      double x = location.xx();
      double y = location.yy();
      double z = location.zz();
      this.setPoint1(x, y, z);
      return location;
   }

   public void setPoint2(double xx, double yy, double zz) {
      long settingsVa = this.va();
      setPoint2(settingsVa, xx, yy, zz);
   }

   public RVec3Arg setPoint2(RVec3Arg location) {
      double x = location.xx();
      double y = location.yy();
      double z = location.zz();
      this.setPoint2(x, y, z);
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

   private static native void getPoint1(long var0, DoubleBuffer var2);

   private static native void getPoint2(long var0, DoubleBuffer var2);

   private static native int getSpace(long var0);

   private static native void setPoint1(long var0, double var2, double var4, double var6);

   private static native void setPoint2(long var0, double var2, double var4, double var6);

   private static native void setSpace(long var0, int var2);
}
