package ivf.forge.test;

import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.loadout.LoadoutItems;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Su25GameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-su25");
   private static final int TICKS_PER_SECOND = 20;
   private static final double K = 4.0;
   private static final int AWAY = 6000;

   private Su25GameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-airbrake-ground"
   )
   public static void su25AirbrakesAtRestDoNotTearTheAircraftApart(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 2, 0.0F);
               h.assertTrue(e != null, "The parked Su-25 spawns");

               for (int station : new int[]{2, 3, 6, 7}) {
                  e.hang(station, Loadout.Slot.full(StoreCatalog.FAB_500));
               }

               VehicleWorld manager = VehicleWorld.get(h.getLevel());

               for (int i = 0; i < 200; i++) {
                  manager.tick();
                  e.tick();
               }

               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "The pilot takes the seat");

               for (int i = 0; i < 200; i++) {
                  boolean panels = i / 40 % 2 == 0;
                  float brakes = i < 40 ? 1.0F : i / 20 % 2;
                  e.control(pilot, new Su25Network.Controls(e.getId(), i + 1, 0.0F, 0.0F, 0.0F, 0.0F, false, 0.0F, panels, true, brakes, 0.0F));
                  manager.tick();
                  e.tick();
                  h.assertTrue(!e.wreckStage().destroyed(), "A ground control input does not wreck the aircraft at tick " + i);

                  for (Su25Part part : Su25Part.values()) {
                     h.assertTrue(!e.assembly().aircraft().airframe().broken(part), "The parked aircraft retains " + part + " at tick " + i);
                  }
               }

               h.assertTrue(e.assembly().gear().phase() == LandingGear.Phase.DOWN, "The landing gear stays down");
               LOG.info(
                  "SU25 ground airbrakes: 10 s of repeated panel and wheel-brake inputs, fuel and four FAB-500, all members attached, speed={}",
                  e.groundSpeed()
               );
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static BodyState airframe(VehicleWorld manager, Su25Entity e) {
      return manager.physics().state(e.assembly().fuselage());
   }

   private static double[] loads(Su25Entity e) {
      LandingGear gear = e.assembly().gear();
      double[] out = new double[3];

      for (int i = 0; i < 3; i++) {
         out[i] = gear.tyreLoad(gear.legs().get(i));
      }

      return out;
   }

   private static double bankDegrees(BodyState s) {
      return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.X).y()))));
   }

   private static Player crew(GameTestHelper h, Su25Entity e, int station, ItemStack held) {
      Player player = h.makeMockPlayer();
      player.getAbilities().instabuild = false;
      net.minecraft.world.phys.Vec3 p = e.stationPosition(station);
      player.setPos(p.x, p.y - 0.3 - player.getEyeHeight(), p.z - 3.0);
      player.setYRot(0.0F);
      player.setXRot(0.0F);
      player.setYHeadRot(0.0F);
      player.setItemInHand(InteractionHand.MAIN_HAND, held);
      return player;
   }

   private static double pitchDegrees(BodyState s) {
      return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.Z).y()))));
   }

   private static double headingDegrees(BodyState s) {
      Vec3 n = s.rotation().rotate(Vec3.Z);
      return Math.toDegrees(Math.atan2(n.x(), n.z()));
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-1"
   )
   public static void su25SpawnAndSeat(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 2, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               StringBuilder settle = new StringBuilder();

               for (int i = 0; i < 120; i++) {
                  manager.tick();
                  if (i % 10 == 9) {
                     BodyState s = airframe(manager, e);
                     settle.append(
                        f(
                           " %.1fs:v=(%.2f,%.2f,%.2f) w=(%.2f,%.2f,%.2f) y=%.3f",
                           (i + 1) / 20.0,
                           s.linearVelocity().x(),
                           s.linearVelocity().y(),
                           s.linearVelocity().z(),
                           s.angularVelocity().x(),
                           s.angularVelocity().y(),
                           s.angularVelocity().z(),
                           s.position().y() - p.getY()
                        )
                     );
                  }
               }

               LOG.info("SU25 settle:{}", settle);
               BodyState s = airframe(manager, e);
               LandingGear gear = e.assembly().gear();
               double weight = e.mass() * 9.80665;
               double sum = 0.0;
               StringBuilder loads = new StringBuilder();
               double[] tyres = loads(e);

               for (int ix = 0; ix < 3; ix++) {
                  sum += tyres[ix];
                  loads.append(f(" %.1fkN/%.3fm", tyres[ix] / 1000.0, gear.legs().get(ix).stroke()));
               }

               double nose = tyres[2] / Math.max(1.0, sum);
               LOG.info(
                  "SU25 stance: mass={} pitch={} height={} heading={} loads(left,right,nose kN/stroke):{} sum/weight={} nose share={} speed={} terrainBodies={} clearAir={}",
                  new Object[]{
                     e.mass(),
                     f("%.2f", pitchDegrees(s)),
                     f("%.3f", s.position().y() - p.getY()),
                     f("%.2f", headingDegrees(s)),
                     loads,
                     f("%.3f", sum / weight),
                     f("%.3f", nose),
                     f("%.3f", s.linearVelocity().length()),
                     manager.terrainBodyCount(),
                     manager.clearAir(e)
                  }
               );
               h.assertTrue(gear.phase() == LandingGear.Phase.DOWN, "gear down and locked on the ground");
               h.assertTrue(Math.abs(headingDegrees(s)) < 1.0, "the nose looks where the entity looked (+z): " + headingDegrees(s));
               h.assertTrue(pitchDegrees(s) > 2.0 && pitchDegrees(s) < 7.0, "stands nose up on its three wheels as JUnit's stance (4.6 deg): " + pitchDegrees(s));
               h.assertTrue(Math.abs(sum / weight - 1.0) < 0.1, "the three wheels carry the weight: " + sum / weight);
               h.assertTrue(nose > 0.05 && nose < 0.2, "the nose wheel's share: " + nose);
               h.assertTrue(s.linearVelocity().length() < 0.1, "at rest: " + s.linearVelocity().length());
               h.assertTrue(!manager.clearAir(e) && manager.terrainBodyCount() > 0, "on the ground: terrain prepared, no clear air");
               double empty = e.mass();
               StoreType fab = StoreCatalog.FAB_500;

               for (int station : new int[]{3, 6}) {
                  Player crew = crew(h, e, station, new ItemStack(LoadoutItems.item(fab)));
                  InteractionResult result = e.interact(crew, InteractionHand.MAIN_HAND);
                  h.assertTrue(
                     result == InteractionResult.CONSUME && e.loadout().slot(station).type() == fab, "FAB-500 hung on station " + (station + 1) + ": " + result
                  );
                  h.assertTrue(crew.getMainHandItem().isEmpty(), "the store left the crewman's hand");
               }

               for (int ix = 0; ix < 80; ix++) {
                  manager.tick();
               }

               BodyState loaded = airframe(manager, e);
               double[] tyresLoaded = loads(e);
               double sumLoaded = tyresLoaded[0] + tyresLoaded[1] + tyresLoaded[2];
               LOG.info(
                  "SU25 stores hung: mass {} -> {} kg; loads(left,right,nose) {} {} {} kN, nose share {}, pitch {}, bank {}",
                  new Object[]{
                     f("%.0f", empty),
                     f("%.0f", e.mass()),
                     f("%.1f", tyresLoaded[0] / 1000.0),
                     f("%.1f", tyresLoaded[1] / 1000.0),
                     f("%.1f", tyresLoaded[2] / 1000.0),
                     f("%.3f", tyresLoaded[2] / sumLoaded),
                     f("%.2f", pitchDegrees(loaded)),
                     f("%.2f", bankDegrees(loaded))
                  }
               );
               h.assertTrue(Math.abs(e.mass() - empty - 2.0 * fab.mass(1, 0.0)) < 1.0, "the aircraft carries both bombs' mass: " + (e.mass() - empty));
               h.assertTrue(Math.abs(sumLoaded / (e.mass() * 9.80665) - 1.0) < 0.1, "the wheels carry the bombs too: " + sumLoaded / (e.mass() * 9.80665));
               h.assertTrue(Math.abs(tyresLoaded[0] - tyresLoaded[1]) < 0.05 * sumLoaded, "symmetric: the main wheels share alike");
               Player crew = crew(h, e, 6, ItemStack.EMPTY);
               h.assertTrue(
                  e.interact(crew, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && e.loadout().slot(6).empty(), "the bomb comes off station 7"
               );
               h.assertTrue(crew.getInventory().contains(new ItemStack(LoadoutItems.item(fab))), "into the crewman's inventory");

               for (int ix = 0; ix < 80; ix++) {
                  manager.tick();
               }

               BodyState tilted = airframe(manager, e);
               double[] tyresTilted = loads(e);
               LOG.info(
                  "SU25 one bomb (station 4, left wing): loads(left,right,nose) {} {} {} kN, bank {} deg, speed {}",
                  new Object[]{
                     f("%.1f", tyresTilted[0] / 1000.0),
                     f("%.1f", tyresTilted[1] / 1000.0),
                     f("%.1f", tyresTilted[2] / 1000.0),
                     f("%.2f", bankDegrees(tilted)),
                     f("%.3f", tilted.linearVelocity().length())
                  }
               );
               h.assertTrue(
                  tyresTilted[0] > tyresTilted[1] * 1.05,
                  "the left main wheel carries the left-wing bomb's weight: " + tyresTilted[0] + " vs " + tyresTilted[1]
               );
               h.assertTrue(tilted.linearVelocity().length() < 0.1, "still at rest: " + tilted.linearVelocity().length());
               Player pilot = h.makeMockPlayer();
               Player other = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");
               h.assertTrue(pilot.getVehicle() == e && pilot.getUUID().equals(e.pilotId()), "the pilot is seated and in command");
               h.assertTrue(!e.mount(other) && other.getVehicle() == null, "a single seat");
               manager.tick();
               Vec3 seat = e.seatPoint(airframe(manager, e));
               double feet = pilot.getY() - seat.y();
               LOG.info(
                  "SU25 seat: point={} pilot=({},{},{}) feet below seat={}",
                  new Object[]{seat, f("%.2f", pilot.getX()), f("%.2f", pilot.getY()), f("%.2f", pilot.getZ()), f("%.3f", feet)}
               );
               h.assertTrue(
                  Math.abs(pilot.getX() - seat.x()) < 0.05 && Math.abs(pilot.getZ() - seat.z()) < 0.05 && Math.abs(feet - -0.67) < 0.05,
                  "the pilot sits at the seat"
               );
               pilot.stopRiding();
               manager.tick();
               h.assertTrue(e.pilotId() == null || pilot.getVehicle() == null, "the pilot leaves the seat");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-2"
   )
   public static void su25TaxiAndBrake(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 180, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() - 2, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);

               for (int i = 0; i < 40; i++) {
                  manager.tick();
               }

               Su25GameTests.Pilot pilot = new Su25GameTests.Pilot(e, h.makeMockPlayer());
               h.assertTrue(e.mount(pilot.player), "the pilot takes the seat");
               e.assembly().startEnginesForTest();
               BodyState start = airframe(manager, e);
               double heading0 = headingDegrees(start);
               double x0 = start.position().x();
               double z0 = start.position().z();
               if (TickProfile.ENABLED) {
                  TickProfile.takeMeans();
               }

               long nanos = 0L;
               int ticks = 0;
               double top = 0.0;
               double lateral = 0.0;
               double headingError = 0.0;
               StringBuilder trace = new StringBuilder();

               for (int i = 0; i < 200; i++) {
                  pilot.send(0.0F, 0.0F, 0.0F, 0.3F, i == 0, true, 0.0F);
                  long t = System.nanoTime();
                  manager.tick();
                  nanos += System.nanoTime() - t;
                  ticks++;
                  BodyState s = airframe(manager, e);
                  top = Math.max(top, s.linearVelocity().length());
                  lateral = Math.max(lateral, Math.abs(s.position().x() - x0));
                  headingError = Math.max(headingError, Math.abs(headingDegrees(s) - heading0));
                  if (i % 20 == 19) {
                     trace.append(
                        f(
                           " %ds:z=%.1f x=%.2f hdg=%.2f v=%.2f",
                           (i + 1) / 20,
                           s.position().z() - z0,
                           s.position().x() - x0,
                           headingDegrees(s) - heading0,
                           s.linearVelocity().length()
                        )
                     );
                  }

                  h.assertTrue(!manager.clearAir(e), "never clear air on the runway");
               }

               double[] phases = TickProfile.ENABLED ? TickProfile.takeMeans() : null;
               double taxiLateral = lateral;
               double taxiHeading = headingError;
               BodyState rolled = airframe(manager, e);
               double run = rolled.position().z() - z0;
               double speed = rolled.linearVelocity().length();
               int terrainBodies = manager.terrainBodyCount();
               int stopTicks = -1;
               double brakeFrom = rolled.position().z();

               for (int i = 0; i < 300; i++) {
                  pilot.send(0.0F, 0.0F, 0.0F, 0.0F, false, true, 1.0F);
                  manager.tick();
                  BodyState s = airframe(manager, e);
                  lateral = Math.max(lateral, Math.abs(s.position().x() - x0));
                  headingError = Math.max(headingError, Math.abs(headingDegrees(s) - heading0));
                  if (i % 20 == 19) {
                     trace.append(
                        f(
                           " brake %ds:z=%.1f x=%.2f hdg=%.2f v=%.2f",
                           (i + 1) / 20,
                           s.position().z() - z0,
                           s.position().x() - x0,
                           headingDegrees(s) - heading0,
                           s.linearVelocity().length()
                        )
                     );
                  }

                  if (s.linearVelocity().length() < 0.2) {
                     stopTicks = i + 1;
                     break;
                  }
               }

               BodyState end = airframe(manager, e);
               double stopDistance = end.position().z() - brakeFrom;
               double stopSeconds = stopTicks / 20.0;
               LOG.info("SU25 taxi trace:{}", trace);
               LOG.info(
                  "SU25 taxi: run={}m in 10s top={}m/s at release={}m/s lateral={}m (taxi {}) headingError={}deg (taxi {}) pitch={} | brakes: stop in {}s over {}m (mean {}m/s2) | tick {}ms, terrain bodies {}, phases {} {}",
                  new Object[]{
                     f("%.1f", run),
                     f("%.2f", top),
                     f("%.2f", speed),
                     f("%.2f", lateral),
                     f("%.2f", taxiLateral),
                     f("%.2f", headingError),
                     f("%.2f", taxiHeading),
                     f("%.2f", pitchDegrees(end)),
                     f("%.2f", stopSeconds),
                     f("%.1f", stopDistance),
                     f("%.2f", stopTicks > 0 ? speed / stopSeconds : 0.0),
                     f("%.3f", nanos / 1000000.0 / Math.max(1, ticks)),
                     terrainBodies,
                     Arrays.toString((Object[])TickProfile.PHASES),
                     phases == null ? "(no -Divf.tickProfile)" : Arrays.toString(phases)
                  }
               );
               h.assertTrue(run > 15.0, "taxis forward on 30% throttle: " + run);
               h.assertTrue(
                  lateral < 2.0 && headingError < 3.0, "rolls straight with the pedals centred: lateral " + lateral + " m, heading " + headingError + " deg"
               );
               h.assertTrue(stopTicks > 0, "stops on the wheel brakes");
               h.assertTrue(speed / stopSeconds < 6.0, "no faster than the tyres' grip allows: " + speed / stopSeconds);
               h.assertTrue(terrainBodies > 0, "the runway's blocks are prepared under the rolling aircraft");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-3"
   )
   public static void su25GearInFlightClearAir(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6)).offset(6000, 0, 0);
      ArrayList<ChunkPos> chunks = new ArrayList<>();
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int cx = p.getX() - 24 >> 4; cx <= p.getX() + 24 >> 4; cx++) {
         for (int cz = p.getZ() - 32 >> 4; cz <= p.getZ() + 1800 >> 4; cz++) {
            ChunkPos c = new ChunkPos(cx, cz);
            chunks.add(c);
            if (!level.getForcedChunks().contains(c.toLong())) {
               level.setChunkForced(cx, cz, true);
               forced.add(c);
            }
         }
      }

      VehicleTestTerrain.whenReady(
         h,
         level,
         chunks,
         p.getY(),
         () -> {
            Su25Entity e = null;

            try {
               double launchY = p.getY() + 30;
               e = Su25Entity.spawn(level, p.getX() + 0.5, launchY, p.getZ() + 0.5, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               Vec3 nose = airframe(manager, e).rotation().rotate(Vec3.Z);
               Vec3 level0 = new Vec3(nose.x(), 0.0, nose.z()).normalized();
               e.assembly().launch(level0.multiply(25.0));
               Su25GameTests.Pilot pilot = new Su25GameTests.Pilot(e, h.makeMockPlayer());
               h.assertTrue(e.mount(pilot.player), "the pilot takes the seat");
               if (TickProfile.ENABLED) {
                  TickProfile.takeMeans();
               }

               LandingGear gear = e.assembly().gear();
               int clear = 0;
               int ticks = 0;
               int upTick = -1;
               int downTick = -1;
               int commandDown = -1;
               int maxTerrain = 0;
               long nanos = 0L;
               double minHeight = Double.MAX_VALUE;
               double minSpeed = Double.MAX_VALUE;
               double maxSpeed = 0.0;
               double[] phases = null;
               double lastPitch = pitchDegrees(airframe(manager, e));
               double lastBank = 0.0;
               double height0 = airframe(manager, e).position().y();

               for (int i = 0; i < 320; i++) {
                  boolean down = upTick >= 0;
                  if (down && commandDown < 0) {
                     commandDown = i;
                  }

                  BodyState now = airframe(manager, e);
                  double pitch = pitchDegrees(now);
                  double bank = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, now.rotation().rotate(Vec3.X).y()))));
                  double wantPitch = Math.max(-5.0, Math.min(12.0, 4.0 - 1.6 * now.linearVelocity().y() - 0.05 * (now.position().y() - height0)));
                  float stick = (float)Math.max(-1.0, Math.min(1.0, 0.15 * (wantPitch - pitch) - 0.04 * (pitch - lastPitch) * 20.0));
                  float roll = (float)Math.max(-1.0, Math.min(1.0, -0.05 * bank - 0.02 * (bank - lastBank) * 20.0));
                  lastPitch = pitch;
                  lastBank = bank;
                  float throttle = (float)Math.max(0.0, Math.min(1.0, 0.5 + 0.1 * (100.0 - 4.0 * now.linearVelocity().length())));
                  pilot.send(stick, roll, 0.0F, throttle, i == 0, down, 0.0F);
                  long t = System.nanoTime();
                  manager.tick();
                  nanos += System.nanoTime() - t;
                  ticks++;
                  if (e.isRemoved()) {
                     throw new GameTestAssertException("the aircraft was removed at tick " + i + ": " + e.getRemovalReason() + " at " + e.position());
                  }

                  BodyState s = airframe(manager, e);
                  if (manager.clearAir(e)) {
                     clear++;
                  }

                  if (i >= 2) {
                     maxTerrain = Math.max(maxTerrain, manager.terrainBodyCount());
                  }

                  minHeight = Math.min(minHeight, s.position().y() - p.getY());
                  double v = s.linearVelocity().length();
                  minSpeed = Math.min(minSpeed, v);
                  maxSpeed = Math.max(maxSpeed, v);
                  if (i % 20 == 19) {
                     LOG.info(
                        "SU25 flight {}",
                        f(
                           " %.1fs:h=%.1f v=%.1f vy=%.1f pitch=%.1f bank=%.1f clear=%s terrain=%d gear=%s/%.2f",
                           (i + 1) / 20.0,
                           s.position().y() - p.getY(),
                           v,
                           s.linearVelocity().y(),
                           pitchDegrees(s),
                           Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.X).y())))),
                           manager.clearAir(e),
                           manager.terrainBodyCount(),
                           gear.phase(),
                           gear.progress()
                        )
                     );
                  }

                  if (upTick < 0 && gear.phase() == LandingGear.Phase.UP) {
                     upTick = i + 1;
                     if (TickProfile.ENABLED) {
                        phases = TickProfile.takeMeans();
                     }
                  }

                  if (commandDown >= 0 && gear.phase() == LandingGear.Phase.DOWN) {
                     downTick = i + 1;
                     break;
                  }
               }

               double[] downPhases = TickProfile.ENABLED ? TickProfile.takeMeans() : null;
               BodyState sx = airframe(manager, e);
               LOG.info(
                  "SU25 flight: gear up in {}s, down in {}s after the command; clear air {}/{} ticks; terrain bodies max {}; height above the road {}..{}m, speed {}..{}m/s, pitch {}; tick {}ms; phases {} up {} down {}",
                  new Object[]{
                     f("%.2f", upTick / 20.0),
                     f("%.2f", downTick < 0 ? -1.0 : (downTick - commandDown) / 20.0),
                     clear,
                     ticks,
                     maxTerrain,
                     f("%.1f", minHeight),
                     f("%.1f", sx.position().y() - p.getY()),
                     f("%.1f", minSpeed),
                     f("%.1f", maxSpeed),
                     f("%.1f", pitchDegrees(sx)),
                     f("%.3f", nanos / 1000000.0 / Math.max(1, ticks)),
                     Arrays.toString((Object[])TickProfile.PHASES),
                     phases == null ? "(no -Divf.tickProfile)" : Arrays.toString(phases),
                     downPhases == null ? "" : Arrays.toString(downPhases)
                  }
               );
               h.assertTrue(upTick > 0 && upTick <= 140, "the gear retracts in flight within 7 s (unlock 0.25 s + travel 5 s): " + upTick);
               h.assertTrue(
                  downTick > 0 && downTick - commandDown <= 200,
                  "and comes down and locks within 10 s (7.55 .. 9.15 s measured at 103 m/s; the last degree to the lock takes 2 .. 4 s, JUnit 5.75 s at 100 m/s - an open question): "
                     + (downTick - commandDown)
               );
               h.assertTrue(clear >= ticks - 2, "flies in clear air (the first tick may still prepare): " + clear + "/" + ticks);
               h.assertTrue(maxTerrain == 0, "no block is prepared under an aircraft in clear air: " + maxTerrain);
               h.assertTrue(minHeight > -150.0, "still flying when the test ends: " + minHeight);
               h.succeed();
            } catch (RuntimeException var55) {
               if (!(var55 instanceof GameTestAssertException)) {
                  LOG.error("SU25 flight failed", var55);
               }

               throw var55;
            } finally {
               if (e != null) {
                  e.discard();
               }

               for (ChunkPos cxx : forced) {
                  level.setChunkForced(cxx.x, cxx.z, false);
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-4"
   )
   public static void su25ReleaseInFlight(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6)).offset(6000, 0, 0);
      ArrayList<ChunkPos> chunks = new ArrayList<>();
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int cx = p.getX() - 24 >> 4; cx <= p.getX() + 24 >> 4; cx++) {
         for (int cz = p.getZ() - 32 >> 4; cz <= p.getZ() + 1000 >> 4; cz++) {
            ChunkPos c = new ChunkPos(cx, cz);
            chunks.add(c);
            if (!level.getForcedChunks().contains(c.toLong())) {
               level.setChunkForced(cx, cz, true);
               forced.add(c);
            }
         }
      }

      VehicleTestTerrain.whenReady(
         h,
         level,
         chunks,
         p.getY(),
         () -> {
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY() + 60, p.getZ() + 0.5, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               } else {
                  VehicleWorld manager = VehicleWorld.get(level);
                  StoreType fab = StoreCatalog.FAB_250;

                  for (int station : new int[]{2, 7}) {
                     e.hang(station, Loadout.Slot.full(fab));
                  }

                  Vec3 nose = airframe(manager, e).rotation().rotate(Vec3.Z);
                  e.assembly().launch(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(25.0));
                  Su25GameTests.Pilot pilot = new Su25GameTests.Pilot(e, h.makeMockPlayer());
                  h.assertTrue(e.mount(pilot.player), "the pilot takes the seat");
                  double before = 0.0;
                  double after = 0.0;
                  double height0 = airframe(manager, e).position().y();
                  double lastPitch = pitchDegrees(airframe(manager, e));
                  double lastBank = 0.0;
                  double bankAfter = 0.0;
                  int released = -1;
                  int landed = -1;

                  for (int i = 0; i < 240; i++) {
                     BodyState now = airframe(manager, e);
                     double pitch = pitchDegrees(now);
                     double bank = bankDegrees(now);
                     double wantPitch = Math.max(-5.0, Math.min(12.0, 4.0 - 1.6 * now.linearVelocity().y() - 0.05 * (now.position().y() - height0)));
                     float stick = (float)Math.max(-1.0, Math.min(1.0, 0.15 * (wantPitch - pitch) - 0.04 * (pitch - lastPitch) * 20.0));
                     float roll = (float)Math.max(-1.0, Math.min(1.0, -0.05 * bank - 0.02 * (bank - lastBank) * 20.0));
                     lastPitch = pitch;
                     lastBank = bank;
                     float throttle = (float)Math.max(0.0, Math.min(1.0, 0.5 + 0.1 * (100.0 - 4.0 * now.linearVelocity().length())));
                     boolean release = i == 40;
                     if (release) {
                        before = e.mass();
                     }

                     e.control(
                        pilot.player,
                        new Su25Network.Controls(
                           e.getId(), pilot.sequence++, stick, roll, 0.0F, throttle, i == 0, 0.0F, false, false, 0.0F, 0.0F, release, false
                        )
                     );
                     if (release) {
                        after = e.mass();
                        released = i;
                        h.assertTrue(e.assembly().droppedCount() == 2, "both bombs left together: " + e.assembly().droppedCount());
                     }

                     manager.tick();
                     if (e.isRemoved()) {
                        throw new GameTestAssertException("the aircraft was removed at tick " + i);
                     }

                     if (released >= 0 && i < released + 20) {
                        bankAfter = Math.max(bankAfter, Math.abs(bankDegrees(airframe(manager, e))));
                     }

                     if (released >= 0 && e.assembly().droppedCount() == 0) {
                        landed = i + 1;
                        break;
                     }
                  }

                  LOG.info(
                     "SU25 release: mass {} -> {} kg, bank within 1 s after {} deg, both bombs on the ground {} s after release, impacts {}",
                     new Object[]{
                        f("%.0f", before),
                        f("%.0f", after),
                        f("%.2f", bankAfter),
                        f("%.2f", landed < 0 ? -1.0 : (landed - released) / 20.0),
                        e.assembly().impacts()
                     }
                  );
                  h.assertTrue(Math.abs(before - after - 2.0 * fab.mass(1, 0.0)) < 1.0, "lighter by both bombs: " + (before - after));
                  h.assertTrue(e.loadout().slot(2).empty() && e.loadout().slot(7).empty(), "both stations empty");
                  h.assertTrue(bankAfter < 5.0, "no roll from a symmetric release: " + bankAfter);
                  h.assertTrue(landed > 0 && e.assembly().impacts() == 2, "both bombs hit the ground and are gone: impacts " + e.assembly().impacts());
                  h.succeed();
               }
            } catch (RuntimeException var40) {
               if (!(var40 instanceof GameTestAssertException)) {
                  LOG.error("SU25 release failed", var40);
               }

               throw var40;
            } finally {
               if (e != null) {
                  e.discard();
               }

               for (ChunkPos cxx : forced) {
                  level.setChunkForced(cxx.x, cxx.z, false);
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-su25-presses"
   )
   public static void su25ReleasePressesArePaced(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6)).offset(6000, 0, 0);
      ArrayList<ChunkPos> chunks = new ArrayList<>();
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int cx = p.getX() - 24 >> 4; cx <= p.getX() + 24 >> 4; cx++) {
         for (int cz = p.getZ() - 32 >> 4; cz <= p.getZ() + 400 >> 4; cz++) {
            ChunkPos c = new ChunkPos(cx, cz);
            chunks.add(c);
            if (!level.getForcedChunks().contains(c.toLong())) {
               level.setChunkForced(cx, cz, true);
               forced.add(c);
            }
         }
      }

      VehicleTestTerrain.whenReady(
         h,
         level,
         chunks,
         p.getY(),
         () -> {
            Su25Entity[] e = new Su25Entity[1];
            ArrayList<Integer> pairs = new ArrayList<>();
            Runnable cleanup = () -> {
               if (e[0] != null) {
                  e[0].discard();
               }

               for (ChunkPos cxx : forced) {
                  level.setChunkForced(cxx.x, cxx.z, false);
               }
            };

            try {
               e[0] = Su25Entity.spawn(level, p.getX() + 0.5, p.getY() + 60, p.getZ() + 0.5, 0.0F);
               if (e[0] == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               StoreType fab = StoreCatalog.FAB_250;

               for (int i = 0; i < 5 && pairs.size() < 3; i++) {
                  if (e[0].loadout().variant().accepts(i, fab) && e[0].loadout().variant().accepts(9 - i, fab)) {
                     pairs.add(i);
                  }
               }

               h.assertTrue(pairs.size() >= 2, "two pairs of stations take the FAB-250: " + pairs);

               for (int ix : pairs) {
                  e[0].hang(ix, Loadout.Slot.full(fab));
                  e[0].hang(9 - ix, Loadout.Slot.full(fab));
               }

               Vec3 nose = airframe(manager, e[0]).rotation().rotate(Vec3.Z);
               e[0].assembly().launch(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(25.0));
               Su25GameTests.Pilot pilot = new Su25GameTests.Pilot(e[0], h.makeMockPlayer());
               h.assertTrue(e[0].mount(pilot.player), "the pilot takes the seat");

               for (int ix = 0; ix < 20; ix++) {
                  e[0]
                     .control(
                        pilot.player,
                        new Su25Network.Controls(
                           e[0].getId(), pilot.sequence++, 0.0F, 0.0F, 0.0F, 0.8F, ix == 0, 0.0F, false, false, 0.0F, 0.0F, false, false
                        )
                     );
                  manager.tick();
               }

               for (int n = 0; n < 5; n++) {
                  e[0]
                     .control(
                        pilot.player,
                        new Su25Network.Controls(e[0].getId(), pilot.sequence++, 0.0F, 0.0F, 0.0F, 0.8F, false, 0.0F, false, false, 0.0F, 0.0F, true, false)
                     );
               }

               h.assertTrue(gone(e[0], pairs.get(0)), "the first press lets the outer pair go");

               for (int k = 1; k < pairs.size(); k++) {
                  h.assertTrue(full(e[0], pairs.get(k)), "the other presses of the same tick let nothing go: pair " + pairs.get(k));
               }
            } catch (RuntimeException var12) {
               cleanup.run();
               throw var12;
            }

            h.runAfterDelay(8L, () -> {
               try {
                  Su25Entity a = e[0];
                  h.assertTrue(gone(a, pairs.get(1)), "the press that waited lets the next pair go");
                  if (pairs.size() > 2) {
                     h.assertTrue(full(a, pairs.get(2)), "the rest were dropped: the inner pair still hangs");
                  }

                  h.succeed();
               } finally {
                  cleanup.run();
               }
            });
         }
      );
   }

   private static boolean gone(Su25Entity e, int i) {
      return e.loadout().slot(i).empty() && e.loadout().slot(9 - i).empty();
   }

   private static boolean full(Su25Entity e, int i) {
      return !e.loadout().slot(i).empty() && !e.loadout().slot(9 - i).empty();
   }

   private static final class Pilot {
      final Su25Entity aircraft;
      final Player player;
      long sequence = 1L;

      Pilot(Su25Entity aircraft, Player player) {
         this.aircraft = aircraft;
         this.player = player;
      }

      void send(float pitch, float roll, float pedals, float throttle, boolean engines, boolean gearDown, float brakes) {
         this.aircraft
            .control(
               this.player,
               new Su25Network.Controls(this.aircraft.getId(), this.sequence++, pitch, roll, pedals, throttle, engines, 0.0F, false, gearDown, brakes, 0.0F)
            );
      }
   }
}
