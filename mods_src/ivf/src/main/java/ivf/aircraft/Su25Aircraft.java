package ivf.aircraft;

import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.fuel.Su25FuelSystem;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.gear.Su25Gear;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreAerodynamics;
import ivf.aircraft.stores.StoreRack;
import ivf.physics.body.BodyHandle;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;

public final class Su25Aircraft implements AutoCloseable {
   private final PhysicsWorld world;
   private final String id;
   private final double seaLevelY;
   private final Su25Airframe airframe;
   private final StoreRack rack;
   private final Su25FuelSystem fuel;
   private final LandingGear gear;
   private final List<BodyHandle> bodies;
   private boolean closed;

   public Su25Aircraft(
      PhysicsWorld world,
      String id,
      Vec3 position,
      Quat rotation,
      Vec3 velocity,
      Vec3 angularVelocity,
      Loadout loadout,
      double fuelFraction,
      double seaLevelY,
      DoubleSupplier ground
   ) {
      this.world = Objects.requireNonNull(world);
      this.id = Objects.requireNonNull(id);
      this.seaLevelY = seaLevelY;
      Su25Aircraft.Feed feed = new Su25Aircraft.Feed();
      Su25Airframe.Options options = Su25Airframe.Options.defaults(id).withFuel(feed).withSeaLevel(seaLevelY).unsealed();
      if (ground != null) {
         options = options.withGround(ground);
      }

      this.airframe = new Su25Airframe(world, position, rotation, velocity, angularVelocity, options);
      StoreRack r = null;
      Su25FuelSystem f = null;
      LandingGear g = null;

      try {
         r = new StoreRack(this.airframe, loadout, id + "/", StoreAerodynamics.isa(seaLevelY));
         f = new Su25FuelSystem(this.airframe, r, id + "/", fuelFraction);
         feed.target = f;
         g = LandingGear.install(this.airframe, id, Su25Gear.legs());
      } catch (Error | RuntimeException var19) {
         if (g != null) {
            g.close();
         }

         if (f != null) {
            f.close();
         }

         if (r != null) {
            r.close();
         }

         this.airframe.close();
         throw var19;
      }

      this.rack = r;
      this.fuel = f;
      this.gear = g;
      ArrayList<BodyHandle> all = new ArrayList<>(this.airframe.bodies());
      all.addAll(this.gear.bodies());
      this.bodies = List.copyOf(all);
      this.airframe.seal(this.gear.bodies());
   }

   public void beforeStep(Su25Controls controls) {
      if (!this.closed) {
         if (!controls.equals(this.airframe.controls())) {
            this.world.activate(this.bodies);
         }

         this.airframe.setControls(controls);
         this.gear.controls(controls);
         this.gear.airDensity(Atmosphere.density(this.airframe.altitude()));
         this.gear.beforeStep();
         boolean gearDown = this.gear.phase() == LandingGear.Phase.DOWN;

         for (BodyHandle b : this.bodies) {
            if (this.world.containsBody(b.id())) {
               this.world.setContinuousCollision(b, this.world.clearAir(b) || gearDown && this.gear.bodies().contains(b));
            }
         }
      }
   }

   public PhysicsWorld world() {
      return this.world;
   }

   public String id() {
      return this.id;
   }

   public double seaLevelY() {
      return this.seaLevelY;
   }

   public Su25Airframe airframe() {
      return this.airframe;
   }

   public StoreRack rack() {
      return this.rack;
   }

   public Su25FuelSystem fuel() {
      return this.fuel;
   }

   public LandingGear gear() {
      return this.gear;
   }

   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   public double totalMass() {
      double m = this.airframe.totalMass();

      for (BodyHandle b : this.gear.bodies()) {
         m += this.world.aggregateMass(b).mass();
      }

      return m;
   }

   public Vec3 centerOfMass() {
      double m = 0.0;
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (BodyHandle b : this.bodies) {
         MassProperties mass = this.world.aggregateMass(b);
         Vec3 c = this.world.state(b).worldPoint(mass.center());
         m += mass.mass();
         x += mass.mass() * c.x();
         y += mass.mass() * c.y();
         z += mass.mass() * c.z();
      }

      return new Vec3(x / m, y / m, z / m);
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.gear.close();
         this.fuel.close();
         this.rack.close();
         this.airframe.close();
      }
   }

   private static final class Feed implements FuelFeed {
      volatile FuelFeed target;

      @Override
      public double draw(int engine, double kilograms) {
         FuelFeed t = this.target;
         return t == null ? 0.0 : t.draw(engine, kilograms);
      }
   }
}
