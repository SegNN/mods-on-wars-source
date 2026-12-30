package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class RackAndPinionConstraintSettings extends TwoBodyConstraintSettings {
   public RackAndPinionConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.RackAndPinion);
   }

   RackAndPinionConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.RackAndPinion);
   }

   public RackAndPinionConstraintSettings(RackAndPinionConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.RackAndPinion);
   }

   public Vec3 getHingeAxis() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHingeAxis(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getHingeAxis(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHingeAxis(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public float getRatio() {
      long settingsVa = this.va();
      return getRatio(settingsVa);
   }

   public Vec3 getSliderAxis() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSliderAxis(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getSliderAxis(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSliderAxis(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public EConstraintSpace getSpace() {
      long settingsVa = this.va();
      int ordinal = getSpace(settingsVa);
      return EConstraintSpace.values()[ordinal];
   }

   public void set(RackAndPinionConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public Vec3Arg setHingeAxis(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setHingeAxis(settingsVa, dx, dy, dz);
      return direction;
   }

   public void setHingeAxis(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setHingeAxis(settingsVa, dx, dy, dz);
   }

   public void setRatio(float ratio) {
      long settingsVa = this.va();
      setRatioDirectly(settingsVa, ratio);
   }

   public void setRatio(int rackTeeth, float rackLength, int pinionTeeth) {
      long settingsVa = this.va();
      setRatio(settingsVa, rackTeeth, rackLength, pinionTeeth);
   }

   public Vec3Arg setSliderAxis(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setSliderAxis(settingsVa, dx, dy, dz);
      return direction;
   }

   public void setSliderAxis(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setSliderAxis(settingsVa, dx, dy, dz);
   }

   public void setSpace(EConstraintSpace space) {
      long settingsVa = this.va();
      int ordinal = space.ordinal();
      setSpace(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void getHingeAxis(long var0, FloatBuffer var2);

   private static native float getRatio(long var0);

   private static native void getSliderAxis(long var0, FloatBuffer var2);

   private static native int getSpace(long var0);

   private static native void setHingeAxis(long var0, float var2, float var3, float var4);

   private static native void setRatio(long var0, int var2, float var3, int var4);

   private static native void setRatioDirectly(long var0, float var2);

   private static native void setSliderAxis(long var0, float var2, float var3, float var4);

   private static native void setSpace(long var0, int var2);
}
