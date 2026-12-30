package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.ServerLoad;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleCatalog;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Path;
import java.text.ParseException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(
   modid = "ivf"
)
public final class ServerLoadGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-load");
   private static final boolean ENABLED = Boolean.getBoolean("ivf.loadScenario");
   private static final int JETS = Integer.getInteger("ivf.loadJets", 5);
   private static final int CARS = Integer.getInteger("ivf.loadCars", 10);
   private static final int BIKES = Integer.getInteger("ivf.loadBikes", 10);
   private static final double K = 4.0;
   private static final int AWAY = 6000;
   private static final int STRIP = 3400;
   private static final int SETTLE_TICKS = 100;
   private static final int STAND_TICKS = 600;
   private static final int FLIGHT_TICKS = 900;
   private static final int PROFILE_FROM = 300;
   private static final long TICK_NANOS = 50000000L;
   private static volatile boolean pacing;
   private static long tickStarted;
   private static long nextTick;
   private static Runnable current;
   private static ServerLoadGameTests.Profile profile;

   private ServerLoadGameTests() {
   }

   @SubscribeEvent
   public static void paceStart(ServerTickEvent event) {
      if (pacing && event.phase == Phase.START) {
         tickStarted = System.nanoTime();
         Runnable work = current;
         if (work != null) {
            work.run();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void paceEnd(ServerTickEvent event) {
      if (pacing && event.phase == Phase.END) {
         if (nextTick == 0L) {
            nextTick = tickStarted + 50000000L;
         }

         for (long wait = nextTick - System.nanoTime(); wait > 0L; wait = nextTick - System.nanoTime()) {
            LockSupport.parkNanos(wait);
         }

         nextTick += 50000000L;
         if (nextTick < System.nanoTime() - 200000000L) {
            nextTick = System.nanoTime();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-load-standing"
   )
   public static void loadStandingHumveesAndPitBikes(GameTestHelper h) {
      scenario(h, 0, CARS, BIKES);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-load-jets"
   )
   public static void loadSu25AtFullSpeed(GameTestHelper h) {
      scenario(h, JETS, 0, 0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-load-both"
   )
   public static void loadSu25AtFullSpeedWithStandingVehicles(GameTestHelper h) {
      scenario(h, JETS, CARS, BIKES);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20000,
      batch = "ivf-load-drive"
   )
   public static void loadDrivingKinds(GameTestHelper h) {
      if (!ENABLED) {
         h.succeed();
      } else {
         List<String> kinds = List.of(
            System.getProperty("ivf.loadDrive", "t72a,m939,humvee_5,ural4320,toyota,scout,merc230,quad,pitbike,fordmustang69").split(",")
         );
         int count = Integer.getInteger("ivf.loadDriveCount", 4);
         ServerLevel level = h.getLevel();
         VehicleWorld manager = VehicleWorld.get(level);
         BlockPos pad = VehicleTestTerrain.track(h, 210, 0, false, 70);
         VehicleTestTerrain.whenReady(
            h,
            () -> {
               boolean measure = VehicleWorld.MEASURE;
               VehicleWorld.MEASURE = true;
               ArrayList<Entity> vehicles = new ArrayList<>();
               ArrayList<ServerPlayer> drivers = new ArrayList<>();
               int[] kind = new int[]{-1};
               int[] tick = new int[]{0};
               long[] seq = new long[]{0L};
               double[][] standing = new double[][]{null};
               double[][] var10000 = new double[][]{null};
               nextTick = 0L;
               pacing = true;
               tickStarted = System.nanoTime();
               Runnable clear = () -> {
                  for (ServerPlayer d : drivers) {
                     d.stopRiding();
                  }

                  for (Entity v : vehicles) {
                     v.discard();
                  }

                  vehicles.clear();
                  drivers.clear();
               };
               current = () -> {
                  try {
                     if (kind[0] < 0 || tick[0] == 420) {
                        if (kind[0] >= 0) {
                           ServerLoad.Fleet fleet = VehicleWorld.fleet();
                           LOG.info(
                              "LOAD drive {} x{} ({} bodies): standing {} | driving {} ms per tick of {}",
                              new Object[]{
                                 kinds.get(kind[0]),
                                 vehicles.size(),
                                 fleet.bodies(),
                                 Arrays.toString(standing[0]),
                                 Arrays.toString(TickProfile.takeMeans()),
                                 Arrays.toString((Object[])TickProfile.PHASES)
                              }
                           );
                           clear.run();
                        }

                        kind[0]++;
                        tick[0] = 0;
                        if (kind[0] >= kinds.size()) {
                           current = null;
                           pacing = false;
                           nextTick = 0L;
                           VehicleWorld.MEASURE = measure;
                           VehicleTestTerrain.release();
                           h.succeed();
                           return;
                        }

                        String wanted = kinds.get(kind[0]).trim();
                        String model = null;
                        int slot = 0;

                        for (String part : wanted.split("[+]")) {
                           String name = part.contains("*") ? part.substring(0, part.indexOf(42)) : part;
                           int n = part.contains("*") ? Integer.parseInt(part.substring(part.indexOf(42) + 1)) : count;
                           model = IvfFleetApi.modelIds()
                              .stream()
                              .filter(id -> id.endsWith(":" + name) || VehicleCatalog.variant(id).map(v -> v.id().equals(name)).orElse(false))
                              .findFirst()
                              .orElse(IvfFleetApi.modelIds().stream().filter(id -> id.startsWith(name + ":")).findFirst().orElse(null));
                           if (model == null) {
                              LOG.warn("LOAD drive: no model {} among {}", name, IvfFleetApi.modelIds());
                           } else {
                              for (int i = 0; i < n; slot++) {
                                 Entity e = IvfFleetApi.spawn(
                                    level,
                                    model,
                                    null,
                                    null,
                                    pad.getX() + 0.5 + (slot % 2 == 0 ? -35 : 35),
                                    pad.getY() + 0.1,
                                    pad.getZ() + 25.5 + 70 * (slot / 2),
                                    0.0F,
                                    null
                                 );
                                 if (e == null) {
                                    LOG.warn("LOAD drive: {} not spawned", model);
                                 } else {
                                    FakePlayer driver = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ivf-load-" + slot));
                                    vehicles.add(e);
                                    drivers.add(driver);
                                    if (!IvfFleetApi.seatDriver(e, driver)) {
                                       LOG.warn("LOAD drive: no driver's seat in {}", model);
                                    }
                                 }

                                 i++;
                              }
                           }
                        }

                        LOG.info("LOAD drive: {} x{} placed ({})", new Object[]{wanted, vehicles.size(), model});
                     }

                     int t = (int)(tick[0]++);
                     if (t == 100) {
                        TickProfile.takeMeans();
                     }

                     if (t == 200) {
                        standing[0] = TickProfile.takeMeans();
                     }

                     if (t == 270) {
                        TickProfile.takeMeans();
                        String jfr = System.getProperty("ivf.loadJfr");
                        if (jfr != null) {
                           try {
                              profile = new ServerLoadGameTests.Profile(jfr.replace(".jfr", "") + "-" + kinds.get(kind[0]).trim() + ".jfr");
                           } catch (ParseException | IOException var25) {
                              LOG.error("no flight recording", var25);
                           }
                        }
                     }

                     if (t == 419 && profile != null) {
                        profile.stop();
                        profile = null;
                     }

                     boolean drive = t >= 200;

                     for (int i = 0; i < vehicles.size(); i++) {
                        Entity e = vehicles.get(i);
                        ServerPlayer d = drivers.get(i);
                        if (e instanceof Bmp2Entity b) {
                           b.control(
                              d,
                              new TrackedNetwork.Controls(
                                 b.getId(), (long)(seq[0]++), drive ? 0.6F : 0.0F, drive ? 0.5F : 0.0F, !drive, false, false, 0.0F, 0.0F, false
                              )
                           );
                        } else if (e instanceof HumveeEntity w) {
                           w.control(
                              d,
                              new VehicleNetwork.Controls(
                                 w.getId(), (long)(seq[0]++), drive ? 0.5F : 0.0F, drive ? 0.0F : 1.0F, drive ? 0.6F : 0.0F, false, false, false
                              )
                           );
                        }
                     }
                  } catch (RuntimeException var26) {
                     current = null;
                     pacing = false;
                     VehicleWorld.MEASURE = measure;
                     clear.run();
                     LOG.error("LOAD drive failed", var26);
                  }
               };
            }
         );
      }
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static double clamp(double v, double low, double high) {
      return Math.max(low, Math.min(high, v));
   }

   private static void scenario(GameTestHelper h, int jets, int cars, int bikes) {
      if (!ENABLED) {
         h.succeed();
      } else {
         ServerLevel level = h.getLevel();
         BlockPos lane = h.absolutePos(new BlockPos(6, 291, 6)).offset(6000, 0, 0);
         ArrayList<ChunkPos> laneChunks = new ArrayList<>();
         ArrayList<ChunkPos> forced = new ArrayList<>();
         if (jets > 0) {
            for (int cx = lane.getX() - 24 >> 4; cx <= lane.getX() + 24 >> 4; cx++) {
               for (int cz = lane.getZ() - 32 >> 4; cz <= lane.getZ() + 3400 >> 4; cz++) {
                  ChunkPos c = new ChunkPos(cx, cz);
                  laneChunks.add(c);
                  if (!level.getForcedChunks().contains(c.toLong())) {
                     level.setChunkForced(cx, cz, true);
                     forced.add(c);
                  }
               }
            }
         }

         BlockPos pad = cars <= 0 && bikes <= 0 ? null : VehicleTestTerrain.track(h, 40, 0, false, 16);
         Runnable start = () -> {
            if (pad != null) {
               VehicleTestTerrain.whenReady(h, () -> run(h, jets, cars, bikes, pad, lane, forced));
            } else {
               run(h, jets, cars, bikes, null, lane, forced);
            }
         };
         if (jets > 0) {
            VehicleTestTerrain.whenReady(h, level, laneChunks, lane.getY(), start);
         } else {
            start.run();
         }
      }
   }

   private static void run(GameTestHelper h, int jets, int cars, int bikes, BlockPos pad, BlockPos lane, List<ChunkPos> forced) {
      ServerLevel level = h.getLevel();
      VehicleWorld manager = VehicleWorld.get(level);
      ArrayList<Entity> parked = new ArrayList<>();
      ArrayList<ServerLoadGameTests.Jet> fleet = new ArrayList<>();
      boolean measure = VehicleWorld.MEASURE;

      try {
         VehicleWorld.MEASURE = true;
         int placed = 0;

         for (int i = 0; i < cars; i++) {
            HumveeEntity e = HumveeEntity.spawn(
               level,
               pad.getX() + 0.5 - 12.0 + 6 * (i % 5),
               pad.getY() + HumveeVariant.M1167.rootGround() + 0.1,
               pad.getZ() + 2 + 8 * (i / 5),
               0.0F,
               HumveeVariant.M1167,
               HumveeLivery.GREEN
            );
            if (e != null) {
               parked.add(e);
               placed++;
            }
         }

         for (int ix = 0; ix < bikes; ix++) {
            HumveeEntity e = HumveeEntity.spawn(
               level,
               pad.getX() + 0.5 - 12.0 + 6 * (ix % 5),
               pad.getY() + HumveeVariant.PITBIKE.rootGround() + 0.1,
               pad.getZ() + 20 + 4 * (ix / 5),
               0.0F,
               HumveeVariant.PITBIKE,
               HumveeLivery.GREEN
            );
            if (e != null) {
               parked.add(e);
               placed++;
            }
         }

         int low = Integer.getInteger("ivf.loadLow", 0);
         double baseY = lane.getY() + 30;
         if (low > 0) {
            int top = level.getMinBuildHeight();

            for (int z = lane.getZ(); z <= lane.getZ() + 3400; z += 8) {
               for (int dx = -16; dx <= 16; dx += 16) {
                  top = Math.max(top, level.getHeight(Types.MOTION_BLOCKING, lane.getX() + dx, z));
               }
            }

            baseY = top + low;
            LOG.info(
               "LOAD low pass: highest ground of the strip {} m, flying from {} m, {} m apart", new Object[]{top, baseY, Integer.getInteger("ivf.loadGap", 25)}
            );
         }

         for (int ixx = 0; ixx < jets; ixx++) {
            double y = baseY + Integer.getInteger("ivf.loadGap", 25) * ixx;
            Su25Entity e = Su25Entity.spawn(level, lane.getX() + 0.5, y, lane.getZ() + 0.5, 0.0F);
            if (e == null) {
               throw new GameTestAssertException("no Su-25 spawned");
            }

            Vec3 nose = manager.physics().state(e.assembly().fuselage()).rotation().rotate(Vec3.Z);
            e.assembly().launch(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(25.0));
            Player pilot = h.makeMockPlayer();
            h.assertTrue(e.mount(pilot), "the pilot takes the seat");
            fleet.add(new ServerLoadGameTests.Jet(e, pilot, manager.physics().state(e.assembly().fuselage()).position().y()));
         }

         LOG.info("LOAD scenario: {} Su-25, {} Humvees and pit bikes placed of {}; the server ticks every 50 ms", new Object[]{jets, placed, cars + bikes});
         nextTick = 0L;
         pacing = true;
         tickStarted = System.nanoTime();
         int total = jets > 0 ? 900 : 700;
         int[] tick = new int[]{0};
         current = () -> {
            try {
               if (tick[0] == 300 && System.getProperty("ivf.loadJfr") != null) {
                  try {
                     profile = new ServerLoadGameTests.Profile(System.getProperty("ivf.loadJfr"));
                  } catch (ParseException | IOException var13x) {
                     LOG.error("no flight recording", var13x);
                  }
               }

               if (tick[0] < total) {
                  for (ServerLoadGameTests.Jet jet : fleet) {
                     if (!jet.aircraft.isRemoved()) {
                        jet.fly(manager, tick[0]);
                     }
                  }

                  if (jets > 0 && tick[0] % 100 == 99) {
                     report(manager, fleet, lane, tick[0] + 1);
                  }

                  for (ServerLoadGameTests.Jet jetx : fleet) {
                     if (!jetx.aircraft.isRemoved()
                        && manager.physics().state(jetx.aircraft.assembly().fuselage()).position().z() > lane.getZ() + 3400 - 450) {
                        tick[0] = total - 1;
                     }
                  }

                  tick[0]++;
                  return;
               }

               current = null;
               report(manager, fleet, lane, tick[0]);
               LOG.info("LOAD scenario done after {} ticks: top airspeeds {} m/s", tick[0], fleet.stream().map(j -> f("%.0f", j.fastest)).toList());
               finish(level, parked, fleet, forced, measure);
               h.succeed();
            } catch (RuntimeException var14x) {
               current = null;
               LOG.error("LOAD scenario failed", var14x);
               finish(level, parked, fleet, forced, measure);
            }
         };
      } catch (RuntimeException var22) {
         finish(level, parked, fleet, forced, measure);
         throw var22;
      }
   }

   private static void report(VehicleWorld manager, List<ServerLoadGameTests.Jet> fleet, BlockPos lane, int tick) {
      StringBuilder text = new StringBuilder();

      for (ServerLoadGameTests.Jet jet : fleet) {
         if (jet.aircraft.isRemoved()) {
            text.append(" [gone]");
         } else {
            BodyState s = manager.physics().state(jet.aircraft.assembly().fuselage());
            text.append(
               f(
                  " [%.0f m/s h%+.0f x%+.0f z%.0f%s]",
                  4.0 * s.linearVelocity().length(),
                  s.position().y() - jet.height,
                  s.position().x() - lane.getX(),
                  s.position().z() - lane.getZ(),
                  jet.aircraft.wreckStage().destroyed() ? " wrecked" : ""
               )
            );
         }
      }

      LOG.info("LOAD tick {}: airspeed, height off the set one, sideways and forward distance{}", tick, text);
      if (TickProfile.ENABLED) {
         LOG.info(
            "LOAD tick {}: ms per tick of {} = {}", new Object[]{tick, Arrays.toString((Object[])TickProfile.PHASES), Arrays.toString(TickProfile.takeMeans())}
         );
      }
   }

   private static void finish(ServerLevel level, List<Entity> parked, List<ServerLoadGameTests.Jet> fleet, List<ChunkPos> forced, boolean measure) {
      pacing = false;
      nextTick = 0L;
      VehicleWorld.MEASURE = measure;
      if (profile != null) {
         profile.stop();
         profile = null;
      }

      for (ServerLoadGameTests.Jet jet : fleet) {
         jet.aircraft.discard();
      }

      for (Entity e : parked) {
         e.discard();
      }

      for (ChunkPos c : forced) {
         level.setChunkForced(c.x, c.z, false);
      }

      VehicleTestTerrain.release();
   }

   private static final class Jet {
      final Su25Entity aircraft;
      final Player pilot;
      final double height;
      long sequence = 1L;
      double lastPitch;
      double lastBank;
      double trim;
      double fastest;

      Jet(Su25Entity aircraft, Player pilot, double height) {
         this.aircraft = aircraft;
         this.pilot = pilot;
         this.height = height;
      }

      void fly(VehicleWorld manager, int tick) {
         BodyState s = manager.physics().state(this.aircraft.assembly().fuselage());
         double pitch = Math.toDegrees(Math.asin(ServerLoadGameTests.clamp(s.rotation().rotate(Vec3.Z).y(), -1.0, 1.0)));
         double bank = Math.toDegrees(Math.asin(ServerLoadGameTests.clamp(s.rotation().rotate(Vec3.X).y(), -1.0, 1.0)));
         double airspeed = 4.0 * s.linearVelocity().length();
         this.fastest = Math.max(this.fastest, airspeed);
         double schedule = ServerLoadGameTests.clamp(Math.pow(100.0 / Math.max(100.0, airspeed), 2.0), 0.08, 1.0);
         this.trim = ServerLoadGameTests.clamp(this.trim + 0.0015 * (this.height - s.position().y()), -6.0, 10.0);
         double wantPitch = ServerLoadGameTests.clamp(this.trim - 1.6 * s.linearVelocity().y() - 0.04 * (s.position().y() - this.height), -6.0, 12.0);
         float stick = (float)ServerLoadGameTests.clamp(schedule * (0.15 * (wantPitch - pitch) - 0.04 * (pitch - this.lastPitch) * 20.0), -1.0, 1.0);
         float roll = (float)ServerLoadGameTests.clamp(schedule * (-0.05 * bank - 0.02 * (bank - this.lastBank) * 20.0), -1.0, 1.0);
         this.lastPitch = pitch;
         this.lastBank = bank;
         this.aircraft
            .control(
               this.pilot,
               new Su25Network.Controls(this.aircraft.getId(), this.sequence++, stick, roll, 0.0F, 1.0F, tick == 0, 0.0F, false, false, 0.0F, 0.0F)
            );
      }
   }

   private static final class Profile {
      private final Recording recording = new Recording(Configuration.getConfiguration("profile"));

      Profile(String file) throws IOException, ParseException {
         this.recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(1L));
         this.recording.enable("jdk.NativeMethodSample").withPeriod(Duration.ofMillis(1L));
         this.recording.setDestination(Path.of(file));
         this.recording.start();
      }

      void stop() {
         this.recording.stop();
         this.recording.close();
      }
   }
}
