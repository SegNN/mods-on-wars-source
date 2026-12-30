package com.fullfud.fullfud.common.entity;

import net.minecraft.world.phys.Vec3;

public final class ClientFlightSmoothing {
   public static final double MAX_LEAD_TICKS = 4.0;
   private static final double CORRECTION_GAIN = 0.25;

   private ClientFlightSmoothing() {
   }

   public static Vec3 advance(Vec3 current, Vec3 latestServer, Vec3 velocity, boolean receivedPacket) {
      if (current != null && latestServer != null && velocity != null) {
         double speedSq = velocity.lengthSqr();
         if (Double.isFinite(speedSq) && !(speedSq <= 1.0E-6) && !(speedSq >= 100.0)) {
            Vec3 relative = current.subtract(latestServer);
            double lead = relative.dot(velocity) / speedSq;
            double lateralSq = relative.subtract(velocity.scale(lead)).lengthSqr();
            boolean onFlightPath = lateralSq <= Math.max(0.04, Math.min(0.25, speedSq * 0.01));
            if (onFlightPath && lead > 4.25) {
               return current;
            } else {
               Vec3 desired = lead < -0.35 ? latestServer : latestServer.add(velocity.scale(Math.min(4.0, Math.max(0.0, lead) + 1.0)));
               if (onFlightPath && lead >= -1.25) {
                  return desired;
               } else {
                  Vec3 inertial = current.add(velocity);
                  Vec3 correction = desired.subtract(inertial);
                  if (correction.lengthSqr() > Math.max(4.0, speedSq * 4.0)) {
                     return receivedPacket ? latestServer : current;
                  } else {
                     return inertial.add(correction.scale(0.25));
                  }
               }
            }
         } else {
            return receivedPacket ? latestServer : current;
         }
      } else {
         return current;
      }
   }

   public static Vec3 packetVelocity(Vec3 displacement, Vec3 previousVelocity) {
      if (displacement == null) {
         return Vec3.ZERO;
      } else {
         double distanceSq = displacement.lengthSqr();
         if (Double.isFinite(distanceSq) && !(distanceSq <= 1.0E-6)) {
            if (previousVelocity != null) {
               double previousSq = previousVelocity.lengthSqr();
               if (previousSq > 1.0E-6 && previousSq < 100.0 && displacement.dot(previousVelocity) > 0.0) {
                  double ratio = Math.sqrt(distanceSq / previousSq);
                  if (ratio >= 1.85 && ratio <= 5.5) {
                     int samples = Math.max(2, Math.min(5, (int)Math.round(ratio)));
                     return displacement.scale(1.0 / samples);
                  }
               }
            }

            return distanceSq < 100.0 ? displacement : Vec3.ZERO;
         } else {
            return Vec3.ZERO;
         }
      }
   }
}
