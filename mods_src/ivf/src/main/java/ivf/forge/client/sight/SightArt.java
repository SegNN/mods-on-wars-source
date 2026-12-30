package ivf.forge.client.sight;

import java.util.List;
import java.util.Locale;

public final class SightArt {
   public static final float LENS = 0.485F;
   private static final String[] NUMBERS = new String[100];
   public static final int ROUND_W = 44;
   public static final int ROUND_H = 13;
   private static final int PANEL = -1005646581;
   private static final int PANEL_LOW = -1945170677;
   private static final int SAND = -2307672;
   private static final int DIM = -4608354;
   private static final int WHITE = -1;
   private static final int RED = -42424;
   private static final int WAIT = -14756;
   public static final int LIST_W = 138;
   public static final int ROW = 16;
   public static final int CHOSEN = 37;
   public static final int GAP = 2;
   public static final int EDGE = 8;

   private SightArt() {
   }

   public static float radius(SightArt.Scene s) {
      return Math.min(s.w, s.h) * 0.485F;
   }

   public static boolean screen(SightArt.Look look) {
      return look == SightArt.Look.SCREEN_CROSS || look == SightArt.Look.SCREEN_CIRCLE || look == SightArt.Look.SCREEN_CHEVRON;
   }

   public static void draw(SightPen p, SightArt.Look look, SightArt.Scene s) {
      float cx = s.w / 2.0F;
      float cy = s.h / 2.0F;
      float r = radius(s);
      float u = Math.max(1.0F, s.h / 720.0F);
      if (look == SightArt.Look.COLLIMATOR) {
         collimator(p, s, cx, cy, u);
         gun(p, s, cx, cy, u, -8024);
      } else if (screen(look)) {
         television(p, look, s, cx, cy, u);
      } else {
         if (s.tint != 0) {
            p.band(cx, cy, 0.0F, r, s.tint, s.tint);
         }

         p.band(cx, cy, r * 0.55F, r, 1051654, 1007684614);
         switch (look) {
            case SOVIET:
               soviet(p, s, cx, cy, r, u);
               break;
            case BPK:
               bpk(p, s, cx, cy, r, u);
               break;
            case RINGS:
               rings(p, s, cx, cy, r, u);
               break;
            case MORTAR:
               mortar(p, s, cx, cy, r, u);
               break;
            case COMMANDER:
               commander(p, s, cx, cy, r, u);
               break;
            case PGO:
               pgo(p, s, cx, cy, r, u);
               break;
            case SMAW:
               smaw(p, s, cx, cy, r, u);
               break;
            default:
               missile(p, s, cx, cy, r, u);
         }

         lamps(p, s, cx, cy, r);
         gun(p, s, cx, cy, u, -8024);
         eyecup(p, cx, cy, r, s.w, s.h);
      }
   }

   private static void eyecup(SightPen p, float cx, float cy, float r, float w, float h) {
      float far = (float)Math.hypot(w, h) / 2.0F + 4.0F;
      p.band(cx, cy, r * 0.955F, r * 0.985F, 0, Integer.MIN_VALUE);
      p.band(cx, cy, r * 0.985F, r, Integer.MIN_VALUE, -16777216);
      p.band(cx, cy, r - 0.5F, far, -16777216, -16777216);
      p.band(cx, cy, r * 1.004F, r * 1.02F, 0, -15527150);
      p.band(cx, cy, r * 1.02F, r * 1.075F, -15527150, -16448251);
      p.band(cx, cy, r * 1.075F, r * 1.09F, -15856115, -16777216);
   }

   private static SightArt.Ink ink(SightArt.Scene s, float u) {
      return new SightArt.Ink(SightPen.mix(-133428470, -117482956, s.night), SightPen.mix(1493170404, 956248080, s.night), Math.max(1.4F, 1.45F * u));
   }

   private static void hline(SightPen p, float x0, float x1, float y, float w, SightArt.Ink i) {
      p.across(x0, x1, y, w + 2.0F, i.halo);
      p.across(x0, x1, y, w, i.line);
   }

   private static void vline(SightPen p, float x, float y0, float y1, float w, SightArt.Ink i) {
      p.down(x, y0, y1, w + 2.0F, i.halo);
      p.down(x, y0, y1, w, i.line);
   }

   private static void stroke(SightPen p, float x0, float y0, float x1, float y1, float w, SightArt.Ink i) {
      p.line(x0, y0, x1, y1, w + 2.0F, i.halo);
      p.line(x0, y0, x1, y1, w, i.line);
   }

   private static void figure(SightPen p, String t, float x, float y, float size, SightArt.Ink i, int align) {
      p.engraved(t, x, y, size, size * 0.15F + 2.2F, i.halo, align);
      p.engraved(t, x, y, size, Math.max(1.4F, size * 0.15F), i.line, align);
   }

   private static String two(int n) {
      return n >= 0 && n < NUMBERS.length ? NUMBERS[n] : String.valueOf(n);
   }

