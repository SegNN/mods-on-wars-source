package ivf.forge.aircraft.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.Su25DamageModel;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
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
import net.minecraft.world.level.ChunkPos;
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
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWKeyCallback;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25AirCombatVideoSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25AirVideo");
   private static final boolean DRY = Boolean.getBoolean("ivf.su25AirVideoDry");
   private static final double K = 4.0;
   private static final double HEIGHT = 170.0;
   private static final double SPEED = 180.0;
   private static final double AHEAD = 420.0;
   private static final double HEAD_ON = 2400.0;
   private static final double ABOVE = 18.0;
   private static final double LEFT = 45.0;
   private static final double ABOVE_HEAD_ON = 25.0;
   private static final double ASIDE = 70.0;
   private static final String[] NAMES = new String[]{"r60-hit", "r60-flares", "head-on"};
   private static final double GAIN = 0.0022222222222222222;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int clip;
   private static int groundY;
   private static int frames;
   private static int lockPress = -1;
   private static int releaseTick = -1;
   private static int endTick = -1;
   private static int cameraTick = -1;
   private static boolean done;
   private static boolean recording;
   private static boolean climb;
   private static long start;
   private static UUID current;
   private static UUID target;
   private static double pitchI;
   private static double wantPitch;
   private static double wantRoll;
   private static double orbitYaw;
   private static double orbitPitch;
   private static double wantYaw;
   private static double wantPitchView;
   private static long lastFrame;
   private static CompletableFuture<?> action;
   private static Path root;
   private static final List<String> FRAMES = new ArrayList<>();
   private static final List<String> FLIGHT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final List<String> ATTEMPTS = new ArrayList<>();
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(10, r -> {
      Thread t = new Thread(r, "ivf-su25-air-video-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(20);
   private static final List<Future<?>> WRITES = new ArrayList<>();
   private static double firstFail = Double.NaN;
   private static double lockRange = Double.NaN;
   private static double launchRange = Double.NaN;
   private static volatile Su25AirCombatVideoSmoke.Pilot pilot;
   private static volatile Su25Entity shooterServer;
   private static volatile Su25Entity targetServer;
   private static volatile double range = Double.NaN;
   private static volatile double closest = Double.NaN;
   private static volatile double miss = Double.NaN;
   private static volatile double hullLost;
   private static volatile double steepest;
   private static volatile boolean locked;
   private static volatile boolean decoyed;
   private static volatile boolean torn;
   private static volatile String damage = "";
   private static volatile long missile = -1L;
   private static volatile LaunchedWeapons.Fate fate;
   private static volatile Su25Wreck.Stage wreck = Su25Wreck.Stage.INTACT;
   private static volatile int flaresTook = -1;
   private static volatile int serverTicks;
   private static volatile int launchTick = -1;
   private static volatile int flarePresses;
   private static final List<ChunkPos> FORCED = new ArrayList<>();

   private Su25AirCombatVideoSmoke() {
   }

   private static BodyState state(Su25Entity e) {
      return VehicleWorld.get(e.level()).physics().state(e.assembly().fuselage());
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.START) {
         Su25AirCombatVideoSmoke.Pilot p = pilot;
         Su25Entity e = shooterServer;
         Su25Entity t = targetServer;
         if (p != null && e != null && t != null && !e.isRemoved() && !t.isRemoved()) {
            serverTicks++;
            if (!t.wreckStage().destroyed()) {
               p.hold();
            }

            range = e.trackPoint().subtract(t.trackPoint()).length();
            AircraftLock.Lock lock = e.weapons().lock();
            locked = lock != null && lock.air() && t.getUUID().equals(lock.entity());
            long id = e.weapons().lastLaunch();
            if (id != -1L && missile == -1L) {
               missile = id;
               launchTick = serverTicks;
               launchRange = range;
               if (clip == 1) {
                  flaresTook = t.weapons().dropFlares();
                  flarePresses = 1;
               }
            }

            if (clip == 1 && missile != -1L && flarePresses == 1 && serverTicks - launchTick >= 10) {
               t.weapons().dropFlares();
               flarePresses = 2;
            }

            if (missile != -1L) {
               ServerLevel level = (ServerLevel)e.level();
               Vec3 at = LaunchedWeapons.position(level, missile);
               if (at != null) {
                  double d = at.subtract(AircraftLock.centre(t)).length();
                  closest = Double.isNaN(closest) ? d : Math.min(closest, d);
               }

               LaunchedWeapons.Fate f = LaunchedWeapons.fate(missile);
               decoyed = LaunchedWeapons.decoyed(missile);
               if (f != null && f != LaunchedWeapons.Fate.FLYING && Double.isNaN(miss)) {
                  Vec3 end = LaunchedWeapons.end(missile);
                  miss = end == null ? -1.0 : end.subtract(AircraftLock.centre(t)).length();
               }

               fate = f;
            }

            wreck = t.wreckStage();
            hullLost = 300.0F - t.wreck().hull();
            Su25DamageModel model = t.damage().model();
            StringBuilder parts = new StringBuilder();

            for (Entry<String, Double> d : new TreeMap<>(model.save()).entrySet()) {
               if (d.getValue() >= 1.0) {
                  parts.append(parts.length() == 0 ? "" : ", ").append(d.getKey()).append(' ').append(Math.round(d.getValue()));
               }
            }

            for (int i = 0; i < 2; i++) {
               if (model.engineDestroyed(i)) {
                  parts.append(i == 0 ? "; left engine destroyed" : "; right engine destroyed");
               }
            }

            boolean off = false;

            for (Su25Part part : Su25Part.values()) {
               if (part != Su25Part.FUSELAGE && (model.tornOff(part) || t.assembly().aircraft().airframe().broken(part))) {
                  off = true;
               }
            }

            torn = off;
            damage = parts.toString();
            if (fate != null && fate != LaunchedWeapons.Fate.FLYING) {
               Quat q = t.assembly().owner().physics().state(t.assembly().fuselage()).rotation();
               steepest = Math.max(steepest, Math.abs(Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, q.rotate(Vec3.Z).y()))))));
            }
         }
      }
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity find(UUID id) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && id != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(id)) {
               return s;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static BodyState drawn(Su25Entity e) {
      return e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF SU25 AIR VIDEO " + line);
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static double seconds() {
      return (Util.getNanos() - start) / 1.0E9;
   }

   private static void key(int key, int action) {
      long w = Minecraft.getInstance().getWindow().getWindow();
      GLFWKeyCallback c = GLFW.glfwSetKeyCallback(w, null);
      GLFW.glfwSetKeyCallback(w, c);
      c.invoke(w, key, GLFW.glfwGetKeyScancode(key), action, 0);
   }

   private static double clipX() {
      return clip * 1200;
   }

   private static void scene() {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      server(s -> {
         ServerLevel level = s.overworld();
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         pilot = null;
         targetServer = null;
         shooterServer = null;

         for (UUID id : new UUID[]{current, target}) {
            Entity old = id == null ? null : level.getEntity(id);
            if (old != null) {
               old.ejectPassengers();
               old.discard();
            }
         }

         player.stopRiding();
         target = null;
         current = null;

         for (ChunkPos c : FORCED) {
            level.setChunkForced(c.x, c.z, false);
         }

         FORCED.clear();
         double x = clipX();
         boolean headOn = clip == 2;
         double z0 = headOn ? -200.0 : 356.0;
         double z1 = headOn ? 2464.0 : 2420.0;

         for (int cx = (int)Math.floor(x - 48.0) >> 4; cx <= (int)Math.floor(x + 70.0 + 48.0) >> 4; cx++) {
            for (int cz = (int)Math.floor(z0) >> 4; cz <= (int)Math.floor(z1) >> 4; cz++) {
               level.setChunkForced(cx, cz, true);
               FORCED.add(new ChunkPos(cx, cz));
               level.getChunk(cx, cz);
            }
         }

         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         player.connection.teleport(x, groundY + 170.0, 0.0, 0.0F, 0.0F);
      });
   }

   private static void launch() {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      server(
         s -> {
            ServerLevel level = s.overworld();
            ServerPlayer player = s.getPlayerList().getPlayer(uuid);
            double x = clipX();
            boolean headOn = clip == 2;
            Su25Entity e = Su25Entity.spawn(level, x, groundY + 170.0, 0.0, 0.0F);
            if (e == null) {
               throw new IllegalStateException("shooter spawn");
            } else {
               current = e.getUUID();
               Su25Entity t = Su25Entity.spawn(
                  level, headOn ? x + 70.0 : x + 45.0, groundY + 170.0 + (headOn ? 25.0 : 18.0), headOn ? 2400.0 : 420.0, headOn ? 180.0F : 0.0F
               );
               if (t == null) {
                  throw new IllegalStateException("target spawn");
               } else {
                  target = t.getUUID();
                  e.hang(0, Loadout.Slot.full(StoreCatalog.R_60M));
                  if (!e.mount(player)) {
                     throw new IllegalStateException("mount");
                  } else {
                     FakePlayer fake = FakePlayerFactory.get(
                        level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-su25-target-" + clip).getBytes(StandardCharsets.UTF_8)), "IVFTarget" + clip)
                     );
                     fake.setPos(t.getX(), t.getY(), t.getZ());
                     if (!t.mount(fake)) {
                        throw new IllegalStateException("target pilot");
                     } else {
                        e.assembly().launchLevel(new Vec3(0.0, 0.0, 45.0));
                        t.assembly().launchLevel(new Vec3(0.0, 0.0, (headOn ? -180.0 : 180.0) / 4.0));
                        e.weapons().select(StoreCatalog.R_60M);
                        e.weapons().mode(ReleaseMode.SINGLE);
                        missile = -1L;
                        fate = null;
                        miss = Double.NaN;
                        closest = Double.NaN;
                        decoyed = false;
                        flaresTook = -1;
                        flarePresses = 0;
                        launchTick = -1;
                        hullLost = 0.0;
                        wreck = Su25Wreck.Stage.INTACT;
                        locked = false;
                        steepest = 0.0;
                        torn = false;
                        damage = "";
                        pilot = new Su25AirCombatVideoSmoke.Pilot(t, fake);
                        targetServer = t;
                        shooterServer = e;
                     }
                  }
               }
            }
         }
      );
      mc.options.setCameraType(CameraType.FIRST_PERSON);
   }

   private static void fly(Su25Entity e, double t) {
      BodyState body = drawn(e);
      if (body != null) {
         Quat q = body.rotation();
         Vec3 fwd = q.rotate(Vec3.Z);
         Vec3 left = q.rotate(new Vec3(1.0, 0.0, 0.0));
         Vec3 v = body.linearVelocity();
         double phi = Math.asin(Math.max(-1.0, Math.min(1.0, left.y())));
         double gamma = Math.atan2(v.y(), Math.hypot(v.x(), v.z()));
         Vec3 w = body.angularVelocity();
         double dt = 0.05;
         double thetaDot = -w.dot(left);
         double phiDot = w.dot(fwd);
         double height = body.position().y() - groundY;
         double phiWant = climb ? 0.35 : 0.0;
         double qWant = climb ? 0.8 * (Math.toRadians(8.0) - gamma) : 0.8 * -gamma + 0.001 * (170.0 - height);
         qWant = Math.max(-0.5, Math.min(0.7, qWant));
         double err = qWant - thetaDot;
         pitchI = Math.max(-0.8, Math.min(0.8, pitchI + 1.2 * err * dt));
         wantPitch = Math.max(-1.0, Math.min(1.0, pitchI + 0.8 * err));
         wantRoll = Math.max(-1.0, Math.min(1.0, 1.4 * (phiWant - phi) - 0.35 * phiDot));
         if (recording) {
            FLIGHT.add(
               f(
                  "%.3f,%.1f,%.2f,%.2f,%.3f,%.3f,%.1f,%.1f,%s,%s",
                  t,
                  height,
                  Math.toDegrees(gamma),
                  Math.toDegrees(phi),
                  wantPitch,
                  wantRoll,
                  range,
                  v.length() * 4.0,
                  locked,
                  fate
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

            if (ticks > 12000) {
               throw new IllegalStateException("Su-25 air video timeout stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               root = Path.of(System.getProperty("ivf.su25AirVideoReport")).resolve("capture-" + System.currentTimeMillis());
               Files.createDirectories(root);
               mc.options.renderDistance().set(32);
               mc.options.simulationDistance().set(12);
               mc.options.entityDistanceScaling().set(5.0);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.fov().set(60);
               mc.options.bobView().set(false);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               IvfClientConfig.CHASE_DISTANCE.set(1.0);
               IvfClientConfig.CHASE_RECENTER.set(false);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 air video", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-air-video-" + System.currentTimeMillis(),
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
            } else if (stage == 3 && action.isDone() && ticks - since > 200) {
               launch();
               stage = 4;
               since = ticks;
            } else if (stage == 4 && action.isDone() && find(current) != null && find(current).getPassengers().contains(mc.player) && ticks - since > 12) {
               if (!DRY && (mc.getWindow().getWidth() != 1920 || mc.getWindow().getHeight() != 1080)) {
                  throw new IllegalStateException("the frame is " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
               }

               mc.setScreen(null);
               pitchI = 0.0;
               wantRoll = 0.0;
               wantPitch = 0.0;
               cameraTick = -1;
               endTick = -1;
               releaseTick = -1;
               lockPress = -1;
               climb = false;
               orbitPitch = 0.0;
               orbitYaw = 0.0;
               wantPitchView = Double.NaN;
               wantYaw = Double.NaN;
               launchRange = Double.NaN;
               lockRange = Double.NaN;
               firstFail = Double.NaN;
               ATTEMPTS.clear();
               Files.createDirectories(root.resolve("clip-" + clip));
               FRAMES.clear();
               FRAMES.add("frame,seconds");
               FLIGHT.clear();
               FLIGHT.add("seconds,height,gamma,phi,want_pitch,want_roll,range,airspeed,locked,fate");
               frames = 0;
               start = Util.getNanos();
               if (!DRY) {
                  GameAudioCapture.begin(root.resolve("clip-" + clip + "/audio.wav"));
               }

               recording = true;
               stage = 5;
               since = ticks;
            } else if (stage == 5) {
               run(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " stage=" + stage + " clip=" + clip, mc);
         }
      }
   }

   private static void run(Minecraft mc) throws Exception {
      Su25Entity e = find(current);
      double t = seconds();
      if (e == null) {
         throw new IllegalStateException("the aircraft is gone");
      } else {
         int at = ticks - since;
         Su25Client.THROTTLE_UP.setDown(t < 2.6);
         if (at == 1 && !Su25Client.mouseStick) {
            key(77, 1);
         }

         if (at == 3) {
            key(77, 0);
         }

         if (at == 8) {
            key(78, 1);
         }

         if (at == 10) {
            key(78, 0);
         }

         if (at == 12) {
            key(294, 1);
         }

         if (at == 13) {
            key(294, 0);
         }

         boolean wantLock = releaseTick < 0 && !locked && (clip != 2 ? t > 3.0 : range < 2250.0);
         if (lockPress >= 0 && ticks - lockPress == 2) {
            Su25Client.LOCK.setDown(false);
         }

         if (lockPress >= 0 && ticks - lockPress == 6) {
            String a = f("%.0f m: %s", range, locked ? "locked" : "nothing");
            ATTEMPTS.add(a);
            log(f("clip %d: lock key at %s", clip, a));
            if (locked && Double.isNaN(lockRange)) {
               lockRange = range;
            } else if (!locked && Double.isNaN(firstFail)) {
               firstFail = range;
            }
         }

         if (wantLock && (lockPress < 0 || ticks - lockPress >= 20)) {
            Su25Client.LOCK.setDown(true);
            lockPress = ticks;
         }

         if (clip != 2 && lockPress >= 0 && ticks - lockPress > 40 && !locked && releaseTick < 0 && ATTEMPTS.size() >= 4) {
            throw new IllegalStateException("clip " + clip + ": no lock after " + ATTEMPTS);
         } else {
            if (releaseTick < 0 && locked && !Double.isNaN(lockRange) && ticks - lockPress >= 26 && (clip != 2 || range < 650.0)) {
               Su25Client.RELEASE.setDown(true);
               releaseTick = ticks;
               log(f("clip %d: release at %.0f m, %.1f s", clip, range, t));
            }

            if (releaseTick >= 0 && ticks - releaseTick == 2) {
               Su25Client.RELEASE.setDown(false);
            }

            if (releaseTick >= 0 && ticks - releaseTick > 40 && missile == -1L) {
               throw new IllegalStateException("clip " + clip + ": the release launched nothing");
            } else {
               LaunchedWeapons.Fate fateNow = fate;
               if (endTick < 0 && missile != -1L && fateNow != null && fateNow != LaunchedWeapons.Fate.FLYING) {
                  endTick = ticks;
                  log(f("clip %d: the missile ended %s %.1f s after its launch", clip, fateNow, (ticks - releaseTick) / 20.0));
                  if (clip != 2) {
                     climb = true;
                  }
               }

               if (endTick >= 0 && cameraTick < 0 && ticks - endTick >= (clip != 2 ? 30 : 6)) {
                  key(77, 1);
                  cameraTick = ticks;
               }

               if (cameraTick >= 0 && ticks - cameraTick == 2) {
                  key(77, 0);
               }

               if (Su25Client.mouseStick) {
                  fly(e, t);
               } else {
                  wantRoll = 0.0;
                  wantPitch = 0.0;
                  if (cameraTick >= 0) {
                     wings(e);
                  }
               }

               if (endTick >= 0 && ticks - endTick > 20 * (clip == 0 ? 8 : (clip == 1 ? 6 : 5)) || t > 45.0) {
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
                        "clip %d (%s): %d frames, %.1f s of sound; lock attempts %s; locked at %s, launched at %s; fate %s, burst %s from the target (closest at a tick %s), decoyed %s, flares took %d; target hull lost %.0f of %.0f, wreck %s; damage: %s; a part torn off %s; steepest pitch after the burst %.0f deg",
                        clip,
                        NAMES[clip],
                        frames,
                        audio,
                        ATTEMPTS,
                        m(lockRange),
                        m(launchRange),
                        fate,
                        m(miss),
                        m(closest),
                        decoyed,
                        flaresTook,
                        hullLost,
                        300.0F,
                        wreck,
                        damage.isEmpty() ? "none" : damage,
                        torn,
                        steepest
                     )
                  );
                  verdict();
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
         }
      }
   }

   private static String m(double metres) {
      return Double.isNaN(metres) ? "never" : (metres < 0.0 ? "unknown" : f("%.0f m", metres));
   }

   private static void verdict() {
      double prox = Su25Armament.R60_FLIGHT.proximity();
      if (missile == -1L) {
         throw new IllegalStateException("clip " + clip + ": no missile");
      } else {
         switch (clip) {
            case 0:
               if (fate != LaunchedWeapons.Fate.PROXIMITY && fate != LaunchedWeapons.Fate.CONTACT) {
                  throw new IllegalStateException("r60-hit: it did not burst by the target: " + fate);
               }

               if (fate == LaunchedWeapons.Fate.PROXIMITY && (!(miss >= 0.0) || !(miss < prox + 6.0))) {
                  throw new IllegalStateException("r60-hit: burst " + m(miss) + " from the target");
               }

               if (!(hullLost > 0.0)) {
                  throw new IllegalStateException("r60-hit: the target took no damage");
               }

               if (wreck.destroyed() || torn) {
                  throw new IllegalStateException("r60-hit: one missile brought the target down: wreck " + wreck + ", torn off " + torn + ", damage " + damage);
               }

               if (!(steepest < 30.0)) {
                  throw new IllegalStateException("r60-hit: the target went over after the hit: pitch " + steepest + " deg");
               }
               break;
            case 1:
               if (flaresTook != 1 || !decoyed) {
                  throw new IllegalStateException("r60-flares: the flares did not take the missile: with " + flaresTook + " missile, decoyed " + decoyed);
               }

               if (fate == null || fate == LaunchedWeapons.Fate.FLYING) {
                  throw new IllegalStateException("r60-flares: it never ended");
               }

               if (!(miss > 2.0 * prox)) {
                  throw new IllegalStateException("r60-flares: it burst " + m(miss) + " from the target");
               }

               if (wreck.destroyed()) {
                  throw new IllegalStateException("r60-flares: the target was brought down: " + wreck);
               }
               break;
            default:
               if (!(firstFail >= 1800.0)) {
                  throw new IllegalStateException("head-on: no failed lock beyond 1.8 km: " + ATTEMPTS);
               }

               if (!(lockRange >= 800.0) || !(lockRange <= 1500.0)) {
                  throw new IllegalStateException("head-on: the lock came at " + m(lockRange) + ": " + ATTEMPTS);
               }
         }
      }
   }

   private static void wings(Su25Entity e) {
      BodyState body = drawn(e);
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
         Su25Client.STICK_FORWARD,
         Su25Client.LOCK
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
            if (Su25Client.mouseStick) {
               double k = Math.min(1.0, dt / 0.06);
               double dr = (wantRoll - Su25Client.virtualRoll()) * k;
               double dp = (wantPitch - Su25Client.virtualPitch()) * k;
               if (Math.abs(dr) > 1.0E-5 || Math.abs(dp) > 1.0E-5) {
                  mc.player.turn(dr / 0.0022222222222222222, dp / 0.0022222222222222222);
               }
            } else if (cameraTick >= 0 && !mc.options.getCameraType().isFirstPerson()) {
               Su25Entity e = find(current);
               Su25Entity tg = find(target);
               if (e != null && tg != null) {
                  BodyState body = drawn(e);
                  BodyState tb = drawn(tg);
                  if (body != null && tb != null) {
                     Vec3 fwd = body.rotation().rotate(Vec3.Z);
                     double heading = Math.atan2(fwd.x(), fwd.z());
                     double climbAngle = Math.asin(Math.max(-1.0, Math.min(1.0, fwd.y())));
                     Quat base = Quat.axisAngle(Vec3.Y, heading).multiply(Quat.axisAngle(Vec3.X, -climbAngle + Math.toRadians(6.0)));
                     Vec3 d = base.conjugate().rotate(tb.position().subtract(body.position()));
                     double l = d.length();
                     if (!(l < 1.0)) {
                        double yaw = Math.toDegrees(Math.atan2(-d.x(), d.z()));
                        double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, -d.y() / l))));
                        yaw = Math.max(-150.0, Math.min(150.0, yaw));
                        pitch = Math.max(-70.0, Math.min(70.0, pitch));
                        if (Double.isNaN(wantYaw)) {
                           wantYaw = orbitYaw;
                           wantPitchView = orbitPitch;
                        }

                        double k = 1.0 - Math.exp(-dt / 0.35);
                        wantYaw = wantYaw + (yaw - wantYaw) * k;
                        wantPitchView = wantPitchView + (pitch - wantPitchView) * k;
                        double dy = wantYaw - orbitYaw;
                        double dp = wantPitchView - orbitPitch;
                        orbitYaw = wantYaw;
                        orbitPitch = wantPitchView;
                        if (Math.abs(dy) > 1.0E-4 || Math.abs(dp) > 1.0E-4) {
                           mc.player.turn(dy / 0.15, dp / 0.15);
                        }
                     }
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
         pilot = null;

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
         System.out.println("IVF SU25 AIR VIDEO " + result);
         mc.stop();
      }
   }

   private static final class Pilot {
      final Su25Entity aircraft;
      final FakePlayer player;
      long sequence = 1L;
      double lastPitch;
      double lastBank;
      double height0;
      double stick;
      double roll;

      Pilot(Su25Entity aircraft, FakePlayer player) {
         this.aircraft = aircraft;
         this.player = player;
         BodyState s = Su25AirCombatVideoSmoke.state(aircraft);
         this.lastPitch = pitch(s);
         this.height0 = s.position().y();
      }

      void hold() {
         BodyState now = Su25AirCombatVideoSmoke.state(this.aircraft);
         double pitch = pitch(now);
         double bank = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, now.rotation().rotate(Vec3.X).y()))));
         double wantPitch = Math.max(-5.0, Math.min(12.0, 4.0 - 1.6 * now.linearVelocity().y() - 0.05 * (now.position().y() - this.height0)));
         double wantStick = Math.max(-0.6, Math.min(0.6, 0.05 * (wantPitch - pitch) - 0.012 * (pitch - this.lastPitch) * 20.0));
         double wantRoll = Math.max(-0.6, Math.min(0.6, -0.03 * bank - 0.01 * (bank - this.lastBank) * 20.0));
         this.stick = this.stick + Math.max(-0.05, Math.min(0.05, wantStick - this.stick));
         this.roll = this.roll + Math.max(-0.05, Math.min(0.05, wantRoll - this.roll));
         this.lastPitch = pitch;
         this.lastBank = bank;
         this.aircraft
            .control(
               this.player,
               new Su25Network.Controls(
                  this.aircraft.getId(), this.sequence++, (float)this.stick, (float)this.roll, 0.0F, 1.0F, false, 0.0F, false, false, 0.0F, 0.0F
               )
            );
      }

      private static double pitch(BodyState s) {
         return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.Z).y()))));
      }
   }
}
