package ivf.forge.aircraft.f16;

import ivf.aircraft.escape.AcesIIEjection;
import ivf.aircraft.escape.K36Ejection;
import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.world.entity.player.Player;

final class F16Ejection {
   static final int CATAPULT_DELAY = 7;
   private static final DoubleUnaryOperator AIR = K36Ejection.air(63.0);
   private final F16Entity entity;
   private int countdown = -1;
   private Player pilot;

   F16Ejection(F16Entity entity) {
      this.entity = entity;
   }

   void pull(Player person) {
      if (!this.entity.level().isClientSide && this.entity.ejection() == 0 && person.getVehicle() == this.entity && person.getUUID().equals(this.entity.pilotId())
         )
       {
         if (!Preflight.seatPinned(this.entity, person)) {
            this.pilot = person;
            this.countdown = 7;
            this.entity.ejection(1);
            this.entity.jettison("canopy");
            PhysicsWorld world = VehicleWorld.get(this.entity.level()).physics();
            BodyHandle root = this.entity.assembly().fuselage();
            if (world.containsBody(root.id())) {
               Su25Debris.f16Canopy(this.entity, world.state(root));
            }

            F16Assembly.LOG.info("F16 {} ejection: handle pulled by {}, canopy jettisoned", this.entity.physicsId(), person.getGameProfile().getName());
         }
      }
   }

   void tick() {
      if (this.countdown >= 0) {
         if (--this.countdown <= 0) {
            this.countdown = -1;
            Player person = this.pilot;
            this.pilot = null;
            if (person != null && person.getVehicle() == this.entity && person.isAlive()) {
               BodyState root = this.entity.assembly().fuselagePose();
               Vec3 seat = root.worldPoint(F16Points.SEAT);
               Vec3 v = root.linearVelocity().add(root.angularVelocity().cross(seat.subtract(root.centerOfMass())));
               Vec3 rails = root.rotation().rotate(AcesIIEjection.railAxis());
               this.entity.ejection(2);
               AcesIIEjection flight = new AcesIIEjection(
                  seat.add(rails.multiply(0.95)), v, rails.multiply(AcesIIEjection.RAIL_EXIT_SPEED), root.rotation(), 63.0, AIR
               );
               Su25Ejection e = Su25Ejection.launchedAcesII(person, this.entity, flight);
               F16Assembly.LOG
                  .info(
                     "F16 {} ejection: seat fired at {} m/s, mode {} {}",
                     new Object[]{this.entity.physicsId(), Math.round(v.length()), flight.mode(), e == null ? "(refused)" : ""}
                  );
            }
         }
      }
   }
}
