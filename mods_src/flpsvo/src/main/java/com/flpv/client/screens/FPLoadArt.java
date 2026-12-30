package com.flpv.client.screens;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.WritableRaster;
import java.io.FileNotFoundException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

public final class FPLoadArt {
   private static final String DIR = "/assets/fpsvo/textures/gui/load/";
   static final int NEAR_FOOT = 356;
   static final int RUT_TOP = 304;
   static final int FORE_TOP = 340;
   static final int FAR_FOOT = 430;
   static final int CAR_FOOT = 300;
   static final int SHADE_FOOT = 184;
   static final int SHADE_W = 1216;
   static final int SHADE_H = 288;
   static final int FRONT_FOOT = 150;
   static final float METRE = 64.0F;
   static final float CAR_BACK = 6.6F;
   static final float SHADE_BACK = 12.4F;
   static final float[][] WINDOWS = new float[][]{
      {171.6F, 327.6F, 28.6F, 31.2F, 1.0F},
      {234.0F, 327.6F, 28.6F, 31.2F, 1.0F},
      {660.4F, 303.0F, 26.0F, 29.9F, 1.0F},
      {1388.4F, 314.8F, 26.0F, 29.9F, 0.82F},
      {1471.6F, 314.8F, 26.0F, 29.9F, 1.0F},
      {1820.0F, 330.5F, 28.6F, 31.2F, 1.0F},
      {1887.6F, 330.5F, 28.6F, 31.2F, 1.0F},
      {2132.0F, 300.1F, 26.0F, 29.9F, 1.0F}
   };
   static final float[][] STOVES = new float[][]{{254.8F, 186.0F}, {638.6F, 158.0F}, {1841.8F, 188.0F}, {2204.8F, 166.0F}};
   static final float FIRE_X = 962.0F;
   static final float FIRE_Y = 282.8F;
   public final FPLoadArt.Mood mood;
   public final FPLoadArt.Car car;
   public FPLoadArt.Sheet sky;
   public FPLoadArt.Sheet far;
   public FPLoadArt.Sheet near;
   public FPLoadArt.Sheet rut;
   public FPLoadArt.Sheet fore;
   public FPLoadArt.Sheet front;
   public FPLoadArt.Sheet body;
   public FPLoadArt.Sheet wheel;
   public FPLoadArt.Sheet shade;
   public FPLoadArt.Sheet air;
   public FPLoadArt.Sheet drift;
   public final int mist;
   public final int powder;
   private static final int LUT = 4096;
   private static final float[] LINEAR = new float[256];
   private static final byte[] TONE = new byte[4097];
   private volatile Throwable broken;

   private FPLoadArt(FPLoadArt.Mood var1, FPLoadArt.Car var2) {
      this.mood = var1;
      this.car = var2;
      int var3 = 0;
      int var4 = 0;

      for (int var5 = 0; var5 < 3; var5++) {
         var3 |= tone(var1.haze[var5] * var1.exposure) << 16 - 8 * var5;
         var4 |= tone((var1.up[var5] * 0.9F + var1.sun[var5] * 0.5F) * 0.92F * var1.exposure) << 16 - 8 * var5;
      }

      this.mist = var3;
      this.powder = var4;
   }

   public static FPLoadArt read(FPLoadArt.Mood var0, FPLoadArt.Car var1) throws Exception {
      FPLoadArt var2 = new FPLoadArt(var0, var1);
      Thread var3 = new Thread(() -> {
         try {
            var2.far = var2.layer("far", true);
         } catch (Throwable var2x) {
            var2.broken = var2x;
         }
      }, "fpsvo-road-far");
      var3.setDaemon(true);
      var3.start();
      var2.sky = picture("sky_" + var0.sky + ".jpg", true);
      var2.near = var2.layer("near", false);
      var2.fore = cut(var2.near, "fore_a.png", 340);
      var2.rut = var2.layer("rut", false);
      var2.front = var2.layer("front", false);
      var2.body = var2.layer("car_" + var1.file, false);
      var2.wheel = var2.wheel();
      var2.shade = var2.shade();
      var2.air = picture("air.png", true);
      var2.drift = white("drift.png");
      var3.join(30000L);
      if (var2.broken != null) {
         throw new IllegalStateException(var2.broken);
      } else if (var2.far == null) {
         throw new IllegalStateException("the far layer is not there");
      } else {
         return var2;
      }
   }

