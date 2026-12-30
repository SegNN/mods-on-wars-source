package com.flpv.face;

public final class DrinkTimeline {
   public static final float FINGER = 0.4F;
   public static final float CRACK = 1.0F;
   public static final float BACK = 1.32F;
   public static final float TO = 1.62F;
   public static final float AWAY = 4.3F;
   public static final float[] GULPS = new float[]{2.24F, 2.76F, 3.27F, 3.8F};
   public static final float CRUSH = 4.78F;
   public static final float END = 5.6F;
   public static final int TICKS = Math.round(112.0F);
   public static final int DONE_AT = Math.round(86.0F);

   private DrinkTimeline() {
   }

   public static float left(float var0) {
      float var1 = 1.0F / GULPS.length;
      float var2 = 1.0F;

      for (float var6 : GULPS) {
         var2 -= var1 * Math.min(1.0F, Math.max(0.0F, (var0 - var6 + 0.08F) / 0.34F));
      }

      return Math.max(0.0F, var2);
   }
}
