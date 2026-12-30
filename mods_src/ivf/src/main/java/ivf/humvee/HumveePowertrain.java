package ivf.humvee;

import java.util.Objects;

public final class HumveePowertrain {
   public static final double IDLE_RPM = 750.0;
   public static final double LIMIT_RPM = 3600.0;
   public static final double FINAL_DRIVE = 5.9136;
   public static final double COUPLING_SPEED_RATIO = 0.87;
   public static final double MODEL_FINAL_DRIVE = 6.636518408171952;
   public static final HumveePowertrain.Profile HUMVEE_STOCK = new HumveePowertrain.Profile(
      750.0,
      3600.0,
      new double[]{2.48, 1.48, 1.0, 0.75},
      2.07,
      6.636518408171952,
      2.72,
      new double[]{0.0, 750.0, 1700.0, 2300.0, 3000.0, 3400.0, 3600.0},
      new double[]{0.0, 200.0, 515.0, 500.0, 450.0, 399.0, 0.0},
      0.011,
      700.0,
      -180.0,
      1.0,
      31.38888888888889,
      1.5,
      35.0,
      0.1,
      0.82,
      4,
      2000.0,
      1000.0,
      1200.0,
      2.0
   );
   public static final double HUMVEE_SPEED = 1.3;
   public static final HumveePowertrain.Profile HUMVEE = quicker(HUMVEE_STOCK, 1.3);
   public static final HumveePowertrain.Profile M939 = new HumveePowertrain.Profile(
      700.0,
      2800.0,
      new double[]{3.51, 1.91, 1.43, 1.0, 0.74},
      5.1,
      8.0 * M939Spec.RADIUS / 0.53 * 0.9688,
      2.0,
      new double[]{0.0, 700.0, 1000.0, 1250.0, 1500.0, 1800.0, 2100.0, 2400.0, 2500.0, 2650.0, 2800.0},
      new double[]{0.0, 430.0, 760.0, 860.0, 895.0, 855.0, 770.0, 690.0, 684.0, 400.0, 0.0},
      0.0178,
      1400.0,
      -300.0,
      0.15,
      25.3,
      2.6,
      10.0,
      0.05,
      0.78,
      6,
      1500.0,
      500.0,
      800.0,
      2.3
   );
   public static final HumveePowertrain.Profile TOYOTA_STOCK = new HumveePowertrain.Profile(
      750.0,
      4400.0,
      new double[]{3.6, 2.09, 1.488, 1.0, 0.687, 0.58},
      3.732,
      5.04,
      2.566,
      new double[]{0.0, 750.0, 1000.0, 1300.0, 1600.0, 2000.0, 2400.0, 2800.0, 3000.0, 3400.0, 3800.0, 4200.0, 4400.0},
      new double[]{0.0, 280.0, 360.0, 430.0, 450.0, 450.0, 450.0, 420.0, 400.0, 365.0, 300.0, 200.0, 0.0},
      0.0105,
      700.0,
      -140.0,
      0.1,
      49.6,
      0.6,
      8.0,
      0.02,
      0.9,
      4,
      1500.0,
      1600.0,
      1300.0,
      1.9
   );
   public static final double TOYOTA_SPEED = 0.8333333333333334;
   public static final HumveePowertrain.Profile TOYOTA = quicker(TOYOTA_STOCK, 0.8333333333333334);
   public static final HumveePowertrain.Profile TIGR = new HumveePowertrain.Profile(
      700.0,
      3000.0,
      new double[]{4.42, 2.46, 1.53, 1.0, 0.8},
      4.0,
      6.33,
      1.9,
      new double[]{0.0, 700.0, 1000.0, 1300.0, 1600.0, 2000.0, 2300.0, 2600.0, 2800.0, 3000.0},
      new double[]{0.0, 300.0, 420.0, 480.0, 500.0, 470.0, 440.0, 404.0, 330.0, 0.0},
      0.0116,
      800.0,
      -160.0,
      0.1,
      36.5,
      0.8,
      9.0,
      0.02,
      0.88,
      4,
      1500.0,
      900.0,
      1100.0,
      1.0
   );
   public static final HumveePowertrain.Profile SCORPION = new HumveePowertrain.Profile(
      700.0,
      3000.0,
      new double[]{4.42, 2.46, 1.53, 1.0, 0.8},
      4.0,
      6.25,
      1.9,
      new double[]{0.0, 700.0, 1000.0, 1300.0, 1600.0, 2000.0, 2300.0, 2600.0, 2800.0, 3000.0},
      new double[]{0.0, 354.0, 496.0, 566.0, 590.0, 555.0, 519.0, 477.0, 389.0, 0.0},
      0.0137,
      945.0,
      -190.0,
      0.1,
      33.333333333333336,
      0.9,
      10.0,
      0.022,
      0.88,
      4,
      1500.0,
      900.0,
      1100.0,
      1.0
   );
   public static final HumveePowertrain.Profile MAXXPRO = new HumveePowertrain.Profile(
      700.0,
      2400.0,
      new double[]{3.49, 1.86, 1.41, 1.0, 0.75},
      5.03,
      Math.PI * 9.0 / 4.0,
      2.5,
      new double[]{0.0, 700.0, 1000.0, 1300.0, 1600.0, 1900.0, 2100.0, 2250.0, 2400.0},
      new double[]{0.0, 900.0, 1350.0, 1559.0, 1450.0, 1220.0, 1119.0, 800.0, 0.0},
      0.028,
      1800.0,
      -450.0,
      0.15,
      29.2,
      2.4,
      10.0,
      0.05,
      0.78,
      4,
      1500.0,
      500.0,
      800.0,
      2.4
   );
   public static final HumveePowertrain.Profile PITBIKE = new HumveePowertrain.Profile(
      1700.0,
      10500.0,
      new double[]{2.769, 1.882, 1.4, 1.13},
      2.769,
      12.948348214285716,
      1.0,
      new double[]{0.0, 1500.0, 3000.0, 4500.0, 6000.0, 7000.0, 8000.0, 9000.0, 9500.0, 10000.0, 10500.0},
      new double[]{0.0, 5.0, 7.2, 8.6, 9.6, 9.8, 9.4, 8.4, 7.6, 5.0, 0.0},
      6.06E-5,
      14.0,
      -8.0,
      0.1,
      26.0,
      0.006,
      0.3,
      6.0E-4,
      0.92,
      1,
      6500.0,
      3000.0,
      4000.0,
      1.0
   );
   public static final HumveePowertrain.Profile SCOUT = new HumveePowertrain.Profile(
      800.0,
      4600.0,
      new double[]{2.45, 1.45, 1.0},
      2.2,
      3.54 * ScoutSpec.RADIUS / 0.365,
      2.03,
      new double[]{0.0, 800.0, 1200.0, 2000.0, 2600.0, 3000.0, 3500.0, 4000.0, 4300.0, 4600.0},
      new double[]{0.0, 110.0, 140.0, 162.0, 169.0, 167.0, 160.0, 146.0, 125.0, 0.0},
      0.00263,
      270.0,
      -50.0,
      0.1,
      36.5,
      0.25,
      3.0,
      0.012,
      0.85,
      4,
      1800.0,
      1700.0,
      1200.0,
      2.0
   );
   public static final HumveePowertrain.Profile MERC230 = new HumveePowertrain.Profile(
      800.0,
      5800.0,
      new double[]{3.98, 2.39, 1.46, 1.0},
      5.57,
      3.58 * Merc230Spec.RADIUS / 0.3067,
      1.0,
      new double[]{0.0, 800.0, 1500.0, 2500.0, 3500.0, 4300.0, 5100.0, 5500.0, 5800.0},
      new double[]{0.0, 120.0, 170.0, 195.0, 205.0, 200.0, 187.0, 150.0, 0.0},
      0.00232,
      330.0,
      -60.0,
      0.1,
      49.0,
      0.3,
      4.0,
      0.012,
      0.9,
      2,
      2000.0,
      2200.0,
      1400.0,
      2.0
   );
   public static final HumveePowertrain.Profile UAZ469 = new HumveePowertrain.Profile(
      850.0,
      4500.0,
      new double[]{3.78, 2.6, 1.55, 1.0},
      4.12,
      5.125 * Uaz469Spec.RADIUS / 0.375,
      1.94,
      new double[]{0.0, 850.0, 1300.0, 2000.0, 2400.0, 3000.0, 3500.0, 4000.0, 4300.0, 4500.0},
      new double[]{0.0, 100.0, 135.0, 155.0, 159.0, 156.0, 148.0, 131.0, 110.0, 0.0},
      0.0026,
      270.0,
      -50.0,
      0.1,
      29.2,
      0.25,
      3.0,
      0.012,
      0.85,
      4,
      1700.0,
      1600.0,
      1200.0,
      1.8
   );
   public static final HumveePowertrain.Profile UAZ452 = new HumveePowertrain.Profile(
      850.0,
      4500.0,
      new double[]{3.78, 2.6, 1.55, 1.0},
      4.12,
      5.125 * Uaz452Spec.RADIUS / 0.375,
      1.94,
      new double[]{0.0, 850.0, 1300.0, 2000.0, 2400.0, 3000.0, 3500.0, 4000.0, 4300.0, 4500.0},
      new double[]{0.0, 100.0, 135.0, 155.0, 159.0, 156.0, 148.0, 131.0, 110.0, 0.0},
      0.0026,
      270.0,
      -50.0,
      0.1,
      27.8,
      0.27,
      3.0,
      0.012,
      0.85,
      4,
      1700.0,
      1600.0,
      1200.0,
      1.8
   );
   public static final HumveePowertrain.Profile VAZ2107 = new HumveePowertrain.Profile(
      850.0,
      6000.0,
      new double[]{3.67, 2.1, 1.36, 1.0, 0.82},
      3.53,
      4.3 * Vaz2107Spec.RADIUS / 0.287,
      1.0,
      new double[]{0.0, 850.0, 1500.0, 2500.0, 3400.0, 4300.0, 5000.0, 5600.0, 6000.0},
      new double[]{0.0, 70.0, 95.0, 110.0, 116.0, 112.0, 105.0, 95.0, 0.0},
      0.0022,
      300.0,
      -55.0,
      0.1,
      40.3,
      0.2,
      3.0,
      0.01,
      0.9,
      2,
      2300.0,
      2200.0,
      1500.0,
      1.6
   );
   public static final HumveePowertrain.Profile PAZ3205 = new HumveePowertrain.Profile(
      600.0,
      3800.0,
      new double[]{6.55, 3.09, 1.71, 1.0},
      7.77,
      6.83 * Paz3205Spec.RADIUS / 0.475,
      1.0,
      new double[]{0.0, 600.0, 1000.0, 1500.0, 2000.0, 2500.0, 3000.0, 3400.0, 3600.0, 3800.0},
      new double[]{0.0, 200.0, 240.0, 270.0, 284.0, 284.0, 270.0, 250.0, 200.0, 0.0},
      0.0072,
      580.0,
      -130.0,
      0.1,
      25.0,
      0.45,
      5.0,
      0.018,
      0.82,
      2,
      1800.0,
      1200.0,
      1100.0,
      1.9
   );
   public static final HumveePowertrain.Profile GAZELLE = new HumveePowertrain.Profile(
      800.0,
      4500.0,
      new double[]{4.05, 2.34, 1.395, 1.0, 0.849},
      3.51,
      5.125 * GazelleSpec.RADIUS / 0.335,
      1.0,
      new double[]{0.0, 800.0, 1500.0, 2000.0, 2500.0, 3000.0, 3500.0, 4000.0, 4300.0, 4500.0},
      new double[]{0.0, 150.0, 195.0, 212.0, 220.0, 215.0, 203.0, 187.0, 150.0, 0.0},
      0.0042,
      400.0,
      -70.0,
      0.1,
      34.72222222222222,
      0.25,
      3.5,
      0.012,
      0.88,
      2,
      2000.0,
      1800.0,
      1300.0,
      1.8
   );
   public static final HumveePowertrain.Profile LANDCRUISER = new HumveePowertrain.Profile(
      700.0,
      4000.0,
      new double[]{2.95, 1.53, 1.0, 0.716},
      2.678,
      4.1 * LandCruiserSpec.RADIUS / 0.385,
      2.488,
      new double[]{0.0, 700.0, 1200.0, 1800.0, 2400.0, 3000.0, 3600.0, 3800.0, 4000.0},
      new double[]{0.0, 220.0, 320.0, 360.0, 355.0, 345.0, 326.0, 250.0, 0.0},
      0.0082,
      650.0,
      -130.0,
      0.1,
      47.22222222222222,
      0.5,
      5.0,
      0.02,
      0.88,
      4,
      1700.0,
      1500.0,
      1100.0,
      2.0
   );
   public static final HumveePowertrain.Profile SUBURBAN = new HumveePowertrain.Profile(
      600.0,
      5600.0,
      new double[]{3.059, 1.625, 1.0, 0.696},
      2.29,
      3.73 * SuburbanSpec.RADIUS / 0.378,
      2.72,
      new double[]{0.0, 600.0, 1500.0, 2500.0, 3200.0, 4000.0, 4600.0, 5200.0, 5500.0, 5600.0},
      new double[]{0.0, 300.0, 380.0, 415.0, 430.0, 441.0, 425.0, 390.0, 300.0, 0.0},
      0.0083,
      700.0,
      -150.0,
      0.1,
      44.44444444444444,
      0.45,
      5.0,
      0.02,
      0.87,
      4,
      1800.0,
      2200.0,
      1300.0,
      2.0
   );
   public static final HumveePowertrain.Profile MUSTANG69 = new HumveePowertrain.Profile(
      700.0,
      6100.0,
      new double[]{2.46, 1.46, 1.0},
      2.18,
      3.5 * MustangSpec.RADIUS / 0.3345,
      1.0,
      new double[]{0.0, 700.0, 1500.0, 2400.0, 3400.0, 4300.0, 4800.0, 5200.0, 5700.0, 6100.0},
      new double[]{0.0, 300.0, 470.0, 570.0, 597.0, 525.0, 490.0, 459.0, 330.0, 0.0},
      0.00677,
      950.0,
      -180.0,
      0.1,
      54.5,
      0.55,
      8.0,
      0.02,
      0.88,
      2,
      2200.0,
      2800.0,
      1500.0,
      1.0
   );
   public static final HumveePowertrain.Profile QUAD = new HumveePowertrain.Profile(
      1500.0,
      7400.0,
      new double[]{2.6, 1.7, 1.2},
      2.6,
      7.0 * QuadSpec.RADIUS / 0.32,
      1.8,
      new double[]{0.0, 1000.0, 2000.0, 3000.0, 4000.0, 5000.0, 6000.0, 6500.0, 7000.0, 7400.0},
      new double[]{0.0, 14.0, 20.0, 24.0, 28.0, 30.0, 29.0, 27.3, 22.0, 0.0},
      1.94E-4,
      48.0,
      -9.0,
      0.1,
      26.5,
      0.03,
      0.5,
      0.0015,
      0.85,
      4,
      4500.0,
      1500.0,
      3000.0,
      1.0
   );
   public static final HumveePowertrain.Profile BRDM2 = new HumveePowertrain.Profile(
      600.0,
      3800.0,
      new double[]{6.55, 3.09, 1.71, 1.0},
      7.77,
      9.555090196078432,
      2.08,
      new double[]{0.0, 600.0, 1000.0, 1500.0, 2000.0, 2500.0, 3000.0, 3400.0, 3650.0, 3800.0},
      new double[]{0.0, 240.0, 285.0, 320.0, 340.0, 350.0, 335.0, 295.0, 260.0, 0.0},
      0.0075,
      550.0,
      -130.0,
      0.1,
      27.5,
      0.5,
      6.0,
      0.02,
      0.82,
      4,
      1800.0,
      1300.0,
      1200.0,
      1.0
   );
   public static final HumveePowertrain.Profile URAL4320 = new HumveePowertrain.Profile(
      600.0,
      2930.0,
      new double[]{5.62, 2.89, 1.64, 1.0, 0.724},
      5.3,
      11.738486842105265,
      1.5769230769230766,
      new double[]{0.0, 600.0, 1000.0, 1300.0, 1500.0, 1800.0, 2200.0, 2600.0, 2800.0, 2930.0},
      new double[]{0.0, 420.0, 560.0, 620.0, 637.0, 637.0, 605.0, 566.0, 450.0, 0.0},
      0.0127,
      1000.0,
      -220.0,
      0.15,
      24.72222222222222,
      2.4,
      10.0,
      0.05,
      0.78,
      6,
      1500.0,
      500.0,
      800.0,
      1.0
   );
   public static final HumveePowertrain.Profile BTR80UP = new HumveePowertrain.Profile(
      600.0,
      2900.0,
      new double[]{7.82, 4.03, 2.5, 1.53, 1.0},
      7.38,
      7.147362385321101,
      2.0,
      new double[]{0.0, 600.0, 1000.0, 1300.0, 1600.0, 1800.0, 2200.0, 2600.0, 2800.0, 2900.0},
      new double[]{0.0, 520.0, 760.0, 900.0, 950.0, 950.0, 900.0, 811.0, 600.0, 0.0},
      0.019,
      1500.0,
      -320.0,
      0.15,
      28.88888888888889,
      2.8,
      12.0,
      0.05,
      0.75,
      8,
      1500.0,
      500.0,
      800.0,
      1.0
   );
   public static final HumveePowertrain.Profile SPRUTB = new HumveePowertrain.Profile(
      900.0,
      4400.0,
      new double[]{2.4, 1.5, 1.0},
      2.4,
      63.0,
      1.5,
      new double[]{0.0, 900.0, 1500.0, 2000.0, 2800.0, 3600.0, 4200.0, 4400.0},
      new double[]{0.0, 50.0, 62.0, 70.0, 75.0, 70.0, 60.0, 0.0},
      0.0017,
      120.0,
      -20.0,
      0.1,
      4.444444444444445,
      0.08,
      2.0,
      0.004,
      0.8,
      2,
      3600.0,
      600.0,
      1800.0,
      1.0
   );
   public static final HumveePowertrain.Profile KAMAZ4350 = new HumveePowertrain.Profile(
      600.0,
      2550.0,
      new double[]{7.82, 4.03, 2.5, 1.53, 1.0, 0.815},
      7.38,
      7.611877118644069,
      1.8451472191930205,
      new double[]{0.0, 600.0, 1000.0, 1200.0, 1400.0, 1600.0, 1800.0, 2000.0, 2200.0, 2400.0, 2550.0},
      new double[]{0.0, 600.0, 820.0, 890.0, 912.0, 905.0, 870.0, 820.0, 764.0, 600.0, 0.0},
      0.0182,
      1450.0,
      -310.0,
      0.15,
      28.88888888888889,
      2.6,
      12.0,
      0.05,
      0.76,
      4,
      1400.0,
      500.0,
      800.0,
      1.0
   );
   public static final HumveePowertrain.Profile BM21 = new HumveePowertrain.Profile(
      550.0,
      3500.0,
      new double[]{6.17, 3.4, 1.79, 1.0, 0.78},
      6.69,
      15.065104166666668,
      1.6538461538461537,
      new double[]{0.0, 550.0, 1000.0, 1400.0, 1800.0, 2000.0, 2400.0, 2800.0, 3200.0, 3400.0, 3500.0},
      new double[]{0.0, 330.0, 420.0, 452.0, 465.0, 465.0, 452.0, 428.0, 395.0, 300.0, 0.0},
      0.01,
      900.0,
      -200.0,
      0.13,
      21.944444444444443,
      2.0,
      8.0,
      0.04,
      0.78,
      6,
      1800.0,
      1300.0,
      1100.0,
      1.0
   );
   public static final HumveePowertrain.Profile HIMARS = new HumveePowertrain.Profile(
      700.0,
      2600.0,
      new double[]{6.93, 4.18, 2.24, 1.69, 1.2, 0.9, 0.78},
      5.0,
      9.750000000000002,
      1.0,
      new double[]{0.0, 700.0, 1000.0, 1200.0, 1440.0, 1700.0, 2000.0, 2200.0, 2400.0, 2500.0, 2600.0},
      new double[]{0.0, 620.0, 980.0, 1110.0, 1166.0, 1150.0, 1085.0, 1035.0, 979.0, 560.0, 0.0},
      0.0235,
      1850.0,
      -390.0,
      0.15,
      26.11111111111111,
      2.7,
      12.0,
      0.05,
      0.76,
      6,
      1500.0,
      500.0,
      900.0,
      2.0
   );
   private final HumveePowertrain.Profile profile;
   private boolean running;
   private boolean reverse;
   private boolean lowRange;
   private int gear;
   private double omega;
   private double shiftTime;
   private double combustionWork;
   private double crankTravel;