   public FPLoadArt.Sheet[] sheets() {
      return new FPLoadArt.Sheet[]{this.sky, this.near, this.body, this.wheel, this.shade, this.rut, this.far, this.fore, this.front, this.air, this.drift};
   }

   private static BufferedImage open(String var0) throws Exception {
      BufferedImage var3;
      try (InputStream var1 = FPLoadArt.class.getResourceAsStream("/assets/fpsvo/textures/gui/load/" + var0)) {
         if (var1 == null) {
            throw new FileNotFoundException("/assets/fpsvo/textures/gui/load/" + var0);
         }

         BufferedImage var2 = ImageIO.read(new MemoryCacheImageInputStream(var1));
         if (var2 == null) {
            throw new IllegalStateException("not a picture: " + var0);
         }

         var3 = var2;
      }

      return var3;
   }

   private static byte[] colours(BufferedImage var0) {
      int var1 = var0.getWidth();
      int var2 = var0.getHeight();
      byte[] var3 = new byte[var1 * var2 * 3];
      if (var0.getType() == 5 && var0.getRaster().getDataBuffer() instanceof DataBufferByte var4 && var4.getData().length == var3.length) {
         byte[] var13 = var4.getData();

         for (byte var16 = 0; var16 < var3.length; var16 += 3) {
            var3[var16] = var13[var16 + 2];
            var3[var16 + 1] = var13[var16 + 1];
            var3[var16 + 2] = var13[var16];
         }

         return var3;
      } else {
         int[] var11 = new int[var1];
         int var12 = 0;

         for (int var6 = 0; var12 < var2; var12++) {
            var0.getRGB(0, var12, var1, 1, var11, 0, var1);

            for (int var10 : var11) {
               var3[var6++] = (byte)(var10 >> 16);
               var3[var6++] = (byte)(var10 >> 8);
               var3[var6++] = (byte)var10;
            }
         }

         return var3;
      }
   }

   private static byte[] grey(String var0) throws Exception {
      BufferedImage var1 = open(var0);
      WritableRaster var2 = var1.getRaster();
      int var3 = var1.getWidth();
      int var4 = var1.getHeight();
      int var5 = (1 << Math.min(8, var1.getColorModel().getComponentSize(0))) - 1;
      byte[] var6 = new byte[var3 * var4];
      int[] var7 = new int[var3];

      for (int var8 = 0; var8 < var4; var8++) {
         var2.getSamples(0, var8, var3, 1, 0, var7);

         for (int var9 = 0; var9 < var3; var9++) {
            var6[var8 * var3 + var9] = (byte)(var5 == 255 ? var7[var9] : var7[var9] * 255 / var5);
         }
      }

      return var6;
   }

   private static FPLoadArt.Sheet picture(String var0, boolean var1) throws Exception {
      BufferedImage var2 = open(var0);
      int var3 = var2.getWidth();
      int var4 = var2.getHeight();
      return new FPLoadArt.Sheet(var3, var4, var2.getRGB(0, 0, var3, var4, null, 0, var3), var1);
   }

   private static FPLoadArt.Sheet white(String var0) throws Exception {
      BufferedImage var1 = open(var0);
      byte[] var2 = grey(var0);
      int[] var3 = new int[var2.length];

      for (int var4 = 0; var4 < var3.length; var4++) {
         var3[var4] = (var2[var4] & 255) << 24 | 16777215;
      }

      return new FPLoadArt.Sheet(var1.getWidth(), var1.getHeight(), var3, false);
   }

