package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class OffsetCenterOfMassShapeSettings extends DecoratedShapeSettings {
   OffsetCenterOfMassShapeSettings(long ocomssVa) {
      this.setVirtualAddressAsCoOwner(ocomssVa, EShapeSubType.OffsetCenterOfMass);
   }

   public OffsetCenterOfMassShapeSettings(OffsetCenterOfMassShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.OffsetCenterOfMass);
   }

   public OffsetCenterOfMassShapeSettings(Vec3Arg offset, ConstShape baseShape) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      long baseShapeVa = baseShape.targetVa();
      long ocomssVa = createSettingsFromShape(offsetX, offsetY, offsetZ, baseShapeVa);
      this.setVirtualAddressAsCoOwner(ocomssVa, EShapeSubType.OffsetCenterOfMass);
   }

   public OffsetCenterOfMassShapeSettings(Vec3Arg offset, ConstShapeSettings baseShapeSettings) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      long baseShapeSettingsVa = baseShapeSettings.targetVa();
      long ocomssVa = createSettingsFromSettings(offsetX, offsetY, offsetZ, baseShapeSettingsVa);
      this.setVirtualAddressAsCoOwner(ocomssVa, EShapeSubType.OffsetCenterOfMass);
   }

   public Vec3 getOffset() {
      long ocomssVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getOffset(ocomssVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void set(OffsetCenterOfMassShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setOffset(Vec3Arg offset) {
      long ocomssVa = this.va();
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      setOffset(ocomssVa, offsetX, offsetY, offsetZ);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createSettingsFromSettings(float var0, float var1, float var2, long var3);

   private static native long createSettingsFromShape(float var0, float var1, float var2, long var3);

   private static native void getOffset(long var0, FloatBuffer var2);

   private static native void setOffset(long var0, float var2, float var3, float var4);
}
