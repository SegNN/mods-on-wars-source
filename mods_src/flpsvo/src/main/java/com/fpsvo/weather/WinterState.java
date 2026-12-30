package com.fpsvo.weather;

public enum WinterState {
   CLEAR("ясно, мороз", 0.0F),
   FLURRY("редкий снег", 0.25F),
   SNOW("снегопад", 0.65F),
   BLIZZARD("снежная буря", 1.0F);

   public final String ru;
   public final float strength;

   private WinterState(String var3, float var4) {
      this.ru = var3;
      this.strength = var4;
   }

   public boolean vanillaSnow() {
      return this == SNOW || this == BLIZZARD;
   }

   public static WinterState of(int var0) {
      WinterState[] var1 = values();
      return var1[Math.max(0, Math.min(var1.length - 1, var0))];
   }
}
