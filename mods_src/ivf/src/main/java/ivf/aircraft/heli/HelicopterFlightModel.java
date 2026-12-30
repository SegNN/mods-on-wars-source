package ivf.aircraft.heli;

import ivf.aircraft.FuelFeed;
import ivf.aircraft.aero.Atmosphere;
import ivf.physics.math.Vec3;
import java.util.Objects;

public final class HelicopterFlightModel {
   public static final int MAX_ENGINES = 2;
   private final HelicopterData data;
   private final RotorData rotorData;
   private final TailRotorData tailData;
   private final MainRotor rotor;
   private final TailRotor tail;
   private final Drivetrain drive;
   private final LiftingSurface[] surfaces;
   private final FuelFeed fuel;
   private volatile HelicopterControls controls = HelicopterControls.PARKED;
   private double collective;
   private double cyclicPitch;
   private double cyclicRoll;
   private double pedals;
   private boolean tailLost;
   private final boolean[] surfaceLost;
   private final double side;
   private final double xhx;
   private final double xhy;
   private final double xhz;
   private final double yhx;
   private final double yhy;
   private final double yhz;
   private final double zhx;
   private final double zhy;
   private final double zhz;
   private final double tailYaw;
   private double comX;
   private double comY;
   private double comZ;
   private double altitude;
   private double groundHeight = Double.POSITIVE_INFINITY;
   private double groundNx;
   private double groundNy = 1.0;
   private double groundNz;
   private double windX;
   private double windY;
   private double windZ;
   private double extraDrag;
   private double forceX;
   private double forceY;
   private double forceZ;
   private double torqueX;
   private double torqueY;
   private double torqueZ;
   private double bodyFx;
   private double bodyFy;
   private double bodyFz;
   private double bodyTx;
   private double bodyTy;
   private double bodyTz;
   private double tailFx;
   private double tailFy;
   private double tailFz;
   private double density = 1.225;
   private double trueAirspeed;
   private double verticalSpeed;
   private double groundFactor = 1.0;
   private double hubHeight = Double.POSITIVE_INFINITY;
   private double tailPitch;
   private double collectivePitch;
   private double cvx;
   private double cvy;
   private double cvz;
   private double ox;
   private double oy;
   private double oz;
   private double hubU;
   private double hubV;
   private double hubW;
   private double wakeV0;

   public HelicopterFlightModel(HelicopterData data) {
      this(data, FuelFeed.UNLIMITED);
   }

   public HelicopterFlightModel(HelicopterData data, FuelFeed fuel) {
      this.data = Objects.requireNonNull(data);
      this.fuel = Objects.requireNonNull(fuel);
      this.rotorData = data.rotor();
      this.tailData = data.tail();
      this.rotor = new MainRotor(this.rotorData);
      this.tail = new TailRotor(this.tailData);
      this.drive = new Drivetrain(data);
      this.surfaces = data.surfaces().toArray(new LiftingSurface[0]);
      this.surfaceLost = new boolean[this.surfaces.length];
      this.side = this.rotorData.clockwise() ? -1.0 : 1.0;
      double s = Math.sin(this.rotorData.shaftTilt());
      double c = Math.cos(this.rotorData.shaftTilt());
      this.xhx = 0.0;
      this.xhy = s;
      this.xhz = -c;
      this.yhx = -1.0;
      this.yhy = 0.0;
      this.yhz = 0.0;
      this.zhx = 0.0;
      this.zhy = c;
      this.zhz = s;
      Vec3 h = this.tailData.hub().subtract(this.rotorData.hub());
      Vec3 t = this.tailData.thrustAxis();
      this.tailYaw = Math.signum(h.z() * t.x() - h.x() * t.z());
   }

   public void setControls(HelicopterControls controls) {
      this.controls = Objects.requireNonNull(controls);
      this.collective = controls.collective();
      this.cyclicPitch = controls.cyclicPitch();
      this.cyclicRoll = controls.cyclicRoll();
      this.pedals = controls.pedals();
   }

