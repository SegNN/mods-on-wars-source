package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class RotatedTranslatedShapeSettings extends DecoratedShapeSettings {
   public RotatedTranslatedShapeSettings(float rotX, float rotY, float rotZ, float rotW, ConstShape baseShape) {
      float offsetX = 0.0F;
      float offsetY = 0.0F;
      float offsetZ = 0.0F;
      long baseShapeVa = baseShape.targetVa();
      long rtssVa = createSettingsFromShape(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(float rotX, float rotY, float rotZ, float rotW, ConstShapeSettings baseShapeSettings) {
      float offsetX = 0.0F;
      float offsetY = 0.0F;
      float offsetZ = 0.0F;
      long baseShapeSettingsVa = baseShapeSettings.targetVa();
      long rtssVa = createSettingsFromShapeSettings(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeSettingsVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(float offsetX, float offsetY, float offsetZ, float rotX, float rotY, float rotZ, float rotW, ConstShape baseShape) {
      long baseShapeVa = baseShape.targetVa();
      long rtssVa = createSettingsFromShape(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(
      float offsetX, float offsetY, float offsetZ, float rotX, float rotY, float rotZ, float rotW, ConstShapeSettings baseShapeSettings
   ) {
      long baseShapeSettingsVa = baseShapeSettings.targetVa();
      long rtssVa = createSettingsFromShapeSettings(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeSettingsVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   RotatedTranslatedShapeSettings(long rtssVa) {
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(QuatArg rotation, ConstShape baseShape) {
      float offsetX = 0.0F;
      float offsetY = 0.0F;
      float offsetZ = 0.0F;
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long baseShapeVa = baseShape.targetVa();
      long rtssVa = createSettingsFromShape(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(QuatArg rotation, ConstShapeSettings baseShapeSettings) {
      float offsetX = 0.0F;
      float offsetY = 0.0F;
      float offsetZ = 0.0F;
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long baseShapeSettingsVa = baseShapeSettings.targetVa();
      long rtssVa = createSettingsFromShapeSettings(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeSettingsVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(RotatedTranslatedShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(Vec3Arg offset, QuatArg rotation, ConstShape baseShape) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long baseShapeVa = baseShape.targetVa();
      long rtssVa = createSettingsFromShape(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public RotatedTranslatedShapeSettings(Vec3Arg offset, QuatArg rotation, ConstShapeSettings baseShapeSettings) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long baseShapeSettingsVa = baseShapeSettings.targetVa();
      long rtssVa = createSettingsFromShapeSettings(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeSettingsVa);
      this.setVirtualAddressAsCoOwner(rtssVa, EShapeSubType.RotatedTranslated);
   }

   public Vec3 getPosition() {
      long rtssVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(rtssVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Quat getRotation() {
      long rtssVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(rtssVa, storeFloats);
      return new Quat(storeFloats);
   }

   public void set(RotatedTranslatedShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setPosition(Vec3Arg offset) {
      long rtssVa = this.va();
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      setPosition(rtssVa, offsetX, offsetY, offsetZ);
   }

   public void setRotation(QuatArg rotation) {
      long rtssVa = this.va();
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      setRotation(rtssVa, rotX, rotY, rotZ, rotW);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createSettingsFromShape(float var0, float var1, float var2, float var3, float var4, float var5, float var6, long var7);

   private static native long createSettingsFromShapeSettings(float var0, float var1, float var2, float var3, float var4, float var5, float var6, long var7);

   private static native void getPosition(long var0, FloatBuffer var2);

   private static native void getRotation(long var0, FloatBuffer var2);

   private static native void setPosition(long var0, float var2, float var3, float var4);

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5);
}
