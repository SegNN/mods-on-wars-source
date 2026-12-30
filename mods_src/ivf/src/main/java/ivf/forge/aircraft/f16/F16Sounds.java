package ivf.forge.aircraft.f16;

import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.gear.LandingGear;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.F16Audio;
import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;

final class F16Sounds {
   private static final int ENGINE = 0;
   private static final int AIR = 2;
   private final F16Assembly assembly;
   private final UUID aircraft;
   private final boolean[] audible = new boolean[3];
   private final Vec3[] last = new Vec3[]{Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
   private LandingGear.Phase phase;
   private boolean wheels;
   private boolean hadWheels;
   private boolean moving;
   private int airborne;
   private int still;
   private double sink;
   private double speedbrake = Double.NaN;

   F16Sounds(F16Assembly assembly, UUID aircraft) {
      this.assembly = assembly;
      this.aircraft = aircraft;
   }

   private static VehicleAudioNetwork.Cue voice(
      ServerLevel level, VehicleAcoustics.Kind kind, Vec3 where, UUID id, float value, boolean running, Vec3 velocity, float aux
   ) {
      return new VehicleAudioNetwork.Cue(level.dimension().location(), kind, where, aux, level.random.nextLong(), id, value, running, null, -1L, velocity);
   }

   private static void once(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 where, float pitch) {
      VehicleAudioNetwork.emit(level, kind, where, Math.max(0.25F, Math.min(4.0F, pitch)));
   }

   void tick(ServerLevel level, BodyState root) {
      F16Airframe a = this.assembly.aircraft().airframe();
      LandingGear gear = this.assembly.gear();
      Vec3 v = root.linearVelocity();
      double speed = v.length();
      LandingGear.Phase current = gear.phase();
      if (this.phase != null && current != this.phase) {
         switch (current) {
            case RETRACTING:
            case EXTENDING:
               once(level, VehicleAcoustics.Kind.SU25_GEAR, root.worldPoint(new Vec3(0.0, 1.2, 2.0)), 1.05F);
               break;
            case UP:
            case DOWN:
               once(level, VehicleAcoustics.Kind.SU25_GEAR_LOCK, root.worldPoint(new Vec3(0.0, 1.2, 2.0)), current == LandingGear.Phase.UP ? 0.9F : 1.05F);
         }
      }

      this.phase = current;
      this.hadWheels = this.wheels;
      this.wheels = gear.weightOnWheels();
      if (!this.wheels) {
         this.airborne++;
         this.sink = Math.max(0.0, -v.y());
      } else {
         if (!this.hadWheels && this.airborne > 20 && this.sink > 0.3) {
            once(level, VehicleAcoustics.Kind.SU25_TOUCHDOWN, root.worldPoint(new Vec3(0.0, 0.5, 0.2)), (float)Math.max(0.7, 1.15 - 0.07 * this.sink));
         }

         this.airborne = 0;
      }

      double angle = a.speedbrakeAngle();
      if (!Double.isNaN(this.speedbrake)) {
         boolean changing = Math.abs(angle - this.speedbrake) > 1.0E-4;
         if (changing) {
            if (!this.moving) {
               once(level, VehicleAcoustics.Kind.SU25_AIRBRAKE, root.worldPoint(new Vec3(0.0, 2.4, -5.6)), angle > this.speedbrake ? 1.05F : 0.85F);
            }

            this.moving = true;
            this.still = 0;
         } else if (this.moving && ++this.still > 10) {
            this.moving = false;
         }
      }

      this.speedbrake = angle;
      int period = Su25Audio.period(speed);
      long tick = level.getGameTime();
      boolean alive = a.engine().running() || a.controls().engineOn() || a.engine().spool() > 0.01;
      if ((alive || this.audible[0]) && (!alive || !this.audible[0] || tick % period == 0L)) {
         this.last[0] = a.toWorld(F16Points.NOZZLE_EXIT);
         VehicleAudioNetwork.emit(
            level,
            voice(
               level,
               VehicleAcoustics.Kind.F16_ENGINE,
               this.last[0],
               Su25Audio.voice(this.aircraft, 0),
               (float)a.engine().spool(),
               alive,
               v,
               F16Audio.aux(a.engine().afterburner())
            )
         );
         this.audible[0] = alive;
      }

      boolean wind = speed > 1.5 || this.wheels && speed > 0.5;
      if ((wind || this.audible[2]) && (!wind || !this.audible[2] || tick % period == 2 % period)) {
         this.last[2] = root.worldPoint(F16Points.SEAT);
         VehicleAudioNetwork.emit(
            level,
            voice(
               level,
               VehicleAcoustics.Kind.SU25_AIRFLOW,
               this.last[2],
               Su25Audio.voice(this.aircraft, 2),
               Su25Audio.pack(speed * 4.0, this.wheels),
               wind,
               v,
               1.0F
            )
         );
         this.audible[2] = wind;
      }
   }

   static void canopy(ServerLevel level, Vec3 hinge, boolean open) {
      once(level, open ? VehicleAcoustics.Kind.SU25_CANOPY_OPEN : VehicleAcoustics.Kind.SU25_CANOPY_CLOSE, hinge, 0.98F + level.random.nextFloat() * 0.08F);
   }

   void silence(ServerLevel level) {
      for (int i : new int[]{0, 2}) {
         if (this.audible[i]) {
            VehicleAudioNetwork.emit(
               level,
               voice(
                  level,
                  i == 0 ? VehicleAcoustics.Kind.F16_ENGINE : VehicleAcoustics.Kind.SU25_AIRFLOW,
                  this.last[i],
                  Su25Audio.voice(this.aircraft, i),
                  0.0F,
                  false,
                  Vec3.ZERO,
                  1.0F
               )
            );
            this.audible[i] = false;
         }
      }
   }
}
