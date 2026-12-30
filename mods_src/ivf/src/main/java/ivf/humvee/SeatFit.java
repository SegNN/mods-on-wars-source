package ivf.humvee;

import ivf.physics.math.Vec3;

public record SeatFit(double back, double up, double recline, double ahead, double down) {
   private static final SeatFit URAL_DRIVER = new SeatFit(-0.116, 0.0, 0.07, 0.478, 0.32);
   private static final SeatFit URAL_CAB = new SeatFit(-0.116, 0.0, 0.15, 0.471, 0.323);
   private static final SeatFit URAL_BENCH = new SeatFit(-0.226, -0.079, 0.052, 0.345, 0.4);
   private static final SeatFit M939_DRIVER = new SeatFit(-0.248, 0.176, 0.122, 0.43, 0.336);
   private static final SeatFit M939_CAB = new SeatFit(-0.267, 0.176, 0.087, 0.345, 0.4);
   private static final SeatFit M939_MIDDLE = new SeatFit(-0.228, 0.176, 0.14, 0.5, 0.31);
   private static final SeatFit M939_BENCH = new SeatFit(-0.278, -0.079, 0.052, 0.43, 0.336);
   private static final SeatFit TOYOTA_CAB = new SeatFit(-0.278, 0.0, 0.087, 0.488, 0.316);
   private static final SeatFit UAZ452_BENCH = new SeatFit(-0.216, 0.0, 0.052, 0.412, 0.34);
   private static final SeatFit VAZ_FRONT = new SeatFit(-0.078, 0.0, 0.192, 0.575, 0.26);
   private static final SeatFit KAMAZ_CAB = new SeatFit(0.0, 0.0, 0.052, 0.481, 0.319);
   private static final SeatFit KAMAZ_MIDDLE = new SeatFit(0.019, 0.0, 0.059, 0.575, 0.26);
   private static final SeatFit KAMAZ_BENCH = new SeatFit(-0.226, -0.079, 0.052, 0.345, 0.4);
   private static final SeatFit SCORPION_CAB = new SeatFit(-0.133, 0.0, 0.05, 0.405, 0.341);
   private static final SeatFit SCORPION_BENCH = new SeatFit(-0.222, -0.079, 0.042, 0.345, 0.4);
   private static final SeatFit HIMARS_DRIVER = new SeatFit(-0.143, -0.029, 0.052, 0.445, 0.332);
   private static final SeatFit HIMARS_CREW = new SeatFit(-0.143, -0.029, 0.122, 0.445, 0.332);
   private static final SeatFit HIMARS_MIDDLE = new SeatFit(-0.143, -0.029, 0.122, 0.427, 0.337);
   private static final SeatFit TIGR_DRIVER = new SeatFit(-0.165, -0.034, 0.07, 0.407, 0.341);
   private static final SeatFit TIGR_FRONT = new SeatFit(-0.165, 0.045, 0.07, 0.437, 0.334);
   private static final SeatFit TIGR_SECOND = new SeatFit(-0.162, 0.033, 0.07, 0.435, 0.335);
   private static final SeatFit TIGR_BENCH = new SeatFit(-0.135, 0.033, 0.175, 0.437, 0.334);
   private static final SeatFit MAXX_DRIVER = new SeatFit(-0.049, -0.059, 0.157, 0.442, 0.333);
   private static final SeatFit MAXX_CAB = new SeatFit(-0.043, 0.0, 0.157, 0.465, 0.325);
   private static final SeatFit MAXX_LEFT = new SeatFit(-0.038, 0.0, 0.157, 0.43, 0.336);
   private static final SeatFit MAXX_RIGHT = MAXX_LEFT;
   private static final SeatFit BRDM_CREW = new SeatFit(-0.137, 0.012, 0.122, 0.43, 0.336);
   private static final SeatFit BRDM_REAR = new SeatFit(-0.137, 0.012, 0.122, 0.43, 0.336);
   private static final SeatFit BTR_DRIVER = new SeatFit(-0.16, 0.049, 0.017, 0.345, 0.4);
   private static final SeatFit BTR_COMMANDER = new SeatFit(-0.191, 0.049, 0.041, 0.345, 0.4);
   private static final SeatFit BTR_SIDE = new SeatFit(-0.257, 0.049, 0.122, 0.43, 0.336);
   private static final SeatFit BTR_LEFT = new SeatFit(0.002, 0.0, 0.052, 0.345, 0.4);
   private static final SeatFit BTR_RIGHT = new SeatFit(0.003, 0.0, 0.052, 0.345, 0.4);
   private static final SeatFit VARTA_DRIVER = new SeatFit(-0.051, -0.055, 0.157, 0.444, 0.332);
   private static final SeatFit VARTA_CAB = new SeatFit(-0.044, 0.0, 0.157, 0.436, 0.334);
   private static final SeatFit VARTA_BACKWARD = new SeatFit(-0.049, 0.045, 0.157, 0.441, 0.333);
   private static final SeatFit VARTA_BENCH = new SeatFit(-0.033, 0.045, 0.122, 0.425, 0.337);

