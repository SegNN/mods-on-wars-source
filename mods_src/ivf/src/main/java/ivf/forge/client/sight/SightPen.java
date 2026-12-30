package ivf.forge.client.sight;

import java.util.HashMap;
import java.util.Map;

public abstract class SightPen {
   public static final int LETTERS = 0;
   public static final int ROUNDS = 1;
   private static final Map<Character, float[][]> STROKES = new HashMap<>();
   private static final int CELL_W = 10;
   private static final int CELL_H = 12;
   private static final int COLUMNS = 16;
   private static final String ALPHABET = " !\"%()*+,-./0123456789:;<=>?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя×·«»—";
   private static final int[] WIDTH = new int[" !\"%()*+,-./0123456789:;<=>?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя×·«»—"
      .length()];

   public abstract void quad(
      float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10, int var11, int var12
   );

   public abstract void image(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10);

   public static int alpha(int color, double a) {
      return color & 16777215 | (int)Math.round((color >>> 24) * Math.max(0.0, Math.min(1.0, a))) << 24;
   }

   public static int mix(int a, int b, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      int r = 0;

      for (int s = 0; s < 32; s += 8) {
         r |= (int)Math.round((a >>> s & 0xFF) * (1.0 - t) + (b >>> s & 0xFF) * t) << s;
      }

      return r;
   }

   public final void rect(float x0, float y0, float x1, float y1, int c) {
      if (c >>> 24 != 0) {
         this.quad(x0, y0, x0, y1, x1, y1, x1, y0, c, c, c, c);
      }
   }

   public final void fade(float x0, float y0, float x1, float y1, int top, int bottom) {
      this.quad(x0, y0, x0, y1, x1, y1, x1, y0, top, bottom, bottom, top);
   }

   public final void across(float x0, float x1, float y, float w, int c) {
      float t = Math.max(1, Math.round(w));
      float a = Math.round(y - t / 2.0F);
      this.rect(Math.min(x0, x1), a, Math.max(x0, x1), a + t, c);
   }

   public final void down(float x, float y0, float y1, float w, int c) {
      float t = Math.max(1, Math.round(w));
      float a = Math.round(x - t / 2.0F);
      this.rect(a, Math.min(y0, y1), a + t, Math.max(y0, y1), c);
   }

