package com.fullfud.fullfud.common.entity.drone;

public record DroneAirframe(
   float wheelbaseMm,
   float bodyLengthMm,
   float staticThrustGrams,
   float motorFullAmps,
   float avionicsAmps,
   float spoolSeconds,
   float frontCdA,
   float sideCdA,
   float topCdA,
   DroneAirframe.Payload payload
) {
   public record Payload(float grams, float lengthM, float radiusM, float forwardM, float upM, float frontCdA, float sideCdA, float topCdA, float swing) {
      public static final DroneAirframe.Payload NONE = new DroneAirframe.Payload(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
   }
}
