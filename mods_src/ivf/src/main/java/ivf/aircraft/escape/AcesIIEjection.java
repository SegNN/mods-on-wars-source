package ivf.aircraft.escape;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.function.DoubleUnaryOperator;

public final class AcesIIEjection implements SeatFlight {
   public static final double G = 9.80665;
   public static final double RAIL_TILT = Math.toRadians(30.0);
   public static final double RAIL_STROKE = 0.95;
   public static final double RAIL_EXIT_SPEED = Math.sqrt(167.693715);
   public static final double RAIL_ACCELERATION = RAIL_EXIT_SPEED * RAIL_EXIT_SPEED / 1.9;
   public static final double RAIL_TIME = RAIL_EXIT_SPEED / RAIL_ACCELERATION;
   public static final double ROCKET_IGNITION = 0.18;
   public static final double ROCKET_THRUST = 20000.0;
   public static final double ROCKET_BURN = 0.25;
   public static final double MODE_2_KEAS = 128.611;
   public static final double MODE_3_ALTITUDE = 4572.0;
   public static final double DROGUE = 0.17;
   public static final double MAIN_MODE_1 = 0.2;
   public static final double SEPARATION_MODE_1 = 0.45;
   public static final double MAIN_MODE_2 = 1.17;
   public static final double SEPARATION_MODE_2 = 1.42;
   public static final double SEAT_MASS = 67.5;
   public static final double MAN_MASS = 100.0;
   public static final double CANOPY_MASS = 9.0;
   public static final double SEAT_DRAG = 0.9;
   public static final double DROGUE_DRAG = 0.9;
   public static final double MAN_DRAG = 0.6;
   public static final double PACK_DRAG = 0.12;
   public static final double DESCENT = 7.0;
   public static final double CANOPY_DRAG = 31.955218658892118;
   public static final double NOMINAL_DIAMETER = 8.5344;
   public static final double CARRIED_AIR = 1.2828170002158323 * Math.pow(2.8447999999999998, 3.0);
   public static final double REACH = 9.75;
   public static final double LINE_STIFFNESS = 5000.0;
   public static final double LINE_DAMPING = 300.0;
   public static final double MORTAR_SPEED = 35.0;
   public static final double MORTAR_ANGLE = Math.toRadians(25.0);
   public static final double FILL_DIAMETERS = 4.5;
   public static final double FILL_MIN = 0.9;
   public static final double FILL_MAX = 1.2;
   public static final double STABILISE_TIME = 0.3;
   public static final double STABILISE_Q = 1500.0;
   public static final double HANG_TIME = 0.3;
   public static final double COLLAPSE = 2.0;
   public static final double LYING = 0.35;
   public static final double GONE = 6.0;
   public static final double AIR_SCALE = 4.0;
   public static final double STEP = 0.005;
   private K36Ejection.Phase phase = K36Ejection.Phase.SEAT;
   private final int mode;
   private double time;
   private double inflation;
   private double landed = Double.NaN;
   private double peak;
   private double load;
   private double tension;
   private double main;
   private double separation;
   private double mortared = Double.NaN;
   private double stretchedAt = Double.NaN;
   private Vec3 position;
   private Vec3 real;
   private Vec3 axis = Vec3.Y;
   private Vec3 canopy;
   private Vec3 canopyVelocity = Vec3.ZERO;
   private Vec3 trim = Vec3.ZERO;
   private Quat attitude;
   private double seaLevel;

   public AcesIIEjection(Vec3 position, Vec3 aircraft, Vec3 push, Quat attitude, double seaLevel, DoubleUnaryOperator density) {
      this.position = position;
      this.attitude = attitude;
      this.seaLevel = seaLevel;
      this.time = RAIL_TIME;
      this.real = new Vec3(aircraft.x() * 4.0 + push.x(), aircraft.y() + push.y(), aircraft.z() * 4.0 + push.z());
      double eas = this.real.length() * Math.sqrt(density.applyAsDouble(position.y()) / 1.225);
      this.mode = mode(eas, position.y() - seaLevel);
      this.main = this.mode == 1 ? 0.2 : (this.mode == 2 ? 1.17 : Double.POSITIVE_INFINITY);
      this.separation = this.mode == 1 ? 0.45 : (this.mode == 2 ? 1.42 : Double.POSITIVE_INFINITY);
   }