   private static FPLoadArt.Sheet cut(FPLoadArt.Sheet var0, String var1, int var2) throws Exception {
      byte[] var3 = grey(var1);
      int var4 = var0.w;
      int var5 = var3.length / var4;
      int[] var6 = new int[var3.length];

      for (int var7 = 0; var7 < var6.length; var7++) {
         var6[var7] = var0.argb[var2 * var4 + var7] & 16777215 | (var3[var7] & 255) << 24;
      }

      return new FPLoadArt.Sheet(var4, var5, var6, true);
   }

   private static int tone(float var0) {
      return TONE[var0 <= 0.0F ? 0 : (var0 >= 6.0F ? 4096 : (int)(Math.sqrt(var0 / 6.0) * 4096.0 + 0.5))] & 0xFF;
   }

   private FPLoadArt.Sheet layer(String var1, boolean var2) throws Exception {
      BufferedImage var3 = open(var1 + "_sky.jpg");
      int var4 = var3.getWidth();
      int var5 = var3.getHeight();
      byte[] var6 = colours(var3);
      byte[] var7 = colours(open(var1 + "_sun.jpg"));
      byte[] var8 = grey(var1 + "_a.png");
      byte[] var9 = var2 ? grey(var1 + "_z.png") : null;
      int[] var10 = new int[var4 * var5];
      float var11 = this.mood.exposure;
      float var12 = this.mood.saturation;
      float[][] var13 = new float[3][256];
      float[][] var14 = new float[3][256];

      for (int var15 = 0; var15 < 3; var15++) {
         for (int var16 = 0; var16 < 256; var16++) {
            var13[var15][var16] = LINEAR[var16] * this.mood.up[var15] * var11;
            var14[var15][var16] = LINEAR[var16] * this.mood.sun[var15] * var11;
         }
      }

      int var22 = 0;

      for (byte var23 = 0; var22 < var10.length; var23 += 3) {
         int var17 = var8[var22] & 255;
         float var18 = var13[0][var6[var23] & 255] + var14[0][var7[var23] & 255];
         float var19 = var13[1][var6[var23 + 1] & 255] + var14[1][var7[var23 + 1] & 255];
         float var20 = var13[2][var6[var23 + 2] & 255] + var14[2][var7[var23 + 2] & 255];
         if (var9 != null) {
            float var21 = (var9[var22] & 255) / 255.0F * this.mood.thick;
            var18 += (this.mood.haze[0] * var11 - var18) * var21;
            var19 += (this.mood.haze[1] * var11 - var19) * var21;
            var20 += (this.mood.haze[2] * var11 - var20) * var21;
         }

         float var24 = var18 * 0.3F + var19 * 0.59F + var20 * 0.11F;
         var10[var22] = var17 << 24
            | tone(var24 + (var18 - var24) * var12) << 16
            | tone(var24 + (var19 - var24) * var12) << 8
            | tone(var24 + (var20 - var24) * var12);
         var22++;
      }

      if (var9 != null) {
         this.windows(var10, var4, grey(var1 + "_w.png"));
      }

      return new FPLoadArt.Sheet(var4, var5, var10, true);
   }

   private void windows(int[] var1, int var2, byte[] var3) {
      float var4 = this.mood.lamps;

      for (float[] var8 : WINDOWS) {
         float var9 = var8[0] - var8[2] / 2.0F;
         float var10 = var8[1] - var8[3] / 2.0F;

         for (int var11 = (int)var10 - 1; var11 < var10 + var8[3] + 1.0F; var11++) {
            for (int var12 = (int)var9 - 1; var12 < var9 + var8[2] + 1.0F; var12++) {
               int var13 = var11 * var2 + var12;
               float var14 = (var3[var13] & 255) / 255.0F * var4;
               if (!(var14 <= 0.0F)) {
                  float var15 = clamp((var11 - var10) / var8[3]);
                  var1[var13] = var1[var13] & 0xFF000000
                     | mix(var1[var13] >> 16 & 0xFF, 255.0F, var14) << 16
                     | mix(var1[var13] >> 8 & 0xFF, 186.0F - 40.0F * var15, var14) << 8
                     | mix(var1[var13] & 0xFF, 92.0F - 44.0F * var15, var14);
               }
            }
         }
      }
   }