   public void setStick(double collective, double cyclicPitch, double cyclicRoll, double pedals) {
      this.collective = clamp(collective, 0.0, 1.0);
      this.cyclicPitch = clamp(cyclicPitch, -1.0, 1.0);
      this.cyclicRoll = clamp(cyclicRoll, -1.0, 1.0);
      this.pedals = clamp(pedals, -1.0, 1.0);
   }

   private static double clamp(double v, double lo, double hi) {
      return Double.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : 0.0;
   }

   public HelicopterControls controls() {
      return this.controls;
   }

   public void setCenterOfMass(double x, double y, double z) {
      this.comX = x;
      this.comY = y;
      this.comZ = z;
   }

   public void setAltitude(double metres) {
      this.altitude = metres;
   }

   public void setGround(double height, double nx, double ny, double nz) {
      this.groundHeight = height;
      this.groundNx = nx;
      this.groundNy = ny;
      this.groundNz = nz;
   }

   public void setWind(double x, double y, double z) {
      this.windX = x;
      this.windY = y;
      this.windZ = z;
   }

   public void setExtraDragArea(double area) {
      this.extraDrag = Math.max(0.0, area);
   }

   public void startEngines() {
      this.drive.startFlying(0.9);
   }

   public void holdRotorSpeed(double fraction) {
      this.drive.hold(fraction);
   }

   public void setRotorSpeed(double omega) {
      this.drive.setOmega(Math.max(0.0, omega));
   }

   public void failEngine(int index) {
      this.drive.engine(index).fail();
   }

   public void setEngine(int index, Turboshaft.Phase phase, double ng) {
      this.drive.engine(index).restore(Objects.requireNonNull(phase), ng);
   }

   public void loseTailRotor() {
      this.tailLost = true;
      this.tail.thrust = this.tail.hForce = this.tail.torque = this.tail.power = 0.0;
   }

   public boolean tailRotorLost() {
      return this.tailLost;
   }

   public boolean loseSurface(String name) {
      boolean any = false;

      for (int i = 0; i < this.surfaces.length; i++) {
         if (this.surfaces[i].name().equals(name)) {
            this.surfaceLost[i] = true;
            any = true;
         }
      }

      return any;
   }

   public void step(double dt, double[] motion, int offset) {
      this.step(
         dt,
         motion[offset + 3],
         motion[offset + 4],
         motion[offset + 5],
         motion[offset + 6],
         motion[offset + 10],
         motion[offset + 11],
         motion[offset + 12],
         motion[offset + 13],
         motion[offset + 14],
         motion[offset + 15]
      );
   }

