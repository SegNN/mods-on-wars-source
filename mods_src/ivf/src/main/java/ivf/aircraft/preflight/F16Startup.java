package ivf.aircraft.preflight;

import java.util.List;
import java.util.Locale;

public final class F16Startup {
   public static final int ACCUMULATORS = 2;
   public static final double JFS_SPOOL = 12.0;
   public static final double JFS_SPOOLDOWN = 17.0;
   public static final double RECHARGE = 50.0;
   public static final double JFS_CUTOUT = 0.5;
   public static final double RECHARGE_RPM = 0.12;
   public static final double ALIGN_READY = 90.0;
   public static final double ALIGN_FULL = 240.0;
   public static final double ALIGN_FAST = 20.0;
   public static final double ALIGN_MOTION = 0.3;
   public static final double BASE_DRAIN = 0.0016666666666666668;
   public static final double CHARGE_RATE = 0.011111111111111112;
   public static final double STEP = 1.2;
   public static final double START_TIMEOUT = 90.0;
   private F16Startup.Power power = F16Startup.Power.OFF;
   private F16Startup.Jfs jfs = F16Startup.Jfs.OFF;
   private F16Startup.Ins ins = F16Startup.Ins.OFF;
   private F16Startup.Arm arm = F16Startup.Arm.OFF;
   private boolean throttleIdle;
   private boolean catIII;
   private int accumulators = 2;
   private double jfsTimer;
   private double recharge;
   private double insTimer;
   private double insQuality;
   private double charge = 1.0;
   private boolean auto;
   private int autoStep;
   private double autoWait;
   private double autoClock;
   private boolean running;
   private boolean starting;
   private double spool;
   static final double FAST_QUALITY = 0.5;

   public F16Startup.Power power() {
      return this.power;
   }

   public F16Startup.Jfs jfs() {
      return this.jfs;
   }

   public F16Startup.Ins ins() {
      return this.ins;
   }

   public F16Startup.Arm arm() {
      return this.arm;
   }

   public boolean catIII() {
      return this.catIII;
   }

   public boolean throttleIdle() {
      return this.throttleIdle;
   }

   public int accumulators() {
      return this.accumulators;
   }

   public double charge() {
      return this.charge;
   }

   public boolean autostarting() {
      return this.auto;
   }

   public double alignment() {
      return this.ins != F16Startup.Ins.ALIGN && this.ins != F16Startup.Ins.ALIGN_FAST ? 0.0 : this.insTimer;
   }

   public boolean alignReady() {
      return this.ins == F16Startup.Ins.ALIGN && this.insTimer >= 90.0
         || this.ins == F16Startup.Ins.ALIGN_FAST && this.insTimer >= 20.0
         || this.ins == F16Startup.Ins.NAV;
   }

   public boolean mainGenerator() {
      return this.power == F16Startup.Power.MAIN && this.running;
   }

   public boolean powered() {
      return this.power != F16Startup.Power.OFF && this.charge > 0.0 || this.mainGenerator();
   }

   public boolean fuel() {
      return this.throttleIdle;
   }

   public String cyclePower() {
      this.power = F16Startup.Power.values()[(this.power.ordinal() + 1) % 3];

      return switch (this.power) {
         case OFF -> "startup.ivf.f16.power_off";
         case BATT -> "startup.ivf.f16.power_batt";
         case MAIN -> "startup.ivf.f16.power_main";
      };
   }

   public String jfsStart() {
      if (!this.powered()) {
         return "startup.ivf.no_power";
      } else if (this.jfs == F16Startup.Jfs.SPOOLING || this.jfs == F16Startup.Jfs.RUN) {
         return "startup.ivf.f16.jfs_running";
      } else if (this.jfs == F16Startup.Jfs.SPOOLDOWN) {
         return "startup.ivf.f16.jfs_spooldown";
      } else if (this.accumulators <= 0) {
         return "startup.ivf.f16.accumulators_empty";
      } else {
         this.accumulators--;
         this.jfs = F16Startup.Jfs.SPOOLING;
         this.jfsTimer = 0.0;
         this.recharge = 0.0;
         return "startup.ivf.f16.jfs_start";
      }
   }

