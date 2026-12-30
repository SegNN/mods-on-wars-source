package com.flpv.convoy.drive;

public final class CarController {
   public static final double CRUISE = 13.0;
   public static final double CATCH_UP = 1.25;
   public static final double LAT_ACCEL = 2.6;
   public static final double BRAKE_PLAN = 2.2;
   public static final double V_CORNER_MIN = 3.5;
   public static final double END_MARGIN = 1.5;
   public static final double LD_MIN = 5.5;
   public static final double LD_GAIN = 0.55;
   public static final double LD_MAX = 26.0;
   public static final double STEER_RATE_LOW = 2.6;
   public static final double STEER_RATE_HIGH = 0.9;
   public static final double STEER_RATE_SPEED = 18.0;
   public static final double MIN_GAP = 7.0;
   public static final double TIME_GAP = 0.7;
   public static final double STOP_GAP = 3.5;
   public static final double STUCK_TIME = 3.5;
   public static final double STUCK_MOVE = 1.0;
   public static final double REVERSE_TIME = 2.6;
   public static final double REVERSE_MORE = 0.8;
   public static final int MAX_ATTEMPTS = 4;
   public static final double PROGRESS_RESET = 20.0;
   public static final double OFF_PATH = 45.0;
   public static final double OFF_PATH_TIME = 6.0;
   public static final double ENTITY_STOP = 6.0;
   public static final double LATERAL_RATE = 1.6;
   public static final double AVOID_SPEED = 7.0;
   private static final double CREEP = 1.2;
   public static final double LEDGE_SPEED = 7.0;
   public static final double LEDGE_RISE = 0.6;
   public static final double LEDGE_BRAKE_FROM = 3.0;
   private final SplinePath path;
   private double wheelbase = 3.2;
   private double maxWheel = 0.55;
   private double vMax;
   private double cruise = 13.0;
   private final LongitudinalControl lon = new LongitudinalControl();
   private final PurePursuit.SteerFilter filter = new PurePursuit.SteerFilter();
   private final GapController gapCtl = new GapController();
   private CarController.Mode mode = CarController.Mode.DRIVE;
   private double s = Double.NaN;
   private double stuckT;
   private double modeT;
   private double offPathT;
   private double anchorX = Double.NaN;
   private double anchorZ;
   private double sAtAttempt;
   private int attempts;
   private boolean finished;
   private boolean broken;
   private boolean started;
   private double lateralWanted;
   private double lateralNow;
   private double ledgeDist = 1.0E9;
   private double ledgeRise;
   private double throttle;
   private double brake;
   private double steer;
   private boolean parking = true;
   private boolean reverse;

   public CarController(SplinePath var1) {
      this.path = var1;
   }

   public void setVehicle(double var1, double var3, double var5) {
      if (var1 > 0.5) {
         this.wheelbase = var1;
      }

      if (var3 > 0.05) {
         this.maxWheel = var3;
      }

      this.vMax = Math.max(0.0, var5);
      this.cruise = this.vMax > 1.0 ? Math.min(13.0, 0.8 * this.vMax) : 13.0;
   }

   public double s() {
      return this.s;
   }

   public void setLateral(double var1) {
      this.lateralWanted = var1;
   }

   public void setLedge(double var1, double var3) {
      this.ledgeDist = var1;
      this.ledgeRise = var3;
   }

   public double lateral() {
      return this.lateralNow;
   }

   public double throttle() {
      return this.throttle;
   }

   public double brake() {
      return this.brake;
   }

   public double steer() {
      return this.steer;
   }

   public boolean parking() {
      return this.parking;
   }

   public boolean reverse() {
      return this.reverse;
   }

   public boolean finished() {
      return this.finished;
   }

   public boolean broken() {
      return this.broken;
   }

   public CarController.Mode mode() {
      return this.mode;
   }

   public int attempts() {
      return this.attempts;
   }

   public double commandedSpeed() {
      return this.lon.command();
   }

   public double cruise() {
      return this.cruise;
   }

