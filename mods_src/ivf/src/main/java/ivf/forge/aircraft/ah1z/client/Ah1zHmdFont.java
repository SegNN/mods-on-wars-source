package ivf.forge.aircraft.ah1z.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

final class Ah1zHmdFont {
   private static final Map<Character, double[]> GLYPHS = new HashMap<>();

   private Ah1zHmdFont() {
   }

   private static void glyph(char key, String paths) {
      ArrayList<Double> segments = new ArrayList<>();

      for (String path : paths.split(";")) {
         String[] points = path.split(" ");

         for (int i = 1; i < points.length; i++) {
            for (String point : new String[]{points[i - 1], points[i]}) {
               for (String n : point.split(",")) {
                  segments.add(Double.parseDouble(n));
               }
            }
         }
      }

      double[] out = new double[segments.size()];

      for (int i = 0; i < out.length; i++) {
         out[i] = segments.get(i);
      }

      GLYPHS.put(key, out);
   }

   static double width(String value, double scale) {
      return Math.max(0, value.length() * 7 - 2) * scale;
   }

   static void draw(Ah1zHmdFont.Stroke stroke, String value, double x, double y, double scale) {
      for (int i = 0; i < value.length(); i++) {
         double[] p = GLYPHS.get(value.charAt(i));
         if (p != null) {
            double left = x + i * 7 * scale;

            for (int j = 0; j < p.length; j += 4) {
               stroke.line(left + p[j] * scale, y + p[j + 1] * scale, left + p[j + 2] * scale, y + p[j + 3] * scale);
            }
         }
      }
   }

   static {
      glyph('0', "1,0 4,0 5,1 5,7 4,8 1,8 0,7 0,1 1,0;0,7 5,1");
      glyph('1', "1,2 3,0 3,8;1,8 5,8");
      glyph('2', "0,1 1,0 4,0 5,1 5,3 0,8 5,8");
      glyph('3', "0,0 4,0 5,1 5,3 3,4 5,5 5,7 4,8 0,8;2,4 3,4");
      glyph('4', "4,8 4,0 0,5 5,5");
      glyph('5', "5,0 0,0 0,4 4,4 5,5 5,7 4,8 0,8");
      glyph('6', "5,0 1,0 0,1 0,7 1,8 4,8 5,7 5,5 4,4 0,4");
      glyph('7', "0,0 5,0 1,8");
      glyph('8', "1,0 4,0 5,1 5,3 4,4 1,4 0,3 0,1 1,0;1,4 0,5 0,7 1,8 4,8 5,7 5,5 4,4");
      glyph('9', "5,4 1,4 0,3 0,1 1,0 4,0 5,1 5,7 4,8 0,8");
      glyph('A', "0,8 0,2 2,0 3,0 5,2 5,8;0,5 5,5");
      glyph('B', "0,8 0,0 4,0 5,1 5,3 4,4 0,4;4,4 5,5 5,7 4,8 0,8");
      glyph('C', "5,0 1,0 0,1 0,7 1,8 5,8");
      glyph('D', "0,8 0,0 3,0 5,2 5,6 3,8 0,8");
      glyph('E', "5,0 0,0 0,8 5,8;0,4 4,4");
      glyph('F', "5,0 0,0 0,8;0,4 4,4");
      glyph('G', "5,1 4,0 1,0 0,1 0,7 1,8 4,8 5,7 5,4 3,4");
      glyph('H', "0,0 0,8;5,0 5,8;0,4 5,4");
      glyph('I', "0,0 5,0;2.5,0 2.5,8;0,8 5,8");
      glyph('J', "5,0 5,7 4,8 1,8 0,7");
      glyph('K', "0,0 0,8;5,0 0,4 5,8");
      glyph('L', "0,0 0,8 5,8");
      glyph('M', "0,8 0,0 2.5,4 5,0 5,8");
      glyph('N', "0,8 0,0 5,8 5,0");
      glyph('O', "1,0 4,0 5,1 5,7 4,8 1,8 0,7 0,1 1,0");
      glyph('P', "0,8 0,0 4,0 5,1 5,3 4,4 0,4");
      glyph('Q', "1,0 4,0 5,1 5,6 3,8 1,8 0,7 0,1 1,0;3,6 5,8");
      glyph('R', "0,8 0,0 4,0 5,1 5,3 4,4 0,4;2,4 5,8");
      glyph('S', "5,0 1,0 0,1 0,3 1,4 4,4 5,5 5,7 4,8 0,8");
      glyph('T', "0,0 5,0;2.5,0 2.5,8");
      glyph('U', "0,0 0,7 1,8 4,8 5,7 5,0");
      glyph('V', "0,0 2.5,8 5,0");
      glyph('W', "0,0 0,8 2.5,4 5,8 5,0");
      glyph('X', "0,0 5,8;5,0 0,8");
      glyph('Y', "0,0 2.5,4 5,0;2.5,4 2.5,8");
      glyph('Z', "0,0 5,0 0,8 5,8");
      glyph('-', "0,4 5,4");
      glyph('+', "0,4 5,4;2.5,1.5 2.5,6.5");
      glyph('/', "0,8 5,0");
      glyph('.', "2,7 2,8");
      glyph('%', "0,8 5,0;0,0 1,0 1,2 0,2 0,0;4,6 5,6 5,8 4,8 4,6");
   }

   @FunctionalInterface
   interface Stroke {
      void line(double var1, double var3, double var5, double var7);
   }
}