   public final void line(float x0, float y0, float x1, float y1, float w, int c) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len = (float)Math.sqrt(dx * dx + dy * dy);
      if (!(len < 0.001F)) {
         if (w < 1.0F) {
            c = alpha(c, w);
            w = 1.0F;
         }

         float ux = -dy / len;
         float uy = dx / len;
         float in = w / 2.0F - 0.5F;
         float out = w / 2.0F + 0.5F;
         int none = c & 16777215;
         if (in > 0.0F) {
            this.quad(x0 + ux * in, y0 + uy * in, x0 - ux * in, y0 - uy * in, x1 - ux * in, y1 - uy * in, x1 + ux * in, y1 + uy * in, c, c, c, c);
         }

         this.quad(x0 + ux * out, y0 + uy * out, x0 + ux * in, y0 + uy * in, x1 + ux * in, y1 + uy * in, x1 + ux * out, y1 + uy * out, none, c, c, none);
         this.quad(x0 - ux * in, y0 - uy * in, x0 - ux * out, y0 - uy * out, x1 - ux * out, y1 - uy * out, x1 - ux * in, y1 - uy * in, c, none, none, c);
      }
   }

   public final void band(float cx, float cy, float r0, float r1, int c0, int c1) {
      this.band(cx, cy, r0, r1, c0, c1, 0.0, Math.PI * 2);
   }

   public final void band(float cx, float cy, float r0, float r1, int c0, int c1, double from, double to) {
      if (!(r1 <= 0.0F)) {
         r0 = Math.max(0.0F, r0);
         int n = Math.max(4, (int)Math.ceil(Math.max(48.0, Math.min(300.0, r1 / 2.5)) * (to - from) / (Math.PI * 2)));
         double cs0 = Math.cos(from);
         double sn0 = Math.sin(from);

         for (int i = 1; i <= n; i++) {
            double a = from + (to - from) * i / n;
            double cs1 = Math.cos(a);
            double sn1 = Math.sin(a);
            this.quad(
               (float)(cx + cs0 * r0),
               (float)(cy + sn0 * r0),
               (float)(cx + cs0 * r1),
               (float)(cy + sn0 * r1),
               (float)(cx + cs1 * r1),
               (float)(cy + sn1 * r1),
               (float)(cx + cs1 * r0),
               (float)(cy + sn1 * r0),
               c0,
               c1,
               c1,
               c0
            );
            cs0 = cs1;
            sn0 = sn1;
         }
      }
   }

   public final void circle(float cx, float cy, float r, float w, int c) {
      this.arc(cx, cy, r, w, c, 0.0, Math.PI * 2);
   }

   public final void arc(float cx, float cy, float r, float w, int c, double from, double to) {
      if (w < 1.0F) {
         c = alpha(c, w);
         w = 1.0F;
      }

      int none = c & 16777215;
      float in = w / 2.0F - 0.5F;
      float out = w / 2.0F + 0.5F;
      this.band(cx, cy, r - out, r - in, none, c, from, to);
      if (in > 0.0F) {
         this.band(cx, cy, r - in, r + in, c, c, from, to);
      }

      this.band(cx, cy, r + in, r + out, c, none, from, to);
   }

   public final void dot(float cx, float cy, float r, int c) {
      this.band(cx, cy, 0.0F, Math.max(0.0F, r - 0.5F), c, c);
      this.band(cx, cy, Math.max(0.0F, r - 0.5F), r + 0.5F, c, c & 16777215);
   }

   private static void glyph(String chars, String lines) {
      String[] parts = lines.split(";");
      float[][] g = new float[parts.length][];

      for (int i = 0; i < parts.length; i++) {
         String[] n = parts[i].trim().split("[ ,]+");
         g[i] = new float[n.length];

         for (int j = 0; j < n.length; j++) {
            g[i][j] = Float.parseFloat(n[j]);
         }
      }

      for (char c : chars.toCharArray()) {
         STROKES.put(c, g);
      }
   }

   private static float advance(char c, float k) {
      return (c == ' ' ? 3.0F : (c == '.' ? 2.2F : (c != '1' && c != 'I' ? 5.6F : 4.4F))) * k;
   }

   public static float engravedWidth(String s, float h) {
      float k = h / 6.0F;
      float w = 0.0F;

      for (int i = 0; i < s.length(); i++) {
         w += advance(s.charAt(i), k);
      }

      return Math.max(0.0F, w - 1.6F * k);
   }

   public final void engraved(String s, float x, float y, float h, float w, int color, int align) {
      float k = h / 6.0F;
      float at = align > 0 ? x : (align == 0 ? x - engravedWidth(s, h) / 2.0F : x - engravedWidth(s, h));

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         float[][] g = STROKES.get(c);
         float shift = c == '.' ? -1.0F : (c != '1' && c != 'I' ? 0.0F : -0.6F);
         if (g != null) {
            for (float[] p : g) {
               for (int j = 0; j + 3 < p.length; j += 2) {
                  this.line(at + (p[j] + shift) * k, y + p[j + 1] * k, at + (p[j + 2] + shift) * k, y + p[j + 3] * k, w, color);
               }
            }
         }

         at += advance(c, k);
      }
   }

   private static int index(char c) {
      int i = " !\"%()*+,-./0123456789:;<=>?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя×·«»—"
         .indexOf(c == 8211 ? 8212 : (c != 8220 && c != 8221 ? c : 34));
      return i < 0
         ? " !\"%()*+,-./0123456789:;<=>?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя×·«»—"
            .indexOf(63)
         : i;
   }

   public static float boldWidth(String s, int cell) {
      int w = 0;

      for (int i = 0; i < s.length(); i++) {
         w += WIDTH[index(s.charAt(i))] + 1;
      }

      return Math.max(0, w - 1) * cell;
   }

   public final void bold(String s, float x, float y, int cell, int color, boolean shadow) {
      x = Math.round(x);
      y = Math.round(y);
      if (shadow) {
         this.letters(s, x + cell, y + cell, cell, color & 0xFF000000 | (color & 16579836) >> 2);
      }

      this.letters(s, x, y, cell, color);
   }

   private void letters(String s, float x, float y, int cell, int color) {
      for (int i = 0; i < s.length(); i++) {
         int n = index(s.charAt(i));
         int w = WIDTH[n];
         float u = n % 16 * 10;
         float v = n / 16 * 12;
         if (s.charAt(i) != ' ') {
            this.image(0, x, y - 2 * cell, x + w * cell, y + 10 * cell, u, v, u + w, v + 12.0F, color);
         }

         x += (w + 1) * cell;
      }
   }

   public static String fit(String s, int cell, float room) {
      if (boldWidth(s, cell) <= room) {
         return s;
      } else {
         int n = s.length();

         while (n > 1 && boldWidth(s.substring(0, n).stripTrailing() + "..", cell) > room) {
            n--;
         }

         return s.substring(0, n).stripTrailing() + "..";
      }
   }

   static {
      glyph("0OО", "1,0 3,0 4,1 4,5 3,6 1,6 0,5 0,1 1,0");
      glyph("1", "1,1.2 2.3,0 2.3,6");
      glyph("2", "0,1 1,0 3,0 4,1 4,2 0,6 4,6");
      glyph("3ЗЭ", "0,.8 1,0 3,0 4,1 4,2 3,3 1.5,3;3,3 4,4 4,5 3,6 1,6 0,5.2");
      glyph("4", "3,6 3,0 0,4 4,4");
      glyph("5", "4,0 .5,0 .3,2.6 1,2.3 3,2.3 4,3.3 4,5 3,6 1,6 0,5.2");
      glyph("6", "3.7,.6 3,0 1.4,0 0,1.6 0,5 1,6 3,6 4,5 4,3.6 3,2.7 1,2.7 0,3.6");
      glyph("7", "0,0 4,0 1.6,6");
      glyph("8", "1,0 3,0 4,.9 4,2 3,2.9 1,2.9 0,2 0,.9 1,0;1,2.9 0,3.9 0,5 1,6 3,6 4,5 4,3.9 3,2.9");
      glyph("9", ".3,5.4 1,6 2.6,6 4,4.4 4,1 3,0 1,0 0,1 0,2.4 1,3.3 3,3.3 4,2.4");
      glyph("AА", "0,6 2,0 4,6;.8,4 3.2,4");
      glyph("Б", "3.7,0 0,0 0,6 3,6 4,5 4,3.6 3,2.7 0,2.7");
      glyph("BВ", "0,0 0,6 3,6 4,5 4,3.9 3,2.9 0,2.9;3,2.9 3.8,2 3.8,.9 3,0 0,0");
      glyph("Г", "0,6 0,0 3.6,0");
      glyph("Д", ".6,4.8 1.2,0 3.4,0 3.4,4.8;0,6 0,4.8 4,4.8 4,6");
      glyph("EЕ", "4,0 0,0 0,6 4,6;0,2.9 3,2.9");
      glyph("И", "0,0 0,6 4,0 4,6");
      glyph("KК", "0,0 0,6;4,0 0,3.3;1.2,2.4 4,6");
      glyph("Л", "0,6 1,5 1.4,0 4,0 4,6");
      glyph("MМ", "0,6 0,0 2,3.4 4,0 4,6");
      glyph("HН", "0,0 0,6;4,0 4,6;0,3 4,3");
      glyph("П", "0,6 0,0 4,0 4,6");
      glyph("PР", "0,6 0,0 3,0 4,1 4,2.4 3,3.4 0,3.4");
      glyph("CС", "4,1 3,0 1,0 0,1 0,5 1,6 3,6 4,5");
      glyph("TТ", "0,0 4,0;2,0 2,6");
      glyph("YУ", "0,0 2,3.4;4,0 1.4,6 .4,6");
      glyph("Ф", "2,0 2,6;1,1 3,1 4,2 4,3.6 3,4.6 1,4.6 0,3.6 0,2 1,1");
      glyph("D", "0,0 0,6 2.6,6 4,4.6 4,1.4 2.6,0 0,0");
      glyph("F", "4,0 0,0 0,6;0,2.9 3,2.9");
      glyph("G", "4,1 3,0 1,0 0,1 0,5 1,6 3,6 4,5 4,3 2.4,3");
      glyph("I", "2,0 2,6");
      glyph("L", "0,0 0,6 4,6");
      glyph("N", "0,6 0,0 4,6 4,0");
      glyph("R", "0,6 0,0 3,0 4,1 4,2.2 3,3.2 0,3.2;2,3.2 4,6");
      glyph("S", "4,1 3,0 1,0 0,1 0,2 1,3 3,3 4,4 4,5 3,6 1,6 0,5");
      glyph("U", "0,0 0,5 1,6 3,6 4,5 4,0");
      glyph("V", "0,0 2,6 4,0");
      glyph("W", "0,0 1,6 2,2.4 3,6 4,0");
      glyph("XХ", "0,0 4,6;4,0 0,6");
      glyph("Z", "0,0 4,0 0,6 4,6");
      glyph("Я", "4,6 4,0 1,0 0,1 0,2.4 1,3.4 4,3.4;2,3.4 0,6");
      glyph("Ш", "0,0 0,6 4,6 4,0;2,0 2,6");
      glyph("-", "0.6,3 3.4,3");
      glyph("×", "1,2.6 3,5.4;3,2.6 1,5.4");
      glyph(".", "1.8,5.6 2.2,6");
      glyph("/", "0.6,6 3.4,0");
      glyph("м", "0,6 0,2.4 2,4.8 4,2.4 4,6");

      for (int i = 0; i < WIDTH.length; i++) {
         WIDTH[i] = Character.digit(
            "3257335827255555555555224745555555552555765565565575555555545525537555555355755555557558566567555556585657868558555547558566567555556585657868558551668"
               .charAt(i),
            36
         );
      }
   }
}