   public AcesIIEjection(K36Ejection.Phase phase, double time, Vec3 position, Vec3 velocity, Quat attitude, Vec3 axis, double stretch, double inflation) {
      this.phase = phase != K36Ejection.Phase.ARMED && phase != K36Ejection.Phase.RAILS ? phase : K36Ejection.Phase.SEAT;
      this.time = time;
      this.position = position;
      this.attitude = attitude;
      this.axis = axis.normalized();
      this.inflation = inflation;
      this.mode = 1;
      this.main = 0.2;
      this.separation = 0.45;
      double s = this.scale();
      this.real = new Vec3(velocity.x() * s, velocity.y(), velocity.z() * s);
      if (this.phase.ordinal() >= K36Ejection.Phase.MAN.ordinal()) {
         this.canopy = position.add(this.axis.multiply(9.75 * Math.max(0.05, Math.min(1.0, stretch))));
         this.canopyVelocity = velocity;
         this.mortared = 0.0;
         if (stretch >= 1.0) {
            this.stretchedAt = 0.0;
         }
      }

      if (this.phase == K36Ejection.Phase.LANDED) {
         this.landed = time;
      }
   }

   public static int mode(double eas, double altitude) {
      return altitude > 4572.0 ? 3 : (eas >= 128.611 ? 2 : 1);
   }

   public static Vec3 railAxis() {
      return new Vec3(0.0, Math.cos(RAIL_TILT), -Math.sin(RAIL_TILT));
   }

   public static double railTravel(double since) {
      double t = Math.max(0.0, Math.min(RAIL_TIME, since));
      return 0.5 * RAIL_ACCELERATION * t * t;
   }

   public static double railSpeed(double since) {
      return RAIL_ACCELERATION * Math.max(0.0, Math.min(RAIL_TIME, since));
   }

   public int mode() {
      return this.mode;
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
      double s = this.scale();
      return new Vec3(this.real.x() / s, this.real.y(), this.real.z() / s);
   }

   public Vec3 airVelocity() {
      return this.real;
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
      return this.canopy == null ? 0.0 : (Double.isFinite(this.stretchedAt) ? 1.0 : Math.min(1.0, this.canopy.subtract(this.position).length() / 9.75));
   }

   @Override
   public double inflation() {
      return this.inflation;
   }

   @Override
   public double reach() {
      return this.canopy == null ? 0.0 : this.canopy.subtract(this.position).length() / 9.75;
   }

   @Override
   public Vec3 trim() {
      return this.trim;
   }

   @Override
   public double turnRate() {
      return 0.0;
   }

   @Override
   public double load() {
      return this.load;
   }

   @Override
   public double peakLoad() {
      return this.peak;
   }

   public double tension() {
      return this.tension;
   }

   public double mortared() {
      return this.mortared;
   }

   public double stretchedAt() {
      return this.stretchedAt;
   }

   public boolean seated() {
      return this.phase == K36Ejection.Phase.SEAT;
   }

   public boolean drogue() {
      return this.mode >= 2 && this.phase == K36Ejection.Phase.SEAT && this.time >= 0.17 && !Double.isFinite(this.mortared);
   }

   public double scale() {
      return this.phase == K36Ejection.Phase.LANDED ? 1.0 : (this.inflation <= 0.0 ? 4.0 : 1.0 + 3.0 * (1.0 - this.inflation));
   }

   public double mass() {
      return this.phase == K36Ejection.Phase.SEAT ? 167.5 : 91.0;
   }

   public double dragArea() {
      return this.phase == K36Ejection.Phase.SEAT ? 0.9 + (this.drogue() ? 0.9 : 0.0) : (this.phase == K36Ejection.Phase.LANDED ? 0.0 : 0.6);
   }

   public static double steadyDescent(double density) {
      return Math.sqrt(1961.33 / (density * 32.67521865889212));
   }

   @Override
   public void risers(double fore, double right, Vec3 facing) {
   }

   @Override
   public void slide(Vec3 position, Vec3 velocity) {
      if (this.phase != K36Ejection.Phase.LANDED) {
         if (this.canopy != null) {
            this.canopy = this.canopy.add(position.subtract(this.position));
         }

         this.position = position;
         double s = this.scale();
         this.real = new Vec3(velocity.x() * s, velocity.y(), velocity.z() * s);
      }
   }