   static HumveePowertrain.Profile quicker(HumveePowertrain.Profile p, double k) {
      if (k > 0.0 && Double.isFinite(k)) {
         double kk = k * k;
         double[] torque = (double[])p.torqueNm().clone();

         for (int i = 0; i < torque.length; i++) {
            torque[i] *= kk;
         }

         return new HumveePowertrain.Profile(
            p.idleRpm(),
            p.limitRpm(),
            p.ratios(),
            p.reverseRatio(),
            p.finalDrive() / k,
            p.lowRange(),
            p.torqueRpm(),
            torque,
            p.converterCapacity() * kk,
            p.converterMaximum() * kk,
            p.converterMinimum() * kk,
            p.converterSlipKnee(),
            p.governorSpeed() * k,
            p.inertia() * kk,
            p.frictionBase(),
            p.frictionPerRadian(),
            p.efficiency(),
            p.wheels(),
            p.upshiftRpm(),
            p.upshiftPerPedal(),
            p.downshiftRpm(),
            p.converterStallRatio()
         );
      } else {
         throw new IllegalArgumentException("Speed scale");
      }
   }

   public HumveePowertrain() {
      this(HUMVEE);
   }

   public HumveePowertrain(HumveePowertrain.Profile profile) {
      this.profile = Objects.requireNonNull(profile);
   }

