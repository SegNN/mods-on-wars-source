package ivf.forge.aircraft.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Points;
import ivf.aircraft.frame.Collimator;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.frame.client.AircraftWarningClient;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.frame.client.CollimatorZoom;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25EscortFilm {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.escortFilm");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int frames;
   private static long start;
   private static long lastFrame;
   private static volatile boolean done;
   private static volatile boolean recording;
   private static Path output;
   private static CompletableFuture<?> action;
   private static FilmFrames video;
   private static boolean voxyReady;
   private static long benchmarkStart;
   private static int benchmarkFrames;
   private static boolean sightView;
   private static boolean exterior;
   private static final List<String> CAMERA = new ArrayList<>();
   private static int scoutIndex;
   private static final String[] PACKS = new String[]{"photon_v1.3b (1).zip", "miniature-shader-2.19 (1).zip", "Anti Aliasing (TAA, FXAA) - v1.0.9 (1).zip"};
   private static final double[][] LOCATIONS = new double[][]{
      {0.0, -110.0, 150.0, 0.0, 52.0}, {0.0, 0.0, 200.0, 0.0, 90.0}, {1000.0, 1500.0, 55.0, 150.0, 18.0}, {800.0, -650.0, 65.0, -25.0, 18.0}
   };
   private static volatile Su25EscortFilm.Pilot cameraPilot;
   private static volatile Su25EscortFilm.Pilot wingPilot;
   private static volatile Entity drone;
   private static volatile int flightTicks;
   private static volatile int recordTick;
   private static volatile boolean flying;
   private static final List<Long> SHOTS = new ArrayList<>();
   private static final List<String> RELEASES = new ArrayList<>(List.of("source_seconds,pilot,flight_tick,launch_id"));
   private static final Properties SETTINGS = new Properties();
   private static final List<String> TIMES = new ArrayList<>();
   private static final List<String> FLIGHT = new ArrayList<>();
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(8, r -> {
      Thread t = new Thread(r, "escort-film-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(16);
   private static final List<Future<?>> WRITES = new ArrayList<>();

   private Su25EscortFilm() {
   }

   private static double setting(String key, double fallback) {
      return Double.parseDouble(SETTINGS.getProperty(key, fallback + ""));
   }

   private static boolean cinematic() {
      return Boolean.parseBoolean(SETTINGS.getProperty("cinematic", "false"));
   }

   private static int salvoTicks() {
      return (int)setting("salvoTicks", 14.0);
   }

   private static double clamp(double x, double lo, double hi) {
      return Math.max(lo, Math.min(hi, x));
   }

   private static BodyState state(Su25Entity e) {
      return VehicleWorld.get(e.level()).physics().state(e.assembly().fuselage());
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED && !done && flying && event.phase == Phase.START && cameraPilot != null && wingPilot != null) {
         flightTicks++;
         double t = (flightTicks - recordTick) / 20.0;
         Su25EscortFilm.Pilot c = cameraPilot;
         Su25EscortFilm.Pilot w = wingPilot;
         BodyState cs = state(c.plane);
         BodyState ws = state(w.plane);
         c.attack(false);
         w.attack(true);
         Vec3 offset = cs.rotation().conjugate().rotate(ws.position().subtract(cs.position()));
         if (recording) {
            FLIGHT.add(
               String.format(
                  Locale.ROOT,
                  "%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.2f,%.2f,%s",
                  t,
                  cs.position().x(),
                  cs.position().y(),
                  cs.position().z(),
                  ws.position().x(),
                  ws.position().y(),
                  ws.position().z(),
                  offset.x(),
                  offset.z(),
                  drone == null ? "missing" : drone.isAlive()
               )
            );
         }
      }
   }

   private static void server(Consumer<MinecraftServer> f) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> f.accept(s), s);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 9600) {
               throw new IllegalStateException("timeout stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
               Path settings = mc.gameDirectory.toPath().resolve("film.properties");
               if (Files.exists(settings)) {
                  try (InputStream in = Files.newInputStream(settings)) {
                     SETTINGS.load(in);
                  }
               }

               output = Path.of(System.getProperty("ivf.escortOutput", "D:/Projects/IVF/videos/escort-2026-10-30"))
                  .resolve("take-" + System.currentTimeMillis());
               Files.createDirectories(output);
               mc.options.renderDistance().set((int)setting("distance", 20.0));
               mc.options.simulationDistance().set(8);
               mc.options.entityDistanceScaling().set(5.0);
               mc.options.framerateLimit().set((int)setting("fps", 120.0));
               mc.options.enableVsync().set(false);
               mc.options.pauseOnLostFocus = false;
               mc.options.bobView().set(false);
               mc.options.fov().set((int)setting("fov", 78.0));
               mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
               mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.8);
               if (!mc.getWindow().isFullscreen()) {
                  mc.getWindow().toggleFullScreen();
               }

               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               IvfClientConfig.BOARDING_HELP.set(false);
               IvfClientConfig.PILOT_CAMERA_MOTION.set(0.12);
               IvfClientConfig.WEAPON_SHAKE.set(0.15);
               mc.createWorldOpenFlows().loadLevel(new TitleScreen(), SETTINGS.getProperty("world", "escort-film"));
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  ServerLevel l = s.overworld();
                  ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                  p.setGameMode(GameType.CREATIVE);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  ((BooleanValue)l.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, s);
                  ((BooleanValue)l.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, s);
                  ((BooleanValue)l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, s);
                  l.setDayTime((long)setting("day", 9500.0));
                  l.setWeatherParameters(120000, 0, false, false);
                  double x = setting("x", 350.0);
                  double z = setting("z", 350.0);
                  double y = setting("y", 5.0);
                  p.stopRiding();
                  p.connection.teleport(x, y, z, 0.0F, 0.0F);

                  for (Entity ex : l.getAllEntities()) {
                     if (ex instanceof Su25Entity || ex.getType().toString().contains("shahed")) {
                        ex.discard();
                     }
                  }

                  for (long key : l.getForcedChunks().toLongArray()) {
                     ChunkPos chunk = new ChunkPos(key);
                     l.setChunkForced(chunk.x, chunk.z, false);
                  }

                  for (int cx = 1; cx <= 14; cx++) {
                     for (int cz = (int)z - 100 >> 4; cz <= 24; cz++) {
                        l.setChunkForced(cx, cz, true);
                     }
                  }

                  for (int cx = -8; cx <= 18; cx++) {
                     for (int cz = -8; cz <= 20; cz++) {
                        l.getChunk(cx, cz);
                     }
                  }
               });
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 300) {
               if (Boolean.parseBoolean(SETTINGS.getProperty("voxyPreload", "false")) && !voxyReady) {
                  FilmVoxyPreload.begin(output, SETTINGS.getProperty("world", "escort-film"));
                  next(10);
                  return;
               }

               if (Boolean.parseBoolean(SETTINGS.getProperty("scout", "false"))) {
                  scout(mc);
                  next(20);
                  return;
               }

               UUID uuid = mc.player.getUUID();
               server(
                  s -> {
                     ServerLevel l = s.overworld();
                     ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                     double x = setting("x", 350.0);
                     double z = setting("z", 350.0);
                     double y = setting("y", 5.0);
                     double speed = setting("speed", 180.0) / 4.0;
                     Su25Entity a = Su25Entity.spawn(l, x, y, z, 0.0F);
                     Su25Entity b = Su25Entity.spawn(l, x + setting("aside", 30.0), y + setting("above", 2.0), z + setting("ahead", 32.0), 0.0F);
                     if (a != null && b != null && a.mount(p)) {
                        FakePlayer fake = FakePlayerFactory.get(
                           l, new GameProfile(UUID.nameUUIDFromBytes("escort-film-wingman".getBytes(StandardCharsets.UTF_8)), "Wingman")
                        );
                        fake.setPos(b.getX(), b.getY(), b.getZ());
                        b.mount(fake);
                        a.assembly().launchLevel(new Vec3(0.0, 0.0, speed));
                        b.assembly().launchLevel(new Vec3(0.0, 0.0, speed));
                        Loadout.Slot pod = Loadout.Slot.full(StoreCatalog.B_8M1);

                        for (Su25Entity plane : new Su25Entity[]{a, b}) {
                           for (int station : salvoTicks() > 20 ? new int[]{1, 2, 7, 8} : new int[]{1, 8}) {
                              plane.hang(station, pod);
                           }

                           plane.weapons().select(StoreCatalog.B_8M1);
                           plane.weapons().mode(salvoTicks() > 20 ? ReleaseMode.PAIR : ReleaseMode.SALVO);
                        }

                        cameraPilot = new Su25EscortFilm.Pilot(a, p);
                        wingPilot = new Su25EscortFilm.Pilot(b, fake);
                        flightTicks = 0;
                        flying = true;
                     } else {
                        throw new IllegalStateException("aircraft mount");
                     }
                  }
               );
               next(3);
            } else if (stage == 10) {
               mc.player.turn(10.0, 0.0);
               if (FilmVoxyPreload.ready()) {
                  voxyReady = true;
                  next(11);
               }
            } else if (stage == 11) {
               mc.player.turn(10.0, 0.0);
               if (ticks - since > 240) {
                  NativeImage pic = Screenshot.takeScreenshot(mc.getMainRenderTarget());

                  try {
                     pic.writeToFile(output.resolve("voxy-warmed.png"));
                  } catch (Throwable var14) {
                     if (pic != null) {
                        try {
                           pic.close();
                        } catch (Throwable var11) {
                           var14.addSuppressed(var11);
                        }
                     }

                     throw var14;
                  }

                  if (pic != null) {
                     pic.close();
                  }

                  next(2);
                  since = ticks - 301;
               }
            } else if (stage == 3
               && action.isDone()
               && mc.player.getVehicle() instanceof Su25Entity seated
               && flightTicks >= 120
               && seated.shown() != null
               && seated.shown().gearPhase() == 2
               && wingPilot.plane.assembly().aircraft().gear().phase() == LandingGear.Phase.UP) {
               if (benchmarkStart == 0L) {
                  benchmarkStart = System.nanoTime();
                  benchmarkFrames = 0;
                  mc.options.hideGui = false;
                  mc.options.framerateLimit().set(260);
                  return;
               }

               if (System.nanoTime() - benchmarkStart < 2000000000L) {
                  return;
               }

               Files.writeString(
                  output.resolve("render-without-capture.txt"),
                  String.format(
                     Locale.ROOT,
                     "%.2f fps without framebuffer readback, in the same mounted view\n",
                     benchmarkFrames / ((System.nanoTime() - benchmarkStart) * 1.0E-9)
                  )
               );
               mc.options.framerateLimit().set((int)setting("fps", 120.0));
               if (mc.getWindow().getWidth() != 1920 || mc.getWindow().getHeight() != 1080) {
                  throw new IllegalStateException("wrong capture dimensions " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
               }

               mc.setScreen(null);
               mc.mouseHandler.grabMouse();
               mc.options.hideGui = false;
               TIMES.add("frame,seconds");
               FLIGHT.add("seconds,camera_x,camera_y,camera_z,wing_x,wing_y,wing_z,relative_x,relative_z,drone_alive");
               CAMERA.add("seconds,yaw,pitch,zoom,sight_view,collimator_drawn,scheduled_fire_tick,fire_tick,flight_tick,view,live_flares,rwr_tone");
               video = new FilmFrames(output);
               GameAudioCapture.begin(output.resolve("audio.wav"));
               start = System.nanoTime();
               recordTick = flightTicks;
               recording = true;
               next(4);
            } else if (stage == 20 && action.isDone() && ticks - since > 180) {
               NativeImage pic = Screenshot.takeScreenshot(mc.getMainRenderTarget());

               try {
                  pic.writeToFile(output.resolve("scout-" + scoutIndex + ".png"));
               } catch (Throwable var13) {
                  if (pic != null) {
                     try {
                        pic.close();
                     } catch (Throwable var10) {
                        var13.addSuppressed(var10);
                     }
                  }

                  throw var13;
               }

               if (pic != null) {
                  pic.close();
               }

               Files.writeString(
                  output.resolve("scout-" + scoutIndex + ".txt"),
                  PACKS[scoutIndex % PACKS.length] + " location " + Arrays.toString(LOCATIONS[scoutIndex / PACKS.length])
               );
               System.out.println("IVF ESCORT SCOUT " + scoutIndex + " " + PACKS[scoutIndex % PACKS.length]);
               if (++scoutIndex < (int)setting("scoutCount", LOCATIONS.length * PACKS.length)) {
                  scout(mc);
                  next(20);
               } else {
                  Files.writeString(output.resolve("result.txt"), "PASS: " + scoutIndex + " actual map views");
                  finish(mc, null);
               }
            } else if (stage == 4 && (System.nanoTime() - start) * 1.0E-9 >= setting("duration", 16.0)) {
               recording = false;
               double audio = GameAudioCapture.end();
               video.close();
               frames = video.frames();
               Files.write(output.resolve("flight.csv"), FLIGHT);
               Files.write(output.resolve("camera.csv"), CAMERA);
               Files.write(output.resolve("releases.csv"), RELEASES);
               if (cameraPilot.fireAt < 0 || wingPilot.fireAt < 0) {
                  throw new IllegalStateException("a pilot did not fire: " + cameraPilot.fireAt + ", " + wingPilot.fireAt);
               }

               ArrayList<String> hits = new ArrayList<>();

               for (long id : SHOTS) {
                  Vec3 at = LaunchedWeapons.end(id);
                  hits.add(id + "," + LaunchedWeapons.fate(id) + "," + at);
               }

               Files.write(output.resolve("impacts.txt"), hits);
               Files.writeString(
                  output.resolve("result.txt"),
                  "PASS: actual Minecraft framebuffer 1920x1080; "
                     + frames
                     + " frames; "
                     + audio
                     + " seconds of game audio; two Su-25s, S-8 attack on village at 0,0; firing ticks "
                     + cameraPilot.fireAt
                     + ", "
                     + wingPilot.fireAt
                     + "; "
                     + SHOTS.size()
                     + " tracked volleys.\n"
               );
               Files.writeString(
                  output.resolve("flares.txt"),
                  "camera=" + cameraPilot.flareReleased + " wing=" + wingPilot.flareReleased + "; real onboard ammunition, 8 per programmed burst\n"
               );
               Files.writeString(output.getParent().resolve("latest.txt"), output.toString());
               finish(mc, null);
            }
         } catch (Throwable var16) {
            var16.printStackTrace();
            finish(mc, var16);
         }
      }
   }

   private static void next(int n) {
      stage = n;
      since = ticks;
      System.out.println("IVF ESCORT FILM stage " + n);
   }

   @SubscribeEvent
   public static void overlay(Pre event) {
      if (ENABLED && !done && stage >= 3 && stage <= 4 && !event.getOverlay().id().getPath().equals("collimator_hud")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent event) {
      if (ENABLED && !done && stage >= 3 && stage <= 4) {
         event.setCanceled(true);
      }
   }

   private static void scout(Minecraft mc) throws Exception {
      Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
      Object config = iris.getMethod("getIrisConfig").invoke(null);
      config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, true);
      config.getClass().getMethod("setShaderPackName", String.class).invoke(config, PACKS[scoutIndex % PACKS.length]);
      config.getClass().getMethod("save").invoke(config);
      iris.getMethod("reload").invoke(null);
      double[] point = LOCATIONS[scoutIndex / PACKS.length];
      UUID id = mc.player.getUUID();
      server(s -> {
         ServerPlayer p = s.getPlayerList().getPlayer(id);
         p.stopRiding();
         p.connection.teleport(point[0], point[2] - 60.0, point[1], (float)point[3], (float)point[4]);
      });
      mc.options.hideGui = true;
      mc.setScreen(null);
   }

   @SubscribeEvent
   public static void aim(RenderTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.START && stage >= 3) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player.getVehicle() instanceof Su25Entity c && wingPilot != null) {
            String viewSetting = SETTINGS.getProperty("cameraView", "auto");
            exterior = cinematic()
               && recording
               && !viewSetting.equals("cockpit")
               && (viewSetting.equals("exterior") || cameraPilot.fireAt >= 0 && flightTicks - cameraPilot.fireAt >= 24);
            mc.options.setCameraType(exterior ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            if (exterior) {
               mc.options.hideGui = true;
               if (sightView) {
                  sightView = false;
                  CollimatorZoom.set(false);
               }
            } else {
               Su25Entity wing = null;

               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e instanceof Su25Entity a && a.getUUID().equals(wingPilot.plane.getUUID())) {
                     wing = a;
                  }
               }

               if (wing != null) {
                  BodyState cr = c.assembly().binding().renderFrame(mc.getFrameTime()).snapshot().bodies().get(c.assembly().fuselage().id());
                  BodyState wr = wing.assembly().binding().renderFrame(mc.getFrameTime()).snapshot().bodies().get(wing.assembly().fuselage().id());
                  if (cr != null && wr != null) {
                     long now = System.nanoTime();
                     double dt = lastFrame == 0L ? 0.016 : clamp((now - lastFrame) * 1.0E-9, 0.0, 0.1);
                     lastFrame = now;
                     Vec3 eye = cr.worldPoint(Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0)));
                     Vec3 delta = cr.rotation().conjugate().rotate(wr.position().add(new Vec3(0.0, 1.0, 0.0)).subtract(eye));
                     double yaw = clamp(-Math.toDegrees(Math.atan2(delta.x(), delta.z())), -110.0, 110.0);
                     double pitch = clamp(-Math.toDegrees(Math.atan2(delta.y(), Math.hypot(delta.x(), delta.z()))), -45.0, 40.0);
                     boolean sight = recording
                        && cameraPilot.scheduledFire >= 0
                        && (cameraPilot.fireAt < 0 || flightTicks - cameraPilot.fireAt < Math.max(27, salvoTicks() + 8));
                     if (sight != sightView) {
                        sightView = sight;
                        CollimatorZoom.set(sight);
                        if (sight) {
                           for (int i = 0; i < 2; i++) {
                              MinecraftForge.EVENT_BUS.post(new MouseScrollingEvent(-1.0, false, false, false, 960.0, 540.0));
                           }
                        }
                     }

                     if (sight) {
                        Collimator glass = c.definition().collimator();
                        double[] centre = glass.lookAtGlass(glass.eye(0.0, 0.0, CollimatorZoom.amount()));
                        yaw = centre[0];
                        pitch = centre[1];
                     }

                     double t = flightTicks / 20.0;
                     yaw += Math.sin(t * 0.6) * 1.4;
                     pitch += Math.sin(t * 0.8) * 0.8;
                     if (sight) {
                        Collimator glass = c.definition().collimator();
                        double[] centre = glass.lookAtGlass(glass.eye(0.0, 0.0, CollimatorZoom.amount()));
                        yaw = centre[0];
                        pitch = centre[1];
                     }

                     double k = -Math.expm1(-dt / (sight ? 0.1 : 0.22));
                     double sensitivity = Math.max(0.05, CollimatorZoom.sensitivity());
                     mc.player.turn((yaw - Su25Client.lookYaw) * k / 0.15 / sensitivity, (pitch - Su25Client.lookPitch) * k / 0.15 / sensitivity);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && stage == 3 && benchmarkStart != 0L && event.phase == Phase.END) {
         benchmarkFrames++;
      }

      if (ENABLED && !done && recording && event.phase == Phase.END) {
         try {
            Minecraft mc = Minecraft.getInstance();
            double time = (System.nanoTime() - start) * 1.0E-9;
            video.capture(mc.getMainRenderTarget(), time);
            CAMERA.add(
               String.format(
                  Locale.ROOT,
                  "%.6f,%.4f,%.4f,%.5f,%s,%s,%d,%d,%d,%s,%d,%s",
                  time,
                  Su25Client.lookYaw,
                  Su25Client.lookPitch,
                  CollimatorZoom.amount(),
                  sightView,
                  CollimatorHud.shown((Su25Entity)mc.player.getVehicle()),
                  cameraPilot.scheduledFire,
                  cameraPilot.fireAt,
                  flightTicks,
                  exterior ? "exterior" : "cockpit",
                  AircraftWeaponsClient.flares(),
                  AircraftWarningClient.activeTone()
               )
            );
         } catch (Throwable var4) {
            finish(Minecraft.getInstance(), var4);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void cinema(ComputeCameraAngles event) {
      if (ENABLED && !done && exterior && recording) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player.getVehicle() instanceof Su25Entity own && wingPilot != null) {
            Su25Entity wing = null;

            for (Entity e : mc.level.entitiesForRendering()) {
               if (e instanceof Su25Entity a && a.getUUID().equals(wingPilot.plane.getUUID())) {
                  wing = a;
               }
            }

            if (wing != null) {
               BodyState a = own.assembly().binding().renderFrame(event.getPartialTick()).snapshot().bodies().get(own.assembly().fuselage().id());
               BodyState b = wing.assembly().binding().renderFrame(event.getPartialTick()).snapshot().bodies().get(wing.assembly().fuselage().id());
               if (a != null && b != null) {
                  Vec3 midpoint = a.position().add(b.position()).multiply(0.5);
                  Vec3 gap = b.position().subtract(a.position());
                  Vec3 along = new Vec3(gap.x(), 0.0, gap.z()).normalized();
                  Vec3 normal = new Vec3(along.z(), 0.0, -along.x());
                  double t = cameraPilot.fireAt < 0 ? 0.0 : (flightTicks - cameraPilot.fireAt + event.getPartialTick()) / 20.0;
                  double distance = t < 6.0 ? 54.0 : (t < 9.5 ? -50.0 : 64.0);
                  double height = t < 6.0 ? 12.0 : (t < 9.5 ? 8.0 : 18.0);
                  double offset = t < 6.0 ? -12.0 : (t < 9.5 ? 14.0 : 0.0);
                  Vec3 anchor = midpoint.add(normal.multiply(distance)).add(along.multiply(offset)).add(new Vec3(0.0, height, 0.0));
                  Vec3 direction = midpoint.subtract(anchor).normalized();
                  Quat view = Quat.axisAngle(Vec3.Y, Math.atan2(direction.x(), direction.z()))
                     .multiply(Quat.axisAngle(Vec3.X, -Math.asin(clamp(direction.y(), -1.0, 1.0))));
                  event.setYaw((float)Math.toDegrees(Math.atan2(-direction.x(), direction.z())));
                  event.setPitch((float)Math.toDegrees(Math.asin(-direction.y())));
                  event.setRoll(0.0F);
                  Camera camera = event.getCamera();
                  camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
                  Vec3 up = view.rotate(Vec3.Y);
                  Vec3 left = view.rotate(Vec3.X);
                  camera.getLookVector().set((float)direction.x(), (float)direction.y(), (float)direction.z());
                  camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
                  camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
                  ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
               }
            }
         }
      }
   }

   private static void finish(Minecraft mc, Throwable e) {
      if (!done) {
         done = true;
         recording = false;
         flying = false;

         try {
            if (e != null && output != null) {
               Files.writeString(output.resolve("failure.txt"), e.toString() + " stage " + stage);
            }
         } catch (IOException var3) {
            var3.printStackTrace();
         }

         WRITER.shutdown();
         System.out.println("IVF ESCORT FILM " + (e == null ? "COMPLETE " + output : "FAIL " + e));
         mc.stop();
      }
   }

   private static final class Pilot {
      final Su25Entity plane;
      final ServerPlayer person;
      final double height;
      final double targetX;
      long sequence = 1000000L;
      double integral;
      volatile int fireAt = -1;
      volatile int scheduledFire = -1;
      long launch = -1L;
      int flareReleased;

      Pilot(Su25Entity e, ServerPlayer p) {
         this.plane = e;
         this.person = p;
         BodyState s = Su25EscortFilm.state(e);
         this.height = s.position().y();
         this.targetX = s.position().x();
      }

      void fly(double bank, double wantedHeight, double throttle) {
         BodyState s = Su25EscortFilm.state(this.plane);
         Quat q = s.rotation();
         Vec3 f = q.rotate(Vec3.Z);
         Vec3 left = q.rotate(Vec3.X);
         Vec3 w = s.angularVelocity();
         Vec3 v = s.linearVelocity();
         double phi = Math.asin(Su25EscortFilm.clamp(left.y(), -1.0, 1.0));
         double gamma = Math.atan2(v.y(), Math.hypot(v.x(), v.z()));
         double qWant = Su25EscortFilm.clamp(-0.8 * gamma + 0.003 * (wantedHeight - s.position().y()), -0.4, 0.5);
         double err = qWant + w.dot(left);
         this.integral = Su25EscortFilm.clamp(this.integral + 1.2 * err * 0.05, -0.8, 0.8);
         double pitch = Su25EscortFilm.clamp(this.integral + 0.8 * err, -0.85, 0.85);
         double roll = Su25EscortFilm.clamp(1.4 * (bank - phi) - 0.35 * w.dot(f), -0.8, 0.8);
         this.plane
            .control(
               this.person,
               new Su25Network.Controls(
                  this.plane.getId(), this.sequence++, (float)pitch, (float)roll, 0.0F, (float)throttle, false, 0.0F, false, false, 0.0F, 0.0F
               )
            );
      }

      void attack(boolean wing) {
         BodyState s = Su25EscortFilm.state(this.plane);
         Quat q = s.rotation();
         Vec3 f = q.rotate(Vec3.Z);
         Vec3 left = q.rotate(Vec3.X);
         Vec3 v = s.linearVelocity();
         Vec3 w = s.angularVelocity();
         double t = Su25EscortFilm.recording ? (Su25EscortFilm.flightTicks - Su25EscortFilm.recordTick) / 20.0 : -1.0;
         double range = Su25EscortFilm.setting("targetZ", 118.0) - s.position().z();
         double gamma = Math.atan2(v.y(), Math.hypot(v.x(), v.z()));
         double theta = Math.asin(Su25EscortFilm.clamp(f.y(), -1.0, 1.0));
         double phi = Math.asin(Su25EscortFilm.clamp(left.y(), -1.0, 1.0));
         int breakAt = Su25EscortFilm.cinematic() && Su25EscortFilm.cameraPilot.fireAt >= 0 ? Su25EscortFilm.cameraPilot.fireAt : this.fireAt;
         boolean pull = this.fireAt >= 0 && Su25EscortFilm.flightTicks - breakAt > Math.max(30, Su25EscortFilm.salvoTicks() - 1);
         double targetTheta = -Math.atan2(s.position().y() + 50.0, Math.max(70.0, range));
         double qWant = t < Su25EscortFilm.setting("diveAt", 5.5)
            ? -0.8 * gamma + 0.001 * (this.height - s.position().y())
            : (
               pull
                  ? 1.2 * (Math.toRadians(Su25EscortFilm.setting("pullDegrees", 18.0)) - gamma)
                  : Su25EscortFilm.setting("diveGain", 1.7) * (targetTheta - theta)
            );
         double heading = Math.atan2(f.x(), f.z());
         double wantedHeading = Math.atan2(this.targetX - s.position().x(), Math.max(90.0, range));
         double entry = t > 0.3 && t < 2.3 ? -Su25EscortFilm.setting("entryBank", 0.3) * Math.sin((t - 0.3) / 2.0 * Math.PI) : 0.0;
         double bank = pull ? (wing && !Su25EscortFilm.cinematic() ? 0.48 : 0.4) : Su25EscortFilm.clamp(1.5 * (heading - wantedHeading) + entry, -0.38, 0.38);
         double err = Su25EscortFilm.clamp(qWant, -0.45, 0.55) + w.dot(left);
         this.integral = Su25EscortFilm.clamp(this.integral + 1.2 * err * 0.05, -0.65, 0.65);
         double pitch = Su25EscortFilm.clamp(this.integral + 0.8 * err, -0.75, 0.75);
         double roll = Su25EscortFilm.clamp(1.4 * (bank - phi) - 0.35 * w.dot(f), -0.6, 0.6);
         double throttle = Su25EscortFilm.clamp(0.31 + (Su25EscortFilm.setting("speed", 180.0) / 4.0 - v.length()) * 0.035, 0.05, 0.65);
         this.plane
            .control(
               this.person,
               new Su25Network.Controls(
                  this.plane.getId(), this.sequence++, (float)pitch, (float)roll, 0.0F, (float)throttle, false, 0.0F, false, false, 0.0F, 0.0F
               )
            );
         boolean sustained = Su25EscortFilm.salvoTicks() > 20;
         if (sustained && wing) {
            if (Su25EscortFilm.cameraPilot.scheduledFire >= 0) {
               this.scheduledFire = Su25EscortFilm.cameraPilot.scheduledFire;
            }
         } else if (this.scheduledFire < 0 && t > 3.0 && range < 350.0 && range > 140.0 && Math.abs(targetTheta - theta) < Math.toRadians(2.5)) {
            this.scheduledFire = Su25EscortFilm.flightTicks + 32;
         }

         if (this.fireAt < 0 && this.scheduledFire >= 0 && Su25EscortFilm.flightTicks >= this.scheduledFire) {
            this.fireAt = Su25EscortFilm.flightTicks;
         }

         boolean fire = this.fireAt >= 0 && Su25EscortFilm.flightTicks - this.fireAt < Su25EscortFilm.salvoTicks();
         this.plane
            .weapons()
            .input(
               this.person,
               new AircraftWeaponNetwork.Input(this.plane.getId(), this.sequence++, false, fire && !sustained, 0, 0, 0, false, false, 0.0F, 0.0F)
            );
         if (sustained && fire && (Su25EscortFilm.flightTicks - this.fireAt) % 2 == 0) {
            this.plane.weapons().release();
         }

         long id = this.plane.weapons().lastLaunch();
         if (id >= 0L && id != this.launch) {
            Su25EscortFilm.SHOTS.add(id);
            this.launch = id;
            Su25EscortFilm.RELEASES
               .add(
                  String.format(
                     Locale.ROOT,
                     "%.3f,%s,%d,%d",
                     (Su25EscortFilm.flightTicks - Su25EscortFilm.recordTick) / 20.0,
                     wing ? "wing" : "camera",
                     Su25EscortFilm.flightTicks,
                     id
                  )
               );
         }

         if (Su25EscortFilm.cinematic()) {
            if (this.scheduledFire >= 0
               && Su25EscortFilm.flightTicks >= this.scheduledFire - 24
               && Su25EscortFilm.flightTicks <= this.scheduledFire + Math.max(18, Su25EscortFilm.salvoTicks() - 8)) {
               this.plane.warnings().radar(1);
            }

            int elapsed = this.fireAt < 0 ? -1 : Su25EscortFilm.flightTicks - this.fireAt;
            int flareAt = Math.max(30, Su25EscortFilm.salvoTicks() + 4);
            if (elapsed >= flareAt && (elapsed - flareAt) % 14 == 0 && this.flareReleased < 64) {
               int amount = Math.min(8, 64 - this.flareReleased);
               this.plane.weapons().dropFlares(amount);
               this.flareReleased += amount;
            }
         } else if (pull && Su25EscortFilm.flightTicks % 20 == 0) {
            this.plane.weapons().dropFlares();
         }
      }
   }
}
