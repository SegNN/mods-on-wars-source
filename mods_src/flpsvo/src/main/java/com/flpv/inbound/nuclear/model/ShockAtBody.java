package com.flpv.inbound.nuclear.model;

public record ShockAtBody(
   double arrivalSeconds,
   double pressurePa,
   double positiveSeconds,
   double impulsePaSeconds,
   double dynamicPressurePa,
   double windMetresPerSecond,
   double reflectedPressurePa
) {
   public static ShockAtBody chemical(double var0, boolean var2, double var3) {
      if (!(var0 > 0.0)) {
         return new ShockAtBody(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
      } else {
         double var5 = Math.max(0.0, var3);
         double var7 = BlastModel.overpressureKpa(var5, var0, var2);
         return new ShockAtBody(
            ChemicalFront.cached(var0, var2).arrivalSeconds(var5),
            1000.0 * var7,
            BlastModel.chemicalPhaseSeconds(var5, var0, var2),
            BlastModel.chemicalImpulse(var5, var0, var2),
            1000.0 * BlastModel.dynamicPressureKpa(var7),
            BlastModel.windSpeed(var7),
            0.0
         );
      }
   }

   public ShockAtBody withBackingWall(boolean var1) {
      return new ShockAtBody(
         this.arrivalSeconds,
         this.pressurePa,
         this.positiveSeconds,
         this.impulsePaSeconds,
         this.dynamicPressurePa,
         this.windMetresPerSecond,
         var1 ? 1000.0 * BlastInjury.reflectedKpa(this.pressurePa / 1000.0) : 0.0
      );
   }

   public boolean arrived(double var1) {
      return this.pressurePa > 0.0 && var1 >= this.arrivalSeconds;
   }

   public double maxAirDisplacementM() {
      return this.windMetresPerSecond * this.positiveSeconds;
   }
}
