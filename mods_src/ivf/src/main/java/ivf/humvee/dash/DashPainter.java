package ivf.humvee.dash;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.List;

public final class DashPainter {
   static final float PI = (float) Math.PI;
   static final float SWING = (float) (Math.PI * 3.0 / 4.0);
   static final float FAN = 1.0821042F;
   private static final int NEEDLE = 16743972;
   private static final int HUB = 3356218;
   private static final int PANEL = 1447963;
   private static final int CASE = 3817536;
   private static final int CASE_FRONT = 2106406;
   private static final int SCREW = 9081232;
   private static final int GLASS = 857362;
   private static final int LCD = 10273716;
   private static final int LCD_INK = 1780522;
   private static final int PAGE = 6094718;
   private static final int PAGE_DIM = 2054704;
   private static final int SKY = 4093116;
   private static final int GROUND = 6964264;
   private static final int LINE = 15920866;
   private static final int AMBER = 16757306;
   private static final int RED = 16726568;
   private DashPainter.Sink out;
   private float ox;
   private float oy;
   private float oz;
   private float rx;
   private float ry;
   private float rz;
   private float ux;
   private float uy;
   private float uz;
   private float nx;
   private float ny;
   private float nz;
   private float glow;
   private int tint;
   private int count;
   private static final char[] ROSE = new char[]{'N', 'E', 'S', 'W'};

   static float target(CabinDash.Gauge g, DashPainter.Readings r, float top) {
      return switch (g) {
         case SPEED -> clamp(r.speed / top, 0.0F, 1.02F);
         case TACH -> clamp(r.revs * 0.86F, 0.0F, 1.02F);
         case FUEL -> clamp(r.fuel, 0.0F, 1.0F);
         case TEMP -> clamp(r.temp, 0.0F, 1.0F);
         case VOLT -> clamp(r.volt, 0.0F, 1.0F);
         case OIL -> clamp(r.oil, 0.0F, 1.0F);
         case AIR -> clamp(r.air, 0.0F, 1.0F);
         case AIRSPEED -> clamp(r.airspeed / top, 0.0F, 1.02F);
         case ALT -> r.altitude / 1000.0F;
         case CLIMB -> clamp(r.climb / (top / 12.0F), -1.0F, 1.0F);
         case HEADING -> r.heading / 360.0F;
         case ROTOR -> clamp(r.rotor * 0.8F, 0.0F, 1.02F);
         case RPM_LEFT, RPM -> clamp(r.left * 0.9F, 0.0F, 1.02F);
         case RPM_RIGHT -> clamp(r.right * 0.9F, 0.0F, 1.02F);
      };
   }

   static float angle(CabinDash.Gauge g, float at) {
      return switch (g) {
         case FUEL, TEMP, VOLT, OIL, AIR -> (at * 2.0F - 1.0F) * 1.0821042F;
         default -> (at * 2.0F - 1.0F) * (float) (Math.PI * 3.0 / 4.0);
         case ALT, HEADING -> at * 2.0F * (float) Math.PI;
         case CLIMB -> (float) (-Math.PI / 2) + at * 2.7F;
      };
   }

   private static float clamp(float v, float lo, float hi) {
      return v > lo ? Math.min(v, hi) : lo;
   }

   public int draw(
      CabinDash.Cluster c, DashPainter.Live live, DashPainter.Readings r, Quat turn, Vec3 shift, double eyeX, double eyeY, double eyeZ, DashPainter.Sink sink
   ) {
      this.out = sink;
      this.tint = c.tint();
      this.count = 0;
      int k = 0;

      for (int f = 0; f < c.faces().size(); f++) {
         CabinDash.Face face = c.faces().get(f);
         List<CabinDash.Item> items = face.items();
         this.place(face, turn, shift);
         if ((eyeX - this.ox) * this.nx + (eyeY - this.oy) * this.ny + (eyeZ - this.oz) * this.nz <= 0.01) {
            k += items.size();
         } else {
            for (int i = 0; i < items.size(); k++) {
               this.item(items.get(i), k, live, r);
               i++;
            }
         }
      }

      this.out = null;
      return this.count;
   }

   private void place(CabinDash.Face f, Quat turn, Vec3 shift) {
      Vec3 n = f.n();
      Vec3 r = f.right();
      Vec3 u = f.up();
      double x = n.x() * f.d();
      double y = n.y() * f.d();
      double z = n.z() * f.d();
      if (f.steered() && turn != null) {
         Vec3 o = turn.rotate(new Vec3(x, y, z)).add(shift);
         x = o.x();
         y = o.y();
         z = o.z();
         n = turn.rotate(n);
         r = turn.rotate(r);
         u = turn.rotate(u);
      }

      this.ox = (float)x;
      this.oy = (float)y;
      this.oz = (float)z;
      this.nx = (float)n.x();
      this.ny = (float)n.y();
      this.nz = (float)n.z();
      this.rx = (float)r.x();
      this.ry = (float)r.y();
      this.rz = (float)r.z();
      this.ux = (float)u.x();
      this.uy = (float)u.y();
      this.uz = (float)u.z();
   }