   @Override
   public void land(Vec3 position) {
      if (this.phase != K36Ejection.Phase.LANDED) {
         this.phase = K36Ejection.Phase.LANDED;
         this.landed = this.time;
         this.position = position;
         this.real = Vec3.ZERO;
         this.tension = 0.0;
      }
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
      int n = Math.max(1, (int)Math.ceil(dt / 0.005 - 1.0E-9));
      double h = dt / n;
      this.load = 0.0;

      for (int i = 0; i < n; i++) {
         this.substep(h, density);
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

         this.axis = lerp(this.axis, flat.normalized().add(new Vec3(0.0, -0.3, 0.0)).normalized(), 2.0 * h / 2.0).normalized();
      } else {
         double rho = density.applyAsDouble(this.position.y());
         if (this.mode == 3
            && !Double.isFinite(this.main)
            && this.position.y() - this.seaLevel <= 4572.0
            && this.real.length() * Math.sqrt(rho / 1.225) < 128.611) {
            this.main = this.time + 0.9999999999999999;
            this.separation = this.main + 0.25;
         }

         if (!Double.isFinite(this.mortared) && this.time >= this.main) {
            this.mortared = this.time;
            Vec3 gun = this.attitude.rotate(new Vec3(0.0, Math.cos(MORTAR_ANGLE), -Math.sin(MORTAR_ANGLE)));
            this.canopy = this.position.add(gun.multiply(0.6));
            this.canopyVelocity = this.velocity().add(gun.multiply(35.0));
            this.axis = gun;
         }

         double m = this.mass();
         double s = this.scale();
         Vec3 pull = Vec3.ZERO;
         this.tension = 0.0;
         if (this.canopy != null) {
            Vec3 d = this.canopy.subtract(this.position);
            double length = d.length();
            if (length > 1.0E-6) {
               Vec3 nrm = d.multiply(1.0 / length);
               double over = length - 9.75;
               if (over > 0.0) {
                  this.tension = Math.max(0.0, 5000.0 * over + 300.0 * this.canopyVelocity.subtract(this.velocity()).dot(nrm));
                  pull = nrm.multiply(this.tension);
               }

               if (!Double.isFinite(this.stretchedAt) && length >= 9.75) {
                  this.stretchedAt = this.time;
               }

               this.axis = nrm;
            }
         }

         Vec3 a = new Vec3(0.0, -9.80665, 0.0).add(pull.multiply(1.0 / m));
         double burnStart = 0.18;
         double burnEnd = 0.43;
         if (this.phase == K36Ejection.Phase.SEAT && this.time > burnStart && this.time - h < burnEnd) {
            double burn = Math.min(this.time, burnEnd) - Math.max(this.time - h, burnStart);
            a = a.add(this.attitude.rotate(Vec3.Y).multiply(20000.0 / m * burn / h));
         }

         Vec3 u = this.real.add(a.multiply(h));
         double k = 0.5 * rho * this.dragArea() / m;
         Vec3 after = u.multiply(1.0 / (1.0 + k * u.length() * h));
         double felt = after.subtract(this.real).subtract(new Vec3(0.0, -9.80665 * h, 0.0)).length() / h / 9.80665;
         this.peak = Math.max(this.peak, felt);
         this.load = Math.max(this.load, felt);
         this.real = after;
         Vec3 v = new Vec3(this.real.x() / s, this.real.y(), this.real.z() / s);
         this.position = this.position.add(v.multiply(h));
         double speed = this.real.length();
         if (this.canopy != null) {
            double rc = density.applyAsDouble(this.canopy.y());
            double carried = 9.0 + CARRIED_AIR * this.inflation * this.inflation * this.inflation;
            double cloth = 31.955218658892118 * this.inflation * this.inflation;
            double ca = 0.5 * rc * (0.12 + cloth) / carried;
            Vec3 cv = this.canopyVelocity.add(new Vec3(0.0, -88.25985 / carried, 0.0).subtract(pull.multiply(1.0 / carried)).multiply(h));
            this.canopyVelocity = cv.multiply(1.0 / (1.0 + ca * cv.length() * h));
            this.canopy = this.canopy.add(this.canopyVelocity.multiply(h));
            if (Double.isFinite(this.stretchedAt)) {
               double through = Math.max(this.canopyVelocity.length(), this.velocity().length());
               double fill = Math.max(0.9, Math.min(1.2, 38.4048 / Math.max(through, 0.001)));
               this.inflation = Math.min(1.0, this.inflation + h / fill);
            }
         }

         switch (this.phase) {
            case SEAT:
               if (this.drogue() && speed > 0.5) {
                  Vec3 downstream = this.velocity().multiply(-1.0 / this.velocity().length());
                  double q = 0.5 * rho * speed * speed;
                  Vec3 back = this.attitude.rotate(new Vec3(0.0, 0.34, -0.94));
                  this.attitude = K36Ejection.rotateToward(this.attitude, back, downstream, Math.min(1.0, q / 1500.0) * h / 0.3);
               }

               if (this.time >= this.separation && this.canopy != null) {
                  this.phase = Double.isFinite(this.stretchedAt) ? K36Ejection.Phase.CANOPY : K36Ejection.Phase.MAN;
               }
               break;
            case MAN:
               if (Double.isFinite(this.stretchedAt)) {
                  this.phase = K36Ejection.Phase.CANOPY;
               }
               break;
            case CANOPY:
               if (this.tension > 0.0) {
                  this.attitude = K36Ejection.rotateToward(this.attitude, this.attitude.rotate(Vec3.Y), this.axis, h / 0.3);
               }
         }
      }
   }

   private static Vec3 lerp(Vec3 from, Vec3 to, double rate) {
      return from.add(to.subtract(from).multiply(Math.min(1.0, rate)));
   }
}
