package ivf.shaded.stephengold.joltjni;

public final class HeightFieldShapeConstants {
   public static final float cNoCollisionValue = Float.MAX_VALUE;
   public static final int cStackSize = 128;
   public static final int cNumBitsXY = 14;
   public static final int cMaskBitsXY = 16383;
   public static final int cLevelShift = 28;
   public static final int cNoCollisionValue16 = 65535;
   public static final int cMaxHeightValue16 = 65534;
   public static final int cMaxBitsPerSample = 16;

   private HeightFieldShapeConstants() {
   }

   private static native void unused();
}