   private static int mix(int var0, float var1, float var2) {
      return Math.max(0, Math.min(255, Math.round(var0 + (var1 - var0) * var2)));
   }

   private FPLoadArt.Sheet wheel() throws Exception {
      BufferedImage var1 = open("car_" + this.car.file + "_wheel.jpg");
      int var2 = var1.getWidth();
      int var3 = var1.getHeight();
      byte[] var4 = colours(var1);
      byte[] var5 = grey("car_" + this.car.file + "_wheel_a.png");
      int[] var6 = new int[var2 * var3];
      int var7 = 0;

      for (byte var8 = 0; var7 < var6.length; var8 += 3) {
         int var9 = (var5[var7] & 255) << 24;

         for (int var10 = 0; var10 < 3; var10++) {
            var9 |= tone(LINEAR[var4[var8 + var10] & 255] * (this.mood.up[var10] * 0.9F + this.mood.sun[var10] * 0.34F) * this.mood.exposure) << 16 - 8 * var10;
         }

         var6[var7] = var9;
         var7++;
      }

      return new FPLoadArt.Sheet(var2, var3, var6, true);
   }

   private FPLoadArt.Sheet shade() throws Exception {
      BufferedImage var1 = open("car_" + this.car.file + "_shade.png");
      int var2 = var1.getWidth();
      int var3 = var1.getHeight();
      byte[] var4 = colours(var1);
      int[] var5 = new int[var2 * var3];
      int var6 = 0;

      for (byte var7 = 0; var6 < var5.length; var7 += 3) {
         float var8 = (var4[var7] & 255) / 255.0F;
         float var9 = (var4[var7 + 1] & 255) / 255.0F * 0.62F;
         float var10 = 0.62F;
         int var11 = var6 % var2;
         int var12 = var6 / var2;
         float var13 = Math.min(1.0F, Math.min(Math.min(var11, var2 - 1 - var11) / 14.0F, Math.min(var12, var3 - 1 - var12) / 8.0F));
         int var14 = -16777216;

         for (int var15 = 0; var15 < 3; var15++) {
            float var16 = this.mood.up[var15] * 0.9F + this.mood.sun[var15] * var10;
            float var17 = this.mood.up[var15] * 0.9F * var8 + this.mood.sun[var15] * var9;
            float var18 = (float)tone(var17 * 0.8F * this.mood.exposure) / Math.max(1, tone(var16 * 0.8F * this.mood.exposure));
            var14 |= mix(255, 255.0F * Math.min(1.0F, var18), var13) << 16 - 8 * var15;
         }

         var5[var6] = var14;
         var6++;
      }

      return new FPLoadArt.Sheet(var2, var3, var5, false);
   }

   static float clamp(float var0) {
      return var0 < 0.0F ? 0.0F : (var0 > 1.0F ? 1.0F : var0);
   }

   static {
      for (int var0 = 0; var0 < 256; var0++) {
         LINEAR[var0] = (float)Math.pow(var0 / 255.0, 2.2);
      }

      for (int var3 = 0; var3 <= 4096; var3++) {
         double var1 = Math.pow(var3 / 4096.0, 2.0) * 6.0;
         TONE[var3] = (byte)Math.round(255.0 * Math.pow(Math.min(1.0, var1 * (2.51 * var1 + 0.03) / (var1 * (2.43 * var1 + 0.59) + 0.14)), 0.45454545454545453));
      }
   }

