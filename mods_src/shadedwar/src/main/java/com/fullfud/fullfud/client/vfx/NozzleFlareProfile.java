package com.fullfud.fullfud.client.vfx;

import net.minecraft.util.Mth;

public final class NozzleFlareProfile {
   public static final float BOOSTER_NEAR_SIZE = 0.9F;
   public static final float BOOSTER_FAR_SIZE = 24.0F;
   public static final float BOOSTER_GROWTH = 0.045F;
   public static final float JET_NEAR_SIZE = 0.45F;
   public static final float JET_FAR_SIZE = 12.0F;
   public static final float JET_GROWTH = 0.018F;
   public static final float NEAR_FADE_FULL = 1.25F;
   public static final float NEAR_FADE_ZERO = 0.35F;
   public static final float MAX_CAMERA_OFFSET = 2.2F;
   public static final float BOOSTER_BLEND_RATE = 0.16F;

   private NozzleFlareProfile() {
   }

   public static float nearSize(float boosterBlend) {
      return lerp(0.45F, 0.9F, boosterBlend);
   }

   public static float farSize(float boosterBlend) {
      return lerp(12.0F, 24.0F, boosterBlend);
   }

   public static float growthPerBlock(float boosterBlend) {
      return lerp(0.018F, 0.045F, boosterBlend);
   }

   public static float sizeForDistance(float distance, float boosterBlend) {
      if (Float.isFinite(distance) && !(distance <= 0.0F)) {
         float near = nearSize(boosterBlend);
         float span = Math.max(1.0E-4F, farSize(boosterBlend) - near);
         return farSize(boosterBlend) - span * (float)Math.exp(-distance * growthPerBlock(boosterBlend) / span);
      } else {
         return nearSize(boosterBlend);
      }
   }

   public static float cameraOffset(float size) {
      return !Float.isFinite(size) ? 0.0F : Mth.clamp(0.55F + Math.max(0.0F, size) * 0.42F, 0.0F, 2.2F);
   }

   public static float nearFade(float distance) {
      if (!Float.isFinite(distance) || distance <= 0.35F) {
         return 0.0F;
      } else if (distance >= 1.25F) {
         return 1.0F;
      } else {
         float t = (distance - 0.35F) / 0.9F;
         return t * t * (3.0F - 2.0F * t);
      }
   }

   public static float alphaFor(float distance, float distanceFade, float boosterBlend) {
      float peak = lerp(0.5F, 0.9F, boosterBlend);
      float fade = Mth.clamp(distanceFade, 0.0F, 1.0F) * nearFade(distance);
      return peak * fade;
   }

   public static float greenFor(float boosterBlend) {
      return lerp(0.52F, 0.72F, boosterBlend);
   }

   public static float blueFor(float boosterBlend) {
      return lerp(0.2F, 0.35F, boosterBlend);
   }

   public static float advanceBoosterBlend(float current, boolean booster) {
      if (!Float.isFinite(current)) {
         return booster ? 1.0F : 0.0F;
      } else {
         float target = booster ? 1.0F : 0.0F;
         return Mth.clamp(current + (target - current) * 0.16F, 0.0F, 1.0F);
      }
   }

   private static float lerp(float from, float to, float t) {
      return from + (to - from) * Mth.clamp(t, 0.0F, 1.0F);
   }
}
