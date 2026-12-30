package ivf.forge.test;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.Su25DamageModel;
import ivf.aircraft.gear.LandingGear;
import ivf.forge.aircraft.Su25Damage;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.Su25Registry;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Su25DamageGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-su25");
   private static final int TICKS_PER_SECOND = 20;
   private static final double K = 4.0;
   private static final int AWAY = 6200;

   private Su25DamageGameTests() {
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

   private static void shoot(Su25Entity e, Vec3 from, Vec3 to, String region, float points) {
      BodyState root = airframe(e);
      Vec3 a = root.worldPoint(from);
      Vec3 b = root.worldPoint(to);
      Vec3 line = b.subtract(a).normalized();
      AircraftHitboxes.Hit hit = e.hitboxCast(a, b);
      if (hit != null && hit.region().id().equals(region)) {
         Arrow arrow = new Arrow(e.level(), a.x(), a.y(), a.z());
         arrow.setDeltaMovement(line.x() * 3.0, line.y() * 3.0, line.z() * 3.0);
         e.hurt(e.level().damageSources().arrow(arrow, null), points);
      } else {
         StringBuilder along = new StringBuilder();

         for (AircraftHitboxes.Hit h : AircraftHitboxes.castAll(e, VehicleWorld.get(e.level()).physics().snapshot().bodies(), 1.0, a, b, r -> true)) {
            along.append(' ').append(h.region().id()).append(f("@%.2f", h.fraction()));
         }

         throw new GameTestAssertException("the shot meets " + (hit == null ? "nothing" : hit.region().id()) + ", not " + region + ":" + along);
      }
   }

   private static void inFlight(GameTestHelper h, String name, BiConsumer<Su25Entity, Su25DamageGameTests.Pilot> test) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6)).offset(6200, 0, 0);
      ArrayList<ChunkPos> chunks = new ArrayList<>();
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int cx = p.getX() - 32 >> 4; cx <= p.getX() + 32 >> 4; cx++) {
         for (int cz = p.getZ() - 32 >> 4; cz <= p.getZ() + 1200 >> 4; cz++) {
            ChunkPos c = new ChunkPos(cx, cz);
            chunks.add(c);
            if (!level.getForcedChunks().contains(c.toLong())) {
               level.setChunkForced(cx, cz, true);
               forced.add(c);
            }
         }
      }

      VehicleTestTerrain.whenReady(h, level, chunks, p.getY(), () -> {
         Su25Entity e = null;

         try {
            e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY() + 60, p.getZ() + 0.5, 0.0F);
            if (e == null) {
               throw new GameTestAssertException("no Su-25 spawned");
            }

            Vec3 nose = airframe(e).rotation().rotate(Vec3.Z);
            e.assembly().launch(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(25.0));
            Su25DamageGameTests.Pilot pilot = new Su25DamageGameTests.Pilot(e, h.makeMockPlayer());
            h.assertTrue(e.mount(pilot.player), "the pilot takes the seat");
            test.accept(e, pilot);
            h.succeed();
         } catch (RuntimeException var14) {
            if (!(var14 instanceof GameTestAssertException)) {
               LOG.error("SU25 " + name + " failed", var14);
            }

            throw var14;
         } finally {
            if (e != null) {
               e.discard();
            }

            for (ChunkPos cxx : forced) {
               level.setChunkForced(cxx.x, cxx.z, false);
            }
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-su25-damage-1"
   )
   public static void su25WingShotOffRolls(GameTestHelper h) {
      inFlight(
         h,
         "wing",
         (e, pilot) -> {
            VehicleWorld manager = VehicleWorld.get(e.level());
            Su25Airframe a = e.assembly().aircraft().airframe();

            for (int i = 0; i < 40; i++) {
               pilot.hold(i == 0, true);
               manager.tick();
            }

            double bank0 = bankDegrees(airframe(e));
            double roll0 = airframe(e).angularVelocity().length();
            int shots = 0;

            while (!e.damage().model().tornOff(Su25Part.WING_LEFT) && shots < 10) {
               shoot(e, new Vec3(4.6, 4.5, -1.0), new Vec3(4.6, -2.0, -1.0), "wing_left", 40.0F);
               shots++;
               h.assertTrue(shots >= 4 || a.strength(Su25Part.WING_LEFT) < 1.0, "a wounded wing carries less: " + a.strength(Su25Part.WING_LEFT));
            }

            h.assertTrue(e.damage().model().tornOff(Su25Part.WING_LEFT), "four heavy hits take the wing off");
            double most = 0.0;
            int brokeAt = -1;

            for (int i = 0; i < 40; i++) {
               pilot.send(0.0F, 0.0F, 0.6F, false, true);
               manager.tick();
               if (brokeAt < 0 && a.broken(Su25Part.WING_LEFT)) {
                  brokeAt = i;
               }

               most = Math.min(most, bankDegrees(airframe(e)));
               if (e.isRemoved()) {
                  throw new GameTestAssertException("the aircraft was removed at tick " + i);
               }
            }

            BodyState s = airframe(e);
            LOG.info(
               f(
                  "SU25 damage test: wing shot off after %d hits, joint broken at tick %d; bank %.1f deg before (rate %.3f rad/s), %.1f deg most within 2 s, now %.1f deg, roll rate %.2f rad/s; hull %.0f, wreck %s, right wing on %s",
                  shots,
                  brokeAt,
                  bank0,
                  roll0,
                  most,
                  bankDegrees(s),
                  s.angularVelocity().length(),
                  e.wreck().hull(),
                  e.wreckStage(),
                  !a.broken(Su25Part.WING_RIGHT)
               )
            );
            h.assertTrue(brokeAt >= 0 && brokeAt <= 2, "the wing's joint breaks at the next step: " + brokeAt);
            h.assertTrue(Math.abs(bank0) < 10.0, "level before: " + bank0);
            h.assertTrue(most < -25.0, "it rolls toward the lost wing: " + most);
            h.assertTrue(!a.broken(Su25Part.WING_RIGHT) && !a.broken(Su25Part.TAIL), "the rest of the airframe holds");
            h.assertTrue(e.wreckStage() == Su25Wreck.Stage.INTACT, "a shot-off wing is no wreck by itself: " + e.wreckStage() + " hull " + e.wreck().hull());
            h.assertTrue(Math.abs(e.wreck().hull() - (300.0F - 40 * shots)) < 0.001, "the hits counted on the hull: " + e.wreck().hull());
            h.assertTrue((e.damageFlags() & 1 << 15 + Su25Part.WING_LEFT.ordinal()) != 0, "the clients are told");
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-su25-damage-2"
   )
   public static void su25EngineHitStopsThatEngineOnly(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               Player player = h.makeMockPlayer();
               h.assertTrue(e.mount(player), "the pilot takes the seat");
               Su25DamageGameTests.Pilot pilot = new Su25DamageGameTests.Pilot(e, player);
               pilot.send(0.0F, 0.0F, 0.0F, true, true, 1.0F);
               manager.tick();
               e.assembly().startEnginesForTest();

               for (int i = 0; i < 40; i++) {
                  pilot.send(0.0F, 0.0F, 0.0F, false, true, 1.0F);
                  e.tick();
                  manager.tick();
               }

               Su25Airframe a = e.assembly().aircraft().airframe();
               Vec3 start = airframe(e).position();
               h.assertTrue(a.engine(0).running() && a.engine(1).running(), "both engines at idle");

               for (int i = 0; i < 2; i++) {
                  shoot(e, new Vec3(1.15, 1.1, 5.5), new Vec3(1.15, 1.1, 0.0), "nacelle-left", 35.0F);
               }

               h.assertTrue(e.damage().model().engineDestroyed(0) && !e.damage().model().engineDestroyed(1), "the left engine destroyed, the right one not");
               h.assertTrue(a.engine(0).destroyed() && !a.engine(0).running(), "the left engine flames out");

               for (int i = 0; i < 120; i++) {
                  pilot.send(0.0F, 0.0F, 0.3F, false, true, 1.0F);
                  e.tick();
                  manager.tick();
               }

               double left = a.engine(0).spool();
               double right = a.engine(1).spool();
               h.assertTrue(!a.engine(0).running() && a.engine(1).running(), "after 6 s the right engine runs on alone");
               h.assertTrue(left < 0.15 && right > 0.3, f("the left spool runs down (%.2f), the right one holds (%.2f)", left, right));
               h.assertTrue(
                  (e.damageFlags() & 4194304) != 0 && (e.damageFlags() & 8388608) == 0,
                  "the left nacelle burns, the right does not: " + Integer.toBinaryString(e.damageFlags())
               );
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.INTACT, "no wreck");
               pilot.send(0.0F, 0.0F, 0.0F, true, true, 1.0F);
               e.tick();
               manager.tick();

               for (int i = 0; i < 10; i++) {
                  pilot.send(0.0F, 0.0F, 0.0F, false, true, 1.0F);
                  e.tick();
                  manager.tick();
               }

               pilot.send(0.0F, 0.0F, 0.0F, true, true, 1.0F);
               e.tick();
               manager.tick();

               for (int i = 0; i < 700; i++) {
                  pilot.send(0.0F, 0.0F, 0.0F, false, true, 1.0F);
                  e.tick();
                  manager.tick();
               }

               LOG.info(
                  f(
                     "SU25 damage test: engine hit; spools after 6 s %.2f / %.2f; after the cocks cycled and 35 s: left running %s spool %.2f, right running %s spool %.2f flamed out %s; cocks %s, fuel %.0f kg, pilot %s, wreck %s; flags %s; on the brakes it moved %.1f m",
                     left,
                     right,
                     a.engine(0).running(),
                     a.engine(0).spool(),
                     a.engine(1).running(),
                     a.engine(1).spool(),
                     a.engine(1).flamedOut(),
                     e.controls().enginesOn(),
                     e.assembly().aircraft().fuel().total(),
                     player.getVehicle() == e,
                     e.wreckStage(),
                     Integer.toBinaryString(e.damageFlags()),
                     airframe(e).position().subtract(start).length()
                  )
               );
               h.assertTrue(a.engine(1).running() && !a.engine(0).running() && !a.engine(0).starting(), "the right engine starts again, the left one never");
               CompoundTag saved = new CompoundTag();
               e.saveWithoutId(saved);
               Su25Entity loaded = (Su25Entity)((EntityType)Su25Registry.SU25.get()).create(level);
               loaded.load(saved);
               h.assertTrue(loaded.damage().model().engineDestroyed(0) && !loaded.damage().model().engineDestroyed(1), "the damage is saved");
               h.assertTrue(loaded.damage().fireTicks(0) == e.damage().fireTicks(0) && (loaded.damageFlags() & 4194304) != 0, "and the fire with it");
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
      batch = "ivf-su25-damage-3"
   )
   public static void su25GearHitJamsTheLeg(GameTestHelper h) {
      inFlight(
         h,
         "gear",
         (e, pilot) -> {
            VehicleWorld manager = VehicleWorld.get(e.level());
            LandingGear gear = e.assembly().gear();

            for (int i = 0; i < 20; i++) {
               pilot.hold(i == 0, true);
               manager.tick();
            }

            BodyState root = airframe(e);
            Vec3 wheel = root.rotation().conjugate().rotate(manager.physics().state(gear.legs().get(0).wheel()).position().subtract(root.position()));
            shoot(e, wheel.add(new Vec3(3.0, 0.0, 0.0)), wheel.add(new Vec3(-1.0, 0.0, 0.0)), "gear/main_left", 30.0F);
            h.assertTrue(gear.legs().get(0).jammed() && !gear.legs().get(0).collapsed(), "the left main leg jams");
            h.assertTrue((e.damageFlags() & 4) != 0, "the clients are told");
            int up = -1;

            for (int i = 0; i < 180 && up < 0; i++) {
               pilot.hold(false, false);
               manager.tick();
               if (gear.phase() == LandingGear.Phase.UP) {
                  up = i;
               }
            }

            for (int ix = 0; ix < 20; ix++) {
               pilot.hold(false, false);
               manager.tick();
            }

            double l = gear.legs().get(0).extension();
            double r = gear.legs().get(1).extension();
            double n = gear.legs().get(2).extension();
            LOG.info(
               f("SU25 damage test: gear raised with the left main jammed: up after %.2f s, extensions left %.2f right %.2f nose %.2f", up / 20.0, l, r, n)
            );
            h.assertTrue(up > 0, "the sequence ends without the jammed leg");
            h.assertTrue(l > 0.95, "the jammed leg stays down: " + l);
            h.assertTrue(r < 0.05 && n < 0.05, "the others are up: " + r + " " + n);
            int down = -1;

            for (int ix = 0; ix < 400 && down < 0; ix++) {
               pilot.hold(false, true);
               manager.tick();
               if (gear.phase() == LandingGear.Phase.DOWN) {
                  down = ix;
               }
            }

            LOG.info(
               f(
                  "SU25 damage test: gear lowered again: down after %.2f s, extensions right %.2f nose %.2f",
                  down / 20.0,
                  gear.legs().get(1).extension(),
                  gear.legs().get(2).extension()
               )
            );
            h.assertTrue(
               down > 0 && gear.legs().get(1).extension() > 0.95 && gear.legs().get(2).extension() > 0.95,
               "lowered, all three are down: " + gear.phase() + " " + gear.legs().get(1).extension() + " " + gear.legs().get(2).extension()
            );
            root = airframe(e);
            wheel = root.rotation().conjugate().rotate(manager.physics().state(gear.legs().get(0).wheel()).position().subtract(root.position()));
            shoot(e, wheel.add(new Vec3(3.0, 0.0, 0.0)), wheel.add(new Vec3(-1.0, 0.0, 0.0)), "gear/main_left", 45.0F);
            h.assertTrue(gear.legs().get(0).collapsed(), "a heavy burst shoots the leg away");

            for (int ixx = 0; ixx < 20; ixx++) {
               pilot.hold(false, true);
               manager.tick();
            }

            root = airframe(e);
            double gap = manager.physics().state(gear.legs().get(0).strut()).position().subtract(root.worldPoint(gear.legs().get(0).spec().pivot())).length();
            LOG.info(f("SU25 damage test: the left main leg shot away is %.1f m from its hinge after 1 s", gap));
            h.assertTrue(gap > 1.0, "and falls from the aircraft: " + gap);
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-su25-damage-4"
   )
   public static void su25CockpitSmallArmsSparesThePilot(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");

               for (int i = 0; i < 80; i++) {
                  e.tick();
                  manager.tick();
               }

               int canopy = e.animations().index("kabina");
               h.assertTrue(e.animations().amount(canopy, 1.0) < 0.05, "the canopy shut over him: " + e.animations().amount(canopy, 1.0));
               float health = pilot.getHealth();

               for (int i = 0; i < 20; i++) {
                  shoot(e, new Vec3(-2.5, 2.0, 3.6 + 0.02 * i), new Vec3(2.5, 2.0, 3.6 + 0.02 * i), "canopy", 8.0F);
                  pilot.invulnerableTime = 0;
               }

               for (int i = 0; i < 5; i++) {
                  Arrow arrow = new Arrow(level, pilot.getX() - 3.0, pilot.getEyeY(), pilot.getZ());
                  arrow.setDeltaMovement(3.0, 0.0, 0.0);
                  pilot.hurt(level.damageSources().arrow(arrow, null), 8.0F);
                  pilot.invulnerableTime = 0;
               }

               LOG.info(f("SU25 damage test: cockpit under rifle fire: pilot health %.1f -> %.1f, hull %.0f", health, pilot.getHealth(), e.wreck().hull()));
               h.assertTrue(pilot.isAlive() && pilot.getHealth() == health, "the bathtub keeps out rifle fire: " + health + " -> " + pilot.getHealth());
               h.assertTrue(pilot.getVehicle() == e, "he still sits in it");
               h.assertTrue(
                  e.wreckStage() == Su25Wreck.Stage.INTACT && Math.abs(e.wreck().hull() - 140.0F) < 0.001, "the hits count on the hull: " + e.wreck().hull()
               );
               BodyState root = airframe(e);
               Vec3 a = root.worldPoint(new Vec3(-2.5, 1.9, 3.7));
               Vec3 b = root.worldPoint(new Vec3(2.5, 1.9, 3.7));
               Arrow arrow = new Arrow(level, a.x(), a.y(), a.z());
               boolean met = e.damage()
                  .shot(
                     a,
                     b,
                     22.0,
                     new ArmorBallistics.Projectile(0.064, 14.5, 520.0, 32.0, ArmorBallistics.Kind.KINETIC),
                     520.0,
                     level.damageSources().arrow(arrow, null)
                  );
               LOG.info(f("SU25 damage test: a KPVT round into the cockpit: met %s, pilot health %.1f", met, pilot.getHealth()));
               h.assertTrue(met && pilot.getHealth() < health, "a 14.5 mm round gets through and wounds him: " + pilot.getHealth());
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
      timeoutTicks = 1200,
      batch = "ivf-su25-damage-5"
   )
   public static void su25BlastHurtsTheNearWing(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               manager.tick();
               Vec3 burst = airframe(e).worldPoint(new Vec3(3.5, 0.4, -1.0));
               level.explode(null, burst.x(), burst.y(), burst.z(), 4.0F, ExplosionInteraction.NONE);
               Su25DamageModel m = e.damage().model();
               LOG.info(
                  f(
                     "SU25 damage test: blast under the left wing: wing_left %.1f wing_right %.1f nacelle-left %.1f gear/main_left %.1f w4 %.1f; hull %.0f",
                     m.damage("wing_left"),
                     m.damage("wing_right"),
                     m.damage("nacelle-left"),
                     m.damage("gear/main_left"),
                     m.damage("w4"),
                     e.wreck().hull()
                  )
               );
               h.assertTrue(e.wreck().hull() < 300.0F, "the hull took the blast");
               h.assertTrue(m.damage("wing_left") > 0.0, "the near wing is hit");
               h.assertTrue(m.damage("wing_left") > 2.0 * m.damage("wing_right"), "far more than the far one");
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
      timeoutTicks = 3000,
      batch = "ivf-su25-damage-6"
   )
   public static void su25DamageSavedAndRestored(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;
            Su25Entity loaded = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               Player player = h.makeMockPlayer();
               h.assertTrue(e.mount(player), "the pilot takes the seat");
               Su25DamageGameTests.Pilot pilot = new Su25DamageGameTests.Pilot(e, player);
               Su25Airframe a = e.assembly().aircraft().airframe();

               for (int i = 0; i < 30; i++) {
                  pilot.send(0.0F, -1.0F, 0.0F, false, true);
                  e.tick();
                  manager.tick();
               }

               double held = a.deflection("w1");
               h.assertTrue(Math.abs(held) > Math.toRadians(5.0), "the stick over deflects w1: " + Math.toDegrees(held));
               DamageSource source = level.damageSources().generic();
               Su25Damage d = e.damage();
               d.strike("w1", 25.0, source);
               d.strike("nacelle-right", 70.0, source);
               d.strike("gear/nose", 25.0, source);
               d.strike("stab_right", 15.0, source);
               d.strike("wing_left", 160.0, source);

               for (int i = 0; i < 20; i++) {
                  pilot.send(0.0F, 0.0F, 0.0F, false, true);
                  e.tick();
                  manager.tick();
               }

               h.assertTrue(
                  a.broken(Su25Part.WING_LEFT) && a.engine(1).destroyed() && e.assembly().gear().legs().get(2).jammed() && a.actuators().jammed(0),
                  "the damage is done"
               );
               h.assertTrue(Math.abs(a.deflection("w1") - held) < 1.0E-9, "w1 stays where it jammed with the stick let go");
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.INTACT, "no wreck: hull " + e.wreck().hull());
               int flags = e.damageFlags();
               int fire = d.fireTicks(1);
               float hull = e.wreck().hull();
               a.integrity(Su25Part.STAB_LEFT).restore(0.12, 0.06, 0.2);
               CompoundTag saved = new CompoundTag();
               e.saveWithoutId(saved);
               player.stopRiding();
               e.discard();
               manager.tick();
               loaded = (Su25Entity)((EntityType)Su25Registry.SU25.get()).create(level);
               loaded.load(saved);
               h.assertTrue(
                  loaded.damageFlags() == flags,
                  "the flags come back: " + Integer.toBinaryString(loaded.damageFlags()) + " vs " + Integer.toBinaryString(flags)
               );
               h.assertTrue(level.addFreshEntity(loaded), "the aircraft is back in the world");
               VehicleWorld world = VehicleWorld.get(level);
               Su25Airframe b = loaded.assembly().aircraft().airframe();
               LandingGear gear = loaded.assembly().gear();
               h.assertTrue(
                  Math.abs(b.integrity(Su25Part.STAB_LEFT).damage() - 0.12) < 1.0E-9 && Math.abs(b.integrity(Su25Part.STAB_LEFT).wear() - 0.2) < 1.0E-9,
                  "structural reserve and abrasion survive reload"
               );
               Su25DamageGameTests.Pilot again = new Su25DamageGameTests.Pilot(loaded, player);
               h.assertTrue(loaded.mount(player), "the pilot takes the seat again");
               again.send(0.0F, 0.0F, 0.0F, true, true);
               loaded.tick();
               world.tick();

               for (int i = 0; i < 700; i++) {
                  again.send(0.0F, 0.0F, 0.0F, false, true);
                  loaded.tick();
                  world.tick();
               }

               h.assertTrue(loaded.assembly().aircraft().airframe() == b, "one assembly all along");
               LOG.info(
                  f(
                     "SU25 damage test: saved and restored: wing_left broken %s, engines %s/%s (destroyed %s/%s), nose leg jammed %s extension %.2f, w1 jammed %s at %.1f deg (held %.1f), stab_right strength %.2f, hull %.0f -> %.0f, fire %d -> %d, wreck %s",
                     b.broken(Su25Part.WING_LEFT),
                     b.engine(0).running(),
                     b.engine(1).running(),
                     b.engine(0).destroyed(),
                     b.engine(1).destroyed(),
                     gear.legs().get(2).jammed(),
                     gear.legs().get(2).extension(),
                     b.actuators().jammed(0),
                     Math.toDegrees(b.deflection("w1")),
                     Math.toDegrees(held),
                     b.strength(Su25Part.STAB_RIGHT),
                     hull,
                     loaded.wreck().hull(),
                     fire,
                     loaded.damage().fireTicks(1),
                     loaded.wreckStage()
                  )
               );
               h.assertTrue(
                  b.broken(Su25Part.WING_LEFT) && !b.broken(Su25Part.WING_RIGHT) && !b.broken(Su25Part.STAB_RIGHT),
                  "the shot-off wing falls away again, the rest holds"
               );
               h.assertTrue(b.engine(1).destroyed() && !b.engine(1).running() && b.engine(0).running(), "the right engine stays dead, the left one starts");
               h.assertTrue(gear.legs().get(2).jammed() && !gear.legs().get(2).collapsed() && !gear.legs().get(0).jammed(), "the nose leg is jammed again");
               h.assertTrue(
                  b.actuators().jammed(0) && Math.abs(b.deflection("w1") - held) < 1.0E-6, "w1 is jammed where it stuck: " + Math.toDegrees(b.deflection("w1"))
               );
               h.assertTrue(
                  Math.abs(b.strength(Su25Part.STAB_RIGHT) - 0.8125) < 1.0E-9, "the wounded tailplane carries its share: " + b.strength(Su25Part.STAB_RIGHT)
               );
               h.assertTrue(
                  Math.abs(loaded.wreck().hull() - hull) < 0.001 && loaded.wreckStage() == Su25Wreck.Stage.INTACT,
                  "the hull's reserve is saved: " + loaded.wreck().hull()
               );
               h.assertTrue(loaded.damage().fireTicks(1) > fire && (loaded.damageFlags() & 8388608) != 0, "the right nacelle burns on");
               h.succeed();
            } finally {
               if (e != null && !e.isRemoved()) {
                  e.discard();
               }

               if (loaded != null) {
                  loaded.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static final class Pilot {
      final Su25Entity aircraft;
      final Player player;
      long sequence = 1L;
      double lastPitch;
      double lastBank;
      double height0;

      Pilot(Su25Entity aircraft, Player player) {
         this.aircraft = aircraft;
         this.player = player;
         BodyState s = Su25DamageGameTests.airframe(aircraft);
         this.lastPitch = Su25DamageGameTests.pitchDegrees(s);
         this.height0 = s.position().y();
      }

      void send(float pitch, float roll, float throttle, boolean engines, boolean gearDown) {
         this.send(pitch, roll, throttle, engines, gearDown, 0.0F);
      }

      void send(float pitch, float roll, float throttle, boolean engines, boolean gearDown, float brakes) {
         this.aircraft
            .control(
               this.player,
               new Su25Network.Controls(this.aircraft.getId(), this.sequence++, pitch, roll, 0.0F, throttle, engines, 0.0F, false, gearDown, brakes, 0.0F)
            );
      }

      void hold(boolean engines, boolean gearDown) {
         BodyState now = Su25DamageGameTests.airframe(this.aircraft);
         double pitch = Su25DamageGameTests.pitchDegrees(now);
         double bank = Su25DamageGameTests.bankDegrees(now);
         double wantPitch = Math.max(-5.0, Math.min(12.0, 4.0 - 1.6 * now.linearVelocity().y() - 0.05 * (now.position().y() - this.height0)));
         float stick = (float)Math.max(-1.0, Math.min(1.0, 0.15 * (wantPitch - pitch) - 0.04 * (pitch - this.lastPitch) * 20.0));
         float roll = (float)Math.max(-1.0, Math.min(1.0, -0.05 * bank - 0.02 * (bank - this.lastBank) * 20.0));
         this.lastPitch = pitch;
         this.lastBank = bank;
         float throttle = (float)Math.max(0.0, Math.min(1.0, 0.5 + 0.1 * (100.0 - 4.0 * now.linearVelocity().length())));
         this.send(stick, roll, throttle, engines, gearDown);
      }
   }
}
