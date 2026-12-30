package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public final class ScaleHelpers {
   public static final float cMinScale = 1.0E-6F;
   public static final float cScaleToleranceSq = 1.0E-8F;

   private ScaleHelpers() {
   }

   public static boolean isInsideOut(Vec3Arg scale) {
      int numNegativeFactors = scale.getX() < 0.0F ? 1 : 0;
      numNegativeFactors += scale.getY() < 0.0F ? 1 : 0;
      numNegativeFactors += scale.getZ() < 0.0F ? 1 : 0;
      return (numNegativeFactors & 1) != 0;
   }

   public static boolean isNotScaled(Vec3Arg scale) {
      return scale.isClose(Vec3.sOne(), 1.0E-8F);
   }
}
