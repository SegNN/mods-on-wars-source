package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstExtendedUpdateSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class ExtendedUpdateSettings extends JoltPhysicsObject implements ConstExtendedUpdateSettings {
   public ExtendedUpdateSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public ExtendedUpdateSettings(ConstExtendedUpdateSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void set(ConstExtendedUpdateSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public ExtendedUpdateSettings setStickToFloorStepDown(Vec3Arg offset) {
      long settingsVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      setStickToFloorStepDown(settingsVa, x, y, z);
      return this;
   }

   public ExtendedUpdateSettings setWalkStairsCosAngleForwardContact(float cosine) {
      long settingsVa = this.va();
      setWalkStairsCosAngleForwardContact(settingsVa, cosine);
      return this;
   }

   public ExtendedUpdateSettings setWalkStairsMinStepForward(float distance) {
      long settingsVa = this.va();
      setWalkStairsMinStepForward(settingsVa, distance);
      return this;
   }

   public ExtendedUpdateSettings setWalkStairsStepForwardTest(float distance) {
      long settingsVa = this.va();
      setWalkStairsStepForwardTest(settingsVa, distance);
      return this;
   }

   public ExtendedUpdateSettings setWalkStairsStepUp(Vec3Arg offset) {
      long settingsVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      setWalkStairsStepUp(settingsVa, x, y, z);
      return this;
   }

   @Override
   public Vec3 getStickToFloorStepDown() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getStickToFloorStepDown(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public float getWalkStairsCosAngleForwardContact() {
      long settingsVa = this.va();
      return getWalkStairsCosAngleForwardContact(settingsVa);
   }

   @Override
   public float getWalkStairsMinStepForward() {
      long settingsVa = this.va();
      return getWalkStairsMinStepForward(settingsVa);
   }

   @Override
   public float getWalkStairsStepForwardTest() {
      long settingsVa = this.va();
      return getWalkStairsStepForwardTest(settingsVa);
   }

   @Override
   public Vec3 getWalkStairsStepUp() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWalkStairsStepUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native void getStickToFloorStepDown(long var0, FloatBuffer var2);

   private static native float getWalkStairsCosAngleForwardContact(long var0);

   private static native float getWalkStairsMinStepForward(long var0);

   private static native float getWalkStairsStepForwardTest(long var0);

   private static native void getWalkStairsStepUp(long var0, FloatBuffer var2);

   private static native void setStickToFloorStepDown(long var0, float var2, float var3, float var4);

   private static native void setWalkStairsCosAngleForwardContact(long var0, float var2);

   private static native void setWalkStairsMinStepForward(long var0, float var2);

   private static native void setWalkStairsStepForwardTest(long var0, float var2);

   private static native void setWalkStairsStepUp(long var0, float var2, float var3, float var4);
}
