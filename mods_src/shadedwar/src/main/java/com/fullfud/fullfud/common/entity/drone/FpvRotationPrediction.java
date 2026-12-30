package com.fullfud.fullfud.common.entity.drone;

import com.fullfud.fullfud.core.network.packet.FpvControlPacket;
import java.util.ArrayDeque;
import org.joml.Quaternionf;

public final class FpvRotationPrediction {
   private static final int MAX_PENDING = 64;
   private final ArrayDeque<FpvRotationPrediction.Pending> pending = new ArrayDeque<>();
   private int acknowledged = -1;

   public void predict(FpvControlPacket input, Quaternionf rotation, DronePhysics physics) {
      if (this.pending.size() == 64) {
         this.pending.removeFirst();
      }

      this.pending.addLast(new FpvRotationPrediction.Pending(input, physics.getRotationState()));
      physics.setOrientation(rotation);
      apply(input, physics);
      rotation.set(physics.getOrientation()).normalize();
   }

   public boolean reconcile(Quaternionf serverRotation, int serverAck, Quaternionf rotation, DronePhysics physics) {
      if (serverAck <= this.acknowledged) {
         return false;
      } else {
         this.acknowledged = serverAck;

         while (!this.pending.isEmpty() && this.pending.peekFirst().input().sequence() <= serverAck) {
            this.pending.removeFirst();
         }

         physics.setOrientation(serverRotation);
         if (!this.pending.isEmpty()) {
            physics.setRotationState(this.pending.peekFirst().rates());
         }

         for (FpvRotationPrediction.Pending entry : this.pending) {
            apply(entry.input(), physics);
         }

         rotation.set(physics.getOrientation()).normalize();
         return true;
      }
   }

   private static void apply(FpvControlPacket input, DronePhysics physics) {
      physics.setControlRates(
         input.rollRate(),
         input.rollSuper(),
         input.rollExpo(),
         input.pitchRate(),
         input.pitchSuper(),
         input.pitchExpo(),
         input.yawRate(),
         input.yawSuper(),
         input.yawExpo()
      );
      physics.setCommandThrottle(input.throttle());
      physics.applyRotationInput(input.rollInput(), input.pitchInput(), input.yawInput(), input.mousePitchDelta(), input.mouseRollDelta(), 0.05F);
   }

   public void reset() {
      this.pending.clear();
      this.acknowledged = -1;
   }

   public int pendingCount() {
      return this.pending.size();
   }

   private record Pending(FpvControlPacket input, float[] rates) {
   }
}