   private void item(CabinDash.Item i, int k, DashPainter.Live live, DashPainter.Readings r) {
      this.glow = live.glow;
      boolean on = r.power && !r.dead;
      float x = i.x();
      float y = i.y();
      float z = i.base();
      switch (i.show()) {
         case DIAL:
            this.dial(i, live.at(k), r, on);
            break;
         case LAMP:
            this.lamp(i, on && i.lamp() != CabinDash.Lamp.SPARE && ((r.lamps & 1 << i.lamp().ordinal()) != 0 || live.checking()));
            break;
         case PLATE:
            this.glow = 0.0F;
            this.rect(x - i.w(), y - i.h(), x + i.w(), y + i.h(), z + 0.0015F, 1447963);
            break;
         case BOX:
            this.housing(i);
            break;
         case LCD:
         case SCREEN:
            this.screen(i, r, on, i.show() == CabinDash.Show.LCD);
            break;
         case HORIZON:
            this.horizon(i, live, on);
            break;
         case ENGINES:
            this.engines(i, r, on);
            break;
         case COMPASS:
            this.compass(i, r, on);
            break;
         case TEXT:
            this.text(i, r, on);
            break;
         case RADIO:
            this.radio(i, r, live, on || r.tuned);
      }
   }

   private void dial(CabinDash.Item i, float at, DashPainter.Readings r, boolean on) {
      CabinDash.Gauge g = i.gauge();
      boolean big = i.big();
      int n = big ? 24 : 16;
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.003F;
      float px = 2.0F * i.w() / n;
      float s = 128.0F;
      int fx = DashAtlas.faceX(g, big);
      int fy = DashAtlas.faceY(g, big);
      this.quad(
         x - i.w(),
         y - i.h(),
         x + i.w(),
         y + i.h(),
         z,
         fx / s,
         (fy + n) / s,
         (fx + n) / s,
         fy / s,
         mix(16777215, this.tint, Math.max(0.0F, this.glow * 2.0F - 1.0F) * 0.85F),
         this.glow
      );
      float under = big ? -9.6F * px : -7.0F * px;
      if (g == CabinDash.Gauge.SPEED) {
         this.rect(x - 6.0F * px, y + under - 0.6F * px, x + 6.0F * px, y + under + 5.6F * px, z + 6.0E-4F, 526602);
         if (on) {
            this.number(Math.round(r.speed), 3, x + 5.5F * px, y + under, px, z + 0.0014F, this.ink(), 2.0F);
         }
      }

      if (g == CabinDash.Gauge.TACH && (big || !i.window()) && on) {
         float gy = i.window() ? -7.4F * px : under;
         int sign = DashAtlas.glyph(r.gear);
         if (sign >= 0) {
            this.glyph(sign, x - 1.5F * px, y + gy, px, z + 0.0014F, this.ink(), 2.0F);
         }
      }

      if (i.window()) {
         float fuel = on ? clamp(r.fuel, 0.0F, 1.0F) : 0.0F;
         float gy = big ? -10.6F * px : -6.8F * px;
         int lit = (int)Math.ceil(fuel * 6.0F - 0.02F);

         for (int b = 0; b < 6; b++) {
            float bx = x + (b - 3) * 1.7F * px;
            boolean hot = b < lit;
            this.rect(
               bx + 0.2F * px, y + gy, bx + 1.5F * px, y + gy + 1.7F * px, z + 0.0012F, hot ? (lit < 2 ? 16726568 : this.ink()) : 2764080, hot ? 2.0F : 0.0F
            );
         }
      }

      float len = i.w();
      this.glow = Math.max(this.glow * 0.9F, 0.0F);
      if (g == CabinDash.Gauge.ALT) {
         this.hand(x, y, z + 0.003F, angle(g, at / 10.0F), len * 0.46F, len * 0.1F, px * 1.5F, 15920866);
         this.hand(x, y, z + 0.0055F, angle(g, at), len * 0.8F, len * 0.16F, px, 16743972);
      } else {
         this.hand(x, y, z + 0.004F, angle(g, at), len * (big ? 0.8F : 0.76F), len * 0.18F, px * (big ? 1.25F : 1.1F), 16743972);
      }

      float hub = px * (big ? 1.7F : 1.3F);
      this.block(x - hub, y - hub, x + hub, y + hub, z, z + Math.min(0.011F, px * 1.6F), 3356218, this.glow);
   }

   private int ink() {
      return this.tint == 15134975 ? 14217952 : (this.tint == 16764812 ? 16756810 : 9240476);
   }

   private void hand(float cx, float cy, float z, float a, float length, float tail, float width, int rgb) {
      float sx = (float)Math.sin(a);
      float sy = (float)Math.cos(a);
      float px = sy * width / 2.0F;
      float py = -sx * width / 2.0F;
      float top = z + Math.min(0.004F, width * 0.6F);
      float x0 = cx - sx * tail;
      float y0 = cy - sy * tail;
      float x1 = cx + sx * length;
      float y1 = cy + sy * length;
      int dark = mix(rgb, 0, 0.42F);
      this.flat(x0 - px, y0 - py, x0 + px, y0 + py, x1 + px, y1 + py, x1 - px, y1 - py, top, rgb, this.glow);
      this.wall(x0 + px, y0 + py, x1 + px, y1 + py, z, top, dark);
      this.wall(x1 + px, y1 + py, x1 - px, y1 - py, z, top, dark);
      this.wall(x1 - px, y1 - py, x0 - px, y0 - py, z, top, dark);
      this.wall(x0 - px, y0 - py, x0 + px, y0 + py, z, top, dark);
   }

