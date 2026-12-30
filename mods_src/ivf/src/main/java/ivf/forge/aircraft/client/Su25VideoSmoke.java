package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Points;
import ivf.aircraft.Su25Sight;
import ivf.aircraft.Su25SightPicture;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.client.CollimatorZoom;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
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
import net.minecraft.world.entity.EntityType;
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
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWScrollCallback;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25VideoSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25Video");
   private static final boolean DRY = Boolean.getBoolean("ivf.su25VideoDry");
   private static final double K = 4.0;
   private static final double HEIGHT = 130.0;
   private static final double DISTANCE = 560.0;
   private static final double SPEED = 150.0;
   private static final double PUSH_DEPRESSION = Math.toRadians(16.0);
   private static final double GAIN = 0.0022222222222222222;
   private static final String[] NAMES = new String[]{"s8", "gun"};
   private static int stage;
   private static int ticks;
   private static int since;
   private static int clip;
   private static int groundY;
   private static int frames;
   private static int fireTick = -1;
   private static int f5Tick = -1;
   private static int releaseTick = -1;
   private static boolean done;
   private static boolean recording;
   private static long start;
   private static UUID current;
   private static final List<UUID> targets = new ArrayList<>();
   private static Vec3 aimPoint;
   private static Su25VideoSmoke.Mode mode = Su25VideoSmoke.Mode.LEVEL;
   private static double pitchI;
   private static double lastTheta = Double.NaN;
   private static double lastPhi = Double.NaN;
   private static double wantPitch;
   private static double wantRoll;
   private static long lastFrame;
   private static CompletableFuture<?> action;
   private static Path root;
   private static final List<String> FRAMES = new ArrayList<>();
   private static final List<String> FLIGHT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(10, r -> {
      Thread t = new Thread(r, "ivf-su25-video-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(20);
   private static final List<Future<?>> WRITES = new ArrayList<>();
   private static double orbit;

   private static double smooth(double o) {
      return o * o * (3.0 - 2.0 * o);
   }

   private Su25VideoSmoke() {
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && current != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(current)) {
               return s;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF SU25 VIDEO " + line);
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static double seconds() {
      return (Util.getNanos() - start) / 1.0E9;
   }

   private static void load(ServerLevel level, double x0, double z0, double x1, double z1) {
      for (int cx = (int)Math.floor(x0) >> 4; cx <= (int)Math.floor(x1) >> 4; cx++) {
         for (int cz = (int)Math.floor(z0) >> 4; cz <= (int)Math.floor(z1) >> 4; cz++) {
            level.getChunk(cx, cz);
         }
      }
   }

   private static void key(int key, int action) {
      long w = Minecraft.getInstance().getWindow().getWindow();
      GLFWKeyCallback c = GLFW.glfwSetKeyCallback(w, null);
      GLFW.glfwSetKeyCallback(w, c);
      c.invoke(w, key, GLFW.glfwGetKeyScancode(key), action, 0);
   }

   private static void wheel(double delta) {
      long w = Minecraft.getInstance().getWindow().getWindow();
      GLFWScrollCallback c = GLFW.glfwSetScrollCallback(w, null);
      GLFW.glfwSetScrollCallback(w, c);
      c.invoke(w, 0.0, delta);
   }

   private static void farTracking() {
      try {
         Field field = EntityType.class.getDeclaredField("clientTrackingRange");
         field.setAccessible(true);
         field.setInt(VehicleRegistry.tracked(TrackedSpec.BMP2), 32);
      } catch (ReflectiveOperationException var1) {
         throw new IllegalStateException("tracking range", var1);
      }
   }

   private static void scene() {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      server(
         s -> {
            ServerLevel level = s.overworld();

            for (UUID id : targets) {
               Entity t = level.getEntity(id);
               if (t != null) {
                  t.discard();
               }
            }

            targets.clear();
            Entity old = current == null ? null : level.getEntity(current);
            ServerPlayer player = s.getPlayerList().getPlayer(uuid);
            if (old != null) {
               player.stopRiding();
               old.discard();
            }

            current = null;
            double x = clip * 400;
            load(level, x - 96.0, -656.0, x + 96.0, 160.0);
            aimPoint = new Vec3(x, groundY, 0.0);
            double[][] spots = clip == 0
               ? new double[][]{{0.0, 0.0, 0.0}, {-9.0, 6.0, 35.0}, {8.0, -7.0, -20.0}}
               : new double[][]{{0.0, 0.0, 0.0}, {6.0, -14.0, 15.0}};

            for (double[] p : spots) {
               Bmp2Entity b = Bmp2Entity.spawn(level, x + p[0], groundY, p[1], (float)p[2]);
               if (b == null) {
                  throw new IllegalStateException("BMP-2 spawn");
               }

               targets.add(b.getUUID());
            }

            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.connection.teleport(x, groundY + 130.0, -560.0, 0.0F, 10.0F);
         }
      );
   }

   private static void launch() {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      server(s -> {
         ServerLevel level = s.overworld();
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         double x = clip * 400;
         Su25Entity e = Su25Entity.spawn(level, x, groundY + 130.0, -560.0, 0.0F);
         if (e == null) {
            throw new IllegalStateException("Su-25 spawn");
         } else {
            current = e.getUUID();
            StoreType selected = null;
            if (clip == 0) {
               e.hang(1, Loadout.Slot.full(StoreCatalog.B_8M1));
               e.hang(8, Loadout.Slot.full(StoreCatalog.B_8M1));
               selected = StoreCatalog.B_8M1;
            }

            if (!e.mount(player)) {
               throw new IllegalStateException("mount");
            } else {
               e.assembly().launchLevel(new Vec3(0.0, 0.0, 37.5));
               if (selected != null) {
                  e.weapons().select(selected);
                  e.weapons().mode(ReleaseMode.SALVO);
               }
            }
         }
      });
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      CollimatorZoom.set(false);
   }

   private static void fly(Minecraft mc, Su25Entity e, double t) {
      BodyState body = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
      if (body != null) {
         Quat q = body.rotation();
         Vec3 fwd = q.rotate(Vec3.Z);
         Vec3 left = q.rotate(new Vec3(1.0, 0.0, 0.0));
         Vec3 v = body.linearVelocity();
         double theta = Math.asin(Math.max(-1.0, Math.min(1.0, fwd.y())));
         double phi = Math.asin(Math.max(-1.0, Math.min(1.0, left.y())));
         double gamma = Math.atan2(v.y(), Math.hypot(v.x(), v.z()));
         Vec3 w = body.angularVelocity();
         double dt = 0.05;
         double thetaDot = -w.dot(left);
         double phiDot = w.dot(fwd);
         lastTheta = theta;
         lastPhi = phi;
         Vec3 eye = body.worldPoint(Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0)));
         Vec3 at = aimPoint.add(new Vec3(0.0, 1.2, 0.0));
         double[] tgt = Su25Sight.angles(eye, q, at);
         Su25SightPicture sight = Su25Hud.last;
         double height = eye.y() - groundY;
         double range = at.subtract(eye).length();
         double depression = Math.atan2(eye.y() - at.y(), Math.hypot(at.x() - eye.x(), at.z() - eye.z()));
         double pa;
         double pe;
         boolean pipper;
         if (clip == 1 && sight != null && sight.hasGunPipper()) {
            pa = sight.gunAzimuth();
            pe = sight.gunElevation();
            pipper = true;
         } else if (clip == 0 && sight != null && sight.hasImpact()) {
            pa = sight.impactAzimuth();
            pe = sight.impactElevation();
            pipper = true;
         } else {
            double[] a = Su25Sight.angles(eye, q, eye.add(v));
            pa = a[0];
            pe = a[1];
            pipper = false;
         }

         double ea = (tgt[0] - pa) / 1000.0;
         double ee = (tgt[1] - pe) / 1000.0;
         if (mode == Su25VideoSmoke.Mode.LEVEL && depression > PUSH_DEPRESSION && t > 4.5) {
            mode = Su25VideoSmoke.Mode.AIM;
         }

         double qWant;
         double phiWant;
         switch (mode) {
            case LEVEL:
               double[] a = Su25Sight.angles(eye, q, eye.add(v));
               qWant = 0.8 * -gamma + 0.001 * (130.0 - height);
               phiWant = Math.max(-0.25, Math.min(0.25, 2.0 * (tgt[0] - a[0]) / 1000.0));
               break;
            case AIM:
               qWant = 2.0 * ee;
               phiWant = Math.max(-0.35, Math.min(0.35, 7.0 * ea));
               break;
            case PULL:
               qWant = 0.5;
               phiWant = 0.0;
               if (gamma > Math.toRadians(8.0)) {
                  mode = Su25VideoSmoke.Mode.CLIMB;
                  releaseTick = ticks;
               }
               break;
            default:
               qWant = 0.8 * (Math.toRadians(8.0) - gamma);
               phiWant = 0.0;
         }

         qWant = Math.max(-0.5, Math.min(0.7, qWant));
         double err = qWant - thetaDot;
         pitchI = Math.max(-0.8, Math.min(0.8, pitchI + 1.2 * err * dt));
         wantPitch = Math.max(-1.0, Math.min(1.0, pitchI + 0.8 * err));
         wantRoll = Math.max(-1.0, Math.min(1.0, 1.4 * (phiWant - phi) - 0.35 * phiDot));
         if (fireTick < 0 && mode == Su25VideoSmoke.Mode.AIM && pipper && Math.hypot(ea, ee) < 0.012 && range < (clip == 0 ? 200 : 170)
            || fireTick < 0 && mode == Su25VideoSmoke.Mode.AIM && height < 70.0) {
            fireTick = ticks;
            log(
               f(
                  "clip %d: fire at %.0f m range, %.0f m up, dive %.1f deg, pipper off by %.1f mrad (%s)",
                  clip,
                  range,
                  height,
                  -Math.toDegrees(gamma),
                  1000.0 * Math.hypot(ea, ee),
                  pipper ? "pipper" : "flight path"
               )
            );
            if (clip == 0) {
               Su25Client.RELEASE.setDown(true);
            } else {
               Su25Client.GUN.setDown(true);
            }
         }

         if (fireTick >= 0) {
            int since = ticks - fireTick;
            if (clip == 0 && since == 10) {
               Su25Client.RELEASE.setDown(false);
            }

            if (clip == 1 && since == 26) {
               Su25Client.GUN.setDown(false);
            }

            if (since == (clip == 0 ? 8 : 14)) {
               key(294, 1);
               f5Tick = ticks;
            }

            if (since == (clip == 0 ? 9 : 15)) {
               key(294, 0);
            }

            if (mode == Su25VideoSmoke.Mode.AIM && (since > (clip == 0 ? 20 : 28) || height < 46.0)) {
               mode = Su25VideoSmoke.Mode.PULL;
            }
         }

         if (recording) {
            FLIGHT.add(
               f(
                  "%.3f,%s,%.1f,%.2f,%.2f,%.2f,%.3f,%.3f,%.4f,%.4f,%.1f,%.1f,%s,%.3f",
                  t,
                  mode,
                  height,
                  Math.toDegrees(gamma),
                  Math.toDegrees(theta),
                  Math.toDegrees(phi),
                  wantPitch,
                  wantRoll,
                  ea,
                  ee,
                  range,
                  v.length() * 4.0,
                  pipper,
                  thetaDot
               )
            );
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (GameAudioCapture.failure() != null) {
               throw new IllegalStateException(GameAudioCapture.failure());
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 7200) {
               throw new IllegalStateException("Su-25 video timeout stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               root = Path.of(System.getProperty("ivf.su25VideoReport")).resolve("capture-" + System.currentTimeMillis());
               Files.createDirectories(root);
               mc.options.renderDistance().set(24);
               mc.options.simulationDistance().set(12);
               mc.options.entityDistanceScaling().set(2.0);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.fov().set(70);
               mc.options.bobView().set(false);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               IvfClientConfig.CHASE_DISTANCE.set(1.0);
               IvfClientConfig.CHASE_RECENTER.set(false);
               farTracking();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 video", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-video-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();
                  groundY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  level.setDayTime(6000L);
                  level.setWeatherParameters(12000, 0, false, false);
               });
               mc.options.hideGui = false;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 40) {
               scene();
               stage = 3;
               since = ticks;
            } else if (stage == 3 && action.isDone() && ticks - since > 240) {
               launch();
               stage = 4;
               since = ticks;
            } else if (stage == 4 && action.isDone() && live() != null && ticks - since > 12) {
               if (!DRY && (mc.getWindow().getWidth() != 1920 || mc.getWindow().getHeight() != 1080)) {
                  throw new IllegalStateException("the frame is " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
               }

               mc.setScreen(null);
               mode = Su25VideoSmoke.Mode.LEVEL;
               pitchI = 0.0;
               lastPhi = Double.NaN;
               lastTheta = Double.NaN;
               releaseTick = -1;
               f5Tick = -1;
               fireTick = -1;
               orbit = 0.0;
               wantRoll = 0.0;
               wantPitch = 0.0;
               Files.createDirectories(root.resolve("clip-" + clip));
               FRAMES.clear();
               FRAMES.add("frame,seconds");
               FLIGHT.clear();
               FLIGHT.add("seconds,mode,height,gamma,theta,phi,want_pitch,want_roll,err_az,err_el,range,airspeed,pipper,q");
               frames = 0;
               start = Util.getNanos();
               if (!DRY) {
                  GameAudioCapture.begin(root.resolve("clip-" + clip + "/audio.wav"));
               }

               recording = true;
               stage = 5;
               since = ticks;
            } else if (stage == 5) {
               Su25Entity e = live();
               double t = seconds();
               if (e == null) {
                  throw new IllegalStateException("the aircraft is gone");
               }

               Su25Client.THROTTLE_UP.setDown(t < 2.2);
               int at = ticks - since;
               if (at == 1 && !Su25Client.mouseStick) {
                  key(77, 1);
               }

               if (at == 3) {
                  key(77, 0);
               }

               if (at == 10) {
                  key(78, 1);
               }

               if (at == 12) {
                  key(78, 0);
               }

               for (double n : new double[]{1.4, 1.8, 2.2, 2.6}) {
                  if (t >= n && t < n + 0.05) {
                     wheel(1.0);
                  }
               }

               if (releaseTick >= 0 && ticks - releaseTick == 2) {
                  key(77, 1);
               }

               if (releaseTick >= 0 && ticks - releaseTick == 4) {
                  key(77, 0);
               }

               if (Su25Client.mouseStick) {
                  fly(mc, e, t);
               } else {
                  wantRoll = 0.0;
                  wantPitch = 0.0;
                  if (releaseTick >= 0) {
                     keys(e);
                  }
               }

               if (fireTick >= 0 && ticks - fireTick > 120 || t > 40.0) {
                  recording = false;
                  releaseKeys();
                  double audio = DRY ? 0.0 : GameAudioCapture.end();

                  for (Future<?> w : WRITES) {
                     w.get();
                  }

                  WRITES.clear();
                  Files.write(root.resolve("clip-" + clip + "/frames.csv"), FRAMES);
                  Files.write(root.resolve("clip-" + clip + "/flight.csv"), FLIGHT);
                  log(
                     f(
                        "clip %d (%s): %d frames, %.1f s of sound, fired %s, F5 at %s",
                        clip,
                        NAMES[clip],
                        frames,
                        audio,
                        fireTick < 0 ? "never" : f("%.2f s", (fireTick - since) / 20.0),
                        f5Tick < 0 ? "never" : f("%.2f s", (f5Tick - since) / 20.0)
                     )
                  );
                  if (fireTick < 0) {
                     throw new IllegalStateException("clip " + clip + " never fired");
                  }

                  if (++clip < NAMES.length) {
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     scene();
                     stage = 3;
                     since = ticks;
                  } else {
                     finish("PASS: " + NAMES.length + " clips", mc);
                  }
               }
            }
         } catch (Throwable var11) {
            var11.printStackTrace();
            finish("FAIL: " + var11 + " stage=" + stage + " clip=" + clip, mc);
         }
      }
   }

   private static void keys(Su25Entity e) {
      BodyState body = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
      if (body != null) {
         Quat q = body.rotation();
         Vec3 left = q.rotate(new Vec3(1.0, 0.0, 0.0));
         double rate = body.angularVelocity().dot(q.rotate(Vec3.Z));
         double phi = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, left.y()))));
         Su25Client.STICK_LEFT.setDown(phi > 5.0 && rate > -0.15 && ticks % 3 == 0);
         Su25Client.STICK_RIGHT.setDown(phi < -5.0 && rate < 0.15 && ticks % 3 == 0);
      }
   }

   private static void releaseKeys() {
      for (KeyMapping k : new KeyMapping[]{
         Su25Client.GUN,
         Su25Client.RELEASE,
         Su25Client.THROTTLE_UP,
         Su25Client.STICK_LEFT,
         Su25Client.STICK_RIGHT,
         Su25Client.STICK_BACK,
         Su25Client.STICK_FORWARD
      }) {
         k.setDown(false);
      }
   }

   @SubscribeEvent
   public static void mouse(RenderTickEvent event) {
      if (ENABLED && !done && stage == 5 && event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            long now = System.nanoTime();
            double dt = lastFrame == 0L ? 0.0 : Math.min(0.1, (now - lastFrame) / 1.0E9);
            lastFrame = now;
            double t = seconds();
            if (Su25Client.mouseStick) {
               double k = Math.min(1.0, dt / 0.06);
               double dr = (wantRoll - Su25Client.virtualRoll()) * k;
               double dp = (wantPitch - Su25Client.virtualPitch()) * k;
               if (Math.abs(dr) > 1.0E-5 || Math.abs(dp) > 1.0E-5) {
                  mc.player.turn(dr / 0.0022222222222222222, dp / 0.0022222222222222222);
               }
            } else if (releaseTick >= 0 && !mc.options.getCameraType().isFirstPerson()) {
               double before = orbit;
               orbit = Math.min(1.0, orbit + dt / 1.6);
               double step = smooth(orbit) - smooth(before);
               if (step > 0.0) {
                  mc.player.turn(165.0 * step / 0.15, 28.0 * step / 0.15);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && recording && !DRY && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (!SLOTS.tryAcquire()) {
               return;
            }

            NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path file = root.resolve(f("clip-%d/frame-%05d.png", clip, frames));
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
            FRAMES.add(f("%d,%.6f", frames++, seconds()));
         } catch (Throwable var4) {
            finish("FAIL: framebuffer " + var4, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!done) {
         done = true;
         recording = false;
         releaseKeys();

         try {
            if (root != null) {
               LOG.add(result);
               Files.write(root.resolve("result.txt"), LOG);
               Files.writeString(root.getParent().resolve("latest.txt"), root.toString());
            }
         } catch (IOException var3) {
            throw new UncheckedIOException(var3);
         }

         WRITER.shutdown();
         System.out.println("IVF SU25 VIDEO " + result);
         mc.stop();
      }
   }

   private static enum Mode {
      LEVEL,
      AIM,
      PULL,
      CLIMB;
   }
}
