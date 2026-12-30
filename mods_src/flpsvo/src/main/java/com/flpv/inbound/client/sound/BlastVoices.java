package com.flpv.inbound.client.sound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

final class BlastVoices {
   static final int MONO = 255;
   static final int STEREO = 1;
   static final int NUKE = 8;
   static final int WORLD = 64;
   static final int HEADROOM = 12;
   static final int SPARE = 8;
   static final int GROUP = 4;
   static final int FADE = 3;
   static final int ATTACK = 8;
   static final double KEEP = 2.0;
   static final int CAP = cap(255, 1);
   private final List<BlastVoices.Voice> voices = new ArrayList<>();
   private final Rumble rumble;
   private int cap = CAP;
   int requested;
   int started;
   int refused;
   int toRumble;
   int yielded;

   BlastVoices(Rumble var1) {
      this(var1, CAP);
   }

   BlastVoices(Rumble var1, int var2) {
      this.rumble = var1;
      this.cap = var2;
   }

   static int cap(int var0, int var1) {
      return Math.max(4, reach(var0, var1) - 48 - 4 - 4 - 8 - 64 - 12);
   }

   static int reach(int var0, int var1) {
      int var2 = Math.max(2, Math.min(8, (int)Math.sqrt(var0)));
      int var3 = Math.max(8, Math.min(255, var0 - var2));
      return Math.min(var3, var0 + var1 - var2 - 12);
   }

   void device(int var1, int var2) {
      this.cap = cap(var1, var2);
   }

   int cap() {
      return this.cap;
   }

   BlastVoices.Voice admit(Mix.Blast var1, List<? extends BlastVoices.Sound> var2, double var3, double var5, float var7, float var8, float var9, int var10) {
      this.prune(var3);
      int var11 = var2.size();
      long var12 = 0L;
      long var14 = 0L;
      double var16 = 0.0;

      for (BlastVoices.Voice var19 : this.voices) {
         if (var19.fading()) {
            var14 += var19.held();
         } else {
            var12 += var19.held();
            var16 = Math.max(var16, var19.blast.heard());
         }
      }

      if (var1.heard() < var16) {
         var10 -= 4;
      }

      if (var11 > var10) {
         return this.rumble(var1, var3, var5, var7, var8, var9);
      } else if (var12 + var14 + var11 > this.cap + 12L) {
         return this.rumble(var1, var3, var5, var7, var8, var9);
      } else {
         double var26 = var1.heard();
         ArrayList<BlastVoices.Voice> var20 = new ArrayList<>();

         for (BlastVoices.Voice var22 : this.voices) {
            if (!var22.fading() && priority(var22, var3) < var26) {
               var20.add(var22);
            }
         }

         var20.sort(Comparator.comparingDouble(var2x -> priority(var2x, var3)));
         ArrayList<BlastVoices.Voice> var27 = new ArrayList<>();
         long var28 = 0L;

         for (BlastVoices.Voice var25 : var20) {
            if (var12 - var28 + var11 <= this.cap && (long)var10 - var11 + var14 + var28 >= 8L) {
               break;
            }

            var27.add(var25);
            var28 += var25.held();
         }

         if (var12 - var28 + var11 <= this.cap && (long)var10 - var11 + var14 + var28 >= 8L) {
            for (BlastVoices.Voice var31 : var27) {
               this.give(var31, var3);
            }

            BlastVoices.Voice var30 = new BlastVoices.Voice(var1, var2, var3, var5, var7, var8, var9);
            this.voices.add(var30);
            this.requested += var11;
            return var30;
         } else {
            return this.rumble(var1, var3, var5, var7, var8, var9);
         }
      }
   }

   private static double priority(BlastVoices.Voice var0, double var1) {
      return var0.blast.ended(var0.blast.now()) ? 0.0 : var0.blast.heard() * (var1 - var0.born < 8.0 ? 2.0 : 1.0);
   }

   private BlastVoices.Voice rumble(Mix.Blast var1, double var2, double var4, float var6, float var7, float var8) {
      this.rumble.add(var1, var4, var6, var7, var8, var2, 0);
      this.toRumble++;
      return null;
   }