   private static int colour(CabinDash.Lamp l) {
      return switch (l) {
         case PARK, CHARGE, FIRE -> 16724770;
         case ENGINE, FUEL -> 16753182;
         case LIGHTS, READY -> 4649050;
         case LOW -> 16050632;
         case SPARE -> 9344148;
      };
   }

   private void lamp(CabinDash.Item i, boolean on) {
      int c = colour(i.lamp());
      int body = on ? c : mix(c, 1053204, 0.78F);
      float x = i.x();
      float y = i.y();
      float z = i.base();
      float d = Math.min(0.007F, i.h() * 0.5F);
      float keep = this.glow;
      if (!on) {
         this.glow *= 0.35F;
      }

      this.block(x - i.w(), y - i.h(), x + i.w(), y + i.h(), z, z + d, body, on ? 2.0F : this.glow);
      if (on) {
         float b = Math.min(i.w(), i.h()) * 0.28F;
         this.rect(x - i.w() + b, y + i.h() - 2.0F * b, x - i.w() + 2.0F * b, y + i.h() - b, z + d + 4.0E-4F, mix(c, 16777215, 0.75F), 2.0F);
      }

      if (i.lamp() != CabinDash.Lamp.SPARE) {
         float h = Math.min(i.w(), i.h()) * 0.94F;
         float s = 128.0F;
         int lx = DashAtlas.lensX(i.lamp());
         int ly = DashAtlas.lensY();
         this.quad(
            x - h,
            y - h,
            x + h,
            y + h,
            z + d + 7.0E-4F,
            lx / s,
            (ly + 8) / s,
            (lx + 8) / s,
            ly / s,
            on ? mix(c, 0, 0.72F) : mix(c, 10133664, 0.45F),
            on ? 1.4F : this.glow
         );
      }

      this.glow = keep;
   }

   private void housing(CabinDash.Item i) {
      float x0 = i.x() - i.w();
      float x1 = i.x() + i.w();
      float y0 = i.y() - i.h();
      float y1 = i.y() + i.h();
      float z = i.base();
      float t = Math.min(0.012F, i.h() * 0.16F);
      float s = Math.min(0.0065F, t * 0.55F);
      this.glow = 0.0F;
      this.block(x0, y0, x1, y1, 0.0F, z, 3817536, 0.0F);
      this.rect(x0 + t * 0.5F, y0 + t * 0.5F, x1 - t * 0.5F, y1 - t * 0.5F, z + 0.001F, 2106406);

      for (int c = 0; c < 4; c++) {
         float sx = (c & 1) == 0 ? x0 + t * 0.9F : x1 - t * 0.9F - s;
         float sy = c < 2 ? y0 + t * 0.9F : y1 - t * 0.9F - s;
         this.rect(sx, sy, sx + s, sy + s, z + 0.0016F, 9081232);
      }
   }

   private void screen(CabinDash.Item i, DashPainter.Readings r, boolean on, boolean lcd) {
      float w = i.w();
      float h = i.h();
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.002F;
      int back = lcd ? (on ? 10273716 : 4082503) : 857362;
      int ink = lcd ? 1780522 : this.ink();
      int off = lcd ? mix(10273716, 1780522, 0.16F) : 1844770;
      float light = on ? (lcd ? 1.2F : 2.0F) : 0.0F;
      this.rect(x - w, y - h, x + w, y + h, z, back, lcd && on ? 1.1F : 0.0F);
      if (on) {
         float px = Math.min(w * 2.0F / 26.0F, h * 2.0F / 21.0F);
         float l = x - 12.0F * px;
         float b = y - 9.5F * px;
         int revs = Math.round(clamp(r.revs, 0.0F, 1.15F) * 12.0F);
         int fuel = (int)Math.ceil(clamp(r.fuel, 0.0F, 1.0F) * 8.0F - 0.02F);

         for (int k = 0; k < 14; k++) {
            boolean hot = k < revs;
            this.rect(
               l + k * 1.72F * px,
               b + 17.0F * px,
               l + (k * 1.72F + 1.3F) * px,
               b + 19.0F * px,
               z + 8.0E-4F,
               hot ? (k >= 12 ? 16726568 : ink) : off,
               hot ? light : (lcd ? 1.1F : 0.0F)
            );
         }

         this.number(Math.round(r.speed), 3, l + 17.0F * px, b + 5.0F * px, px * 2.0F, z + 8.0E-4F, ink, light);
         int sign = DashAtlas.glyph(r.gear);
         if (sign >= 0) {
            this.glyph(sign, l + 20.0F * px, b + 7.5F * px, px * 1.5F, z + 8.0E-4F, ink, light);
         }

         for (int k = 0; k < 8; k++) {
            boolean hot = k < fuel;
            this.rect(
               l + (5.0F + k * 2.4F) * px,
               b + 0.6F * px,
               l + (5.0F + k * 2.4F + 1.9F) * px,
               b + 2.8F * px,
               z + 8.0E-4F,
               hot ? (fuel < 2 ? 16726568 : ink) : off,
               hot ? light : (lcd ? 1.1F : 0.0F)
            );
         }

         float s = 128.0F;
         int lx = DashAtlas.lensX(CabinDash.Lamp.FUEL);
         int ly = DashAtlas.lensY();
         this.quad(l - 0.4F * px, b - 0.6F * px, l + 4.2F * px, b + 4.0F * px, z + 8.0E-4F, lx / s, (ly + 8) / s, (lx + 8) / s, ly / s, ink, light);
      }
   }

