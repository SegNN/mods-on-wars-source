package ivf.forge.vehicle;

import ivf.forge.ForgeCollisionScene;
import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Arrays;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

final class VehiclePush {
   static final double FORCE = 600.0;
   static final double MAX_MASS = 6000.0;
   static final double REACH = 0.4;
   static final int HOLD_TICKS = 5;
   static final int SLOTS = 4;
   private final int[] ids = new int[4];
   private final long[] ticks = new long[4];
   private final double[] dx = new double[4];
   private final double[] dz = new double[4];
   private final double[] px = new double[4];
   private final double[] py = new double[4];
   private final double[] pz = new double[4];
   static final double SHOVE_MAX_MASS = 8000.0;
   static final double SHOVE_REACH = 4.5;
   static final double SHOVE_STILL = 1.0;
   static final double SHOVE_DV = 2.2;
   static final double SHOVE_LIFT = 2.0;
   static final int SHOVE_COOLDOWN = 50;
   static final int SHOVE_ROLL_STEPS = 120;
   private long shoveAt = -4611686018427387904L;

   VehiclePush() {
      Arrays.fill(this.ticks, -4611686018427387904L);
   }

   static boolean pushable(HumveeEntity vehicle) {
      return vehicle.variant().curbMass() <= 6000.0 && vehicle.getControllingPassenger() == null && !vehicle.isOverturned();
   }

   void lean(HumveeEntity vehicle, ServerPlayer player, float x, float z) {
      if (player.isAlive() && !player.isSpectator() && !player.isPassenger() && player.level() == vehicle.level()) {
         double length = Math.hypot(x, z);
         if (length > 0.5 && length < 1.01) {
            if (pushable(vehicle) && ForgeCollisionScene.touching(player, vehicle, 0.4)) {
               long now = vehicle.level().getGameTime();
               int slot = -1;
               int oldest = 0;

               for (int i = 0; i < 4; i++) {
                  if (this.ids[i] == player.getId() && this.ticks[i] >= now - 5L) {
                     slot = i;
                     break;
                  }

                  if (this.ticks[i] < this.ticks[oldest]) {
                     oldest = i;
                  }
               }

               if (slot < 0) {
                  slot = oldest;
               }

               this.ids[slot] = player.getId();
               this.ticks[slot] = now;
               this.dx[slot] = x / length;
               this.dz[slot] = z / length;
               this.px[slot] = player.getX() + this.dx[slot] * 0.3;
               this.py[slot] = player.getY() + 0.9;
               this.pz[slot] = player.getZ() + this.dz[slot] * 0.3;
            }
         }
      }
   }

   void tick(HumveeEntity vehicle) {
      long now = vehicle.level().getGameTime();
      int n = 0;
      double fx = 0.0;
      double fz = 0.0;
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (int i = 0; i < 4; i++) {
         if (this.ticks[i] >= now - 5L) {
            n++;
            fx += this.dx[i];
            fz += this.dz[i];
            x += this.px[i];
            y += this.py[i];
            z += this.pz[i];
         }
      }

      if (n != 0 && pushable(vehicle)) {
         vehicle.rig().push(fx * 600.0, fz * 600.0, x / n, y / n, z / n, 7);
      }
   }

   static boolean shovable(HumveeEntity vehicle) {
      return vehicle.variant().curbMass() <= 8000.0 && vehicle.getControllingPassenger() == null && !vehicle.isOverturned();
   }

   boolean shove(HumveeEntity vehicle, ServerPlayer player, float x, float z) {
      if (player.isAlive() && !player.isSpectator() && !player.isPassenger() && player.level() == vehicle.level()) {
         double length = Math.hypot(x, z);
         if (!(length > 0.5) || !(length < 1.01)) {
            return false;
         } else if (shovable(vehicle) && !(vehicle.getBoundingBox().distanceToSqr(player.getEyePosition()) > 20.25)) {
            long now = vehicle.level().getGameTime();
            if (now - this.shoveAt < 50L && now >= this.shoveAt) {
               return false;
            } else {
               VehicleWorld world = VehicleWorld.get(vehicle.level());
               if (world.clientDriven(vehicle)) {
                  return false;
               } else {
                  HumveeRig rig = vehicle.rig();
                  BodyHandle chassis = rig.car().chassis();
                  PhysicsWorld physics = world.physics();
                  BodyState hull = physics.state(chassis);
                  if (hull.linearVelocity().length() > 1.0) {
                     return false;
                  } else {
                     double mass = vehicle.variant().curbMass();

                     try {
                        double aggregate = physics.aggregateMass(chassis).mass();
                        if (aggregate > 0.0 && Double.isFinite(aggregate)) {
                           mass = Math.min(mass, aggregate);
                        }
                     } catch (RuntimeException var23) {
                     }

                     double ux = x / length;
                     double uz = z / length;
                     Vec3 at = hull.centerOfMass();

                     try {
                        physics.activate(rig.bodies());
                        physics.addImpulse(chassis, new Vec3(ux * mass * 2.2, mass * 2.0, uz * mass * 2.2), at);
                     } catch (RuntimeException var22) {
                        return false;
                     }

                     rig.push(ux * 600.0 * 2.0, uz * 600.0 * 2.0, at.x(), at.y(), at.z(), 120);
                     this.shoveAt = now;
                     player.swing(InteractionHand.MAIN_HAND, true);
                     return true;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
