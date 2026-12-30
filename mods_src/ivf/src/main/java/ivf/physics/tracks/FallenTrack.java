package ivf.physics.tracks;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FallenTrack {
   private static final int STEPS = 4;
   private static final int PASSES = 10;
   private static final double DT = 0.0125;
   private static final double GRAVITY = 9.81;
   private static final double RADIUS = 0.09;
   private static final double TOP = 0.02;
   private static final double FASTEST = 0.2;
   private static final double SLIDE = 0.7;
   private static final double FOLD = 0.95;
   private static final int FADE = 110;
   private static final int FADING = 60;
   private static final double CLIMB = 1.1;
   private static final double NUDGE = 0.35;
   private static final double TAIL = 0.6;
   private static final int REST = 8;
   private static final int LONGEST = 240;
   private static final int LOOK = 20;
   private final int n;
   private final double pitch;
   private final double thickness;
   private final Vec3 right;
   private final double[] x;
   private final double[] y;
   private final double[] z;
   private final double[] px;
   private final double[] py;
   private final double[] pz;
   private final double[] lx;
   private final double[] ly;
   private final double[] lz;
   private final BitSet held = new BitSet();
   private final Map<Long, double[]> cells = new HashMap<>();
   private boolean resting;
   private int still;
   private int age;
   private int look;
   private double moved;
   private final List<double[]> found = new ArrayList<>();

   private FallenTrack(int joints, double pitch, double thickness, Vec3 right) {
      this.n = joints;
      this.pitch = pitch;
      this.thickness = thickness;
      this.right = right;
      this.x = new double[this.n];
      this.y = new double[this.n];
      this.z = new double[this.n];
      this.px = new double[this.n];
      this.py = new double[this.n];
      this.pz = new double[this.n];
      this.lx = new double[this.n];
      this.ly = new double[this.n];
      this.lz = new double[this.n];
   }

   public static FallenTrack lay(BodyState hull, QmpTread.Pose[] strip, int rear, double thickness, FallenTrack.Solids solids) {
      double pitch = strip.length < 2 ? 0.15 : strip[0].position().subtract(strip[1].position()).length();
      FallenTrack t = new FallenTrack(strip.length + 1, pitch, thickness, hull.rotation().rotate(Vec3.X));
      Vec3 first = hull.worldPoint(strip[0].position().add(new Vec3(0.0, 0.0, pitch / 2.0)));
      Vec3 back = hull.rotation().rotate(new Vec3(0.0, 0.0, -1.0));
      double flat = Math.hypot(back.x(), back.z());
      double slope = back.y();
      double dx = flat < 0.2 ? 1.0 : back.x() / flat;
      double dz = flat < 0.2 ? 0.0 : back.z() / flat;
      if (flat < 0.2) {
         slope = 0.0;
      }

      int outwards = strip[0].position().x() >= 0.0 ? 1 : -1;
      t.x[0] = first.x();
      t.z[0] = first.z();
      t.y[0] = t.free(first.x(), first.y(), first.z(), first.y() + 1.1, solids);
      if (Double.isNaN(t.y[0])) {
         t.y[0] = first.y();
      }

      double plan = first.y();
      double low = t.y[0];

      for (int i = 1; i < t.n; i++) {
         plan += i <= rear ? slope * pitch : 0.0;
         double lift = i <= rear ? 0.0 : 0.6 * Math.sin(Math.PI * Math.min(1.0, (double)(i - rear) / Math.max(1, t.n - 1 - rear)));
         double from = i <= rear ? plan : low;
         boolean placed = false;

         for (int turn = 0; turn <= 9 && !placed; turn++) {
            double a = Math.toRadians(20 * turn * outwards);
            double c = Math.cos(a);
            double s = Math.sin(a);
            double ex = dx * c - dz * s;
            double ez = dx * s + dz * c;
            double cx = t.x[i - 1] + ex * pitch;
            double cz = t.z[i - 1] + ez * pitch;
            double at = t.free(cx, from, cz, low + 1.1, solids);
            if (!Double.isNaN(at)) {
               t.x[i] = cx;
               t.z[i] = cz;
               low = at;
               t.y[i] = at;
               dx = ex;
               dz = ez;
               placed = true;
               if (lift > 0.0 && !Double.isNaN(t.free(cx, at + lift, cz, at + lift + 0.001, solids))) {
                  t.y[i] = at + lift;
               }
            }
         }

         if (!placed) {
            t.x[i] = t.x[i - 1];
            t.z[i] = t.z[i - 1];
            t.y[i] = low += thickness;
         }
      }

      for (int i = 0; i < t.n; i++) {
         t.px[i] = t.lx[i] = t.x[i];
         t.py[i] = t.ly[i] = t.y[i];
         t.pz[i] = t.lz[i] = t.z[i];
      }

      t.cells.clear();
      return t;
   }

   private double free(double cx, double from, double cz, double to, FallenTrack.Solids solids) {
      double at = from;

      for (int k = 0; k < 12; k++) {
         double raise = 0.0;

         for (double[] b : this.near(cx, at, cz, solids)) {
            for (int o = 0; o < b.length; o += 6) {
               if (this.overlaps(b, o, cx, at, cz)) {
                  raise = Math.max(raise, b[o + 4] + this.thickness - at);
               }
            }
         }

         if (raise <= 0.0) {
            return at;
         }

         at += raise + 1.0E-6;
         if (at > to) {
            return Double.NaN;
         }
      }

      return Double.NaN;
   }

   private boolean overlaps(double[] b, int o, double cx, double cy, double cz) {
      return b[o] < cx + 0.09
         && b[o + 3] > cx - 0.09
         && b[o + 2] < cz + 0.09
         && b[o + 5] > cz - 0.09
         && b[o + 1] < cy + 0.02
         && b[o + 4] > cy - this.thickness + 1.0E-9;
   }

   private List<double[]> near(double cx, double cy, double cz, FallenTrack.Solids solids) {
      this.found.clear();
      int x0 = floor(cx - 0.09);
      int x1 = floor(cx + 0.09);
      int z0 = floor(cz - 0.09);
      int z1 = floor(cz + 0.09);
      int y0 = floor(cy - this.thickness) - 1;
      int y1 = floor(cy + 0.02);

      for (int by = y0; by <= y1; by++) {
         for (int bx = x0; bx <= x1; bx++) {
            for (int bz = z0; bz <= z1; bz++) {
               long key = (long)(bx & 67108863) << 38 | (long)(bz & 67108863) << 12 | by & 4095;
               double[] b = this.cells.get(key);
               if (b == null) {
                  b = solids.boxes(bx, by, bz);
                  this.cells.put(key, b);
               }

               if (b.length > 0) {
                  this.found.add(b);
               }
            }
         }
      }

      return this.found;
   }

   private static int floor(double v) {
      return (int)Math.floor(v);
   }

   public void tick(FallenTrack.Solids solids) {
      if (this.resting) {
         if (++this.look < 20) {
            return;
         }

         this.look = 0;
         this.cells.clear();
         boolean wake = false;

         for (int i = 0; i < this.n && !wake; i++) {
            wake = this.held.get(i) && !this.stands(i, solids) || this.inside(i, solids);
         }

         this.cells.clear();
         if (!wake) {
            return;
         }

         this.resting = false;
         this.still = this.age = 0;

         for (int i = 0; i < this.n; i++) {
            this.px[i] = this.x[i];
            this.py[i] = this.y[i];
            this.pz[i] = this.z[i];
         }
      }

      this.cells.clear();
      System.arraycopy(this.x, 0, this.lx, 0, this.n);
      System.arraycopy(this.y, 0, this.ly, 0, this.n);
      System.arraycopy(this.z, 0, this.lz, 0, this.n);

      for (int s = 0; s < 4; s++) {
         this.step(solids);
      }

      if (this.age > 110) {
         double f = Math.max(0.0, 1.0 - (this.age - 110) / 60.0);

         for (int i = 0; i < this.n; i++) {
            double dx = this.x[i] - this.px[i];
            double dy = this.y[i] - this.py[i];
            double dz = this.z[i] - this.pz[i];
            this.x[i] = this.lx[i] + (this.x[i] - this.lx[i]) * f;
            this.y[i] = this.ly[i] + (this.y[i] - this.ly[i]) * f;
            this.z[i] = this.lz[i] + (this.z[i] - this.lz[i]) * f;
            this.px[i] = this.x[i] - dx * f;
            this.py[i] = this.y[i] - dy * f;
            this.pz[i] = this.z[i] - dz * f;
         }
      }

      this.moved = 0.0;

      for (int i = 0; i < this.n; i++) {
         this.moved = Math.max(this.moved, Math.abs(this.x[i] - this.lx[i]) + Math.abs(this.y[i] - this.ly[i]) + Math.abs(this.z[i] - this.lz[i]));
      }

      this.still = this.moved < 0.002 ? this.still + 1 : 0;
      if (this.still >= 8 || ++this.age >= 240) {
         this.resting = true;
         this.look = 0;
         this.held.clear();

         for (int i = 0; i < this.n; i++) {
            if (this.stands(i, solids)) {
               this.held.set(i);
            }
         }

         System.arraycopy(this.x, 0, this.lx, 0, this.n);
         System.arraycopy(this.y, 0, this.ly, 0, this.n);
         System.arraycopy(this.z, 0, this.lz, 0, this.n);
      }

      this.cells.clear();
   }

   public void settle(FallenTrack.Solids solids) {
      for (int i = 0; i <= 240 && !this.resting; i++) {
         this.tick(solids);
      }
   }

   public boolean resting() {
      return this.resting;
   }

   public boolean calm() {
      return this.resting || this.age > 10 && this.moved < 0.03;
   }

   private boolean stands(int i, FallenTrack.Solids solids) {
      for (double[] b : this.near(this.x[i], this.y[i] - 0.03, this.z[i], solids)) {
         for (int o = 0; o < b.length; o += 6) {
            if (this.overlaps(b, o, this.x[i], this.y[i] - 0.03, this.z[i])) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean inside(int i, FallenTrack.Solids solids) {
      for (double[] b : this.near(this.x[i], this.y[i] + 0.02, this.z[i], solids)) {
         for (int o = 0; o < b.length; o += 6) {
            if (this.overlaps(b, o, this.x[i], this.y[i] + 0.02, this.z[i])) {
               return true;
            }
         }
      }

      return false;
   }

   private void step(FallenTrack.Solids solids) {
      for (int i = 0; i < this.n; i++) {
         double vx = clamp((this.x[i] - this.px[i]) * 0.985);
         double vy = clamp((this.y[i] - this.py[i]) * 0.985 - 0.0015328125000000003);
         double vz = clamp((this.z[i] - this.pz[i]) * 0.985);
         this.px[i] = this.x[i];
         this.py[i] = this.y[i];
         this.pz[i] = this.z[i];
         this.x[i] = this.x[i] + vx;
         this.y[i] = this.y[i] + vy;
         this.z[i] = this.z[i] + vz;
      }

      for (int pass = 0; pass < 10; pass++) {
         boolean forth = (pass & 1) == 0;

         for (int k = 0; k < this.n - 1; k++) {
            this.keep(forth ? k : this.n - 2 - k, 1, this.pitch, false);
         }

         for (int k = 0; k < this.n - 2; k++) {
            this.keep(forth ? k : this.n - 3 - k, 2, this.pitch * 2.0 * 0.95, true);
         }
      }

      for (int i = 0; i < this.n; i++) {
         this.collide(i, solids);
      }
   }

   private static double clamp(double v) {
      return Math.max(-0.2, Math.min(0.2, v));
   }

   private void keep(int i, int apart, double length, boolean least) {
      int j = i + apart;
      double ex = this.x[j] - this.x[i];
      double ey = this.y[j] - this.y[i];
      double ez = this.z[j] - this.z[i];
      double d = Math.sqrt(ex * ex + ey * ey + ez * ez);
      if (!least || !(d >= length)) {
         if (d < 1.0E-9) {
            ey = 1.0;
            d = 1.0E-9;
         }

         double k = (d - length) / d * 0.5;
         this.x[i] = this.x[i] + ex * k;
         this.y[i] = this.y[i] + ey * k;
         this.z[i] = this.z[i] + ez * k;
         this.x[j] = this.x[j] - ex * k;
         this.y[j] = this.y[j] - ey * k;
         this.z[j] = this.z[j] - ez * k;
      }
   }

   private void collide(int i, FallenTrack.Solids solids) {
      for (int k = 0; k < 4; k++) {
         boolean hit = false;

         for (double[] b : this.near(this.x[i], this.y[i], this.z[i], solids)) {
            for (int o = 0; o < b.length; o += 6) {
               if (this.overlaps(b, o, this.x[i], this.y[i], this.z[i])) {
                  hit = true;
                  double up = b[o + 4] + this.thickness - this.y[i];
                  if (!(up <= 0.35) && !(this.py[i] - this.thickness >= b[o + 4] - 0.02)) {
                     double west = this.x[i] + 0.09 - b[o];
                     double east = b[o + 3] - this.x[i] + 0.09;
                     double north = this.z[i] + 0.09 - b[o + 2];
                     double south = b[o + 5] - this.z[i] + 0.09;
                     double down = this.y[i] + 0.02 - b[o + 1];
                     double m = Math.min(Math.min(Math.min(west, east), Math.min(north, south)), Math.min(up, down));
                     if (m == up) {
                        this.y[i] = this.y[i] + up;
                        this.py[i] = this.y[i];
                     } else if (m == down) {
                        this.y[i] = this.y[i] - down;
                        this.py[i] = this.y[i];
                     } else if (m != west && m != east) {
                        this.z[i] = this.z[i] + (m == north ? -north : south);
                        this.pz[i] = this.z[i];
                     } else {
                        this.x[i] = this.x[i] + (m == west ? -west : east);
                        this.px[i] = this.x[i];
                     }
                  } else {
                     this.y[i] = this.y[i] + up;
                     this.py[i] = this.y[i];
                     this.px[i] = this.x[i] - (this.x[i] - this.px[i]) * 0.7;
                     this.pz[i] = this.z[i] - (this.z[i] - this.pz[i]) * 0.7;
                  }
               }
            }
         }

         if (!hit) {
            return;
         }
      }
   }

   public int links() {
      return this.n - 1;
   }

   public Vec3 joint(int i) {
      return new Vec3(this.x[i], this.y[i], this.z[i]);
   }

   public QmpTread.Pose[] poses(double partial) {
      double p = this.resting ? 1.0 : Math.max(0.0, Math.min(1.0, partial));
      QmpTread.Pose[] out = new QmpTread.Pose[this.n - 1];
      Vec3 side = this.right;
      double ax = this.lx[0] + (this.x[0] - this.lx[0]) * p;
      double ay = this.ly[0] + (this.y[0] - this.ly[0]) * p;
      double az = this.lz[0] + (this.z[0] - this.lz[0]) * p;

      for (int i = 0; i < this.n - 1; i++) {
         int j = i + 1;
         double bx = this.lx[j] + (this.x[j] - this.lx[j]) * p;
         double by = this.ly[j] + (this.y[j] - this.ly[j]) * p;
         double bz = this.lz[j] + (this.z[j] - this.lz[j]) * p;
         Vec3 ahead = new Vec3(ax - bx, ay - by, az - bz);
         double l = ahead.length();
         Vec3 fore = l < 1.0E-6 ? side.cross(Vec3.Y) : ahead.multiply(1.0 / l);
         Vec3 level = Vec3.Y.cross(fore);
         if (level.dot(side) < 0.0) {
            level = level.multiply(-1.0);
         }

         Vec3 across = side.multiply(0.25).add(level);
         across = across.subtract(fore.multiply(across.dot(fore)));
         double w = across.length();
         if (w > 1.0E-6) {
            side = across.multiply(1.0 / w);
         }

         out[i] = new QmpTread.Pose(new Vec3((ax + bx) / 2.0, (ay + by) / 2.0, (az + bz) / 2.0), axes(side, fore.cross(side), fore));
         ax = bx;
         ay = by;
         az = bz;
      }

      return out;
   }

   static Quat axes(Vec3 a, Vec3 b, Vec3 c) {
      double t = a.x() + b.y() + c.z();
      if (t > 0.0) {
         double s = Math.sqrt(t + 1.0) * 2.0;
         return new Quat((b.z() - c.y()) / s, (c.x() - a.z()) / s, (a.y() - b.x()) / s, s / 4.0);
      } else if (a.x() > b.y() && a.x() > c.z()) {
         double s = Math.sqrt(1.0 + a.x() - b.y() - c.z()) * 2.0;
         return new Quat(s / 4.0, (b.x() + a.y()) / s, (c.x() + a.z()) / s, (b.z() - c.y()) / s);
      } else if (b.y() > c.z()) {
         double s = Math.sqrt(1.0 + b.y() - a.x() - c.z()) * 2.0;
         return new Quat((b.x() + a.y()) / s, s / 4.0, (c.y() + b.z()) / s, (c.x() - a.z()) / s);
      } else {
         double s = Math.sqrt(1.0 + c.z() - a.x() - b.y()) * 2.0;
         return new Quat((c.x() + a.z()) / s, (c.y() + b.z()) / s, s / 4.0, (a.y() - b.x()) / s);
      }
   }

   public double[] bounds() {
      double[] b = new double[]{Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};

      for (int i = 0; i < this.n; i++) {
         b[0] = Math.min(b[0], this.x[i]);
         b[1] = Math.min(b[1], this.y[i]);
         b[2] = Math.min(b[2], this.z[i]);
         b[3] = Math.max(b[3], this.x[i]);
         b[4] = Math.max(b[4], this.y[i]);
         b[5] = Math.max(b[5], this.z[i]);
      }

      return b;
   }

   public void boxes(double x0, double y0, double z0, double x1, double y1, double z1, double half, List<double[]> into) {
      for (int i = 0; i < this.n; i++) {
         if (this.x[i] + half > x0
            && this.x[i] - half < x1
            && this.z[i] + half > z0
            && this.z[i] - half < z1
            && this.y[i] + 0.02 > y0
            && this.y[i] - this.thickness < y1) {
            into.add(new double[]{this.x[i] - half, this.y[i] - this.thickness, this.z[i] - half, this.x[i] + half, this.y[i] + 0.02, this.z[i] + half});
         }
      }
   }

   @FunctionalInterface
   public interface Solids {
      double[] boxes(int var1, int var2, int var3);
   }
}
