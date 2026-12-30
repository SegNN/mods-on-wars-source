package ivf.aircraft.rotorwash;

public final class RotorWashField {
   public static final double SEA_LEVEL_DENSITY = 1.225;
   public static final double PEAK_SHARE = 0.85;
   public static final double REFERENCE_PEAK = 17.0;
   public static final double REACH_DIAMETERS = 3.0;
   public static final double FELT = 1.0;
   private static final double DECAY = 1.25;
   private static final double LAYER_BASE = 0.9;
   private static final double LAYER_GROWTH = 0.15;
   private static final int GLAUERT_STEPS = 24;
   public double hubX;
   public double hubY;
   public double hubZ;
   public double axisX;
   public double axisY = 1.0;
   public double axisZ;
   public double radius;
   public double thrust;
   public double density;
   public double velX;
   public double velY;
   public double velZ;
   public double groundY;
   public boolean active;
   public double height;
   public double hover;
   public double induced;
   public double wake;
   public double peak;
   public double footX;
   public double footZ;
   public double core;
   public double reach;
   public double backX;
   public double backZ;
   public double skew;
   public double time;

   public static double hoverInduced(double thrust, double density, double radius) {
      return thrust > 0.0 && density > 0.0 && radius > 0.0 ? Math.sqrt(thrust / (2.0 * density * Math.PI * radius * radius)) : 0.0;
   }

   public static double densityAt(double altitude) {
      double a = Math.max(-500.0, Math.min(11000.0, altitude));
      return 1.225 * Math.pow(1.0 - 2.25577E-5 * a, 4.2559);
   }

   public static double inducedInFlight(double hover, double tangential, double axial) {
      if (!(hover > 0.0)) {
         return 0.0;
      } else {
         double v = hover;

         for (int i = 0; i < 24; i++) {
            double flow = axial + v;
            double next = hover * hover / Math.max(0.3 * hover, Math.sqrt(tangential * tangential + flow * flow));
            v = 0.5 * (v + Math.min(2.0 * hover, next));
         }

         return v;
      }
   }

   public static double wakeSpeed(double induced, double depth, double radius) {
      return induced * (2.0 - Math.exp(-Math.max(0.0, depth) / radius));
   }

   public static double spread(double depth, double radius) {
      double q = depth / (3.0 * radius);
      return 1.0 / (1.0 + q * q);
   }

   public static double reachTaper(double depth, double radius) {
      return 1.0 - smooth(4.0 * radius, 6.0 * radius, depth);
   }

   public static double layer(double r, double radius) {
      return 0.9 + 0.15 * Math.max(r, radius);
   }

   public static double layerShare(double y, double layer) {
      double q = y / layer;
      double p = 1.0 + q * q;
      return 1.0 / (p * p);
   }

   public static double smooth(double a, double b, double x) {
      double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
      return t * t * (3.0 - 2.0 * t);
   }

