package ivf.aircraft.f16;

import ivf.aircraft.FuelFeed;
import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.gear.LandingGear;
import ivf.physics.body.BodyHandle;
import ivf.physics.mass.MassElement;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;

public final class F16Aircraft implements AutoCloseable {
   public static final double EMPTY = 8573.0;
   public static final double OPERATING_EMPTY = 8803.0;
   public static final double INTERNAL_FUEL = 3175.0;
   public static final double MAX = 19187.0;
   public static final double CLEAN_FULL = 11978.0;
   public static final double IDLE_SPOOL = 0.68;
   public static final double ROUND = 0.255;
   public static final double ROUNDS = 130.305;
   private static final Vec3 DRUM = new Vec3(0.0, 2.3, 2.4);
   private final PhysicsWorld world;
   private final String id;
   private final double seaLevelY;
   private final F16Airframe airframe;
   private final LandingGear gear;
   private final List<BodyHandle> bodies;
   private final F16StoreRack rack;
   private final F16FuelSystem fuel;
   private int gunRounds = 511;
   private double gunApplied = -1.0;
   private F16Controls controls = F16Controls.PARKED;
   private boolean closed;

   public F16Aircraft(
      PhysicsWorld world,
      String id,
      Vec3 position,
      Quat rotation,
      Vec3 velocity,
      Vec3 angularVelocity,
      double fuel,
      boolean stores,
      double seaLevelY,
      DoubleSupplier ground
   ) {
      this(world, id, position, rotation, velocity, angularVelocity, fuel, stores ? F16Loadout.standard() : new F16Loadout(), seaLevelY, ground);
   }

   public F16Aircraft(
      PhysicsWorld world,
      String id,
      Vec3 position,
      Quat rotation,
      Vec3 velocity,
      Vec3 angularVelocity,
      double fuel,
      F16Loadout loadout,
      double seaLevelY,
      DoubleSupplier ground
   ) {
      this.world = Objects.requireNonNull(world);
      this.id = Objects.requireNonNull(id);
      this.seaLevelY = seaLevelY;
      F16Aircraft.FeedRelay feed = new F16Aircraft.FeedRelay();
      F16Airframe.Options options = F16Airframe.Options.defaults(id).withSeaLevel(seaLevelY).withFuel(feed).withPilot(true).unsealed();
      if (ground != null) {
         options = options.withGround(ground);
      }

      this.airframe = new F16Airframe(world, position, rotation, velocity, angularVelocity, options);
      LandingGear g = null;
      F16StoreRack r = null;
      F16FuelSystem f = null;

      try {
         r = new F16StoreRack(this.airframe, Objects.requireNonNull(loadout), id + "/", seaLevelY);
         f = new F16FuelSystem(this.airframe, r, id + "/", Math.max(0.0, Math.min(3175.0, fuel)));
         feed.target = f;
         g = LandingGear.install(this.airframe, id, F16Gear.legs());
         g.steeringLaw(F16Gear::steeringAngle).differentialBrakes(false).airspeedScale(4.0).preloadOnGround(true);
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

      this.gear = g;
      this.rack = r;
      this.fuel = f;
      this.updateRounds(true);
      ArrayList<BodyHandle> all = new ArrayList<>(this.airframe.bodies());
      all.addAll(this.gear.bodies());
      this.bodies = List.copyOf(all);
      this.airframe.seal(this.gear.bodies());
   }

   public void beforeStep(F16Controls c) {
      if (!this.closed) {
         if (!c.equals(this.controls)) {
            this.world.activate(this.bodies);
         }

         this.controls = c;
         this.airframe.setControls(c);
         this.gear.controls(c.gearDown(), c.wheelBrakes(), c.pedals());
         this.gear.nwsEngaged(c.nwsEngaged());
         this.gear.airDensity(Atmosphere.density(this.airframe.altitude()));
         this.gear.beforeStep();
         this.airframe.setWeightOnWheels(this.gear.weightOnWheels());
         this.updateRounds(false);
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

   public F16Airframe airframe() {
      return this.airframe;
   }

   public F16Controls controls() {
      return this.controls;
   }

   public LandingGear gear() {
      return this.gear;
   }

   public BodyHandle body(F16Part part) {
      return this.airframe.body(part);
   }

   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   public double fuel() {
      return this.fuel.internal();
   }

   public void setFuel(double kilograms) {
      this.fuel.setInternal(kilograms);
   }

   public F16FuelSystem fuelSystem() {
      return this.fuel;
   }

   public F16StoreRack rack() {
      return this.rack;
   }

   public F16Loadout loadout() {
      return this.rack.loadout();
   }

   public int gunRounds() {
      return this.gunRounds;
   }

   public int fireGun(int n) {
      int spent = Math.max(0, Math.min(n, this.gunRounds));
      this.gunRounds -= spent;
      return spent;
   }

   public void setGunRounds(int n) {
      this.gunRounds = Math.max(0, Math.min(511, n));
      this.updateRounds(true);
   }

   private void updateRounds(boolean now) {
      double m = this.gunRounds * 0.255;
      if (now || !(Math.abs(m - this.gunApplied) < 5.0) || m == 0.0 && this.gunApplied > 0.0) {
         BodyHandle fuselage = this.airframe.body(F16Part.FUSELAGE);
         if (this.world.containsBody(fuselage.id())) {
            if (m > 0.0) {
               this.world.putCarriedMass(fuselage, MassElement.box("rounds", m, DRUM, Quat.IDENTITY, new Vec3(0.6, 0.6, 0.6)));
            } else if (this.world.carriedMass(fuselage).containsKey("rounds")) {
               this.world.removeCarriedMass(fuselage, "rounds");
            }

            this.gunApplied = m;
         }
      }
   }

   public double totalMass() {
      double m = 0.0;

      for (BodyHandle b : this.bodies) {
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

   public static Quat groundAttitude(double heading) {
      Vec3 main = F16Gear.MAIN_LEFT.wheel();
      Vec3 nose = F16Gear.NOSE.wheel();
      double drop = main.y() - F16Gear.MAIN_LEFT.wheelRadius() - (nose.y() - F16Gear.NOSE.wheelRadius());
      double pitch = Math.atan2(drop, nose.z() - main.z());
      return Quat.axisAngle(Vec3.Y, heading).multiply(Quat.axisAngle(Vec3.X, -pitch));
   }

   public static double groundHeight() {
      Quat q = groundAttitude(0.0);
      Vec3 main = F16Gear.MAIN_LEFT.wheel();
      return -q.rotate(main).y() + F16Gear.MAIN_LEFT.wheelRadius();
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

   private static final class FeedRelay implements FuelFeed {
      FuelFeed target;

      @Override
      public double draw(int engine, double kg) {
         return this.target == null ? 0.0 : this.target.draw(engine, kg);
      }
   }
}