   public void step(double dt, double qx, double qy, double qz, double qw, double vx, double vy, double vz, double wx, double wy, double wz) {
      double k = this.data.airspeedScale();
      double r00 = 1.0 - 2.0 * (qy * qy + qz * qz);
      double r01 = 2.0 * (qx * qy - qz * qw);
      double r02 = 2.0 * (qx * qz + qy * qw);
      double r10 = 2.0 * (qx * qy + qz * qw);
      double r11 = 1.0 - 2.0 * (qx * qx + qz * qz);
      double r12 = 2.0 * (qy * qz - qx * qw);
      double r20 = 2.0 * (qx * qz - qy * qw);
      double r21 = 2.0 * (qy * qz + qx * qw);
      double r22 = 1.0 - 2.0 * (qx * qx + qy * qy);
      double ax = vx - this.windX;
      double ay = vy - this.windY;
      double az = vz - this.windZ;
      this.cvx = k * (r00 * ax + r10 * ay + r20 * az);
      this.cvy = k * (r01 * ax + r11 * ay + r21 * az);
      this.cvz = k * (r02 * ax + r12 * ay + r22 * az);
      this.ox = r00 * wx + r10 * wy + r20 * wz;
      this.oy = r01 * wx + r11 * wy + r21 * wz;
      this.oz = r02 * wx + r12 * wy + r22 * wz;
      this.trueAirspeed = Math.sqrt(this.cvx * this.cvx + this.cvy * this.cvy + this.cvz * this.cvz);
      this.verticalSpeed = k * ay;
      double h = this.altitude;
      double rho = Atmosphere.density(h);
      double sound = Atmosphere.speedOfSound(h);
      double lapse = Atmosphere.pressure(h) / 101325.0 / Math.sqrt(Atmosphere.temperature(h) / 288.15);
      this.density = rho;
      HelicopterControls c = this.controls;
      RotorData rd = this.rotorData;
      Vec3 hub = rd.hub();
      double hx = hub.x() - this.comX;
      double hy = hub.y() - this.comY;
      double hz = hub.z() - this.comZ;
      double hvx = this.cvx + this.oy * hz - this.oz * hy;
      double hvy = this.cvy + this.oz * hx - this.ox * hz;
      double hvz = this.cvz + this.ox * hy - this.oy * hx;
      double u = this.xhx * hvx + this.xhy * hvy + this.xhz * hvz;
      double v = this.yhx * hvx + this.yhy * hvy + this.yhz * hvz;
      double w = this.zhx * hvx + this.zhy * hvy + this.zhz * hvz;
      double p = this.xhx * this.ox + this.xhy * this.oy + this.xhz * this.oz;
      double q = this.yhx * this.ox + this.yhy * this.oy + this.yhz * this.oz;
      double r = this.zhx * this.ox + this.zhy * this.oy + this.zhz * this.oz;
      this.hubU = u;
      this.hubV = v;
      this.hubW = w;
      double theta0 = rd.collectiveMin() + this.collective * (rd.collectiveMax() - rd.collectiveMin());
      double fwd = -this.cyclicPitch * rd.cyclicPitchMax();
      double right = this.cyclicRoll * rd.cyclicRollMax() * this.side;
      double ph = rd.controlPhase();
      double cycB1 = fwd * Math.cos(ph) + right * Math.sin(ph);
      double cycA1 = right * Math.cos(ph) - fwd * Math.sin(ph);
      this.collectivePitch = theta0;
      double shaftUp = this.groundNx * (r00 * this.zhx + r01 * this.zhy + r02 * this.zhz)
         + this.groundNy * (r10 * this.zhx + r11 * this.zhy + r12 * this.zhz)
         + this.groundNz * (r20 * this.zhx + r21 * this.zhy + r22 * this.zhz);
      this.hubHeight = this.groundHeight
         + this.groundNx * (r00 * hx + r01 * hy + r02 * hz)
         + this.groundNy * (r10 * hx + r11 * hy + r12 * hz)
         + this.groundNz * (r20 * hx + r21 * hy + r22 * hz);
      double edge = Math.sqrt(u * u + v * v);
      this.groundFactor = Double.isFinite(this.hubHeight) && shaftUp > 0.5
         ? Inflow.groundFactor(Math.max(0.0, this.hubHeight), rd.radius(), edge, Math.max(0.0, this.rotor.inflow.v))
         : 1.0;
      this.rotor.step(dt, this.drive.omega(), rho, sound, u, v * this.side, w, p * this.side, q, r * this.side, theta0, cycA1, cycB1, this.groundFactor);
      this.wakeV0 = Math.max(0.0, this.rotor.inflow.v * this.groundFactor);
      TailRotorData td = this.tailData;
      Vec3 th = td.hub();
      Vec3 ta = td.thrustAxis();
      double thx = th.x() - this.comX;
      double thy = th.y() - this.comY;
      double thz = th.z() - this.comZ;
      double tvx = this.cvx + this.oy * thz - this.oz * thy;
      double tvy = this.cvy + this.oz * thx - this.ox * thz;
      double tvz = this.cvz + this.ox * thy - this.oy * thx;
      double climb = tvx * ta.x() + tvy * ta.y() + tvz * ta.z();
      double ex = tvx - climb * ta.x();
      double ey = tvy - climb * ta.y();
      double ez = tvz - climb * ta.z();
      double tailEdge = Math.sqrt(ex * ex + ey * ey + ez * ez);
      double mid = (td.pitchMax() + td.pitchMin()) / 2.0;
      double half = (td.pitchMax() - td.pitchMin()) / 2.0;
      this.tailPitch = mid - this.pedals * half * this.tailYaw;
      if (!this.tailLost) {
         this.tail.step(dt, this.drive.omega() * td.gearRatio(), rho, climb, tailEdge, this.tailPitch);
      }

      this.drive.step(dt, this.rotor.torque, this.tailLost ? 0.0 : this.tail.torque, c, lapse, this.fuel);
      double fx = 0.0;
      double fy = 0.0;
      double fz = 0.0;
      double mx = 0.0;
      double my = 0.0;
      double mz = 0.0;
      double hfx = this.rotor.forceX;
      double hfy = this.rotor.forceY * this.side;
      double hfz = this.rotor.forceZ;
      double hmx = this.rotor.momentX * this.side;
      double hmy = this.rotor.momentY;
      double hmz = -this.side * this.drive.shaftTorque();
      double bx = this.xhx * hfx + this.yhx * hfy + this.zhx * hfz;
      double by = this.xhy * hfx + this.yhy * hfy + this.zhy * hfz;
      double bz = this.xhz * hfx + this.yhz * hfy + this.zhz * hfz;
      fx += bx;
      fy += by;
      fz += bz;
      mx += this.xhx * hmx + this.yhx * hmy + this.zhx * hmz + hy * bz - hz * by;
      my += this.xhy * hmx + this.yhy * hmy + this.zhy * hmz + hz * bx - hx * bz;
      mz += this.xhz * hmx + this.yhz * hmy + this.zhz * hmz + hx * by - hy * bx;
      this.tailFx = this.tailFy = this.tailFz = 0.0;
      if (!this.tailLost) {
         hfx = Math.max(1.0, 2.0 * Math.abs(this.tail.inflow.v));
         hfy = td.finBlockage() / (1.0 + tailEdge / hfx * (tailEdge / hfx));
         hfz = this.tail.thrust * (1.0 - hfy);
         hmx = hfz * ta.x();
         hmy = hfz * ta.y();
         hmz = hfz * ta.z();
         if (tailEdge > 0.001) {
            bx = this.tail.hForce / tailEdge;
            hmx -= bx * ex;
            hmy -= bx * ey;
            hmz -= bx * ez;
         }

         this.tailFx = hmx;
         this.tailFy = hmy;
         this.tailFz = hmz;
         fx += hmx;
         fy += hmy;
         fz += hmz;
         mx += thy * hmz - thz * hmy;
         my += thz * hmx - thx * hmz;
         mz += thx * hmy - thy * hmx;
      }

      FuselageData fd = this.data.fuselage();
      Vec3 pt = fd.point();
      Vec3 area = fd.dragArea();
      double px = pt.x() - this.comX;
      double py = pt.y() - this.comY;
      double pz = pt.z() - this.comZ;
      double lx = this.cvx + this.oy * pz - this.oz * py;
      double ly = this.cvy + this.oz * px - this.ox * pz;
      double lz = this.cvz + this.ox * py - this.oy * px;
      double wake = this.wake(pt.x(), pt.y(), pt.z());
      lx += wake * this.zhx;
      ly += wake * this.zhy;
      lz += wake * this.zhz;
      double speed = Math.sqrt(lx * lx + ly * ly + lz * lz);
      double hq = 0.5 * rho * speed;
      if (fd.datumPitch() == 0.0) {
         double bxx = -hq * area.x() * lx;
         double byx = -hq * area.y() * ly;
         double bzx = -hq * (area.z() + this.extraDrag) * lz;
         fx += bxx;
         fy += byx;
         fz += bzx;
         mx += py * bzx - pz * byx + rho * fd.munkPitch() * ly * lz;
         my += pz * bxx - px * bzx - rho * fd.munkYaw() * lx * lz;
         mz += px * byx - py * bxx;
      } else {
         double sd = Math.sin(fd.datumPitch());
         double cd = Math.cos(fd.datumPitch());
         double du = ly * cd - lz * sd;
         double df = ly * sd + lz * cd;
         double bxx = -hq * area.x() * lx;
         double bu = -hq * area.y() * du;
         double bf = -hq * (area.z() + this.extraDrag) * df;
         double byx = bu * cd + bf * sd;
         double bzx = -bu * sd + bf * cd;
         double yaw = -rho * fd.munkYaw() * lx * df;
         fx += bxx;
         fy += byx;
         fz += bzx;
         mx += py * bzx - pz * byx + rho * fd.munkPitch() * du * df;
         my += pz * bxx - px * bzx + yaw * cd;
         mz += px * byx - py * bxx - yaw * sd;
      }

      for (int si = 0; si < this.surfaces.length; si += 1) {
         if (!this.surfaceLost[si]) {
            LiftingSurface s = this.surfaces[si];
            Vec3 ptx = s.point();
            Vec3 n = s.normal();
            Vec3 ch = s.chord();
            py = ptx.x() - this.comX;
            pz = ptx.y() - this.comY;
            lx = ptx.z() - this.comZ;
            ly = this.cvx + this.oy * lx - this.oz * pz;
            lz = this.cvy + this.oz * py - this.ox * lx;
            wake = this.cvz + this.ox * pz - this.oy * py;
            speed = this.wake(ptx.x(), ptx.y(), ptx.z());
            ly += speed * this.zhx;
            lz += speed * this.zhy;
            wake += speed * this.zhz;
            hq = ly * ch.x() + lz * ch.y() + wake * ch.z();
            double vn = ly * n.x() + lz * n.y() + wake * n.z();
            double v2 = hq * hq + vn * vn;
            if (!(v2 < 1.0E-6)) {
               double vm = Math.sqrt(v2);
               double alpha = Math.atan2(-vn, hq) + s.incidence();
               double cl = s.lift(alpha);
               double cd = s.drag(alpha, cl);
               double qs = 0.5 * rho * v2 * s.area() / vm;
               double a = qs * (-cl * vn - cd * hq);
               double b = qs * (cl * hq - cd * vn);
               double bxx = a * ch.x() + b * n.x();
               double byx = a * ch.y() + b * n.y();
               double bzx = a * ch.z() + b * n.z();
               fx += bxx;
               fy += byx;
               fz += bzx;
               mx += pz * bzx - lx * byx;
               my += lx * bxx - py * bzx;
               mz += py * byx - pz * bxx;
            }
         }
      }

      this.bodyFx = fx;
      this.bodyFy = fy;
      this.bodyFz = fz;
      this.bodyTx = mx;
      this.bodyTy = my;
      this.bodyTz = mz;
      this.forceX = r00 * fx + r01 * fy + r02 * fz;
      this.forceY = r10 * fx + r11 * fy + r12 * fz;
      this.forceZ = r20 * fx + r21 * fy + r22 * fz;
      this.torqueX = r00 * mx + r01 * my + r02 * mz;
      this.torqueY = r10 * mx + r11 * my + r12 * mz;
      this.torqueZ = r20 * mx + r21 * my + r22 * mz;
      if (!Double.isFinite(this.forceX + this.forceY + this.forceZ + this.torqueX + this.torqueY + this.torqueZ)) {
         this.forceX = this.forceY = this.forceZ = this.torqueX = this.torqueY = this.torqueZ = this.bodyFx = this.bodyFy = this.bodyFz = this.bodyTx = this.bodyTy = this.bodyTz = this.tailFx = this.tailFy = this.tailFz = 0.0;
      }
   }

