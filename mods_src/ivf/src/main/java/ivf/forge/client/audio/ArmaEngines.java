package ivf.forge.client.audio;

import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.ArmaEngineAudio;
import ivf.humvee.EngineLayer;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

final class ArmaEngines {
   private static final Map<UUID, Optional<ArmaEngines.State>> STATES = new HashMap<>();
   private static final Map<UUID, Long> MISSING = new HashMap<>();
   private static final Set<UUID> LATE = new HashSet<>();

   private ArmaEngines() {
   }

   static boolean late(UUID id) {
      if (id != null && LATE.remove(id)) {
         Optional<ArmaEngines.State> s = STATES.get(id);
         return s != null && s.isPresent();
      } else {
         return false;
      }
   }

   private static Entity find(UUID id) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && id != null) {
         for (Entity e : level.entitiesForRendering()) {
            if (id.equals(e.getUUID())) {
               return e;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Entity nearest(Vec3 at) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return null;
      } else {
         Entity best = null;
         double bestD = 64.0;

         for (Entity e : level.getEntities(
            (Entity)null,
            new AABB(at.x() - 8.0, at.y() - 8.0, at.z() - 8.0, at.x() + 8.0, at.y() + 8.0, at.z() + 8.0),
            ex -> ex instanceof HumveeEntity || ex instanceof Bmp2Entity
         )) {
            double d = e.position().distanceToSqr(at.x(), at.y(), at.z());
            if (d < bestD) {
               bestD = d;
               best = e;
            }
         }

         return best;
      }
   }

   private static String modelId(Entity e) {
      try {
         return IvfFleetApi.modelId(e);
      } catch (RuntimeException var2) {
         return null;
      }
   }

   private static Optional<ArmaEngines.State> state(UUID id) {
      if (id == null) {
         return Optional.empty();
      } else {
         Optional<ArmaEngines.State> s = STATES.get(id);
         if (s != null) {
            return s;
         } else {
            ClientLevel level = Minecraft.getInstance().level;
            long now = level == null ? 0L : level.getGameTime();
            Long again = MISSING.get(id);
            if (again != null && now < again && again - now <= 40L) {
               return Optional.empty();
            } else {
               Entity e = find(id);
               if (e == null) {
                  if (MISSING.size() > 512) {
                     MISSING.clear();
                  }

                  MISSING.put(id, now + 40L);
                  return Optional.empty();
               } else {
                  if (MISSING.remove(id) != null) {
                     LATE.add(id);
                  }

                  ArmaEngineAudio.Profile p = ArmaEngineAudio.of(modelId(e));
                  s = p == null ? Optional.empty() : Optional.of(new ArmaEngines.State(p, e instanceof HumveeEntity));
                  if (STATES.size() > 512) {
                     STATES.clear();
                  }

                  STATES.put(id, s);
                  return s;
               }
            }
         }
      }
   }

   private static boolean armaEngine(VehicleAcoustics.Kind kind) {
      return kind == VehicleAcoustics.Kind.ENGINE
         || kind == VehicleAcoustics.Kind.BMP2_ENGINE
         || kind == VehicleAcoustics.Kind.T72_ENGINE
         || kind == VehicleAcoustics.Kind.BRADLEY_ENGINE
         || kind == VehicleAcoustics.Kind.LEOPARD_ENGINE;
   }

   static List<? extends EngineLayer> layers(VehicleAudioNetwork.Cue cue) {
      if (!armaEngine(cue.kind())) {
         return null;
      } else {
         Optional<ArmaEngines.State> s = state(cue.engine());
         if (s.isEmpty()) {
            return null;
         } else {
            Entity e = find(cue.engine());
            double idle = 750.0;
            double max = 3600.0;
            if (e instanceof Bmp2Entity b) {
               idle = b.spec().drive().idleRpm();
               max = b.spec().drive().maxRpm();
            }

            return s.get().profile.layers(idle, max);
         }
      }
   }

   static double load(UUID engine) {
      Optional<ArmaEngines.State> s = engine == null ? null : STATES.get(engine);
      return s != null && !s.isEmpty() ? 0.8 + 0.45 * s.get().load : 1.0;
   }

   static void update(VehicleAudioNetwork.Cue cue, double time) {
      if (armaEngine(cue.kind())) {
         Optional<ArmaEngines.State> o = state(cue.engine());
         if (!o.isEmpty()) {
            ArmaEngines.State s = o.get();
            double rpm = cue.rpm();
            double speed = cue.velocity().length();
            double dt = time - s.at;
            if (s.rpm >= 0.0 && dt > 0.05 && dt < 1.5) {
               double rise = (rpm - s.rpm) / dt;
               double want = Math.max(0.0, Math.min(1.0, 0.5 + rise / 2400.0));
               if (speed < 0.3 && Math.abs(rise) < 150.0) {
                  want = 0.35;
               }

               s.load = s.load + (want - s.load) * Math.min(1.0, dt * 4.0);
               double accel = (speed - s.speed) / dt;
               if (s.wheeled && s.rpm - rpm > 456.0 && accel > -0.3 && speed > 2.0 && time - s.lastGear > 0.9) {
                  s.lastGear = time;
                  oneShot(cue, s.profile.sound("gear"), (float)s.profile.pitch());
               }

               if (accel < -3.0 && s.speed > 3.0) {
                  if (s.brakingSince < 0.0) {
                     s.brakingSince = time;
                  }

                  if (time - s.lastBrake > 3.0 && s.wheeled) {
                     s.lastBrake = time;
                     oneShot(cue, "arma.brake", 1.0F);
                  }
               } else if (accel > -0.5) {
                  s.brakingSince = -9.0;
               }

               if (s.profile.airBrakes() && speed < 0.4 && s.speed >= 0.4 && s.brakingSince > 0.0 && time - s.brakingSince < 4.0 && time - s.lastAir > 6.0) {
                  s.lastAir = time;
                  s.brakingSince = -9.0;
                  oneShot(cue, "arma.air", 1.0F);
               }
            }

            s.rpm = rpm;
            s.speed = speed;
            s.at = time;
         }
      }
   }

   static void forget(UUID engine) {
      if (engine != null) {
         Optional<ArmaEngines.State> s = STATES.get(engine);
         if (s != null && s.isPresent()) {
            s.get().rpm = -1.0;
            s.get().load = 0.5;
         }
      }
   }

   private static void oneShot(VehicleAudioNetwork.Cue cue, String sound, float pitch) {
      VehicleAudioNetwork.Cue c = new VehicleAudioNetwork.Cue(
         cue.dimension(),
         VehicleAcoustics.Kind.DOOR_OPEN,
         cue.position(),
         pitch * (float)(0.97 + 0.06 * Math.random()),
         (long)(Math.random() * 9.223372E18F),
         null,
         0.0F,
         false,
         cue.engine(),
         0L,
         Vec3.ZERO
      );
      VehicleAudioClient.playNamed(c, sound);
   }

   static String replacement(VehicleAudioNetwork.Cue cue) {
      String part = switch (cue.kind()) {
         case START, BMP2_START, T72_START, BRADLEY_START, LEOPARD_START -> "start";
         case STOP, BMP2_STOP, T72_STOP, BRADLEY_STOP, LEOPARD_STOP -> "stop";
         case DOOR_OPEN -> "door_open";
         case DOOR_CLOSE -> "door_close";
         default -> null;
      };
      if (part == null) {
         return null;
      } else {
         Entity e = nearest(cue.position());
         if (e == null) {
            return null;
         } else {
            Optional<ArmaEngines.State> s = state(e.getUUID());
            if (s.isEmpty()) {
               return null;
            } else {
               if (part.equals("start") || part.equals("stop")) {
                  forget(e.getUUID());
               }

               return s.get().profile.sound(part);
            }
         }
      }
   }

   static float pitchOf(VehicleAudioNetwork.Cue cue) {
      Entity e = nearest(cue.position());
      Optional<ArmaEngines.State> s = e == null ? Optional.empty() : state(e.getUUID());
      return s.isEmpty() ? 1.0F : (float)s.get().profile.pitch();
   }

   static VehicleAudioNetwork.Cue ownOf(VehicleAudioNetwork.Cue cue) {
      UUID ridden = AcousticScene.ridden();
      if (ridden != null && cue.clock() == null && cue.engine() == null) {
         Entity e = nearest(cue.position());
         return e != null && ridden.equals(e.getUUID())
            ? new VehicleAudioNetwork.Cue(
               cue.dimension(), cue.kind(), cue.position(), cue.pitch(), cue.seed(), null, cue.rpm(), cue.running(), ridden, 0L, cue.velocity()
            )
            : cue;
      } else {
         return cue;
      }
   }

   static void clear() {
      STATES.clear();
      MISSING.clear();
      LATE.clear();
   }

   private static final class State {
      final ArmaEngineAudio.Profile profile;
      final boolean wheeled;
      double rpm = -1.0;
      double speed = -1.0;
      double at;
      double load = 0.5;
      double lastGear = -9.0;
      double lastBrake = -9.0;
      double brakingSince = -9.0;
      double lastAir = -9.0;

      State(ArmaEngineAudio.Profile profile, boolean wheeled) {
         this.profile = profile;
         this.wheeled = wheeled;
      }
   }
}