   public HumveePowertrain.Profile profile() {
      return this.profile;
   }

   public void start() {
      this.running = true;
      this.omega = this.profile.idleRpm() * Math.PI / 30.0;
   }

   public void stop() {
      this.running = false;
   }

   public HumveePowertrain.Burn takeBurn() {
      HumveePowertrain.Burn burn = new HumveePowertrain.Burn(this.combustionWork, this.crankTravel);
      this.combustionWork = this.crankTravel = 0.0;
      return burn;
   }

   public boolean running() {
      return this.running;
   }

   public void direction(boolean backwards, double speed) {
      if (Math.abs(speed) > 0.5) {
         throw new IllegalArgumentException("Change direction only when stopped");
      } else {
         this.reverse = backwards;
         this.gear = 0;
      }
   }

   public boolean reverse() {
      return this.reverse;
   }

   public boolean lowRange() {
      return this.lowRange;
   }

   public void range(boolean low, double speed) {
      if (Math.abs(speed) > 0.5) {
         throw new IllegalArgumentException("Change transfer range only when stopped");
      } else {
         this.lowRange = low;
      }
   }

   public static double torqueCurve(double rpm) {
      return torqueCurve(HUMVEE, rpm);
   }

   public static double torqueCurve(HumveePowertrain.Profile profile, double rpm) {
      double[] r = profile.torqueRpm();
      double[] t = profile.torqueNm();
      if (Double.isFinite(rpm) && !(rpm < 0.0)) {
         for (int i = 1; i < r.length; i++) {
            if (rpm <= r[i]) {
               return t[i - 1] + (t[i] - t[i - 1]) * (rpm - r[i - 1]) / (r[i] - r[i - 1]);
            }
         }

         return 0.0;
      } else {
         throw new IllegalArgumentException("Engine RPM");
      }
   }