   public boolean set(
      double hx,
      double hy,
      double hz,
      double ax,
      double ay,
      double az,
      double radius,
      double thrust,
      double density,
      double vx,
      double vy,
      double vz,
      double groundY
   ) {
      this.hubX = hx;
      this.hubY = hy;
      this.hubZ = hz;
      this.radius = radius;
      this.thrust = thrust;
      this.density = density;
      this.velX = vx;
      this.velY = vy;
      this.velZ = vz;
      this.groundY = groundY;
      this.active = false;
      this.peak = this.wake = this.induced = this.hover = 0.0;
      this.skew = this.backX = this.backZ = 0.0;
      double n = Math.sqrt(ax * ax + ay * ay + az * az);
      if (n > 1.0E-9 && radius > 0.0 && thrust > 0.0 && density > 0.0 && Double.isFinite(hx + hy + hz + vx + vy + vz + groundY)) {
         this.axisX = ax / n;
         this.axisY = ay / n;
         this.axisZ = az / n;
         this.height = hy - groundY;
         this.reach = 6.0 * radius;
         this.core = radius;
         if (!(this.axisY < 0.25) && !(this.height <= 0.0) && !(this.height >= this.reach)) {
            this.hover = hoverInduced(thrust, density, radius);
            double climb = vx * this.axisX + vy * this.axisY + vz * this.axisZ;
            double speed2 = vx * vx + vy * vy + vz * vz;
            double tangential = Math.sqrt(Math.max(0.0, speed2 - climb * climb));
            this.induced = inducedInFlight(this.hover, tangential, climb);
            this.wake = wakeSpeed(this.induced, this.height, radius);
            double mean = 0.5 * (this.induced + this.wake);
            double fall = mean * this.axisY + vy;
            if (fall < 0.5) {
               return false;
            } else {
               double transit = Math.min(6.0, this.height / fall);
               double carryX = this.velX + this.axisX * mean;
               double carryZ = this.velZ + this.axisZ * mean;
               double shiftX = -carryX * transit;
               double shiftZ = -carryZ * transit;
               double shift = Math.sqrt(shiftX * shiftX + shiftZ * shiftZ);
               double limit = 3.0 * radius;
               if (shift > limit) {
                  shiftX *= limit / shift;
                  shiftZ *= limit / shift;
               }

               this.footX = hx + shiftX;
               this.footZ = hz + shiftZ;
               double carried = Math.sqrt(carryX * carryX + carryZ * carryZ);
               if (carried > 0.5) {
                  this.backX = -carryX / carried;
                  this.backZ = -carryZ / carried;
                  this.skew = Math.min(0.6, carried / (carried + this.wake));
               }

               this.peak = 0.85 * this.wake * spread(this.height, radius) * reachTaper(this.height, radius);
               this.active = this.peak >= 1.0;
               return this.active;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public double intensity() {
      return this.active ? this.peak / 17.0 : 0.0;
   }

   public boolean withGround(double y) {
      return this.set(
         this.hubX, this.hubY, this.hubZ, this.axisX, this.axisY, this.axisZ, this.radius, this.thrust, this.density, this.velX, this.velY, this.velZ, y
      );
   }

   public double radial(double r) {
      if (this.active && !(r >= this.reach) && !(r < 0.0)) {
         double profile = r < this.core ? this.peak * r / this.core : this.peak * decay(this.core / r);
         return profile * (1.0 - smooth(4.0 * this.radius, this.reach, r));
      } else {
         return 0.0;
      }
   }

   private static double decay(double q) {
      return q * Math.sqrt(Math.sqrt(q));
   }

   public void sample(double x, double y, double z, double[] out) {
      out[0] = out[1] = out[2] = 0.0;
      if (this.active) {
         double dx = x - this.footX;
         double dz = z - this.footZ;
         double r2 = dx * dx + dz * dz;
         if (!(r2 >= this.reach * this.reach) && !(y < 0.0)) {
            double r = Math.sqrt(r2);
            double speed = this.radial(r);
            if (speed > 0.0 && r > 1.0E-6) {
               double rx = dx / r;
               double rz = dz / r;
               double side = 1.0 + this.skew * (rx * this.backX + rz * this.backZ);
               speed *= side * layerShare(y, layer(r, this.radius));
               out[0] = rx * speed;
               out[2] = rz * speed;
            }

            if (r < 1.4 * this.core && y < this.height) {
               double cap = 1.0 - smooth(0.8 * this.core, 1.4 * this.core, r);
               double stall = Math.min(1.0, y / (0.5 * this.radius));
               double top = Math.min(1.0, (this.height - y) / this.radius);
               out[1] = -0.9 * this.wake * spread(this.height, this.radius) * reachTaper(this.height, this.radius) * cap * stall * top;
            }
         }
      }
   }

   public double gust(double x, double z) {
      return 1.0 + 0.18 * Math.sin(5.6 * this.time + 0.31 * x + 0.27 * z) + 0.1 * Math.sin(11.3 * this.time + 0.7 * x - 0.5 * z);
   }
}
