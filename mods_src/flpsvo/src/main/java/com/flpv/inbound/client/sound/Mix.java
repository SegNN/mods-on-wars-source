package com.flpv.inbound.client.sound;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

final class Mix {
   static final double CEILING = Envelope.meanSquare(-13.5);
   private final List<Mix.Blast> blasts = new ArrayList<>();
   private double now = Double.NaN;
   private boolean dirty = true;

   Mix.Blast blast(double var1) {
      this.at(var1);
      Mix.Blast var3 = new Mix.Blast(var1);
      this.blasts.add(var3);
      this.dirty = true;
      return var3;
   }

   void at(double var1) {
      if (var1 != this.now) {
         this.now = var1;
         this.dirty = true;
      }

      this.blasts.removeIf(var2 -> {
         if (!var2.ended(var1)) {
            return false;
         } else {
            var2.live = false;
            return true;
         }
      });
   }

   private void update() {
      if (this.dirty) {
         this.dirty = false;
         double var1 = 0.0;

         for (Mix.Blast var4 : this.blasts) {
            var4.p = var4.power(this.now);
            var1 += var4.p * var4.p;
         }

         double var7 = Math.min(1.0, Math.sqrt(var1));

         for (Mix.Blast var6 : this.blasts) {
            var6.k = var1 > 0.0 ? Math.sqrt(Math.min(1.0, var7 * var6.p / var1)) : 1.0;
         }
      }
   }

   double heard(double var1) {
      this.at(var1);
      return this.heard();
   }

   double heard() {
      this.update();
      double var1 = 0.0;

      for (Mix.Blast var4 : this.blasts) {
         var1 += var4.k * var4.k * var4.p;
      }

      return var1;
   }

   void reset() {
      this.blasts.forEach(var0 -> var0.live = false);
      this.blasts.clear();
      this.dirty = true;
   }

   int size() {
      return this.blasts.size();
   }

   final class Blast {
      double start;
      final List<Mix.Layer> layers = new ArrayList<>(5);
      double end;
      private double p;
      private double k = 1.0;
      private boolean live = true;

      Blast(double var2) {
         this.start = var2;
         this.end = var2;
      }

      void add(Mix.Layer var1) {
         this.layers.add(var1);
         this.end = Math.max(this.end, this.start + var1.ticks());
         if (!this.live) {
            this.live = true;
            Mix.this.blasts.add(this);
         }

         Mix.this.dirty = true;
      }

      void late(double var1) {
         if (var1 > 0.0) {
            this.start += var1;
            this.end += var1;
            Mix.this.dirty = true;
         }
      }

      double power(double var1) {
         double var3 = 0.0;
         double var5 = 0.0;

         for (Mix.Layer var8 : this.layers) {
            double var9 = var8.power(var1 - this.start);
            if (var8.apart()) {
               var5 += var9;
            } else {
               var3 += Math.sqrt(var9);
            }
         }

         return var3 * var3 + var5;
      }

      double voiced(double var1) {
         return this.voiced(var1, (boolean[])null);
      }

      double voiced(double var1, @Nullable boolean[] var3) {
         double var4 = 0.0;
         double var6 = 0.0;
         int var8 = 0;

         for (Mix.Layer var10 : this.layers) {
            if (var10.kind() != Mix.Kind.OWN) {
               boolean var11 = var3 == null || var8 < var3.length && var3[var8];
               var8++;
               if (var11) {
                  double var12 = var10.energy(var1 - this.start);
                  if (var10.kind() == Mix.Kind.APART) {
                     var6 += var12;
                  } else {
                     var4 += Math.sqrt(var12);
                  }
               }
            }
         }

         return var4 * var4 + var6;
      }

      double now() {
         return Mix.this.now;
      }

      double factor() {
         Mix.this.update();
         return this.k;
      }

      double heard() {
         Mix.this.update();
         return this.k * this.k * this.p;
      }

      boolean ended(double var1) {
         return this.end < var1;
      }
   }

   static enum Kind {
      VIEW,
      APART,
      OWN;
   }

   record Layer(float[] envelope, float[] energy, double pitch, double volume, Mix.Kind kind, double delay) {
      Layer(float[] var1, double var2, double var4) {
         this(var1, var1, var2, var4, Mix.Kind.VIEW, 0.0);
      }

      Layer(float[] var1, double var2, double var4, boolean var6) {
         this(var1, var1, var2, var4, var6 ? Mix.Kind.APART : Mix.Kind.VIEW, 0.0);
      }

      static Mix.Layer own(float[] var0, float[] var1, double var2, double var4) {
         return new Mix.Layer(var0, var1, 1.0, var2, Mix.Kind.OWN, var4);
      }

      boolean apart() {
         return this.kind != Mix.Kind.VIEW;
      }

      double power(double var1) {
         return this.volume * this.volume * this.at(this.envelope, var1) / Mix.CEILING;
      }

      double energy(double var1) {
         return this.volume * this.volume * this.at(this.energy, var1) / Mix.CEILING;
      }

      private double at(float[] var1, double var2) {
         double var4 = (var2 - this.delay) * this.pitch;
         if (var4 < 0.0 && var4 >= -this.pitch) {
            var4 = 0.0;
         }

         if (!(var4 < 0.0) && var1.length != 0) {
            int var6 = (int)Math.floor(var4);
            if (var6 >= var1.length) {
               return 0.0;
            } else {
               double var7 = var4 - var6;
               return var6 + 1 < var1.length ? var1[var6] + (var1[var6 + 1] - var1[var6]) * var7 : var1[var6] * (1.0 - var7);
            }
         } else {
            return 0.0;
         }
      }

      double ticks() {
         return this.delay + Math.max(this.envelope.length, this.energy.length) / Math.max(this.pitch, 1.0E-6) + 1.0;
      }
   }
}
