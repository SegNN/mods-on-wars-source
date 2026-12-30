package ivf.aircraft.mi8;

import ivf.aircraft.FuelFeed;
import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.heli.EngineLever;
import ivf.aircraft.heli.HelicopterControls;
import ivf.aircraft.heli.HelicopterData;
import ivf.aircraft.heli.HelicopterFlightModel;
import ivf.aircraft.heli.Turboshaft;
import ivf.aircraft.heli.TurboshaftData;
import ivf.aircraft.helictl.HelicopterAfcs;
import ivf.aircraft.helictl.HelicopterArcadeFlight;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class Mi8Flight implements FuelFeed {
   public static final double SEA_LEVEL = 63.0;
   public static final double FLY_DETENT = 0.95;
   public static final double IDLE_STOP = 0.05;
   public static final Vec3 EMPTY_CENTRE = Mi8Spec.EMPTY_CENTRE;
   public static final HelicopterData DATA = Mi8Spec.MI8.withAirspeedScale(1.0).shifted(EMPTY_CENTRE);
   public static final boolean INERTIA_MATCH = true;
   public static final String[] TAIL_SURFACES = new String[]{"stabiliser left", "stabiliser right", "fin"};
   private final HelicopterFlightModel model;
   private final Mi8Assist assist;
   private final HelicopterAfcs.Sensors sensors = new HelicopterAfcs.Sensors();
   private final double omega0 = DATA.rotor().omega();
   private final double k = DATA.airspeedScale();
   private double comX;
   private double comY;
   private double comZ;
   private double groundY = Double.NaN;
   private double fuelAboard;
   private double burnt;
   private double mass = Double.NaN;
   private boolean onGround;
   private HelicopterControls levers = HelicopterControls.PARKED.withRotorBrake(0.0);
   public static final double START_RAMP = 25.0;
   private double startRamp;
   private double k00 = 1.0;
   private double k01;
   private double k02;
   private double k10;
   private double k11 = 1.0;
   private double k12;
   private double k20;
   private double k21;
   private double k22 = 1.0;
   private double cwx;
   private double cwy;
   private double cwz;
   private double vx;
   private double vy;
   private double vz;
   private double qx;
   private double qy;
   private double qz;
   private double qw = 1.0;
   private double wx;
   private double wy;
   private double wz;
   private boolean stepped;
   public double fuselageFx;
   public double fuselageFy;
   public double fuselageFz;
   public double fuselageTx;
   public double fuselageTy;
   public double fuselageTz;
   public double tailFx;
   public double tailFy;
   public double tailFz;
   public double tailPx;
   public double tailPy;
   public double tailPz;
   private final double[] tgt = new double[]{Double.NaN, Double.NaN};
   private double lastVx = Double.NaN;
   private double lastVy;
   private double lastVz;
   private double specLeft;
   private double specUp = 9.80665;
   private double specForward;
   private final HelicopterArcadeFlight arcade = new HelicopterArcadeFlight();
   private HelicopterArcadeFlight.Input arcadeInput;
   public boolean carries;
   public double carryX;
   public double carryY;
   public double carryZ;
   public double turnX;
   public double turnY;
   public double turnZ;
   private double heldNr;

   public Mi8Flight() {
      this(false);
   }

   public Mi8Flight(boolean assisted) {
      this.assist = assisted ? new Mi8Assist() : null;
      this.model = new HelicopterFlightModel(DATA, this);
      this.model.setControls(this.levers);
   }

   public boolean assisted() {
      return this.assist != null;
   }

   public Mi8Assist assist() {
      return this.assist;
   }

   public void arcade(HelicopterArcadeFlight.Input input) {
      if (input == null && this.arcadeInput != null) {
         this.arcade.reset();
      }

      this.arcadeInput = input;
   }

   public boolean arcadeFlies() {
      return this.arcadeInput != null && this.arcade.flying();
   }

   public HelicopterFlightModel model() {
      return this.model;
   }

   public HelicopterAfcs.Sensors sensors() {
      return this.sensors;
   }

   public void restore(Mi8Drive d) {
      for (int i = 0; i < 2; i++) {
         Mi8Drive.Phase p = d.phase(i);
         this.model
            .setEngine(
               i,
               p == Mi8Drive.Phase.RUNNING ? Turboshaft.Phase.RUNNING : (p == Mi8Drive.Phase.STARTING ? Turboshaft.Phase.STARTING : Turboshaft.Phase.OFF),
               d.gas(i)
            );
      }

      this.model.setRotorSpeed(d.rotor() * this.omega0);
   }

   public static void restoreControls(HelicopterControlState c, Mi8Drive d) {
      if (c.engines() == 0 && d.anyRunning()) {
         int engines = (d.running(0) ? 1 : 0) | (d.running(1) ? 2 : 0);
         float lever = d.rotor() >= 0.9 ? 1.0F : 0.0F;
         ivf.aircraft.helictl.HelicopterControls p = c.pilot();
         c.set(
            new ivf.aircraft.helictl.HelicopterControls(
               p.collective(),
               p.trimPitch(),
               p.trimRoll(),
               p.trimPedals(),
               p.trimPitch(),
               p.trimRoll(),
               p.trimPedals(),
               new float[]{lever, lever},
               engines,
               p.aids(),
               false,
               false
            )
         );
      }
   }

   public void prepare(double comX, double comY, double comZ, double groundY, boolean onGround, double fuel) {
      this.comX = comX;
      this.comY = comY;
      this.comZ = comZ;
      this.groundY = groundY;
      this.onGround = onGround;
      this.fuelAboard = fuel;
   }

   public void setInertia(double mass, Mat3 airframe) {
      Vec3 real = DATA.inertia(mass);
      double ix = 1.0 / real.x();
      double iy = 1.0 / real.y();
      double iz = 1.0 / real.z();
      this.k00 = airframe.xx() * ix;
      this.k01 = airframe.xy() * iy;
      this.k02 = airframe.xz() * iz;
      this.k10 = airframe.yx() * ix;
      this.k11 = airframe.yy() * iy;
      this.k12 = airframe.yz() * iz;
      this.k20 = airframe.zx() * ix;
      this.k21 = airframe.zy() * iy;
      this.k22 = airframe.zz() * iz;
      this.mass = mass;
   }

   public double takeBurnt() {
      double b = this.burnt;
      this.burnt = 0.0;
      return b;
   }

   @Override
   public double draw(int engine, double kilograms) {
      double left = Math.max(0.0, this.fuelAboard - this.burnt);
      double got = Math.min(left, Math.max(0.0, kilograms));
      this.burnt += got;
      return got;
   }

   public static double wheelBrakes(double commandPitch) {
      return Math.max(0.0, Math.min(1.0, (commandPitch + 0.15) / 0.1));
   }

   public void slice(double dt, double[] motion, int o, HelicopterControlState c, boolean tailOnBoom) {
      double px = motion[o];
      double py = motion[o + 1];
      double pz = motion[o + 2];
      this.qx = motion[o + 3];
      this.qy = motion[o + 4];
      this.qz = motion[o + 5];
      this.qw = motion[o + 6];
      double cfx = motion[o + 7];
      double cfy = motion[o + 8];
      double cfz = motion[o + 9];
      this.wx = motion[o + 13];
      this.wy = motion[o + 14];
      this.wz = motion[o + 15];
      double r00 = 1.0 - 2.0 * (this.qy * this.qy + this.qz * this.qz);
      double r01 = 2.0 * (this.qx * this.qy - this.qz * this.qw);
      double r02 = 2.0 * (this.qx * this.qz + this.qy * this.qw);
      double r10 = 2.0 * (this.qx * this.qy + this.qz * this.qw);
      double r11 = 1.0 - 2.0 * (this.qx * this.qx + this.qz * this.qz);
      double r12 = 2.0 * (this.qy * this.qz - this.qx * this.qw);
      double r20 = 2.0 * (this.qx * this.qz - this.qy * this.qw);
      double r21 = 2.0 * (this.qy * this.qz + this.qx * this.qw);
      double r22 = 1.0 - 2.0 * (this.qx * this.qx + this.qy * this.qy);
      this.cwx = px + r00 * this.comX + r01 * this.comY + r02 * this.comZ;
      this.cwy = py + r10 * this.comX + r11 * this.comY + r12 * this.comZ;
      this.cwz = pz + r20 * this.comX + r21 * this.comY + r22 * this.comZ;
      double dx = this.cwx - cfx;
      double dy = this.cwy - cfy;
      double dz = this.cwz - cfz;
      this.vx = motion[o + 10] + this.wy * dz - this.wz * dy;
      this.vy = motion[o + 11] + this.wz * dx - this.wx * dz;
      this.vz = motion[o + 12] + this.wx * dy - this.wy * dx;
      this.sense(r00, r10, r20, r01, r11, r21, r02, r12, r22);
      c.update(dt, this.sensors);
      int available = 0;

      for (int i = 0; i < 2; i++) {
         if (c.engineOn(i) && this.model.engine(i).phase() != Turboshaft.Phase.FAILED) {
            available++;
         }
      }

      if (this.assist != null && available > 0 && !c.rotorBrake() && this.fuelAboard > this.burnt) {
         for (int ix = 0; ix < 2; ix++) {
            if (c.engineOn(ix) && !this.model.engine(ix).running() && this.model.engine(ix).phase() != Turboshaft.Phase.FAILED) {
               this.model.setEngine(ix, Turboshaft.Phase.RUNNING, 0.0);
            }
         }
      }

      if (this.assist != null) {
         boolean running = false;

         for (int ixx = 0; ixx < 2; ixx++) {
            running |= c.engineOn(ixx) && this.model.engine(ixx).running();
         }

         if (!running) {
            this.startRamp = 0.0;
         } else if (this.model.rotorSpeed() > 0.9 && this.startRamp == 0.0) {
            this.startRamp = 1.0;
         } else {
            this.startRamp = Math.min(1.0, this.startRamp + dt / 25.0);
         }
      }

      boolean flies = false;
      HelicopterControls want = this.levers(c);
      if (want != null) {
         this.levers = want;
         this.model.setControls(want);
      }

      if (this.assist != null) {
         boolean powered = false;

         for (int ixx = 0; ixx < 2; ixx++) {
            powered |= this.model.engine(ixx).running() && c.engineOn(ixx) && c.lever(ixx) > 0.05;
         }

         double carried = this.mass > 0.0 ? this.model.bodyForceY() / (this.mass * 9.80665) : 0.0;
         flies = this.arcadeInput != null
            && this.mass > 0.0
            && this.arcade
               .step(
                  dt,
                  new Quat(this.qx, this.qy, this.qz, this.qw),
                  this.vx,
                  this.vy,
                  this.vz,
                  this.wx,
                  this.wy,
                  this.wz,
                  this.cwy,
                  this.cwy + r11 * (-0.1 - this.comY),
                  this.groundY,
                  this.onGround,
                  powered && this.fuelAboard > this.burnt ? this.model.rotorSpeed() : 0.0,
                  this.arcadeInput
               );
         if (flies) {
            this.assist.follow(dt, this.sensors);
         } else if (this.arcadeInput != null
            && !this.onGround
            && Double.isFinite(this.groundY)
            && this.arcade.settling(this.cwy + r11 * (-0.1 - this.comY) - this.groundY, this.arcadeInput)) {
            this.assist.letDown(dt);
         } else {
            this.assist.step(dt, this.sensors, c, this.cwy, powered && this.fuelAboard > this.burnt, this.model, carried);
         }

         this.model.setStick(this.assist.collective(), this.assist.cyclicPitch(), this.assist.cyclicRoll(), this.assist.pedals());
      } else {
         this.model.setStick(c.collective(), c.cyclicPitch(), c.cyclicRoll(), c.pedals());
      }

      this.model.setCenterOfMass(this.comX, this.comY, this.comZ);
      this.model.setAltitude(this.cwy - 63.0);
      this.model.setGround(Double.isFinite(this.groundY) ? this.cwy - this.groundY : Double.POSITIVE_INFINITY, 0.0, 1.0, 0.0);
      this.model.step(dt, this.qx, this.qy, this.qz, this.qw, this.vx, this.vy, this.vz, this.wx, this.wy, this.wz);
      this.stepped = true;
      double fx = this.model.forceX();
      double fy = this.model.forceY();
      double fz = this.model.forceZ();
      double mx = this.model.bodyTorqueX();
      double my = this.model.bodyTorqueY();
      double mz = this.model.bodyTorqueZ();
      double ax = this.k00 * mx + this.k01 * my + this.k02 * mz;
      double ay = this.k10 * mx + this.k11 * my + this.k12 * mz;
      double az = this.k20 * mx + this.k21 * my + this.k22 * mz;
      if (this.onGround && this.mass > 0.0) {
         double carried = Math.max(0.0, Math.min(1.0, fy / (this.mass * 9.80665)));
         ax = mx + (ax - mx) * carried;
         ay = my + (ay - my) * carried;
         az = mz + (az - mz) * carried;
      }

      double tx = r00 * ax + r01 * ay + r02 * az;
      double ty = r10 * ax + r11 * ay + r12 * az;
      double tz = r20 * ax + r21 * ay + r22 * az;
      this.carries = flies;
      if (flies) {
         mx = -this.arcade.pitchAcceleration;
         my = -this.arcade.yawAcceleration;
         mz = this.arcade.rollAcceleration;
         ax = this.model.rotorSpeed();
         this.turnX = r00 * mx + r01 * my + r02 * mz;
         this.turnY = r10 * mx + r11 * my + r12 * mz;
         this.turnZ = r20 * mx + r21 * my + r22 * mz;
         this.carryX = this.arcade.ax;
         this.carryY = this.arcade.ay + 9.80665 * this.arcade.carried;
         this.carryZ = this.arcade.az;
         fz = 0.0;
         fy = 0.0;
         fx = 0.0;
         tz = 0.0;
         ty = 0.0;
         tx = 0.0;
         this.heldNr = Math.max(this.heldNr, Math.min(0.97, ax));
         if (ax > 1.02) {
            this.model.setRotorSpeed(1.02 * this.omega0);
         } else if (ax < this.heldNr) {
            this.model.setRotorSpeed(this.heldNr * this.omega0);
         }
      } else {
         this.heldNr = 0.0;
      }

      this.tailFx = this.tailFy = this.tailFz = 0.0;
      Vec3 hub = Mi8Points.TAIL_ROTOR_HUB;
      this.tailPx = px + r00 * hub.x() + r01 * hub.y() + r02 * hub.z();
      this.tailPy = py + r10 * hub.x() + r11 * hub.y() + r12 * hub.z();
      this.tailPz = pz + r20 * hub.x() + r21 * hub.y() + r22 * hub.z();
      if (tailOnBoom && !flies) {
         double bx = this.model.tailForceX();
         double by = this.model.tailForceY();
         double bz = this.model.tailForceZ();
         this.tailFx = r00 * bx + r01 * by + r02 * bz;
         this.tailFy = r10 * bx + r11 * by + r12 * bz;
         this.tailFz = r20 * bx + r21 * by + r22 * bz;
         double axx = this.tailPx - this.cwx;
         double ayx = this.tailPy - this.cwy;
         double azx = this.tailPz - this.cwz;
         tx -= ayx * this.tailFz - azx * this.tailFy;
         ty -= azx * this.tailFx - axx * this.tailFz;
         tz -= axx * this.tailFy - ayx * this.tailFx;
         fx -= this.tailFx;
         fy -= this.tailFy;
         fz -= this.tailFz;
      }

      this.fuselageFx = fx;
      this.fuselageFy = fy;
      this.fuselageFz = fz;
      this.fuselageTx = tx + dy * fz - dz * fy;
      this.fuselageTy = ty + dz * fx - dx * fz;
      this.fuselageTz = tz + dx * fy - dy * fx;
   }

   public void settle(double[] motion, int o, HelicopterControlState c, double seconds) {
      int i = 0;

      for (int n = (int)Math.round(seconds * 120.0); i < n; i++) {
         this.slice(0.008333333333333333, motion, o, c, true);
      }

      c.afcs().reset();
      if (this.assist != null) {
         this.assist.reset();
      }
   }

   private void sense(double lx, double ly, double lz, double ux, double uy, double uz, double fx, double fy, double fz) {
      double bx = lx * this.wx + ly * this.wy + lz * this.wz;
      double by = ux * this.wx + uy * this.wy + uz * this.wz;
      double bz = fx * this.wx + fy * this.wy + fz * this.wz;
      double pitch = Math.asin(clamp1(fy));
      double roll = Math.asin(clamp1(ly));
      double heading = Math.atan2(fx, -fz);
      double h = Math.hypot(fx, fz);
      double hx = h > 1.0E-6 ? fx / h : 0.0;
      double hz = h > 1.0E-6 ? fz / h : 1.0;
      double forward = this.k * (this.vx * hx + this.vz * hz);
      double right = this.k * (-hz * this.vx + hx * this.vz);
      double up = this.k * this.vy;
      double along = this.k * (this.vx * fx + this.vy * fy + this.vz * fz);
      double ias = Math.max(0.0, along) * Math.sqrt(this.model.density() / 1.225);
      this.sensors.set(bz, -bx, -by, pitch, roll, heading, forward, right, up, ias, this.onGround);
   }

   private static double clamp1(double v) {
      return Math.max(-1.0, Math.min(1.0, v));
   }

   private HelicopterControls levers(HelicopterControlState c) {
      EngineLever a = this.lever(c, 0);
      EngineLever b = this.lever(c, 1);
      boolean governed = a == EngineLever.FLY || b == EngineLever.FLY;
      double ramp = Math.floor(this.startRamp * 50.0) / 50.0;
      double t1 = this.assist != null ? Math.min(ramp, ceiling(c.lever(0))) : ceiling(c.lever(0));
      double t2 = this.assist != null ? Math.min(ramp, ceiling(c.lever(1))) : ceiling(c.lever(1));
      double brake = c.rotorBrake() ? 1.0 : 0.0;
      HelicopterControls l = this.levers;
      return l.lever1() == a && l.lever2() == b && l.throttle1() == t1 && l.throttle2() == t2 && l.governor() == governed && l.rotorBrake() == brake
         ? null
         : new HelicopterControls(0.0, 0.0, 0.0, 0.0, a, b, t1, t2, governed, brake);
   }

   private EngineLever lever(HelicopterControlState c, int i) {
      if (!c.engineOn(i)) {
         return EngineLever.OFF;
      } else {
         return c.lever(i) <= 0.05 ? EngineLever.IDLE : EngineLever.FLY;
      }
   }

   private static double ceiling(float lever) {
      return Math.max(0.0, Math.min(1.0, (lever - 0.05) / 0.8999999999999999));
   }

   public void publish(Mi8Drive d) {
      for (int i = 0; i < 2; i++) {
         Turboshaft e = this.model.engine(i);
         d.engine(i, phase(e), e.ng());
      }

      d.rotor(this.model.rotorSpeed());
      d.flapping(-this.model.discTiltForward(), this.model.discTiltRight());
   }

   public static Mi8Drive.Phase phase(Turboshaft e) {
      return switch (e.phase()) {
         case RUNNING -> Mi8Drive.Phase.RUNNING;
         case STARTING -> Mi8Drive.Phase.STARTING;
         default -> e.ng() > 0.01 ? Mi8Drive.Phase.STOPPING : Mi8Drive.Phase.OFF;
      };
   }

   public Vec3 discNormal() {
      double tilt = DATA.rotor().shaftTilt() + this.model.discTiltForward();
      double side = this.model.discTiltRight();
      double bx = -Math.sin(side);
      double by = Math.cos(tilt) * Math.cos(side);
      double bz = Math.sin(tilt) * Math.cos(side);
      return this.rotate(bx, by, bz);
   }

   private Vec3 rotate(double x, double y, double z) {
      double r00 = 1.0 - 2.0 * (this.qy * this.qy + this.qz * this.qz);
      double r01 = 2.0 * (this.qx * this.qy - this.qz * this.qw);
      double r02 = 2.0 * (this.qx * this.qz + this.qy * this.qw);
      double r10 = 2.0 * (this.qx * this.qy + this.qz * this.qw);
      double r11 = 1.0 - 2.0 * (this.qx * this.qx + this.qz * this.qz);
      double r12 = 2.0 * (this.qy * this.qz - this.qx * this.qw);
      double r20 = 2.0 * (this.qx * this.qz - this.qy * this.qw);
      double r21 = 2.0 * (this.qy * this.qz + this.qx * this.qw);
      double r22 = 1.0 - 2.0 * (this.qx * this.qx + this.qy * this.qy);
      return new Vec3(r00 * x + r01 * y + r02 * z, r10 * x + r11 * y + r12 * z, r20 * x + r21 * y + r22 * z);
   }

   public boolean stepped() {
      return this.stepped;
   }

   public HelicopterInstruments instruments(double dt, HelicopterControlState c, double fuel, double capacity, double radarMax) {
      double nr = 100.0 * this.model.rotorSpeed();
      int n = 2;
      float[] np = new float[n];
      float[] ng = new float[n];
      float[] torque = new float[n];
      float[] temp = new float[n];
      int running = 0;
      int starting = 0;
      double ambient = Atmosphere.temperature(Math.max(0.0, this.cwy - 63.0)) - 273.15;

      for (int i = 0; i < n; i++) {
         Turboshaft e = this.model.engine(i);
         TurboshaftData d = e.data();
         double g = e.ng();
         boolean lit = e.phase() == Turboshaft.Phase.RUNNING || e.phase() == Turboshaft.Phase.STARTING && g > d.lightOff();
         ng[i] = (float)(100.0 * g);
         torque[i] = (float)(100.0 * e.torqueFraction(this.omega0));
         np[i] = (float)(e.running() ? nr : Math.min(nr, 100.0 * g / d.idleNg() * 0.6));
         double want = lit ? turbineTemp(d, g, ambient) : ambient;
         if (Double.isNaN(this.tgt[i])) {
            this.tgt[i] = want;
         } else {
            this.tgt[i] = this.tgt[i] + (want - this.tgt[i]) * -Math.expm1(-dt / (lit ? 1.5 : 30.0));
         }

         temp[i] = (float)this.tgt[i];
         if (e.running()) {
            running |= 1 << i;
         }

         if (e.phase() == Turboshaft.Phase.STARTING) {
            starting |= 1 << i;
         }
      }

      double sx = 0.0;
      double sy = 9.80665;
      double sz = 0.0;
      if (!Double.isNaN(this.lastVx) && dt > 0.0) {
         sx = (this.vx - this.lastVx) / dt;
         sy = (this.vy - this.lastVy) / dt + 9.80665;
         sz = (this.vz - this.lastVz) / dt;
      }

      this.lastVx = this.vx;
      this.lastVy = this.vy;
      this.lastVz = this.vz;
      double r00 = 1.0 - 2.0 * (this.qy * this.qy + this.qz * this.qz);
      double r10 = 2.0 * (this.qx * this.qy + this.qz * this.qw);
      double r20 = 2.0 * (this.qx * this.qz - this.qy * this.qw);
      double r01 = 2.0 * (this.qx * this.qy - this.qz * this.qw);
      double r11 = 1.0 - 2.0 * (this.qx * this.qx + this.qz * this.qz);
      double r21 = 2.0 * (this.qy * this.qz + this.qx * this.qw);
      double r02 = 2.0 * (this.qx * this.qz + this.qy * this.qw);
      double r12 = 2.0 * (this.qy * this.qz - this.qx * this.qw);
      double r22 = 1.0 - 2.0 * (this.qx * this.qx + this.qy * this.qy);
      double a = -Math.expm1(-dt / 0.15);
      this.specLeft = this.specLeft + (r00 * sx + r10 * sy + r20 * sz - this.specLeft) * a;
      this.specUp = this.specUp + (r01 * sx + r11 * sy + r21 * sz - this.specUp) * a;
      this.specForward = this.specForward + (r02 * sx + r12 * sy + r22 * sz - this.specForward) * a;
      double ball = Math.abs(this.specUp) > 1.0 ? clamp(this.specLeft / this.specUp, -1.0, 1.0) : 0.0;
      double radar = Double.NaN;
      if (Double.isFinite(this.groundY)) {
         double h = this.cwy + r11 * (-0.1 - this.comY) - this.groundY;
         if (h <= radarMax) {
            radar = Math.max(0.0, h);
         }
      }

      double heading = Math.toDegrees(this.sensors.heading);
      if (heading < 0.0) {
         heading += 360.0;
      }

      return new HelicopterInstruments(
         (float)nr,
         np,
         ng,
         torque,
         temp,
         running,
         starting,
         0,
         (float)this.sensors.airspeed,
         (float)radar,
         (float)(this.cwy - 63.0),
         (float)this.sensors.velUp,
         (float)heading,
         (float)Math.toDegrees(this.sensors.pitch),
         (float)Math.toDegrees(this.sensors.roll),
         (float)ball,
         (float)this.sensors.velForward,
         (float)this.sensors.velRight,
         (float)Math.max(0.0, fuel),
         (float)capacity,
         (float)(this.specUp / 9.80665),
         c.pilot(),
         c.afcs().engaged(c.aids()),
         this.onGround,
         (float)(this.arcadeFlies() ? 0.0 : this.model.stalledFraction()),
         (float)(this.arcadeFlies() ? 0.0 : this.model.vortexRing()),
         (float)(this.arcadeFlies() ? 0.0 : this.model.advancingTipMach())
      );
   }

   private static double clamp(double v, double lo, double hi) {
      return Double.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : 0.0;
   }

   static double turbineTemp(TurboshaftData d, double ng, double ambient) {
      double start = Math.max(0.0, Math.min(1.0, (ng - d.lightOff()) / (d.idleNg() - d.lightOff())));
      return ambient + 450.0 * start + 400.0 * d.gasPower(ng) / d.intermediate();
   }

   public Vec3 centre() {
      return new Vec3(this.cwx, this.cwy, this.cwz);
   }

   public Vec3 velocity() {
      return new Vec3(this.vx, this.vy, this.vz);
   }
}