   public String toggleThrottle() {
      if (this.throttleIdle) {
         this.throttleIdle = false;
         return "startup.ivf.f16.throttle_off";
      } else if (!this.running && this.jfs != F16Startup.Jfs.RUN) {
         return "startup.ivf.f16.no_jfs";
      } else {
         this.throttleIdle = true;
         return "startup.ivf.f16.throttle_idle";
      }
   }

   public String ins(boolean fast) {
      if (!this.powered()) {
         return "startup.ivf.no_power";
      } else if (fast) {
         this.ins = F16Startup.Ins.ALIGN_FAST;
         this.insTimer = 0.0;
         return "startup.ivf.f16.ins_align_fast";
      } else {
         switch (this.ins) {
            case OFF:
            case NAV:
               this.ins = F16Startup.Ins.ALIGN;
               this.insTimer = 0.0;
               return "startup.ivf.f16.ins_align";
            default:
               this.insQuality = this.quality();
               this.ins = F16Startup.Ins.NAV;
               return this.insQuality >= 1.0 ? "startup.ivf.f16.ins_nav" : "startup.ivf.f16.ins_nav_degraded";
         }
      }
   }

   public String cycleArm() {
      this.arm = F16Startup.Arm.values()[(this.arm.ordinal() + 1) % 3];
      return "startup.ivf.f16.arm_" + this.arm.name().toLowerCase(Locale.ROOT);
   }

   public String toggleCat() {
      this.catIII = !this.catIII;
      return this.catIII ? "cat.ivf.f16.cat3" : "cat.ivf.f16.cat1";
   }

   public void cat(boolean catIII) {
      this.catIII = catIII;
   }

   public void shutDown() {
      this.throttleIdle = false;
   }

   public String autostart() {
      this.auto = !this.auto;
      this.autoStep = 0;
      this.autoWait = 0.0;
      this.autoClock = 0.0;
      return this.auto ? "startup.ivf.autostart_on" : "startup.ivf.autostart_off";
   }

   public void ready() {
      this.power = F16Startup.Power.MAIN;
      this.jfs = F16Startup.Jfs.RUN;
      this.jfsTimer = 0.0;
      this.throttleIdle = true;
      this.ins = F16Startup.Ins.NAV;
      this.insQuality = 2.0;
      this.arm = F16Startup.Arm.ARM;
      this.charge = 1.0;
      this.accumulators = 2;
      this.auto = false;
   }

   public double quality() {
      return switch (this.ins) {
         case OFF -> 0.0;
         case NAV -> this.insQuality;
         case ALIGN_FAST -> 0.5 * Math.min(1.0, this.insTimer / 20.0);
         case ALIGN -> this.insTimer < 90.0 ? 0.8 * this.insTimer / 90.0 : 1.0 + Math.min(1.0, (this.insTimer - 90.0) / 150.0);
      };
   }

   public static double error(double quality) {
      if (quality <= 0.0) {
         return 30.0;
      } else if (quality < 0.5) {
         return 30.0 - 22.0 * quality / 0.5;
      } else {
         return quality < 1.0 ? 8.0 - 6.0 * (quality - 0.5) / 0.5 : 2.0 - 1.5 * Math.min(1.0, quality - 1.0);
      }
   }

   public double error() {
      return this.ins != F16Startup.Ins.NAV && this.ins != F16Startup.Ins.ALIGN && this.ins != F16Startup.Ins.ALIGN_FAST ? error(0.0) : error(this.quality());
   }

