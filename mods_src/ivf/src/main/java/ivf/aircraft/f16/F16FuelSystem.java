package ivf.aircraft.f16;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.FuelFeed;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.MountPoint;
import ivf.aircraft.stores.StoreType;
import ivf.physics.body.BodyHandle;
import ivf.physics.mass.MassElement;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Arrays;
import java.util.List;

public final class F16FuelSystem implements FuelFeed, PhysicsWorld.StepHook, AutoCloseable {
   public static final int F1 = 0;
   public static final int F2 = 1;
   public static final int FWD_RESERVOIR = 2;
   public static final int A1 = 3;
   public static final int AFT_RESERVOIR = 4;
   public static final int WING_LEFT = 5;
   public static final int WING_RIGHT = 6;
   public static final List<F16FuelSystem.Tank> TANKS = List.of(
      new F16FuelSystem.Tank("f1", 0.21, new Vec3(0.0, 2.45, 3.1), new Vec3(1.0, 0.8, 1.4)),
      new F16FuelSystem.Tank("f2", 0.15, new Vec3(0.0, 2.4, 2.2), new Vec3(1.0, 0.8, 1.0)),
      new F16FuelSystem.Tank("fwd_reservoir", 0.07, new Vec3(0.0, 2.0, 1.3), new Vec3(0.8, 0.5, 0.8)),
      new F16FuelSystem.Tank("a1", 0.23, new Vec3(0.0, 2.42, -0.8), new Vec3(1.2, 0.8, 1.6)),
      new F16FuelSystem.Tank("aft_reservoir", 0.06, new Vec3(0.0, 2.0, 0.3), new Vec3(0.8, 0.5, 0.7)),
      new F16FuelSystem.Tank("wing_left", 0.14, new Vec3(2.4, 2.35, 0.0), new Vec3(2.2, 0.15, 1.6)),
      new F16FuelSystem.Tank("wing_right", 0.14, new Vec3(-2.4, 2.35, 0.0), new Vec3(2.2, 0.15, 1.6))
   );
   private static final int[] FORWARD = new int[]{6, 0, 1, 2};
   private static final int[] AFT = new int[]{5, 3, 4};
   private static final int CENTRE = 4;
   private static final int RIGHT_WING_STATION = 5;
   private static final int LEFT_WING_STATION = 3;
   public static final double FWD_LOW = 181.0;
   public static final double AFT_LOW = 113.0;
   public static final double MASS_QUANTUM = 2.0;
   public static final double MASS_PERIOD = 1.0;
   private static final int T = 7;
   private static final int N = 9;
   private final PhysicsWorld world;
   private final F16StoreRack rack;
   private final MountPoint[] mounts = new MountPoint[7];
   private final String[] elements = new String[7];
   private final double[] level = new double[7];
   private final double[] applied = new double[7];
   private final double[] drop = new double[9];
   private final double[] dropApplied = new double[9];
   private final boolean[] dropPresent = new boolean[9];
   private double sinceSync;
   private double delivered;
   private boolean closed;

   public F16FuelSystem(AirframeMounts airframe, F16StoreRack rack, String prefix, double internal) {
      this.world = airframe.world();
      this.rack = rack;

      for (int i = 0; i < 7; i++) {
         this.mounts[i] = MountPoint.of(airframe, TANKS.get(i).centre());
         this.elements[i] = prefix + "fuel/" + TANKS.get(i).id();
         this.applied[i] = -1.0;
      }

      this.setInternal(internal);
      this.adoptDropTanks();
      this.syncMass(true);
      this.world.addStepHook(this);
   }

   public double level(int tank) {
      return this.level[tank];
   }

   public double capacity(int tank) {
      return TANKS.get(tank).capacity();
   }

   public double internal() {
      double s = 0.0;

      for (double l : this.level) {
         s += l;
      }

      return s;
   }

   public double external() {
      double s = 0.0;

      for (int i = 0; i < 9; i++) {
         if (this.dropPresent[i]) {
            s += this.drop[i];
         }
      }

      return s;
   }

   public double total() {
      return this.internal() + this.external();
   }

   public double dropTank(int i) {
      return this.dropPresent[i] ? this.drop[i] : 0.0;
   }

   public double delivered() {
      return this.delivered;
   }

   public boolean forwardLow() {
      return this.level[2] < 181.0;
   }

   public boolean aftLow() {
      return this.level[4] < 113.0;
   }

   public void setInternal(double kg) {
      double left = Math.max(0.0, Math.min(3175.0, kg));
      Arrays.fill(this.level, 0.0);

      for (int[] order : new int[][]{{2, 4}, {1, 3}, {0}, {5, 6}}) {
         double room = 0.0;

         for (int t : order) {
            room += this.capacity(t);
         }

         double put = Math.min(room, left);

         for (int t : order) {
            this.level[t] = put * this.capacity(t) / room;
         }

         left -= put;
      }

      if (this.mounts[0] != null) {
         this.syncMass(true);
      }
   }