   private double wake(double x, double y, double z) {
      if (this.wakeV0 <= 0.0) {
         return 0.0;
      } else {
         Vec3 hub = this.rotorData.hub();
         double R = this.rotorData.radius();
         double dx = x - hub.x();
         double dy = y - hub.y();
         double dz = z - hub.z();
         double a = this.xhx * dx + this.xhy * dy + this.xhz * dz;
         double b = this.yhx * dx + this.yhy * dy + this.yhz * dz;
         double s = -(this.zhx * dx + this.zhy * dy + this.zhz * dz);
         if (s < -0.2) {
            return 0.0;
         } else {
            double depth = Math.max(0.0, s);
            double wi = this.wakeV0 * (1.0 + depth / Math.sqrt(depth * depth + R * R));
            double down = this.hubW + wi;
            if (down <= 0.0) {
               return 0.0;
            } else {
               double t = depth / Math.max(1.0, down);
               double ca = -this.hubU * t;
               double cb = -this.hubV * t;
               double rw = R * (0.78 + 0.22 * Math.exp(-depth / (0.5 * R)));
               double dist = Math.sqrt((a - ca) * (a - ca) + (b - cb) * (b - cb));
               double inside = Math.max(0.0, Math.min(1.0, (rw - dist) / (0.2 * R) + 0.5));
               return wi * inside * Math.min(1.0, down / wi);
            }
         }
      }
   }