   public static SeatFit of(HumveeVariant vehicle, int seat) {
      if (seat >= 0 && seat < vehicle.seats().size()) {
         return switch (vehicle) {
            case URAL4320 -> seat == 0 ? URAL_DRIVER : (seat <= 2 ? URAL_CAB : (seat <= 20 ? URAL_BENCH : null));
            case SCORPION_AGS, SCORPION_KORD -> seat <= 1 ? SCORPION_CAB : (seat <= 7 ? SCORPION_BENCH : null);
            case KAMAZ4350 -> seat <= 1 ? KAMAZ_CAB : (seat == 2 ? KAMAZ_MIDDLE : (seat <= 22 ? KAMAZ_BENCH : null));
            case URAL4320_S60, BM21 -> seat == 0 ? URAL_DRIVER : (seat <= 2 ? URAL_CAB : null);
            case HIMARS -> seat == 0 ? HIMARS_DRIVER : (seat == 1 ? HIMARS_CREW : HIMARS_MIDDLE);
            case M939 -> seat == 0 ? M939_DRIVER : (seat == 1 ? M939_CAB : (seat == 2 ? M939_MIDDLE : (seat <= 20 ? M939_BENCH : null)));
            case TOYOTA -> seat <= 1 ? TOYOTA_CAB : null;
            case UAZ452 -> seat >= 2 ? UAZ452_BENCH : null;
            case VAZ2107 -> seat <= 1 ? VAZ_FRONT : null;
            case TIGR_M, TIGR_M1 -> seat == 0 ? TIGR_DRIVER : (seat == 1 ? TIGR_FRONT : (seat <= 3 ? TIGR_SECOND : (seat <= 8 ? TIGR_BENCH : null)));
            case MAXXPRO, MAXXPRO_M2, MAXXPRO_DSHK, MAXXPRO_MK19 -> seat == 0
               ? MAXX_DRIVER
               : (seat == 1 ? MAXX_CAB : (seat <= 3 ? MAXX_LEFT : (seat <= 5 ? MAXX_RIGHT : null)));
            case BRDM2 -> seat <= 1 ? BRDM_CREW : (seat == 3 ? BRDM_REAR : null);
            case BTR80UP, BTR80A -> seat == 0
               ? BTR_DRIVER
               : (seat == 1 ? BTR_COMMANDER : (seat == 2 ? null : (seat == 3 ? BTR_SIDE : (seat <= 6 ? BTR_LEFT : (seat <= 9 ? BTR_RIGHT : null)))));
            case VARTA, VARTA_DSHK, VARTA_M2, VARTA_MK19 -> seat == 0
               ? VARTA_DRIVER
               : (seat == 1 ? VARTA_CAB : (seat <= 3 ? VARTA_BACKWARD : (seat <= 9 ? VARTA_BENCH : null)));
            default -> null;
         };
      } else {
         return null;
      }
   }

   public Vec3 shift(double facingDegrees) {
      if (!Double.isNaN(facingDegrees) && facingDegrees != 0.0) {
         double f = Math.toRadians(facingDegrees);
         return new Vec3(-Math.sin(f) * this.back, this.up, Math.cos(f) * this.back);
      } else {
         return new Vec3(0.0, this.up, this.back);
      }
   }
}
