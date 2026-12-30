package com.fullfud.fullfud.common.entity.drone;

import com.fullfud.fullfud.core.Edition;

public enum DronePreset {
   STANDARD_STRIKE(
      "7 Inch 6S",
      1350.0F,
      28.0F,
      7.0F,
      6,
      2200,
      7.0F,
      4.0F,
      2,
      920.0F,
      35.0F,
      38.0F,
      320.0F,
      17.0F,
      18.0F,
      6.0F,
      18.0F,
      1.0F,
      0.69F,
      0.0F,
      1.0F,
      0.69F,
      0.0F,
      1.0F,
      0.69F,
      0.0F,
      1.0F,
      1.08F,
      1.0F,
      false,
      false,
      false,
      new DroneAirframe(320.0F, 0.0F, 1700.0F, 36.0F, 0.8F, 0.15F, 0.0095F, 0.0095F, 0.022F, DroneAirframe.Payload.NONE)
   ),
   TINY_WHOOP(
      "65mm Whoop 1S",
      22000.0F,
      8.0F,
      2.0F,
      1,
      300,
      1.25F,
      1.3F,
      4,
      27.5F,
      65.0F,
      20.0F,
      65.0F,
      3.5F,
      2.0F,
      1.2F,
      8.0F,
      1.2F,
      0.7F,
      0.0F,
      1.2F,
      0.7F,
      0.0F,
      1.2F,
      0.7F,
      0.0F,
      1.0F,
      1.35F,
      0.95F,
      false,
      false,
      false,
      new DroneAirframe(65.0F, 0.0F, 20.0F, 2.8F, 0.35F, 0.1F, 0.0032F, 0.0032F, 0.006F, DroneAirframe.Payload.NONE)
   ),
   STRIKE_7INCH(
      "7 Inch 6S Strike",
      1250.0F,
      28.0F,
      8.0F,
      6,
      4000,
      7.0F,
      4.0F,
      2,
      1650.0F,
      35.0F,
      45.0F,
      340.0F,
      17.0F,
      20.0F,
      6.0F,
      22.0F,
      1.0F,
      0.5F,
      0.0F,
      1.0F,
      0.5F,
      0.0F,
      1.0F,
      0.5F,
      0.0F,
      0.98F,
      1.16F,
      1.0F,
      true,
      false,
      false,
      new DroneAirframe(
         340.0F,
         0.0F,
         1700.0F,
         36.0F,
         0.8F,
         0.17F,
         0.0095F,
         0.0095F,
         0.022F,
         new DroneAirframe.Payload(730.0F, 0.3F, 0.04F, 0.0F, -0.01F, 0.003F, 0.024F, 0.024F, 0.0F)
      )
   ),
   P1_SUN(
      Edition.name("P1-SUN", "Dart-1"),
      2400.0F,
      23.0F,
      8.0F,
      6,
      1800,
      5.1F,
      5.2F,
      3,
      2000.0F,
      42.0F,
      300.0F,
      42.0F,
      12.0F,
      14.0F,
      5.0F,
      20.0F,
      1.0F,
      0.7F,
      0.0F,
      1.0F,
      0.7F,
      0.0F,
      1.0F,
      0.7F,
      0.0F,
      1.0F,
      1.0F,
      1.0F,
      true,
      false,
      true,
      new DroneAirframe(200.0F, 300.0F, 0.0F, 22.0F, 1.0F, 0.12F, 0.02F, 0.02F, 0.00375F, DroneAirframe.Payload.NONE)
   ),
   RPG26_10INCH(
      Edition.name("10 Inch 6S RPG-26", "10 Inch 6S Rocket Tube"),
      720.0F,
      31.0F,
      15.0F,
      6,
      5000,
      10.0F,
      5.0F,
      3,
      4100.0F,
      40.0F,
      50.0F,
      460.0F,
      22.0F,
      24.0F,
      7.0F,
      22.0F,
      0.75F,
      0.4F,
      0.0F,
      0.75F,
      0.4F,
      0.0F,
      0.6F,
      0.2F,
      0.0F,
      1.0F,
      1.25F,
      1.0F,
      false,
      false,
      false,
      new DroneAirframe(
         460.0F,
         0.0F,
         3000.0F,
         40.0F,
         1.0F,
         0.25F,
         0.014F,
         0.014F,
         0.04F,
         new DroneAirframe.Payload(2900.0F, 0.8F, 0.036F, 0.05F, -0.07F, 0.015F, 0.09F, 0.09F, 0.15F)
      )
   );

