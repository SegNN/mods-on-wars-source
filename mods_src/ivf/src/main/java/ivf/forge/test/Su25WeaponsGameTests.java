package ivf.forge.test;

import ivf.aircraft.Su25Points;
import ivf.aircraft.stores.BombFuze;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreAerodynamics;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Terrain;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Su25WeaponsGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-su25");
   private static final int TICKS_PER_SECOND = 20;
   private static final double K = 4.0;
   private static final int AWAY = 6200;

   private Su25WeaponsGameTests() {
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static BodyState airframe(Su25Entity e) {
      return VehicleWorld.get(e.level()).physics().state(e.assembly().fuselage());
   }

   private static double bankDegrees(BodyState s) {
      return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.X).y()))));
   }

   private static double pitchDegrees(BodyState s) {
      return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.Z).y()))));
   }

   private static Terrain terrain(ServerLevel level) {
      return (x, z) -> {
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);
         return level.hasChunk(bx >> 4, bz >> 4) ? level.getHeight(Types.MOTION_BLOCKING, bx, bz) : Double.NaN;
      };
   }

   private static Su25WeaponsGameTests.Pilot fly(GameTestHelper h, ServerLevel level, double x, double y, double z) {
      Su25Entity e = Su25Entity.spawn(level, x, y, z, 0.0F);
      if (e == null) {
         throw new GameTestAssertException("no Su-25 spawned at " + f("%.0f %.0f %.0f", x, y, z));
      } else {
         Vec3 nose = airframe(e).rotation().rotate(Vec3.Z);
         e.assembly().launch(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(25.0));
         Su25WeaponsGameTests.Pilot pilot = new Su25WeaponsGameTests.Pilot(e, h.makeMockPlayer());
         h.assertTrue(e.mount(pilot.player), "the pilot takes the seat");
         return pilot;
      }
   }

   private static Vec3 level(Vec3 v) {
      return new Vec3(v.x(), 0.0, v.z()).normalized();
   }

   private static StoreBallistics.Fall predict(Su25Entity e, int station) {
      BodyState root = airframe(e);
      StoreType type = e.loadout().slot(station).type();
      Vec3 centre = e.assembly().storeCentre(station);
      Vec3 v = root.pointVelocity(centre).add(root.rotation().rotate(new Vec3(0.0, -1.5, 0.0)));
      return StoreBallistics.fall(type, type.roundMass(), centre, v, StoreAerodynamics.isa(63.0), terrain((ServerLevel)e.level()), 30.0, 0.25);
   }

   private static Bmp2Entity parked(GameTestHelper h, ServerLevel level, Vec3 at) {
      Bmp2Entity b = Bmp2Entity.spawn(level, at.x(), at.y(), at.z(), 0.0F);
      h.assertTrue(b != null, "a BMP-2 at " + f("%.0f %.0f %.0f", at.x(), at.y(), at.z()));
      b.assembly().owner().physics().freeze(b.assembly().bodies());
      return b;
   }

   private static void bombRun(GameTestHelper h, String name, int height, int road, Consumer<double[]> check) {
      BlockPos p = VehicleTestTerrain.track(h, road, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;
            ArrayList<Bmp2Entity> vehicles = new ArrayList<>();

            try {
               Su25WeaponsGameTests.Pilot pilot = fly(h, level, p.getX() + 0.5, p.getY() + height, p.getZ() + 0.5);
               e = pilot.aircraft;
               VehicleWorld manager = VehicleWorld.get(level);
               StoreType fab = StoreCatalog.FAB_500;
               int station = 4;
               e.hang(station, Loadout.Slot.full(fab));
               e.weapons().select(fab);
               e.weapons().mode(ReleaseMode.SINGLE);
               e.weapons().fuze(BombFuze.Setting.INSTANT);

               for (int i = 0; i < 10; i++) {
                  pilot.hold(i == 0);
                  manager.tick();
               }

               StoreBallistics.Fall fall = predict(e, station);
               h.assertTrue(fall.lands(), "the sight finds the ground");
               Vec3 impact = fall.impact();
               Vec3 nose = level(airframe(e).rotation().rotate(Vec3.Z));
               Vec3 side = new Vec3(nose.z(), 0.0, -nose.x());
               h.assertTrue(
                  impact.z() > p.getZ() && impact.z() < p.getZ() + road - 50 && Math.abs(impact.x() - p.getX()) < 8.0,
                  "the impact on the road: " + impact
               );
               Bmp2Entity near = parked(h, level, new Vec3(impact.x(), p.getY(), impact.z()).add(side.multiply(7.0)));
               vehicles.add(near);
               Bmp2Entity far = parked(h, level, new Vec3(impact.x(), p.getY(), impact.z()).add(nose.multiply(45.0)));
               vehicles.add(far);
               float nearHull = near.hullHealth();
               float farHull = far.hullHealth();
               h.assertTrue(e.weapons().release() == 1, "the bomb goes");

               for (int i = 0; i < 200 && e.assembly().detonations() + e.assembly().duds() == 0; i++) {
                  pilot.hold(false);
                  manager.tick();
               }

               double[] r = new double[]{
                  nearHull - near.hullHealth(), farHull - far.hullHealth(), e.assembly().detonations(), e.assembly().duds(), fall.time()
               };
               LOG.info(
                  f(
                     "SU25 weapons test %s: FAB-500 from %d m, predicted fall %.2f s to (%.1f, %.1f, %.1f); detonations %d, duds %d; near BMP-2 lost %.0f of %.0f, far %.0f",
                     name,
                     height,
                     fall.time(),
                     impact.x(),
                     impact.y(),
                     impact.z(),
                     e.assembly().detonations(),
                     e.assembly().duds(),
                     r[0],
                     nearHull,
                     r[1]
                  )
               );
               check.accept(r);
               h.succeed();
            } catch (RuntimeException var27) {
               if (!(var27 instanceof GameTestAssertException)) {
                  LOG.error("SU25 weapons " + name + " failed", var27);
               }

               throw var27;
            } finally {
               if (e != null) {
                  e.discard();
               }

               for (Bmp2Entity v : vehicles) {
                  v.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-su25-weapons-1"
   )
   public static void su25Fab500HurtsNearNotFar(GameTestHelper h) {
      bombRun(h, "fab500", 50, 150, r -> {
         h.assertTrue(r[4] > 2.0, "the fall arms the fuze: " + r[4]);
         h.assertTrue(r[2] == 1.0 && r[3] == 0.0, "the bomb bursts: detonations " + r[2] + ", duds " + r[3]);
         h.assertTrue(r[0] > 20.0, "the BMP-2 beside the impact is hurt: " + r[0]);
         h.assertTrue(r[1] == 0.0, "the one 45 m on is not: " + r[1]);
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-su25-weapons-2"
   )
   public static void su25BombDroppedLowIsADud(GameTestHelper h) {
      bombRun(h, "dud", 9, 120, r -> {
         h.assertTrue(r[4] < 2.0, "the fall is shorter than the arming time: " + r[4]);
         h.assertTrue(r[3] == 1.0 && r[2] == 0.0, "a dud: detonations " + r[2] + ", duds " + r[3]);
         h.assertTrue(r[0] == 0.0 && r[1] == 0.0, "nothing hurt: " + r[0] + " " + r[1]);
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-su25-weapons-3"
   )
   public static void su25CannonBurstHitsATarget(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 60, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 4, 0.0F);
            if (e == null) {
               VehicleTestTerrain.release();
               throw new GameTestAssertException("no Su-25 spawned");
            } else {
               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");
               Bmp2Entity[] target = new Bmp2Entity[1];
               int[] rounds = new int[1];
               float[] hull = new float[1];
               Runnable cleanup = () -> {
                  e.discard();
                  if (target[0] != null) {
                     target[0].discard();
                  }

                  VehicleTestTerrain.release();
               };
               h.runAfterDelay(
                  30L,
                  () -> {
                     try {
                        BodyState root = airframe(e);
                        Vec3 muzzle = root.worldPoint(Su25Points.CANNON);
                        Vec3 axis = root.rotation().rotate(Su25Armament.GUN_AXIS);
                        Vec3 at = muzzle.add(axis.multiply(35.0));
                        target[0] = parked(h, level, new Vec3(at.x(), Math.max(p.getY() + 0.05, at.y() - 1.2), at.z()));
                        hull[0] = target[0].hullHealth();
                        rounds[0] = e.assembly().gun().rounds();
                        e.weapons().hold(true, false);
                     } catch (RuntimeException var12) {
                        cleanup.run();
                        throw var12;
                     }

                     h.runAfterDelay(
                        40L,
                        () -> {
                           e.weapons().hold(false, false);
                           h.runAfterDelay(
                              20L,
                              () -> {
                                 try {
                                    int fired = rounds[0] - e.assembly().gun().rounds();
                                    float lost = hull[0] - target[0].hullHealth();
                                    LOG.info(
                                       f(
                                          "SU25 weapons test: cannon burst of %d rounds (%d left, %d by the counter), the BMP-2 35 m ahead lost %.0f of %.0f",
                                          fired,
                                          e.assembly().gun().rounds(),
                                          e.weapons().gunFired(),
                                          lost,
                                          hull[0]
                                       )
                                    );
                                    h.assertTrue(fired >= 40 && fired <= 60, "about 1.25 rounds a tick for 2 s: " + fired);
                                    h.assertTrue(lost > 0.0F, "the burst wounds the BMP-2: " + lost);
                                    h.succeed();
                                 } finally {
                                    cleanup.run();
                                 }
                              }
                           );
                        }
                     );
                  }
               );
            }
         }
      );
   }

   private static void inFlight(GameTestHelper h, String name, int side, int ahead, Function<BlockPos, List<Su25Entity>> test) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6)).offset(6200, 0, 0);
      ArrayList<ChunkPos> chunks = new ArrayList<>();
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int cx = p.getX() - side >> 4; cx <= p.getX() + side >> 4; cx++) {
         for (int cz = p.getZ() - 32 >> 4; cz <= p.getZ() + ahead >> 4; cz++) {
            ChunkPos c = new ChunkPos(cx, cz);
            chunks.add(c);
            if (!level.getForcedChunks().contains(c.toLong())) {
               level.setChunkForced(cx, cz, true);
               forced.add(c);
            }
         }
      }

      VehicleTestTerrain.whenReady(h, level, chunks, p.getY(), () -> {
         ArrayList<Su25Entity> spawned = new ArrayList<>();

         try {
            spawned.addAll(test.apply(p));
            h.succeed();
         } catch (RuntimeException var16) {
            if (!(var16 instanceof GameTestAssertException)) {
               LOG.error("SU25 weapons " + name + " failed", var16);
            }

            throw var16;
         } finally {
            for (Su25Entity e : level.getEntitiesOfClass(Su25Entity.class, new AABB(p).inflate(side + 64, 400.0, ahead + 64))) {
               e.discard();
            }

            for (ChunkPos cxx : forced) {
               level.setChunkForced(cxx.x, cxx.z, false);
            }
         }
      });
   }

   private static LaunchedWeapons.Fate follow(ServerLevel level, long id, double seconds, Runnable each, Su25WeaponsGameTests.Pilot... pilots) {
      VehicleWorld manager = VehicleWorld.get(level);

      for (int i = 0; i < seconds * 20.0; i++) {
         for (Su25WeaponsGameTests.Pilot pilot : pilots) {
            pilot.hold(false);
         }

         manager.tick();
         LaunchedWeapons.advance(level);
         if (each != null) {
            each.run();
         }

         LaunchedWeapons.Fate fate = LaunchedWeapons.fate(id);
         if (fate != LaunchedWeapons.Fate.FLYING) {
            return fate;
         }
      }

      return LaunchedWeapons.fate(id);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-weapons-4"
   )
   public static void su25LockedMissileHitsItsPoint(GameTestHelper h) {
      inFlight(h, "kh25", 48, 1000, p -> {
         ServerLevel level = h.getLevel();
         Su25WeaponsGameTests.Pilot pilot = fly(h, level, p.getX() + 0.5, p.getY() + 60, p.getZ() + 0.5);
         Su25Entity e = pilot.aircraft;
         VehicleWorld manager = VehicleWorld.get(level);
         e.hang(2, Loadout.Slot.full(StoreCatalog.KH_25ML));
         e.weapons().select(StoreCatalog.KH_25ML);
         e.weapons().mode(ReleaseMode.SINGLE);

         for (int i = 0; i < 10; i++) {
            pilot.hold(i == 0);
            manager.tick();
         }

         BodyState root = airframe(e);
         Vec3 nose = level(root.rotation().rotate(Vec3.Z));
         Vec3 side = new Vec3(nose.z(), 0.0, -nose.x());
         Vec3 spot = root.position().add(nose.multiply(450.0)).add(side.multiply(30.0));
         int bx = (int)Math.floor(spot.x());
         int bz = (int)Math.floor(spot.z());
         double highest = Double.NEGATIVE_INFINITY;

         for (int dx = -48; dx <= 48; dx += 2) {
            for (int dz = -48; dz <= 48; dz += 2) {
               double y = terrain(level).height(bx + dx, bz + dz);
               h.assertTrue(!Double.isNaN(y), "the ground about the point is loaded");
               highest = Math.max(highest, y);
            }
         }

         int padY = (int)highest + 6;
         h.assertTrue(padY < root.position().y() - 100.0, "the pad well below the aircraft: " + padY);
         ArrayList<BlockPos> pad = new ArrayList<>();

         for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
               BlockPos b = new BlockPos(bx + dx, padY, bz + dz);
               if (level.getBlockState(b).isAir()) {
                  level.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
                  pad.add(b);
               }
            }
         }

         try {
            lockedShot(h, level, pilot, new Vec3(bx + 0.5, padY + 1, bz + 0.5));
         } finally {
            for (BlockPos b : pad) {
               level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
            }
         }

         return List.of(e);
      });
   }

   private static void lockedShot(GameTestHelper h, ServerLevel level, Su25WeaponsGameTests.Pilot pilot, Vec3 point) {
      Su25Entity e = pilot.aircraft;
      BodyState root = airframe(e);
      e.weapons().lockPoint(point);
      h.assertTrue(e.weapons().release() == 1, "the missile goes");
      long id = e.weapons().lastLaunch();
      LaunchedWeapons.Fate fate = follow(level, id, 20.0, null, pilot);
      Vec3 end = LaunchedWeapons.end(id);
      LOG.info(
         f(
            "SU25 weapons test: Kh-25ML from %.0f m above the point %.0f m away: %s at %s, %.2f m from it",
            root.position().y() - point.y(),
            root.position().subtract(point).length(),
            fate,
            end,
            end == null ? -1.0 : end.subtract(point).length()
         )
      );
      h.assertTrue(fate == LaunchedWeapons.Fate.CONTACT, "it meets the pad: " + fate);
      h.assertTrue(
         end != null && end.subtract(point).length() < 3.0, "at its point: " + (end == null ? "nowhere" : f("%.2f m off", end.subtract(point).length()))
      );
      h.assertTrue(e.loadout().slot(2).rounds() == 0, "the rail is empty");
   }

   private static void airShot(GameTestHelper h, String name, boolean flares) {
      airShot(h, name, flares, StoreCatalog.R_60M, true);
   }

   private static void airShot(GameTestHelper h, String name, boolean flares, StoreType type, boolean flaresTakeIt) {
      inFlight(
         h,
         name,
         40,
         900,
         p -> {
            ServerLevel level = h.getLevel();
            VehicleWorld manager = VehicleWorld.get(level);
            Su25WeaponsGameTests.Pilot shooter = fly(h, level, p.getX() + 0.5, p.getY() + 60, p.getZ() + 0.5);
            Su25WeaponsGameTests.Pilot target = fly(h, level, p.getX() + 0.5, p.getY() + 75, p.getZ() + 350.5);
            Su25Entity e = shooter.aircraft;
            Su25Entity t = target.aircraft;
            target.fullPower = !flaresTakeIt;
            int station = type == StoreCatalog.R_60M ? 0 : 1;
            e.hang(station, Loadout.Slot.full(type));
            e.weapons().select(type);
            e.weapons().mode(ReleaseMode.SINGLE);
            h.assertTrue(type.equals(e.loadout().slot(station).type()), "hung: " + type.id());

            for (int i = 0; i < 10; i++) {
               shooter.hold(i == 0);
               target.hold(i == 0);
               manager.tick();
            }

            h.assertTrue(e.weapons().toggleLock(), "the " + type.id() + " locks the aircraft ahead");
            AircraftLock.Lock lock = e.weapons().lock();
            h.assertTrue(lock.air() && t.getUUID().equals(lock.entity()), "on the target: " + lock);
            h.assertTrue(e.weapons().release() == 1, "the missile goes");
            long id = e.weapons().lastLaunch();
            float hull0 = t.wreck().hull();
            int[] tick = new int[]{0};
            int[] decoyed = new int[]{-1};
            LaunchedWeapons.Fate fate = follow(level, id, 15.0, () -> {
               if (flares && ++tick[0] == 1) {
                  decoyed[0] = t.weapons().dropFlares();
               }
            }, shooter, target);
            Vec3 end = LaunchedWeapons.end(id);
            double miss = end == null ? -1.0 : end.subtract(AircraftLock.centre(t)).length();
            float lost = hull0 - t.wreck().hull();
            LOG.info(
               f(
                  "SU25 weapons test %s: "
                     + type.id()
                     + " at a Su-25 350 m ahead (its spool "
                     + Math.round(100.0 * t.assembly().aircraft().airframe().engine(0).spool())
                     + " %%): %s at %.1f m from it%s; the target's hull lost %.0f of %.0f, wreck %s",
                  name,
                  fate,
                  miss,
                  flares ? ", flares against " + decoyed[0] + " missile (decoyed " + LaunchedWeapons.decoyed(id) + ")" : "",
                  lost,
                  hull0,
                  t.wreckStage()
               )
            );
            if (flares && flaresTakeIt) {
               h.assertTrue(decoyed[0] == 1, "the flares go with the missile after the aircraft: " + decoyed[0]);
               h.assertTrue(LaunchedWeapons.decoyed(id), "its head follows the flares");
               h.assertTrue(fate != LaunchedWeapons.Fate.FLYING, "it ends: " + fate);
               h.assertTrue(miss > 2.0 * Su25Armament.R60_FLIGHT.proximity(), "away from the target: " + miss);
            } else {
               if (flares) {
                  h.assertTrue(!LaunchedWeapons.decoyed(id), "its head does not follow the flares");
               }

               h.assertTrue(fate == LaunchedWeapons.Fate.PROXIMITY || fate == LaunchedWeapons.Fate.CONTACT, "it bursts by the target: " + fate);
               h.assertTrue(miss < Su25Armament.rocket(type).proximity() + 6.0, "close to it: " + miss);
               h.assertTrue(lost > 0.0F && hull0 == 300.0F, "and damages it: " + lost);
               h.assertTrue(!t.wreckStage().destroyed(), "one R-60M does not bring a Su-25 down: " + t.wreckStage());
            }

            return List.of(e, t);
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-weapons-5"
   )
   public static void su25AirMissileHitsAFlyingSu25(GameTestHelper h) {
      airShot(h, "r60", false);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-weapons-6"
   )
   public static void su25FlaresBreakTheLock(GameTestHelper h) {
      airShot(h, "flares", true);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-weapons-7"
   )
   public static void su25R73HitsAFlyingSu25(GameTestHelper h) {
      airShot(h, "r73", false, StoreCatalog.R_73, false);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-weapons-8"
   )
   public static void su25R73SeesThroughFlares(GameTestHelper h) {
      airShot(h, "r73-flares", true, StoreCatalog.R_73, false);
   }

   private static final class Pilot {
      final Su25Entity aircraft;
      final Player player;
      long sequence = 1L;
      double lastPitch;
      double lastBank;
      double height0;
      boolean fullPower;

      Pilot(Su25Entity aircraft, Player player) {
         this.aircraft = aircraft;
         this.player = player;
         BodyState s = Su25WeaponsGameTests.airframe(aircraft);
         this.lastPitch = Su25WeaponsGameTests.pitchDegrees(s);
         this.height0 = s.position().y();
      }

      void hold(boolean engines) {
         BodyState now = Su25WeaponsGameTests.airframe(this.aircraft);
         double pitch = Su25WeaponsGameTests.pitchDegrees(now);
         double bank = Su25WeaponsGameTests.bankDegrees(now);
         double wantPitch = Math.max(-5.0, Math.min(12.0, 4.0 - 1.6 * now.linearVelocity().y() - 0.05 * (now.position().y() - this.height0)));
         float stick = (float)Math.max(-1.0, Math.min(1.0, 0.15 * (wantPitch - pitch) - 0.04 * (pitch - this.lastPitch) * 20.0));
         float roll = (float)Math.max(-1.0, Math.min(1.0, -0.05 * bank - 0.02 * (bank - this.lastBank) * 20.0));
         this.lastPitch = pitch;
         this.lastBank = bank;
         float throttle = this.fullPower ? 1.0F : (float)Math.max(0.0, Math.min(1.0, 0.5 + 0.1 * (100.0 - 4.0 * now.linearVelocity().length())));
         this.aircraft
            .control(
               this.player,
               new Su25Network.Controls(this.aircraft.getId(), this.sequence++, stick, roll, 0.0F, throttle, engines, 0.0F, false, false, 0.0F, 0.0F)
            );
      }
   }
}