   private void horizon(CabinDash.Item i, DashPainter.Live live, boolean on) {
      float w = i.w();
      float h = i.h();
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.003F;
      float a = live.roll * (float) Math.PI / 180.0F;
      float s = (float)Math.sin(a);
      float c = (float)Math.cos(a);
      float deg = h / 26.0F;
      float shift = -live.pitch * deg;
      float light = on ? Math.max(this.glow, 1.0F) : this.glow;
      int columns = 16;
      float cw = 2.0F * w / columns;
      int sky = on ? 4093116 : mix(4093116, 0, 0.55F);
      int ground = on ? 6964264 : mix(6964264, 0, 0.55F);

      for (int k = 0; k < columns; k++) {
         float px = -w + (k + 0.5F) * cw;
         float half = h;
         if (i.big()) {
            float q = Math.abs(k + 0.5F - columns / 2.0F) / (columns / 2.0F);
            half = h * (q < 0.27F ? 1.0F : (q < 0.52F ? 0.89F : (q < 0.77F ? 0.67F : 0.42F)));
         }

         float x0 = x - w + k * cw;
         float x1 = x0 + cw;
         boolean up = c >= 0.0F;
         float split;
         if (Math.abs(c) < 0.02F) {
            split = px * s * -1.0F - shift > 0.0F ? -half : half;
         } else {
            split = clamp((shift + px * s) / c, -half, half);
         }

         if (Math.abs(c) < 0.02F) {
            up = true;
         }

         split = Math.round(split / (cw * 0.5F)) * cw * 0.5F;
         split = clamp(split, -half, half);
         if (split < half) {
            this.rect(x0, y + split, x1, y + half, z, up ? sky : ground, light);
         }

         if (split > -half) {
            this.rect(x0, y - half, x1, y + split, z, up ? ground : sky, light);
         }
      }

      float t = Math.min(w, h) * 0.045F;
      int line = on ? 15920866 : 7236710;

      for (int k = -3; k <= 3; k++) {
         float off = k * 10 * deg + shift;
         if (!(Math.abs(off) > h * 0.62F)) {
            float l = k == 0 ? Math.min(w, h) * 0.8F : ((k & 1) == 0 ? w * 0.34F : w * 0.2F);
            this.bar(x - s * off, y + c * off, c, s, l, t, z + 0.001F, line, light);
         }
      }

      float m = Math.min(w, h);
      this.block(x - m * 0.62F, y - t, x - m * 0.22F, y + t, z + 0.001F, z + 0.005F, 16743972, light);
      this.block(x + m * 0.22F, y - t, x + m * 0.62F, y + t, z + 0.001F, z + 0.005F, 16743972, light);
      this.block(x - t * 1.3F, y - t * 1.3F, x + t * 1.3F, y + t * 1.3F, z + 0.001F, z + 0.005F, 16743972, light);
   }

   private void engines(CabinDash.Item i, DashPainter.Readings r, boolean on) {
      float w = i.w();
      float h = i.h();
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.002F;
      float px = Math.min(w, h) * 2.0F / 34.0F;
      this.rect(x - w, y - h, x + w, y + h, z, 857362, 0.0F);
      if (on) {
         for (int k = 0; k < 4; k++) {
            float v = k == 0 ? r.left : (k == 1 ? r.right : (k == 2 ? r.temp : r.fuel));
            float cx = x + (k - 1.5F) * 8.2F * px;
            float b = y - 9.0F * px;
            if (!Float.isNaN(v)) {
               int c = (k != 2 || !(v > 0.9F)) && (k != 3 || !(v < 0.14F)) ? (k == 3 && v < 0.25F ? 16757306 : 6094718) : 16726568;
               this.rect(cx - 2.0F * px, b, cx + 2.0F * px, b + 17.0F * px, z + 6.0E-4F, 1319962, 0.6F);
               this.rect(cx - 2.0F * px, b, cx + 2.0F * px, b + 17.0F * px * clamp(v / (k == 3 ? 1.0F : 1.1F), 0.0F, 1.0F), z + 0.0012F, c, 2.0F);
               if (k < 2) {
                  this.rect(cx - 2.6F * px, b + 17.0F * px / 1.1F - 0.3F * px, cx + 2.6F * px, b + 17.0F * px / 1.1F + 0.3F * px, z + 0.0016F, 16757306, 2.0F);
               }

               this.number(Math.round(clamp(v, 0.0F, 9.99F) * 100.0F), 3, cx + 3.7F * px * 0.93F, b + 18.8F * px, px * 0.68F, z + 8.0E-4F, c, 2.0F);
               if (k < 2) {
                  this.glyph(
                     DashAtlas.glyph((char)(k == 1 ? 'R' : (Float.isNaN(r.right) ? 'N' : 'L'))), cx - 1.5F * px, b - 6.4F * px, px, z + 8.0E-4F, 6094718, 2.0F
                  );
               } else if (k == 2) {
                  this.glyph(DashAtlas.glyph('H'), cx - 1.5F * px, b - 6.4F * px, px, z + 8.0E-4F, 6094718, 2.0F);
               } else {
                  float s = 128.0F;
                  int lx = DashAtlas.lensX(CabinDash.Lamp.FUEL);
                  int ly = DashAtlas.lensY();
                  this.quad(
                     cx - 3.4F * px, b - 7.4F * px, cx + 3.4F * px, b - 0.6F * px, z + 8.0E-4F, lx / s, (ly + 8) / s, (lx + 8) / s, ly / s, 6094718, 2.0F
                  );
               }
            }
         }
      }
   }

