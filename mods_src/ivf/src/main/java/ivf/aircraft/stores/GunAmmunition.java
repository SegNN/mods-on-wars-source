package ivf.aircraft.stores;

import ivf.aircraft.AirframeMounts;
import ivf.physics.mass.MassElement;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;

public final class GunAmmunition implements PhysicsWorld.StepHook, AutoCloseable {
   public static final int CAPACITY = 250;
   public static final double ROUND = 0.837;
   public static final double LINK = 0.1;
   public static final Vec3 BOX = new Vec3(0.25, 0.35, 3.6);
   public static final Vec3 BOX_SIZE = new Vec3(0.5, 0.45, 1.0);
   public static final double MASS_QUANTUM = 5.0;
   public static final double MASS_PERIOD = 1.0;
   private final PhysicsWorld world;
   private final MountPoint mount;
   private final String element;
   private int rounds;
   private double applied;
   private double sinceSync;
   private boolean closed;

   public GunAmmunition(AirframeMounts airframe, String prefix, int rounds) {
      this.world = airframe.world();
      this.mount = MountPoint.of(airframe, BOX);
      this.element = prefix + "gun/ammunition";
      this.rounds = check(rounds);
      this.apply();
      this.world.addStepHook(this);
   }

   private static int check(int rounds) {
      if (rounds >= 0 && rounds <= 250) {
         return rounds;
      } else {
         throw new IllegalArgumentException("Rounds");
      }
   }

   public int rounds() {
      return this.rounds;
   }

   public double mass() {
      return this.rounds * 0.837 + 25.0;
   }

   public int fire(int count) {
      int spent = Math.max(0, Math.min(count, this.rounds));
      this.rounds -= spent;
      return spent;
   }

   public void reload(int count) {
      this.rounds = check(count);
      this.apply();
   }

   private void apply() {
      this.world.putCarriedMass(this.mount.carrier(), MassElement.box(this.element, this.mass(), this.mount.local(), this.mount.axes(), BOX_SIZE));
      this.applied = this.mass();
      this.sinceSync = 0.0;
   }

   @Override
   public void beforeStep(PhysicsWorld w) {
      if (!this.closed && this.applied != this.mass()) {
         this.sinceSync = this.sinceSync + w.config().fixedStep();
         if (this.applied - this.mass() >= 5.0 || this.sinceSync >= 1.0) {
            this.apply();
         }
      } else {
         this.sinceSync = 0.0;
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeStepHook(this);
         if (this.world.containsBody(this.mount.carrier().id()) && this.world.carriedMass(this.mount.carrier()).containsKey(this.element)) {
            this.world.removeCarriedMass(this.mount.carrier(), this.element);
         }
      }
   }
}
