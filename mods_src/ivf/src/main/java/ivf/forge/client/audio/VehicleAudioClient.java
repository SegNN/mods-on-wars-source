package ivf.forge.client.audio;

import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.client.AircraftWarningClient;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.ProjectileClient;
import ivf.forge.client.VehicleWaterClient;
import ivf.forge.client.light.GlowLights;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.Ah1zAudio;
import ivf.humvee.AircraftVoiceLayer;
import ivf.humvee.ArmaEngineAudio;
import ivf.humvee.EngineLayer;
import ivf.humvee.F16Audio;
import ivf.humvee.Mi8Audio;
import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.acoustics.Directivity;
import ivf.humvee.acoustics.Hearing;
import ivf.humvee.acoustics.Propagation;
import ivf.humvee.acoustics.RocketAudio;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.client.event.sound.SoundEvent.SoundSourceEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class VehicleAudioClient {
   private static final VehicleAcoustics.Waves<VehicleAudioClient.Queued> WAVES = new VehicleAcoustics.Waves<>();
   private static final Map<UUID, VehicleAudioClient.SpatialSound[]> ENGINES = new LinkedHashMap<>();
   private static final Set<VehicleAudioClient.SpatialSound> ACTIVE = new HashSet<>();
   private static final List<VehicleAudioClient.Arrival> ARRIVALS = new ArrayList<>();
   private static final int VOICES = 144;
   private static final int LOOPS = 96;
   private static final ArrayDeque<String> LOG = new ArrayDeque<>();
   private static final List<VehicleAudioClient.Blast> BLASTS = new ArrayList<>();
   private static ClientLevel level;
   private static long nanos;
   private static double time;
   private static Vec3 listenerAt;
   private static Vec3 listenerVelocity = Vec3.ZERO;
   private static double listenerTime;
   private static double cabin;
   private static double su25IntercomGain = 1.0;
   private static double sceneTime;
   private static UUID piloted;
   static final double BLAST_MATCH = 3.0;
   public static int vanillaSilenced;

   private static void log(String line) {
      if (LOG.size() >= 160) {
         LOG.removeFirst();
      }

      LOG.addLast(line);
   }

   public static List<String> log() {
      return List.copyOf(LOG);
   }

   private VehicleAudioClient() {
   }

   public static Vec3 listenerPosition() {
      return listener();
   }

   private static Vec3 listener() {
      Minecraft mc = Minecraft.getInstance();
      Camera camera = mc.gameRenderer.getMainCamera();
      net.minecraft.world.phys.Vec3 p = camera.isInitialized() && camera.getEntity() != null && camera.getEntity().level() == mc.level
         ? camera.getPosition()
         : (mc.getCameraEntity() != null ? mc.getCameraEntity().getEyePosition() : net.minecraft.world.phys.Vec3.ZERO);
      return new Vec3(p.x, p.y, p.z);
   }

   private static void world() {
      ClientLevel current = Minecraft.getInstance().level;
      if (current != level) {
         ACTIVE.forEach(VehicleAudioClient.SpatialSound::release);
         ACTIVE.clear();
         ENGINES.clear();
         ArmaEngines.clear();
         WAVES.clear();
         ARRIVALS.clear();
         BLASTS.clear();
         level = current;
         time = 0.0;
         sceneTime = 0.0;
         nanos = Util.getNanos();
         listenerAt = null;
         listenerVelocity = Vec3.ZERO;
         listenerTime = 0.0;
         cabin = 0.0;
         piloted = null;
         su25IntercomGain = 1.0;
      }
   }

   public static void receive(VehicleAudioNetwork.Cue cue) {
      world();
      if (level != null && cue.dimension().equals(level.dimension().location())) {
         if (cue.step() >= 0L) {
            ProjectileClient.at(cue.clock(), cue.step(), () -> {
               advance();
               WAVES.add(time, cue.position(), cue.kind().range(), new VehicleAudioClient.Queued(cue, time));
            });
         } else {
            advance();
            WAVES.add(time, cue.position(), cue.kind().range(), new VehicleAudioClient.Queued(cue, time));
            if (blast(cue.kind())) {
               if (BLASTS.size() >= 256) {
                  BLASTS.remove(0);
               }

               BLASTS.add(new VehicleAudioClient.Blast(cue.position(), time));
            }

            if (cue.kind() == VehicleAcoustics.Kind.EXPLOSION
               || cue.kind() == VehicleAcoustics.Kind.BLAST_SMALL
               || cue.kind() == VehicleAcoustics.Kind.BLAST_SHELL
               || cue.kind() == VehicleAcoustics.Kind.BLAST_TANK) {
               if (cue.kind() == VehicleAcoustics.Kind.BLAST_SMALL) {
                  GlowLights.smallBlast(cue.position().x(), cue.position().y(), cue.position().z());
               }

               GlowLights.blast(cue.position().x(), cue.position().y(), cue.position().z(), 1.0);
            }
         }
      }
   }

   private static void advance() {
      long now = Util.getNanos();
      if (nanos != 0L && !Minecraft.getInstance().isPaused()) {
         time = time + Math.max(0L, now - nanos) / 1.0E9;
      }

      nanos = now;
   }

   private static void arrived(VehicleAudioClient.Queued pending) {
      VehicleAudioNetwork.Cue cue = pending.cue();
      double distance = listener().subtract(cue.position()).length();
      if (Boolean.getBoolean("ivf.audioSmoke")) {
         ARRIVALS.add(new VehicleAudioClient.Arrival(cue.kind(), cue.position(), pending.received(), time, distance));
      }

      if (cue.kind().isEngine()) {
         VehicleAudioClient.SpatialSound[] voices = ENGINES.get(cue.engine());
         if (!cue.running()) {
            ArmaEngines.forget(cue.engine());
            if (voices != null) {
               release(voices);
               ENGINES.remove(cue.engine());
               if (cue.kind().weaponVoice()) {
                  WeaponFxAudio.tails(cue, distance, VehicleAudioClient::play);
               }
            }
         } else {
            ArmaEngines.update(cue, time);
            if (voices == null || ArmaEngines.late(cue.engine()) || Arrays.stream(voices).anyMatch(AbstractTickableSoundInstance::isStopped)) {
               if (voices != null) {
                  release(voices);
                  ENGINES.remove(cue.engine());
                  ACTIVE.removeAll(Arrays.asList(voices));
               }

               if (ENGINES.size() >= 64) {
                  return;
               }

               List<? extends EngineLayer> layers = ArmaEngines.layers(cue);
               if (layers == null) {
                  layers = EngineLayer.of(cue.kind());
               }

               VehicleAudioClient.SpatialSound[] var10000;
               if (layers != null) {
                  var10000 = layers.stream().map(layer -> VehicleAudioClient.SpatialSound.layer(cue, layer)).toArray(VehicleAudioClient.SpatialSound[]::new);
               } else {
                  switch (cue.kind()) {
                     case SU25_ENGINE:
                        var10000 = Su25Audio.ENGINE_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case SU25_AIRFLOW:
                        var10000 = Su25Audio.AIR_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case AH1Z_ROTOR:
                        var10000 = Ah1zAudio.ROTOR_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case AH1Z_TAIL:
                        var10000 = Ah1zAudio.TAIL_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case AH1Z_AIRFLOW:
                        var10000 = Ah1zAudio.AIR_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case MI8_ROTOR:
                        var10000 = Mi8Audio.ROTOR_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case MI8_TAIL:
                        var10000 = Mi8Audio.TAIL_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case F16_ENGINE:
                        var10000 = F16Audio.ENGINE_LAYERS
                           .stream()
                           .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                           .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     case BOMB_WHISTLE:
                     case GSH30:
                     case GSH23:
                        var10000 = WeaponFxAudio.voices(cue);
                        break;
                     case ROCKET_MOTOR:
                     case MISSILE_MOTOR:
                        var10000 = rockets() >= 16
                           ? new VehicleAudioClient.SpatialSound[0]
                           : (cue.kind() == VehicleAcoustics.Kind.ROCKET_MOTOR ? RocketAudio.ROCKET : RocketAudio.MISSILE)
                              .stream()
                              .map(layer -> VehicleAudioClient.SpatialSound.jet(cue, layer))
                              .toArray(VehicleAudioClient.SpatialSound[]::new);
                        break;
                     default:
                        var10000 = new VehicleAudioClient.SpatialSound[]{new VehicleAudioClient.SpatialSound(cue, true)};
                  }
               }

               voices = var10000;
               if (voices.length == 0) {
                  return;
               }

               if (!room(voices.length, distance)) {
                  return;
               }

               ENGINES.put(cue.engine(), voices);

               for (VehicleAudioClient.SpatialSound voice : voices) {
                  voice.engine(cue);
                  play(voice);
               }
            }

            for (VehicleAudioClient.SpatialSound voice : voices) {
               voice.engine(cue);
            }
         }
      } else {
         Hearing.Exposure exposure = cue.kind().exposure();
         if (exposure != null && !AcousticScene.own(cue.clock())) {
            AcousticScene.expose(exposure.at(distance));
         }

         ShockAudio.blast(cue.kind(), cue.position(), distance);
         if (ACTIVE.size() < 144) {
            if (WeaponFxAudio.handles(cue.kind())) {
               WeaponFxAudio.play(cue, distance, VehicleAudioClient::play);
            } else if (SourceTowAudio.handles(cue.kind())) {
               SourceTowAudio.play(cue, distance, VehicleAudioClient::play);
            } else if (!(cue.kind().gain(distance) < 0.001)) {
               String arma = ArmaEngines.replacement(cue);
               play(
                  arma != null
                     ? VehicleAudioClient.SpatialSound.named(ArmaEngines.ownOf(withPitch(cue, cue.pitch() * ArmaEngines.pitchOf(cue))), arma)
                     : new VehicleAudioClient.SpatialSound(cue, false)
               );
            }
         }
      }
   }

   static void playNamed(VehicleAudioNetwork.Cue cue, String sound) {
      world();
      if (level != null && ACTIVE.size() < 144) {
         double distance = listener().subtract(cue.position()).length();
         if (!(cue.kind().gain(distance) < 0.001)) {
            play(VehicleAudioClient.SpatialSound.named(cue, sound));
         }
      }
   }

   private static VehicleAudioNetwork.Cue withPitch(VehicleAudioNetwork.Cue c, float pitch) {
      return new VehicleAudioNetwork.Cue(
         c.dimension(), c.kind(), c.position(), pitch, c.seed(), c.engine(), c.rpm(), c.running(), c.clock(), c.step(), c.velocity()
      );
   }

   private static boolean room(int more, double distance) {
      int loops = 0;

      for (VehicleAudioClient.SpatialSound[] voices : ENGINES.values()) {
         loops += voices.length;
      }

      while (loops + more > 96 || ACTIVE.size() + more > 144) {
         UUID far = null;
         double most = distance * 1.25 + 2.0;
         Vec3 here = listener();

         for (Entry<UUID, VehicleAudioClient.SpatialSound[]> e : ENGINES.entrySet()) {
            if (e.getValue().length != 0) {
               VehicleAudioClient.SpatialSound v = e.getValue()[0];
               double d = new Vec3(v.getX(), v.getY(), v.getZ()).subtract(here).length();
               if (d > most) {
                  most = d;
                  far = e.getKey();
               }
            }
         }

         if (far == null) {
            return false;
         }

         VehicleAudioClient.SpatialSound[] voices = ENGINES.remove(far);
         loops -= voices.length;
         release(voices);
         ACTIVE.removeAll(Arrays.asList(voices));
      }

      return true;
   }

   private static int rockets() {
      int n = 0;

      for (VehicleAudioClient.SpatialSound[] voices : ENGINES.values()) {
         if (voices.length > 0 && voices[0].kind.rocketVoice()) {
            n++;
         }
      }

      return n;
   }

   private static void release(VehicleAudioClient.SpatialSound[] voices) {
      for (VehicleAudioClient.SpatialSound voice : voices) {
         voice.release();
         log(String.format(Locale.ROOT, "release %s after %.2f s", voice.originalSound(), time - voice.started));
      }
   }

   private static void play(VehicleAudioClient.SpatialSound sound) {
      if (ACTIVE.size() < 144) {
         sound.tick();
         ACTIVE.add(sound);
         Minecraft.getInstance().getSoundManager().play(sound);
         log(String.format(Locale.ROOT, "play %s volume=%.3f pitch=%.3f at t=%.2f", sound.originalSound(), sound.rawVolume(), sound.getPitch(), time));
      }
   }

   public static List<VehicleAudioClient.Arrival> arrivals() {
      return List.copyOf(ARRIVALS);
   }

   public static int pending() {
      return WAVES.size();
   }

   public static int engines() {
      return ENGINES.size();
   }

   public static List<String> engineReport() {
      ArrayList<String> lines = new ArrayList<>();

      for (VehicleAudioClient.SpatialSound[] voices : ENGINES.values()) {
         for (VehicleAudioClient.SpatialSound v : voices) {
            lines.add(
               String.format(
                  Locale.ROOT,
                  "%s%s rpm=%.3f volume=%.3f pitch=%.3f high=%.2f playing=%s",
                  v.originalSound(),
                  v.jetLayer != null ? "#" + (v.voiceId.getLeastSignificantBits() & 3L) : "",
                  v.currentRpm(),
                  v.rawVolume(),
                  v.getPitch(),
                  v.highFrequencyGain(),
                  Minecraft.getInstance().getSoundManager().isActive(v)
               )
            );
         }
      }

      return lines;
   }

   public static double time() {
      return time;
   }

   public static double cabin() {
      return cabin;
   }

   public static Vec3 listenerVelocity() {
      return listenerVelocity;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         world();
         advance();
         if (level != null && !Minecraft.getInstance().isPaused()) {
            listening();
            AcousticScene.frame(time - sceneTime, listener());
            sceneTime = time;
            WAVES.advance(time, listener(), (Boolean)IvfClientConfig.SOUND_DELAY.get(), VehicleAudioClient::arrived);
            ACTIVE.removeIf(s -> {
               if (s.isStopped()) {
                  return true;
               } else if (time - s.started > 0.5 && !Minecraft.getInstance().getSoundManager().isActive(s)) {
                  log(String.format(Locale.ROOT, "ended %s after %.2f s", s.originalSound(), time - s.started));
                  s.release();
                  return true;
               } else {
                  return false;
               }
            });
            ENGINES.entrySet().removeIf(e -> {
               if (Arrays.stream(e.getValue()).anyMatch(v -> time - v.heartbeat > (v.kind.weaponVoice() ? 0.45 : 3.0) || v.isStopped())) {
                  release(e.getValue());
                  return true;
               } else {
                  return false;
               }
            });
            BLASTS.removeIf(b -> time - b.time() > 6.0);
         }
      }
   }

   private static void listening() {
      Minecraft mc = Minecraft.getInstance();
      Vec3 here = listener();
      double dt = time - listenerTime;
      if (listenerAt != null && dt > 1.0E-4 && dt < 0.5) {
         Vec3 v = here.subtract(listenerAt).multiply(1.0 / dt);
         listenerVelocity = v.length() > 400.0 ? Vec3.ZERO : listenerVelocity.lerp(v, 1.0 - Math.exp(-dt / 0.08));
      } else if (dt >= 0.5) {
         listenerVelocity = Vec3.ZERO;
      }

      listenerAt = here;
      listenerTime = time;
      piloted = mc.player != null
         ? (
            mc.player.getVehicle() instanceof Su25Entity aircraft
               ? aircraft.getUUID()
               : (
                  mc.player.getVehicle() instanceof Ah1zEntity helicopter
                     ? helicopter.getUUID()
                     : (
                        mc.player.getVehicle() instanceof Mi8Entity mi8
                           ? mi8.getUUID()
                           : (mc.player.getVehicle() instanceof F16Entity f16 ? f16.getUUID() : null)
                     )
               )
         )
         : null;
      cabin = Su25Audio.cabin(cabin, piloted != null && mc.getCameraEntity() == mc.player && !mc.gameRenderer.getMainCamera().isDetached(), dt);
      boolean intercom = mc.player != null && mc.player.getVehicle() instanceof Su25Entity a && AircraftWarningClient.owns(a);
      su25IntercomGain = Su25Audio.intercomDuck(
         su25IntercomGain, intercom && AircraftWarningClient.voicePlaying(), intercom && !AircraftWarningClient.activeTone().isEmpty(), dt
      );
   }

   @SubscribeEvent
   public static void vanillaExplosion(PlaySoundEvent event) {
      SoundInstance sound = event.getSound();
      if (sound != null && sound.getLocation().equals(SoundEvents.GENERIC_EXPLODE.getLocation())) {
         Vec3 position = new Vec3(sound.getX(), sound.getY(), sound.getZ());

         for (VehicleAudioClient.Blast b : BLASTS) {
            if (time - b.time() < 1.0 && b.position().subtract(position).length() < 3.0) {
               event.setSound(null);
               vanillaSilenced++;
               return;
            }
         }
      }
   }

   static boolean blast(VehicleAcoustics.Kind kind) {
      return switch (kind) {
         case EXPLOSION, TOW_EXPLOSION, BLAST_HEAVY, BLAST_MEDIUM, BLAST_ROCKET, BLAST_AIR, MORTAR_BLAST, BLAST_SMALL, BLAST_SHELL, BLAST_TANK -> true;
         default -> false;
      };
   }

   @SubscribeEvent
   public static void source(PlaySoundSourceEvent event) {
      bind(event);
   }

   @SubscribeEvent
   public static void stream(PlayStreamingSourceEvent event) {
      bind(event);
   }

   private static void bind(SoundSourceEvent event) {
      if (event.getSound() instanceof AcousticSource spatial) {
         ((AcousticChannel)event.getChannel()).ivf$acoustics(spatial);
      }
   }

   static {
      VehicleAudioNetwork.receiver = VehicleAudioClient::receive;
   }

   public record Arrival(VehicleAcoustics.Kind kind, Vec3 origin, double received, double arrived, double distance) {
   }

   private record Blast(Vec3 position, double time) {
   }

   private record Queued(VehicleAudioNetwork.Cue cue, double received) {
   }

   public static final class SpatialSound extends AbstractTickableSoundInstance implements AcousticSource {
      public final VehicleAcoustics.Kind kind;
      private final SourceTowAudio.Layer sourceLayer;
      private final EngineLayer bikeLayer;
      private final AircraftVoiceLayer jetLayer;
      private final UUID voiceId;
      private Vec3 velocity;
      private volatile float high;
      private volatile float send;
      private final UUID owner;
      private final AcousticScene.Path path;
      private double surroundings;
      private double heartbeat;
      private final double started;
      private Vec3 from;
      private Vec3 target;
      private final MortarWhistle whistle;
      private float fromPitch;
      private float targetPitch;
      private float basePitch;
      private double fromRpm;
      private double targetRpm;
      private double fromAux;
      private double targetAux;
      private final String named;

      SpatialSound(VehicleAudioNetwork.Cue cue, boolean loop) {
         this(cue, loop, null, null, null, null);
      }

      static VehicleAudioClient.SpatialSound named(VehicleAudioNetwork.Cue cue, String sound) {
         return new VehicleAudioClient.SpatialSound(cue, false, null, null, null, sound);
      }

      SpatialSound(VehicleAudioNetwork.Cue cue, SourceTowAudio.Layer layer) {
         this(cue, false, layer, null, null, null);
      }

      static VehicleAudioClient.SpatialSound layer(VehicleAudioNetwork.Cue cue, EngineLayer layer) {
         return new VehicleAudioClient.SpatialSound(cue, true, null, layer, null, null);
      }

      static VehicleAudioClient.SpatialSound jet(VehicleAudioNetwork.Cue cue, AircraftVoiceLayer layer) {
         return new VehicleAudioClient.SpatialSound(cue, true, null, null, layer, null);
      }

      static VehicleAudioClient.SpatialSound held(VehicleAudioNetwork.Cue cue, SourceTowAudio.Layer layer) {
         return new VehicleAudioClient.SpatialSound(cue, true, layer, null, null, null);
      }

      private SpatialSound(VehicleAudioNetwork.Cue cue, boolean loop, SourceTowAudio.Layer layer, EngineLayer bike, AircraftVoiceLayer jet, String sound) {
         super(
            SoundEvent.createVariableRangeEvent(
               layer != null
                  ? layer.event()
                  : new ResourceLocation(
                     "ivf", sound != null ? sound : (bike != null ? bike.sound() : (jet != null ? jet.sound() : cue.kind().sound()))
                  )
            ),
            switch (cue.kind()) {
               case SU25_ENGINE, SU25_AIRFLOW, AH1Z_ROTOR, AH1Z_TAIL, AH1Z_AIRFLOW, MI8_ROTOR, MI8_TAIL, F16_ENGINE, START, STOP, DOOR_OPEN, DOOR_CLOSE, ENGINE, BIKE_ENGINE, BIKE_START, BIKE_STOP, BMP2_ENGINE, BMP2_START, BMP2_STOP, T72_ENGINE, T72_START, T72_STOP, BRADLEY_ENGINE, BRADLEY_START, BRADLEY_STOP, ABRAMS_ENGINE, SU25_GEAR, SU25_GEAR_LOCK, SU25_TOUCHDOWN, SU25_AIRBRAKE, SU25_RELEASE, SU25_CANOPY_OPEN, SU25_CANOPY_CLOSE, AH1Z_ENGINE, AH1Z_START, AH1Z_STOP, AH1Z_TOUCH_SOFT, AH1Z_TOUCH_HARD, AH1Z_LIFTOFF, MI8_ENGINE, MI8_START, MI8_STOP, MI8_DOOR_OPEN, MI8_DOOR_CLOSE, MI8_RAMP_OPEN, MI8_RAMP_CLOSE, LEOPARD_ENGINE, LEOPARD_START, LEOPARD_STOP -> SoundSource.NEUTRAL;
               default -> SoundSource.PLAYERS;
            },
            RandomSource.create(cue.seed())
         );
         this.velocity = Vec3.ZERO;
         this.high = 1.0F;
         this.path = new AcousticScene.Path();
         this.surroundings = 1.0;
         this.started = VehicleAudioClient.time;
         this.named = sound;
         this.kind = cue.kind();
         this.whistle = this.kind == VehicleAcoustics.Kind.MORTAR_INCOMING ? new MortarWhistle(cue.position()) : null;
         this.sourceLayer = layer;
         this.bikeLayer = bike;
         this.jetLayer = jet;
         this.voiceId = cue.engine();
         this.owner = cue.engine() != null ? cue.engine() : cue.clock();
         this.velocity = cue.velocity();
         this.x = cue.position().x();
         this.y = cue.position().y();
         this.z = cue.position().z();
         this.pitch = layer == null ? cue.pitch() : layer.pitch(this.random);
         this.looping = loop;
         this.delay = 0;
         this.relative = false;
         this.attenuation = Attenuation.NONE;
         this.heartbeat = VehicleAudioClient.time;
         this.from = this.target = cue.position();
         this.fromPitch = this.targetPitch = this.pitch;
         this.fromRpm = this.targetRpm = cue.rpm();
         this.fromAux = this.targetAux = cue.pitch();
         this.basePitch = this.pitch;
         if (loop && layer == null) {
            this.pitch = this.fromPitch = this.targetPitch = this.enginePitch(cue.rpm());
         }
      }

      private float enginePitch(double rpm) {
         return this.bikeLayer != null
            ? this.bikeLayer.pitch(rpm)
            : (
               this.jetLayer != null
                  ? this.jetLayer.pitch(rpm)
                  : (
                     this.kind == VehicleAcoustics.Kind.MI8_ENGINE
                        ? Mi8Audio.pitch(rpm)
                        : (this.kind.turboshaft() ? Ah1zAudio.pitch(rpm) : Math.min(2.0F, 0.75F + (float)rpm / 3600.0F * 0.65F))
                  )
            );
      }

      void engine(VehicleAudioNetwork.Cue cue) {
         this.from = new Vec3(this.x, this.y, this.z);
         this.target = cue.position();
         this.fromPitch = this.pitch;
         this.fromRpm = this.currentRpm();
         this.targetRpm = cue.rpm();
         this.velocity = cue.velocity();
         this.fromAux = this.currentAux();
         this.targetAux = cue.pitch();
         if (this.sourceLayer == null) {
            this.targetPitch = this.enginePitch(cue.rpm());
         }

         this.heartbeat = VehicleAudioClient.time;
      }

      private double blend() {
         return Math.min(1.0, Math.max(0.0, (VehicleAudioClient.time - this.heartbeat) / (this.jetLayer != null ? 0.2 : 0.25)));
      }

      double currentRpm() {
         double blend = this.blend();
         return this.jetLayer != null && this.jetLayer.packed()
            ? Su25Audio.pack(
               Su25Audio.speed(this.fromRpm) + (Su25Audio.speed(this.targetRpm) - Su25Audio.speed(this.fromRpm)) * blend, Su25Audio.onWheels(this.targetRpm)
            )
            : this.fromRpm + (this.targetRpm - this.fromRpm) * blend;
      }

      double currentAux() {
         return this.fromAux + (this.targetAux - this.fromAux) * this.blend();
      }

      void release() {
         this.stop();
         Minecraft.getInstance().getSoundManager().stop(this);
      }

      private double cabinFactor() {
         boolean own = VehicleAudioClient.piloted != null
            && this.voiceId != null
            && (this.jetLayer != null || this.kind.turboshaft())
            && (Su25Audio.belongs(this.voiceId, VehicleAudioClient.piloted) || Ah1zAudio.belongs(this.voiceId, VehicleAudioClient.piloted));
         return own ? VehicleAudioClient.cabin : 0.0;
      }

      private double dopplerShift(Vec3 at, double distance) {
         if (!(distance < 1.0) && !AcousticScene.own(this.voiceId)) {
            if (this.velocity.lengthSquared() < 1.0E-4 && VehicleAudioClient.listenerVelocity.lengthSquared() < 1.0E-4) {
               return 1.0;
            } else {
               Vec3 n = at.subtract(VehicleAudioClient.listener()).multiply(1.0 / distance);
               double shift = Propagation.doppler(this.velocity, VehicleAudioClient.listenerVelocity, n);
               double weight = this.kind.rocketVoice()
                  ? Propagation.dopplerWeight(distance, 2.0, 10.0)
                  : (this.jetLayer == null && !this.kind.turboshaft() ? Propagation.dopplerWeight(distance, 6.0, 25.0) : Su25Audio.dopplerWeight(distance));
               return 1.0 + (shift - 1.0) * (1.0 - this.cabinFactor()) * weight;
            }
         } else {
            return 1.0;
         }
      }

      private double directivity(Vec3 at) {
         if (this.jetLayer == null) {
            return 1.0;
         } else {
            double still = this.kind.rocketVoice() ? 30.0 : (this.jetLayer.pattern() == Directivity.Pattern.SLAP ? 3.0 : 15.0);
            double g = Directivity.gain(this.jetLayer.pattern(), this.velocity, VehicleAudioClient.listener().subtract(at), still, 1.0);
            return 1.0 + (g - 1.0) * (1.0 - this.cabinFactor());
         }
      }

      public void tick() {
         if (Minecraft.getInstance().level == VehicleAudioClient.level && VehicleAudioClient.level != null) {
            Vec3 listener = VehicleAudioClient.listener();
            if (this.looping && this.sourceLayer != null) {
               Vec3 p = this.target.add(this.velocity.multiply(Math.min(0.5, VehicleAudioClient.time - this.heartbeat)));
               this.x = p.x();
               this.y = p.y();
               this.z = p.z();
               this.pitch = WeaponFxAudio.pitch(this.kind, this.basePitch, this.targetRpm, p, listener, this.velocity);
               if (this.kind != VehicleAcoustics.Kind.BOMB_WHISTLE) {
                  this.pitch = (float)Propagation.clamp(this.pitch * this.dopplerShift(p, listener.subtract(p).length()), 0.5, 2.0);
               }
            } else if (this.looping && this.kind.rocketVoice()) {
               Vec3 p = this.target.add(this.velocity.multiply(Math.min(0.15, VehicleAudioClient.time - this.heartbeat)));
               this.x = p.x();
               this.y = p.y();
               this.z = p.z();
               this.pitch = (float)Propagation.clamp(
                  this.jetLayer.pitch(this.currentRpm(), this.currentAux()) * this.dopplerShift(p, listener.subtract(p).length()), 0.5, 2.0
               );
            } else if (this.looping) {
               double blend = this.blend();
               Vec3 p = this.from.lerp(this.target, blend);
               this.x = p.x();
               this.y = p.y();
               this.z = p.z();
               double shift = this.dopplerShift(p, listener.subtract(p).length());
               this.pitch = (float)Propagation.clamp(
                  (
                        this.bikeLayer != null
                           ? this.bikeLayer.pitch(this.currentRpm())
                           : (
                              this.jetLayer != null
                                 ? this.jetLayer.pitch(this.currentRpm(), this.currentAux())
                                 : this.fromPitch + (this.targetPitch - this.fromPitch) * (float)blend
                           )
                     )
                     * shift,
                  0.5,
                  2.0
               );
            } else if (this.whistle != null) {
               Vec3 p = this.whistle.position();
               this.x = p.x();
               this.y = p.y();
               this.z = p.z();
            }

            Vec3 at = new Vec3(this.x, this.y, this.z);
            double distance = listener.subtract(at).length();
            boolean own = AcousticScene.own(this.owner);
            if (!own) {
               this.path.update(listener, VehicleAudioClient.blast(this.kind) ? at.add(new Vec3(0.0, 2.5, 0.0)) : at, distance, VehicleAudioClient.time);
            }

            double occlusion = own ? 0.0 : this.path.occlusion();
            double night = AcousticScene.night();
            double e = own ? 0.0 : AcousticScene.enclosure();
            this.surroundings = this.directivity(at)
               * Propagation.occludedGain(occlusion)
               * (
                  own
                     ? 1.0
                     : (VehicleAudioClient.blast(this.kind) ? Math.sqrt(this.path.ground()) : this.path.ground()) * Propagation.nightGain(night, distance)
               )
               * (1.0 - 0.45 * e);
            this.volume = (float)this.expectedGain(distance);
            double h = IvfClientConfig.DISTANT_SOUND_FILTER.get() ? Propagation.nightHigh(night, this.kind.highFrequencyGain(distance)) : 1.0;
            if (this.jetLayer != null && !this.jetLayer.cockpit() || this.kind.turboshaft()) {
               h *= 1.0 - this.cabinFactor() * 0.8;
            }

            h *= Propagation.occludedHigh(occlusion) * (own ? 1.0 : this.path.groundHigh()) * (1.0 - 0.8 * e);
            if (own && this.jetLayer == null && !this.kind.turboshaft() && !this.kind.weaponVoice() && (this.kind.isEngine() || cabin(this.kind))) {
               double in = AcousticScene.enclosure();
               h *= 1.0 - 0.85 * in;
               this.volume *= (float)(1.0 - 0.38 * in);
            }

            this.high = (float)h;
            if (this.voiceId != null && this.jetLayer == null) {
               float wet = VehicleWaterClient.wetness(this.voiceId);
               if (wet > 0.0F) {
                  this.volume = this.volume
                     * (1.0F - 0.45F * wet - 0.2F * wet * (float)(0.5 + 0.5 * Math.sin(VehicleAudioClient.time * 2.0 * Math.PI * 8.0)));
                  this.high *= 1.0F - 0.75F * wet;
                  this.pitch *= 1.0F - 0.12F * wet;
               }
            }

            this.send = (float)(
               Propagation.reverbSend(distance, this.kind.reference())
                  * AcousticScene.space().wet()
                  * (1.0 - 0.6 * e)
                  * (own ? 0.35 : 1.0)
                  * (1.0 - this.cabinFactor() * 0.7)
            );
         } else {
            this.stop();
         }
      }

      private static boolean cabin(VehicleAcoustics.Kind kind) {
         return switch (kind) {
            case START, STOP, DOOR_OPEN, DOOR_CLOSE, BMP2_START, BMP2_STOP, T72_START, T72_STOP, BRADLEY_START, BRADLEY_STOP, LEOPARD_START, LEOPARD_STOP -> true;
            default -> false;
         };
      }

      private double userVolume() {
         return (Double)(this.getSource() == SoundSource.NEUTRAL ? IvfClientConfig.ENGINE_VOLUME : IvfClientConfig.WEAPON_VOLUME).get();
      }

      public double expectedGain(double distance) {
         return this.gainBeforeUser(distance) * this.userVolume() * this.surroundings;
      }

      private double gainBeforeUser(double distance) {
         if (this.jetLayer != null) {
            double swell = this.kind.rocketVoice() ? 1.0 : Math.min(1.0, (VehicleAudioClient.time - this.started) / 0.7);
            double intercom = this.jetLayer instanceof Su25Audio.Layer ? 1.0 - this.cabinFactor() * (1.0 - VehicleAudioClient.su25IntercomGain) : 1.0;
            return this.jetLayer.gain(this.currentRpm(), distance, this.cabinFactor(), this.velocity, this.currentAux())
               * swell
               * swell
               * (3.0 - 2.0 * swell)
               * intercom;
         } else if (this.bikeLayer != null) {
            double rpm = this.currentRpm();
            double swell = Math.min(1.0, (VehicleAudioClient.time - this.started) / 0.7);
            return this.kind.gain(distance)
               * this.bikeLayer.gain(rpm)
               * this.bikeLayer.loudness(rpm)
               * swell
               * swell
               * (3.0 - 2.0 * swell)
               * (this.bikeLayer instanceof ArmaEngineAudio.Layer ? ArmaEngines.load(this.voiceId) : 1.0);
         } else if (this.kind == VehicleAcoustics.Kind.MI8_ENGINE) {
            return this.kind.gain(distance) * Mi8Audio.loudness(this.currentRpm()) * Mi8Audio.engineInside(this.cabinFactor());
         } else if (this.kind.turboshaft()) {
            return this.kind.gain(distance) * Ah1zAudio.loudness(this.currentRpm()) * Ah1zAudio.engineInside(this.cabinFactor());
         } else {
            return this.sourceLayer == null ? this.kind.gain(distance) : this.sourceLayer.gain(distance);
         }
      }

      public float rawVolume() {
         return this.volume;
      }

      public String originalSound() {
         return this.named != null
            ? this.named
            : (
               this.sourceLayer != null
                  ? this.sourceLayer.original()
                  : (this.bikeLayer != null ? this.bikeLayer.sound() : (this.jetLayer != null ? this.jetLayer.sound() : this.kind.sound()))
            );
      }

      @Override
      public float highFrequencyGain() {
         return this.high;
      }

      @Override
      public float reverbSend() {
         return this.send;
      }

      @Override
      public boolean deafened() {
         return this.bikeLayer != null || this.jetLayer != null || !VehicleAudioClient.blast(this.kind);
      }

      public boolean canStartSilent() {
         return this.looping || this.sourceLayer != null;
      }
   }
}
