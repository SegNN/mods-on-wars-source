package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class GearConstraintSettings extends TwoBodyConstraintSettings {
   public GearConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Gear);
   }

   public GearConstraintSettings(GearConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Gear);
   }

   GearConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Gear);
   }

   public Vec3 getHingeAxis1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHingeAxis1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getHingeAxis1(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHingeAxis1(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getHingeAxis2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHingeAxis2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getHingeAxis2(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHingeAxis2(settingsVa, storeFloats);
      storeResult.set(storeFloats);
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

   public void set(GearConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setHingeAxis1(float x, float y, float z) {
      long settingsVa = this.va();
      setHingeAxis1(settingsVa, x, y, z);
   }

   public void setHingeAxis1(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setHingeAxis1(settingsVa, x, y, z);
   }

   public void setHingeAxis2(float x, float y, float z) {
      long settingsVa = this.va();
      setHingeAxis2(settingsVa, x, y, z);
   }

   public void setHingeAxis2(Vec3Arg axis) {
      long settingsVa = this.va();
      float x = axis.getX();
      float y = axis.getY();
      float z = axis.getZ();
      setHingeAxis2(settingsVa, x, y, z);
   }

   public void setRatio(float ratio) {
      long settingsVa = this.va();
      setRatio(settingsVa, ratio);
   }

   public void setRatio(int numTeeth1, int numTeeth2) {
      long settingsVa = this.va();
      setRatio(settingsVa, numTeeth1, numTeeth2);
   }

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void getHingeAxis1(long var0, FloatBuffer var2);

   private static native void getHingeAxis2(long var0, FloatBuffer var2);

   private static native float getRatio(long var0);

   private static native int getSpace(long var0);

   private static native void setHingeAxis1(long var0, float var2, float var3, float var4);

   private static native void setHingeAxis2(long var0, float var2, float var3, float var4);

   private static native void setRatio(long var0, float var2);

   private static native void setRatio(long var0, int var2, int var3);

   private static native void setSpace(long var0, int var2);
}