   public String tick(double dt, boolean running, boolean starting, double spool, double groundSpeed) {
      this.running = running;
      this.starting = starting;
      this.spool = spool;
      String said = null;
      switch (this.jfs) {
         case SPOOLING:
            this.jfsTimer += dt;
            if (!this.powered()) {
               this.jfs = F16Startup.Jfs.SPOOLDOWN;
               this.jfsTimer = 0.0;
            } else if (this.jfsTimer >= 12.0) {
               this.jfs = F16Startup.Jfs.RUN;
               said = "startup.ivf.f16.jfs_run";
            }
            break;
         case RUN:
            if (!(spool >= 0.5) || !running && !starting) {
               if (!this.powered()) {
                  this.jfs = F16Startup.Jfs.SPOOLDOWN;
                  this.jfsTimer = 0.0;
               }
            } else {
               this.jfs = F16Startup.Jfs.SPOOLDOWN;
               this.jfsTimer = 0.0;
               said = "startup.ivf.f16.jfs_off";
            }
            break;
         case SPOOLDOWN:
            this.jfsTimer += dt;
            if (this.jfsTimer >= 17.0) {
               this.jfs = F16Startup.Jfs.OFF;
            }
      }

      if (this.throttleIdle && starting && spool < 0.5 && this.jfs != F16Startup.Jfs.RUN) {
         this.throttleIdle = false;
         said = "startup.ivf.f16.hung_start";
      }

      if (this.accumulators < 2 && spool >= 0.12 && running) {
         this.recharge += dt;
         if (this.recharge >= 50.0) {
            this.accumulators = 2;
            this.recharge = 0.0;
         }
      } else {
         this.recharge = 0.0;
      }

      if (this.ins != F16Startup.Ins.OFF && !this.powered()) {
         this.ins = F16Startup.Ins.OFF;
         this.insTimer = 0.0;
      }

      if (this.ins == F16Startup.Ins.ALIGN || this.ins == F16Startup.Ins.ALIGN_FAST) {
         if (groundSpeed > 0.3) {
            if (this.insTimer > 1.0) {
               said = "startup.ivf.f16.ins_moved";
            }

            this.insTimer = 0.0;
         } else {
            double before = this.insTimer;
            this.insTimer += dt;
            double ready = this.ins == F16Startup.Ins.ALIGN ? 90.0 : 20.0;
            if (before < ready && this.insTimer >= ready) {
               said = "startup.ivf.f16.ins_ready";
            }
         }
      }

      if (this.power != F16Startup.Power.OFF) {
         this.charge = Math.max(0.0, Math.min(1.0, this.charge + (this.mainGenerator() ? 0.011111111111111112 : -0.0016666666666666668) * dt));
      }

      if (this.auto) {
         String a = this.autoTick(dt);
         if (a != null) {
            said = a;
         }
      }

      return said;
   }

   private String autoTick(double dt) {
      this.autoWait -= dt;
      this.autoClock += dt;
      if (this.autoWait > 0.0) {
         return null;
      } else {
         String r = null;
         switch (this.autoStep) {
            case 0:
               if (this.power == F16Startup.Power.OFF) {
                  r = this.cyclePower();
               }

               this.autoStep++;
               this.autoWait = 1.2;
               break;
            case 1:
               if (this.running) {
                  this.autoStep = 4;
                  return null;
               }

               if (this.jfs == F16Startup.Jfs.RUN) {
                  this.autoStep++;
                  return null;
               }

               if (this.jfs == F16Startup.Jfs.OFF) {
                  r = this.jfsStart();
                  if (!r.equals("startup.ivf.f16.jfs_start")) {
                     return this.stop(r);
                  }
               }

               this.autoStep++;
               this.autoClock = 0.0;
               break;
            case 2:
               if (this.jfs == F16Startup.Jfs.RUN) {
                  this.autoStep++;
                  this.autoWait = 1.2;
               } else if (this.jfs != F16Startup.Jfs.SPOOLING || this.autoClock > 90.0) {
                  return this.stop("startup.ivf.autostart_failed");
               }
               break;
            case 3:
               if (!this.throttleIdle) {
                  r = this.toggleThrottle();
               }

               this.autoStep++;
               this.autoClock = 0.0;
               break;
            case 4:
               if (this.running) {
                  this.autoStep++;
                  this.autoWait = 1.2;
               } else if (!this.throttleIdle || this.autoClock > 90.0) {
                  return this.stop("startup.ivf.autostart_failed");
               }
               break;
            case 5:
               if (this.power != F16Startup.Power.MAIN) {
                  this.power = F16Startup.Power.MAIN;
                  r = "startup.ivf.f16.power_main";
               }

               this.autoStep++;
               this.autoWait = 1.2;
               break;
            case 6:
               if (this.ins == F16Startup.Ins.OFF || this.ins == F16Startup.Ins.NAV && this.insQuality < 1.0) {
                  r = this.ins(false);
               }

               this.autoStep++;
               break;
            case 7:
               if (this.ins != F16Startup.Ins.NAV && !this.alignReady()) {
                  break;
               }

               if (this.ins != F16Startup.Ins.NAV) {
                  r = this.ins(false);
               }

               this.auto = false;
               return r == null ? "startup.ivf.autostart_done" : r;
            default:
               this.auto = false;
         }

         return r;
      }
   }

