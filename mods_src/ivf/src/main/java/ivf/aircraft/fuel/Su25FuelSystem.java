package ivf.aircraft.fuel;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.FuelFeed;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.MountPoint;
import ivf.aircraft.stores.StoreRack;
import ivf.aircraft.stores.StoreType;
import ivf.physics.body.BodyHandle;
import ivf.physics.mass.MassElement;
import ivf.physics.world.PhysicsWorld;
import java.util.List;

public final class Su25FuelSystem implements FuelFeed, PhysicsWorld.StepHook, AutoCloseable {
   public static final int FORWARD = 0;
   public static final int CONSUMABLE = 1;
   public static final int WING_LEFT = 2;
   public static final int WING_RIGHT = 3;
   public static final double MASS_QUANTUM = 2.0;
   public static final double MASS_PERIOD = 1.0;
   private final PhysicsWorld world;
   private final StoreRack rack;
   private final List<FuelTankSpec> specs = FuelTankSpec.SU25;
   private final MountPoint[] mounts = new MountPoint[4];
   private final String[] elements = new String[4];
   private final double[] level = new double[4];
   private final double[] capacity = new double[4];
   private final double[] applied = new double[4];
   private final double[] drop = new double[10];
   private final double[] dropApplied = new double[10];
   private final boolean[] dropPresent = new boolean[10];
   private double sinceSync;
   private double delivered;
   private int massUpdates;
   private boolean closed;

   public Su25FuelSystem(AirframeMounts airframe, StoreRack rack, String prefix, double fraction) {
      this.world = airframe.world();
      this.rack = rack;
      if (fraction >= 0.0 && fraction <= 1.0) {
         for (int i = 0; i < 4; i++) {
            FuelTankSpec spec = this.specs.get(i);
            this.mounts[i] = MountPoint.of(airframe, spec.center());
            this.elements[i] = prefix + "fuel/" + spec.id();
            this.capacity[i] = spec.capacity();
            this.level[i] = this.capacity[i] * fraction;
            this.applied[i] = -1.0;
         }

         this.adoptDropTanks();
         this.syncMass(true);
         this.world.addStepHook(this);
      } else {
         throw new IllegalArgumentException("Fill fraction");
      }
   }

   public double level(int tank) {
      return this.level[tank];
   }

   public double capacity(int tank) {
      return this.capacity[tank];
   }

   public double internal() {
      return this.level[0] + this.level[1] + this.level[2] + this.level[3];
   }

   public double external() {
      double sum = 0.0;

      for (int i = 0; i < 10; i++) {
         if (this.dropPresent[i]) {
            sum += this.drop[i];
         }
      }

      return sum;
   }

   public double total() {
      return this.internal() + this.external();
   }

   public double delivered() {
      return this.delivered;
   }

   public int massUpdates() {
      return this.massUpdates;
   }

   public void set(int tank, double kilograms) {
      if (kilograms >= 0.0 && !(kilograms > this.capacity[tank] + 1.0E-9)) {
         this.level[tank] = kilograms;
         this.syncMass(true);
      } else {
         throw new IllegalArgumentException("Fuel level");
      }
   }

   @Override
   public double draw(int engine, double kilograms) {
      if (kilograms > 0.0 && !this.closed) {
         double need = this.capacity[1] - this.level[1] + kilograms;
         need -= this.fromDropTanks(need);
         need -= this.fromPair(2, 3, need);
         double forward = Math.min(this.level[0], Math.max(0.0, need));
         this.level[0] = this.level[0] - forward;
         need -= forward;
         this.level[1] = this.capacity[1] + kilograms - Math.max(0.0, need);
         double given = Math.min(kilograms, this.level[1]);
         this.level[1] = this.level[1] - given;
         this.delivered += given;
         return given;
      } else {
         return 0.0;
      }
   }

   private double fromDropTanks(double need) {
      if (need <= 0.0) {
         return 0.0;
      } else {
         double sum = 0.0;

         for (int i = 0; i < 10; i++) {
            if (this.dropPresent[i]) {
               sum += this.drop[i];
            }
         }

         if (sum <= 0.0) {
            return 0.0;
         } else {
            double take = Math.min(need, sum);
            double keep = 1.0 - take / sum;

            for (int ix = 0; ix < 10; ix++) {
               if (this.dropPresent[ix]) {
                  this.drop[ix] = this.drop[ix] * keep;
               }
            }

            return take;
         }
      }
   }

   private double fromPair(int a, int b, double need) {
      double sum = this.level[a] + this.level[b];
      if (!(need <= 0.0) && !(sum <= 0.0)) {
         double take = Math.min(need, sum);
         double keep = 1.0 - take / sum;
         this.level[a] = this.level[a] * keep;
         this.level[b] = this.level[b] * keep;
         return take;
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
         for (int i = 0; i < 10; i++) {
            Loadout.Slot slot = this.rack.loadout().slot(i);
            boolean tank = !slot.empty() && slot.type().kind() == StoreType.Kind.DROP_TANK;
            if (tank && !this.dropPresent[i]) {
               this.dropPresent[i] = true;
               this.drop[i] = slot.fuel();
               this.dropApplied[i] = slot.fuel();
            } else if (!tank && this.dropPresent[i]) {
               this.dropPresent[i] = false;
               this.drop[i] = 0.0;
            }
         }
      }
   }

   private void syncMass(boolean due) {
      boolean changed = false;

      for (int i = 0; i < 4; i++) {
         double now = this.level[i];
         if (now != this.applied[i]) {
            changed = true;
            if (due || !(Math.abs(now - this.applied[i]) < 2.0) || now <= 0.0 && this.applied[i] > 0.0) {
               boolean carried = this.world.carriedMass(this.mounts[i].carrier()).containsKey(this.elements[i]);
               if (now > 0.0) {
                  this.world
                     .putCarriedMass(
                        this.mounts[i].carrier(),
                        MassElement.box(this.elements[i], now, this.mounts[i].local(), this.mounts[i].axes(), this.specs.get(i).size())
                     );
               } else if (carried) {
                  this.world.removeCarriedMass(this.mounts[i].carrier(), this.elements[i]);
               }

               this.applied[i] = now;
               this.massUpdates++;
            }
         }
      }

      if (this.rack != null) {
         for (int ix = 0; ix < 10; ix++) {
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

         for (int i = 0; i < 4; i++) {
            BodyHandle carrier = this.mounts[i].carrier();
            if (this.world.containsBody(carrier.id()) && this.world.carriedMass(carrier).containsKey(this.elements[i])) {
               this.world.removeCarriedMass(carrier, this.elements[i]);
            }
         }
      }
   }
}
