package com.flpv.vehicledmg.model;

import java.util.Locale;

public final class PenetrationModel {
   public static final double MIN_COS = 0.17;
   public static final double RICOCHET_COS = 0.22;
   public static final double PARTIAL_FROM = 0.85;
   public static final double PARTIAL_SHARE = 0.35;

   private PenetrationModel() {
   }

   public static double effectiveThickness(AmmoClass var0, Surface var1) {
      double var2 = var0.isShaped() ? var1.material.shaped() : var1.material.kinetic();
      double var4 = Math.max(0.17, Math.min(1.0, var1.cosIncidence));
      return var1.thicknessMm * var2 / var4;
   }

   public static PenetrationModel.Outcome cross(AmmoClass var0, AmmoSpec var1, double var2, Surface var4) {
      if (!var4.passThrough && !(var4.thicknessMm <= 0.0)) {
         double var5 = effectiveThickness(var0, var4);
         boolean var7 = var4.cosIncidence < 0.22;
         if (var7 && var0.isKinetic() && var4.material.ricochets() && var2 < var5 * 2.5) {
            return new PenetrationModel.Outcome(
               PenetrationModel.Kind.RICOCHET,
               var5,
               0.0,
               0.0,
               String.format(Locale.ROOT, "рикошет: угол слишком острый (cos %.2f), %s %.0f мм", var4.cosIncidence, var4.material, var4.thicknessMm)
            );
         } else if (var2 >= var5) {
            return new PenetrationModel.Outcome(
               PenetrationModel.Kind.PENETRATED,
               var5,
               var2 - var5,
               var4.hullFactor,
               String.format(Locale.ROOT, "пробитие: %.1f >= %.1f мм (%s %.1f мм, cos %.2f)", var2, var5, var4.material, var4.thicknessMm, var4.cosIncidence)
            );
         } else {
            return var2 >= var5 * 0.85
               ? new PenetrationModel.Outcome(
                  PenetrationModel.Kind.PARTIAL,
                  var5,
                  0.0,
                  var4.hullFactor * 0.35,
                  String.format(Locale.ROOT, "частичное пробитие (осколки): %.1f из %.1f мм", var2, var5)
               )
               : new PenetrationModel.Outcome(
                  PenetrationModel.Kind.BLOCKED,
                  var5,
                  0.0,
                  var4.chip * var1.blockedFactor,
                  String.format(
                     Locale.ROOT, "броня не пробита: %.1f < %.1f мм (%s %.1f мм, cos %.2f)", var2, var5, var4.material, var4.thicknessMm, var4.cosIncidence
                  )
               );
         }
      } else {
         return new PenetrationModel.Outcome(PenetrationModel.Kind.PASSED, 0.0, var2, 0.0, "в поверхности дыра/деталь разрушена: снаряд проходит насквозь");
      }
   }

   public static enum Kind {
      PASSED,
      PENETRATED,
      PARTIAL,
      BLOCKED,
      RICOCHET;
   }

   public static final class Outcome {
      public final PenetrationModel.Kind kind;
      public final double effectiveMm;
      public final double residualMm;
      public final double transmit;
      public final String reason;

      Outcome(PenetrationModel.Kind var1, double var2, double var4, double var6, String var8) {
         this.kind = var1;
         this.effectiveMm = var2;
         this.residualMm = var4;
         this.transmit = var6;
         this.reason = var8;
      }

      public boolean through() {
         return this.kind == PenetrationModel.Kind.PENETRATED || this.kind == PenetrationModel.Kind.PASSED;
      }

      public boolean stops() {
         return this.kind == PenetrationModel.Kind.PARTIAL || this.kind == PenetrationModel.Kind.BLOCKED || this.kind == PenetrationModel.Kind.RICOCHET;
      }
   }
}
