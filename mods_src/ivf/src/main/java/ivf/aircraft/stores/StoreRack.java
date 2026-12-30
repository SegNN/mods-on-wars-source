package ivf.aircraft.stores;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.Su25Points;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassElement;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class StoreRack implements PhysicsWorld.SliceHook, PhysicsWorld.StepHook, AutoCloseable {
   public static final double MASS_QUANTUM = 2.0;
   public static final double MASS_PERIOD = 1.0;
   public static final double EJECTION_SPEED = 1.5;
   private final AirframeMounts airframe;
   private final PhysicsWorld world;
   private final Loadout loadout;
   private final String prefix;
   private StoreAerodynamics.Air air;
   private final BodyHandle[] carrier = new BodyHandle[10];
   private final Vec3[] pylonLocal = new Vec3[10];
   private final Quat[] axesLocal = new Quat[10];
   private final double[] cx = new double[10];
   private final double[] cy = new double[10];
   private final double[] cz = new double[10];
   private final double[] dragArea = new double[10];
   private final double[] applied = new double[10];
   private final boolean[] pending = new boolean[10];
   private double sinceSync;
   private final double[] motion = new double[16];
   private double windX;
   private double windY;
   private double windZ;
   private int massUpdates;
   private boolean closed;
   public static final double LAUNCHER_HEIGHT = 0.2;
   public static final double LAUNCHER_THICKNESS = 0.12;
   public static final double LAUNCHER_LENGTH = 0.6;

   public StoreRack(AirframeMounts airframe, Loadout loadout, String prefix, StoreAerodynamics.Air air) {
      this.airframe = Objects.requireNonNull(airframe);
      this.world = airframe.world();
      this.loadout = Objects.requireNonNull(loadout);
      this.prefix = prefix;
      this.air = Objects.requireNonNull(air);

      for (int i = 0; i < 10; i++) {
         if (!loadout.slot(i).empty()) {
            this.attach(i);
         }
      }

      this.world.addSliceHook(this);
      this.world.addStepHook(this);
   }

   public Loadout loadout() {
      return this.loadout;
   }

   public void air(StoreAerodynamics.Air air) {
      this.air = Objects.requireNonNull(air);
   }

   public void wind(double x, double y, double z) {
      this.windX = x;
      this.windY = y;
      this.windZ = z;
   }

   public int massUpdates() {
      return this.massUpdates;
   }

   private String element(int station) {
      return this.prefix + "store/" + (station + 1);
   }

   public void load(int station, StoreType type) {
      this.loadout.load(station, type);
      this.attach(station);
   }

   public void hang(int station, Loadout.Slot slot) {
      if (!slot.empty() && this.loadout.slot(station).empty()) {
         this.loadout.set(station, slot);
         this.attach(station);
      } else {
         throw new IllegalStateException("Station " + (station + 1) + " is occupied or the store is nothing");
      }
   }

   public Loadout.Slot unload(int station) {
      Loadout.Slot old = this.loadout.clear(station);
      if (old.empty()) {
         return old;
      } else {
         this.detach(station);
         return old;
      }
   }

   private void attach(int station) {
      MountPoint mount = MountPoint.of(this.airframe, Su25Points.PYLONS.get(station));
      this.carrier[station] = mount.carrier();
      this.pylonLocal[station] = mount.local();
      this.axesLocal[station] = mount.axes();
      this.applyMass(station);
   }

   private void detach(int station) {
      if (this.carrier[station] != null && this.world.carriedMass(this.carrier[station]).containsKey(this.element(station))) {
         this.world.removeCarriedMass(this.carrier[station], this.element(station));
      }

      this.carrier[station] = null;
      this.dragArea[station] = 0.0;
      this.applied[station] = 0.0;
      this.pending[station] = false;
   }

   private MassElement massElement(int station) {
      Loadout.Slot slot = this.loadout.slot(station);
      StoreType type = slot.type();
      Vec3 center = this.pylonLocal[station].add(this.axesLocal[station].rotate(type.center(slot.rounds(), slot.fuel())));
      Quat along = this.axesLocal[station].multiply(Quat.axisAngle(Vec3.X, Math.PI / 2));
      return MassElement.cylinder(this.element(station), slot.mass(), center, along, type.diameter() / 2.0, type.length());
   }

   private void applyMass(int station) {
      Loadout.Slot slot = this.loadout.slot(station);
      if (slot.empty()) {
         this.detach(station);
      } else if (slot.mass() <= 0.0) {
         this.loadout.clear(station);
         this.detach(station);
      } else {
         MassElement element = this.massElement(station);
         this.world.putCarriedMass(this.carrier[station], element);
         this.massUpdates++;
         this.cx[station] = element.center().x();
         this.cy[station] = element.center().y();
         this.cz[station] = element.center().z();
         this.dragArea[station] = slot.type().carriedDragCoefficient() * slot.type().frontalArea() + launcherDragArea(slot.type());
         this.applied[station] = slot.mass();
         this.pending[station] = false;
      }
   }

   public static double launcherDragArea(StoreType type) {
      boolean rail = type.kind() == StoreType.Kind.MISSILE || type.kind() == StoreType.Kind.AIR_TO_AIR || type.id().equals("s24b");
      if (rail && !(type.fixedMass() <= 0.0)) {
         double l = 0.6 * type.length();
         double h = 0.2;
         double t = 0.12;
         double tc = t / l;
         return 0.007 * (1.0 + 2.0 * tc + 60.0 * tc * tc * tc * tc) * l * h + 0.139 * h * t;
      } else {
         return 0.0;
      }
   }

   public int fire(int station, int count) {
      Loadout.Slot slot = this.loadout.slot(station);
      if (!slot.empty() && count > 0) {
         int spent = Math.min(count, slot.rounds());
         if (spent == 0) {
            return 0;
         } else {
            this.loadout.set(station, new Loadout.Slot(slot.type(), slot.rounds() - spent, slot.fuel()));
            this.pending[station] = true;
            return spent;
         }
      } else {
         return 0;
      }
   }

   public void dropTankFuel(int station, double kilograms) {
      Loadout.Slot slot = this.loadout.slot(station);
      if (slot.empty() || slot.type().kind() != StoreType.Kind.DROP_TANK) {
         throw new IllegalArgumentException("No drop tank on station " + (station + 1));
      } else if (kilograms != slot.fuel()) {
         this.loadout.set(station, new Loadout.Slot(slot.type(), 0, kilograms));
         this.pending[station] = true;
      }
   }

   public void syncMass() {
      for (int i = 0; i < 10; i++) {
         if (this.pending[i]) {
            this.applyMass(i);
         }
      }

      this.sinceSync = 0.0;
   }

   public ReleasedStore release(int station, String id) {
      Loadout.Slot slot = this.loadout.slot(station);
      if (!slot.empty() && slot.type().dropsOnRelease() && (slot.type().kind() != StoreType.Kind.BOMB || slot.rounds() != 0)) {
         double mass = slot.mass();
         return this.separate(station, id, mass, true);
      } else {
         return null;
      }
   }

   public ReleasedStore jettison(int station, String id) {
      Loadout.Slot slot = this.loadout.slot(station);
      return slot.empty() ? null : this.separate(station, id, slot.mass(), true);
   }

   public List<ReleasedStore> jettisonAll(String idPrefix) {
      ArrayList<ReleasedStore> out = new ArrayList<>();

      for (int i = 0; i < 10; i++) {
         ReleasedStore r = this.jettison(i, idPrefix + (i + 1));
         if (r != null) {
            out.add(r);
         }
      }

      return out;
   }

   private ReleasedStore separate(int station, String id, double mass, boolean eject) {
      if (this.pending[station]) {
         this.applyMass(station);
      }

      BodyHandle body = this.carrier[station];
      BodyState before = this.world.state(body);
      MassElement element = this.massElement(station);
      Vec3 center = before.worldPoint(element.center());
      Quat rotation = before.rotation().multiply(this.axesLocal[station]);
      Vec3 velocity = before.pointVelocity(center);
      Vec3 omega = before.angularVelocity();
      StoreType type = this.loadout.slot(station).type();
      this.loadout.clear(station);
      this.detach(station);
      ReleasedStore store = new ReleasedStore(this.world, id, type, mass, center, rotation, velocity, omega, this.air);
      store.wind(this.windX, this.windY, this.windZ);

      for (BodyHandle part : this.airframe.bodies()) {
         if (this.world.containsBody(part.id()) && !this.world.welded(part)) {
            this.world.excludeBodyContact(store.body(), part);
         }
      }

      if (eject) {
         Vec3 down = rotation.rotate(Vec3.Y).multiply(-1.0);
         Vec3 impulse = down.multiply(mass * 1.5);
         Vec3 lug = center.add(down.multiply(-type.diameter() / 2.0));
         this.world.addImpulse(store.body(), impulse, lug);
         this.world.addImpulse(body, impulse.multiply(-1.0), lug);
      }

      return store;
   }

   @Override
   public void beforeStep(PhysicsWorld w) {
      if (!this.closed) {
         boolean any = false;

         for (int i = 0; i < 10; i++) {
            any |= this.pending[i];
         }

         if (!any) {
            this.sinceSync = 0.0;
         } else {
            this.sinceSync = this.sinceSync + w.config().fixedStep();
            boolean due = this.sinceSync >= 1.0;

            for (int i = 0; i < 10; i++) {
               if (this.pending[i] && (due || Math.abs(this.loadout.slot(i).mass() - this.applied[i]) >= 2.0 || this.loadout.slot(i).mass() <= 0.0)) {
                  this.applyMass(i);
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

         for (int i = 0; i < 10; i++) {
            double area = this.dragArea[i];
            if (area != 0.0) {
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
                  double k = -0.5 * this.air.density(py) * area * speed * scale;
                  w.forceInSlice(this.carrier[i], k * vx, k * vy, k * vz, px, py, pz);
               }
            }
         }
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
