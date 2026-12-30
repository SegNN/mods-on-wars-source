package com.fullfud.fullfud.client.sound;

public final class MissileAcoustics {
   public static final double NEAR_FIELD_BLOCKS = 6.0;
   public static final double DIRECTIVITY_BLEND_BLOCKS = 15.0;
   public static final float SPOOL_UP_SECONDS = 1.6F;
   public static final float RUN_DOWN_SECONDS = 3.0F;
   public static final float RUN_DOWN_PITCH = 0.55F;

   private MissileAcoustics() {
   }

   public static float directivity(MissileAcoustics.Layer layer, double cosTheta) {
      double cos = Math.max(-1.0, Math.min(1.0, Double.isFinite(cosTheta) ? cosTheta : 1.0));
      double degrees = Math.toDegrees(Math.acos(cos));

      return switch (layer) {
         case INLET -> (float)(0.15 + 0.85 * Math.pow((1.0 + cos) / 2.0, 1.6));
         case EXHAUST -> (float)(0.3 + 0.7 * gaussian(degrees, 140.0, 40.0));
         case BOOSTER -> (float)(0.35 + 0.65 * gaussian(degrees, 130.0, 45.0));
         case AIRFRAME -> 1.0F;
      };
   }

   public static float directivity(MissileAcoustics.Layer layer, double cosTheta, double distance) {
      float pattern = directivity(layer, cosTheta);
      double w = Math.max(0.0, Math.min(1.0, (distance - 6.0) / 9.0));
      return (float)(1.0 + (pattern - 1.0) * w);
   }

   public static float distanceGain(MissileAcoustics.Layer layer, double distance, double maxDistance) {
      return SoundPropagation.distanceGain(distance, layer.referenceBlocks, layer.rolloffExponent, maxDistance);
   }

   public static float gainHF(MissileAcoustics.Layer layer, double distance) {
      return SoundPropagation.airAbsorptionGainHF(distance, layer.absorptionDbPerBlock, layer.minGainHF);
   }

   public static float stepSpool(float spool, boolean running) {
      return running ? Math.min(1.0F, spool + (1.0F - spool) * (1.0F - (float)Math.exp(-0.09374999860301617)) + 0.004F) : Math.max(0.0F, spool - 0.016666668F);
   }

   public static float enginePitch(float spool) {
      float s = Math.max(0.0F, Math.min(1.0F, spool));
      return 0.55F + 0.45F * s;
   }

   public static float engineLevel(MissileAcoustics.Layer layer, float spool) {
      float s = Math.max(0.0F, Math.min(1.0F, spool));
      return (float)Math.pow(s, layer == MissileAcoustics.Layer.INLET ? 2.0 : 1.5);
   }

   public static float airframeLevel(double speedBlocksPerTick) {
      return !(speedBlocksPerTick > 0.0) ? 0.0F : (float)Math.min(1.0, Math.pow(speedBlocksPerTick / 3.0, 3.0));
   }

   private static double gaussian(double x, double centre, double width) {
      double u = (x - centre) / width;
      return Math.exp(-u * u);
   }

   public static enum Layer {
      BOOSTER(48.0, 0.9, 0.03, 0.25F),
      INLET(28.0, 0.9, 0.06, 0.12F),
      EXHAUST(28.0, 0.9, 0.025, 0.3F),
      AIRFRAME(4.0, 1.0, 0.04, 0.3F);

      public final double referenceBlocks;
      public final double rolloffExponent;
      public final double absorptionDbPerBlock;
      public final float minGainHF;

      private Layer(double referenceBlocks, double rolloffExponent, double absorptionDbPerBlock, float minGainHF) {
         this.referenceBlocks = referenceBlocks;
         this.rolloffExponent = rolloffExponent;
         this.absorptionDbPerBlock = absorptionDbPerBlock;
         this.minGainHF = minGainHF;
      }
   }
}