   public void step(
      double var1, double var3, double var5, double var7, double var9, boolean var11, double var12, double var14, double var16, double var18, double var20
   ) {
      double var22 = Math.cos(var5);
      double var24 = Math.sin(var5);
      double var26 = this.s;
      this.s = Double.isNaN(var26) ? this.path.project(var1, var3, Double.NaN, 0.0, 0.0) : this.path.project(var1, var3, var26, 12.0, 30.0);
      if (this.path.lastDistance() > 25.0 && !Double.isNaN(var26)) {
         this.s = this.path.project(var1, var3, Double.NaN, 0.0, 0.0);
      }

      if (!this.started) {
         this.started = true;
         this.lon.reset(Math.max(0.0, var7));
         this.filter.reset(0.0);
         this.sAtAttempt = this.s;
      }

      if (this.path.lastDistance() > 45.0) {
         this.offPathT += var9;
         if (this.offPathT > 6.0) {
            this.broken = true;
         }
      } else {
         this.offPathT = 0.0;
      }

      if (Double.isNaN(this.anchorX)) {
         this.anchorX = var1;
         this.anchorZ = var3;
      }

      this.modeT += var9;
      double var28 = this.wheelbase * 0.5;
      double var30 = Math.max(0.0, this.s - var28);
      double var32 = PurePursuit.lookahead(var7, 5.5, 0.55, 26.0);
      double var34 = Math.min(this.path.length(), var30 + var32);
      double var36 = this.path.x(var34);
      double var38 = this.path.z(var34);
      double var40 = 1.6 * var9;
      this.lateralNow = this.lateralNow + Math.max(-var40, Math.min(var40, this.lateralWanted - this.lateralNow));
      if (Math.abs(this.lateralNow) > 0.01) {
         double var42 = this.path.x(Math.min(this.path.length(), var34 + 1.0)) - this.path.x(Math.max(0.0, var34 - 1.0));
         double var44 = this.path.z(Math.min(this.path.length(), var34 + 1.0)) - this.path.z(Math.max(0.0, var34 - 1.0));
         double var46 = Math.hypot(var42, var44);
         if (var46 > 1.0E-6) {
            var36 += -var44 / var46 * this.lateralNow;
            var38 += var42 / var46 * this.lateralNow;
         }
      }

      double var52 = var1 - var22 * var28;
      double var53 = var3 - var24 * var28;
      double var54 = PurePursuit.bearing(var52, var53, var5, var36, var38);
      switch (this.mode) {
         case DRIVE:
            this.drive(var1, var3, var7, var9, var11, var12, var14, var16, var18, var52, var53, var5, var36, var38, var54);
            break;
         case STOP_FOR_REVERSE:
            this.holdStill(var7, var9);
            if (Math.abs(var7) < 0.4 || this.modeT > 3.0) {
               this.mode = CarController.Mode.REVERSING;
               this.modeT = 0.0;
               this.reverse = true;
            }
            break;
         case REVERSING:
            double var48 = -Math.max(-1.0, Math.min(1.0, 2.0 * var54)) * 0.85;
            this.steer = this.filter.step(var48, var7, var9, 2.6, 2.6, 18.0);
            this.throttle = 0.55;
            this.brake = 0.0;
            this.parking = false;
            double var50 = 2.6 + 0.8 * (this.attempts - 1);
            if (this.modeT > var50 || var20 < 2.0) {
               this.mode = CarController.Mode.STOP_FOR_DRIVE;
               this.modeT = 0.0;
               this.throttle = 0.0;
            }
            break;
         case STOP_FOR_DRIVE:
            this.holdStill(var7, var9);
            if (Math.abs(var7) < 0.4 || this.modeT > 3.0) {
               this.mode = CarController.Mode.DRIVE;
               this.modeT = 0.0;
               this.reverse = false;
               this.lon.reset(0.0);
               this.gapCtl.reset();
               this.stuckT = 0.0;
               this.anchorX = var1;
               this.anchorZ = var3;
            }
      }
   }

   public void resume() {
      this.mode = CarController.Mode.DRIVE;
      this.modeT = 0.0;
      this.reverse = false;
      this.stuckT = 0.0;
      this.attempts = 0;
      this.lon.reset(0.0);
      this.gapCtl.reset();
      this.anchorX = Double.NaN;
      this.lateralWanted = 0.0;
      this.offPathT = 0.0;
   }

   public void rejoin(double var1, double var3, double var5, double var7) {
      this.mode = CarController.Mode.DRIVE;
      this.modeT = 0.0;
      this.reverse = false;
      this.stuckT = 0.0;
      this.attempts = 0;
      this.offPathT = 0.0;
      this.lon.reset(Math.max(0.0, var5));
      this.gapCtl.reset();
      this.filter.reset(var7);
      this.anchorX = Double.NaN;
      this.lateralWanted = 0.0;
      this.lateralNow = 0.0;
      this.s = this.path.project(var1, var3, Double.NaN, 0.0, 0.0);
      this.sAtAttempt = this.s;
   }

