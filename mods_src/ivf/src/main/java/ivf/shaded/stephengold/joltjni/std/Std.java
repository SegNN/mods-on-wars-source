package ivf.shaded.stephengold.joltjni.std;

import java.io.PrintStream;
import java.util.List;

public final class Std {
   public static final float FLT_EPSILON = 1.1920929E-7F;
   public static final float FLT_MAX = Float.MAX_VALUE;
   public static final int INT_MAX = Integer.MAX_VALUE;
   public static final PrintStream cerr = System.err;
   public static final PrintStream cout = System.out;
   public static final String endl = System.lineSeparator();

   private Std() {
   }

   public static native float exp(float var0);

   public static native float fmod(float var0, float var1);

   public static native float hypot(float var0, float var1);

   public static native float pow(float var0, float var1);

   public static void shuffle(int[] indices, DefaultRandomEngine generator) {
      long generatorVa = generator.va();
      shuffle(indices, generatorVa);
   }

   public static void shuffle(List<Object> list, DefaultRandomEngine generator) {
      int numElements = list.size();
      int[] indices = new int[numElements];
      Object[] originals = new Object[numElements];

      for (int i = 0; i < numElements; i++) {
         indices[i] = i;
         originals[i] = list.get(i);
      }

      shuffle(indices, generator);

      for (int i = 0; i < numElements; i++) {
         int newI = indices[i];
         list.set(newI, originals[i]);
      }
   }

   public static int size(Object[] array) {
      return array.length;
   }

   public static native float sqrt(float var0);

   public static int strcmp(String lhs, String rhs) {
      return lhs.compareTo(rhs);
   }

   private static native void shuffle(int[] var0, long var1);
}