   void started(BlastVoices.Voice var1, int var2, double var3) {
      boolean[] var5 = new boolean[var1.sounds.size()];

      for (int var6 = 0; var6 < var5.length; var6++) {
         var5[var6] = var6 < var2;
      }

      this.started(var1, var5, var3);
   }

   void started(BlastVoices.Voice var1, boolean[] var2, double var3) {
      var1.took = (boolean[])var2.clone();
      int var5 = 0;

      for (boolean var9 : var2) {
         if (var9) {
            var5++;
         }
      }

      this.started += var5;
      this.refused += var2.length - var5;
      if (var5 < var2.length) {
         this.give(var1, var3);
      }
   }

   void give(BlastVoices.Voice var1, double var2) {
      if (!var1.fading()) {
         var1.fadeFrom = var2;
         var1.sounds.forEach(BlastVoices.Sound::fade);
         var1.member = this.rumble.add(var1.blast, var1.azimuth, var1.pitch, var1.gain, var1.highs, var1.took, var2, 3);
         this.yielded++;
      }
   }

   int reserve(double var1, int var3) {
      this.prune(var1);
      long var4 = 0L;
      double var6 = 0.0;

      for (BlastVoices.Voice var9 : this.voices) {
         if (var9.fading()) {
            var4 += var9.held();
         } else {
            var6 = Math.max(var6, var9.blast.heard());
         }
      }

      if (var3 + var4 >= 12L) {
         return 0;
      } else {
         ArrayList<BlastVoices.Voice> var14 = new ArrayList<>();

         for (BlastVoices.Voice var10 : this.voices) {
            if (!var10.fading() && (priority(var10, var1) < var6 || var10.blast.ended(var10.blast.now()))) {
               var14.add(var10);
            }
         }

         var14.sort(Comparator.comparingDouble(var2 -> priority(var2, var1)));
         int var16 = 0;
         long var17 = 0L;

         for (BlastVoices.Voice var13 : var14) {
            if (var3 + var4 + var17 >= 12L) {
               break;
            }

            var17 += var13.held();
            this.give(var13, var1);
            var16++;
         }

         return var16;
      }
   }

   void prune(double var1) {
      this.voices.removeIf(var0 -> var0.held() == 0);
   }

   int channels() {
      int var1 = 0;

      for (BlastVoices.Voice var3 : this.voices) {
         var1 += var3.held();
      }

      return var1;
   }

   int steady() {
      int var1 = 0;

      for (BlastVoices.Voice var3 : this.voices) {
         if (!var3.fading()) {
            var1 += var3.held();
         }
      }

      return var1;
   }

   List<BlastVoices.Voice> voices() {
      return this.voices;
   }

   void reset() {
      this.voices.forEach(var0 -> var0.sounds.forEach(BlastVoices.Sound::cut));
      this.voices.clear();
      this.requested = this.started = this.refused = this.toRumble = this.yielded = 0;
   }

   interface Sound {
      void fade();

      void cut();

      boolean over();

      default boolean held() {
         return !this.over();
      }
   }

   static final class Voice {
      final Mix.Blast blast;
      final List<? extends BlastVoices.Sound> sounds;
      final double born;
      final double azimuth;
      final float pitch;
      final float gain;
      final float highs;
      boolean[] took;
      double fadeFrom = Double.NaN;
      Rumble.Member member;

      Voice(Mix.Blast var1, List<? extends BlastVoices.Sound> var2, double var3, double var5, float var7, float var8, float var9) {
         this.blast = var1;
         this.sounds = var2;
         this.born = var3;
         this.azimuth = var5;
         this.pitch = var7;
         this.gain = var8;
         this.highs = var9;
         this.took = new boolean[var2.size()];
         Arrays.fill(this.took, true);
      }

      boolean fading() {
         return !Double.isNaN(this.fadeFrom);
      }

      int held() {
         int var1 = 0;

         for (BlastVoices.Sound var3 : this.sounds) {
            if (var3.held()) {
               var1++;
            }
         }

         return var1;
      }
   }
}
