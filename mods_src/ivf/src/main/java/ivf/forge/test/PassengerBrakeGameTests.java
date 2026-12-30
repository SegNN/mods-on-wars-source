package ivf.forge.test;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.physics.tracks.TrackedSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class PassengerBrakeGameTests {
   private PassengerBrakeGameTests() {
   }

   private static VehicleNetwork.Controls carInput(int entity, long sequence, boolean park) {
      return new VehicleNetwork.Controls(entity, sequence, 0.7F, 0.0F, 0.2F, park, false, false, false);
   }

   private static TrackedNetwork.Controls trackInput(int entity, long sequence, boolean brake, boolean cycle) {
      return new TrackedNetwork.Controls(entity, sequence, 0.7F, 0.2F, brake, false, cycle, 0.0F, 0.0F, false);
   }

   private static void car(GameTestHelper h, HumveeVariant variant) {
      BlockPos p = VehicleTestTerrain.track(h, 20, 0, false, 5);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            HumveeEntity e = HumveeEntity.spawn(
               level, p.getX(), p.getY() + variant.rootGround() + 0.1, p.getZ(), 0.0F, variant, HumveeLivery.GREEN
            );
            h.assertTrue(e != null, "Spawn " + variant);
            Player driver = h.makeMockPlayer();
            Player passenger = h.makeMockPlayer();

            try {
               h.assertTrue(e.mount(driver, 0), "Mount driver");
               e.control(driver, carInput(e.getId(), 100L, false));
               HumveeRig.Input input = e.rig().input();
               h.assertTrue(e.mount(passenger, 1), "Mount passenger while driver remains");
               h.assertTrue(e.getControllingPassenger() == driver && e.rig().input().equals(input), "Passenger boarding preserves throttle, steering and handbrake");
               e.control(passenger, carInput(e.getId(), 900L, true));
               h.assertTrue(e.rig().input().equals(input), "Passenger cannot supply driver controls");
               if (variant.seats().size() > 2) {
                  h.assertTrue(e.moveToSeat(passenger, 2), "Passenger moves to another passenger seat");
                  h.assertTrue(e.rig().input().equals(input), "Passenger seat menu preserves driver input");
                  e.control(driver, carInput(e.getId(), 99L, true));
                  h.assertTrue(e.rig().input().equals(input), "Passenger move cannot reset driver's replay protection");
                  h.assertTrue(e.cycleSeat(passenger), "Passenger cycles another free seat");
                  h.assertTrue(e.rig().input().equals(input), "Passenger cycle preserves driver input");
               }

               e.control(driver, carInput(e.getId(), 101L, true));
               h.assertTrue(e.rig().input().parking(), "Driver can engage handbrake");
               e.control(driver, carInput(e.getId(), 102L, false));
               h.assertTrue(!e.rig().input().parking(), "Driver can release handbrake");
               passenger.stopRiding();
               h.assertTrue(!e.rig().input().parking() && e.getControllingPassenger() == driver, "Passenger exit leaves brake alone");
               driver.stopRiding();
               h.assertTrue(e.rig().input().parking() && e.rig().input().throttle() == 0.0, "Actual driver exit still parks");
               h.assertTrue(e.mount(passenger, 0), "A different player takes driver seat");
               e.control(passenger, carInput(e.getId(), 0L, false));
               h.assertTrue(!e.rig().input().parking(), "New driver starts a fresh control session");
               e.control(driver, carInput(e.getId(), 1000L, true));
               h.assertTrue(!e.rig().input().parking(), "Former driver loses authority");
               h.succeed();
            } finally {
               driver.stopRiding();
               passenger.stopRiding();
               e.discard();
               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static void tracked(GameTestHelper h, TrackedSpec spec) {
      BlockPos p = VehicleTestTerrain.track(h, 20, 0, false, 6);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         Bmp2Entity e = Bmp2Entity.spawn(level, p.getX(), p.getY() + 0.05, p.getZ(), 0.0F, spec);
         h.assertTrue(e != null, "Spawn " + spec);
         Player driver = h.makeMockPlayer();
         Player passenger = h.makeMockPlayer();

         try {
            h.assertTrue(e.mount(driver, 0), "Mount driver");
            e.control(driver, trackInput(e.getId(), 100L, false, false));
            h.assertTrue(e.mount(passenger, 1) && !e.parking(), "Passenger boards without braking");
            h.assertTrue(e.moveToSeat(passenger, 2) && !e.parking(), "Passenger seat menu must not brake the driver's vehicle");
            e.control(passenger, trackInput(e.getId(), 0L, true, true));
            h.assertTrue(!e.parking(), "Passenger cycle must not brake the driver's vehicle");
            e.control(passenger, trackInput(e.getId(), 1L, true, false));
            h.assertTrue(!e.parking(), "Passenger brake input has no authority");
            e.control(driver, trackInput(e.getId(), 99L, true, false));
            h.assertTrue(!e.parking(), "Driver replay protection survives passenger moves");
            e.control(driver, trackInput(e.getId(), 101L, true, false));
            h.assertTrue(e.parking(), "Driver engages brake");
            e.control(driver, trackInput(e.getId(), 102L, false, false));
            h.assertTrue(!e.parking(), "Driver releases brake");
            passenger.stopRiding();
            h.assertTrue(!e.parking(), "Passenger exit preserves brake");
            driver.stopRiding();
            h.assertTrue(e.parking(), "Driver exit parks");
            h.assertTrue(e.mount(passenger, 0), "Another driver takes over");
            e.control(passenger, trackInput(e.getId(), 0L, false, false));
            h.assertTrue(!e.parking(), "New driver can release brake");
            h.succeed();
         } finally {
            driver.stopRiding();
            passenger.stopRiding();
            e.discard();
            VehicleTestTerrain.release();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-humvee"
   )
   public static void humvee(GameTestHelper h) {
      car(h, HumveeVariant.M1167);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-truck"
   )
   public static void m939(GameTestHelper h) {
      car(h, HumveeVariant.M939);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-bike"
   )
   public static void pitBike(GameTestHelper h) {
      car(h, HumveeVariant.PITBIKE);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-btr"
   )
   public static void btr(GameTestHelper h) {
      car(h, HumveeVariant.BTR80UP);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-bmp"
   )
   public static void bmp(GameTestHelper h) {
      tracked(h, TrackedSpec.BMP2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-t72"
   )
   public static void t72(GameTestHelper h) {
      tracked(h, TrackedSpec.T72A);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-abrams"
   )
   public static void abrams(GameTestHelper h) {
      tracked(h, TrackedSpec.M1A2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-passenger-watchdog"
   )
   public static void passengerBoardingCannotRenewTheDriversWatchdog(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 20, 0, false, 5);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         Bmp2Entity e = Bmp2Entity.spawn(level, p.getX(), p.getY() + 0.05, p.getZ(), 0.0F);
         h.assertTrue(e != null, "Spawn");
         Player driver = h.makeMockPlayer();
         Player passenger = h.makeMockPlayer();
         long now = level.getGameTime();
         ServerLevelData clock = (ServerLevelData)level.getLevelData();

         try {
            h.assertTrue(e.mount(driver, 0), "Driver");
            e.control(driver, trackInput(e.getId(), 100L, false, false));
            clock.setGameTime(now + 11L);
            h.assertTrue(e.mount(passenger, 1), "Passenger boards after missing driver heartbeat");
            e.beforePhysicsStep();
            h.assertTrue(e.parking(), "Only driver controls renew the driver's watchdog");
            h.succeed();
         } finally {
            clock.setGameTime(now);
            driver.stopRiding();
            passenger.stopRiding();
            e.discard();
            VehicleTestTerrain.release();
         }
      });
   }
}
