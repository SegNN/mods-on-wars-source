package ivf.forge.client.audio;

import io.netty.buffer.Unpooled;
import ivf.forge.client.ProjectileClient;
import ivf.forge.client.VehicleImpactClient;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.ImpactFx;
import ivf.humvee.ImpactWatch;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.acoustics.RocketAudio;
import ivf.physics.math.Vec3;
import ivf.render.projectile.ProjectilePath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AudioClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.audioSmoke");
   private static final List<AudioClientSmoke.NativeVoice> VOICES = Collections.synchronizedList(new ArrayList<>());
   private static final List<AudioClientSmoke.ImpactVoice> IMPACTS = Collections.synchronizedList(new ArrayList<>());
   private static String passed;
   private static volatile String nativeFailure;
   private static volatile int vanillaBlasts;
   private static int ticks;
   private static int stageTick;
   private static volatile int stage;
   private static volatile boolean finished;
   private static CompletableFuture<Void> action;
   private static final UUID ENGINE = UUID.randomUUID();
   private static final UUID JET = UUID.randomUUID();
   private static final UUID ROCKET = UUID.randomUUID();
   private static final List<Double> ROCKET_PITCH = Collections.synchronizedList(new ArrayList<>());
   private static volatile int rocketTicks;
   private static double maxShift;
   private static boolean rang;
   private static Vec3 origin;
   private static String acousticsLine = "";
   private static final UUID SHOOTER = UUID.randomUUID();

   private AudioClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.audioSmokeReport"));
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void source(PlaySoundSourceEvent event) {
      if (ENABLED) {
         if (event.getSound().getLocation().equals(SoundEvents.GENERIC_EXPLODE.getLocation())) {
            vanillaBlasts++;
         }

         ResourceLocation location = event.getSound().getLocation();
         if (location.getNamespace().equals("ivf") && location.getPath().startsWith("impact.")) {
            try {
               AcousticChannel channel = (AcousticChannel)event.getChannel();
               int source = channel.ivf$source();
               int buffer = AL10.alGetSourcei(source, 4105);
               float[] position = new float[3];
               AL10.alGetSourcefv(source, 4100, position);
               IMPACTS.add(
                  new AudioClientSmoke.ImpactVoice(
                     location.getPath(),
                     AL10.alGetBufferi(buffer, 8195),
                     AL10.alGetSourcef(source, 4106),
                     AL10.alGetSourcef(source, 4099),
                     new Vec3(position[0], position[1], position[2]).subtract(origin).length(),
                     AL10.alGetError()
                  )
               );
            } catch (Throwable var13) {
               nativeFailure = var13.toString();
            }
         } else if (event.getSound() instanceof VehicleAudioClient.SpatialSound sound) {
            try {
               AcousticChannel channel = (AcousticChannel)event.getChannel();
               int source = channel.ivf$source();
               int filter = channel.ivf$filter();
               int buffer = AL10.alGetSourcei(source, 4105);
               float high = filter == 0 ? -1.0F : EXTEfx.alGetFilterf(filter, 2);
               double distance = new Vec3(sound.getX(), sound.getY(), sound.getZ()).subtract(origin).length();
               float[] position = new float[3];
               AL10.alGetSourcefv(source, 4100, position);
               double positionError = new Vec3(position[0], position[1], position[2])
                  .subtract(new Vec3(sound.getX(), sound.getY(), sound.getZ()))
                  .length();
               VOICES.add(
                  new AudioClientSmoke.NativeVoice(
                     sound.kind,
                     sound.originalSound(),
                     distance,
                     AL10.alGetBufferi(buffer, 8195),
                     AL10.alGetSourcef(source, 4106),
                     sound.expectedGain(distance),
                     AL10.alGetSourcef(source, 4099),
                     high,
                     AL10.alGetSourcei(source, 514),
                     filter,
                     positionError,
                     AL10.alGetError(),
                     (double)(sound.highFrequencyGain() * AcousticScene.high())
                  )
               );
            } catch (Throwable var14) {
               nativeFailure = var14.toString();
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (stage >= 2) {
               maxShift = Math.max(maxShift, AcousticScene.hearing().shift());
               if (AcousticScene.hearing().ringing() > 0.05) {
                  rang = true;
               }
            }

            if (nativeFailure != null) {
               throw new IllegalStateException(nativeFailure);
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && mc.screen != null) {
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.renderDistance().set(4);
               mc.options.simulationDistance().set(4);
               mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
               mc.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(1.0);
               mc.options.getSoundSourceOptionInstance(SoundSource.NEUTRAL).set(1.0);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF spatial audio check", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-audio-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(343L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.level != null && mc.player != null && mc.hasSingleplayerServer() && ticks - stageTick > 80) {
               mc.setScreen(null);
               mc.mouseHandler.releaseMouse();
               net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
               origin = new Vec3(camera.x, camera.y, camera.z);
               if (Boolean.getBoolean("ivf.audioSmoke.knocks")) {
                  passed = "Knocks alone.";
                  next(10);
                  return;
               }

               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(
                  () -> {
                     ServerLevel world = server.overworld();
                     Vec3 far = origin.add(new Vec3(800.0, 0.0, 0.0));
                     if (world.hasChunk((int)Math.floor(far.x()) >> 4, (int)Math.floor(far.z()) >> 4)) {
                        throw new IllegalStateException("800 m source unexpectedly has a loaded chunk");
                     } else {
                        wire(world.dimension().location());

                        for (double distance : new double[]{10.0, 100.0, 343.0, 800.0}) {
                           VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.M2, origin.add(new Vec3(distance, 0.0, 0.0)), 1.0F);
                        }

                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.DSHK, origin.add(new Vec3(-100.0, 0.0, 0.0)), 1.0F);
                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.MK19, origin.add(new Vec3(0.0, 0.0, 40.0)), 1.0F);
                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.START, origin.add(new Vec3(0.0, 0.0, 80.0)), 1.0F);

                        for (VehicleAcoustics.Kind kind : new VehicleAcoustics.Kind[]{
                           VehicleAcoustics.Kind.TOW,
                           VehicleAcoustics.Kind.SMOKE,
                           VehicleAcoustics.Kind.RELOAD,
                           VehicleAcoustics.Kind.IMPACT,
                           VehicleAcoustics.Kind.STOP,
                           VehicleAcoustics.Kind.DOOR_OPEN,
                           VehicleAcoustics.Kind.DOOR_CLOSE
                        }) {
                           VehicleAudioNetwork.emit(world, kind, origin.add(new Vec3(0.0, 0.0, 10.0)), 1.0F);
                        }

                        for (double distance : new double[]{2.0, 64.0, 200.0}) {
                           VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.TOW, origin.add(new Vec3(0.0, 0.0, distance)), 1.0F);
                        }

                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.TOW_RELOAD, origin.add(new Vec3(0.0, 0.0, 2.0)), 1.0F);
                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.TOW_EXPLOSION, origin.add(new Vec3(0.0, 0.0, 10.0)), 1.0F);
                        Vec3 towBlast = origin.add(new Vec3(0.0, 0.0, 10.0));
                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.EXPLOSION, towBlast, 0.7F);
                        world.explode(null, towBlast.x(), towBlast.y(), towBlast.z(), 0.5F, ExplosionInteraction.NONE);
                        Vec3 blast = origin.add(new Vec3(0.0, 0.0, -40.0));
                        VehicleAudioNetwork.emit(world, VehicleAcoustics.Kind.EXPLOSION, blast, 1.0F);
                        world.explode(null, blast.x(), blast.y(), blast.z(), 0.5F, ExplosionInteraction.NONE);
                        world.explode(null, origin.x() + 30.0, origin.y(), origin.z() + 30.0, 0.5F, ExplosionInteraction.NONE);
                        mc.execute(
                           () -> VehicleAudioClient.receive(
                              new VehicleAudioNetwork.Cue(
                                 new ResourceLocation("minecraft:the_nether"), VehicleAcoustics.Kind.TOW, origin, 1.0F, 0L, null, 0.0F, false
                              )
                           )
                        );
                     }
                  },
                  server
               );
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - stageTick > 160) {
               List<VehicleAudioClient.Arrival> arrivals = VehicleAudioClient.arrivals();
               if (arrivals.size() != 21 || vanillaBlasts != 1) {
                  throw new IllegalStateException("Duplicate/missing/wrong-dimension waves: " + arrivals + " vanilla=" + vanillaBlasts);
               }

               for (VehicleAudioClient.Arrival arrival : arrivals) {
                  double error = arrival.arrived() - arrival.received() - VehicleAcoustics.delay(arrival.distance());
                  if (error < -0.002 || error > 0.09) {
                     throw new IllegalStateException("Propagation error: " + error + " " + arrival);
                  }
               }

               synchronized (VOICES) {
                  if (VOICES.size() != 22) {
                     throw new IllegalStateException("Missing native voices: " + VOICES);
                  }

                  Iterator var43 = VOICES.iterator();

                  while (true) {
                     if (var43.hasNext()) {
                        AudioClientSmoke.NativeVoice voice = (AudioClientSmoke.NativeVoice)var43.next();
                        if (voice.channels() == 1
                           && voice.relative() == 0
                           && voice.filter() != 0
                           && !(voice.positionError() > 0.001)
                           && voice.error() == 0
                           && !(Math.abs(voice.high() - voice.expectedHigh()) > 0.005)
                           && !(voice.high() > voice.kind().highFrequencyGain(voice.distance()) * 1.25 + 0.005)
                           && !(Math.abs(voice.gain() - voice.expectedGain()) > 0.005)
                           && (!SourceTowAudio.handles(voice.kind()) || !(Math.abs(voice.pitch() - 1.0F) > 0.001))) {
                           continue;
                        }

                        throw new IllegalStateException("Native spatial/filter state: " + voice);
                     }

                     Map<String, Long> expected = Map.of(
                        "qmp_d:9m37_001", 1L, "qmp_d:Missile_small_close_2", 1L, "qmp_d:Missile_small_dist_2", 4L, "qmp_d:kornet_reload_boltback_01", 1L
                     );

                     for (Entry<String, Long> entry : expected.entrySet()) {
                        if (VOICES.stream().filter(vx -> vx.original().equals(entry.getKey())).count() != entry.getValue()) {
                           throw new IllegalStateException("Original QMP TOW sound layer: " + entry + " " + VOICES);
                        }
                     }

                     if (VOICES.stream()
                           .filter(
                              vx -> vx.kind() == VehicleAcoustics.Kind.EXPLOSION && Math.abs(vx.distance() - 10.0) < 0.01 && Math.abs(vx.pitch() - 0.7) < 0.001
                           )
                           .count()
                        != 1L) {
                        throw new IllegalStateException("MTS vanilla TOW blast missing or duplicated: " + VOICES);
                     }
                     break;
                  }
               }

               if (SourceTowAudio.diagnostics().getOrDefault("missing:mtsofficialpack:explode_missile", 0L) != 1L) {
                  throw new IllegalStateException("Missing source blast was replaced or not routed: " + SourceTowAudio.diagnostics());
               }

               Files.createDirectories(output());
               Files.writeString(
                  output().resolve("tow-sounds.txt"),
                  "PASS: three original launch layers at 2/10/64/200 m, original reload, mono native sources, exact pitch and piecewise gains; absent custom OCP missile layer stays silent, MTS vanilla explosion plays once at pitch 0.7.\n"
                     + SourceTowAudio.diagnostics()
                     + "\n"
               );
               next(3);
            } else if (stage == 3) {
               if (ticks - stageTick == 45) {
                  action = mc.reloadResourcePacks();
               }

               if (ticks - stageTick > 120 && action.isDone()) {
                  next(4);
               }
            } else if (stage == 4 && ticks - stageTick > 70) {
               long engines;
               synchronized (VOICES) {
                  engines = VOICES.stream().filter(vx -> vx.kind() == VehicleAcoustics.Kind.ENGINE).count();
               }

               if (engines < 2L || VehicleAudioClient.engines() != 0) {
                  throw new IllegalStateException("Engine restart/stop: " + engines + " loops=" + VehicleAudioClient.engines());
               }

               action = CompletableFuture.runAsync(
                  () -> VehicleAudioNetwork.emit(
                     mc.getSingleplayerServer().overworld(),
                     new VehicleAudioNetwork.Cue(
                        mc.level.dimension().location(), VehicleAcoustics.Kind.SU25_ENGINE, origin.add(new Vec3(40.0, 0.0, 0.0)), 1.0F, 0L, JET, 1.0F, true
                     )
                  ),
                  mc.getSingleplayerServer()
               );
               next(5);
            } else if (stage == 5 && action.isDone() && ticks - stageTick > 40) {
               synchronized (VOICES) {
                  List<AudioClientSmoke.NativeVoice> jet = VOICES.stream().filter(vx -> vx.kind() == VehicleAcoustics.Kind.SU25_ENGINE).toList();
                  if (jet.size() != 4) {
                     throw new IllegalStateException("Missing Su-25 engine layers: " + jet);
                  }

                  for (AudioClientSmoke.NativeVoice v : jet) {
                     if (v.channels() != 1
                        || v.relative() != 0
                        || v.positionError() > 0.001
                        || Math.abs(v.distance() - 40.0) > 0.001
                        || v.filter() == 0
                        || v.error() != 0) {
                        throw new IllegalStateException("Su-25 native 3D source: " + v);
                     }
                  }
               }

               if (VehicleAudioClient.engines() != 1) {
                  throw new IllegalStateException("Su-25 voice did not stay alive");
               }

               action = CompletableFuture.runAsync(
                  () -> VehicleAudioNetwork.emit(
                     mc.getSingleplayerServer().overworld(),
                     new VehicleAudioNetwork.Cue(
                        mc.level.dimension().location(), VehicleAcoustics.Kind.SU25_ENGINE, origin.add(new Vec3(40.0, 0.0, 0.0)), 1.0F, 0L, JET, 0.0F, false
                     )
                  ),
                  mc.getSingleplayerServer()
               );
               next(6);
            } else if (stage == 6 && action.isDone() && ticks - stageTick > 20) {
               if (VehicleAudioClient.engines() != 0) {
                  throw new IllegalStateException("Su-25 shutdown left active loops");
               }

               rocketTicks = 0;
               next(7);
            } else if (stage == 7) {
               for (String line : VehicleAudioClient.engineReport()) {
                  if (line.startsWith("acoustics.rocket_motor#")) {
                     Matcher m = Pattern.compile("pitch=([0-9.]+)").matcher(line);
                     if (m.find()) {
                        ROCKET_PITCH.add(Double.parseDouble(m.group(1)));
                     }
                  }
               }

               if (ticks - stageTick > 110) {
                  next(8);
               }
            } else if (stage == 8) {
               double hi = ROCKET_PITCH.stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
               double lo = ROCKET_PITCH.stream().mapToDouble(Double::doubleValue).min().orElse(1.0);
               if (ROCKET_PITCH.size() < 10 || hi < 1.3 || lo > 0.85) {
                  throw new IllegalStateException("Rocket Doppler: " + ROCKET_PITCH);
               }

               if (VehicleAudioClient.engines() != 0) {
                  throw new IllegalStateException("Rocket voice not let go");
               }

               String reverb = EfxReverb.state();
               if (!reverb.equals("eaxreverb") && !reverb.equals("reverb") || EfxReverb.updates() < 1) {
                  throw new IllegalStateException("Reverb slot: " + reverb + " updates=" + EfxReverb.updates());
               }

               if (maxShift < 0.5 || !rang) {
                  throw new IllegalStateException("Blast deafening at 10 m: shift=" + maxShift + " rang=" + rang);
               }

               if (ShockAudio.report().contains("fragments=0 ")) {
                  throw new IllegalStateException("No fragments after the 10 m blasts: " + ShockAudio.report());
               }

               acousticsLine = String.format(
                  Locale.ROOT,
                  "PASS: rocket at 150 m/s past at 20 m, motor pitch %.3f approaching .. %.3f leaving (%d samples); reverb %s (%d updates); 10 m blast deafened to %.2f, ears rang; %s; scene %s%n",
                  hi,
                  lo,
                  ROCKET_PITCH.size(),
                  reverb,
                  EfxReverb.updates(),
                  maxShift,
                  ShockAudio.report(),
                  AcousticScene.report()
               );
               next(9);
            } else if (stage == 9) {
               int k = ticks - stageTick;
               if (k >= 1 && k <= 12) {
                  ProjectileClient.receive(frame(9001L, HumveeWeaponSystem.Weapon.M2, k, -270.0, 900.0, 5.0, k < 12));
               }

               if (k >= 1 && k <= 20) {
                  ProjectileClient.receive(frame(9002L, HumveeWeaponSystem.Weapon.MK19, k, -120.0, 240.0, -3.0, k < 20));
               }

               if (k > 70) {
                  String shock = ShockAudio.report();
                  if (shock.contains("cracks=0 ") || shock.contains("whooshes=0 ")) {
                     throw new IllegalStateException("Rounds passing made no crack or whoosh: " + shock);
                  }

                  Files.createDirectories(output());
                  Files.writeString(
                     output().resolve("acoustics.txt"),
                     acousticsLine
                        + "PASS: an M2 round at 900 m/s 5 m off and a 40 mm grenade at 240 m/s 3 m off, through the client's projectile path: "
                        + shock
                        + "\n"
                  );
                  passed = "PASS: 21 initial server-to-client cues and 22 initial native voices without source entities; original QMP TOW launch/reload layers at 2/10/64/200 m; missing custom OCP layer stays silent, MTS vanilla TOW blast plays once; 10/100/343/800 m wavefront delays; unloaded 800 m source chunk; dimension isolation and packet round-trip; actual mono OpenAL sources, world positions, distance gain and EFX low-pass. IVF blast suppresses only its duplicate vanilla sound. Engine restarts after resource reload and stops after delayed shutdown. Su-25's four real engine layers arrive over the server channel as mono, non-relative OpenAL sources at 40 m, keep playing and stop together.\n";
                  next(10);
               }
            } else if (stage == 10) {
               if (ticks - stageTick == 2) {
                  ClientLevel level = mc.level;
                  int h = level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(origin.x()) + 5, (int)Math.floor(origin.z()));
                  double ground = h + 0.05;
                  double x = Math.floor(origin.x()) + 5.5;
                  double z = Math.floor(origin.z()) + 0.5;
                  int humvee = 3;
                  int mass4 = 4 << humvee;
                  int mass0 = 0;
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.HIT.ordinal() | mass4,
                        ImpactFx.quantize(0.6),
                        ImpactFx.packPosition(x),
                        ImpactFx.packPosition(ground),
                        ImpactFx.packPosition(z),
                        64
                     )
                  );
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.HIT.ordinal() | mass0,
                        ImpactFx.quantize(0.6),
                        ImpactFx.packPosition(x),
                        ImpactFx.packPosition(ground),
                        ImpactFx.packPosition(z + 3.0),
                        64
                     )
                  );
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.SCRAPE.ordinal() | 4 | mass4,
                        ImpactFx.quantize(0.5),
                        ImpactFx.packPosition(x),
                        ImpactFx.packPosition(ground + 0.5),
                        ImpactFx.packPosition(z - 6.0),
                        64
                     )
                  );
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.LANDING.ordinal() | mass4,
                        ImpactFx.quantize(0.45),
                        ImpactFx.packPosition(x + 45.0),
                        ImpactFx.packPosition(ground),
                        ImpactFx.packPosition(z),
                        0
                     )
                  );
                  int truck = ImpactFx.Hull.TRUCK.ordinal() << 6 | 6 << humvee;
                  int armour = ImpactFx.Hull.ARMOUR.ordinal() << 6 | 7 << humvee;
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.HIT.ordinal() | truck,
                        ImpactFx.quantize(0.6),
                        ImpactFx.packPosition(x + 2.0),
                        ImpactFx.packPosition(ground + 0.0),
                        ImpactFx.packPosition(z + 6.0),
                        64
                     )
                  );
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.HIT.ordinal() | armour | 4,
                        ImpactFx.quantize(0.6),
                        ImpactFx.packPosition(x + 4.0),
                        ImpactFx.packPosition(ground + 0.8),
                        ImpactFx.packPosition(z + 9.0),
                        64
                     )
                  );
                  VehicleImpactClient.receive(
                     new VehicleNetwork.Impact(
                        ImpactWatch.Kind.LANDING.ordinal() | armour,
                        ImpactFx.quantize(0.45),
                        ImpactFx.packPosition(x + 6.0),
                        ImpactFx.packPosition(ground + 0.0),
                        ImpactFx.packPosition(z + 12.0),
                        64
                     )
                  );
               } else if (ticks - stageTick > 60) {
                  TreeMap<String, Integer> names = new TreeMap<>();
                  double farthest = 0.0;
                  synchronized (IMPACTS) {
                     for (AudioClientSmoke.ImpactVoice vx : IMPACTS) {
                        names.merge(vx.event(), 1, Integer::sum);
                        if (vx.channels() != 1 || vx.error() != 0 || vx.gain() <= 0.0F) {
                           throw new IllegalStateException("Knock sound is not a mono 3D source: " + vx);
                        }
                     }
                  }

                  for (String rubble : List.of("impact.concrete", "impact.stone", "impact.wood", "impact.dirt")) {
                     names.remove(rubble);
                  }

                  Map<String, Integer> expected = Map.of(
                     "impact.car_heavy",
                     1,
                     "impact.car_light",
                     1,
                     "impact.scrape",
                     1,
                     "impact.car_bottom",
                     1,
                     "impact.damper_car",
                     1,
                     "impact.truck_heavy",
                     1,
                     "impact.armour_heavy",
                     1,
                     "impact.armour_parts",
                     1,
                     "impact.armour_bottom",
                     1,
                     "impact.damper_armour",
                     1
                  );
                  if (!names.equals(new TreeMap<>(expected))) {
                     throw new IllegalStateException("Knock sounds: " + names + " " + IMPACTS);
                  }

                  Map<String, Long> particles = VehicleParticleClient.diagnostics().emitted();
                  if (particles.getOrDefault("knock", 0L) < 3L || particles.getOrDefault("spark", 0L) < 1L || particles.getOrDefault("debris", 0L) < 10L) {
                     throw new IllegalStateException("Knock particles from the source definitions: " + particles);
                  }

                  Files.createDirectories(output());
                  Files.writeString(output().resolve("impact-sounds.txt"), "sounds " + names + "\nvoices " + IMPACTS + "\nparticles " + particles + "\n");
                  finish(passed + " Knocks: " + names + " as mono 3D sources, source particles " + particles.getOrDefault("debris", 0L) + " debris.\n", mc);
               }
            }

            if (ticks > 1300) {
               throw new IllegalStateException("Audio fixture timeout stage=" + stage);
            }
         } catch (Throwable var20) {
            finish("FAIL: " + var20, mc);
         }
      }
   }

   private static WeaponNetwork.ProjectileFrame frame(
      long id, HumveeWeaponSystem.Weapon weapon, int age, double start, double speed, double side, boolean alive
   ) {
      Vec3 velocity = new Vec3(speed, 0.0, 0.0);
      Vec3 a = origin.add(new Vec3(start + speed * 0.05 * (age - 1), 0.0, side));
      Vec3 b = a.add(velocity.multiply(0.05));
      return new WeaponNetwork.ProjectileFrame(
         SHOOTER,
         id,
         weapon.ordinal(),
         age,
         1L,
         new ProjectilePath(List.of(new ProjectilePath.Node(0.0, a, velocity), new ProjectilePath.Node(1.0, b, velocity)), alive)
      );
   }

   private static void wire(ResourceLocation dimension) {
      Iterator var1 = List.of(
            new VehicleAudioNetwork.Cue(dimension, VehicleAcoustics.Kind.M2, origin, 1.0F, 42L, null, 0.0F, false),
            new VehicleAudioNetwork.Cue(dimension, VehicleAcoustics.Kind.ENGINE, origin, 1.0F, 43L, ENGINE, 1600.0F, true),
            new VehicleAudioNetwork.Cue(dimension, VehicleAcoustics.Kind.TOW_RELOAD, origin, 1.0F, 44L, null, 0.0F, false),
            new VehicleAudioNetwork.Cue(dimension, VehicleAcoustics.Kind.TOW_EXPLOSION, origin, 1.0F, 45L, null, 0.0F, false)
         )
         .iterator();

      while (true) {
         if (var1.hasNext()) {
            VehicleAudioNetwork.Cue cue = (VehicleAudioNetwork.Cue)var1.next();
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

            try {
               VehicleAudioNetwork.encode(cue, buffer);
               if (cue.equals(VehicleAudioNetwork.decode(buffer)) && buffer.readableBytes() == 0) {
                  continue;
               }

               throw new IllegalStateException("Audio wire round-trip");
            } finally {
               buffer.release();
            }
         }

         try {
            new VehicleAudioNetwork.Cue(dimension, VehicleAcoustics.Kind.ENGINE, origin, 1.0F, 0L, null, 0.0F, true);
            throw new IllegalStateException("Invalid engine cue accepted");
         } catch (IllegalArgumentException var9) {
            try {
               new VehicleAudioNetwork.Cue(dimension, VehicleAcoustics.Kind.M2, origin, 0.1F, 0L, null, 0.0F, false);
               throw new IllegalStateException("Invalid pitch accepted");
            } catch (IllegalArgumentException var8) {
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void server(LevelTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END && event.level instanceof ServerLevel world && world == Minecraft.getInstance().getSingleplayerServer().overworld()) {
         if (stage == 7) {
            int t = rocketTicks++;
            if (t <= 40 && t % 2 == 0) {
               boolean flying = t < 40;
               Vec3 at = origin.add(new Vec3(-150.0 + 150 * t * 0.05, 0.0, 20.0));
               VehicleAudioNetwork.emit(
                  world,
                  new VehicleAudioNetwork.Cue(
                     world.dimension().location(),
                     VehicleAcoustics.Kind.ROCKET_MOTOR,
                     at,
                     1.0F,
                     t,
                     ROCKET,
                     RocketAudio.pack(150.0, true),
                     flying,
                     null,
                     -1L,
                     flying ? new Vec3(150.0, 0.0, 0.0) : Vec3.ZERO
                  )
               );
            }
         } else if (stage >= 3 && stage <= 4 && world.getGameTime() % 5L == 0L) {
            Vec3 pos = origin.add(new Vec3(0.0, 0.0, 100.0));
            VehicleAudioNetwork.Cue cue = new VehicleAudioNetwork.Cue(
               world.dimension().location(), VehicleAcoustics.Kind.ENGINE, pos, 1.0F, world.getGameTime(), ENGINE, 1600.0F, stage == 3
            );
            VehicleAudioNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(pos.x(), pos.y(), pos.z(), 284.0, world.dimension())), cue);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!finished) {
         finished = true;

         try {
            Files.createDirectories(output());
            Files.writeString(output().resolve("result.txt"), result);
            Files.writeString(output().resolve("arrivals.txt"), VehicleAudioClient.arrivals().toString());
            synchronized (VOICES) {
               Files.writeString(output().resolve("native-voices.txt"), VOICES.toString());
            }
         } catch (IOException var5) {
            throw new UncheckedIOException(var5);
         }

         System.out.println("IVF AUDIO SMOKE " + result);
         mc.stop();
      }
   }

   private record ImpactVoice(String event, int channels, float gain, float pitch, double distance, int error) {
   }

   private record NativeVoice(
      VehicleAcoustics.Kind kind,
      String original,
      double distance,
      int channels,
      float gain,
      double expectedGain,
      float pitch,
      float high,
      int relative,
      int filter,
      double positionError,
      int error,
      double expectedHigh
   ) {
   }
}
