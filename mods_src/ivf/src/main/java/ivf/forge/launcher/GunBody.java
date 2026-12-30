package ivf.forge.launcher;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class GunBody {
   public static final double MASS = 950.0;
   public static final double GRAVITY = 9.81;
   public static final double FRICTION = 0.6;
   public static final Vec3 COM = new Vec3(0.0, 0.5, -0.05);
   public static final Vec3 HALF = new Vec3(1.0, 0.7, 1.35);
   public static final Vec3 MIDDLE = new Vec3(0.0, 0.75, 0.05);
   static final Vec3[] POINTS = new Vec3[]{
      new Vec3(0.0, 0.0, 1.27),
      new Vec3(-0.85, 0.0, -0.72),
      new Vec3(0.85, 0.0, -0.72),
      new Vec3(0.0, 0.12, 0.3),
      new Vec3(0.0, 0.12, -0.5),
      new Vec3(-1.4, 0.05, -0.2),
      new Vec3(1.4, 0.05, -0.2),
      new Vec3(-1.7, 0.3, 0.1),
      new Vec3(1.7, 0.3, 0.1),
      new Vec3(0.0, 0.56, -2.3),
      new Vec3(0.0, 0.15, 1.8),
      new Vec3(-0.9, 1.45, 0.85),
      new Vec3(0.9, 1.45, 0.85),
      new Vec3(-0.9, 1.45, -0.85),
      new Vec3(0.9, 1.45, -0.85)
   };
   static final int JACKS = 3;
   private static final Vec3 INERTIA = new Vec3(900.0, 1050.0, 620.0);
   private static final int STEPS = 4;
   private static final int PASSES = 10;
   private static final double DT = 0.0125;
   private static final double SLOP = 0.008;
   private static final double BIAS = 0.18;
   private static final double FASTEST_OUT = 2.5;
   private static final double FASTEST = 40.0;
   private static final double FASTEST_TURN = 14.0;
   private static final double STILL = 0.05;
   private static final double STILL_TURN = 0.05;
   private static final int REST_TICKS = 8;
   private Vec3 at = Vec3.ZERO;
   private Vec3 velocity = Vec3.ZERO;
   private Vec3 spin = Vec3.ZERO;
   private Quat turn = Quat.IDENTITY;
   private boolean asleep;
   private int still;
   private double fell;
   private double rammed;
   private boolean stands;

   public Vec3 position() {
      return this.at.subtract(this.turn.rotate(COM));
   }

   public Quat turn() {
      return this.turn;
   }

   public Vec3 velocity() {
      return this.velocity;
   }

   public Vec3 spin() {
      return this.spin;
   }

   public boolean asleep() {
      return this.asleep;
   }

   public boolean stands() {
      return this.stands;
   }

   public double fell() {
      return this.fell;
   }

   public double rammed() {
      return this.rammed;
   }

   public double lean() {
      return lean(this.turn);
   }

   public static double lean(Quat turn) {
      return Math.acos(Math.max(-1.0, Math.min(1.0, turn.rotate(Vec3.Y).y())));
   }

   public void place(Vec3 position, Quat turn) {
      this.turn = turn;
      this.at = position.add(turn.rotate(COM));
      this.velocity = this.spin = Vec3.ZERO;
      this.wake();
   }

   public void wake() {
      this.asleep = false;
      this.still = 0;
   }

   public void sleep() {
      this.asleep = true;
      this.velocity = this.spin = Vec3.ZERO;
   }

   public void move(Vec3 velocity, Vec3 spin) {
      this.velocity = velocity;
      this.spin = spin;
      this.wake();
   }

   public void push(Vec3 impulse, Vec3 point) {
      this.velocity = this.velocity.add(impulse.multiply(0.0010526315789473684));
      this.spin = this.spin.add(this.inverse(point.subtract(this.at).cross(impulse)));
      this.limit();
      this.wake();
   }

   public void blast(Vec3 from, double speed) {
      Vec3 d = this.at.subtract(from);
      double flat = Math.hypot(d.x(), d.z());
      Vec3 away = flat < 0.05 ? this.turn.rotate(Vec3.X) : new Vec3(d.x() / flat, 0.0, d.z() / flat);
      Vec3 way = new Vec3(away.x(), 0.6, away.z()).normalized();
      this.push(way.multiply(speed * 950.0), this.at.subtract(away.multiply(0.7)).add(new Vec3(0.0, 0.2, 0.0)));
   }

   public boolean touched(List<GunBody.Obstacle> obstacles) {
      if (obstacles.isEmpty()) {
         return false;
      } else {
         List<GunBody.Contact> contacts = new ArrayList<>(4);
         double fell = this.fell;
         double rammed = this.rammed;

         for (GunBody.Obstacle o : obstacles) {
            this.touch(contacts, o);
         }

         this.fell = fell;
         this.rammed = rammed;

         for (GunBody.Contact c : contacts) {
            if (c.depth > 0.03) {
               return true;
            }
         }

         return false;
      }
   }

   public int supports(GunBody.Ground ground) {
      int bits = 0;

      for (int i = 0; i < POINTS.length; i++) {
         Vec3 p = this.at.add(this.turn.rotate(POINTS[i].subtract(COM)));
         if (ground.out(p.x(), p.y() - 0.05, p.z()) != null) {
            bits |= 1 << i;
         }
      }

      return bits;
   }

   public void right() {
      Vec3 up = this.turn.rotate(Vec3.Y);
      Vec3 axis = up.cross(Vec3.Y);
      double angle = this.lean();
      double seconds = 0.5 + angle * 0.12;
      axis = axis.length() < 0.001 ? this.turn.rotate(Vec3.Z) : axis.normalized();
      this.move(new Vec3(0.0, 9.81 * seconds * 0.5 + 0.6, 0.0), axis.multiply(angle / seconds));
   }

   public void tick(GunBody.Ground ground, List<GunBody.Obstacle> obstacles) {
      this.fell = this.rammed = 0.0;
      if (!this.asleep) {
         this.stands = false;

         for (int i = 0; i < 4; i++) {
            this.step(ground, obstacles);
         }

         this.still = this.stands && this.velocity.length() < 0.05 && this.spin.length() < 0.05 ? this.still + 1 : 0;
         if (this.still >= 8) {
            this.sleep();
         }
      }
   }

   private void step(GunBody.Ground ground, List<GunBody.Obstacle> obstacles) {
      this.velocity = this.velocity.add(new Vec3(0.0, -0.12262500000000001, 0.0));
      List<GunBody.Contact> contacts = new ArrayList<>();

      for (Vec3 p : POINTS) {
         Vec3 r = this.turn.rotate(p.subtract(COM));
         Vec3 w = this.at.add(r);
         double[] out = ground.out(w.x(), w.y(), w.z());
         if (out != null) {
            this.add(contacts, r, new Vec3(out[0], out[1], out[2]), out[3], Vec3.ZERO, false);
            this.stands = true;
         }
      }

      for (GunBody.Obstacle o : obstacles) {
         this.touch(contacts, o);
      }

      for (int pass = 0; pass < 10; pass++) {
         for (GunBody.Contact c : contacts) {
            this.solve(c);
         }
      }

      this.limit();
      this.at = this.at.add(this.velocity.multiply(0.0125));
      double w = this.spin.length();
      if (w > 1.0E-9) {
         this.turn = Quat.axisAngle(this.spin, w * 0.0125).multiply(this.turn);
      }

      this.velocity = this.velocity.multiply(0.9995);
      this.spin = this.spin.multiply(0.996);
   }

   private void add(List<GunBody.Contact> contacts, Vec3 r, Vec3 n, double depth, Vec3 other, boolean vehicle) {
      GunBody.Contact c = new GunBody.Contact();
      c.r = r;
      c.n = n;
      c.depth = depth;
      c.other = other;
      contacts.add(c);
      double closing = -this.velocity.add(this.spin.cross(r)).subtract(other).dot(n);
      if (vehicle) {
         this.rammed = Math.max(this.rammed, closing);
      } else {
         this.fell = Math.max(this.fell, closing);
      }
   }

   private void touch(List<GunBody.Contact> contacts, GunBody.Obstacle o) {
      Vec3 middle = this.at.add(this.turn.rotate(MIDDLE.subtract(COM)));
      if (!(middle.subtract(o.middle()).length() > o.half().length() + 3.0)) {
         Quat in = o.turn().conjugate();
         Quat mine = this.turn.conjugate();

         for (Vec3 p : POINTS) {
            Vec3 r = this.turn.rotate(p.subtract(COM));
            Vec3 w = this.at.add(r);
            double[] out = side(in.rotate(w.subtract(o.middle())), o.half());
            if (out != null) {
               this.add(contacts, r, level(o.turn().rotate(new Vec3(out[0], 0.0, out[1]))), out[2], o.speed(w), true);
            }
         }

         for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
               if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                  Vec3 w = o.middle()
                     .add(
                        o.turn()
                           .rotate(
                              new Vec3(
                                 o.half().x() * x / 2.0,
                                 Math.max(-o.half().y(), Math.min(o.half().y(), middle.y() - 0.3 - o.middle().y())),
                                 o.half().z() * z / 2.0
                              )
                           )
                     );
                  double[] out = side(mine.rotate(w.subtract(middle)), HALF);
                  if (out != null) {
                     this.add(contacts, w.subtract(this.at), level(this.turn.rotate(new Vec3(-out[0], 0.0, -out[1]))), out[2], o.speed(w), true);
                  }
               }
            }
         }
      }
   }

   private static Vec3 level(Vec3 v) {
      double d = Math.hypot(v.x(), v.z());
      return d < 1.0E-6 ? Vec3.Y : new Vec3(v.x() / d, 0.0, v.z() / d);
   }

   private static double[] side(Vec3 p, Vec3 half) {
      double x = half.x() - Math.abs(p.x());
      double y = half.y() - Math.abs(p.y());
      double z = half.z() - Math.abs(p.z());
      if (!(x <= 0.0) && !(y <= 0.0) && !(z <= 0.0)) {
         return x < z ? new double[]{Math.signum(p.x()), 0.0, x} : new double[]{0.0, Math.signum(p.z()), z};
      } else {
         return null;
      }
   }

   private void solve(GunBody.Contact c) {
      Vec3 v = this.velocity.add(this.spin.cross(c.r)).subtract(c.other);
      double out = c.depth > 0.008 ? Math.min(2.5, (c.depth - 0.008) * 0.18 / 0.0125) : 0.0;
      double was = c.normal;
      c.normal = Math.max(0.0, was + (out - v.dot(c.n)) / this.share(c.r, c.n));
      this.apply(c.n.multiply(c.normal - was), c.r);
      v = this.velocity.add(this.spin.cross(c.r)).subtract(c.other);
      Vec3 t = v.subtract(c.n.multiply(v.dot(c.n)));
      double speed = t.length();
      if (!(speed < 1.0E-7)) {
         Vec3 before = c.slide;
         Vec3 now = before.subtract(t.multiply(1.0 / this.share(c.r, t.multiply(1.0 / speed))));
         double most = c.normal * 0.6;
         double is = now.length();
         if (is > most) {
            now = is < 1.0E-12 ? Vec3.ZERO : now.multiply(most / is);
         }

         c.slide = now;
         this.apply(now.subtract(before), c.r);
      }
   }

   private double share(Vec3 r, Vec3 n) {
      return 0.0010526315789473684 + this.inverse(r.cross(n)).cross(r).dot(n);
   }

   private void apply(Vec3 impulse, Vec3 r) {
      this.velocity = this.velocity.add(impulse.multiply(0.0010526315789473684));
      this.spin = this.spin.add(this.inverse(r.cross(impulse)));
   }

   private Vec3 inverse(Vec3 torque) {
      Vec3 t = this.turn.conjugate().rotate(torque);
      return this.turn.rotate(new Vec3(t.x() / INERTIA.x(), t.y() / INERTIA.y(), t.z() / INERTIA.z()));
   }

   private void limit() {
      double v = this.velocity.length();
      double w = this.spin.length();
      if (v > 40.0) {
         this.velocity = this.velocity.multiply(40.0 / v);
      }

      if (w > 14.0) {
         this.spin = this.spin.multiply(14.0 / w);
      }
   }

   public static float yaw(Quat turn) {
      double d = Math.hypot(turn.y(), turn.w());
      return d < 1.0E-6 ? 0.0F : (float)(-Math.toDegrees(2.0 * Math.atan2(turn.y(), turn.w())));
   }

   public static Quat heading(double yaw) {
      return Quat.axisAngle(Vec3.Y, Math.toRadians(-yaw));
   }

   public static Quat tilt(Quat turn) {
      return turn.multiply(heading(yaw(turn)).conjugate());
   }

   private static final class Contact {
      Vec3 r;
      Vec3 n;
      Vec3 other;
      double depth;
      double normal;
      Vec3 slide = Vec3.ZERO;
   }

   public interface Ground {
      double[] out(double var1, double var3, double var5);
   }

   public record Obstacle(Vec3 middle, Quat turn, Vec3 half, Vec3 velocity, Vec3 spin) {
      Vec3 speed(Vec3 at) {
         return this.velocity.add(this.spin.cross(at.subtract(this.middle)));
      }
   }
}