   @Override
   public double draw(int engine, double kg) {
      if (kg > 0.0 && !this.closed) {
         double half = 0.5 * kg;
         double fwd = this.take(4, half);
         double aft = this.take(4, half);
         fwd += this.take(5, half - fwd);
         aft += this.take(3, half - aft);
         double ext = fwd + aft;
         ext += this.take(5, kg - ext);
         ext += this.take(3, kg - ext);
         double rest = kg - ext;
         double h = 0.5 * rest;
         double forward = this.system(FORWARD, h);
         double backward = this.system(AFT, h);
         if (forward < h) {
            backward += this.system(AFT, h - forward);
         }

         if (backward < h) {
            forward += this.system(FORWARD, h - backward);
         }

         double got = ext + forward + backward;
         this.delivered += got;
         return got;
      } else {
         return 0.0;
      }
   }

   private double system(int[] tanks, double kg) {
      double need = kg;

      for (int t : tanks) {
         if (need <= 0.0) {
            break;
         }

         double got = Math.min(need, this.level[t]);
         this.level[t] = this.level[t] - got;
         need -= got;
      }

      return kg - need;
   }

   private double take(int station, double need) {
      if (!(need <= 0.0) && this.dropPresent[station]) {
         double got = Math.min(need, this.drop[station]);
         this.drop[station] = this.drop[station] - got;
         return got;
      } else {
         return 0.0;
      }
   }

   @Override
   public void beforeStep(PhysicsWorld w) {
      if (!this.closed) {
         this.adoptDropTanks();
         this.sinceSync = this.sinceSync + w.config().fixedStep();
         this.syncMass(this.sinceSync >= 1.0);
      }
   }

   private void adoptDropTanks() {
      if (this.rack != null) {
         for (int i = 0; i < 9; i++) {
            Loadout.Slot slot = this.rack.loadout().slot(i);
            boolean tank = !slot.empty() && slot.type().kind() == StoreType.Kind.DROP_TANK;
            if (tank && !this.dropPresent[i]) {
               this.dropPresent[i] = true;
               this.drop[i] = slot.fuel();
               this.dropApplied[i] = slot.fuel();
            } else if (!tank && this.dropPresent[i]) {
               this.dropPresent[i] = false;
               this.drop[i] = 0.0;
            } else if (tank && this.dropApplied[i] == this.drop[i] && slot.fuel() != this.drop[i]) {
               this.drop[i] = slot.fuel();
               this.dropApplied[i] = slot.fuel();
            }
         }
      }
   }

   private void syncMass(boolean due) {
      boolean changed = false;

      for (int i = 0; i < 7; i++) {
         double now = this.level[i];
         if (now != this.applied[i]) {
            changed = true;
            if (due || !(Math.abs(now - this.applied[i]) < 2.0) || now <= 0.0 && this.applied[i] > 0.0) {
               BodyHandle carrier = this.mounts[i].carrier();
               if (this.world.containsBody(carrier.id())) {
                  if (now > 0.0) {
                     this.world
                        .putCarriedMass(carrier, MassElement.box(this.elements[i], now, this.mounts[i].local(), this.mounts[i].axes(), TANKS.get(i).size()));
                  } else if (this.world.carriedMass(carrier).containsKey(this.elements[i])) {
                     this.world.removeCarriedMass(carrier, this.elements[i]);
                  }

                  this.applied[i] = now;
               }
            }
         }
      }

      if (this.rack != null) {
         for (int ix = 0; ix < 9; ix++) {
            if (this.dropPresent[ix] && this.drop[ix] != this.dropApplied[ix]) {
               changed = true;
               if (due || Math.abs(this.drop[ix] - this.dropApplied[ix]) >= 2.0 || this.drop[ix] <= 0.0) {
                  this.rack.dropTankFuel(ix, this.drop[ix]);
                  this.dropApplied[ix] = this.drop[ix];
               }
            }
         }
      }

      if (due || !changed) {
         this.sinceSync = 0.0;
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeStepHook(this);

         for (int i = 0; i < 7; i++) {
            BodyHandle carrier = this.mounts[i].carrier();
            if (this.world.containsBody(carrier.id()) && this.world.carriedMass(carrier).containsKey(this.elements[i])) {
               this.world.removeCarriedMass(carrier, this.elements[i]);
            }
         }
      }
   }

   public record Tank(String id, double share, Vec3 centre, Vec3 size) {
      public double capacity() {
         return this.share * 3175.0;
      }
   }
}