   private void compass(CabinDash.Item i, DashPainter.Readings r, boolean on) {
      float w = i.w();
      float h = i.h();
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.002F;
      float px = Math.min(w, h) * 2.0F / 34.0F;
      this.rect(x - w, y - h, x + w, y + h, z, 857362, 0.0F);
      if (on) {
         float cy = y - 3.0F * px;
         float rad = 11.4F * px;

         for (int k = 0; k < 36; k++) {
            float a = (k * 10 - r.heading) * (float) Math.PI / 180.0F;
            float s = (float)Math.sin(a);
            float c = (float)Math.cos(a);
            boolean big = k % 3 == 0;
            float l = big ? 1.5F * px : 0.8F * px;
            this.bar(x + s * (rad - l), cy + c * (rad - l), s, c, l, big ? 0.45F * px : 0.32F * px, z + 8.0E-4F, big ? 6094718 : 2054704, 2.0F);
         }

         for (int k = 0; k < 4; k++) {
            float a = (k * 90 - r.heading) * (float) Math.PI / 180.0F;
            this.glyph(
               DashAtlas.glyph(ROSE[k]),
               x + (float)Math.sin(a) * rad * 0.62F - 1.2F * px,
               cy + (float)Math.cos(a) * rad * 0.62F - 2.0F * px,
               px * 0.8F,
               z + 8.0E-4F,
               k == 0 ? 16757306 : 6094718,
               2.0F
            );
         }

         this.rect(x - 0.4F * px, cy - 2.2F * px, x + 0.4F * px, cy + 2.6F * px, z + 0.0012F, 15920866, 2.0F);
         this.rect(x - 2.2F * px, cy - 0.2F * px, x + 2.2F * px, cy + 0.6F * px, z + 0.0012F, 15920866, 2.0F);
         this.rect(x - 1.1F * px, cy - 2.2F * px, x + 1.1F * px, cy - 1.5F * px, z + 0.0012F, 15920866, 2.0F);
         this.rect(x - 0.5F * px, cy + rad, x + 0.5F * px, cy + rad + 1.6F * px, z + 0.0012F, 16757306, 2.0F);
         this.digits(Math.floorMod(Math.round(r.heading), 360), 3, x + 4.4F * px, y + 11.2F * px, px * 0.8F, z + 8.0E-4F, 6094718, 2.0F, true);
      }
   }

   private void text(CabinDash.Item i, DashPainter.Readings r, boolean on) {
      float w = i.w();
      float h = i.h();
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.002F;
      float px = Math.min(w * 2.0F / 28.0F, h * 2.0F / 23.0F);
      this.rect(x - w, y - h, x + w, y + h, z, 857362, 0.0F);
      if (on) {
         for (int k = 0; k < 3; k++) {
            float ly = y + (4.5F - k * 7) * px;
            this.glyph(DashAtlas.glyph((char)(k == 0 ? 'V' : (k == 1 ? 'H' : 'K'))), x - 12.0F * px, ly, px, z + 8.0E-4F, 2054704, 2.0F);
            if (k == 2) {
               this.digits(Math.floorMod(Math.round(r.heading), 360), 3, x + 12.0F * px, ly, px, z + 8.0E-4F, 6094718, 2.0F, true);
            } else {
               this.number(Math.max(0, Math.round(k == 0 ? r.airspeed : r.altitude)), 5, x + 12.0F * px, ly, px, z + 8.0E-4F, 6094718, 2.0F);
            }
         }
      }
   }

