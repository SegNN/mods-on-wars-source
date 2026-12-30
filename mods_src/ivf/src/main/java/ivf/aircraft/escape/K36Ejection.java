package ivf.aircraft.escape;

import ivf.aircraft.aero.Atmosphere;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.function.DoubleUnaryOperator;

public final class K36Ejection implements SeatFlight {
   public static final double G = 9.80665;
   public static final double CANOPY_JETTISON = 0.15;
   public static final double CATAPULT = 0.35;
   public static final double RAIL_STROKE = 1.0;
   public static final double RAIL_EXIT_SPEED = 14.0;
   public static final double RAIL_TILT = Math.toRadians(16.0);
   public static final double RAIL_ACCELERATION = 98.0;
   public static final double RAIL_TIME = 0.14285714285714285;
   public static final double ROCKET_THRUST = 14000.0;
   public static final double ROCKET_BURN = 0.25;
   public static final double SEAT_MASS = 100.0;
   public static final double MAN_MASS = 110.0;
   public static final double CANOPY_MASS = 12.0;
   public static final double SEAT_DRAG = 0.9;
   public static final double MAN_DRAG = 0.6;
   public static final double PACK_DRAG = 0.15;
   public static final double DESCENT = 6.0;
   public static final double CANOPY_DRAG = 48.17206349206349;
   public static final double NOMINAL_DIAMETER = Math.sqrt(78.87892579653659);
   public static final double CARRIED_AIR = 1.2828170002158323 * Math.pow(NOMINAL_DIAMETER / 3.0, 3.0);
   public static final double REACH = 9.75;
   public static final double LINE_STIFFNESS = 5000.0;
   public static final double LINE_DAMPING = 300.0;
   public static final double SEPARATION_TIME = 1.5;
   public static final double SEPARATION_SPEED = 100.0;
   public static final double SEPARATION_LATEST = 6.0;
   public static final double LOW_SPEED = 70.0;
   public static final double SEPARATION_EARLY = 0.85;
   public static final double GUN_SPEED = 30.0;
   public static final double GUN_ANGLE = Math.toRadians(30.0);
   public static final double FILL_DIAMETERS = 8.0;
   public static final double FILL_MIN = 0.8;
   public static final double FILL_MAX = 2.5;
   public static final double STABILISE_TIME = 0.3;
   public static final double STABILISE_Q = 1500.0;
   public static final double BOOM_ANGLE = Math.toRadians(20.0);
   public static final double HANG_TIME = 0.3;
   public static final double COLLAPSE = 2.0;
   public static final double LYING = 0.35;
   public static final double GONE = 6.0;
   public static final double SLIP_LIFT = Math.tan(Math.toRadians(14.0));
   public static final double SPILL = 0.12;
   public static final double TRIM_TIME = 0.8;
   public static final double TURN_RATE = Math.toRadians(18.0);
   public static final double AIR_SCALE = 4.0;
   public static final double FILL_SCALE = 1.0;
   public static final double STEP = 0.005;
   private K36Ejection.Phase phase = K36Ejection.Phase.ARMED;
   private double time;
   private double rocket;
   private double inflation;
   private double landed = Double.NaN;
   private double peak;
   private double load;
   private double tension;
   private double turn;
   private double twist;
   private Vec3 position;
   private Vec3 velocity = Vec3.ZERO;
   private Vec3 axis = Vec3.Y;
   private Vec3 canopy;
   private Vec3 canopyVelocity = Vec3.ZERO;
   private Vec3 pulled = Vec3.ZERO;
   private Vec3 trim = Vec3.ZERO;
   private Quat attitude;
   private boolean early;

   public K36Ejection(Vec3 position, Quat attitude) {
      this.position = position;
      this.attitude = attitude;
   }

   public K36Ejection(K36Ejection.Phase phase, double time, Vec3 position, Vec3 velocity, Quat attitude, Vec3 axis, double stretch, double inflation) {
      this.phase = phase;
      this.time = time;
      this.position = position;
      this.velocity = velocity;
      this.attitude = attitude;
      this.axis = axis.normalized();
      this.inflation = inflation;
      if (phase.ordinal() >= K36Ejection.Phase.MAN.ordinal()) {
         this.canopy = position.add(this.axis.multiply(9.75 * Math.max(0.05, Math.min(1.0, stretch))));
         this.canopyVelocity = velocity;
      }

      if (phase == K36Ejection.Phase.LANDED) {
         this.landed = time;
      }
   }