   public HumveePowertrain.Output step(double dt, double pedal, double wheelOmega, double speed, boolean neutral) {
      if (Double.isFinite(dt)
         && !(dt <= 0.0)
         && !(dt > 0.05)
         && Double.isFinite(pedal)
         && !(pedal < 0.0)
         && !(pedal > 1.0)
         && Double.isFinite(wheelOmega)
         && Double.isFinite(speed)) {
         HumveePowertrain.Profile p = this.profile;
         double[] ratios = p.ratios();
         double rpm = this.omega * 30.0 / Math.PI;
         double turbineRpm = Math.abs(wheelOmega) * ratios[this.gear] * p.finalDrive() * (this.lowRange ? p.lowRange() : 1.0) * 30.0 / Math.PI;
         if (!this.reverse && !neutral && this.shiftTime <= 0.0) {
            double upshiftRpm = p.upshiftRpm() + p.upshiftPerPedal() * pedal;
            if (turbineRpm > upshiftRpm && this.gear < ratios.length - 1) {
               this.gear++;
               this.shiftTime = 0.3;
            } else if (turbineRpm < p.downshiftRpm() && this.gear > 0) {
               this.gear--;
               this.shiftTime = 0.3;
            }
         }

         this.shiftTime = Math.max(0.0, this.shiftTime - dt);
         double ratio = (this.reverse ? -p.reverseRatio() : ratios[this.gear]) * p.finalDrive() * (this.lowRange ? p.lowRange() : 1.0);
         double shaft = wheelOmega * ratio;
         double slip = this.omega - shaft;
         double converter = neutral
            ? 0.0
            : Math.max(
               p.converterMinimum(),
               Math.min(
                  p.converterMaximum(),
                  Math.signum(slip)
                     * p.converterCapacity()
                     * this.omega
                     * this.omega
                     * Math.min(1.0, Math.abs(slip) / (Math.max(1.0, this.omega) * p.converterSlipKnee()))
               )
            );
         double clutch = this.shiftTime > 0.0 ? 0.2 : 1.0;
         converter *= clutch;
         double multiplication = slip > 0.0 && this.omega > 1.0E-6
            ? 1.0 + (p.converterStallRatio() - 1.0) * Math.max(0.0, 1.0 - Math.max(0.0, shaft / this.omega) / 0.87)
            : 1.0;
         double governor = Math.max(0.0, Math.min(1.0, (p.governorSpeed() - Math.abs(speed)) / 2.5));
         double idle = this.running ? Math.max(0.0, Math.min(1.0, (p.idleRpm() - rpm) * 0.015)) : 0.0;
         double combustion = this.running ? torqueCurve(p, rpm) * Math.max(idle, pedal * governor) : 0.0;
         double friction = this.omega > 0.0 ? p.frictionBase() + p.frictionPerRadian() * this.omega : 0.0;
         if (this.running) {
            this.combustionWork = this.combustionWork + combustion * this.omega * dt;
            this.crankTravel = this.crankTravel + this.omega * dt;
         }

         this.omega = Math.max(0.0, Math.min(p.limitRpm() * Math.PI / 30.0, this.omega + (combustion - converter - friction) * dt / p.inertia()));
         double wheelTorque = !this.running && !(this.omega > 1.0) ? 0.0 : converter * multiplication * ratio * p.efficiency() / p.wheels();
         if (pedal <= 0.0 && converter > 0.0) {
            wheelTorque = 0.0;
         }

         return new HumveePowertrain.Output(wheelTorque, this.omega * 30.0 / Math.PI, this.reverse ? -1 : this.gear + 1, this.running);
      } else {
         throw new IllegalArgumentException("Powertrain input");
      }
   }