   public double forceX() {
      return this.forceX;
   }

   public double forceY() {
      return this.forceY;
   }

   public double forceZ() {
      return this.forceZ;
   }

   public double torqueX() {
      return this.torqueX;
   }

   public double torqueY() {
      return this.torqueY;
   }

   public double torqueZ() {
      return this.torqueZ;
   }

   public double bodyForceX() {
      return this.bodyFx;
   }

   public double bodyForceY() {
      return this.bodyFy;
   }

   public double bodyForceZ() {
      return this.bodyFz;
   }

   public double bodyTorqueX() {
      return this.bodyTx;
   }

   public double bodyTorqueY() {
      return this.bodyTy;
   }

   public double bodyTorqueZ() {
      return this.bodyTz;
   }

   public double tailForceX() {
      return this.tailFx;
   }

   public double tailForceY() {
      return this.tailFy;
   }

   public double tailForceZ() {
      return this.tailFz;
   }

   public double collective() {
      return this.collective;
   }

   public double cyclicPitch() {
      return this.cyclicPitch;
   }

   public double cyclicRoll() {
      return this.cyclicRoll;
   }

   public double pedals() {
      return this.pedals;
   }

   public double rotorOmega() {
      return this.drive.omega();
   }

   public double rotorRpm() {
      return this.drive.omega() * 30.0 / Math.PI;
   }

