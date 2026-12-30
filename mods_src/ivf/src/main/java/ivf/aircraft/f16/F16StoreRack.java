package ivf.aircraft.f16;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.MountPoint;
import ivf.aircraft.stores.StoreType;
import ivf.physics.body.BodyHandle;
import ivf.physics.mass.MassElement;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Objects;

public final class F16StoreRack implements PhysicsWorld.SliceHook, PhysicsWorld.StepHook, AutoCloseable {
   public static final double MASS_QUANTUM = 2.0;
   public static final double MASS_PERIOD = 1.0;
   private static final int N = 9;
   private final AirframeMounts airframe;
   private final PhysicsWorld world;
   private final F16Loadout loadout;
   private final String prefix;
   private final double seaLevelY;
   private final BodyHandle[] carrier = new BodyHandle[9];
   private final Vec3[] pylonLocal = new Vec3[9];
   private final Quat[] axesLocal = new Quat[9];
   private final double[] cx = new double[9];
   private final double[] cy = new double[9];
   private final double[] cz = new double[9];
   private final double[] dragArea = new double[9];
   private final double[] applied = new double[9];
   private final boolean[] pending = new boolean[9];
   private final double[] motion = new double[16];
   private double windX;
   private double windY;
   private double windZ;
   private double sinceSync;
   private double lastForce;
   private boolean closed;

   public F16StoreRack(AirframeMounts airframe, F16Loadout loadout, String prefix, double seaLevelY) {
      this.airframe = Objects.requireNonNull(airframe);
      this.world = airframe.world();
      this.loadout = Objects.requireNonNull(loadout);
      this.prefix = prefix;
      this.seaLevelY = seaLevelY;

      for (int i = 0; i < 9; i++) {
         if (!loadout.slot(i).empty()) {
            this.attach(i);
         }
      }

      this.world.addSliceHook(this);
      this.world.addStepHook(this);
   }

   public F16Loadout loadout() {
      return this.loadout;
   }

   public void wind(double x, double y, double z) {
      this.windX = x;
      this.windY = y;
      this.windZ = z;
   }

   private String element(int i) {
      return this.prefix + "store/" + (i + 1);
   }

   public double dragArea() {
      double a = 0.0;

      for (double d : this.dragArea) {
         a += d;
      }

      return a;
   }

   public double lastForce() {
      return this.lastForce;
   }

   public void hang(int i, Loadout.Slot slot) {
      if (!slot.empty() && this.loadout.slot(i).empty()) {
         this.loadout.set(i, slot);
         this.attach(i);
      } else {
         throw new IllegalStateException("Station " + (i + 1) + " is occupied or the store is nothing");
      }
   }

   public Loadout.Slot unload(int i) {
      Loadout.Slot old = this.loadout.clear(i);
      this.detach(i);
      return old;
   }

   public void replace(int i, Loadout.Slot slot) {
      if (!slot.equals(this.loadout.slot(i))) {
         this.loadout.clear(i);
         this.detach(i);
         if (!slot.empty()) {
            this.loadout.set(i, slot);
            this.attach(i);
         }
      }
   }

   public int fire(int i, int n) {
      Loadout.Slot s = this.loadout.slot(i);
      if (!s.empty() && n > 0) {
         int spent = Math.min(n, s.rounds());
         if (spent == 0) {
            return 0;
         } else {
            int left = s.rounds() - spent;
            this.loadout.set(i, left == 0 && s.type().dropsOnRelease() ? Loadout.Slot.EMPTY : new Loadout.Slot(s.type(), left, s.fuel()));
            this.pending[i] = true;
            return spent;
         }
      } else {
         return 0;
      }
   }

   public void dropTankFuel(int i, double kg) {
      Loadout.Slot s = this.loadout.slot(i);
      if (!s.empty() && s.type().kind() == StoreType.Kind.DROP_TANK && kg != s.fuel()) {
         this.loadout.set(i, new Loadout.Slot(s.type(), 0, Math.max(0.0, kg)));
         this.pending[i] = true;
      }
   }

   public void syncMass() {
      for (int i = 0; i < 9; i++) {
         if (this.pending[i]) {
            this.apply(i);
         }
      }

      this.sinceSync = 0.0;
   }

   private void attach(int i) {
      MountPoint mount = MountPoint.of(this.airframe, F16Points.PYLONS.get(i));
      this.carrier[i] = mount.carrier();
      this.pylonLocal[i] = mount.local();
      this.axesLocal[i] = mount.axes();
      this.apply(i);
   }