   @Override
   public K36Ejection.Phase phase() {
      return this.phase;
   }

   @Override
   public double time() {
      return this.time;
   }

   @Override
   public Vec3 position() {
      return this.position;
   }

   @Override
   public Vec3 velocity() {
      return this.velocity;
   }

   @Override
   public Quat attitude() {
      return this.attitude;
   }

   @Override
   public Vec3 axis() {
      return this.axis;
   }

   @Override
   public double stretch() {
      return this.phase == K36Ejection.Phase.MAN
         ? Math.min(1.0, this.canopy.subtract(this.position).length() / 9.75)
         : (this.phase.ordinal() > K36Ejection.Phase.MAN.ordinal() ? 1.0 : 0.0);
   }

   @Override
   public double inflation() {
      return this.inflation;
   }

   @Override
   public double reach() {
      return this.canopy == null ? 0.0 : this.canopy.subtract(this.position).length() / 9.75;
   }

   public double tension() {
      return this.tension;
   }

   @Override
   public double peakLoad() {
      return this.peak;
   }

   @Override
   public double load() {
      return this.load;
   }

   public double airScale() {
      return this.phase.ordinal() <= K36Ejection.Phase.MAN.ordinal()
         ? 4.0
         : (this.phase == K36Ejection.Phase.LANDED ? 1.0 : 1.0 + 3.0 * Math.pow(1.0 - this.inflation, 1.0));
   }

   public double mass() {
      return this.phase.ordinal() <= K36Ejection.Phase.SEAT.ordinal() ? 210.0 : 98.0;
   }

   public double dragArea() {
      return this.phase.ordinal() <= K36Ejection.Phase.SEAT.ordinal() ? 0.9 : (this.phase == K36Ejection.Phase.LANDED ? 0.0 : 0.6);
   }

   public static double steadyDescent(double density) {
      return Math.sqrt(2157.4629999999997 / (density * 48.92206349206349));
   }

   public static double railTravel(double since) {
      double t = Math.max(0.0, Math.min(0.14285714285714285, since));
      return 49.0 * t * t;
   }

   public static double railSpeed(double since) {
      return 98.0 * Math.max(0.0, Math.min(0.14285714285714285, since));
   }

   public static Vec3 railAxis() {
      return new Vec3(0.0, Math.cos(RAIL_TILT), -Math.sin(RAIL_TILT));
   }

   public boolean attached(double dt, Vec3 position, Vec3 velocity, Quat attitude) {
      if (this.phase.ordinal() > K36Ejection.Phase.RAILS.ordinal()) {
         throw new IllegalStateException("K-36 already free");
      } else {
         double before = this.time;
         this.time += dt;
         this.position = position;
         this.velocity = velocity;
         this.attitude = attitude;
         if (this.phase == K36Ejection.Phase.ARMED && this.time >= 0.35) {
            this.phase = K36Ejection.Phase.RAILS;
         }

         return before < 0.15 && this.time >= 0.15;
      }
   }

   public boolean strokeDone() {
      return this.phase == K36Ejection.Phase.RAILS && this.time - 0.35 >= 0.14285714285714285;
   }

   public void leaveRails(Vec3 position, Vec3 velocity, Quat attitude) {
      if (this.phase != K36Ejection.Phase.RAILS) {
         throw new IllegalStateException("K-36 not on its rails");
      } else {
         this.position = position;
         this.velocity = velocity;
         this.attitude = attitude;
         this.phase = K36Ejection.Phase.SEAT;
         this.rocket = 0.25;
         this.early = 4.0 * velocity.subtract(attitude.rotate(railAxis()).multiply(14.0)).length() < 70.0;
      }
   }

   @Override
   public void slide(Vec3 position, Vec3 velocity) {
      if (this.phase.ordinal() >= K36Ejection.Phase.SEAT.ordinal() && this.phase != K36Ejection.Phase.LANDED) {
         if (this.canopy != null) {
            this.canopy = this.canopy.add(position.subtract(this.position));
         }

         this.position = position;
         this.velocity = velocity;
      }
   }

   @Override
   public void land(Vec3 position) {
      if (this.phase != K36Ejection.Phase.LANDED) {
         this.phase = K36Ejection.Phase.LANDED;
         this.landed = this.time;
         this.position = position;
         this.velocity = Vec3.ZERO;
         this.tension = 0.0;
         this.risers(0.0, 0.0, null);
         this.trim = Vec3.ZERO;
         this.twist = 0.0;
      }
   }