   public final String displayName;
   public final float motorKv;
   public final float motorWidthMm;
   public final float motorHeightMm;
   public final int batteryCells;
   public final int batteryMah;
   public final float propDiameterInch;
   public final float propPitchInch;
   public final int blades;
   public final float massGrams;
   public final float frameWidthMm;
   public final float frameHeightMm;
   public final float frameLengthMm;
   public final float propWidthMm;
   public final float armWidthMm;
   public final float armThicknessMm;
   public final float antennaLengthMm;
   public final float rollRate;
   public final float rollSuper;
   public final float rollExpo;
   public final float pitchRate;
   public final float pitchSuper;
   public final float pitchExpo;
   public final float yawRate;
   public final float yawSuper;
   public final float yawExpo;
   public final float motorCommandScale;
   public final float dragCoefficient;
   public final float thrustMultiplier;
   public final boolean explodesOnDestroy;
   public final boolean flightMode3d;
   public final boolean noseCamera;
   public final DroneAirframe airframe;

   private DronePreset(
      String displayName,
      float motorKv,
      float motorWidthMm,
      float motorHeightMm,
      int batteryCells,
      int batteryMah,
      float propDiameterInch,
      float propPitchInch,
      int blades,
      float massGrams,
      float frameWidthMm,
      float frameHeightMm,
      float frameLengthMm,
      float propWidthMm,
      float armWidthMm,
      float armThicknessMm,
      float antennaLengthMm,
      float rollRate,
      float rollSuper,
      float rollExpo,
      float pitchRate,
      float pitchSuper,
      float pitchExpo,
      float yawRate,
      float yawSuper,
      float yawExpo,
      float motorCommandScale,
      float dragCoefficient,
      float thrustMultiplier,
      boolean explodesOnDestroy,
      boolean flightMode3d,
      boolean noseCamera,
      DroneAirframe airframe
   ) {
      this.displayName = displayName;
      this.motorKv = motorKv;
      this.motorWidthMm = motorWidthMm;
      this.motorHeightMm = motorHeightMm;
      this.batteryCells = batteryCells;
      this.batteryMah = batteryMah;
      this.propDiameterInch = propDiameterInch;
      this.propPitchInch = propPitchInch;
      this.blades = blades;
      this.massGrams = massGrams;
      this.frameWidthMm = frameWidthMm;
      this.frameHeightMm = frameHeightMm;
      this.frameLengthMm = frameLengthMm;
      this.propWidthMm = propWidthMm;
      this.armWidthMm = armWidthMm;
      this.armThicknessMm = armThicknessMm;
      this.antennaLengthMm = antennaLengthMm;
      this.rollRate = rollRate;
      this.rollSuper = rollSuper;
      this.rollExpo = rollExpo;
      this.pitchRate = pitchRate;
      this.pitchSuper = pitchSuper;
      this.pitchExpo = pitchExpo;
      this.yawRate = yawRate;
      this.yawSuper = yawSuper;
      this.yawExpo = yawExpo;
      this.motorCommandScale = motorCommandScale;
      this.dragCoefficient = dragCoefficient;
      this.thrustMultiplier = thrustMultiplier;
      this.explodesOnDestroy = explodesOnDestroy;
      this.flightMode3d = flightMode3d;
      this.noseCamera = noseCamera;
      this.airframe = airframe;
   }

   public static DronePreset fromOrdinal(int ordinal) {
      DronePreset[] values = values();
      return ordinal >= 0 && ordinal < values.length ? values[ordinal] : STANDARD_STRIKE;
   }
}
