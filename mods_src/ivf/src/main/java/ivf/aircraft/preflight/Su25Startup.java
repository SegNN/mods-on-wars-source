package ivf.aircraft.preflight;

import java.util.List;

public final class Su25Startup {
   public static final double START_DRAW = 0.25;
   public static final double BASE_DRAIN = 0.0020833333333333333;
   public static final double CHARGE_RATE = 0.011111111111111112;
   public static final double MIN_START = 0.3;
   public static final double STEP = 1.2;
   public static final double START_TIMEOUT = 60.0;
   public static final int LEFT = 0;
   public static final int RIGHT = 1;
   private boolean battery;
   private boolean pumps;
   private boolean generators;
   private boolean master;
   private final boolean[] engine = new boolean[2];
   private double charge = 1.0;
   private boolean auto;
   private int autoStep;
   private double autoWait;
   private double autoClock;
   private final boolean[] running = new boolean[2];
   private final boolean[] starting = new boolean[2];

   public boolean battery() {
      return this.battery;
   }

   public boolean pumps() {
      return this.pumps;
   }

   public boolean generators() {
      return this.generators;
   }

   public boolean master() {
      return this.master;
   }

   public boolean engineSwitch(int i) {
      return this.engine[i];
   }

   public double charge() {
      return this.charge;
   }

   public boolean autostarting() {
      return this.auto;
   }

   public boolean powered() {
      return this.battery && this.charge > 0.0 || this.generatorOnline(0) || this.generatorOnline(1);
   }

   public boolean generatorOnline(int i) {
      return this.generators && this.running[i];
   }

   public boolean pumping() {
      return this.pumps && this.powered();
   }

   public boolean fuel(int i) {
      return this.engine[i] && (this.pumping() || this.running[i]);
   }

   public Su25Startup.Result toggleBattery() {
      this.battery = !this.battery;
      return Su25Startup.Result.ok(this.battery ? "startup.ivf.su25.battery_on" : "startup.ivf.su25.battery_off");
   }

   public Su25Startup.Result togglePumps() {
      if (!this.pumps && !this.powered()) {
         return Su25Startup.Result.no("startup.ivf.no_power");
      } else {
         this.pumps = !this.pumps;
         return Su25Startup.Result.ok(this.pumps ? "startup.ivf.su25.pumps_on" : "startup.ivf.su25.pumps_off");
      }
   }

   public Su25Startup.Result toggleGenerators() {
      this.generators = !this.generators;
      return Su25Startup.Result.ok(this.generators ? "startup.ivf.su25.generators_on" : "startup.ivf.su25.generators_off");
   }

   public Su25Startup.Result toggleMaster() {
      this.master = !this.master;
      return Su25Startup.Result.ok(this.master ? "startup.ivf.su25.master_on" : "startup.ivf.su25.master_off");
   }

   public Su25Startup.Result toggleEngine(int i) {
      String side = i == 0 ? "left" : "right";
      if (this.engine[i]) {
         this.engine[i] = false;
         return Su25Startup.Result.ok("startup.ivf.su25.engine_stop_" + side);
      } else if (!this.powered()) {
         return Su25Startup.Result.no("startup.ivf.no_power");
      } else if (!this.pumping()) {
         return Su25Startup.Result.no("startup.ivf.su25.no_pumps");
      } else if (this.starting[1 - i]) {
         return Su25Startup.Result.no("startup.ivf.su25.one_at_a_time");
      } else {
         boolean crossStart = this.generatorOnline(1 - i);
         if (!crossStart) {
            if (!this.battery || this.charge < 0.3) {
               return Su25Startup.Result.no("startup.ivf.su25.battery_low");
            }

            this.charge = Math.max(0.0, this.charge - 0.25);
         }

         this.engine[i] = true;
         return Su25Startup.Result.ok("startup.ivf.su25.engine_start_" + side);
      }
   }

   public void shutDown() {
      this.engine[0] = this.engine[1] = false;
   }

   public Su25Startup.Result autostart() {
      this.auto = !this.auto;
      this.autoStep = 0;
      this.autoWait = 0.0;
      this.autoClock = 0.0;
      return Su25Startup.Result.ok(this.auto ? "startup.ivf.autostart_on" : "startup.ivf.autostart_off");
   }

   public void ready() {
      this.battery = this.pumps = this.generators = this.master = true;
      this.engine[0] = this.engine[1] = true;
      this.charge = 1.0;
      this.auto = false;
   }

