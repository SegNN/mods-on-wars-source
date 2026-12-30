package ivf.shaded.stephengold.joltjni;

public final class JphMath {
   public static final float JPH_PI = (float) Math.PI;

   private JphMath() {
   }

   public static native float aCos(float var0);

   public static native float aTan(float var0);

   public static native float aTan2(float var0, float var1);

   public static native float cos(float var0);

   public static float degreesToRadians(float degrees) {
      return degrees * (float) (Math.PI / 180.0);
   }

   public static float radiansToDegrees(float radians) {
      return radians * (180.0F / (float)Math.PI);
   }

   public static float sign(float input) {
      return input < 0.0F ? -1.0F : 1.0F;
   }

   public static native float sin(float var0);

   public static native float sqrt(float var0);

   public static float square(float value) {
      return value * value;
   }

   public static int square(int value) {
      return value * value;
   }

   public static native float tan(float var0);
}
