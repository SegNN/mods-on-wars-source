package ivf.forge.aircraft;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.Su25Points;
import ivf.aircraft.engine.R95Sh;
import ivf.aircraft.gear.LandingGear;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;

final class Su25Sounds {
   private final Su25Assembly assembly;
   private final UUID aircraft;
   private final boolean[] audible = new boolean[3];
   private final Vec3[] last = new Vec3[]{Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
   private LandingGear.Phase phase;
   private boolean wheels;
   private boolean hadWheels;
   private int airborne;
   private int still;
   private double sink;
   private double airbrake = Double.NaN;
   private boolean moving;

   Su25Sounds(Su25Assembly assembly, UUID aircraft) {
      this.assembly = assembly;
      this.aircraft = aircraft;
   }

   private static VehicleAudioNetwork.Cue voice(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 where, UUID id, float value, boolean running, Vec3 velocity) {
      return new VehicleAudioNetwork.Cue(level.dimension().location(), kind, where, 1.0F, level.random.nextLong(), id, value, running, null, -1L, velocity);
   }

   private static void once(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 where, float pitch) {
      VehicleAudioNetwork.emit(level, kind, where, Math.max(0.25F, Math.min(4.0F, pitch)));
   }

   void tick(ServerLevel level, BodyState root) {
      Su25Airframe a = this.assembly.aircraft().airframe();
      LandingGear gear = this.assembly.gear();
      Vec3 v = root.linearVelocity();
      double speed = v.length();
      LandingGear.Phase current = gear.phase();
      if (this.phase != null && current != this.phase) {
         switch (current) {
            case RETRACTING:
            case EXTENDING:
               once(level, VehicleAcoustics.Kind.SU25_GEAR, root.worldPoint(new Vec3(0.0, -1.0, 1.0)), 1.0F);
               break;
            case UP:
            case DOWN:
               once(level, VehicleAcoustics.Kind.SU25_GEAR_LOCK, root.worldPoint(new Vec3(0.0, -1.0, 1.0)), current == LandingGear.Phase.UP ? 0.85F : 1.0F);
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
            once(level, VehicleAcoustics.Kind.SU25_TOUCHDOWN, root.worldPoint(new Vec3(0.0, -1.6, 0.0)), (float)Math.max(0.7, 1.12 - 0.07 * this.sink));
         }

         this.airborne = 0;
      }

      double angle = a.airbrakeAngle();
      if (!Double.isNaN(this.airbrake)) {
         boolean changing = Math.abs(angle - this.airbrake) > 1.0E-4;
         if (changing) {
            if (!this.moving) {
               once(level, VehicleAcoustics.Kind.SU25_AIRBRAKE, root.worldPoint(new Vec3(0.0, 1.2, -2.0)), angle > this.airbrake ? 1.0F : 0.8F);
            }

            this.moving = true;
            this.still = 0;
         } else if (this.moving && ++this.still > 10) {
            this.moving = false;
         }
      }

      this.airbrake = angle;
      int period = Su25Audio.period(speed);
      long tick = level.getGameTime();

      for (int i = 0; i < 2; i++) {
         R95Sh engine = a.engine(i);
         boolean alive = engine.running() || engine.starting() || engine.spool() > 0.01;
         if ((alive || this.audible[i]) && (!alive || !this.audible[i] || tick % period == i % period)) {
            this.last[i] = a.toWorld(i == 0 ? Su25Points.ENGINE_LEFT : Su25Points.ENGINE_RIGHT);
            VehicleAudioNetwork.emit(
               level, voice(level, VehicleAcoustics.Kind.SU25_ENGINE, this.last[i], Su25Audio.voice(this.aircraft, i), (float)engine.spool(), alive, v)
            );
            this.audible[i] = alive;
         }
      }

      boolean alive = speed > 1.5 || this.wheels && speed > 0.5;
      if ((alive || this.audible[2]) && (!alive || !this.audible[2] || tick % period == 2 % period)) {
         this.last[2] = root.worldPoint(Su25Points.SEAT);
         VehicleAudioNetwork.emit(
            level,
            voice(
               level, VehicleAcoustics.Kind.SU25_AIRFLOW, this.last[2], Su25Audio.voice(this.aircraft, 2), Su25Audio.pack(speed * 4.0, this.wheels), alive, v
            )
         );
         this.audible[2] = alive;
      }
   }

   static void canopy(ServerLevel level, Vec3 hinge, boolean open) {
      once(level, open ? VehicleAcoustics.Kind.SU25_CANOPY_OPEN : VehicleAcoustics.Kind.SU25_CANOPY_CLOSE, hinge, 0.96F + level.random.nextFloat() * 0.08F);
   }

   void released(ServerLevel level, Vec3 where) {
      once(level, VehicleAcoustics.Kind.SU25_RELEASE, where, 0.95F + level.random.nextFloat() * 0.1F);
   }

   void silence(ServerLevel level) {
      for (int i = 0; i < 3; i++) {
         if (this.audible[i]) {
            VehicleAudioNetwork.emit(
               level,
               voice(
                  level,
                  i < 2 ? VehicleAcoustics.Kind.SU25_ENGINE : VehicleAcoustics.Kind.SU25_AIRFLOW,
                  this.last[i],
                  Su25Audio.voice(this.aircraft, i),
                  0.0F,
                  false,
                  Vec3.ZERO
               )
            );
            this.audible[i] = false;
         }
      }
   }
}