   static double raise(double speed, double gravity, double range) {
      double k = gravity * range / (speed * speed);
      return k >= 1.0 ? Math.PI / 4 : 0.5 * Math.asin(k);
   }

   private static float scale(SightPen p, SightArt.Scene s, float cx, float cy, float r, float from, float size, SightArt.Ink i) {
      if (!(s.speed > 0.0)) {
         return cy + from;
      } else {
         float limit = cy + r * 0.86F;
         float last = cy + from;
         float end = last;
         int step = 100;

         for (int every : new int[]{100, 200, 500, 1000}) {
            step = every;
            if (at(s, cy, every * 2) - at(s, cy, every) >= size * 0.62F) {
               break;
            }
         }

         boolean right = true;

         for (int m = step; m <= s.reach; m += step) {
            float y = at(s, cy, m);
            if (y > limit) {
               break;
            }

            if (!(y < cy + from)) {
               boolean big = m % (step * 2) == 0;
               float arm = big ? size * 1.15F : size * 0.6F;
               hline(p, cx - arm, cx + arm, y, i.w, i);
               end = y;
               if (big && y - last >= size * 1.25F) {
                  figure(p, two(m / 100), right ? cx + arm + size * 0.55F : cx - arm - size * 0.55F, y - size / 2.0F, size, i, right ? 1 : -1);
                  right = !right;
                  last = y;
               }
            }
         }

         return end;
      }
   }

   private static float at(SightArt.Scene s, float cy, int m) {
      return (float)(cy + Math.tan(raise(s.speed, s.gravity, m)) * s.ppr);
   }

   private static void lamps(SightPen p, SightArt.Scene s, float cx, float cy, float r) {
      float size = r * 0.052F;
      float y = cy + r * 0.8F;
      int red = -46548;
      if (s.range > -2) {
         String t = s.range < 0 ? "----" : String.format(Locale.ROOT, "%04d", s.range);
         glow(p, t, cx - r * 0.2F, y, size, red, 0);
      }

      if (!s.load.isEmpty()) {
         glow(p, s.load, s.range > -2 ? cx + r * 0.2F : cx, y, size, -20416, 0);
      }

      if (s.power > 0.0) {
         glow(p, times(s.power), cx, cy + r * 0.905F, size * 0.8F, -7504, 0);
      }
   }

   private static String times(double power) {
      return "×" + (power >= 9.95 ? String.valueOf(Math.round(power)) : String.format(Locale.ROOT, "%.1f", power));
   }

   public static void open(SightPen p, SightArt.Scene s) {
      gun(p, s, s.w / 2.0F, s.h / 2.0F, Math.max(1.0F, s.h / 720.0F), -8024);
   }

   private static void glow(SightPen p, String t, float x, float y, float size, int c, int align) {
      p.engraved(t, x, y, size, size * 0.42F, SightPen.alpha(c, 0.22), align);
      p.engraved(t, x, y, size, Math.max(1.4F, size * 0.15F), c, align);
   }

   private static void gun(SightPen p, SightArt.Scene s, float cx, float cy, float u, int c) {
      if (!Float.isNaN(s.gunX)) {
         float d = (float)Math.hypot(s.gunX - cx, s.gunY - cy);
         double a = s.stop ? 1.0 : Math.min(1.0F, (d - 3.0F * u) / (9.0F * u));
         if (!(a <= 0.0)) {
            int k = SightPen.alpha(s.stop ? -30166 : c, a);
            int dark = SightPen.alpha(-1879048192, a);
            float r = 6.5F * u;
            p.circle(s.gunX, s.gunY, r, 3.4F * u, dark);
            p.circle(s.gunX, s.gunY, r, 1.6F * u, k);
            p.dot(s.gunX, s.gunY, 1.7F * u, dark);
            p.dot(s.gunX, s.gunY, 1.2F * u, k);
            if (s.stop) {
               for (int i = -1; i <= 1; i += 2) {
                  p.line(s.gunX + i * r * 1.3F, s.gunY, s.gunX + i * r * 2.1F, s.gunY, 1.6F * u, k);
               }
            }
         }
      }
   }

   private static void soviet(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(9.0F * u, r * 0.03F);
      float arm = clamp(2.6F * k, 9.0F * u, r * 0.045F);
      chevron(p, cx, cy, arm, i.w * 1.35F, i);
      int every = 8.0F * k >= arm * 1.9F ? 8 : (16.0F * k >= arm * 1.9F ? 16 : 32);
      float last = 0.0F;

      for (int t = every; t * k < r * 0.62F && t <= 64; t += every) {
         for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * t * k;
            boolean big = t / every % 2 == 0;
            chevron(p, x, cy, big ? arm * 0.72F : arm * 0.5F, i.w, i);
            if (big) {
               figure(p, two(t), x, cy - size * 1.75F, size, i, 0);
            }

            last = t * k;
         }
      }

