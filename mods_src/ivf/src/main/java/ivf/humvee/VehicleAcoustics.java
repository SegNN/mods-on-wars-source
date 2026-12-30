package ivf.humvee;

import ivf.humvee.acoustics.Hearing;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class VehicleAcoustics {
   public static final double SPEED_OF_SOUND = 343.0;

   private VehicleAcoustics() {
   }

   private static double distance(double distance) {
      if (Double.isFinite(distance) && !(distance < 0.0)) {
         return distance;
      } else {
         throw new IllegalArgumentException("Audio distance");
      }
   }

   private static double smooth(double x) {
      x = Math.max(0.0, Math.min(1.0, x));
      return x * x * (3.0 - 2.0 * x);
   }

   public static double delay(double metres) {
      return distance(metres) / 343.0;
   }

   public static double sourceGain(double distance, double min, double middle, double max, double nearGain, double middleGain, double farGain) {
      distance = distance(distance);
      if (!(max > middle) || !(middle > min) || !(min >= 0.0)) {
         throw new IllegalArgumentException("Source sound distances");
      } else {
         return distance > max
            ? 0.0
            : Math.max(
               0.0,
               distance < middle
                  ? nearGain + (distance - min) / (middle - min) * (middleGain - nearGain)
                  : middleGain + (distance - middle) / (max - middle) * (farGain - middleGain)
            );
      }
   }

   public static enum Kind {
      M2("weapon_m2", 20.0, 1200.0, 1.0),
      DSHK("weapon_dshk", 24.0, 1400.0, 1.0),
      MK19("weapon_mk19", 22.0, 1100.0, 1.0),
      TOW("weapon_tow", 64.0, 256.0, 1.0),
      SMOKE("weapon_smoke", 6.0, 140.0, 0.7),
      RELOAD("weapon_reload", 2.0, 36.0, 0.6),
      IMPACT("weapon_impact", 4.0, 160.0, 0.5),
      EXPLOSION("spatial_explosion", 45.0, 1600.0, 1.0),
      START("humvee.start", 8.0, 180.0, 0.7),
      STOP("humvee.stop", 8.0, 160.0, 0.7),
      DOOR_OPEN("humvee.door_open", 2.0, 32.0, 0.5),
      DOOR_CLOSE("humvee.door_close", 2.0, 32.0, 0.5),
      ENGINE("humvee.idle", 10.0, 220.0, 0.55),
      TOW_RELOAD("tow_reload", 3.0, 6.0, 1.0),
      TOW_EXPLOSION("tow_explosion", 64.0, 192.0, 2.0),
      BIKE_ENGINE("pitbike.engine", 6.0, 150.0, 0.5),
      BIKE_START("pitbike.start", 5.0, 110.0, 0.6),
      BIKE_STOP("pitbike.stop", 5.0, 100.0, 0.5),
      BMP2_ENGINE("bmp2.idle", 14.0, 300.0, 0.65),
      BMP2_START("bmp2.start", 12.0, 220.0, 0.85),
      BMP2_STOP("bmp2.stop", 12.0, 200.0, 0.8),
      BMP2_CANNON("bmp2.cannon", 30.0, 1600.0, 1.0),
      BMP2_RELOAD("bmp2.reload", 3.0, 45.0, 0.7),
      KPVT("weapon_kpvt", 26.0, 1600.0, 1.0),
      T72_ENGINE("t72.idle", 16.0, 350.0, 0.7),
      T72_START("t72.start", 12.0, 240.0, 0.85),
      T72_STOP("t72.stop", 12.0, 220.0, 0.8),
      T72_CANNON("t72.cannon", 45.0, 2400.0, 1.0),
      BRADLEY_ENGINE("bradley.idle", 14.0, 300.0, 0.65),
      BRADLEY_START("bradley.start", 12.0, 220.0, 0.85),
      BRADLEY_STOP("bradley.stop", 12.0, 200.0, 0.8),
      BRADLEY_CANNON("bradley.cannon", 30.0, 1600.0, 1.0),
      ABRAMS_ENGINE("abrams.idle", 16.0, 350.0, 0.7),
      ABRAMS_CANNON("abrams.cannon", 45.0, 2400.0, 1.0),
      S60_CANNON("s60.cannon", 38.0, 2000.0, 1.0),
      SU25_ENGINE("su25.engine", 30.0, 500.0, 1.0),
      SU25_AIRFLOW("su25.airflow", 20.0, 160.0, 1.0),
      SU25_GEAR("su25.gear_move", 8.0, 150.0, 0.8),
      SU25_GEAR_LOCK("su25.gear_lock", 8.0, 160.0, 0.9),
      SU25_TOUCHDOWN("su25.touchdown", 20.0, 500.0, 1.0),
      SU25_AIRBRAKE("su25.airbrake", 6.0, 120.0, 0.6),
      SU25_RELEASE("su25.release", 8.0, 200.0, 0.8),
      SU25_CANOPY_OPEN("su25.canopy_open", 5.0, 90.0, 0.8),
      SU25_CANOPY_CLOSE("su25.canopy_close", 5.0, 90.0, 0.8),
      AH1Z_ENGINE("ah1z.engine", 25.0, 800.0, 1.0),
      AH1Z_START("ah1z.start", 12.0, 250.0, 0.9),
      AH1Z_STOP("ah1z.stop", 12.0, 250.0, 0.9),
      BOMB_WHISTLE("weaponfx.bomb_whistle", 40.0, 700.0, 1.0),
      BLAST_HEAVY("weaponfx.blast_heavy", 80.0, 3200.0, 1.0),
      BLAST_MEDIUM("weaponfx.blast_medium", 60.0, 2400.0, 1.0),
      BLAST_ROCKET("weaponfx.blast_rocket", 40.0, 1500.0, 1.0),
      BLAST_AIR("weaponfx.blast_air", 40.0, 1800.0, 1.0),
      ROCKET_LAUNCH("weaponfx.rocket_launch", 20.0, 700.0, 1.0),
      FLARE("weaponfx.flare", 12.0, 600.0, 1.0),
      GSH30("weaponfx.gsh30", 50.0, 2000.0, 1.0),
      GSH23("weaponfx.gsh23", 40.0, 1500.0, 1.0),
      AH1Z_ROTOR("ah1z.rotor", 30.0, 800.0, 1.0),
      AH1Z_TAIL("ah1z.tail", 20.0, 350.0, 1.0),
      AH1Z_AIRFLOW("ah1z.airflow", 15.0, 120.0, 1.0),
      AH1Z_TOUCH_SOFT("ah1z.touch_soft", 10.0, 160.0, 0.9),
      AH1Z_TOUCH_HARD("ah1z.touch_hard", 16.0, 300.0, 1.0),
      AH1Z_LIFTOFF("ah1z.liftoff", 6.0, 90.0, 0.6),
      M197("ah1z.m197", 35.0, 1200.0, 0.65),
      MI8_ENGINE("mi8.engine", 28.0, 900.0, 1.0),
      MI8_START("mi8.start", 14.0, 300.0, 0.9),
      MI8_STOP("mi8.stop", 14.0, 300.0, 0.9),
      MI8_ROTOR("mi8.rotor", 34.0, 1600.0, 1.0),
      MI8_TAIL("mi8.tail", 20.0, 500.0, 1.0),
      MI8_DOOR_OPEN("mi8.door_open", 6.0, 48.0, 0.8),
      MI8_DOOR_CLOSE("mi8.door_close", 6.0, 48.0, 0.8),
      MI8_RAMP_OPEN("mi8.ramp_open", 8.0, 64.0, 0.8),
      MI8_RAMP_CLOSE("mi8.ramp_close", 8.0, 64.0, 0.8),
      ZU23("zu23.shot", 30.0, 2000.0, 1.0),
      LEOPARD_ENGINE("leopard.idle", 16.0, 350.0, 0.7),
      LEOPARD_START("leopard.start", 12.0, 240.0, 0.85),
      LEOPARD_STOP("leopard.stop", 12.0, 220.0, 0.8),
      MORTAR("mortar.shot", 30.0, 2000.0, 1.0),
      MORTAR_BLAST("mortar.blast", 60.0, 2400.0, 1.0),
      MORTAR_INCOMING("mortar.incoming", 90.0, 340.0, 1.0),
      TOS_LAUNCH("tos.launch", 30.0, 2400.0, 1.0),
      BLAST_SMALL("weaponfx.blast_small", 30.0, 1400.0, 1.0),
      BLAST_SHELL("weaponfx.blast_shell", 50.0, 2400.0, 1.0),
      BLAST_TANK("weaponfx.blast_tank", 60.0, 3000.0, 1.0),
      SHELL_INCOMING("weaponfx.shell_incoming", 20.0, 240.0, 1.0),
      ROCKET_INCOMING("weaponfx.rocket_incoming", 24.0, 240.0, 1.0),
      ROCKET_MOTOR("acoustics.rocket_motor", 60.0, 1800.0, 1.0),
      MISSILE_MOTOR("acoustics.missile_motor", 50.0, 1800.0, 1.0),
      F16_ENGINE("f16.engine", 34.0, 900.0, 1.0);

      private final String sound;
      private final double reference;
      private final double range;
      private final double volume;

      private Kind(String sound, double reference, double range, double volume) {
         this.sound = sound;
         this.reference = reference;
         this.range = range;
         this.volume = volume;
      }

      public String sound() {
         return this.sound;
      }

      public boolean isEngine() {
         return this == ENGINE
            || this == BIKE_ENGINE
            || this == BMP2_ENGINE
            || this == T72_ENGINE
            || this == BRADLEY_ENGINE
            || this == ABRAMS_ENGINE
            || this == LEOPARD_ENGINE
            || this == SU25_ENGINE
            || this == SU25_AIRFLOW
            || this == AH1Z_ENGINE
            || this == AH1Z_ROTOR
            || this == AH1Z_TAIL
            || this == AH1Z_AIRFLOW
            || this == MI8_ENGINE
            || this == MI8_ROTOR
            || this == MI8_TAIL
            || this.weaponVoice()
            || this == F16_ENGINE;
      }

      public boolean turboshaft() {
         return this == AH1Z_ENGINE || this == MI8_ENGINE;
      }

      public boolean weaponVoice() {
         return this == BOMB_WHISTLE || this == GSH30 || this == GSH23 || this.rocketVoice();
      }

      public boolean rocketVoice() {
         return this == ROCKET_MOTOR || this == MISSILE_MOTOR;
      }

      public Hearing.Exposure exposure() {
         return switch (this) {
            case BLAST_HEAVY -> new Hearing.Exposure(40.0, 180.0);
            case MORTAR_BLAST -> new Hearing.Exposure(14.0, 60.0);
            case BLAST_MEDIUM -> new Hearing.Exposure(22.0, 100.0);
            case BLAST_AIR -> new Hearing.Exposure(10.0, 45.0);
            case BLAST_ROCKET, TOW_EXPLOSION -> new Hearing.Exposure(7.0, 32.0);
            case EXPLOSION -> new Hearing.Exposure(9.0, 40.0);
            case T72_CANNON, ABRAMS_CANNON -> new Hearing.Exposure(4.0, 14.0);
            case S60_CANNON -> new Hearing.Exposure(2.0, 7.0);
            case BMP2_CANNON, BRADLEY_CANNON, TOW, ROCKET_LAUNCH -> new Hearing.Exposure(1.5, 5.0);
            default -> null;
         };
      }

      public static VehicleAcoustics.Kind trackedEngine(String family) {
         return switch (family) {
            case "t72" -> T72_ENGINE;
            case "bradley" -> BRADLEY_ENGINE;
            case "abrams" -> ABRAMS_ENGINE;
            case "leopard" -> LEOPARD_ENGINE;
            default -> BMP2_ENGINE;
         };
      }

      public static VehicleAcoustics.Kind trackedStart(String family) {
         return switch (family) {
            case "t72" -> T72_START;
            case "bradley" -> BRADLEY_START;
            case "leopard" -> LEOPARD_START;
            default -> BMP2_START;
         };
      }

      public static VehicleAcoustics.Kind trackedStop(String family) {
         return switch (family) {
            case "t72" -> T72_STOP;
            case "bradley" -> BRADLEY_STOP;
            case "leopard" -> LEOPARD_STOP;
            default -> BMP2_STOP;
         };
      }

      public VehicleAcoustics.Kind forBike() {
         return switch (this) {
            case ENGINE -> BIKE_ENGINE;
            case START -> BIKE_START;
            case STOP -> BIKE_STOP;
            default -> this;
         };
      }

      public double range() {
         return this.range;
      }

      public double reference() {
         return this.reference;
      }

      public double gain(double distance) {
         distance = VehicleAcoustics.distance(distance);
         double fade = 1.0 - VehicleAcoustics.smooth((distance - this.range * 0.8) / (this.range * 0.2));
         return this.volume * Math.min(1.0, this.reference / Math.max(this.reference, distance)) * fade;
      }

      public double highFrequencyGain(double distance) {
         return Math.max(0.035, Math.exp(-Math.max(0.0, VehicleAcoustics.distance(distance) - 8.0) * 0.0028));
      }

      public static VehicleAcoustics.Kind forSound(String id) {
         for (VehicleAcoustics.Kind kind : values()) {
            if (kind.sound.equals(id)) {
               return kind;
            }
         }

         throw new IllegalArgumentException("Unknown vehicle audio: " + id);
      }
   }

   public static final class Waves<T> {
      private final List<VehicleAcoustics.Waves.Wave<T>> pending = new ArrayList<>();

      public void add(double time, Vec3 origin, double range, T payload) {
         if (Double.isFinite(time) && !(range <= 0.0) && Double.isFinite(range)) {
            Objects.requireNonNull(origin);
            Objects.requireNonNull(payload);
            if (this.pending.size() >= 512) {
               this.pending.remove(0);
            }

            this.pending.add(new VehicleAcoustics.Waves.Wave<>(time, origin, time + VehicleAcoustics.delay(range + 128.0) + 1.0, payload));
         } else {
            throw new IllegalArgumentException("Audio wave");
         }
      }

      public void advance(double time, Vec3 listener, boolean delayed, Consumer<T> arrived) {
         if (!Double.isFinite(time)) {
            throw new IllegalArgumentException("Audio clock");
         } else {
            Iterator<VehicleAcoustics.Waves.Wave<T>> it = this.pending.iterator();

            while (it.hasNext()) {
               VehicleAcoustics.Waves.Wave<T> wave = it.next();
               if (time > wave.expiry()) {
                  it.remove();
               } else {
                  double age = time - wave.time();
                  if (age >= 0.0 && (!delayed || age * 343.0 >= listener.subtract(wave.origin()).length())) {
                     it.remove();
                     arrived.accept(wave.payload());
                  }
               }
            }
         }
      }

      public void clear() {
         this.pending.clear();
      }

      public int size() {
         return this.pending.size();
      }

      private record Wave<T>(double time, Vec3 origin, double expiry, T payload) {
      }
   }
}