   public static enum Car {
      BTR("btr", 30, 25, 632, 265, new float[]{1.3753F, -0.4997F, -2.4528F, -4.3278F}, 0.6792F, 0.7031F, 1.2F, 3.36F, 1.52F, -5.4F, 1.55F),
      MAXX("maxx", 232, 0, 470, 310, new float[]{2.7482F, -1.6024F}, 0.7088F, 0.7031F, 1.2F, 4.06F, 1.2F, -2.7F, 0.75F),
      SCORPION("scorpion", 203, 10, 443, 305, new float[]{2.0F, -2.0F}, 0.625F, 0.625F, 1.1F, 3.1F, 1.22F, -3.0F, 0.6F),
      TIGR("tigr", 186, 46, 437, 266, new float[]{2.0635F, -2.0167F}, 0.6328F, 0.6328F, 1.1F, 2.86F, 1.3F, -2.9F, 0.6F),
      HUMVEE("humvee", 219, 77, 419, 243, new float[]{2.1594F, -1.7323F}, 0.5382F, 0.5273F, 1.05F, 3.02F, 1.1F, -2.9F, 0.55F);

      final String file;
      final int x;
      final int y;
      final int w;
      final int h;
      final float[] hubs;
      final float hub;
      final float radius;
      final float out;
      final float lampZ;
      final float lampY;
      final float pipeZ;
      final float pipeY;

      private Car(
         String var3,
         int var4,
         int var5,
         int var6,
         int var7,
         float[] var8,
         float var9,
         float var10,
         float var11,
         float var12,
         float var13,
         float var14,
         float var15
      ) {
         this.file = var3;
         this.x = var4;
         this.y = var5;
         this.w = var6;
         this.h = var7;
         this.hubs = var8;
         this.hub = var9;
         this.radius = var10;
         this.out = var11;
         this.lampZ = var12;
         this.lampY = var13;
         this.pipeZ = var14;
         this.pipeY = var15;
      }
   }

   public static enum Mood {
      DUSK("dusk", 0.135F, 0.145F, 0.222F, 1.42F, 0.62F, 0.28F, 0.3F, 0.165F, 0.165F, 0.6F, 0.92F, 1.06F, 0.75F, 0.8F, 16771036, 16758904, 0.17F, 0.66F),
      DAWN("dawn", 0.25F, 0.29F, 0.43F, 1.5F, 1.02F, 0.66F, 0.62F, 0.47F, 0.39F, 0.72F, 0.8F, 1.04F, 0.25F, 0.6F, 16774892, 16769192, 0.2F, 0.6F),
      NIGHT("night", 0.026F, 0.044F, 0.1F, 0.09F, 0.135F, 0.23F, 0.036F, 0.04F, 0.066F, 0.78F, 1.75F, 0.92F, 1.0F, 0.9F, 12899566, 16751184, 0.08F, 0.72F),
      STORM("storm", 0.34F, 0.4F, 0.46F, 0.05F, 0.055F, 0.06F, 0.27F, 0.32F, 0.365F, 0.96F, 0.92F, 0.9F, 0.7F, 2.2F, 16054524, 16777215, 0.0F, 0.5F);

      final String sky;
      final float[] up;
      final float[] sun;
      final float[] haze;
      final float thick;
      final float exposure;
      final float saturation;
      public final float lamps;
      public final float snow;
      public final int flake;
      public final int glow;
      public final float shine;
      public final float shineAt;

      private Mood(
         String var3,
         float var4,
         float var5,
         float var6,
         float var7,
         float var8,
         float var9,
         float var10,
         float var11,
         float var12,
         float var13,
         float var14,
         float var15,
         float var16,
         float var17,
         int var18,
         int var19,
         float var20,
         float var21
      ) {
         this.sky = var3;
         this.up = new float[]{var4, var5, var6};
         this.sun = new float[]{var7, var8, var9};
         this.haze = new float[]{var10, var11, var12};
         this.thick = var13;
         this.exposure = var14;
         this.saturation = var15;
         this.lamps = var16;
         this.snow = var17;
         this.flake = var18;
         this.glow = var19;
         this.shine = var20;
         this.shineAt = var21;
      }
   }

   public static final class Sheet {
      public final int w;
      public final int h;
      public int[] argb;
      public final boolean mips;
      public int id = -1;

      Sheet(int var1, int var2, int[] var3, boolean var4) {
         this.w = var1;
         this.h = var2;
         this.argb = var3;
         this.mips = var4;
      }
   }
}