   @Override
   public void risers(double fore, double right, Vec3 facing) {
      Vec3 f = facing == null ? this.attitude.rotate(Vec3.Z) : facing;
      f = new Vec3(f.x(), 0.0, f.z());
      fore = Math.max(-1.0, Math.min(1.0, fore));
      right = Math.max(-1.0, Math.min(1.0, right));
      if (!(f.length() < 1.0E-6) && this.phase != K36Ejection.Phase.LANDED) {
         f = f.normalized();
         Vec3 p = f.multiply(fore).add(f.cross(Vec3.Y).multiply(right));
         double n = p.length();
         this.pulled = n > 1.0 ? p.multiply(1.0 / n) : p;
         this.turn = right;
      } else {
         this.pulled = Vec3.ZERO;
         this.turn = 0.0;
      }
   }

   @Override
   public Vec3 trim() {
      return this.trim;
   }

   @Override
   public double turnRate() {
      return -TURN_RATE * this.twist;
   }

   public double sinceLanding() {
      return this.time - this.landed;
   }

   @Override
   public boolean collapsed() {
      return this.phase == K36Ejection.Phase.LANDED && this.time - this.landed >= 6.0;
   }

   @Override
   public void step(double dt, DoubleUnaryOperator density) {
      if (this.phase.ordinal() < K36Ejection.Phase.SEAT.ordinal()) {
         throw new IllegalStateException("K-36 not free yet");
      } else {
         int n = Math.max(1, (int)Math.ceil(dt / 0.005 - 1.0E-9));
         double h = dt / n;
         this.load = 0.0;

         for (int i = 0; i < n; i++) {
            this.substep(h, density);
         }
      }
   }