   private void detach(int i) {
      if (this.carrier[i] != null && this.world.containsBody(this.carrier[i].id()) && this.world.carriedMass(this.carrier[i]).containsKey(this.element(i))) {
         this.world.removeCarriedMass(this.carrier[i], this.element(i));
      }

      this.carrier[i] = null;
      this.dragArea[i] = 0.0;
      this.applied[i] = 0.0;
      this.pending[i] = false;
   }

   private void apply(int i) {
      Loadout.Slot s = this.loadout.slot(i);
      if (s.empty()) {
         this.detach(i);
      } else if (this.carrier[i] == null) {
         this.attach(i);
      } else {
         double mass = this.loadout.stationMass(i);
         Vec3 offset = this.loadout.center(i).subtract(F16Points.PYLONS.get(i));
         Vec3 centre = this.pylonLocal[i].add(this.axesLocal[i].rotate(offset));
         this.pending[i] = false;
         this.applied[i] = mass;
         this.cx[i] = centre.x();
         this.cy[i] = centre.y();
         this.cz[i] = centre.z();
         StoreType type = s.type();
         this.dragArea[i] = type.carriedDragCoefficient() * type.frontalArea() + F16Stores.launcherDragArea(i + 1, type);
         if (mass <= 0.0) {
            if (this.world.carriedMass(this.carrier[i]).containsKey(this.element(i))) {
               this.world.removeCarriedMass(this.carrier[i], this.element(i));
            }
         } else {
            Quat along = this.axesLocal[i].multiply(Quat.axisAngle(Vec3.X, Math.PI / 2));
            this.world.putCarriedMass(this.carrier[i], MassElement.cylinder(this.element(i), mass, centre, along, type.diameter() / 2.0, type.length()));
         }
      }
   }

   @Override
   public void beforeStep(PhysicsWorld w) {
      if (!this.closed) {
         boolean any = false;

         for (int i = 0; i < 9; i++) {
            any |= this.pending[i];
         }

         if (!any) {
            this.sinceSync = 0.0;
         } else {
            this.sinceSync = this.sinceSync + w.config().fixedStep();
            boolean due = this.sinceSync >= 1.0;

            for (int i = 0; i < 9; i++) {
               if (this.pending[i] && (due || Math.abs(this.loadout.stationMass(i) - this.applied[i]) >= 2.0 || this.loadout.slot(i).empty())) {
                  this.apply(i);
               }
            }

            if (due) {
               this.sinceSync = 0.0;
            }
         }
      }
   }

   @Override
   public void beforeUpdate(PhysicsWorld w, double dt) {
      if (!this.closed) {
         double scale = 4.0;
         double total = 0.0;

         for (int i = 0; i < 9; i++) {
            double area = this.dragArea[i];
            if (area != 0.0 && this.carrier[i] != null) {
               w.readMotion(this.carrier[i], this.motion);
               double qx = this.motion[3];
               double qy = this.motion[4];
               double qz = this.motion[5];
               double qw = this.motion[6];
               double lx = this.cx[i];
               double ly = this.cy[i];
               double lz = this.cz[i];
               double tx = (qy * lz - qz * ly) * 2.0;
               double ty = (qz * lx - qx * lz) * 2.0;
               double tz = (qx * ly - qy * lx) * 2.0;
               double px = this.motion[0] + lx + tx * qw + (qy * tz - qz * ty);
               double py = this.motion[1] + ly + ty * qw + (qz * tx - qx * tz);
               double pz = this.motion[2] + lz + tz * qw + (qx * ty - qy * tx);
               double rx = px - this.motion[7];
               double ry = py - this.motion[8];
               double rz = pz - this.motion[9];
               double vx = this.motion[10] + this.motion[14] * rz - this.motion[15] * ry - this.windX;
               double vy = this.motion[11] + this.motion[15] * rx - this.motion[13] * rz - this.windY;
               double vz = this.motion[12] + this.motion[13] * ry - this.motion[14] * rx - this.windZ;
               double speed = Math.sqrt(vx * vx + vy * vy + vz * vz) * scale;
               if (!(speed < 0.5)) {
                  double h = py - this.seaLevelY;
                  double mach = speed / Atmosphere.speedOfSound(h);
                  double k = -0.5 * Atmosphere.density(h) * area * F16Stores.machFactor(mach) * speed * scale;
                  w.forceInSlice(this.carrier[i], k * vx, k * vy, k * vz, px, py, pz);
                  total += -k * speed / scale;
               }
            }
         }

         this.lastForce = total;
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeSliceHook(this);
         this.world.removeStepHook(this);
      }
   }
}