   private void radio(CabinDash.Item i, DashPainter.Readings r, DashPainter.Live live, boolean on) {
      float w = i.w();
      float h = i.h();
      float x = i.x();
      float y = i.y();
      float z = i.base() + 0.0018F;
      float dim = Math.max(this.glow, 0.35F);
      this.rect(x - w, y - h, x + w, y + h, z, 1053204, 0.0F);
      this.rect(x - w, y + h * 0.93F, x + w, y + h, z + 6.0E-4F, 4870480, 0.0F);
      float kx = x + -0.77F * w;
      float k = 0.52F * h;
      float a = (r.volume * 2.0F - 1.0F) * (float) (Math.PI * 3.0 / 4.0);
      float s = (float)Math.sin(a);
      float c = (float)Math.cos(a);
      boolean knob = r.pointed == 1;

      for (int d = 0; d < 9; d++) {
         float q = (d / 8.0F * 2.0F - 1.0F) * (float) (Math.PI * 3.0 / 4.0);
         float sx = kx + (float)Math.sin(q) * k * 1.42F;
         float sy = y + (float)Math.cos(q) * k * 1.42F;
         float m = h * 0.055F;
         boolean lit = r.tuned && d / 8.0F <= r.volume + 0.01F;
         this.rect(sx - m, sy - m, sx + m, sy + m, z + 8.0E-4F, lit ? 6094718 : 3818048, lit ? 2.0F : dim);
      }

      this.block(kx - k, y - k * 0.55F, kx + k, y + k * 0.55F, z, z + 0.013F, knob ? 9081488 : 5659996, dim);
      this.block(kx - k * 0.55F, y - k, kx + k * 0.55F, y + k, z, z + 0.013F, knob ? 9081488 : 5659996, dim);
      this.block(kx - k * 0.82F, y - k * 0.82F, kx + k * 0.82F, y + k * 0.82F, z, z + 0.0136F, knob ? 10134432 : 6581354, dim);
      this.bar(kx + s * k * 0.5F, y + c * k * 0.5F, s, c, k * 0.34F, k * 0.13F, z + 0.0142F, r.tuned ? 16757306 : 15263968, r.tuned ? 2.0F : dim);
      float l = x + -0.5F * w;
      float e = x + 0.95F * w;
      float b = y + -0.06F * h;
      float t = y + 0.86F * h;
      float px = (t - b) / 8.0F;
      this.rect(l, b, e, t, z + 8.0E-4F, r.tuned ? 1325087 : 792338, r.tuned ? 1.1F : 0.0F);
      if (r.tuned) {
         float gx = l + px;
         float gy = b + 1.5F * px;
         if (r.station > 0) {
            this.glyph(DashAtlas.glyph('P'), gx, gy, px, z + 0.0014F, 6094718, 2.0F);
            this.digits(r.station, 2, gx + (r.station > 9 ? 11 : 7) * px, gy, px, z + 0.0014F, 6094718, 2.0F, false);
         } else {
            this.glyph(DashAtlas.glyph('L'), gx, gy, px, z + 0.0014F, 16757306, 2.0F);
         }

         float from = l + 14.0F * px;
         float step = (e - px - from) / 12.0F;

         for (int n = 0; n < 12; n++) {
            float v = 0.5F + 0.5F * (float)Math.sin(live.clock() * (5.1F + n * 0.63F) + n * 1.9F) * (float)Math.sin(live.clock() * (2.3F + n * 0.31F) + n);
            int up = 1 + Math.round(v * 5.0F);
            this.rect(from + n * step, gy, from + (n + 0.72F) * step, gy + up * px * 0.9F, z + 0.0014F, up > 5 ? 16757306 : 6094718, 2.0F);
         }
      }

      for (int n = 0; n < 6; n++) {
         float cx = RadioPanel.keyX(i, n);
         float hw = RadioPanel.keyHalf(i);
         float y0 = y + -0.86F * h;
         float y1 = y + -0.24F * h;
         float q = (y1 - y0) / 7.4F;
         boolean lit = r.tuned && r.station == n + 1;
         boolean hover = r.pointed == 3 + n;
         this.block(cx - hw, y0, cx + hw, y1, z, z + (lit ? 0.004F : 0.0065F), lit ? 3041854 : (hover ? 6976112 : 3949378), lit ? 1.1F : dim);
         this.glyph(n + 1, cx - 1.5F * q, y0 + 1.2F * q, q, z + (lit ? 0.0046F : 0.0071F), lit ? 6094718 : 15001826, lit ? 2.0F : Math.max(dim, 0.6F));
      }

      if (r.pointed != 0) {
         int f = 16769658;
         float o = h * 0.09F;
         if (r.pointed == 1) {
            this.frame(kx - k * 1.2F, y - k * 1.2F, kx + k * 1.2F, y + k * 1.2F, o, z + 0.015F, f);
         } else if (r.pointed == 2) {
            this.frame(l - o, b - o, e + o, t + o, o, z + 0.002F, f);
         } else {
            float cx = RadioPanel.keyX(i, r.pointed - 3);
            float hw = RadioPanel.keyHalf(i);
            this.frame(cx - hw - o * 0.5F, y + -0.86F * h - o * 0.5F, cx + hw + o * 0.5F, y + -0.24F * h + o * 0.5F, o, z + 0.0078F, f);
         }
      }
   }

   private void frame(float x0, float y0, float x1, float y1, float t, float z, int rgb) {
      this.rect(x0, y0, x1, y0 + t, z, rgb, 2.0F);
      this.rect(x0, y1 - t, x1, y1, z, rgb, 2.0F);
      this.rect(x0, y0 + t, x0 + t, y1 - t, z, rgb, 2.0F);
      this.rect(x1 - t, y0 + t, x1, y1 - t, z, rgb, 2.0F);
   }

   private void number(int value, int places, float right, float y, float px, float z, int rgb, float light) {
      this.digits(Math.max(0, value), places, right, y, px, z, rgb, light, false);
   }

   private void digits(int value, int places, float right, float y, float px, float z, int rgb, float light, boolean zeros) {
      for (int k = 0; k < places; k++) {
         right -= 3.0F * px;
         this.glyph(value % 10, right, y, px, z, rgb, light);
         right -= px;
         value /= 10;
         if (value == 0 && !zeros) {
            return;
         }
      }
   }

