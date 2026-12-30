package com.flpv.inbound.client.sound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jetbrains.annotations.Nullable;

final class Rumble {
   static final int QUADRANTS = 4;
   static final int HOLD = 20;
   private final List<Rumble.Member> members = new ArrayList<>();
   private final double[] power = new double[4];
   private final double[] potential = new double[4];
   private final double[] pitch = new double[4];
   private final double[] highs = new double[4];
   private final double[] soonPitch = new double[4];
   private final double[] soonHighs = new double[4];
   private final int[] quiet = new int[4];

   static double voice(double var0, double var2, int var4) {
      return var4 <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, 1.0 - (var0 - var2 - 1.0) / var4));
   }

   Rumble.Member add(Mix.Blast var1, double var2, float var4, float var5, float var6, double var7, int var9) {
      return this.add(var1, var2, var4, var5, var6, (boolean[])null, var7, var9);
   }

   Rumble.Member add(Mix.Blast var1, double var2, float var4, float var5, float var6, @Nullable boolean[] var7, double var8, int var10) {
      Rumble.Member var11 = new Rumble.Member(var1, var2, var4, var5, var6, var7, var8, var10);
      this.members.add(var11);
      return var11;
   }

   void tick(double var1) {
      this.members.removeIf(var0 -> var0.blast.ended(var0.blast.now()));
      Arrays.fill(this.power, 0.0);
      Arrays.fill(this.potential, 0.0);
      Arrays.fill(this.pitch, 0.0);
      Arrays.fill(this.highs, 0.0);
      Arrays.fill(this.soonPitch, 0.0);
      Arrays.fill(this.soonHighs, 0.0);
      double var3 = Math.PI / 2;

      for (Rumble.Member var6 : this.members) {
         double var7 = var6.power(var1);
         double var9 = var6.potential();
         if (var9 > 0.0) {
            double var11 = (var6.azimuth < 0.0 ? var6.azimuth + (Math.PI * 2) : var6.azimuth) / var3;
            int var13 = (int)Math.floor(var11) % 4;
            int var14 = (var13 + 1) % 4;
            double var15 = var11 - Math.floor(var11);
            double var17 = Math.cos(var15 * Math.PI / 2.0);
            double var19 = Math.sin(var15 * Math.PI / 2.0);
            this.put(var13, var7 * var17 * var17, var9 * var17 * var17, var6);
            this.put(var14, var7 * var19 * var19, var9 * var19 * var19, var6);
         }
      }

      for (int var21 = 0; var21 < 4; var21++) {
         if (this.power[var21] > 0.0) {
            this.pitch[var21] = this.pitch[var21] / this.power[var21];
            this.highs[var21] = this.highs[var21] / this.power[var21];
         } else if (this.potential[var21] > 0.0) {
            this.pitch[var21] = this.soonPitch[var21] / this.potential[var21];
            this.highs[var21] = this.soonHighs[var21] / this.potential[var21];
         } else {
            this.pitch[var21] = 1.0;
            this.highs[var21] = 1.0;
         }
      }
   }

   private void put(int var1, double var2, double var4, Rumble.Member var6) {
      this.power[var1] = this.power[var1] + var2;
      this.potential[var1] = this.potential[var1] + var4;
      this.pitch[var1] = this.pitch[var1] + var2 * var6.pitch;
      this.highs[var1] = this.highs[var1] + var2 * var6.highs;
      this.soonPitch[var1] = this.soonPitch[var1] + var4 * var6.pitch;
      this.soonHighs[var1] = this.soonHighs[var1] + var4 * var6.highs;
   }

   double power(int var1) {
      return this.power[var1];
   }

   double potential(int var1) {
      return this.potential[var1];
   }

   boolean plays(int var1, float var2) {
      return this.potential[var1] > 0.0 && var2 > 0.0F;
   }

   boolean keep(int var1, float var2) {
      this.quiet[var1] = this.plays(var1, var2) ? 0 : this.quiet[var1] + 1;
      return this.quiet[var1] <= 20;
   }

   static double azimuth(int var0) {
      return (Math.PI * 2) * var0 / 4.0;
   }

   float pitch(int var1) {
      return (float)Math.max(0.5, Math.min(2.0, this.pitch[var1]));
   }

   float highs(int var1) {
      return (float)this.highs[var1];
   }

   static float volume(double var0, double var2) {
      return (float)Math.min(1.0, Math.sqrt(Math.max(0.0, var0) * Mix.CEILING / Envelope.meanSquare(var2)));
   }

   double potentialTotal() {
      double var1 = 0.0;

      for (double var6 : this.potential) {
         var1 += var6;
      }

      return var1;
   }

   double total() {
      double var1 = 0.0;

      for (double var6 : this.power) {
         var1 += var6;
      }

      return var1;
   }

   int size() {
      return this.members.size();
   }

   void clear() {
      this.members.clear();
      Arrays.fill(this.power, 0.0);
      Arrays.fill(this.potential, 0.0);
      Arrays.fill(this.quiet, 0);
   }

   static final class Member {
      final Mix.Blast blast;
      final double azimuth;
      final float pitch;
      final float gain;
      final float highs;
      @Nullable
      final boolean[] voiced;
      final double from;
      final int fade;

      Member(Mix.Blast var1, double var2, float var4, float var5, float var6, @Nullable boolean[] var7, double var8, int var10) {
         this.blast = var1;
         this.azimuth = var2;
         this.pitch = var4;
         this.gain = var5;
         this.highs = var6;
         this.voiced = var7;
         this.from = var8;
         this.fade = var10;
      }

      double power(double var1) {
         double var3 = this.blast.factor();
         double var5 = this.blast.voiced(this.blast.now(), (boolean[])null);
         if (this.voiced != null) {
            double var7 = Rumble.voice(var1, this.from, this.fade);
            var5 -= var7 * var7 * this.blast.voiced(this.blast.now(), this.voiced);
         }

         return this.gain * var3 * var3 * Math.max(0.0, var5);
      }

      double potential() {
         double var1 = this.blast.factor();
         return this.gain * var1 * var1 * this.blast.voiced(this.blast.now(), (boolean[])null);
      }
   }
}
