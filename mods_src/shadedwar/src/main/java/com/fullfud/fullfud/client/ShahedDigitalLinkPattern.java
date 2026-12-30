package com.fullfud.fullfud.client;

public final class ShahedDigitalLinkPattern {
   private ShahedDigitalLinkPattern() {
   }

   public static ShahedDigitalLinkPattern.State sample(float seconds, float quality) {
      int frame = (int)Math.floor(Math.max(0.0F, seconds) * 30.0 + 1.0E-4);
      int event = frame / 12;
      float loss = 1.0F - Math.max(0.0F, Math.min(1.0F, quality));
      int age = frame % 12 - (int)(random(event, 3) * 3.0F);
      int duration = 1 + Math.round(smooth(0.4F, 1.0F, loss) * 8.0F);
      boolean active = age >= 0 && age < duration && random(event, 17) < smooth(0.4F, 0.98F, loss) * 0.9F;
      float burst = active ? smooth(0.4F, 0.95F, loss) * (0.55F + random(event, 23) * 0.45F) : 0.0F;
      boolean freeze = active && age < 1 + Math.round(loss * 6.0F) && random(event, 41) < smooth(0.62F, 0.98F, loss) * 0.8F;
      return new ShahedDigitalLinkPattern.State(event, freeze, burst);
   }

   private static float smooth(float edge0, float edge1, float value) {
      float x = Math.max(0.0F, Math.min(1.0F, (value - edge0) / (edge1 - edge0)));
      return x * x * (3.0F - 2.0F * x);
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

   public record State(int event, boolean freezeFrame, float burstStrength) {
      public boolean active() {
         return this.burstStrength > 0.0F;
      }
   }
}