   public record Burn(double joules, double radians) {
   }

   public record Output(double torquePerWheel, double rpm, int gear, boolean running) {
   }

   public record Profile(
      double idleRpm,
      double limitRpm,
      double[] ratios,
      double reverseRatio,
      double finalDrive,
      double lowRange,
      double[] torqueRpm,
      double[] torqueNm,
      double converterCapacity,
      double converterMaximum,
      double converterMinimum,
      double converterSlipKnee,
      double governorSpeed,
      double inertia,
      double frictionBase,
      double frictionPerRadian,
      double efficiency,
      int wheels,
      double upshiftRpm,
      double upshiftPerPedal,
      double downshiftRpm,
      double converterStallRatio
   ) {
      public Profile(
         double idleRpm,
         double limitRpm,
         double[] ratios,
         double reverseRatio,
         double finalDrive,
         double lowRange,
         double[] torqueRpm,
         double[] torqueNm,
         double converterCapacity,
         double converterMaximum,
         double converterMinimum,
         double converterSlipKnee,
         double governorSpeed,
         double inertia,
         double frictionBase,
         double frictionPerRadian,
         double efficiency,
         int wheels,
         double upshiftRpm,
         double upshiftPerPedal,
         double downshiftRpm,
         double converterStallRatio
      ) {
         if (ratios.length >= 1 && torqueRpm.length == torqueNm.length && torqueRpm.length >= 2 && wheels >= 1 && inertia > 0.0 && converterStallRatio >= 1.0) {
            this.idleRpm = idleRpm;
            this.limitRpm = limitRpm;
            this.ratios = ratios;
            this.reverseRatio = reverseRatio;
            this.finalDrive = finalDrive;
            this.lowRange = lowRange;
            this.torqueRpm = torqueRpm;
            this.torqueNm = torqueNm;
            this.converterCapacity = converterCapacity;
            this.converterMaximum = converterMaximum;
            this.converterMinimum = converterMinimum;
            this.converterSlipKnee = converterSlipKnee;
            this.governorSpeed = governorSpeed;
            this.inertia = inertia;
            this.frictionBase = frictionBase;
            this.frictionPerRadian = frictionPerRadian;
            this.efficiency = efficiency;
            this.wheels = wheels;
            this.upshiftRpm = upshiftRpm;
            this.upshiftPerPedal = upshiftPerPedal;
            this.downshiftRpm = downshiftRpm;
            this.converterStallRatio = converterStallRatio;
         } else {
            throw new IllegalArgumentException("Powertrain profile");
         }
      }

      public int gears() {
         return this.ratios.length;
      }

      public double idleWork() {
         double w = this.idleRpm * Math.PI / 30.0;
         return (this.frictionBase + this.frictionPerRadian * w) * w;
      }
   }
}