   private void holdStill(double var1, double var3) {
      this.throttle = 0.0;
      this.brake = 1.0;
      this.parking = false;
      this.steer = this.filter.step(0.0, var1, var3, 2.6, 2.6, 18.0);
      this.lon.reset(0.0);
   }

   private void drive(
      double var1,
      double var3,
      double var5,
      double var7,
      boolean var9,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22,
      double var24,
      double var26,
      double var28
   ) {
      double var30 = var9 ? this.cruise : this.cruise * 1.25;
      double var32 = SpeedProfile.target(this.path, this.s, var5, var30, 2.6, 2.2, 3.5, 1.5);
      boolean var34 = false;
      if (!var9 && var10 < 1.0E8) {
         double var35 = GapController.desiredGap(7.0, 0.7, var5);
         double var37 = this.gapCtl.speed(var10, var35, var12, var7);
         if (var10 < 3.5) {
            var37 = 0.0;
         }

         if (var37 < 1.5) {
            var34 = true;
         }

         var32 = Math.min(var32, var37);
      }

      if (var16 < 1.0E8) {
         double var46 = Math.sqrt(4.4 * Math.max(0.0, var16 - 6.0));
         if (var46 < 1.5) {
            var34 = true;
         }

         var32 = Math.min(var32, var46);
      }

      if (var14 < 1.0E8) {
         double var47 = Math.max(1.2, Math.sqrt(4.4 * Math.max(0.0, var14 - 2.5)));
         if (var47 < var32) {
            var32 = var47;
         }
      }

      if (this.ledgeDist < 1.0E8 && this.ledgeRise >= 0.6) {
         var32 = Math.min(var32, Math.sqrt(49.0 + 4.4 * Math.max(0.0, this.ledgeDist - 3.0)));
      }

      double var48 = Math.abs(var28);
      if (var48 > 0.9) {
         var32 = Math.min(var32, Math.max(2.5, var30 * Math.cos(Math.min(var48, 1.4))));
      }

      if (Math.abs(this.lateralNow) > 0.5 || Math.abs(this.lateralWanted) > 0.5) {
         var32 = Math.min(var32, 7.0);
      }

      if (var32 < 0.0) {
         var32 = 0.0;
      }

      double var49 = this.path.length() - this.s;
      if (var49 < 4.0 && Math.abs(var5) < 0.6) {
         this.finished = true;
      }

      if (this.finished) {
         var32 = 0.0;
      }

      if (var16 < 1.0E8 && var16 < var5 * var5 / 7.2 + 5.0) {
         this.lon.cap(var32);
      }

      this.lon.update(var32, var5, var7, this.vMax);
      this.throttle = this.lon.throttle();
      this.brake = this.lon.brake();
      this.parking = var32 <= 0.05 && Math.abs(var5) < 0.3 && this.lon.command() < 0.05 || this.finished;
      if (this.parking) {
         this.throttle = 0.0;
         this.brake = Math.max(this.brake, 0.3);
      }

      double var39 = PurePursuit.wheelAngle(var18, var20, var22, var24, var26, this.wheelbase);
      double var41 = Math.max(-1.0, Math.min(1.0, var39 / this.maxWheel));
      this.steer = this.filter.step(var41, var5, var7, 2.6, 0.9, 18.0);
      boolean var43 = var32 > 1.0 && !var34 && !this.parking && !this.finished;
      if (!var43) {
         this.stuckT = 0.0;
         this.anchorX = var1;
         this.anchorZ = var3;
      } else {
         double var44 = Math.hypot(var1 - this.anchorX, var3 - this.anchorZ);
         if (var44 > 1.0) {
            this.stuckT = 0.0;
            this.anchorX = var1;
            this.anchorZ = var3;
            if (this.s > this.sAtAttempt + 20.0) {
               this.attempts = 0;
               this.sAtAttempt = this.s;
            }
         } else {
            this.stuckT += var7;
            if (this.stuckT > 3.5) {
               this.attempts++;
               if (this.attempts == 1) {
                  this.sAtAttempt = this.s;
               }

               this.stuckT = 0.0;
               if (this.attempts > 4) {
                  this.broken = true;
                  return;
               }

               this.mode = CarController.Mode.STOP_FOR_REVERSE;
               this.modeT = 0.0;
               this.anchorX = var1;
               this.anchorZ = var3;
            }
         }
      }
   }

   public static enum Mode {
      DRIVE,
      STOP_FOR_REVERSE,
      REVERSING,
      STOP_FOR_DRIVE;
   }
}
