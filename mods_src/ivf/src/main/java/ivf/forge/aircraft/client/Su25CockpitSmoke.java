package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Points;
import ivf.aircraft.crew.PilotPhysiology;
import ivf.aircraft.escape.K36Ejection;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreEnvelope;
import ivf.aircraft.stores.StoreType;
import ivf.forge.ForgeGeometry;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Escape;
import ivf.forge.aircraft.Su25FreeBody;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.frame.client.AircraftPicking;
import ivf.forge.aircraft.loadout.LoadoutService;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.KeyTap;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.bike.BikeHeadLook;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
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
public final class Su25CockpitSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25CockpitSmoke")
      && !Boolean.getBoolean("ivf.su25FrameSmoke")
      && !Boolean.getBoolean("ivf.su25WreckSmoke")
      && !Boolean.getBoolean("ivf.su25EffectsSmoke")
      && !Boolean.getBoolean("ivf.su25DamageSmoke")
      && !Boolean.getBoolean("ivf.cockpitKeysSmoke")
      && !Boolean.getBoolean("ivf.su25CollimatorSmoke")
      && !Boolean.getBoolean("ivf.su25BuffetSmoke")
      && !Boolean.getBoolean("ivf.su25WeaponsSmoke");
   private static final boolean FLIGHT = Boolean.getBoolean("ivf.su25FlightSmoke");
   private static final boolean NORMAL_WORLD = Boolean.getBoolean("ivf.su25NormalWorld");
   private static final boolean BREAK = Boolean.getBoolean("ivf.su25BreakSmoke");
   private static final boolean DIVE = Boolean.getBoolean("ivf.su25Dive");
   private static final boolean STRAIGHT = Boolean.getBoolean("ivf.su25Straight");
   private static final boolean HANDS_OFF = Boolean.getBoolean("ivf.su25HandsOff");
   private static final boolean HEAD_LIMITS = Boolean.getBoolean("ivf.su25HeadLimits");
   private static final double FLIGHT_HEIGHT = 300.0;
   private static final double FLIGHT_SPEED = Double.parseDouble(System.getProperty("ivf.su25FlightSpeed", "50"));
   private static final int FLIGHT_TICKS = Integer.getInteger("ivf.su25FlightTicks", 400);
   private static final List<double[]> FRAMES = new ArrayList<>();
   private static volatile boolean recording;
   private static final List<double[]> SERVER_TICKS = new ArrayList<>();
   private static final Map<String, Integer> SAMPLES = new ConcurrentHashMap<>();
   private static double lastPitch = Double.NaN;
   private static double lastBank;
   private static int recordStart;
   private static final Set<String> G_SHOTS = new HashSet<>();
   private static Object lastWreck;
   private static int wreckShot = -1;
   private static String wreckName;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<double[]> PARKED = new ArrayList<>();
   private static int parkedPhase;
   private static final int PARKED_TICKS = Integer.getInteger("ivf.su25ParkedTicks", 60);
   private static final boolean STORE_HINTS = Boolean.getBoolean("ivf.su25StoreHints");
   private static final boolean EJECT = Boolean.getBoolean("ivf.su25EjectSmoke");
   private static final List<String> EJECT_LOG = Collections.synchronizedList(new ArrayList<>());
   private static volatile String ejectRun;
   private static int ejectStart;
   private static volatile float ejectHealth = Float.NaN;
   private static Vec3 ejectLanding;
   private static boolean ejectFlying;
   private static int ejectSeen = -1;
   private static final Map<String, double[]> EJECT_STATS = new ConcurrentHashMap<>();
   private static final double BLAST_SPEED = 62.5;
   private static double[] slipFrom;
   private static double[] slipTo;
   private static double slip = Double.NaN;
   private static double slipSink = Double.NaN;
   private static double turned = Double.NaN;
   private static float turnFrom;
   private static volatile int debrisTarget = -1;
   private static volatile int debrisAged = -1;
   private static IvfClientConfig.FlightMode chosen;

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && recording && event.phase == Phase.START) {
         Su25Entity e = live();
         if (e != null) {
            RenderAssembly.Frame frame = e.assembly().binding().renderFrame(event.renderTickTime);
            BodyState body = frame.snapshot().bodies().get(e.assembly().fuselage().id());
            if (body != null) {
               net.minecraft.world.phys.Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
               if (!FRAMES.isEmpty() && System.nanoTime() - FRAMES.get(FRAMES.size() - 1)[0] > 3.0E7) {
                  System.out
                     .println(
                        String.format(
                           Locale.ROOT,
                           "IVF LONG FRAME %d %.1f",
                           System.currentTimeMillis(),
                           (System.nanoTime() - FRAMES.get(FRAMES.size() - 1)[0]) / 1000000.0
                        )
                     );
               }

               FRAMES.add(
                  new double[]{
                     System.nanoTime(),
                     body.position().x(),
                     body.position().y(),
                     body.position().z(),
                     frame.snapshot().time(),
                     camera.x,
                     camera.y,
                     camera.z,
                     event.renderTickTime,
                     e.assembly().timeline().newestTime(),
                     Minecraft.getInstance().gameRenderer.getMainCamera().getYRot(),
                     Minecraft.getInstance().gameRenderer.getMainCamera().getXRot(),
                     (float)VehicleWorld.get(Minecraft.getInstance().level).clientPresentationTick() + event.renderTickTime,
                     VehicleWorld.get(Minecraft.getInstance().level).clientRenderTick() + event.renderTickTime
                  }
               );
            }
         }
      }
   }

   private static void sampleServer() {
      Thread server = Thread.getAllStackTraces().keySet().stream().filter(t -> t.getName().equals("Server thread")).findFirst().orElse(null);
      if (server != null) {
         Thread sampler = new Thread(() -> {
            while (recording) {
               StackTraceElement[] stack = server.getStackTrace();
               StringBuilder key = new StringBuilder();
               int n = 0;

               for (StackTraceElement f : stack) {
                  if (n > 0 || f.getClassName().startsWith("ivf") || f.getClassName().startsWith("net.minecraft")) {
                     key.append(f.getClassName()).append('.').append(f.getMethodName()).append(':').append(f.getLineNumber()).append(" < ");
                     if (++n == 6) {
                        break;
                     }
                  }
               }

               SAMPLES.merge(key.toString(), 1, Integer::sum);

               try {
                  Thread.sleep(2L);
               } catch (InterruptedException var8) {
                  return;
               }
            }
         }, "IVF server sampler");
         sampler.setDaemon(true);
         sampler.start();
      }
   }

   private static void flightReport() {
      SAMPLES.entrySet()
         .stream()
         .sorted((a, b) -> b.getValue() - a.getValue())
         .limit(25L)
         .forEach(x -> System.out.println("IVF SAMPLE " + x.getValue() + " " + x.getKey()));
      StringBuilder text = new StringBuilder(
         "nanos drawnX drawnY drawnZ snapshotTime cameraX cameraY cameraZ partial newestTime cameraYaw cameraPitch gameTick smoothTick\n"
      );

      for (double[] f : FRAMES) {
         text.append(
            String.format(
               Locale.ROOT,
               "%.0f %.5f %.5f %.5f %.5f %.5f %.5f %.5f %.4f %.5f %.5f %.5f %.5f %.5f%n",
               f[0],
               f[1],
               f[2],
               f[3],
               f[4],
               f[5],
               f[6],
               f[7],
               f[8],
               f[9],
               f[10],
               f[11],
               f[12],
               f[13]
            )
         );
      }

      for (double[] t : SERVER_TICKS) {
         text.append(String.format(Locale.ROOT, "server %.0f %d %.2f%n", t[0], (long)t[1], t[2]));
      }

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("flight.txt"), text);
      } catch (IOException var3) {
         throw new RuntimeException(var3);
      }
   }

   private static void autopilot(Minecraft mc) {
      Su25Client.throttle = 1.0F;
      Su25Client.gearDown = false;
      Su25Entity e = live();
      if (e != null && e.hasPassenger(mc.player)) {
         BodyState body = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
         if (body != null) {
            double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, body.rotation().rotate(Vec3.Z).y()))));
            double bank = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, body.rotation().rotate(Vec3.X).y()))));
            double pitchRate = Double.isNaN(lastPitch) ? 0.0 : (pitch - lastPitch) * 20.0;
            double bankRate = Double.isNaN(lastPitch) ? 0.0 : (bank - lastBank) * 20.0;
            lastPitch = pitch;
            lastBank = bank;
            double want = Math.max(-5.0, Math.min(12.0, 4.0 - 0.4 * body.linearVelocity().y()));
            double wantBank = !BREAK && !STRAIGHT && recording && ticks - recordStart > FLIGHT_TICKS / 2 ? 30.0 : 0.0;
            double airSpeed = Math.max(1.0, body.linearVelocity().length() * 4.0);
            double gain = Math.min(1.0, Math.pow(200.0 / airSpeed, 2.0));
            double fast = Math.min(1.0, Math.pow(140.0 / airSpeed, 2.0));
            double p = Math.max(
               -1.0,
               Math.min(1.0, FLIGHT_SPEED * 4.0 > 200.0 ? fast * (0.05 * (want - pitch) - 0.05 * pitchRate) : gain * (0.15 * (want - pitch) - 0.04 * pitchRate))
            );
            double r = Math.max(-1.0, Math.min(1.0, (FLIGHT_SPEED * 4.0 > 200.0 ? fast : gain) * (0.03 * (wantBank - bank) - 0.02 * bankRate)));
            if (BREAK && recording && ticks - recordStart > 20) {
               p = DIVE ? -1.0 : 1.0;
               r = 0.0;
            }

            if (HANDS_OFF && recording) {
               p = 0.0;
               r = 0.0;
            }

            if (ticks % 10 == 0) {
               System.out
                  .println(
                     String.format(
                        Locale.ROOT,
                        "IVF SU25 AP t %d y %.1f vy %.1f v %.1f pitch %.1f bank %.1f stick %.2f %.2f g %.1f ias %.0f spool %.2f gear %d",
                        ticks - recordStart,
                        body.position().y(),
                        body.linearVelocity().y(),
                        body.linearVelocity().length(),
                        pitch,
                        bank,
                        p,
                        r,
                        e.shown() == null ? 0.0F : e.shown().loadFactor(),
                        e.shown() == null ? 0.0F : e.shown().indicatedAirspeed(),
                        e.shown() == null ? 0.0F : e.shown().spoolLeft(),
                        e.shown() == null ? -1 : e.shown().gearPhase()
                     )
                  );
            }

            Su25Client.stickPitch = (float)(p + 0.2 * Math.signum(p));
            Su25Client.stickRoll = (float)(r + 0.2 * Math.signum(r));
         }
      } else {
         lastPitch = Double.NaN;
      }
   }

   private static void flight() {
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            Su25Entity e = (Su25Entity)s.overworld().getEntity(aircraft);
            Vec3 nose = e.assembly().owner().physics().state(e.assembly().fuselage()).rotation().rotate(Vec3.Z);
            e.assembly().launchLevel(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(FLIGHT_SPEED));
            if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
               throw new IllegalStateException("mount");
            }
         });
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         Su25Client.throttle = 0.8F;
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         recording = true;
         recordStart = ticks;
         wait = ticks + FLIGHT_TICKS;
         if (BREAK) {
            sampleServer();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }
      });
      if (BREAK) {
         SCRIPT.add(mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            capture("break-back", mc);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            capture("break-front", mc);
            wait = ticks + 1;
         });
         SCRIPT.add(mc -> view(mc, new Vec3(11.0, 1.4, -1.0), new Vec3(0.0, 1.4, -1.0)));
         SCRIPT.add(mc -> capture("break-left", mc));
         SCRIPT.add(mc -> view(mc, new Vec3(-11.0, 1.4, -1.0), new Vec3(0.0, 1.4, -1.0)));
         SCRIPT.add(mc -> capture("break-right", mc));
      }

      SCRIPT.add(mc -> {
         recording = false;
         flightReport();
         finish("PASS: flight record, " + FRAMES.size() + " frames", mc);
      });
   }

   private static void gCapture(Minecraft mc) {
      Su25Entity e = live();
      if (e != null) {
         float v = AircraftGForce.vision();
         if (e.wreckStage() != lastWreck) {
            lastWreck = e.wreckStage();
            System.out.println("IVF SU25 WRECK " + lastWreck + " at t " + (ticks - recordStart));
            if (e.wreckStage().destroyed()) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               wreckShot = ticks + 30;
               wreckName = "wreck-" + e.wreckStage().name().toLowerCase(Locale.ROOT);
            }
         }

         if (ticks == wreckShot) {
            capture(wreckName, mc);
         }

         if (ticks % 10 == 0) {
            Su25Entity server = (Su25Entity)mc.getSingleplayerServer().overworld().getEntity(aircraft);
            PilotPhysiology body = server == null ? null : server.crew().physiology(0);
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "IVF SU25 G t %d vision %.2f (server %.2f) red %.2f gloc %s wreck %s drawn %d effective %.1f g deficit %.1f s",
                     ticks - recordStart,
                     v,
                     e.crewVision(0),
                     e.crewRedout(0),
                     e.crewUnconscious(0),
                     e.wreckStage(),
                     AircraftGForce.drawn(),
                     body == null ? Double.NaN : body.effectiveG(),
                     body == null ? Double.NaN : body.deficit()
                  )
               );
         }

         if (mc.options.getCameraType().isFirstPerson()) {
            for (Object[] shot : new Object[][]{
               {"g-grey", v >= 0.25F}, {"g-tunnel", v >= 0.6F}, {"g-black", v >= 0.97F}, {"g-loc", e.crewUnconscious(0)}, {"g-red", e.crewRedout(0) >= 0.5F}
            }) {
               if ((Boolean)shot[1] && G_SHOTS.add((String)shot[0])) {
                  capture((String)shot[0], mc);
                  System.out.println("IVF SU25 G captured " + shot[0] + " at t " + (ticks - recordStart) + " vision " + v);
               }
            }
         }
      }
   }

   private Su25CockpitSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-cockpit");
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

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(name + ".png"));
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

   private static void view(Minecraft mc, Vec3 from, Vec3 to) {
      Su25Client.inspect = from == null ? null : new Vec3[]{from, to};
      mc.options.setCameraType(from == null ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
      wait = ticks + 8;
   }

   private static void views(String suffix) {
      SCRIPT.add(mc -> view(mc, null, null));
      SCRIPT.add(mc -> capture("fp" + suffix, mc));
      SCRIPT.add(mc -> {
         mc.player.turn(0.0, 266.6666666666667);
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> capture("fp-down" + suffix, mc));
      SCRIPT.add(mc -> {
         mc.player.turn(0.0, -266.6666666666667);
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> view(mc, new Vec3(3.2, 2.1, 3.9), new Vec3(0.0, 1.55, 3.9)));
      SCRIPT.add(mc -> capture("left" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(-3.2, 2.1, 3.9), new Vec3(0.0, 1.55, 3.9)));
      SCRIPT.add(mc -> capture("right" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(1.2, 3.4, 7.0), new Vec3(0.0, 1.5, 3.9)));
      SCRIPT.add(mc -> capture("front" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(0.35, 2.15, 5.4), new Vec3(0.0, 1.45, 3.8)));
      SCRIPT.add(mc -> capture("windscreen" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(0.9, 3.6, 4.3), new Vec3(0.0, 1.3, 3.9)));
      SCRIPT.add(mc -> capture("above" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(0.1, 2.0, 4.95), new Vec3(0.0, 1.35, 3.7)));
      SCRIPT.add(mc -> capture("facing" + suffix, mc));
   }

   private static void openViews(String suffix) {
      SCRIPT.add(mc -> {
         Su25Model.openCanopy = true;
         view(mc, new Vec3(1.7, 2.3, 3.9), new Vec3(0.0, 1.35, 4.0));
      });
      SCRIPT.add(mc -> capture("open-left" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(0.6, 2.6, 6.0), new Vec3(0.0, 1.4, 3.9)));
      SCRIPT.add(mc -> capture("open-front" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(0.3, 3.3, 4.2), new Vec3(0.0, 1.2, 4.0)));
      SCRIPT.add(mc -> capture("open-above" + suffix, mc));
      SCRIPT.add(mc -> view(mc, new Vec3(0.55, 2.5, 3.95), new Vec3(0.4, 1.3, 4.15)));
      SCRIPT.add(mc -> {
         capture("open-throttle" + suffix, mc);
         Su25Model.openCanopy = false;
      });
   }

   private static void hold(boolean down) {
      for (KeyMapping key : new KeyMapping[]{Su25Client.STICK_BACK, Su25Client.STICK_LEFT, Su25Client.PEDAL_RIGHT, Su25Client.THROTTLE_UP}) {
         KeyMapping.set(key.getKey(), down);
      }
   }

   private static void parked(Minecraft mc) {
      Su25Entity e = live();
      BodyState drawn = e.assembly().binding().renderFrame(mc.getFrameTime()).snapshot().bodies().get(e.assembly().fuselage().id());
      IntegratedServer s = mc.getSingleplayerServer();
      BodyState server = CompletableFuture.<BodyState>supplyAsync(() -> {
         Su25Entity se = (Su25Entity)s.overworld().getEntity(aircraft);
         return se.assembly().owner().physics().state(se.assembly().fuselage());
      }, s).join();
      PARKED.add(
         new double[]{
            server.position().x(),
            server.position().y(),
            server.position().z(),
            server.linearVelocity().length(),
            server.angularVelocity().length(),
            drawn.position().x(),
            drawn.position().y(),
            drawn.position().z(),
            Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, drawn.rotation().rotate(Vec3.Z).y())))),
            Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, server.rotation().rotate(Vec3.Z).y())))),
            Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, drawn.rotation().rotate(Vec3.X).y())))),
            Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, server.rotation().rotate(Vec3.X).y())))),
            parkedPhase
         }
      );
   }

   private static void report() {
      StringBuilder text = new StringBuilder(
         "tick server(x y z |v| |w|) drawn(x y z pitch) serverPitch drawnRoll serverRoll phase(0 empty 1 pilot 2 engines)\n"
      );

      for (int i = 0; i < PARKED.size(); i++) {
         double[] p = PARKED.get(i);
         text.append(
            String.format(
               Locale.ROOT,
               "%3d %.4f %.4f %.4f %.4f %.4f | %.4f %.4f %.4f %.3f | %.3f | %.3f %.3f %.0f%n",
               i,
               p[0],
               p[1],
               p[2],
               p[3],
               p[4],
               p[5],
               p[6],
               p[7],
               p[8],
               p[9],
               p[10],
               p[11],
               p[12]
            )
         );
      }

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("parked.txt"), text);
      } catch (IOException var3) {
         throw new RuntimeException(var3);
      }
   }

   private static Vec3 aircraftPoint(Vec3 local) {
      Su25Entity e = live();
      return e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id()).worldPoint(local);
   }

   private static void give(StoreType type) {
      SCRIPT.add(
         mc -> {
            UUID uuid = mc.player.getUUID();
            server(
               s -> s.getPlayerList()
                  .getPlayer(uuid)
                  .setItemInHand(InteractionHand.MAIN_HAND, type == null ? ItemStack.EMPTY : StoreItem.stack(Loadout.Slot.full(type)))
            );
            wait = ticks + 6;
         }
      );
   }

   private static void stand(String name, Vec3 feet, Vec3 target, int aimed) {
      SCRIPT.add(mc -> {
         Vec3 p = aircraftPoint(feet);
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerLevel level = s.overworld();
            s.getPlayerList().getPlayer(uuid).teleportTo(p.x(), level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(p.x()), (int)Math.floor(p.z())), p.z());
         });
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         Vec3 t = aircraftPoint(target);
         mc.player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(t.x(), t.y(), t.z()));
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         int picked = LoadoutService.aimedStation(live(), mc.player, 1.0F);
         System.out.println("IVF SU25 HINTS " + name + " aimed station " + picked);
         if (aimed >= 0 && picked != aimed) {
            throw new IllegalStateException(name + ": aimed " + picked + ", wanted " + aimed);
         } else {
            capture(name, mc);
         }
      });
   }

   private static void storeHints() {
      List<Vec3> pylon = Su25Points.PYLONS;
      Vec3 below = new Vec3(0.0, -0.45, 0.0);
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Client.inspect = null;
         server(s -> ((Su25Entity)s.overworld().getEntity(aircraft)).hang(3, Loadout.Slot.full(StoreCatalog.FAB_250)));
         wait = ticks + 30;
      });
      give(null);
      stand("hints-0-empty-hand", new Vec3(8.5, 0.0, 6.0), pylon.get(3).add(below), -1);
      give(StoreCatalog.FAB_500);
      stand("hints-1-aim-occupied", new Vec3(3.5, 0.0, 2.4), pylon.get(3).add(below), 3);
      stand("hints-2-aim-free", new Vec3(2.6, 0.0, 3.0), pylon.get(4).add(below), 4);
      stand("hints-3-left-wing", new Vec3(8.5, 0.0, 6.0), pylon.get(3).add(below), -1);
      stand("hints-4-right-wing", new Vec3(-8.5, 0.0, 6.0), pylon.get(6).add(below), -1);
      give(StoreCatalog.PTB_800);
      stand("hints-5-drop-tank", new Vec3(0.0, 0.0, 14.0), new Vec3(0.0, 1.0, 0.0), -1);
      give(StoreCatalog.R_60M);
      stand("hints-6-r60", new Vec3(0.0, 0.0, 14.0), new Vec3(0.0, 1.0, 0.0), -1);
      give(StoreCatalog.KH_29L);
      stand("hints-7-kh29", new Vec3(0.0, 0.0, 14.0), new Vec3(0.0, 1.0, 0.0), -1);
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> s.getPlayerList().getPlayer(uuid).setGameMode(GameType.SURVIVAL));
         wait = ticks + 6;
      });
      stand("hints-8-green-envelope-target", new Vec3(4.8, 0.0, 1.85), StoreEnvelope.of(4, StoreCatalog.KH_29L).center().add(new Vec3(0.0, 0.0, 1.7)), 4);
      SCRIPT.add(
         mc -> {
            Su25Entity e = live();
            mc.gameRenderer.pick(1.0F);
            AircraftPicking.HintSelection selected = AircraftPicking.hintSelected();
            if (selected != null && selected.aircraft() == e && selected.hit().station() == 4) {
               net.minecraft.world.phys.Vec3 eye = mc.player.getEyePosition();
               net.minecraft.world.phys.Vec3 end = eye.add(mc.player.getViewVector(1.0F).scale(mc.player.getEntityReach()));
               AircraftHitboxes.Hit physical = AircraftHitboxes.cast(
                  e, e.assembly().binding().renderFrame(1.0).snapshot().bodies(), 1.0, ForgeGeometry.physics(eye), ForgeGeometry.physics(end), r -> true
               );
               if (physical != null) {
                  throw new IllegalStateException("green-only acceptance ray also hit physical aircraft: " + physical.region().id());
               } else {
                  net.minecraft.world.phys.Vec3 look = mc.player.getViewVector(1.0F);
                  int old = LoadoutService.aimedStation(e, eye.x, eye.y, eye.z, look.x, look.y, look.z);
                  if (old != -1) {
                     throw new IllegalStateException("green-only ray still lies within old pylon tolerance: " + old);
                  } else if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == e) {
                     mc.gameMode.interactAt(mc.player, e, hit, InteractionHand.MAIN_HAND);
                     wait = ticks + 20;
                  } else {
                     throw new IllegalStateException("no vanilla entity hit for the hint");
                  }
               }
            } else {
               throw new IllegalStateException("green envelope was not picked: " + mc.hitResult);
            }
         }
      );
      SCRIPT.add(
         mc -> {
            if (live().loadout().slot(4).type() == StoreCatalog.KH_29L && mc.player.getMainHandItem().isEmpty()) {
               System.out
                  .println(
                     "IVF SU25 HINTS PASS: green-only ray misses physical aircraft and old pylon tolerance; vanilla interaction packet installed station 5 and consumed one item"
                  );
               capture("hints-9-installed-from-green-envelope", mc);
               finish("PASS: Su-25 pylon hints and green-only installation through the vanilla interaction packet", mc);
            } else {
               throw new IllegalStateException("green click did not install the missile and consume its item");
            }
         }
      );
   }

   private static void expectHead(String what, double yaw, double pitch) {
      BikeHeadLook.Angles h = Su25Client.headView();
      if (!(Math.abs(h.yaw() - yaw) > 0.5) && !(Math.abs(h.pitch() - pitch) > 0.5)) {
         System.out
            .println(
               String.format(
                  Locale.ROOT, "IVF SU25 HEAD %s yaw %.2f pitch %.2f (state %.2f %.2f)", what, h.yaw(), h.pitch(), Su25Client.lookYaw, Su25Client.lookPitch
               )
            );
      } else {
         throw new IllegalStateException(
            what
               + ": the head is at "
               + h
               + ", expected "
               + yaw
               + " "
               + pitch
               + " (state "
               + Su25Client.lookYaw
               + " "
               + Su25Client.lookPitch
               + ", player "
               + Minecraft.getInstance().player.getYRot()
               + " "
               + Minecraft.getInstance().player.getXRot()
               + ", aircraft yaw "
               + live().getYRot()
               + ")"
         );
      }
   }

   private static void mouse(Minecraft mc, int n, double yaw, double pitch) {
      for (int i = 0; i < n; i++) {
         mc.player.turn(yaw, pitch);
      }
   }

   private static void headLimits() {
      SCRIPT.add(mc -> {
         view(mc, null, null);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         expectHead("ahead", 0.0, 0.0);
         capture("head-ahead", mc);
      });
      SCRIPT.add(mc -> {
         mouse(mc, 8, 400.0, 0.0);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         expectHead("right limit", 120.0, 0.0);
         capture("head-right-limit", mc);
         mouse(mc, 2, 400.0, 0.0);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         expectHead("right limit pushed on", 120.0, 0.0);
         if (Su25Client.lookYaw != 120.0F) {
            throw new IllegalStateException("the head state wound up past the stop: " + Su25Client.lookYaw);
         } else {
            mouse(mc, 1, -20.0, 0.0);
            wait = ticks + 1;
         }
      });
      SCRIPT.add(mc -> {
         if (Su25Client.lookYaw >= 120.0F) {
            throw new IllegalStateException("a stop with a dead zone");
         } else {
            wait = ticks + 20;
         }
      });
      SCRIPT.add(mc -> {
         mouse(mc, 16, -400.0, 0.0);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         expectHead("left limit", -120.0, 0.0);
         capture("head-left-limit", mc);
         Su25Client.lookPitch = 0.0F;
         Su25Client.lookYaw = 0.0F;
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         expectHead("ahead again", 0.0, 0.0);
         mouse(mc, 6, 0.0, -400.0);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         expectHead("up limit", 0.0, -60.0);
         capture("head-up-limit", mc);
         Su25Client.lookPitch = 0.0F;
         Su25Client.lookYaw = 0.0F;
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         mouse(mc, 6, 0.0, 400.0);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         expectHead("down limit", 0.0, 50.0);
         capture("head-down-limit", mc);
         Su25Client.lookPitch = 0.0F;
         Su25Client.lookYaw = 0.0F;
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         mouse(mc, 3, 0.0, -400.0);
         mouse(mc, 4, 400.0, 0.0);
         mouse(mc, 3, 0.0, -400.0);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         expectHead("back-up corner", 120.0, -30.0);
         capture("head-back-up-corner", mc);
         Su25Client.lookPitch = 0.0F;
         Su25Client.lookYaw = 0.0F;
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         mouse(mc, 2, 400.0, 0.0);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         expectHead("before the mouse stick", 120.0, 0.0);
         KeyMapping.click(Su25Client.MOUSE_STICK.getKey());
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         BikeHeadLook.Angles h = Su25Client.headView();
         if (!(h.yaw() <= 0.0) && !(h.yaw() >= 120.0)) {
            mouse(mc, 2, 400.0, 0.0);
            wait = ticks + 20;
         } else {
            throw new IllegalStateException("the head did not ease back: " + h);
         }
      });
      SCRIPT.add(mc -> {
         expectHead("mouse stick", 0.0, 0.0);
         if (Su25Client.virtualRoll() < 0.5) {
            throw new IllegalStateException("the mouse did not move the stick: " + Su25Client.virtualRoll());
         } else {
            KeyMapping.click(Su25Client.MOUSE_STICK.getKey());
            wait = ticks + 10;
         }
      });
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         mouse(mc, 2, 400.0, 0.0);
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> {
         mouse(mc, 1, 400.0, 0.0);
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> {
         if (Su25Client.lookYaw < 150.0F) {
            throw new IllegalStateException("third person is held on the cockpit's stops: " + Su25Client.lookYaw);
         } else {
            capture("head-third-person", mc);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wait = ticks + 20;
         }
      });
      SCRIPT.add(mc -> {
         expectHead("back in the cockpit", 120.0, 0.0);
         finish("PASS: Su-25 head stops, right 120, left -120, up -60, down 50, back-up corner 120/-30", mc);
      });
   }

   private static Su25Ejection ejection() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         Su25Ejection newest = null;

         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Ejection j && (newest == null || j.getId() > newest.getId())) {
               newest = j;
            }
         }

         return newest;
      }
   }

   private static void ejectRecord(Minecraft mc) {
      String run = ejectRun;
      UUID uuid = mc.player.getUUID();
      int t = ticks - ejectStart;
      IntegratedServer s = mc.getSingleplayerServer();
      s.execute(
         () -> {
            ServerPlayer p = s.getPlayerList().getPlayer(uuid);
            Su25Ejection newest = null;

            for (Su25Ejection e : s.overworld().getEntities((EntityTypeTest<net.minecraft.world.entity.Entity, Su25Ejection>)Su25Escape.EJECTION.get(), x -> true)) {
               if (e.flight() != null && (newest == null || e.getId() > newest.getId())) {
                  newest = e;
               }
            }

            if (newest != null) {
               K36Ejection f = newest.flight();
               EJECT_LOG.add(
                  String.format(
                     Locale.ROOT,
                     "%s %d %.2f %s %.2f %.2f %.2f %.2f %.2f %.1f %.1f %.1f %.2f %.2f %.2f %.2f",
                     run,
                     t,
                     f.time(),
                     f.phase(),
                     f.position().y(),
                     f.velocity().y(),
                     f.velocity().length(),
                     f.stretch(),
                     f.inflation(),
                     f.peakLoad(),
                     p == null ? -1.0F : p.getHealth(),
                     newest.load(),
                     f.velocity().x(),
                     f.velocity().z(),
                     f.trim().length(),
                     Su25EjectionBlackout.dark()
                  )
               );
               stats(run, newest, f);
            }

            if (p != null) {
               ejectHealth = Float.isNaN(ejectHealth) ? p.getHealth() : Math.min(ejectHealth, p.getHealth());
            }
         }
      );
      Su25Ejection j = ejection();
      Su25Entity a = live();
      if (j != null && a != null) {
         Su25FreeBody.Sample shown = j.shown(1.0);
         BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
         if (root != null && shown.phase() == 0) {
            Vec3 gap = shown.position().subtract(root.worldPoint(Su25Points.SEAT));
            Vec3 v = root.linearVelocity();
            EJECT_LOG.add(
               String.format(
                  Locale.ROOT,
                  "align %s %d %.3f m, %.3f m ahead (delay %.3f s, aircraft %.1f m/s)",
                  run,
                  t,
                  gap.length(),
                  v.length() > 1.0 ? gap.dot(v.normalized()) : 0.0,
                  j.delay(),
                  v.length()
               )
            );
         }
      }
   }

   private static void stats(String run, Su25Ejection e, K36Ejection f) {
      double[] st = EJECT_STATS.computeIfAbsent(run, k -> {
         double[] v = new double[10];
         Arrays.fill(v, Double.NaN);
         v[0] = v[1] = v[2] = 0.0;
         return v;
      });
      Vec3 at = f.position();
      if (Double.isNaN(st[3])) {
         st[3] = at.x();
         st[4] = at.y();
         st[5] = at.z();
         st[6] = at.y();
      }

      st[6] = Math.max(st[6], at.y());
      K36Ejection.Phase phase = f.phase();
      int i = phase == K36Ejection.Phase.RAILS
         ? 0
         : (phase == K36Ejection.Phase.SEAT ? 1 : (phase != K36Ejection.Phase.MAN && phase != K36Ejection.Phase.CANOPY ? -1 : 2));
      if (i >= 0) {
         st[i] = Math.max(st[i], (double)e.load());
      }

      if (Double.isNaN(st[7]) && f.inflation() >= 1.0) {
         st[7] = Math.hypot(at.x() - st[3], at.z() - st[5]);
         st[9] = f.time();
      }

      if (!Double.isNaN(st[9]) && Double.isNaN(st[8]) && f.time() >= st[9] + 3.0) {
         st[8] = -f.velocity().y();
      }
   }

   private static String statsText() {
      StringBuilder text = new StringBuilder();
      EJECT_STATS.forEach(
         (run, st) -> text.append(
            String.format(
               Locale.ROOT,
               "%s: rails %.1f g, seat %.1f g, opening %.1f g; apex %.1f m above the handles; %.0f m of drift to the full canopy at %.2f s; descent %.2f m/s%n",
               run,
               st[0],
               st[1],
               st[2],
               st[6] - st[4],
               st[7],
               st[9],
               st[8]
            )
         )
      );
      return text.toString();
   }

   private static void at(int t, Consumer<Minecraft> step) {
      SCRIPT.add(mc -> {
         if (ticks - ejectStart < t) {
            index--;
            wait = ticks + 1;
         } else {
            step.accept(mc);
         }
      });
   }

   private static void follow(Vec3 offset, Vec3 look) {
      Su25EjectionClient.watch = () -> {
         Su25Ejection j = ejection();
         if (j == null) {
            return null;
         } else {
            Vec3 feet = Su25Ejection.feet(j.shown(Minecraft.getInstance().getFrameTime()));
            return new Vec3[]{feet.add(offset), feet.add(look)};
         }
      };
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

   private static void ejectRun(String run, boolean flying) {
      SCRIPT.add(mc -> {
         ejectFlying = flying;
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerPlayer p = s.getPlayerList().getPlayer(uuid);
            p.setGameMode(GameType.SURVIVAL);
            ServerLevel level = s.overworld();
            Su25Entity e;
            if (flying) {
               e = Su25Entity.spawn(level, p.getX() + 20.0, p.getY() + 150.0, p.getZ() - 40.0, 0.0F);
               if (e == null) {
                  throw new IllegalStateException("Su-25 spawn failed");
               }

               aircraft = e.getUUID();
            } else {
               e = (Su25Entity)level.getEntity(aircraft);
            }

            if (!e.mount(p)) {
               throw new IllegalStateException("mount");
            } else {
               if (flying) {
                  e.assembly().launchLevel(new Vec3(0.0, 0.0, FLIGHT_SPEED));
               }
            }
         });
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         Su25Client.throttle = flying ? 0.8F : 0.0F;
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         if (flying) {
            alongside(new Vec3(11.0, 4.0, -4.0), new Vec3(0.0, 2.5, 2.0));
         } else {
            Su25Entity a = live();
            BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
            Vec3 from = root.worldPoint(new Vec3(10.0, 3.0, 1.0));
            Vec3 to = root.worldPoint(new Vec3(0.0, 3.5, 2.0));
            Su25EjectionClient.watch = () -> new Vec3[]{from, to};
         }

         KeyMapping.set(Su25EjectionClient.EJECT.getKey(), true);
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         Su25Ejection j = ejection();
         if (j != null && j.getId() > ejectSeen) {
            ejectSeen = j.getId();
            ejectStart = ticks;
            ejectRun = run;
            KeyMapping.set(Su25EjectionClient.EJECT.getKey(), false);
         } else {
            index--;
            wait = ticks + 1;
         }
      });
      at(5, mc -> capture(run + "-1-canopy", mc));
      at(11, mc -> capture(run + "-2-seat-rails", mc));
      at(15, mc -> capture(run + "-3-seat-out", mc));
      at(24, mc -> capture(run + "-4-seat-climb", mc));
      at(25, mc -> follow(new Vec3(16.0, -3.0, 10.0), new Vec3(0.0, 4.0, 0.0)));
      at(38, mc -> capture(run + "-5-lines-out", mc));
      at(50, mc -> capture(run + "-6-filling", mc));
      at(100, mc -> capture(run + "-7-canopy-open", mc));
      at(101, mc -> follow(new Vec3(3.2, 2.6, 2.4), new Vec3(0.0, 4.2, 0.0)));
      at(108, mc -> capture(run + "-8-lines-close", mc));
      at(109, mc -> follow(new Vec3(3.6, 1.4, 0.6), new Vec3(0.0, 1.6, 0.0)));
      at(112, mc -> capture(run + "-9-pilot", mc));
      at(113, mc -> follow(new Vec3(0.4, 1.6, 3.6), new Vec3(0.0, 1.7, 0.0)));
      at(115, mc -> capture(run + "-9-pilot-b", mc));
      at(116, mc -> follow(new Vec3(-7.0, -1.5, -6.0), new Vec3(0.0, 6.5, 0.0)));
      at(122, mc -> capture(run + "-10-from-below", mc));
      at(123, mc -> {
         Su25EjectionClient.watch = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.player.setXRot(-75.0F);
      });
      at(130, mc -> capture(run + "-11-view-up", mc));
      at(131, mc -> {
         mc.player.setXRot(10.0F);
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         follow(new Vec3(14.0, 1.0, 10.0), new Vec3(0.0, 3.0, 0.0));
      });
      SCRIPT.add(mc -> {
         Su25Ejection j = ejection();
         if (j != null && j.hasPassenger(mc.player)) {
            Vec3 feet = Su25Ejection.feet(j.shown(1.0));
            ejectLanding = feet;
            index--;
            wait = ticks + 1;
         } else {
            net.minecraft.world.phys.Vec3 p = mc.player.position();
            Vec3 land = new Vec3(p.x, p.y, p.z);
            Su25EjectionClient.watch = () -> new Vec3[]{land.add(new Vec3(9.0, 3.5, 7.0)), land.add(new Vec3(0.0, 1.0, 0.0))};
            wait = ticks + 6;
         }
      });
      SCRIPT.add(mc -> {
         capture(run + "-12-landed", mc);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> {
         capture(run + "-13-collapsed", mc);
         ejectRun = null;
         wait = ticks + 20;
      });
   }

   private static double[] flightSample() {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      return CompletableFuture.<double[]>supplyAsync(() -> {
         Su25Ejection newest = null;

         for (Su25Ejection e : s.overworld().getEntities((EntityTypeTest<net.minecraft.world.entity.Entity, Su25Ejection>)Su25Escape.EJECTION.get(), x -> true)) {
            if (e.flight() != null && (newest == null || e.getId() > newest.getId())) {
               newest = e;
            }
         }

         if (newest == null) {
            throw new IllegalStateException("no ejection on the server");
         } else {
            K36Ejection f = newest.flight();
            return new double[]{f.position().x(), f.position().y(), f.position().z(), f.time()};
         }
      }, s).join();
   }

   private static void blastRun() {
      String run = "blast";
      SCRIPT.add(mc -> {
         ejectFlying = true;
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerPlayer p = s.getPlayerList().getPlayer(uuid);
            Su25Entity e = Su25Entity.spawn(s.overworld(), p.getX() + 20.0, p.getY() + 150.0, p.getZ() - 40.0, 0.0F);
            if (e == null) {
               throw new IllegalStateException("Su-25 spawn failed");
            } else {
               aircraft = e.getUUID();
               if (!e.mount(p)) {
                  throw new IllegalStateException("mount");
               } else {
                  e.assembly().launchLevel(new Vec3(0.0, 0.0, 62.5));
               }
            }
         });
         Su25EjectionClient.watch = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Client.throttle = 1.0F;
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         mc.player.setXRot(5.0F);
         KeyMapping.set(Su25EjectionClient.EJECT.getKey(), true);
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         Su25Ejection j = ejection();
         if (j != null && j.getId() > ejectSeen) {
            ejectSeen = j.getId();
            ejectStart = ticks;
            ejectRun = run;
            KeyMapping.set(Su25EjectionClient.EJECT.getKey(), false);
         } else {
            index--;
            wait = ticks + 1;
         }
      });

      for (int t : new int[]{6, 8, 10, 13, 17, 22, 30, 40, 55, 70, 90, 110, 200, 255, 265, 275, 290}) {
         at(
            t,
            mc -> {
               capture(String.format(Locale.ROOT, "%s-blackout-%03d", run, t), mc);
               EJECT_LOG.add(
                  String.format(
                     Locale.ROOT,
                     "blackout %s %d dark %.2f active %s load %.1f",
                     run,
                     t,
                     Su25EjectionBlackout.dark(),
                     Su25EjectionBlackout.active(),
                     ejection() == null ? 0.0F : ejection().load()
                  )
               );
            }
         );
      }

      SCRIPT.add(mc -> {
         Su25Ejection j = ejection();
         if (j != null && j.phase() == K36Ejection.Phase.CANOPY && !(j.shown(1.0).deploy() < 1.99F) && !Su25EjectionBlackout.active()) {
            mc.player.setYRot(0.0F);
            mc.player.setXRot(10.0F);
            wait = ticks + 40;
         } else {
            index--;
            wait = ticks + 1;
         }
      });
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         follow(new Vec3(20.0, 2.0, 0.0), new Vec3(0.0, 5.5, 0.0));
         KeyMapping.set(mc.options.keyUp.getKey(), true);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         slipFrom = flightSample();
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         slipTo = flightSample();
         capture(run + "-14-front-risers", mc);
         follow(new Vec3(2.6, 1.0, 2.2), new Vec3(0.0, 1.9, 0.0));
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         capture(run + "-14b-hands", mc);
         KeyMapping.set(mc.options.keyUp.getKey(), false);
         double dt = slipTo[3] - slipFrom[3];
         slip = (slipTo[2] - slipFrom[2]) / dt;
         slipSink = (slipFrom[1] - slipTo[1]) / dt;
         double aside = (slipTo[0] - slipFrom[0]) / dt;
         EJECT_LOG.add(String.format(Locale.ROOT, "risers front: slip %.2f m/s forward, %.2f aside, sink %.2f m/s", slip, aside, slipSink));
         follow(new Vec3(20.0, 2.0, 0.0), new Vec3(0.0, 5.5, 0.0));
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> capture(run + "-14c-let-go", mc));
      SCRIPT.add(mc -> {
         follow(new Vec3(0.0, 2.0, -20.0), new Vec3(0.0, 5.5, 0.0));
         turnFrom = mc.player.getYRot();
         KeyMapping.set(mc.options.keyRight.getKey(), true);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         capture(run + "-15-right-risers", mc);
         turned = mc.player.getYRot() - turnFrom;
         KeyMapping.set(mc.options.keyRight.getKey(), false);
         EJECT_LOG.add(String.format(Locale.ROOT, "risers right: the view turned %.1f deg in 3 s", turned));
         follow(new Vec3(14.0, 1.0, 10.0), new Vec3(0.0, 3.0, 0.0));
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Su25Ejection j = ejection();
         if (j != null && j.hasPassenger(mc.player)) {
            index--;
            wait = ticks + 1;
         } else {
            net.minecraft.world.phys.Vec3 p = mc.player.position();
            Vec3 land = new Vec3(p.x, p.y, p.z);
            Su25EjectionClient.watch = () -> new Vec3[]{land.add(new Vec3(9.0, 3.5, 7.0)), land.add(new Vec3(0.0, 1.0, 0.0))};
            wait = ticks + 6;
         }
      });
      SCRIPT.add(mc -> {
         capture(run + "-16-landed", mc);
         ejectRun = null;
         wait = ticks + 20;
      });
   }

   private static List<? extends Su25Debris> debris(MinecraftServer s) {
      return s.overworld().getEntities((EntityTypeTest)Su25Escape.DEBRIS.get(), x -> true);
   }

   private static <T> T onServer(Function<MinecraftServer, T> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      return CompletableFuture.<T>supplyAsync(() -> job.apply(s), s).join();
   }

   private static Entity clientEntity(int id) {
      Minecraft mc = Minecraft.getInstance();
      return mc.level == null ? null : mc.level.getEntity(id);
   }

   private static void debrisSteps() {
      SCRIPT.add(mc -> {
         int[] rest = onServer(s -> debris(s).stream().mapToInt(Su25Debris::resting).toArray());
         if (rest.length < 2) {
            throw new IllegalStateException("the canopy and the seat are not both there: " + rest.length);
         } else if (Arrays.stream(rest).min().getAsInt() <= 620) {
            index--;
            wait = ticks + 20;
         } else {
            EJECT_LOG.add("debris: " + rest.length + " pieces still there, resting " + Arrays.toString(rest) + " ticks");
            int canopy = onServer(s -> debris(s).stream().filter(d -> d.kind() == Su25Debris.Kind.CANOPY).findFirst().orElseThrow().getId());
            Entity c = clientEntity(canopy);
            if (c == null) {
               throw new IllegalStateException("the client does not see the canopy");
            } else {
               Vec3 at = new Vec3(c.getX(), c.getY(), c.getZ());
               Su25EjectionClient.watch = () -> new Vec3[]{at.add(new Vec3(7.0, 4.0, 7.0)), at};
               wait = ticks + 6;
            }
         }
      });
      SCRIPT.add(
         mc -> {
            capture("debris-1-after-31s", mc);
            Su25EjectionClient.watch = null;
            EJECT_LOG.add(
               onServer(
                  s -> {
                     ServerLevel level = s.overworld();
                     Su25Debris seat = debris(s).stream().filter(dx -> dx.kind() == Su25Debris.Kind.SEAT).findFirst().orElseThrow();
                     CompoundTag tag = new CompoundTag();
                     if (!seat.save(tag)) {
                        throw new IllegalStateException("the seat is not saved with the world");
                     } else {
                        int rest = seat.resting();
                        net.minecraft.world.phys.Vec3 at = seat.position();
                        seat.discard();
                        Entity copy = EntityType.loadEntityRecursive(tag, level, x -> x);
                        if (!(copy instanceof Su25Debris d && level.addFreshEntity(copy))) {
                           throw new IllegalStateException("the seat did not come back from its save");
                        } else if (d.kind() == Su25Debris.Kind.SEAT && Math.abs(d.resting() - rest) <= 1 && !(d.position().distanceTo(at) > 0.001)) {
                           CompoundTag old = tag.copy();
                           old.remove("UUID");
                           old.putInt("Rest", 11995);
                           Entity aged = EntityType.loadEntityRecursive(old, level, x -> x);
                           if (aged != null && level.addFreshEntity(aged)) {
                              debrisAged = aged.getId();
                              return String.format(
                                 Locale.ROOT,
                                 "debris: the seat saved and reloaded, resting %d ticks at (%.2f %.2f %.2f)",
                                 d.resting(),
                                 d.position().x,
                                 d.position().y,
                                 d.position().z
                              );
                           } else {
                              throw new IllegalStateException("the aged copy");
                           }
                        } else {
                           throw new IllegalStateException("the reloaded seat differs: " + d.kind() + " " + d.resting() + " " + d.position());
                        }
                     }
                  }
               )
            );
            wait = ticks + 20;
         }
      );
      SCRIPT.add(mc -> {
         if (!onServer(s -> {
            Entity e = s.overworld().getEntity(debrisAged);
            return e == null || e.isRemoved();
         })) {
            throw new IllegalStateException("a piece at the ten-minute limit is still there");
         } else {
            EJECT_LOG.add("debris: a piece at the ten-minute limit is gone");
         }
      });

      for (Su25Debris.Kind kind : List.of(Su25Debris.Kind.CANOPY, Su25Debris.Kind.SEAT)) {
         SCRIPT.add(mc -> {
            UUID uuid = mc.player.getUUID();
            onServer(s -> {
               Su25Debris d = debris(s).stream().filter(xx -> xx.kind() == kind && !xx.isRemoved()).findFirst().orElseThrow();
               ServerPlayer p = s.getPlayerList().getPlayer(uuid);
               ServerLevel level = s.overworld();
               p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
               double x = d.getX() + 2.0;
               double z = d.getZ() + 0.5;
               p.teleportTo(x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z)), z);
               debrisTarget = d.getId();
               return null;
            });
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wait = ticks + 15;
         });

         for (int pass = 0; pass < 2; pass++) {
            boolean sneak = pass == 1;
            SCRIPT.add(mc -> {
               KeyMapping.set(mc.options.keyShift.getKey(), sneak);
               wait = ticks + 6;
            });
            SCRIPT.add(mc -> {
               Entity c = clientEntity(debrisTarget);
               if (c == null) {
                  throw new IllegalStateException("the client does not see the " + kind);
               } else {
                  net.minecraft.world.phys.Vec3 box = c.getBoundingBox().getCenter();
                  mc.player.lookAt(Anchor.EYES, box);
                  wait = ticks + 4;
               }
            });
            SCRIPT.add(mc -> {
               if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity().getId() == debrisTarget) {
                  if (sneak) {
                     capture("debris-2-aim-" + kind.name().toLowerCase(Locale.ROOT), mc);
                  }

                  mc.gameMode.attack(mc.player, hit.getEntity());
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  wait = ticks + 8;
               } else {
                  throw new IllegalStateException("the crosshair does not find the " + kind + ": " + mc.hitResult);
               }
            });
            SCRIPT.add(mc -> {
               boolean gone = onServer(s -> {
                  Entity e = s.overworld().getEntity(debrisTarget);
                  return e == null || e.isRemoved();
               });
               if (gone != sneak) {
                  throw new IllegalStateException(sneak ? "the sneaking wrench did not clear the " + kind : "a plain hit cleared the " + kind);
               } else {
                  if (sneak) {
                     KeyMapping.set(mc.options.keyShift.getKey(), false);
                     EJECT_LOG.add("debris: the " + kind + " cleared away by the sneaking wrench (a plain hit left it)");
                  }
               }
            });
         }
      }

      SCRIPT.add(mc -> {
         mc.player.setXRot(30.0F);
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         capture("debris-3-cleared", mc);
         if (onServer(s -> debris(s).size()) != 0) {
            throw new IllegalStateException("debris left");
         }
      });
   }

   private static void eject() {
      ejectRun("zero", false);
      debrisSteps();
      ejectRun("flight", true);
      blastRun();
      SCRIPT.add(
         mc -> {
            Su25EjectionClient.watch = null;
            StringBuilder text = new StringBuilder("run tick time phase y vy speed stretch inflation peakG health loadG vx vz trim dark\n");
            synchronized (EJECT_LOG) {
               for (String l : EJECT_LOG) {
                  text.append(l).append('\n');
               }
            }

            text.append(statsText());

            try {
               Files.createDirectories(output());
               Files.writeString(output().resolve("eject.txt"), text);
            } catch (IOException var6) {
               throw new RuntimeException(var6);
            }

            System.out.print("IVF SU25 EJECT STATS\n" + statsText());
            if (!(ejectHealth >= 20.0F)) {
               throw new IllegalStateException("the pilot was hurt: lowest health " + ejectHealth);
            } else if (Su25EjectionClient.posedArms == 0) {
               throw new IllegalStateException("the hanging pilot's arms were never raised");
            } else if (Su25EjectionBlackout.drawn == 0L) {
               throw new IllegalStateException("no blackout was drawn");
            } else if (!(slip >= 0.8) || !(slip <= 2.5)) {
               throw new IllegalStateException("the front risers' slip: " + slip);
            } else if (!(turned > 15.0)) {
               throw new IllegalStateException("the right risers did not turn the canopy right: " + turned);
            } else {
               finish(
                  String.format(
                     Locale.ROOT,
                     "PASS: Su-25 ejections, zero-zero, at %.0f and %.0f m/s; lowest health %.0f; arms raised in %d models; blackout in %d frames; front risers slip %.2f m/s (sink %.2f), right risers turn %.0f deg in 3 s; debris kept, saved, cleared",
                     FLIGHT_SPEED,
                     62.5,
                     ejectHealth,
                     Su25EjectionClient.posedArms,
                     Su25EjectionBlackout.drawn,
                     slip,
                     slipSink,
                     turned
                  ),
                  mc
               );
            }
         }
      );
   }

   private static void build() {
      if (EJECT) {
         eject();
      } else if (FLIGHT) {
         flight();
      } else if (STORE_HINTS) {
         storeHints();
      } else {
         SCRIPT.add(mc -> {
            view(mc, new Vec3(6.0, 3.0, 2.0), new Vec3(0.0, 1.0, 0.0));
            Su25Client.inspect = null;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wait = ticks + 1;
         });

         for (int i = 0; i < PARKED_TICKS; i++) {
            SCRIPT.add(mc -> {
               parked(mc);
               wait = ticks + 1;
            });
         }

         SCRIPT.add(mc -> {
            UUID uuid = mc.player.getUUID();
            server(s -> {
               Su25Entity e = (Su25Entity)s.overworld().getEntity(aircraft);
               if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
                  throw new IllegalStateException("mount");
               }
            });
            wait = ticks + 1;
         });
         SCRIPT.add(mc -> {
            parkedPhase = 1;
            wait = ticks + 1;
         });
         if (HEAD_LIMITS) {
            headLimits();
         } else {
            for (int i = 0; i < PARKED_TICKS; i++) {
               SCRIPT.add(mc -> {
                  parked(mc);
                  wait = ticks + 1;
               });
            }

            SCRIPT.add(mc -> {
               parkedPhase = 2;
               KeyTap.tap(Su25Client.ENGINES);
               wait = ticks + 1;
            });

            for (int i = 0; i < 2 * PARKED_TICKS; i++) {
               SCRIPT.add(mc -> {
                  parked(mc);
                  wait = ticks + 1;
               });
            }

            SCRIPT.add(mc -> {
               parkedPhase = 3;
               KeyMapping.set(Su25Client.BRAKES.getKey(), true);
               wait = ticks + 1;
            });

            for (int i = 0; i < 2 * PARKED_TICKS; i++) {
               SCRIPT.add(mc -> {
                  parked(mc);
                  wait = ticks + 1;
               });
            }

            SCRIPT.add(mc -> {
               KeyMapping.set(Su25Client.BRAKES.getKey(), false);
               report();
            });
            if (Boolean.getBoolean("ivf.su25ParkedOnly")) {
               SCRIPT.add(mc -> finish("PASS: parked record", mc));
            } else {
               SCRIPT.add(mc -> wait = ticks + 40);
               views("-centred");
               openViews("-centred");
               SCRIPT.add(mc -> {
                  view(mc, null, null);
                  hold(true);
                  wait = ticks + 40;
               });
               views("-deflected");
               openViews("-deflected");
               SCRIPT.add(mc -> {
                  hold(false);
                  wait = ticks + 30;
               });
               SCRIPT.add(mc -> {
                  EnumValue<IvfClientConfig.FlightMode> mode = IvfClientConfig.flightMode(false);
                  chosen = (IvfClientConfig.FlightMode)mode.get();
                  mode.set(IvfClientConfig.FlightMode.REALISTIC);
                  Su25Client.inspect = null;
                  mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                  wait = ticks + 30;
               });
               SCRIPT.add(mc -> capture("chase", mc));
               SCRIPT.add(mc -> {
                  mc.options.hideGui = false;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  KeyMapping.click(Su25Client.MOUSE_STICK.getKey());
                  wait = ticks + 3;
               });
               SCRIPT.add(
                  mc -> {
                     float before = mc.player.getYRot();

                     for (int ix = 0; ix < 20; ix++) {
                        mc.player.turn(12.0, 8.0);
                     }

                     if (mc.player.getYRot() != before) {
                        throw new IllegalStateException("the view turned with the mouse stick");
                     } else if (!(Math.abs(Su25Client.virtualRoll() - 0.5333333333333333) > 1.0E-6)
                        && !(Math.abs(Su25Client.virtualPitch() - 0.35555555555555557) > 1.0E-6)) {
                        wait = ticks + 20;
                     } else {
                        throw new IllegalStateException("mouse stick " + Su25Client.virtualRoll() + " " + Su25Client.virtualPitch());
                     }
                  }
               );
               SCRIPT.add(mc -> {
                  capture("hud-mouse-stick", mc);
                  if (Su25Client.stickRoll < 0.2F || Su25Client.stickPitch < 0.1F) {
                     throw new IllegalStateException("stick did not follow: " + Su25Client.stickRoll + " " + Su25Client.stickPitch);
                  }
               });
               SCRIPT.add(mc -> {
                  hold(false);
                  finish("PASS: Su-25 cockpit views, mouse stick " + Su25Client.stickRoll + " " + Su25Client.stickPitch, mc);
               });
            }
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
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > (EJECT ? 9000 : 6000)) {
               throw new IllegalStateException("Su-25 cockpit smoke timeout stage " + stage);
            }

            if (FLIGHT && stage == 3) {
               autopilot(mc);
            }

            if (FLIGHT && BREAK && recording) {
               gCapture(mc);
            }

            if (EJECT && stage == 3) {
               if (ejectFlying) {
                  autopilot(mc);
               }

               if (ejectRun != null) {
                  ejectRecord(mc);
               }
            }

            if (FLIGHT && recording) {
               IntegratedServer server = mc.getSingleplayerServer();
               int count = server.getTickCount();
               SERVER_TICKS.add(new double[]{System.nanoTime(), count, server.tickTimes[Math.floorMod(count - 1, 100)] / 1000000.0});
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 cockpit", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-cockpit-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(NORMAL_WORLD ? WorldPresets.NORMAL : WorldPresets.FLAT))
                        .createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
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
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, y + (FLIGHT ? 300.0 : 0.0), 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live() != null) {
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
      done = true;
      Su25Client.inspect = null;
      if (chosen != null) {
         IvfClientConfig.flightMode(false).set(chosen);
      }

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 COCKPIT " + result);
      mc.stop();
   }
}
