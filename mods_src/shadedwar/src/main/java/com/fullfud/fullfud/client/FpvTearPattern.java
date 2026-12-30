package com.fullfud.fullfud.client;

public final class FpvTearPattern {
   private FpvTearPattern() {
   }

   public static FpvTearPattern.State sample(float seconds, float quality) {
      int frame = (int)Math.floor(Math.max(0.0F, seconds) * 30.0 + 1.0E-4);
      int event = frame / 24;
      int start = (int)(random(event, 7) * 5.0F);
      int age = frame % 24 - start;
      float loss = 1.0F - Math.max(0.0F, Math.min(1.0F, quality));
      float damage = loss * loss * (3.0F - 2.0F * loss);
      int duration = 6 + Math.round(damage * (4.0F + random(event, 31) * 8.0F));
      float activation = Math.max(0.0F, Math.min(1.0F, (damage - random(event, 17) * 0.8F - 0.02F) * 3.0F));
      float strength = activation * activation * (3.0F - 2.0F * activation);
      boolean active = age >= 0 && age < duration && strength > 0.015F;
      return new FpvTearPattern.State(event, Math.max(0, age), duration, active ? strength : 0.0F);
   }

   private static float random(int event, int salt) {
      int value = event * -1640531527 + salt * -2048144789;
      value ^= value >>> 16;
      value *= 2146121005;
      value ^= value >>> 15;
      value *= -2073254261;
      value ^= value >>> 16;
      return (value >>> 8) * 5.9604645E-8F;
   }

   public record State(int event, int ageFrames, int durationFrames, float strength) {
      public boolean active() {
         return this.strength > 0.0F;
      }
   }
}
