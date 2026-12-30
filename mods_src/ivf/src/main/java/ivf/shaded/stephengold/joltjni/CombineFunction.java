package ivf.shaded.stephengold.joltjni;

public class CombineFunction extends JoltPhysicsObject {
   CombineFunction(long functionVa) {
      this.setVirtualAddress(functionVa);
   }

   public static CombineFunction average(boolean friction) {
      long functionVa = getAverage(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction geometricMean(boolean friction) {
      long functionVa = getGeometricMean(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction harmonicMean(boolean friction) {
      long functionVa = getHarmonicMean(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction max(boolean friction) {
      long functionVa = getMax(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction min(boolean friction) {
      long functionVa = getMin(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction product(boolean friction) {
      long functionVa = getProduct(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction rootMeanSquare(boolean friction) {
      long functionVa = getRootMeanSquare(friction);
      return new CombineFunction(functionVa);
   }

   public static CombineFunction sum(boolean friction) {
      long functionVa = getSum(friction);
      return new CombineFunction(functionVa);
   }

   private static native long getAverage(boolean var0);

   private static native long getGeometricMean(boolean var0);

   private static native long getHarmonicMean(boolean var0);

   private static native long getMax(boolean var0);

   private static native long getMin(boolean var0);

   private static native long getProduct(boolean var0);

   private static native long getRootMeanSquare(boolean var0);

   private static native long getSum(boolean var0);
}
