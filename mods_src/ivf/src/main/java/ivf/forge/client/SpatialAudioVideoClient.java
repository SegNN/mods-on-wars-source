package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class SpatialAudioVideoClient {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.audioVideo");
   private static final double[] DISTANCES = new double[]{20.0, 80.0, 160.0};
   private static volatile int stage;
   private static volatile int clip;
   private static int ticks;
   private static int stageTick;
   private static int ground;
   private static int frames;
   private static volatile boolean finished;
   private static volatile long start;
   private static UUID vehicleId;
   private static FakePlayer gunner;
   private static CompletableFuture<Void> action;
   private static float facing;
   private static Path root;
   private static volatile int shots;
   private static BiConsumer<HumveeEntity, MountedWeapons.Effect> originalEffects;
   private static final List<String> SHOTS = Collections.synchronizedList(new ArrayList<>(List.of("clip,seconds,projectile,x,y,z")));
   private static final List<String> FRAMES = new ArrayList<>(List.of("frame,seconds,distance,turn,x,y,z,vehicle_visible"));
   private static final List<String> CLIPS = new ArrayList<>(List.of("clip,distance,frames,audio_seconds,shots"));
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "ivf-audio-video-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(8);
   private static final List<Future<?>> WRITES = new ArrayList<>();
   private static Vec3 fixedHull;
   private static double hullDrift;
   private static int initialShots;

   private SpatialAudioVideoClient() {
   }

   private static HumveeEntity vehicle() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HumveeEntity h && h.getUUID().equals(vehicleId)) {
               return h;
            }
         }

         return null;
      }
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   private static double elapsed() {
      return (Util.getNanos() - start) / 1.0E9;
   }

   private static int turn(double time) {
      if (time < 5.0) {
         return 0;
      } else if (time < 8.5) {
         return 90;
      } else if (time < 12.0) {
         return -90;
      } else {
         return time < 15.5 ? 180 : 0;
      }
   }

   private static boolean firing(double time) {
      return time >= 1.0 && time < 2.75 || time >= 5.5 && time < 7.0 || time >= 9.0 && time < 10.5 || time >= 12.5 && time < 13.75;
   }

   private static void look() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         double time = stage == 4 ? elapsed() : 0.0;
         float yaw = facing + turn(time);
         float pitch = (float)Math.toDegrees(Math.atan2(-0.8, DISTANCES[clip]));
         mc.player.setYRot(yaw);
         mc.player.yRotO = yaw;
         mc.player.setYHeadRot(yaw);
         mc.player.yHeadRotO = yaw;
         mc.player.setXRot(pitch);
         mc.player.xRotO = pitch;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (GameAudioCapture.failure() != null) {
               throw new IllegalStateException(GameAudioCapture.failure());
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               root = Path.of(System.getProperty("ivf.audioVideoReport")).resolve("capture-" + System.currentTimeMillis());
               Files.createDirectories(root);
               mc.options.renderDistance().set(14);
               mc.options.simulationDistance().set(14);
               mc.options.entityDistanceScaling().set(2.0);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(30);
               mc.options.fov().set(50);
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.gameRenderer.setRenderHand(false);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.bobView().set(false);

               for (SoundSource category : SoundSource.values()) {
                  mc.options.getSoundSourceOptionInstance(category).set(0.0);
               }

               mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.85);
               mc.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(1.0);
               mc.options.getSoundSourceOptionInstance(SoundSource.NEUTRAL).set(1.0);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF distance and direction recording", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-audio-video-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(343L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel world = server.overworld();
                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 100);
                  world.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(world, 0.0, ground + 0.35, 100.0, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.SAND);
                  if (h == null) {
                     throw new IllegalStateException("Recording Humvee missing");
                  } else {
                     vehicleId = h.getUUID();
                     gunner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "IVF Gunner"));
                     if (!h.mount(gunner, h.variant().gunnerSeat())) {
                        throw new IllegalStateException("Server gunner mount failed");
                     } else {
                        originalEffects = MountedWeapons.effects;
                        MountedWeapons.effects = (v, effect) -> {
                           originalEffects.accept(v, effect);
                           if (v.getUUID().equals(vehicleId) && !effect.impact() && !effect.flight() && stage == 4) {
                              shots++;
                              Vec3 p = effect.muzzle();
                              SHOTS.add(String.format(Locale.ROOT, "%d,%.9f,%d,%.9f,%.9f,%.9f", clip, elapsed(), effect.projectile(), p.x(), p.y(), p.z()));
                           }
                        };
                     }
                  }
               }, server);
               next(2);
            } else if (stage == 2 && action.isDone() && vehicle() != null && ticks - stageTick > 180) {
               fixedHull = VehicleWorld.get(mc.level).root(vehicle()).position();
               next(3);
               position();
            } else if (stage == 3 && action.isDone() && ticks - stageTick > 65 && vehicle() != null && vehicle().poseBuffer.ready()) {
               mc.setScreen(null);
               mc.mouseHandler.releaseMouse();
               look();
               Files.createDirectories(root.resolve("clip-" + clip));
               FRAMES.clear();
               FRAMES.add("frame,seconds,distance,turn,x,y,z,vehicle_visible");
               frames = 0;
               initialShots = shots;
               start = Util.getNanos();
               GameAudioCapture.begin(root.resolve("clip-" + clip + "/audio.wav"));
               next(4);
            } else if (stage == 4 && elapsed() >= 18.0) {
               double audio = GameAudioCapture.end();

               for (Future<?> write : WRITES) {
                  write.get();
               }

               WRITES.clear();
               if (frames < 300 || audio < 17.0 || shots - initialShots < 30) {
                  throw new IllegalStateException("Incomplete clip: " + frames + " / " + audio + " / " + (shots - initialShots));
               }

               Files.write(root.resolve("clip-" + clip + "/frames.csv"), FRAMES);
               CLIPS.add(String.format(Locale.ROOT, "%d,%.0f,%d,%.9f,%d", clip, DISTANCES[clip], frames, audio, shots - initialShots));
               if (hullDrift > 0.005) {
                  throw new IllegalStateException("Parked recording hull moved: " + hullDrift + " m");
               }

               if (++clip < DISTANCES.length) {
                  next(3);
                  position();
               } else {
                  finish(
                     "PASS: real player at 20/80/160 m, actual Humvee entity and authoritative mounted M2 shots, four listener directions, native Minecraft stereo PCM. Hull drift="
                        + hullDrift
                        + " m",
                     mc
                  );
               }
            }

            if (!finished && (stage == 3 || stage == 4)) {
               look();
            }

            if (ticks > 2000) {
               throw new IllegalStateException("Video timeout stage=" + stage);
            }
         } catch (Throwable var6) {
            finish("FAIL: " + var6, mc);
         }
      }
   }

   private static void position() {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      UUID id = mc.player.getUUID();
      double distance = DISTANCES[clip];
      double x = -Math.sqrt(0.75) * distance;
      double z = 100.0 + distance * 0.5;
      facing = -120.0F;
      action = CompletableFuture.runAsync(() -> server.getPlayerList().getPlayer(id).teleportTo(server.overworld(), x, ground, z, facing, 0.0F), server);
   }

   @SubscribeEvent
   public static void server(LevelTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.START && event.level instanceof ServerLevel world && vehicleId != null) {
         if (world.getEntity(vehicleId) instanceof HumveeEntity h && gunner != null) {
            h.weaponControl(
               gunner,
               new WeaponNetwork.Controls(h.getId(), world.getGameTime(), HumveeWeaponSystem.Weapon.M2, 0.0, 8.0F, stage == 4 && firing(elapsed()), false)
            );
            if (stage == 4 && fixedHull != null) {
               hullDrift = Math.max(hullDrift, VehicleWorld.get(world).root(h).position().subtract(fixedHull).length());
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void render(RenderTickEvent event) {
      if (ENABLED && !finished && stage == 4 && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (!SLOTS.tryAcquire()) {
               return;
            }

            NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path file = root.resolve(String.format(Locale.ROOT, "clip-%d/frame-%05d.png", clip, frames));
            WRITES.add(WRITER.submit(() -> {
               try {
                  NativeImage ex = picture;

                  try {
                     picture.writeToFile(file);
                  } catch (Throwable var11) {
                     if (picture != null) {
                        try {
                           ex.close();
                        } catch (Throwable var10) {
                           var11.addSuppressed(var10);
                        }
                     }

                     throw var11;
                  }

                  if (picture != null) {
                     picture.close();
                  }
               } catch (IOException var12) {
                  throw new UncheckedIOException(var12);
               } finally {
                  SLOTS.release();
               }
            }));
            net.minecraft.world.phys.Vec3 p = mc.gameRenderer.getMainCamera().getPosition();
            FRAMES.add(
               String.format(
                  Locale.ROOT,
                  "%d,%.9f,%.0f,%d,%.9f,%.9f,%.9f,%s",
                  frames++,
                  elapsed(),
                  DISTANCES[clip],
                  turn(elapsed()),
                  p.x,
                  p.y,
                  p.z,
                  vehicle() != null
               )
            );
         } catch (Throwable var5) {
            finish("FAIL: framebuffer " + var5, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!finished) {
         finished = true;

         try {
            if (root != null) {
               Files.writeString(root.resolve("result.txt"), result + "\n");
               Files.write(root.resolve("clips.csv"), CLIPS);
               synchronized (SHOTS) {
                  Files.write(root.resolve("server-shots.csv"), SHOTS);
               }

               Files.writeString(root.getParent().resolve("latest.txt"), root.toString());
            }

            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null && originalEffects != null) {
               server.execute(() -> MountedWeapons.effects = originalEffects);
            }

            WRITER.shutdown();
         } catch (IOException var5) {
            throw new UncheckedIOException(var5);
         }

         System.out.println("IVF AUDIO VIDEO " + result);
         mc.stop();
      }
   }
}
