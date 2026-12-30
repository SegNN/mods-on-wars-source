package com.fullfud.fullfud.client.sound;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class DroneSoundEffects {
   private static final double SPEED_OF_SOUND = 110.0;
   private static final double MAX_RADIAL_SPEED_RATIO = 0.35;
   private static final float MIN_DOPPLER_PITCH = 0.88F;
   private static final float MAX_DOPPLER_PITCH = 1.18F;

   private DroneSoundEffects() {
   }

   public static float computeDistanceGainHF(double distance, double maxAudibleDistance, DroneSoundEffects.SoundProfile profile) {
      if (maxAudibleDistance <= 0.0) {
         return 1.0F;
      } else {
         double hfStart = Math.max(12.0, maxAudibleDistance * profile.hfStartRatio);
         if (distance <= hfStart) {
            return 1.0F;
         } else if (distance >= maxAudibleDistance) {
            return profile.minDistanceGainHF;
         } else {
            double hfRange = maxAudibleDistance - hfStart;
            if (hfRange <= 0.0) {
               hfRange = 1.0;
            }

            double normalized = Mth.clamp((distance - hfStart) / hfRange, 0.0, 1.0);
            float airAbsorption = (float)Math.pow(normalized, profile.hfDistancePower);
            return Mth.lerp(airAbsorption, 1.0F, profile.minDistanceGainHF);
         }
      }
   }

   public static float computeDopplerPitch(Vec3 dronePos, Vec3 droneVelocity, Vec3 playerPos) {
      Vec3 toPlayer = playerPos.subtract(dronePos);
      double distance = toPlayer.length();
      if (distance < 0.01) {
         return 1.0F;
      } else {
         Vec3 dirToPlayer = toPlayer.scale(1.0 / distance);
         double radialVelocity = Mth.clamp(droneVelocity.dot(dirToPlayer), -38.5, 38.5);
         double denominator = 110.0 - radialVelocity;
         if (denominator <= 0.1) {
            return 1.18F;
         } else {
            float dopplerPitch = (float)(110.0 / denominator);
            return Mth.clamp(dopplerPitch, 0.88F, 1.18F);
         }
      }
   }

   public static float computeAltitudeGainHF(double droneY, double playerY, DroneSoundEffects.SoundProfile profile) {
      double altitudeDiff = Math.abs(droneY - playerY);
      if (altitudeDiff <= profile.altitudeThreshold) {
         return 1.0F;
      } else if (altitudeDiff >= profile.altitudeMax) {
         return profile.minAltitudeGainHF;
      } else {
         double normalized = (altitudeDiff - profile.altitudeThreshold) / (profile.altitudeMax - profile.altitudeThreshold);
         float altitudePenalty = (float)Math.pow(Mth.clamp(normalized, 0.0, 1.0), profile.altitudePower);
         return Mth.lerp(altitudePenalty, 1.0F, profile.minAltitudeGainHF);
      }
   }

   public static float computeCombinedGainHF(double distance, double droneY, double playerY, double maxAudibleDistance, DroneSoundEffects.SoundProfile profile) {
      float distanceGainHF = computeDistanceGainHF(distance, maxAudibleDistance, profile);
      float altitudeGainHF = computeAltitudeGainHF(droneY, playerY, profile);
      return distanceGainHF * altitudeGainHF;
   }

   public static float computeDistanceVolumeFactor(double distance, double maxAudibleDistance, DroneSoundEffects.SoundProfile profile) {
      if (maxAudibleDistance <= 0.0) {
         return 1.0F;
      } else {
         double nearField = Math.max(4.0, maxAudibleDistance * profile.nearFieldRatio);
         if (distance <= nearField) {
            return 1.0F;
         } else if (distance >= maxAudibleDistance) {
            return 0.0F;
         } else {
            double attenRange = maxAudibleDistance - nearField;
            if (attenRange <= 0.0) {
               attenRange = 1.0;
            }

            double normalized = Mth.clamp((distance - nearField) / attenRange, 0.0, 1.0);
            double rolloff = 1.0 / (1.0 + profile.rolloffScale * Math.pow(normalized, profile.rolloffPower));
            double edgeFade = 1.0 - Math.pow(normalized, 2.4);
            return (float)Mth.clamp(rolloff * edgeFade, 0.0, 1.0);
         }
      }
   }

   public static enum SoundProfile {
      FPV(0.035, 4.0, 1.2, 0.08, 0.12F, 0.75, 28.0, 140.0, 0.38F, 0.85),
      SHAHED(0.08, 2.6, 1.05, 0.18, 0.3F, 0.9, 80.0, 420.0, 0.6F, 0.65),
      SHAHED_238(0.05, 3.0, 1.15, 0.1, 0.18F, 0.85, 50.0, 380.0, 0.35F, 0.75),
      FP5_FLAMINGO(0.04, 3.2, 1.25, 0.08, 0.12F, 0.8, 40.0, 350.0, 0.22F, 0.7);

      private final double nearFieldRatio;
      private final double rolloffScale;
      private final double rolloffPower;
      private final double hfStartRatio;
      private final float minDistanceGainHF;
      private final double hfDistancePower;
      private final double altitudeThreshold;
      private final double altitudeMax;
      private final float minAltitudeGainHF;
      private final double altitudePower;

      private SoundProfile(
         double nearFieldRatio,
         double rolloffScale,
         double rolloffPower,
         double hfStartRatio,
         float minDistanceGainHF,
         double hfDistancePower,
         double altitudeThreshold,
         double altitudeMax,
         float minAltitudeGainHF,
         double altitudePower
      ) {
         this.nearFieldRatio = nearFieldRatio;
         this.rolloffScale = rolloffScale;
         this.rolloffPower = rolloffPower;
         this.hfStartRatio = hfStartRatio;
         this.minDistanceGainHF = minDistanceGainHF;
         this.hfDistancePower = hfDistancePower;
         this.altitudeThreshold = altitudeThreshold;
         this.altitudeMax = altitudeMax;
         this.minAltitudeGainHF = minAltitudeGainHF;
         this.altitudePower = altitudePower;
      }
   }
}