   private String stop(String why) {
      this.auto = false;
      return why;
   }

   public List<F16Startup.Item> checklist(boolean coversOff, boolean catMatches) {
      return List.of(
         new F16Startup.Item("preflight.ivf.check.covers", coversOff),
         new F16Startup.Item("startup.ivf.check.f16.battery", this.power != F16Startup.Power.OFF),
         new F16Startup.Item("startup.ivf.check.f16.jfs", this.jfs == F16Startup.Jfs.RUN || this.running),
         new F16Startup.Item("startup.ivf.check.f16.engine", this.running),
         new F16Startup.Item("startup.ivf.check.f16.generator", this.mainGenerator()),
         new F16Startup.Item("startup.ivf.check.f16.ins", this.ins == F16Startup.Ins.NAV),
         new F16Startup.Item("cat.ivf.check.f16", catMatches),
         new F16Startup.Item("startup.ivf.check.f16.arm", this.arm == F16Startup.Arm.ARM)
      );
   }

   public int bits() {
      return this.power.ordinal()
         | this.jfs.ordinal() << 2
         | this.ins.ordinal() << 4
         | this.arm.ordinal() << 6
         | (this.throttleIdle ? 256 : 0)
         | (this.catIII ? 512 : 0)
         | (this.auto ? 1024 : 0)
         | this.accumulators << 11;
   }

   public double[] numbers() {
      return new double[]{this.jfsTimer, this.recharge, this.insTimer, this.insQuality, this.charge};
   }

   public void restore(int b, double[] n) {
      int p = b & 3;
      this.power = F16Startup.Power.values()[p > 2 ? 0 : p];
      this.jfs = F16Startup.Jfs.values()[b >> 2 & 3];
      this.ins = F16Startup.Ins.values()[b >> 4 & 3];
      this.arm = F16Startup.Arm.values()[Math.min(2, b >> 6 & 3)];
      this.throttleIdle = (b & 256) != 0;
      this.catIII = (b & 512) != 0;
      this.auto = (b & 1024) != 0;
      this.accumulators = Math.max(0, Math.min(2, b >> 11 & 3));
      if (n != null && n.length == 5) {
         this.jfsTimer = n[0];
         this.recharge = n[1];
         this.insTimer = n[2];
         this.insQuality = n[3];
         this.charge = Math.max(0.0, Math.min(1.0, n[4]));
      }
   }

   public void engine(boolean running, boolean starting, double spool) {
      this.running = running;
      this.starting = starting;
      this.spool = spool;
   }

   public static enum Arm {
      OFF,
      SIMULATE,
      ARM;
   }

   public static enum Ins {
      OFF,
      ALIGN,
      ALIGN_FAST,
      NAV;
   }

   public record Item(String key, boolean done) {
   }

   public static enum Jfs {
      OFF,
      SPOOLING,
      RUN,
      SPOOLDOWN;
   }

   public static enum Power {
      OFF,
      BATT,
      MAIN;
   }
}
