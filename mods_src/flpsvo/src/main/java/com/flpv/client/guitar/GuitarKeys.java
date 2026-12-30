package com.flpv.client.guitar;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import org.lwjgl.glfw.GLFW;

final class GuitarKeys {
   static final int NOTES = 20;
   static final int CHORDS = 10;
   static final int AGAIN = 30;
   static final int ALL = 31;
   static final String[] SCALES = new String[]{"Ля минор", "До мажор", "Пентатоника", "Блюз", "Все ноты"};
   private static final int[] ROOT = new int[]{45, 48, 40, 45, 45};
   private static final int[][] DEGREES = new int[][]{
      {0, 2, 3, 5, 7, 8, 10}, {0, 2, 4, 5, 7, 9, 11}, {0, 3, 5, 7, 10}, {0, 3, 5, 6, 7, 10}, {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}
   };
   private static final String[] NAMES = new String[]{"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
   static final String[] CHORD = new String[]{"Am", "Dm", "E", "G", "C", "F", "Em", "A7", "D", "Bm"};
   static final int[][] FRETS = new int[][]{
      {-1, 0, 2, 2, 1, 0},
      {-1, -1, 0, 2, 3, 1},
      {0, 2, 2, 1, 0, 0},
      {3, 2, 0, 0, 0, 3},
      {-1, 3, 2, 0, 1, 0},
      {1, 3, 3, 2, 1, 1},
      {0, 2, 2, 0, 0, 0},
      {-1, 0, 2, 0, 2, 0},
      {-1, -1, 0, 2, 3, 2},
      {-1, 2, 4, 4, 3, 2}
   };
   int scale;
   final int[] keys;

   private GuitarKeys(int var1, int[] var2) {
      this.scale = var1;
      this.keys = var2;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("guitar.json");
   }

   static GuitarKeys load() {
      GuitarKeys.Saved var0 = FLPVJson.read(file(), GuitarKeys.Saved.class);
      return new GuitarKeys(
         var0 == null ? 0 : Math.max(0, Math.min(SCALES.length - 1, var0.scale)),
         var0 != null && var0.keys != null && var0.keys.length == 31 ? (int[])var0.keys.clone() : usual()
      );
   }

   void save() {
      GuitarKeys.Saved var1 = new GuitarKeys.Saved();
      var1.scale = this.scale;
      var1.keys = (int[])this.keys.clone();
      FLPVJson.write(file(), var1, true);
   }

   void reset() {
      System.arraycopy(usual(), 0, this.keys, 0, 31);
      this.save();
   }

   private static int[] usual() {
      int[] var0 = new int[]{65, 83, 68, 70, 71, 72, 74, 75, 76, 59, 81, 87, 69, 82, 84, 89, 85, 73, 79, 80, 49, 50, 51, 52, 53, 54, 55, 56, 57, 48, 32};

      for (int var1 = 0; var1 < var0.length; var1++) {
         var0[var1] = GLFW.glfwGetKeyScancode(var0[var1]);
      }

      return var0;
   }

   int of(int var1) {
      for (int var2 = 0; var2 < 31; var2++) {
         if (this.keys[var2] == var1) {
            return var2;
         }
      }

      return -1;
   }

   void bind(int var1, int var2) {
      int var3 = this.of(var2);
      if (var3 >= 0) {
         this.keys[var3] = this.keys[var1];
      }

      this.keys[var1] = var2;
      this.save();
   }

   int pitch(int var1) {
      int[] var2 = DEGREES[this.scale];
      return ROOT[this.scale] + 12 * (var1 / var2.length) + var2[var1 % var2.length];
   }

   static String name(int var0) {
      return NAMES[var0 % 12] + (var0 / 12 - 1);
   }

   static String cap(int var0) {
      if (var0 == GLFW.glfwGetKeyScancode(32)) {
         return "Пробел";
      } else {
         String var1 = GLFW.glfwGetKeyName(-1, var0);
         return var1 != null && !var1.isBlank() ? var1.toUpperCase(Locale.ROOT) : "№ " + var0;
      }
   }

   @Override
   public String toString() {
      return SCALES[this.scale] + " " + Arrays.toString(this.keys);
   }

   static final class Saved {
      public int version = 1;
      public int scale;
      public int[] keys;
   }
}
