package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class ScaledShapeSettings extends DecoratedShapeSettings {
   public ScaledShapeSettings(ConstShape baseShape, float scaleX, float scaleY, float scaleZ) {
      long baseShapeVa = baseShape.targetVa();
      long settingsVa = createScaledShapeSettingsFromShape(baseShapeVa, scaleX, scaleY, scaleZ);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Scaled);
   }

   public ScaledShapeSettings(ConstShape baseShape, Vec3Arg scaleFactors) {
      long baseShapeVa = baseShape.targetVa();
      float scaleX = scaleFactors.getX();
      float scaleY = scaleFactors.getY();
      float scaleZ = scaleFactors.getZ();
      long settingsVa = createScaledShapeSettingsFromShape(baseShapeVa, scaleX, scaleY, scaleZ);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Scaled);
   }

   public ScaledShapeSettings(ConstShapeSettings baseSettings, float scaleX, float scaleY, float scaleZ) {
      long baseSettingsVa = baseSettings.targetVa();
      long settingsVa = createScaledShapeSettingsFromSettings(baseSettingsVa, scaleX, scaleY, scaleZ);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Scaled);
   }

   public ScaledShapeSettings(ConstShapeSettings baseSettings, Vec3Arg scaleFactors) {
      long baseSettingsVa = baseSettings.targetVa();
      float scaleX = scaleFactors.getX();
      float scaleY = scaleFactors.getY();
      float scaleZ = scaleFactors.getZ();
      long settingsVa = createScaledShapeSettingsFromSettings(baseSettingsVa, scaleX, scaleY, scaleZ);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Scaled);
   }

   ScaledShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Scaled);
   }

   public ScaledShapeSettings(ScaledShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Scaled);
   }

   public Vec3 getScale() {
      long scaledVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getScale(scaledVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void set(ScaledShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createScaledShapeSettingsFromSettings(long var0, float var2, float var3, float var4);

   private static native long createScaledShapeSettingsFromShape(long var0, float var2, float var3, float var4);

   private static native void getScale(long var0, FloatBuffer var2);
}