   private void substep(double h, DoubleUnaryOperator density) {
      this.time += h;
      if (this.phase == K36Ejection.Phase.LANDED) {
         if (this.inflation > 0.0) {
            this.inflation = Math.max(Math.min(this.inflation, 0.35), this.inflation - h / 2.0);
         }

         Vec3 flat = new Vec3(this.axis.x(), 0.0, this.axis.z());
         if (flat.length() < 0.1) {
            flat = new Vec3(this.attitude.rotate(Vec3.Z).x(), 0.0, this.attitude.rotate(Vec3.Z).z());
         }

         if (flat.length() < 0.001) {
            flat = Vec3.X;
         }

         this.axis = turn(this.axis, flat.normalized().add(new Vec3(0.0, -0.3, 0.0)).normalized(), 2.0 * h / 2.0).normalized();
      } else {
         double rho = density.applyAsDouble(this.position.y());
         double m = this.mass();
         Vec3 pull = Vec3.ZERO;
         this.tension = 0.0;
         if (this.canopy != null) {
            Vec3 d = this.canopy.subtract(this.position);
            double length = d.length();
            if (length > 1.0E-6) {
               Vec3 n = d.multiply(1.0 / length);
               double over = length - 9.75;
               if (over > 0.0) {
                  this.tension = Math.max(0.0, 5000.0 * over + 300.0 * this.canopyVelocity.subtract(this.velocity).dot(n));
                  pull = n.multiply(this.tension);
               }

               this.axis = n;
            }
         }

         Vec3 a = new Vec3(0.0, -9.80665, 0.0).add(pull.multiply(1.0 / m));
         if (this.phase == K36Ejection.Phase.SEAT && this.rocket > 0.0) {
            double burn = Math.min(h, this.rocket);
            this.rocket -= burn;
            a = a.add(this.attitude.rotate(Vec3.Y).multiply(14000.0 / m * burn / h));
         }

         Vec3 v = this.velocity.add(a.multiply(h));
         double s = this.airScale();
         double k = 0.5 * rho * this.dragArea() * s * s / m;
         Vec3 after = v.multiply(1.0 / (1.0 + k * v.length() * h));
         double felt = after.subtract(this.velocity).subtract(new Vec3(0.0, -9.80665 * h, 0.0)).length() / h / 9.80665;
         this.peak = Math.max(this.peak, felt);
         this.load = Math.max(this.load, felt);
         this.velocity = after;
         this.position = this.position.add(this.velocity.multiply(h));
         double speed = this.velocity.length();
         if (this.canopy != null) {
            double take = this.phase == K36Ejection.Phase.CANOPY ? Math.min(1.0, h / 0.8) : 0.0;
            this.trim = turn(this.trim, this.phase == K36Ejection.Phase.CANOPY ? this.pulled : this.trim, take);
            this.twist = this.twist + ((this.phase == K36Ejection.Phase.CANOPY ? this.turn : this.twist) - this.twist) * take;
            double rc = density.applyAsDouble(this.canopy.y());
            double carried = 12.0 + CARRIED_AIR * this.inflation * this.inflation * this.inflation;
            double cloth = 48.17206349206349 * this.inflation * this.inflation * (1.0 - 0.12 * this.trim.length());
            double ca = 0.5 * rc * (0.15 + cloth) / carried;
            Vec3 cv = this.canopyVelocity.add(new Vec3(0.0, -117.6798 / carried, 0.0).subtract(pull.multiply(1.0 / carried)).multiply(h));
            double cs = cv.length();
            if (cs > 1.0E-6 && this.trim.length() > 1.0E-9) {
               Vec3 u = cv.multiply(1.0 / cs);
               Vec3 across = this.trim.subtract(u.multiply(this.trim.dot(u)));
               cv = cv.add(across.multiply(0.5 * rc * cloth / carried * cs * cs * SLIP_LIFT * h));
            }

            this.canopyVelocity = cv.multiply(1.0 / (1.0 + ca * cv.length() * h));
            this.canopy = this.canopy.add(this.canopyVelocity.multiply(h));
         }

         switch (this.phase) {
            case SEAT:
               Vec3 downstream = speed > 0.5 ? this.velocity.multiply(-1.0 / speed) : Vec3.Y;
               double q = 0.5 * rho * s * s * speed * speed;
               Vec3 booms = this.attitude.rotate(new Vec3(0.0, Math.sin(BOOM_ANGLE), -Math.cos(BOOM_ANGLE)));
               if (!this.early) {
                  this.attitude = rotateToward(this.attitude, booms, downstream, Math.min(1.0, q / 1500.0) * h / 0.3);
               }

               if (this.time >= (this.early ? 0.85 : 1.5) && (s * speed <= 100.0 || this.time >= 6.0)) {
                  this.phase = K36Ejection.Phase.MAN;
                  Vec3 gun = this.attitude.rotate(new Vec3(0.0, Math.cos(GUN_ANGLE), -Math.sin(GUN_ANGLE)));
                  this.canopy = this.position.add(gun.multiply(0.5));
                  this.canopyVelocity = this.velocity.add(gun.multiply(30.0));
                  this.axis = gun;
               }
               break;
            case MAN:
               if (this.canopy.subtract(this.position).length() >= 9.75) {
                  this.phase = K36Ejection.Phase.CANOPY;
                  this.inflation = 0.0;
               }
               break;
            case CANOPY:
               double through = this.canopyVelocity.length();
               double fill = Math.max(0.8, Math.min(2.5, 8.0 * NOMINAL_DIAMETER / Math.max(through, 0.001)));
               this.inflation = Math.min(1.0, this.inflation + h / fill);
               if (this.tension > 0.0) {
                  this.attitude = rotateToward(this.attitude, this.attitude.rotate(Vec3.Y), this.axis, h / 0.3);
               }

               if (this.twist != 0.0) {
                  this.attitude = Quat.axisAngle(Vec3.Y, this.turnRate() * h).multiply(this.attitude);
               }
         }
      }
   }

   private static Vec3 turn(Vec3 from, Vec3 to, double rate) {
      return from.add(to.subtract(from).multiply(Math.min(1.0, rate)));
   }

   static Quat rotateToward(Quat attitude, Vec3 current, Vec3 target, double rate) {
      Vec3 c = current.normalized();
      Vec3 axis = c.cross(target);
      double s = axis.length();
      double cos = c.dot(target);
      double angle = Math.atan2(s, cos);
      if (angle < 1.0E-6) {
         return attitude;
      } else {
         Vec3 turnAxis = s > 1.0E-9 ? axis.multiply(1.0 / s) : perpendicular(c);
         return Quat.axisAngle(turnAxis, angle * Math.min(1.0, rate)).multiply(attitude);
      }
   }

   private static Vec3 perpendicular(Vec3 v) {
      Vec3 p = Math.abs(v.x()) < 0.9 ? Vec3.X : Vec3.Z;
      return v.cross(p).normalized();
   }

   public static DoubleUnaryOperator air(double seaLevel) {
      return y -> Atmosphere.density(y - seaLevel);
   }

   public static enum Phase {
      ARMED,
      RAILS,
      SEAT,
      MAN,
      CANOPY,
      LANDED;
   }
}
