package com.flpv.optics.client;

final class OpticReticle {
   static final float SHEET_WIDTH = 1920.0F;
   static final float SHEET_HEIGHT = 1080.0F;
   static final int BLACK = -16777216;
   static final int RED = -65536;
   static final int ORANGE = -35072;
   static final OpticReticle.Aperture RANGEFINDER_APERTURE = new OpticReticle.Aperture(960.0F, 573.5F, 580.0F);
   static final OpticReticle.Aperture BINOCULARS_APERTURE = new OpticReticle.Aperture(960.0F, 570.0F, 563.75F);
   static final float RANGEFINDER_CROSS_X = 960.0F;
   static final float RANGEFINDER_CROSS_Y = 485.0F;
   static final float BINOCULARS_CENTER_X = 960.0F;
   static final float BINOCULARS_CENTER_Y = 540.0F;
   static final double UNIT_DEGREES = 2.0;
   private static final float[] INNER = new float[]{237.0F, 195.0F, 150.0F, 105.0F, 73.0F, 41.0F};
   private static final float[] TOP = new float[]{572.0F, 614.0F, 686.0F, 763.0F, 808.0F, 853.0F};
   private static final String[] RANGE = new String[]{"1", "1.5", "2", "3", "4", "5"};
   private static final float[] DOTS = new float[]{587.0F, 621.0F, 695.0F, 783.0F, 820.0F, 859.0F};
   private static final float BAR = 109.0F;
   private static final float HOOK = 23.0F;
   private static final float THICK = 3.0F;
   private static final float LONG_TICK = 24.0F;
   private static final float SHORT_TICK = 11.0F;
   private static final float AXIS = 1.0F;
   private static final float LABEL_BELOW = 29.0F;
   private static final float LABEL_BESIDE = 32.0F;
   private static final float MAX_UNITS = 5.0F;

   private OpticReticle() {
   }

   static float unit(double var0) {
      return (float)(540.0 / Math.tan(Math.toRadians(var0) / 2.0) * Math.tan(Math.toRadians(2.0)));
   }

   static void rangefinder(OpticReticle.Canvas var0, String var1) {
      float var2 = 960.0F;
      float var3 = 485.0F;
      var0.rect(var2 - 1.5F, var3 - 47.5F, var2 + 1.5F, var3 + 47.5F, -65536);
      var0.rect(var2 - 47.5F, var3 - 1.5F, var2 + 47.5F, var3 + 1.5F, -65536);

      for (float var7 : DOTS) {
         var0.rect(var2 - 1.5F, var7 - 5.5F, var2 + 1.5F, var7 + 5.5F, -65536);
         var0.rect(var2 - 5.5F, var7 - 1.5F, var2 + 5.5F, var7 + 1.5F, -65536);
      }

      for (int var8 = 0; var8 < INNER.length; var8++) {
         float var9 = TOP[var8];
         float var10 = var2 - INNER[var8];
         float var11 = var2 + INNER[var8];
         var0.rect(var10 - 109.0F, var9, var10, var9 + 3.0F, -16777216);
         var0.rect(var10 - 3.0F, var9, var10, var9 + 23.0F, -16777216);
         var0.rect(var11, var9, var11 + 109.0F, var9 + 3.0F, -16777216);
         var0.rect(var11, var9, var11 + 3.0F, var9 + 23.0F, -16777216);
         var0.text(RANGE[var8], var11 + 109.0F + 6.0F, var9 + 1.5F - 12.0F, 2.4F, -16777216);
      }

      var0.text(var1 == null ? "RANGE SCALE" : var1, 718.0F, 490.0F, 1.6F, -35072);
   }

   static void binoculars(OpticReticle.Canvas var0, float var1) {
      float var2 = 960.0F;
      float var3 = 540.0F;
      float var4 = Math.min(5.0F * var1, BINOCULARS_APERTURE.radius());
      var0.rect(var2 - var4, var3 - 1.0F, var2 + var4, var3 + 1.0F, -16777216);
      var0.rect(var2 - 1.0F, var3 - var4, var2 + 1.0F, var3 + var4, -16777216);
      int var5 = (int)Math.floor(var4 / (var1 / 2.0F) + 1.0E-4);

      for (int var6 = 1; var6 <= var5; var6++) {
         float var7 = var6 * var1 / 2.0F;
         boolean var8 = var6 % 2 == 0;
         float var9 = var8 ? 24.0F : 11.0F;

         for (byte var10 = -1; var10 <= 1; var10 += 2) {
            var0.rect(var2 + var10 * var7 - 1.0F, var3 - var9, var2 + var10 * var7 + 1.0F, var3 + var9, -16777216);
            var0.rect(var2 - var9, var3 + var10 * var7 - 1.0F, var2 + var9, var3 + var10 * var7 + 1.0F, -16777216);
            if (var8) {
               String var11 = Integer.toString(var6 / 2);
               float var12 = PixelFont.width(var11) * 1.6F;
               var0.text(var11, var2 + var10 * var7 - var12 / 2.0F, var3 + 29.0F, 1.6F, -16777216);
               var0.text(var11, var2 + 32.0F, var3 + var10 * var7 - 8.0F, 1.6F, -16777216);
            }
         }
      }
   }

   record Aperture(float centerX, float centerY, float radius) {
   }

   interface Canvas {
      void rect(float var1, float var2, float var3, float var4, int var5);

      void text(String var1, float var2, float var3, float var4, int var5);
   }
}
