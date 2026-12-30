package com.flpv.inbound.warhead;

import com.flpv.inbound.strike.Article;

public final class Penetration {
   static final double V_SPLIT = 61.0;
   static final double SOFT_UNDER_CONCRETE = 6.0;
   static final double FLUID_REST = 1.0;

   private Penetration() {
   }

   public static Penetration.Body body(Article var0) {
      if (var0.penetrator() == null) {
         throw new IllegalArgumentException("not a penetrator");
      } else {
         return new Penetration.Body(var0.dryMass(), var0.diameter(), var0.length(), ogive(var0.penetrator().crh()), var0.cda());
      }
   }

   public static double ogive(double var0) {
      return 0.18 * Math.sqrt(var0 - 0.25) + 0.56;
   }

   public static double depth(Penetration.Body var0, double var1, double var3) {
      if (var3 <= 0.0) {
         return 0.0;
      } else {
         double var5 = var1 * var0.nose() * Math.pow(var0.massPerArea(), 0.7);
         return var3 >= 61.0 ? 1.8E-5 * var5 * (var3 - 30.5) : 8.0E-4 * var5 * Math.log(1.0 + 2.15E-4 * var3 * var3);
      }
   }

   public record Body(double mass, double diameter, double length, double nose, double cda) {
      public double area() {
         return Math.PI * this.diameter * this.diameter / 4.0;
      }

      public double massPerArea() {
         return this.mass / this.area();
      }
   }

   public static enum Kind {
      SOIL,
      ROCK,
      CONCRETE,
      FLUID,
      STOP;
   }

   public static final class Run {
      private final Penetration.Body body;
      private double v;
      private Penetration.Kind kind;
      private double s = Double.NaN;
      private double vIn;
      private double dIn;
      private double along;
      private double soft;
      private Penetration.Kind lastSolid;
      private boolean stopped;

      public Run(Penetration.Body var1, double var2) {
         this.body = var1;
         this.v = var2;
      }

      public double speed() {
         return this.v;
      }

      public boolean stopped() {
         return this.stopped;
      }

      public double through(Penetration.Kind var1, double var2, double var4) {
         if (this.stopped || var4 <= 0.0) {
            return 0.0;
         } else if (var1 == Penetration.Kind.STOP) {
            this.stop();
            return 0.0;
         } else {
            if (var1 == Penetration.Kind.SOIL && this.lastSolid == Penetration.Kind.CONCRETE) {
               this.soft = 6.0 * this.body.diameter();
            } else if (var1 != Penetration.Kind.SOIL) {
               this.soft = 0.0;
            }

            this.lastSolid = var1;
            if (var1 == Penetration.Kind.FLUID) {
               return this.fluid(var2, var4);
            } else if (var1 == Penetration.Kind.SOIL && this.soft > 0.0) {
               double var6 = Math.min(var4, this.soft);
               double var8 = this.layer(var1, var2 / 2.0, var6);
               this.soft -= var8;
               return !(var8 < var6) && !(var6 >= var4) ? var8 + this.layer(var1, var2, var4 - var6) : var8;
            } else {
               return this.layer(var1, var2, var4);
            }
         }
      }

      public void gap() {
         this.kind = null;
         this.s = Double.NaN;
      }

      private double layer(Penetration.Kind var1, double var2, double var4) {
         if (var1 != this.kind || var2 != this.s) {
            this.kind = var1;
            this.s = var2;
            this.vIn = this.v;
            this.dIn = Penetration.depth(this.body, var2, this.v);
            this.along = 0.0;
         }

         double var6 = this.dIn - this.along;
         if (var4 >= var6) {
            this.stop();
            return Math.max(0.0, var6);
         } else {
            this.along += var4;
            this.v = this.vIn * Math.sqrt(1.0 - this.along / this.dIn);
            return var4;
         }
      }

      private double fluid(double var1, double var3) {
         this.kind = Penetration.Kind.FLUID;
         this.s = var1;
         double var5 = var1 * this.body.cda() / (2.0 * this.body.mass());
         double var7 = Math.log(this.v / 1.0) / var5;
         if (var3 >= var7) {
            this.stop();
            return Math.max(0.0, var7);
         } else {
            this.v = this.v * Math.exp(-var5 * var3);
            return var3;
         }
      }

      private void stop() {
         this.stopped = true;
         this.v = 0.0;
      }
   }
}