   private void glyph(int g, float x, float y, float px, float z, int rgb, float light) {
      float s = 128.0F;
      int gx = DashAtlas.glyphX(g);
      int gy = DashAtlas.glyphY(g);
      this.quad(x, y, x + 3.0F * px, y + 5.0F * px, z, gx / s, (gy + 5) / s, (gx + 3) / s, gy / s, rgb, light);
   }

   private void rect(float x0, float y0, float x1, float y1, float z, int rgb) {
      this.rect(x0, y0, x1, y1, z, rgb, this.glow);
   }

   private void rect(float x0, float y0, float x1, float y1, float z, int rgb, float light) {
      this.quad(x0, y0, x1, y1, z, 0.98046875F, 0.98046875F, 0.98046875F, 0.98046875F, rgb, light);
   }

   private void bar(float x, float y, float dx, float dy, float l, float t, float z, int rgb, float light) {
      this.flat(
         x - dx * l + dy * t,
         y - dy * l - dx * t,
         x + dx * l + dy * t,
         y + dy * l - dx * t,
         x + dx * l - dy * t,
         y + dy * l + dx * t,
         x - dx * l - dy * t,
         y - dy * l + dx * t,
         z,
         rgb,
         light
      );
   }

   private void quad(float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int rgb, float light) {
      this.point(x0, y0, z, u0, v0, rgb, light, this.nx, this.ny, this.nz);
      this.point(x1, y0, z, u1, v0, rgb, light, this.nx, this.ny, this.nz);
      this.point(x1, y1, z, u1, v1, rgb, light, this.nx, this.ny, this.nz);
      this.point(x0, y1, z, u0, v1, rgb, light, this.nx, this.ny, this.nz);
      this.count++;
   }

   private void flat(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, float z, int rgb, float light) {
      float u = 0.98046875F;
      float v = 0.98046875F;
      this.point(ax, ay, z, u, v, rgb, light, this.nx, this.ny, this.nz);
      this.point(bx, by, z, u, v, rgb, light, this.nx, this.ny, this.nz);
      this.point(cx, cy, z, u, v, rgb, light, this.nx, this.ny, this.nz);
      this.point(dx, dy, z, u, v, rgb, light, this.nx, this.ny, this.nz);
      this.count++;
   }

   private void wall(float ax, float ay, float bx, float by, float z0, float z1, int rgb) {
      this.wall(ax, ay, bx, by, z0, z1, rgb, this.glow);
   }

   private void wall(float ax, float ay, float bx, float by, float z0, float z1, int rgb, float light) {
      float dx = bx - ax;
      float dy = by - ay;
      float l = (float)Math.sqrt(dx * dx + dy * dy);
      if (!(l < 1.0E-6F)) {
         float px = dy / l;
         float py = -dx / l;
         float wx = this.rx * px + this.ux * py;
         float wy = this.ry * px + this.uy * py;
         float wz = this.rz * px + this.uz * py;
         float u = 0.98046875F;
         float v = 0.98046875F;
         this.point(ax, ay, z0, u, v, rgb, light, wx, wy, wz);
         this.point(bx, by, z0, u, v, rgb, light, wx, wy, wz);
         this.point(bx, by, z1, u, v, rgb, light, wx, wy, wz);
         this.point(ax, ay, z1, u, v, rgb, light, wx, wy, wz);
         this.count++;
      }
   }

   private void block(float x0, float y0, float x1, float y1, float z0, float z1, int rgb, float light) {
      this.rect(x0, y0, x1, y1, z1, rgb, light);
      int side = mix(rgb, 0, 0.35F);
      this.wall(x0, y0, x1, y0, z0, z1, side, light);
      this.wall(x1, y0, x1, y1, z0, z1, side, light);
      this.wall(x1, y1, x0, y1, z0, z1, side, light);
      this.wall(x0, y1, x0, y0, z0, z1, side, light);
   }

   private void point(float x, float y, float z, float u, float v, int rgb, float light, float mx, float my, float mz) {
      this.out
         .vertex(
            this.ox + this.rx * x + this.ux * y + this.nx * z,
            this.oy + this.ry * x + this.uy * y + this.ny * z,
            this.oz + this.rz * x + this.uz * y + this.nz * z,
            u,
            v,
            rgb,
            light,
            mx,
            my,
            mz
         );
   }

   static int mix(int a, int b, float t) {
      if (t <= 0.0F) {
         return a;
      } else if (t >= 1.0F) {
         return b;
      } else {
         int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
         int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
         int l = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
         return r << 16 | g << 8 | l;
      }
   }

   public static final class Live {
      private static final float SWEEP = 0.42F;
      private static final float CHECK = 1.1F;
      private static final float DAY = 0.5F;
      final float[] at;
      final float[] speed;
      private float since = 99.0F;
      private float clock;
      private boolean fresh = true;
      private boolean powered;
      float pitch;
      float roll;
      float glow;

      public Live(CabinDash.Cluster cluster) {
         int n = 0;

         for (CabinDash.Face f : cluster.faces()) {
            n += f.items().size();
         }

         this.at = new float[n];
         this.speed = new float[n];
      }

      boolean checking() {
         return this.powered && this.since < 1.1F;
      }

      float clock() {
         return this.clock;
      }

