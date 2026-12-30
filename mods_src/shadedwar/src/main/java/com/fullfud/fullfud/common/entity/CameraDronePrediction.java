package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.entity.drone.CameraDroneFlight;
import com.fullfud.fullfud.common.entity.drone.CameraGimbal;
import java.util.ArrayDeque;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class CameraDronePrediction {
   private static final int MAX_PENDING = 20;
   private static final int IDLE_TICKS = 3;
   private static final double SETTLE = 0.7;
   private static final double SNAP_DISTANCE = 4.0;
   private static final float SNAP_YAW = 45.0F;
   private final ArrayDeque<CameraDronePrediction.Sticks> pending = new ArrayDeque<>();
   private final ArrayDeque<CameraDronePrediction.Sticks> fresh = new ArrayDeque<>();
   private CameraDroneFlight flight;
   private Vec3 position = Vec3.ZERO;
   private Vec3 offset = Vec3.ZERO;
   private float yawOffset;
   private int ack;
   private int idleTicks;
   private boolean active;

   void queue(int sequence, CameraDroneControl control) {
      this.fresh.add(new CameraDronePrediction.Sticks(sequence, control));
      this.idleTicks = 0;
   }

   boolean tick(CameraDroneEntity drone) {
      if ((!this.fresh.isEmpty() || ++this.idleTicks <= 3) && drone.predictable() && this.pending.size() <= 20) {
         int serverAck = drone.controlAck();
         if (!this.active) {
            this.start(drone, serverAck);
         } else if (serverAck != this.ack) {
            this.rebase(drone, serverAck);
         }

         while (!this.fresh.isEmpty()) {
            CameraDronePrediction.Sticks sticks = this.fresh.poll();
            if (sticks.sequence() > this.ack) {
               this.step(drone, sticks.control());
               this.pending.add(sticks);
            }
         }

         this.offset = this.offset.scale(0.7);
         this.yawOffset *= 0.7F;
         this.show(drone);
         return true;
      } else {
         this.reset();
         return false;
      }
   }

   void reset() {
      this.active = false;
      this.pending.clear();
      this.fresh.clear();
      this.offset = Vec3.ZERO;
      this.yawOffset = 0.0F;
   }

   private void start(CameraDroneEntity drone, int serverAck) {
      this.flight = new CameraDroneFlight(0.0F);
      this.loadServerState(drone);
      this.offset = drone.position().subtract(this.position);
      this.yawOffset = Mth.wrapDegrees(drone.getYRot() - this.flight.yaw());
      this.ack = serverAck;
      this.active = true;
   }

   private void rebase(CameraDroneEntity drone, int serverAck) {
      while (!this.pending.isEmpty() && this.pending.peekFirst().sequence() <= serverAck) {
         this.pending.removeFirst();
      }

      Vec3 before = this.position;
      float yawBefore = this.flight.yaw();
      this.loadServerState(drone);

      for (CameraDronePrediction.Sticks sticks : this.pending) {
         this.step(drone, sticks.control());
      }

      this.offset = this.offset.add(before.subtract(this.position));
      this.yawOffset = this.yawOffset + Mth.wrapDegrees(yawBefore - this.flight.yaw());
      if (this.offset.length() > 4.0) {
         this.offset = Vec3.ZERO;
      }

      if (Math.abs(this.yawOffset) > 45.0F) {
         this.yawOffset = 0.0F;
      }

      this.ack = serverAck;
   }

   private void loadServerState(CameraDroneEntity drone) {
      this.position = drone.serverPosition();
      Vec3 velocity = drone.syncedVelocity();
      this.flight.setVelocity(velocity.x, velocity.y, velocity.z);
      this.flight.setYaw(drone.syncedYaw());
      this.flight.setYawRate(drone.syncedYawRate());
   }

   private void step(CameraDroneEntity drone, CameraDroneControl c) {
      CameraDroneFlight.Mode mode = drone.getFlightMode();
      CameraDroneFlight.Input input = drone.limitInput(
         new CameraDroneFlight.Input(c.forward(), c.right(), c.throttle(), c.yaw(), Double.MAX_VALUE), mode, 2, this.position, this.flight.yaw()
      );
      double[] motion = this.flight.step(input, mode);
      Vec3 wanted = new Vec3(motion[0], motion[1], motion[2]);
      Vec3 moved = drone.collide(this.position, wanted);
      this.flight
         .collided(
            Math.abs(moved.x - wanted.x) > 1.0E-4,
            Math.abs(moved.y - wanted.y) > 1.0E-4,
            Math.abs(moved.z - wanted.z) > 1.0E-4
         );
      this.position = this.position.add(moved);
   }

   private void show(CameraDroneEntity drone) {
      float before = drone.getYRot();
      drone.setPos(this.position.add(this.offset));
      drone.setYRot(before + Mth.wrapDegrees(this.flight.yaw() + this.yawOffset - before));
      drone.showPredicted(CameraGimbal.followPan(drone.getGimbalPan(), drone.getYRot() - before), this.flight.bodyPitch(), this.flight.bodyRoll());
   }

   private record Sticks(int sequence, CameraDroneControl control) {
   }
}