      float from = Math.max(last + arm * 1.6F, r * 0.3F);

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * from, cx + side * r * 0.72F, cy, i.w, i);
         hline(p, cx + side * r * 0.72F, cx + side * r, cy, i.w * 2.6F, i);
      }

      float end = scale(p, s, cx, cy, r, arm * 1.5F, size, i);
      vline(p, cx, cy + arm * 1.5F, Math.max(end, cy + r * 0.34F), i.w, i);
      vline(p, cx, cy - r, cy - r * 0.74F, i.w * 2.6F, i);
   }

   private static void chevron(SightPen p, float x, float y, float arm, float w, SightArt.Ink i) {
      p.line(x, y, x - arm, y + arm * 1.15F, w + 2.0F, i.halo);
      p.line(x, y, x + arm, y + arm * 1.15F, w + 2.0F, i.halo);
      p.line(x, y, x - arm, y + arm * 1.15F, w, i.line);
      p.line(x, y, x + arm, y + arm * 1.15F, w, i.line);
   }

   private static void bpk(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(9.0F * u, r * 0.03F);
      float arm = clamp(2.6F * k, 9.0F * u, r * 0.045F);
      float gap = arm * 2.0F;
      chevron(p, cx, cy, arm, i.w * 1.35F, i);

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * gap, cx + side * r * 0.72F, cy, i.w, i);
         hline(p, cx + side * r * 0.72F, cx + side * r, cy, i.w * 2.6F, i);
         int every = 5.0F * k >= 6.0F * u ? 5 : 10;

         for (int t = every; t * k < r * 0.66F; t += every) {
            if (!(t * k < gap + 3.0F * u)) {
               boolean big = t % (every * 2) == 0;
               float x = cx + side * t * k;
               vline(p, x, cy - (big ? size * 1.05F : size * 0.55F), cy, i.w, i);
               if (big && t % (every * 4) == 0 && every * 4 * k >= size * 2.2F) {
                  figure(p, two(t), x, cy - size * 2.35F, size, i, 0);
               }
            }
         }
      }

      float end = scale(p, s, cx, cy, r, arm * 1.5F, size, i);
      vline(p, cx, cy + arm * 1.5F, Math.max(end, cy + r * 0.34F), i.w, i);
      vline(p, cx, cy - r, cy - r * 0.74F, i.w * 2.6F, i);
      float x0 = cx - r * 0.72F;
      float wide = r * 0.44F;
      float base = cy + r * 0.52F;
      float px = x0;
      float py = 0.0F;
      int first = 400;

      while (first < 1200 && 2.7 / first * s.ppr > r * 0.3F) {
         first += 100;
      }

      py = (float)(base - 2.7 / first * s.ppr);
      hline(p, x0, x0 + wide, base, i.w, i);

      for (int m = first + 20; m <= 2000; m += 20) {
         float x = x0 + wide * (float)((1.0 / first - 1.0 / m) / (1.0 / first - 5.0E-4));
         float y = (float)(base - 2.7 / m * s.ppr);
         stroke(p, px, py, x, y, i.w, i);
         px = x;
         py = y;
      }

      float seen = -1.0E9F;

      for (int m = first; m <= 2000; m += 200) {
         float x = x0 + wide * (float)((1.0 / first - 1.0 / m) / (1.0 / first - 5.0E-4));
         vline(p, x, base, base + size * 0.5F, i.w, i);
         if (x - seen > size * 1.9F) {
            figure(p, two(m / 100), x, base + size * 0.85F, size * 0.9F, i, 0);
            seen = x;
         }
      }
   }

   private static void rings(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(9.0F * u, r * 0.03F);
      float gap = Math.max(6.0F * u, 2.0F * k);

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * gap, cx + side * r, cy, i.w, i);
         hline(p, cx + side * r * 0.8F, cx + side * r, cy, i.w * 2.6F, i);
      }

      vline(p, cx, cy - r, cy - gap, i.w, i);
      vline(p, cx, cy + gap, cy + r * 0.72F, i.w, i);
      vline(p, cx, cy - r, cy - r * 0.8F, i.w * 2.6F, i);

      for (int mils : new int[]{70, 210, 380}) {
         float rr = mils * k;
         if (rr > r * 0.97F) {
            break;
         }

         p.circle(cx, cy, rr, i.w + 2.0F, i.halo);
         p.circle(cx, cy, rr, i.w, i.line);
      }

      int every = 5.0F * k >= 6.0F * u ? 5 : 20;

      for (int side = -1; side <= 1; side += 2) {
         for (int t = every; t * k < r * 0.66F; t += every) {
            if (!(t * k < gap + 3.0F * u)) {
               boolean big = t % (every * 2) == 0;
               float x = cx + side * t * k;
               vline(p, x, cy, cy + (big ? size : size * 0.55F), i.w, i);
            }
         }
      }

      p.dot(cx, cy, 1.6F * u, i.line);
      scale(p, s, cx, cy, r, gap * 1.2F, size, i);
   }

   private static void mortar(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(9.0F * u, r * 0.03F);
      hline(p, cx - r, cx + r, cy, i.w, i);
      vline(p, cx, cy - r, cy + r * 0.72F, i.w, i);
      int every = 5.0F * k >= 6.0F * u ? 5 : 10;

      for (int t = every; t * k < r * 0.8F && t <= 300; t += every) {
         boolean big = t % (every * 2) == 0;
         boolean named = t % (every * 4) == 0;
         float h = big ? size * 0.95F : size * 0.5F;

         for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * t * k;
            vline(p, x, cy, cy + h, i.w, i);
            if (named) {
               figure(p, two(t / 10), x, cy + h + size * 0.5F, size, i, 0);
            }
         }

         hline(p, cx, cx + h, cy - t * k, i.w, i);
      }
   }

   private static void missile(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(9.0F * u, r * 0.03F);
      float ring = clamp(4.0F * k, 12.0F * u, r * 0.09F);
      float post = r * 0.6F;

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * ring * 1.45F, cx + side * post, cy, i.w, i);
         hline(p, cx + side * post, cx + side * r, cy, i.w * 3.2F, i);

         for (int t = 1; t <= 6; t++) {
            float x = cx + side * (ring * 1.45F + (post - ring * 1.45F) * t / 7.0F);
            vline(p, x, cy - (t % 2 == 0 ? size * 0.7F : size * 0.4F), cy + (t % 2 == 0 ? size * 0.7F : size * 0.4F), i.w, i);
         }
      }

      vline(p, cx, cy + ring * 1.45F, cy + post, i.w, i);
      vline(p, cx, cy + post, cy + r * 0.74F, i.w * 3.2F, i);
      vline(p, cx, cy - r * 0.36F, cy - ring * 1.45F, i.w, i);
      p.circle(cx, cy, ring, i.w + 2.0F, i.halo);
      p.circle(cx, cy, ring, i.w, i.line);
      p.dot(cx, cy, 1.8F * u, i.line);
   }

   private static void commander(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(9.0F * u, r * 0.03F);
      float gap = 5.0F * u;

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * gap, cx + side * r * 0.55F, cy, i.w, i);
         vline(p, cx, cy + side * gap, cy + side * r * 0.3F, i.w, i);
      }

      int every = 5.0F * k >= 6.0F * u ? 5 : 10;

      for (int t = every; t * k < r * 0.55F; t += every) {
         for (int side = -1; side <= 1; side += 2) {
            boolean big = t % (every * 2) == 0;
            float x = cx + side * t * k;
            vline(p, x, cy - (big ? size * 0.9F : size * 0.45F), cy, i.w, i);
            if (t % (every * 4) == 0) {
               figure(p, two(t), x, cy - size * 2.2F, size, i, 0);
            }
         }
      }
   }

   private static void pgo(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(10.0F * u, r * 0.036F);
      float arm = clamp(3.0F * k, 7.0F * u, r * 0.034F);

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * arm * 2.0F, cx + side * r * 0.74F, cy, i.w, i);
         hline(p, cx + side * r * 0.74F, cx + side * r, cy, i.w * 2.6F, i);
      }

      vline(p, cx, cy - r, cy - r * 0.7F, i.w * 2.6F, i);
      vline(p, cx, cy - r * 0.7F, cy - arm * 2.0F, i.w, i);

      for (int t = 10; t * k < r * 0.7F && t <= 50; t += 10) {
         for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * t * k;
            vline(p, x, cy - (t % 20 == 0 ? size * 1.05F : size * 0.6F), cy, i.w, i);
            if (t % 20 == 0) {
               figure(p, two(t), x, cy - size * 2.3F, size, i, 0);
            }
         }
      }

      p.dot(cx, cy, 1.5F * u, i.line);
      float seen = -1.0E9F;
      boolean right = true;

      for (int n = 0; n < s.metres.length; n++) {
         float y = (float)(cy + Math.tan(s.drops[n]) * s.ppr);
         if (y > cy + r * 0.84F) {
            break;
         }

         boolean on = s.metres[n] == s.chosen;
         if (!(y < cy + arm * 0.8F) || on) {
            if (on) {
               for (int sidex = -1; sidex <= 1; sidex += 2) {
                  p.line(cx, y, cx + sidex * arm * 1.25F, y + arm * 1.4F, i.w * 2.6F + 2.0F, 1879048192);
                  p.line(cx, y, cx + sidex * arm * 1.25F, y + arm * 1.4F, i.w * 2.6F, -20416);
                  p.across(cx + sidex * arm * 3.0F, cx + sidex * r * 0.36F, y, i.w, -1056985024);
               }
            } else {
               chevron(p, cx, y, arm * 0.8F, i.w * 1.15F, i);
            }

            if (y - seen < size * 1.35F) {
               right = !right;
            } else {
               right = true;
            }

            String t = two(s.metres[n] / 100);
            float x = right ? cx + arm * 2.1F : cx - arm * 2.1F;
            if (on) {
               glow(p, t, x, y - size * 0.1F, size * 1.15F, -20416, right ? 1 : -1);
            } else {
               figure(p, t, x, y, size, i, right ? 1 : -1);
            }

            seen = y;
         }
      }

      float x0 = cx - r * 0.74F;
      float wide = r * 0.5F;
      float base = cy + r * 0.5F;
      float px = x0;
      float py = (float)(base - Math.tan(0.013500000000000002) * s.ppr);
      hline(p, x0, x0 + wide, base, i.w, i);

      for (int m = 220; m <= 1000; m += 20) {
         float x = x0 + wide * (float)((0.005 - 1.0 / m) / 0.004);
         float yx = (float)(base - Math.tan(2.7 / m) * s.ppr);
         stroke(p, px, py, x, yx, i.w, i);
         px = x;
         py = yx;
      }

      for (int m : new int[]{200, 300, 400, 600, 1000}) {
         float x = x0 + wide * (float)((0.005 - 1.0 / m) / 0.004);
         vline(p, x, base, base + size * 0.5F, i.w, i);
         figure(p, two(m / 100), x, base + size * 0.85F, size * 0.85F, i, 0);
      }

      figure(p, "2.7", x0 + wide * 0.12F, base + size * 2.2F, size * 0.85F, i, 0);
   }

   private static void smaw(SightPen p, SightArt.Scene s, float cx, float cy, float r, float u) {
      SightArt.Ink i = ink(s, u);
      float k = (float)(s.mil * s.ppr);
      float size = Math.max(10.0F * u, r * 0.036F);
      float gap = r * 0.03F;
      float low = cy + gap;

      for (int side = -1; side <= 1; side += 2) {
         hline(p, cx + side * gap, cx + side * r * 0.5F, cy, i.w, i);
         hline(p, cx + side * r * 0.5F, cx + side * r, cy, i.w * 3.0F, i);

         for (int t = 10; t * k < r * 0.5F; t += 10) {
            vline(p, cx + side * t * k, cy - size * 0.35F, cy + size * 0.35F, i.w, i);
         }
      }

      vline(p, cx, cy - r, cy - r * 0.5F, i.w * 3.0F, i);
      vline(p, cx, cy - r * 0.5F, cy - gap, i.w, i);
      float seen = -1.0E9F;
      boolean right = true;

      for (int n = 0; n < s.metres.length; n++) {
         float y = (float)(cy + Math.tan(s.drops[n]) * s.ppr);
         if (y > cy + r * 0.84F) {
            break;
         }

         boolean on = s.metres[n] == s.chosen;
         if (!(y < cy + gap * 0.4F) || on) {
            float arm = clamp(r * (0.13F - 0.014F * n), r * 0.05F, r * 0.13F);
            if (on) {
               p.across(cx - arm, cx + arm, y, i.w * 2.6F + 2.0F, 1879048192);
               p.across(cx - arm, cx + arm, y, i.w * 2.6F, -20416);
            } else {
               hline(p, cx - arm, cx + arm, y, i.w * 1.2F, i);
            }

            for (int side = -1; side <= 1; side += 2) {
               p.dot(cx + side * (arm + 10.0F * k), y, 1.5F * u, on ? -20416 : i.line);
            }

            if (y - seen < size * 1.35F) {
               right = !right;
            } else {
               right = true;
            }

            String t = two(s.metres[n] / 100);
            float x = right ? cx + arm + size * 0.7F : cx - arm - size * 0.7F;
            if (on) {
               glow(p, t, x, y - size * 0.55F, size * 1.15F, -20416, right ? 1 : -1);
            } else {
               figure(p, t, x, y - size * 0.5F, size, i, right ? 1 : -1);
            }

            seen = y;
            low = y;
         }
      }

      vline(p, cx, cy + gap, Math.max(low, cy + r * 0.3F), i.w, i);
      vline(p, cx, cy + r * 0.9F, cy + r, i.w * 3.0F, i);
   }

   private static void television(SightPen p, SightArt.Look look, SightArt.Scene s, float cx, float cy, float u) {
      float w = s.w;
      float h = s.h;
      float edge = Math.round(h * 0.026F);
      float round = h * 0.06F;
      if (s.tint != 0) {
         p.rect(0.0F, 0.0F, w, h, s.tint);
      }

      int row = 301989888;
      float step = Math.max(3, Math.round(3.0F * u));

      for (float y = 0.0F; y < h; y += step) {
         p.rect(0.0F, y, w, y + Math.max(1.0F, step / 3.0F), row);
      }

      float v = h * 0.22F;
      p.fade(0.0F, 0.0F, w, v, 1207959552, 0);
      p.fade(0.0F, h - v, w, h, 0, 1207959552);
      p.quad(0.0F, 0.0F, 0.0F, h, v, h, v, 0.0F, 1207959552, 1207959552, 0, 0);
      p.quad(w - v, 0.0F, w - v, h, w, h, w, 0.0F, 0, 0, 1207959552, 1207959552);
      int c = look == SightArt.Look.SCREEN_CHEVRON ? -3900 : -2228252;
      float lw = 1.5F * u;
      float k = (float)(s.mil * s.ppr);
      float size = 11.0F * u;
      float gap = h * 0.024F;
      float arm = h * 0.2F;
      float post = h * 0.3F;

      for (int side = -1; side <= 1; side += 2) {
         light(p, cx + side * gap, cy, cx + side * arm, cy, lw, c);
         light(p, cx + side * post, cy, cx + side * (post + h * 0.075F), cy, lw * 2.4F, c);
         int every = 5.0F * k >= 9.0F * u ? 5 : (10.0F * k >= 9.0F * u ? 10 : 20);

         for (int t = every; t * k < arm; t += every) {
            if (!(t * k < gap * 1.4F)) {
               float x = cx + side * t * k;
               float m = t % (every * 2) == 0 ? size * 0.62F : size * 0.34F;
               light(p, x, cy, x, cy + m, lw, c);
            }
         }
      }

      if (look == SightArt.Look.SCREEN_CIRCLE) {
         shade(p, cx, cy, gap * 0.62F, lw);
         p.circle(cx, cy, gap * 0.62F, lw, c);
         p.dot(cx, cy, 1.6F * u, c);
      } else if (look == SightArt.Look.SCREEN_CHEVRON) {
         float a = gap * 0.62F;
         light(p, cx, cy, cx - a, cy + a * 1.1F, lw * 1.2F, c);
         light(p, cx, cy, cx + a, cy + a * 1.1F, lw * 1.2F, c);
      } else {
         p.rect(cx - 2.2F * u, cy - 2.2F * u, cx + 2.2F * u, cy + 2.2F * u, -1879048192);
         p.rect(cx - 1.3F * u, cy - 1.3F * u, cx + 1.3F * u, cy + 1.3F * u, c);
      }

      light(p, cx, cy + gap, cx, cy + arm, lw, c);
      light(p, cx, cy - gap, cx, cy - arm * 0.45F, lw, c);
      light(p, cx, cy + post * 0.86F, cx, cy + post * 0.86F + h * 0.06F, lw * 2.4F, c);
      float y = cy + h * 0.375F;
      float big = h * 0.026F;
      if (s.range > -2) {
         say(p, s.range < 0 ? "----" : s.range + "м", cx, y, big, c, 0, u);
      }

      if (s.power > 0.0) {
         say(p, times(s.power), cx - h * 0.2F, y, big * 0.82F, SightPen.alpha(c, 0.85), 0, u);
      }

      if (!s.load.isEmpty()) {
         say(p, s.load, cx + h * 0.2F, y, big * 0.82F, SightPen.alpha(c, 0.85), 0, u);
      }

      gun(p, s, cx, cy, u, -11654);
      int black = -16448251;
      p.rect(0.0F, 0.0F, w, edge, black);
      p.rect(0.0F, h - edge, w, h, black);
      p.rect(0.0F, edge, edge, h - edge, black);
      p.rect(w - edge, edge, w, h - edge, black);
      corner(p, edge + round, edge + round, round, Math.PI, black);
      corner(p, w - edge - round, edge + round, round, Math.PI * 3.0 / 2.0, black);
      corner(p, w - edge - round, h - edge - round, round, 0.0, black);
      corner(p, edge + round, h - edge - round, round, Math.PI / 2, black);
   }

   private static void light(SightPen p, float x0, float y0, float x1, float y1, float w, int c) {
      p.line(x0, y0, x1, y1, w + 2.4F, 2013265920);
      p.line(x0, y0, x1, y1, w, c);
   }

   private static void shade(SightPen p, float x, float y, float r, float w) {
      p.circle(x, y, r, w + 2.4F, 2013265920);
   }

   private static void say(SightPen p, String t, float x, float y, float size, int c, int align, float u) {
      p.engraved(t, x, y, size, size * 0.15F + 2.6F * u, SightPen.alpha(-1879048192, (c >>> 24) / 255.0), align);
      p.engraved(t, x, y, size, Math.max(1.3F, size * 0.15F), c, align);
   }

   private static void corner(SightPen p, float cx, float cy, float r, double from, int c) {
      int n = 16;
      double mid = from + (Math.PI / 4);
      float qx = cx + (float)(Math.signum(Math.cos(mid)) * r);
      float qy = cy + (float)(Math.signum(Math.sin(mid)) * r);

      for (int i = 0; i < n; i++) {
         double a = from + (Math.PI / 2) * i / n;
         double b = from + (Math.PI / 2) * (i + 1) / n;
         float ax = cx + (float)Math.cos(a) * r;
         float ay = cy + (float)Math.sin(a) * r;
         float bx = cx + (float)Math.cos(b) * r;
         float by = cy + (float)Math.sin(b) * r;
         p.quad(qx, qy, ax, ay, bx, by, qx, qy, c, c, c, c);
      }

      p.arc(cx, cy, r, 2.0F, c, from, from + (Math.PI / 2));
   }

   private static void collimator(SightPen p, SightArt.Scene s, float cx, float cy, float u) {
      float r = Math.min(s.w, s.h) * 0.36F;
      int amber = -22980;
      float foot = r * 0.16F;
      p.quad(cx - foot, cy + r * 1.02F, cx - foot * 1.5F, s.h, cx, s.h, cx, cy + r * 1.02F, -267514356, -267251184, -266593255, -266724841);
      p.quad(cx, cy + r * 1.02F, cx, s.h, cx + foot * 1.5F, s.h, cx + foot, cy + r * 1.02F, -266724841, -266593255, -267251184, -267514356);

      for (int side = -1; side <= 1; side += 2) {
         p.quad(
            cx + side * foot,
            cy + r * 1.02F,
            cx + side * foot * 1.5F,
            s.h,
            cx + side * (foot * 1.5F + r * 0.03F),
            s.h,
            cx + side * (foot + r * 0.03F),
            cy + r * 1.02F,
            -267514356,
            -267251184,
            1184272,
            921100
         );
      }

      p.band(cx, cy, 0.0F, r, 184528976, 385855568);
      p.band(cx, cy, r * 0.8F, r * 0.985F, 16777215, 587202559, 3.204424506661589, 4.461061568097506);
      p.band(cx, cy, r * 0.965F, r * 0.99F, 0, -535818483);
      p.band(cx, cy, r * 0.99F, r * 1.025F, -233565423, -232117979);
      p.band(cx, cy, r * 1.025F, r * 1.055F, -232117979, -233894388);
      p.band(cx, cy, r * 1.055F, r * 1.085F, -535884276, 986636);
      float last = 0.0F;
      float size = 13.0F * u;

      for (int v : s.speeds) {
         float q = (float)(Math.atan2(v * s.flight, 1000.0) * s.ppr);
         if (q > r * 0.93F) {
            break;
         }

         shine(p, cx, cy, q, 1.5F * u, amber);
         float d = (q + size * 0.95F) * 0.7071F;
         if (q + size * 2.0F < r) {
            say2(p, String.valueOf(v), cx + d, cy - d - size * 0.4F, size, amber);
         }

         last = q;
      }

      float reach = Math.max(last, r * 0.3F);

      for (int side = -1; side <= 1; side += 2) {
         p.line(cx + side * 9 * u, cy, cx + side * reach, cy, 1.2F * u, SightPen.alpha(amber, 0.65));
         p.line(cx, cy + side * 9 * u, cx, cy + side * Math.min(reach, r * 0.3F), 1.2F * u, SightPen.alpha(amber, 0.45));
      }

      p.dot(cx, cy, 4.4F * u, SightPen.alpha(amber, 0.25));
      p.dot(cx, cy, 2.0F * u, -9824);
   }

   private static void shine(SightPen p, float x, float y, float r, float w, int c) {
      p.circle(x, y, r, w * 4.0F, SightPen.alpha(c, 0.16));
      p.circle(x, y, r, w * 2.2F, SightPen.alpha(c, 0.3));
      p.circle(x, y, r, w, c);
   }

   private static void say2(SightPen p, String t, float x, float y, float size, int c) {
      p.engraved(t, x, y, size, size * 0.4F, SightPen.alpha(c, 0.2), 0);
      p.engraved(t, x, y, size, size * 0.14F, c, 0);
   }

   private static float clamp(float v, float lo, float hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public static int listHeight(int n, int chosen) {
      return n <= 0 ? 0 : n * 16 + (n - 1) * 2 + (chosen >= 0 && chosen < n ? 21 : 0);
   }

   public static int rowTop(int index, int chosen) {
      return index * 18 + (chosen >= 0 && index > chosen ? 21 : 0);
   }

   public static int rowHeight(int index, int chosen) {
      return index == chosen ? 37 : 16;
   }

   public static void list(SightPen p, List<SightArt.Load> loads, int chosen, int hover, float right, float bottom, int unit) {
      float x0 = right - 146 * unit;
      float top = bottom - (8 + listHeight(loads.size(), chosen)) * unit;

      for (int i = 0; i < loads.size(); i++) {
         SightArt.Load l = loads.get(i);
         boolean on = i == chosen;
         float y = top + rowTop(i, chosen) * unit;
         float h = rowHeight(i, chosen) * unit;
         float x1 = x0 + 138 * unit;
         p.rect(x0 + unit, y, x1 - unit, y + h, on ? -1005646581 : (i == hover ? -1071242464 : -1945170677));
         p.rect(x0, y + unit, x0 + unit, y + h - unit, on ? -1005646581 : -1945170677);
         p.rect(x1 - unit, y + unit, x1, y + h - unit, on ? -1005646581 : -1945170677);
         if (on) {
            p.rect(x0, y + unit, x0 + 2 * unit, y + h - unit, -2307672);
            p.rect(x0 + 6 * unit, y, x1 - 6 * unit, y + unit, -385875969);
         }

         int name = l.warn == 2 ? -42424 : (on ? -1 : -4608354);
         String key = String.valueOf(i + 1);
         if (!on) {
            p.bold(key, x0 + 6 * unit, y + 5 * unit, small(unit), -7436934, true);
            round(p, l.round, x0 + 17 * unit, y + (16 * unit - 13 * small(unit)) / 2.0F, small(unit), l.warn == 2 ? 0.45F : 0.82F);
            p.bold(SightPen.fit(l.code, small(unit), 46 * unit), x0 + 56 * unit, y + 5 * unit, small(unit), name, true);
            if (l.count != null) {
               p.bold(l.count, x1 - 6 * unit - SightPen.boldWidth(l.count, small(unit)), y + 5 * unit, small(unit), l.warn == 2 ? -42424 : -1778481, true);
            }

            if (l.bar > 0.0F) {
               p.rect(x0 + unit, y + h - unit, x0 + unit + 136 * unit * Math.min(1.0F, l.bar), y + h, l.barColor);
            }
         } else {
            p.bold(key, x0 + 6 * unit, y + 6 * unit, small(unit), -2307672, true);
            round(p, l.round, x0 + 16 * unit, y + 4 * unit, unit, l.warn == 2 ? 0.55F : 1.0);
            int big = Math.max(1, unit);
            String count = l.count == null ? "" : l.count;
            float cw = SightPen.boldWidth(count, big);
            float rw = l.reserve == null ? 0.0F : SightPen.boldWidth("/" + l.reserve, small(unit)) + unit;
            p.bold(count, x1 - 6 * unit - cw - rw, y + 6 * unit, big, l.warn == 2 ? -42424 : -1, true);
            if (l.reserve != null) {
               p.bold("/" + l.reserve, x1 - 6 * unit - rw + unit, y + 6 * unit + 7 * (big - small(unit)), small(unit), -4608354, true);
            }

            p.bold(
               SightPen.fit(l.code, small(unit), 138 * unit - 66 * unit - cw - rw - 9 * unit),
               x0 + 63 * unit,
               y + 6 * unit + 7 * (big - small(unit)),
               small(unit),
               name,
               true
            );
            p.bold(SightPen.fit(l.title, small(unit), 126 * unit), x0 + 6 * unit, y + 19 * unit, small(unit), -2307672, true);
            p.bold(
               SightPen.fit(l.state, small(unit), 126 * unit),
               x0 + 6 * unit,
               y + 27 * unit,
               small(unit),
               l.warn == 2 ? -42424 : (l.warn == 1 ? -14756 : -4608354),
               true
            );
            p.rect(x0 + 3 * unit, y + h - 2 * unit, x1 - unit, y + h - unit, 822083583);
            if (l.bar > 0.0F) {
               p.rect(x0 + 3 * unit, y + h - 2 * unit, x0 + 3 * unit + 134 * unit * Math.min(1.0F, l.bar), y + h - unit, l.barColor);
            }
         }
      }
   }

   public static int unit(int w, int h) {
      return Math.max(1, Math.min(Math.round(h / 360.0F), w / 320));
   }

   public static int rowAt(int n, int chosen, double x, double y, float right, float bottom, int unit) {
      float x0 = right - 146 * unit;
      float top = bottom - (8 + listHeight(n, chosen)) * unit;
      if (!(x < x0) && !(x >= x0 + 138 * unit)) {
         for (int i = 0; i < n; i++) {
            float a = top + rowTop(i, chosen) * unit;
            if (y >= a && y < a + rowHeight(i, chosen) * unit) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   static int small(int unit) {
      return Math.max(1, Math.round(unit * 0.7F));
   }

   private static void round(SightPen p, SightArt.Round r, float x, float y, float k, double a) {
      if (r != null) {
         int n = r.ordinal();
         int u = n % 4 * 44;
         int v = n / 4 * 13;
         x = Math.round(x);
         y = Math.round(y);
         p.image(1, x, y, x + 44.0F * k, y + 13.0F * k, u, v, u + 44, v + 13, SightPen.alpha(-1, a));
      }
   }

   static {
      for (int i = 0; i < 100; i++) {
         NUMBERS[i] = String.valueOf(i);
      }
   }

   private record Ink(int line, int halo, float w) {
   }

   public record Load(String code, String title, String state, int warn, String count, String reserve, float bar, int barColor, SightArt.Round round) {
   }

   public static enum Look {
      SOVIET,
      BPK,
      RINGS,
      SCREEN_CROSS,
      SCREEN_CIRCLE,
      SCREEN_CHEVRON,
      COLLIMATOR,
      MORTAR,
      MISSILE,
      COMMANDER,
      PGO,
      SMAW;
   }

   public static enum Round {
      APFSDS,
      SHELL,
      HEAT,
      AP,
      HE,
      BELT,
      HEAVY_BELT,
      GRENADES,
      MISSILE,
      ROCKET,
      SMOKE,
      BOMB;
   }

   public static final class Scene {
      public float w;
      public float h;
      public double ppr = 1000.0;
      public double mil = 0.0010471975511965976;
      public float night;
      public int tint;
      public int range = -2;
      public double power;
      public String load = "";
      public double speed;
      public double gravity = 9.81;
      public int reach = 1000;
      public float gunX = Float.NaN;
      public float gunY = Float.NaN;
      public boolean stop;
      public int[] speeds = new int[0];
      public double flight = 1.0;
      public double[] drops = new double[0];
      public int[] metres = new int[0];
      public int chosen;
      public double time;
   }
}