      public float at(int index) {
         return this.at[index];
      }

      public void step(CabinDash.Cluster c, DashPainter.Readings r, float dt) {
         dt = Math.max(0.0F, Math.min(0.1F, dt));
         this.clock = (this.clock + dt) % 3600.0F;
         boolean on = r.power && !r.dead;
         if (on && !this.powered && !this.fresh) {
            this.since = 0.0F;
         }

         this.powered = on;
         this.since = Math.min(99.0F, this.since + dt);
         float ease = 1.0F - (float)Math.exp(-dt * 9.0F);
         float pitchTo = r.dead ? -24.0F : r.pitch;
         float rollTo = r.dead ? 31.0F : r.roll;
         this.glow = this.glow + ((on ? (r.lit ? 1.0F : 0.5F) : 0.0F) - this.glow) * ease;
         this.pitch = this.pitch + (pitchTo - this.pitch) * (this.fresh ? 1.0F : (ease * 1.6F > 1.0F ? 1.0F : ease * 1.6F));
         float turn = wrap(rollTo - this.roll);
         this.roll = wrap(this.roll + turn * (this.fresh ? 1.0F : (ease * 1.6F > 1.0F ? 1.0F : ease * 1.6F)));
         int k = 0;

         for (int f = 0; f < c.faces().size(); f++) {
            List<CabinDash.Item> items = c.faces().get(f).items();

            for (int i = 0; i < items.size(); k++) {
               CabinDash.Gauge g = items.get(i).gauge();
               if (g != null) {
                  float to = DashPainter.target(g, r, c.top());
                  boolean own = g == CabinDash.Gauge.ALT || g == CabinDash.Gauge.HEADING || g == CabinDash.Gauge.CLIMB || g == CabinDash.Gauge.AIRSPEED;
                  if (r.dead) {
                     to = 0.0F;
                  } else if (!own) {
                     if (!on) {
                        to = 0.0F;
                     } else if (this.since < 0.42F) {
                        to = 1.0F;
                     }
                  }

                  if (g == CabinDash.Gauge.HEADING) {
                     to = this.at[k] + turns(to - this.at[k]);
                  }

                  if (g == CabinDash.Gauge.TACH && on && r.running) {
                     to += 0.004F * (float)Math.sin(this.clock * 47.0F + k) + 0.003F * (float)Math.sin(this.clock * 71.0F);
                  }

                  if (this.fresh) {
                     this.at[k] = to;
                  } else {
                     float w = slow(g) ? 6.5F : 13.0F;
                     float z = slow(g) ? 0.95F : 0.72F;
                     int n = Math.max(1, (int)Math.ceil(dt * 90.0F));
                     float h = dt / n;

                     for (int s = 0; s < n; s++) {
                        this.speed[k] = this.speed[k] + (w * w * (to - this.at[k]) - 2.0F * z * w * this.speed[k]) * h;
                        this.at[k] = this.at[k] + this.speed[k] * h;
                     }

                     if (!own && this.at[k] < 0.0F) {
                        this.at[k] = 0.0F;
                        if (this.speed[k] < 0.0F) {
                           this.speed[k] = this.speed[k] * -0.25F;
                        }
                     }

                     if (!own && this.at[k] > 1.03F) {
                        this.at[k] = 1.03F;
                        if (this.speed[k] > 0.0F) {
                           this.speed[k] = this.speed[k] * -0.25F;
                        }
                     }
                  }
               }

               i++;
            }
         }

         this.fresh = false;
      }

      private static boolean slow(CabinDash.Gauge g) {
         return g == CabinDash.Gauge.FUEL || g == CabinDash.Gauge.TEMP || g == CabinDash.Gauge.OIL || g == CabinDash.Gauge.AIR;
      }

      private static float turns(float t) {
         return t - Math.round(t);
      }

      private static float wrap(float deg) {
         return deg - 360 * Math.round(deg / 360.0F);
      }
   }

   public static final class Readings {
      public boolean power;
      public boolean running;
      public boolean lit;
      public boolean dead;
      public float speed;
      public float revs;
      public float fuel;
      public float temp;
      public float volt;
      public float oil;
      public float air;
      public float airspeed;
      public float altitude;
      public float climb;
      public float heading;
      public float pitch;
      public float roll;
      public float rotor;
      public float left;
      public float right;
      public int lamps;
      public char gear = ' ';
      public boolean tuned;
      public int station;
      public int pointed;
      public float volume;

      public void clear() {
         this.tuned = false;
         this.station = this.pointed = 0;
         this.volume = 0.0F;
         this.power = this.running = this.lit = this.dead = false;
         this.speed = this.revs = this.fuel = this.temp = this.volt = this.oil = this.air = this.airspeed = this.altitude = this.climb = this.heading = this.pitch = this.roll = this.rotor = this.left = this.right = 0.0F;
         this.lamps = 0;
         this.gear = ' ';
      }

      public void lamp(CabinDash.Lamp lamp, boolean on) {
         if (on) {
            this.lamps = this.lamps | 1 << lamp.ordinal();
         }
      }
   }

   @FunctionalInterface
   public interface Sink {
      void vertex(float var1, float var2, float var3, float var4, float var5, int var6, float var7, float var8, float var9, float var10);
   }
}