   public String tick(double dt, boolean[] running, boolean[] starting) {
      for (int i = 0; i < 2; i++) {
         this.running[i] = running[i];
         this.starting[i] = starting[i];
      }

      boolean gen = this.generatorOnline(0) || this.generatorOnline(1);
      if (this.battery) {
         this.charge = Math.max(0.0, Math.min(1.0, this.charge + (gen ? 0.011111111111111112 : -0.0020833333333333333) * dt));
      }

      return this.auto ? this.autoTick(dt) : null;
   }

   private String autoTick(double dt) {
      this.autoWait -= dt;
      this.autoClock += dt;
      if (this.autoWait > 0.0) {
         return null;
      } else {
         Su25Startup.Result r = null;
         switch (this.autoStep) {
            case 0:
               if (!this.battery) {
                  r = this.toggleBattery();
               }

               this.autoStep++;
               this.autoWait = 1.2;
               break;
            case 1:
               if (!this.pumps) {
                  r = this.togglePumps();
               }

               if (r != null && !r.moved()) {
                  return this.stop(r.key());
               }

               this.autoStep++;
               this.autoWait = 1.2;
               break;
            case 2:
            case 4: {
               int i = this.autoStep == 2 ? 1 : 0;
               if (!this.running[i] && !this.engine[i]) {
                  r = this.toggleEngine(i);
                  if (!r.moved()) {
                     return this.stop(r.key());
                  }
               }

               this.autoStep++;
               this.autoClock = 0.0;
               break;
            }
            case 3:
            case 5: {
               int i = this.autoStep == 3 ? 1 : 0;
               if (this.running[i]) {
                  this.autoStep++;
                  this.autoWait = 1.2;
               } else if (!this.engine[i] || this.autoClock > 60.0) {
                  return this.stop("startup.ivf.autostart_failed");
               }
               break;
            }
            case 6:
               if (!this.generators) {
                  r = this.toggleGenerators();
               }

               this.auto = false;
               return "startup.ivf.autostart_done";
            default:
               this.auto = false;
         }

         return r == null ? null : r.key();
      }
   }

   private String stop(String why) {
      this.auto = false;
      return why;
   }

   public List<Su25Startup.Item> checklist(boolean coversOff, boolean chutePacked) {
      return List.of(
         new Su25Startup.Item("preflight.ivf.check.covers", coversOff),
         new Su25Startup.Item("preflight.ivf.check.chute", chutePacked),
         new Su25Startup.Item("startup.ivf.check.su25.battery", this.battery),
         new Su25Startup.Item("startup.ivf.check.su25.pumps", this.pumping()),
         new Su25Startup.Item("startup.ivf.check.su25.engine_right", this.running[1]),
         new Su25Startup.Item("startup.ivf.check.su25.engine_left", this.running[0]),
         new Su25Startup.Item("startup.ivf.check.su25.generators", this.generatorOnline(0) && this.generatorOnline(1)),
         new Su25Startup.Item("startup.ivf.check.su25.master", this.master)
      );
   }

   public int bits() {
      return (this.battery ? 1 : 0)
         | (this.pumps ? 2 : 0)
         | (this.generators ? 4 : 0)
         | (this.master ? 8 : 0)
         | (this.engine[0] ? 16 : 0)
         | (this.engine[1] ? 32 : 0)
         | (this.auto ? 64 : 0);
   }

   public void bits(int b, double charge) {
      this.battery = (b & 1) != 0;
      this.pumps = (b & 2) != 0;
      this.generators = (b & 4) != 0;
      this.master = (b & 8) != 0;
      this.engine[0] = (b & 16) != 0;
      this.engine[1] = (b & 32) != 0;
      this.auto = (b & 64) != 0;
      this.charge = Math.max(0.0, Math.min(1.0, charge));
   }

   public void engines(boolean[] running, boolean[] starting) {
      for (int i = 0; i < 2; i++) {
         this.running[i] = running[i];
         this.starting[i] = starting[i];
      }
   }

   public record Item(String key, boolean done) {
   }

   public record Result(String key, boolean moved) {
      static Su25Startup.Result ok(String key) {
         return new Su25Startup.Result(key, true);
      }

      static Su25Startup.Result no(String key) {
         return new Su25Startup.Result(key, false);
      }
   }
}
