package com.flpv.inbound.client.sound;

import com.mojang.blaze3d.audio.OggAudioStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

public final class Envelope {
   static final double WINDOW = 0.4;
   static final double STEP = 0.05;

   private Envelope() {
   }

   public static float[] of(float[] var0, int var1) {
      double[] var2 = new double[var0.length];

      for (int var3 = 0; var3 < var0.length; var3++) {
         var2[var3] = var0[var3];
      }

      kWeight(var2, var1);
      double[] var13 = new double[var2.length + 1];

      for (int var4 = 0; var4 < var2.length; var4++) {
         var13[var4 + 1] = var13[var4] + var2[var4] * var2[var4];
      }

      int var14 = (int)Math.round(0.4 * var1);
      int var5 = (int)Math.round(0.05 * var1);
      int var6 = Math.max(1, (var2.length + var5 - 1) / var5);
      float[] var7 = new float[var6];

      for (int var8 = 0; var8 < var6; var8++) {
         int var9 = var8 * var5;
         int var10 = Math.min(var2.length, var9 + var14);
         var7[var8] = (float)((var13[var10] - var13[var9]) / var14);
      }

      int var15 = (int)Math.ceil(8.0) - 1;
      float[] var16 = new float[var6];

      for (int var17 = 0; var17 < var6; var17++) {
         float var11 = 0.0F;

         for (int var12 = Math.max(0, var17 - var15); var12 <= var17; var12++) {
            var11 = Math.max(var11, var7[var12]);
         }

         var16[var17] = var11;
      }

      return var16;
   }

   public static float[] energy(float[] var0, int var1) {
      double[] var2 = new double[var0.length];

      for (int var3 = 0; var3 < var0.length; var3++) {
         var2[var3] = var0[var3];
      }

      kWeight(var2, var1);
      double[] var12 = new double[var2.length + 1];

      for (int var4 = 0; var4 < var2.length; var4++) {
         var12[var4 + 1] = var12[var4] + var2[var4] * var2[var4];
      }

      int var13 = (int)Math.round(0.4 * var1);
      int var5 = (int)Math.round(0.05 * var1);
      int var6 = Math.max(1, (var2.length + var5 - 1) / var5);
      int var7 = (var13 + var5 - 1) / var5 - 1;
      float[] var8 = new float[var6 + var7];

      for (int var9 = 0; var9 < var8.length; var9++) {
         int var10 = Math.min(var2.length, (var9 + 1) * var5);
         int var11 = Math.max(0, (var9 + 1) * var5 - var13);
         var8[var9] = (float)(var10 > var11 ? (var12[var10] - var12[var11]) / var13 : 0.0);
      }

      return var8;
   }

   public static double lufs(double var0) {
      return -0.691 + 10.0 * Math.log10(var0 + 1.0E-15);
   }

   public static double meanSquare(double var0) {
      return Math.pow(10.0, (var0 + 0.691) / 10.0);
   }

   public static int read(InputStream var0, float[][] var1) throws IOException {
      OggAudioStream var2 = new OggAudioStream(var0);

      int var3;
      try {
         int var4 = (int)var2.getFormat().getSampleRate();
         int var5 = var2.getFormat().getChannels();
         ByteBuffer var6 = var2.readAll().order(ByteOrder.nativeOrder());
         float[] var7 = new float[var6.remaining() / 2];
         ShortBuffer var8 = var6.asShortBuffer();

         for (int var9 = 0; var9 < var7.length; var9++) {
            var7[var9] = var8.get() / 32768.0F;
         }

         float[] var15 = new float[var7.length / var5];

         for (int var10 = 0; var10 < var15.length; var10++) {
            float var11 = 0.0F;

            for (int var12 = 0; var12 < var5; var12++) {
               var11 += var7[var10 * var5 + var12];
            }

            var15[var10] = var11 / var5;
         }

         var1[0] = var15;
         var3 = var4;
      } catch (Throwable var14) {
         try {
            var2.close();
         } catch (Throwable var13) {
            var14.addSuppressed(var13);
         }

         throw var14;
      }

      var2.close();
      return var3;
   }

   public static void kWeight(double[] var0, int var1) {
      double var2 = 3.99984385397;
      double var4 = 0.7071752369554193;
      double var6 = 1681.974450955532;
      double var8 = Math.tan(Math.PI * var6 / var1);
      double var10 = Math.pow(10.0, var2 / 20.0);
      double var12 = Math.pow(var10, 0.499666774155);
      double var14 = 1.0 + var8 / var4 + var8 * var8;
      biquad(
         var0,
         (var10 + var12 * var8 / var4 + var8 * var8) / var14,
         2.0 * (var8 * var8 - var10) / var14,
         (var10 - var12 * var8 / var4 + var8 * var8) / var14,
         2.0 * (var8 * var8 - 1.0) / var14,
         (1.0 - var8 / var4 + var8 * var8) / var14
      );
      var4 = 0.5003270373253953;
      var6 = 38.13547087613982;
      var8 = Math.tan(Math.PI * var6 / var1);
      var14 = 1.0 + var8 / var4 + var8 * var8;
      biquad(var0, 1.0, -2.0, 1.0, 2.0 * (var8 * var8 - 1.0) / var14, (1.0 - var8 / var4 + var8 * var8) / var14);
   }

   private static void biquad(double[] var0, double var1, double var3, double var5, double var7, double var9) {
      double var11 = 0.0;
      double var13 = 0.0;
      double var15 = 0.0;
      double var17 = 0.0;

      for (int var19 = 0; var19 < var0.length; var19++) {
         double var20 = var0[var19];
         double var22 = var1 * var20 + var3 * var11 + var5 * var13 - var7 * var15 - var9 * var17;
         var13 = var11;
         var11 = var20;
         var17 = var15;
         var15 = var22;
         var0[var19] = var22;
      }
   }
}
