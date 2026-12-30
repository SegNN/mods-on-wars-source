package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.WeaponFx;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.ProjectileClient;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25FlightEffectsLook {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25EffectsSmoke");
   private static final boolean VIDEO = Boolean.getBoolean("ivf.su25EffectsVideo");
   private static boolean recording;
   private static int videoFrames;
   private static long start;
   private static Path capturePath;
   private static final List<String> CSV = new ArrayList<>();
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(8, r -> {
      Thread t = new Thread(r, "ivf-su25-effects-video-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(16);
   private static final List<Future<?>> WRITES = new ArrayList<>();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static String scene;
   private static long lastFrame;
   private static final List<Double> FRAMES = new ArrayList<>();
   private static final List<Double> SERVER = new ArrayList<>();
   private static Vec3 home;

   private Su25FlightEffectsLook() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-effects");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static Su25Entity serverAircraft(MinecraftServer s) {
      return (Su25Entity)s.overworld().getEntity(aircraft);
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve("smoke-" + name + ".png"));
         } catch (Throwable var6) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (image != null) {
            image.close();
         }
      } catch (IOException var7) {
         throw new RuntimeException(var7);
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && event.phase == Phase.START && scene != null) {
         long now = System.nanoTime();
         if (lastFrame != 0L) {
            FRAMES.add((now - lastFrame) / 1000000.0);
         }

         lastFrame = now;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void video(RenderTickEvent event) {
      if (VIDEO && !done && recording && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (!SLOTS.tryAcquire()) {
               return;
            }

            NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path file = capturePath.resolve(String.format(Locale.ROOT, "frame-%05d.png", videoFrames));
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
            CSV.add(String.format(Locale.ROOT, "%d,%.6f", videoFrames++, (Util.getNanos() - start) / 1.0E9));
         } catch (Throwable var4) {
            finish("FAIL: framebuffer " + var4, mc);
         }
      }
   }

   private static void scene(String name) {
      endScene();
      scene = name;
      lastFrame = 0L;
      FRAMES.clear();
      SERVER.clear();
   }

   private static void endScene() {
      if (scene != null) {
         Minecraft mc = Minecraft.getInstance();
         ArrayList<Double> f = new ArrayList<>(FRAMES);
         Collections.sort(f);
         double mean = f.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
         double p95 = f.isEmpty() ? Double.NaN : f.get((int)Math.min((double)(f.size() - 1), Math.floor(f.size() * 0.95)));
         double worst = f.isEmpty() ? Double.NaN : f.get(f.size() - 1);
         double server = SERVER.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
         VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
         String line = String.format(
            Locale.ROOT,
            "%-26s frames %4d  frame ms mean %6.2f p95 %6.2f worst %6.2f  particles alive %5s (budget %5d)  server tick ms %5.2f",
            scene,
            f.size(),
            mean,
            p95,
            worst,
            mc.particleEngine.countParticles(),
            d.live(),
            server
         );
         LOG.add(line);
         System.out.println("IVF SU25 EFFECTS " + line);
         scene = null;
      }
   }

   private static void look(Vec3 eye, Vec3 at) {
      Su25Client.inspect = null;
      Su25EjectionClient.watch = null;
      UUID uuid = Minecraft.getInstance().player.getUUID();
      Vec3 p = home.add(eye);
      Vec3 d = home.add(at).subtract(p).normalized();
      server(s -> {
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         player.connection.teleport(p.x(), p.y() - player.getEyeHeight(), p.z(), yaw, pitch);
      });
      wait = ticks + 20;
   }

   private static void alongside(Vec3 from, Vec3 to) {
      Su25EjectionClient.watch = () -> {
         Su25Entity a = live();
         if (a == null) {
            return null;
         } else {
            BodyState root = a.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(a.assembly().fuselage().id());
            return root == null ? null : new Vec3[]{root.worldPoint(from), root.worldPoint(to)};
         }
      };
   }

   private static Vec3 farPoint(MinecraftServer s, double dx, double dz) {
      ServerLevel level = s.overworld();
      int x = (int)Math.floor(home.x() + dx);
      int z = (int)Math.floor(home.z() + dz);
      level.getChunk(x >> 4, z >> 4);
      return new Vec3(x + 0.5, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
   }

   private static void farBurst(MinecraftServer s, double dx, double dz) {
      Vec3 at = farPoint(s, dx, dz);
      AircraftWeaponNetwork.blast(s.overworld(), new AircraftWeaponNetwork.BlastFx(at, 1.0F, true, false, WeaponFx.Warhead.FAB500.ordinal(), null, -1L));
   }

   private static void farHit(MinecraftServer s, double dx, double dz) {
      Vec3 hit = farPoint(s, dx, dz);
      Vec3 direction = new Vec3(0.0, -0.04, -1.0).normalized();
      AircraftWeaponNetwork.effect(
         serverAircraft(s),
         new MountedWeapons.Effect(
            aircraft,
            HumveeWeaponSystem.Weapon.M2.ordinal(),
            hit.add(new Vec3(0.0, 40.0, 900.0)),
            direction,
            Vec3.ZERO,
            hit,
            true,
            true,
            424242L,
            0,
            Vec3.Y,
            Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()),
            0,
            false
         )
      );
   }

   private static void farDiagnostics(String when) {
      VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
      String line = "far diagnostics "
         + when
         + ": emitted "
         + new TreeMap<String, Long>(d.emitted())
         + " impacts "
         + d.impacts()
         + " live "
         + d.live()
         + " projectile "
         + ProjectileClient.diagnostics();
      LOG.add(line);
      System.out.println("IVF SU25 EFFECTS " + line);
   }

   private static void waitTicks(int n) {
      SCRIPT.add(mc -> wait = ticks + n);
   }

   private static void spawn(Vec3 at, double height) {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
      server(s -> {
         Su25Entity old = serverAircraft(s);
         if (old != null) {
            old.discard();
         }

         ServerLevel level = s.overworld();
         ServerPlayer p = s.getPlayerList().getPlayer(uuid);
         if (p.getVehicle() != null) {
            p.stopRiding();
         }

         p.getAbilities().flying = false;
         p.onUpdateAbilities();

         for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
               level.getChunk(((int)at.x() >> 4) + cx, ((int)at.z() >> 4) + cz);
            }
         }

         int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)at.x(), (int)at.z());
         Su25Entity e = Su25Entity.spawn(level, at.x(), y + height, at.z(), 0.0F);
         if (e == null) {
            throw new IllegalStateException("Su-25 spawn failed");
         } else {
            aircraft = e.getUUID();
            p.teleportTo(e.getX(), e.getY() + 3.0, e.getZ());
         }
      });
   }

   private static void board(Minecraft mc, double speed) {
      UUID uuid = mc.player.getUUID();
      server(s -> {
         Su25Entity e = serverAircraft(s);
         if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
            throw new IllegalStateException("mount");
         } else {
            e.assembly().launchLevel(new Vec3(0.0, 0.0, speed));
         }
      });
      mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
   }

   private static void buildVideo() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Entity a = live();
         BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
         home = root.position();
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         scene("flight, vapour");
         Su25EjectionClient.watch = null;
         spawn(home.add(new Vec3(0.0, 0.0, -300.0)), 900.0);
         wait = ticks + 25;
      });
      SCRIPT.add(mc -> {
         Su25FlightEffects.force(5.5);
         alongside(new Vec3(0.0, 6.0, -60.0), new Vec3(0.0, 0.0, 0.0));
         board(mc, 75.0);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         alongside(new Vec3(45.0, 10.0, -35.0), new Vec3(0.0, 0.0, -25.0));
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> {
         Su25FlightEffects.force(Double.NaN);
         scene("touchdown");
         Su25EjectionClient.watch = null;
         spawn(home.add(new Vec3(0.0, 0.0, -260.0)), 1.6);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         alongside(new Vec3(8.0, 1.2, -10.0), new Vec3(1.8, -0.4, -3.0));
         board(mc, 52.0);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         alongside(new Vec3(-26.0, 3.0, -26.0), new Vec3(0.0, 0.0, -8.0));
         wait = ticks + 90;
      });

      for (double kmh : new double[]{50.0, 100.0}) {
         SCRIPT.add(mc -> {
            scene("roll " + (int)kmh + " km/h");
            Su25EjectionClient.watch = null;
            spawn(home.add(new Vec3(0.0, 0.0, -260.0)), 1.2);
            wait = ticks + 40;
         });
         SCRIPT.add(mc -> {
            alongside(new Vec3(7.0, 2.2, -24.0), new Vec3(0.0, 0.8, -4.0));
            board(mc, kmh / 3.6);
            wait = ticks + 60;
         });
         SCRIPT.add(mc -> {
            alongside(new Vec3(-16.0, 2.6, -8.0), new Vec3(0.0, 0.8, -6.0));
            wait = ticks + 50;
         });
      }

      SCRIPT.add(mc -> {
         scene("explosion");
         Su25EjectionClient.watch = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         spawn(home.add(new Vec3(0.0, 0.0, 400.0)), 0.0);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> look(new Vec3(-28.0, 6.0, 370.0), new Vec3(0.0, 3.0, 400.0)));
      SCRIPT.add(mc -> wait = ticks + 50);
      SCRIPT.add(mc -> {
         server(s -> serverAircraft(s).wreck().destroy("effects video", true));
         wait = ticks + 300;
      });
      SCRIPT.add(mc -> {
         endScene();
         finish("PASS: wing vapour, touchdown dust and the explosion, recorded", mc);
      });
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Entity a = live();
         BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
         home = root.position();
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         scene("flight, vapour");
         spawn(home.add(new Vec3(0.0, 0.0, -300.0)), 600.0);
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> {
         Su25FlightEffects.force(5.5);
         alongside(new Vec3(0.0, 6.0, -60.0), new Vec3(0.0, 0.0, 0.0));
         board(mc, 75.0);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("1-vapour-behind", mc));
      SCRIPT.add(mc -> {
         alongside(new Vec3(45.0, 10.0, -35.0), new Vec3(0.0, 0.0, -25.0));
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> capture("2-vapour-side", mc));
      SCRIPT.add(mc -> {
         Su25FlightEffects.force(Double.NaN);
         scene("touchdown");
         spawn(home.add(new Vec3(0.0, 0.0, -260.0)), 1.6);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         alongside(new Vec3(8.0, 1.2, -10.0), new Vec3(1.8, -0.4, -3.0));
         board(mc, 52.0);
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> capture("3-touchdown", mc));
      SCRIPT.add(mc -> wait = ticks + 14);
      SCRIPT.add(mc -> capture("4-roll-dust", mc));
      SCRIPT.add(mc -> {
         alongside(new Vec3(-26.0, 3.0, -26.0), new Vec3(0.0, 0.0, -8.0));
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> capture("5-roll-behind", mc));

      for (double kmh : new double[]{50.0, 100.0}) {
         SCRIPT.add(mc -> {
            scene("roll " + (int)kmh + " km/h");
            Su25EjectionClient.watch = null;
            spawn(home.add(new Vec3(0.0, 0.0, -260.0)), 1.2);
            wait = ticks + 60;
         });
         SCRIPT.add(mc -> {
            alongside(new Vec3(7.0, 2.2, -24.0), new Vec3(0.0, 0.8, -4.0));
            board(mc, kmh / 3.6);
            wait = ticks + 14;
         });
         SCRIPT.add(mc -> capture("roll-" + (int)kmh + "-behind", mc));
         SCRIPT.add(mc -> {
            alongside(new Vec3(-16.0, 2.6, -8.0), new Vec3(0.0, 0.8, -6.0));
            wait = ticks + 6;
         });
         SCRIPT.add(mc -> capture("roll-" + (int)kmh + "-side", mc));
      }

      SCRIPT.add(mc -> {
         scene("far");
         mc.options.renderDistance().set(10);
         Su25EjectionClient.watch = null;
         spawn(home.add(new Vec3(-150.0, 0.0, 200.0)), 0.0);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> look(new Vec3(0.0, 20.0, 0.0), new Vec3(40.0, 4.0, -1500.0)));
      SCRIPT.add(mc -> {
         server(s -> farBurst(s, -80.0, -1200.0));
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> {
         farDiagnostics("after the burst");
         server(s -> farHit(s, 120.0, -1800.0));
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> capture("far-1-4t", mc));
      SCRIPT.add(mc -> farDiagnostics("after the hit"));
      SCRIPT.add(mc -> wait = ticks + 30);
      SCRIPT.add(mc -> capture("far-2-34t", mc));
      SCRIPT.add(mc -> wait = ticks + 90);
      SCRIPT.add(mc -> capture("far-3-124t", mc));
      SCRIPT.add(mc -> mc.options.renderDistance().set(32));
      SCRIPT.add(mc -> {
         scene("explosion");
         Su25EjectionClient.watch = null;
         spawn(home.add(new Vec3(0.0, 0.0, 400.0)), 0.0);
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> look(new Vec3(-28.0, 6.0, 370.0), new Vec3(0.0, 3.0, 400.0)));
      SCRIPT.add(mc -> {
         server(s -> serverAircraft(s).wreck().destroy("effects test", true));
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture("explosion-3t", mc));
      SCRIPT.add(mc -> wait = ticks + 4);
      SCRIPT.add(mc -> capture("explosion-7t", mc));
      SCRIPT.add(mc -> wait = ticks + 8);
      SCRIPT.add(mc -> capture("explosion-15t", mc));
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> capture("explosion-35t", mc));
      SCRIPT.add(mc -> {
         endScene();
         Su25EjectionClient.watch = null;
         finish("PASS: wing vapour, touchdown dust and the explosion", mc);
      });
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (VIDEO && GameAudioCapture.failure() != null) {
               throw new IllegalStateException(GameAudioCapture.failure());
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 20000) {
               throw new IllegalStateException("Su-25 wreck smoke timeout stage " + stage + " step " + index);
            }

            if (scene != null && mc.getSingleplayerServer() != null) {
               IntegratedServer s = mc.getSingleplayerServer();
               SERVER.add(s.tickTimes[Math.floorMod(s.getTickCount() - 1, 100)] / 1000000.0);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(VIDEO ? 20 : 32);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(VIDEO ? 30 : 260);
               mc.options.enableVsync().set(false);
               if (VIDEO) {
                  mc.options.fov().set(75);
                  mc.options.bobView().set(false);
                  mc.getToasts().clear();
                  mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
               }

               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 effects", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-effects-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               if (VIDEO) {
                  buildVideo();
               } else {
                  build();
               }
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 200 && live() != null) {
               if (VIDEO) {
                  capturePath = Path.of(System.getProperty("ivf.su25EffectsVideoReport")).resolve("capture-" + System.currentTimeMillis());
                  Files.createDirectories(capturePath);
                  CSV.add("frame,seconds");
                  videoFrames = 0;
                  start = Util.getNanos();
                  GameAudioCapture.begin(capturePath.resolve("audio.wav"));
                  recording = true;
               }

               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!done) {
         done = true;
         Su25Client.inspect = null;
         Su25EjectionClient.watch = null;

         try {
            Files.createDirectories(output());
            if (result.startsWith("FAIL") && !VIDEO) {
               capture("failure", mc);
            }

            LOG.add(result);
            Files.writeString(output().resolve("smoke-log.txt"), String.join("\n", LOG) + "\n");
            if (VIDEO && capturePath != null) {
               recording = false;
               double audio = GameAudioCapture.end();

               for (Future<?> w : WRITES) {
                  w.get();
               }

               WRITES.clear();
               Files.write(capturePath.resolve("frames.csv"), CSV);
               LOG.add(String.format(Locale.ROOT, "%d frames, %.1f s of sound", videoFrames, audio));
               Files.write(capturePath.resolve("result.txt"), LOG);
               Files.writeString(capturePath.getParent().resolve("latest.txt"), capturePath.toString());
            }
         } catch (Exception var6) {
            throw new RuntimeException(var6);
         }

         WRITER.shutdown();
         System.out.println("IVF SU25 EFFECTS " + result);
         mc.stop();
      }
   }
}
