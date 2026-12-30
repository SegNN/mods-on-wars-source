package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zAirframe;
import ivf.aircraft.ah1z.Ah1zDrive;
import ivf.aircraft.ah1z.Ah1zFlight;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.Ah1zAudio;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;

final class Ah1zSounds {
   private static final int ENGINES = 2;
   private static final int ROTOR = 2;
   private static final int TAIL = 3;
   private static final int AIR = 4;
   private static final int VOICES = 5;
   private final Ah1zAssembly assembly;
   private final UUID aircraft;
   private final boolean[] audible = new boolean[5];
   private final Vec3[] last = new Vec3[5];
   private final Ah1zDrive.Phase[] phase = new Ah1zDrive.Phase[]{Ah1zDrive.Phase.OFF, Ah1zDrive.Phase.OFF};
   private boolean skids = true;
   private boolean known;
   private int airborne;
   private int grounded;
   private double sink;

   Ah1zSounds(Ah1zAssembly assembly, UUID aircraft) {
      this.assembly = assembly;
      this.aircraft = aircraft;
      Arrays.fill(this.last, Vec3.ZERO);
   }

   private UUID id(int slot) {
      return Ah1zAudio.voice(this.aircraft, switch (slot) {
         case 2 -> 0;
         case 3 -> 1;
         case 4 -> 2;
         default -> 4 + slot;
      });
   }

   private static VehicleAcoustics.Kind kind(int slot) {
      return switch (slot) {
         case 2 -> VehicleAcoustics.Kind.AH1Z_ROTOR;
         case 3 -> VehicleAcoustics.Kind.AH1Z_TAIL;
         case 4 -> VehicleAcoustics.Kind.AH1Z_AIRFLOW;
         default -> VehicleAcoustics.Kind.AH1Z_ENGINE;
      };
   }

   private static VehicleAudioNetwork.Cue voice(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 where, UUID id, float value, boolean running, Vec3 velocity) {
      return new VehicleAudioNetwork.Cue(level.dimension().location(), kind, where, 1.0F, level.random.nextLong(), id, value, running, null, -1L, velocity);
   }

   private static void once(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 where, float pitch) {
      VehicleAudioNetwork.emit(level, kind, where, Math.max(0.25F, Math.min(4.0F, pitch)));
   }

   private void send(ServerLevel level, int slot, boolean alive, Vec3 where, float value, Vec3 velocity, int period) {
      if (alive || this.audible[slot]) {
         if (!alive || !this.audible[slot] || level.getGameTime() % period == slot % period) {
            this.last[slot] = where;
            VehicleAudioNetwork.emit(level, voice(level, kind(slot), where, this.id(slot), value, alive, velocity));
            this.audible[slot] = alive;
         }
      }
   }

   void tick(ServerLevel level, BodyState root) {
      Ah1zDrive d = this.assembly.drive();
      Vec3 v = root.linearVelocity();
      double ground = Math.hypot(v.x(), v.z());
      int period = Ah1zAudio.period(Math.max(ground, Math.abs(v.y())));

      for (int i = 0; i < 2; i++) {
         Vec3 where = root.worldPoint(i == 0 ? Ah1zPoints.ENGINE_LEFT : Ah1zPoints.ENGINE_RIGHT);
         Ah1zDrive.Phase now = d.phase(i);
         if (now != this.phase[i]) {
            if (now == Ah1zDrive.Phase.STARTING) {
               VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.AH1Z_START, where, 1.0F);
            }

            if (now == Ah1zDrive.Phase.STOPPING) {
               VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.AH1Z_STOP, where, 1.0F);
            }

            this.phase[i] = now;
         }

         this.send(level, i, d.gas(i) > 0.01, where, (float)d.gas(i), v, v.length() > 1.0 ? 3 : 5);
      }

      double nr = d.rotor();
      boolean turning = nr > 0.02;
      this.send(level, 2, turning, root.worldPoint(Ah1zPoints.ROTOR_HUB), (float)nr, v, period);
      Ah1zAirframe airframe = this.assembly.airframe();
      Ah1zFlight fm = this.assembly.flightModel();
      boolean tail = turning && airframe.tailRotorIntact() && (fm == null || !fm.model().tailRotorLost());
      this.send(level, 3, tail, this.assembly.toWorld(Ah1zPoints.TAIL_ROTOR_HUB), (float)nr, v, period);
      boolean now = this.assembly.onSkids();
      if (!this.known) {
         this.skids = now;
         this.known = true;
         this.grounded = now ? 40 : 0;
      }

      Vec3 foot = root.worldPoint(new Vec3(0.0, 0.262, 0.0));
      if (!now) {
         if (this.skids && this.grounded > 20) {
            once(level, VehicleAcoustics.Kind.AH1Z_LIFTOFF, foot, 0.95F + level.random.nextFloat() * 0.1F);
         }

         this.airborne++;
         this.grounded = 0;
         this.sink = Math.max(0.0, -v.y());
      } else {
         if (!this.skids && this.airborne > 10 && this.sink > 0.15) {
            once(
               level,
               this.sink > 1.6 ? VehicleAcoustics.Kind.AH1Z_TOUCH_HARD : VehicleAcoustics.Kind.AH1Z_TOUCH_SOFT,
               foot,
               (float)Math.max(0.8, Math.min(1.1, 1.12 - 0.05 * this.sink)) + level.random.nextFloat() * 0.04F
            );
         }

         if (now) {
            this.airborne = 0;
         }

         this.grounded++;
      }

      this.skids = now;
      boolean wind = ground > 1.0 || now && ground > 0.3 || Math.abs(v.y()) > 2.0;
      this.send(level, 4, wind, root.worldPoint(Ah1zPoints.SEAT_REAR), Ah1zAudio.pack(Math.hypot(ground, v.y() * 0.5), now), v, period);
   }

   static void door(ServerLevel level, Vec3 hinge, boolean open) {
      VehicleAudioNetwork.emit(
         level, open ? VehicleAcoustics.Kind.SU25_CANOPY_OPEN : VehicleAcoustics.Kind.SU25_CANOPY_CLOSE, hinge, 0.96F + level.random.nextFloat() * 0.08F
      );
   }

   void silence(ServerLevel level) {
      for (int i = 0; i < 5; i++) {
         if (this.audible[i]) {
            VehicleAudioNetwork.emit(level, voice(level, kind(i), this.last[i], this.id(i), 0.0F, false, Vec3.ZERO));
            this.audible[i] = false;
         }
      }
   }
}