   public double rotorSpeed() {
      return this.drive.omega() / this.rotorData.omega();
   }

   public double rotorThrust() {
      return this.rotor.forceZ;
   }

   public double rotorTorque() {
      return this.rotor.torque;
   }

   public double rotorPower() {
      return this.rotor.power;
   }

   public double tailThrust() {
      return this.tail.thrust;
   }

   public double tailPower() {
      return this.tail.power;
   }

   public double tailPitch() {
      return this.tailPitch;
   }

   public double collectivePitch() {
      return this.collectivePitch;
   }

   public double coning() {
      return this.rotor.a0;
   }

   public double discTiltForward() {
      return -this.rotor.a1;
   }

   public double discTiltRight() {
      return this.rotor.b1 * this.side;
   }

   public double flapA1() {
      return this.rotor.a1;
   }

   public double flapB1() {
      return this.rotor.b1;
   }

   public double inducedVelocity() {
      return this.wakeV0;
   }

   public double groundEffect() {
      return this.groundFactor;
   }

   public double vortexRing() {
      return this.rotor.inflow.vrs;
   }

   public double stalledFraction() {
      return this.rotor.stalled;
   }

   public double advancingTipMach() {
      return this.rotor.advancingMach;
   }

   public double torqueFraction() {
      return this.drive.torqueFraction();
   }

   public double enginePower() {
      return this.drive.enginePower();
   }

   public double requiredPower() {
      return this.drive.requiredPower();
   }

   public Turboshaft engine(int index) {
      return this.drive.engine(index);
   }

   public int engines() {
      return this.drive.engines();
   }

   public double fuelFlow() {
      double f = 0.0;

      for (int i = 0; i < this.drive.engines(); i++) {
         f += this.drive.engine(i).fuelFlow();
      }

      return f;
   }

   public double trueAirspeed() {
      return this.trueAirspeed;
   }

   public double verticalSpeed() {
      return this.verticalSpeed;
   }

   public double density() {
      return this.density;
   }

   public double hubHeight() {
      return this.hubHeight;
   }

   public HelicopterData data() {
      return this.data;
   }
}
