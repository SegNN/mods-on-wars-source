package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.RiderKnockdown;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class KnockdownGameTests {
   private KnockdownGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-knockdown"
   )
   public static void aThrownRiderLosesTwoToFourHpAndLiesOnTheGround(GameTestHelper h) {
      h.assertTrue(
         RiderKnockdown.damage(1.0) == 2.0F
            && RiderKnockdown.damage(5.0) == 2.0F
            && RiderKnockdown.damage(9.5) == 3.0F
            && RiderKnockdown.damage(14.0) == 4.0F
            && RiderKnockdown.damage(60.0) == 4.0F,
         "2 HP at a walk, 4 HP from 14 m/s, half hearts between: " + RiderKnockdown.damage(9.5)
      );
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      FakePlayer rider = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ivf-knockdown"));
      rider.moveTo(p.getX() + 2.5, p.getY() + 1, p.getZ() + 0.5);
      HumveeEntity bike = null;

      try {
         bike = HumveeEntity.spawn(
            h.getLevel(),
            p.getX() + 0.5,
            p.getY() + HumveeVariant.PITBIKE.rootGround() + 0.1,
            p.getZ() + 0.5,
            0.0F,
            HumveeVariant.PITBIKE,
            HumveeLivery.GREEN
         );
         h.assertTrue(bike != null, "The pit bike spawns");
         h.assertTrue(RiderKnockdown.knock(rider, new Vec3(0.0, 3.0, 6.0), 10.0), "Thrown off at 10 m/s");
         h.assertTrue(rider.getVehicle() == null && RiderKnockdown.isDown(rider), "On the ground");
         h.assertTrue(!RiderKnockdown.knock(rider, new Vec3(0.0, 3.0, 6.0), 10.0), "Not knocked down twice at once");
         h.assertTrue(!rider.startRiding(bike, true) && rider.getVehicle() == null, "Lying riders cannot get on a vehicle");
      } finally {
         if (bike != null) {
            bike.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-knockdown-bail"
   )
   public static void jumpingOffAtSpeedIsAFall(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      FakePlayer rider = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ivf-bail"));
      rider.moveTo(p.getX() + 2.5, p.getY() + 1, p.getZ() + 0.5);
      HumveeEntity bike = null;

      try {
         bike = HumveeEntity.spawn(
            h.getLevel(),
            p.getX() + 0.5,
            p.getY() + HumveeVariant.PITBIKE.rootGround() + 0.1,
            p.getZ() + 0.5,
            0.0F,
            HumveeVariant.PITBIKE,
            HumveeLivery.GREEN
         );
         h.assertTrue(bike != null && rider.startRiding(bike, true), "On the bike");
         bike.xo = bike.getX() - 0.1;
         bike.yo = bike.getY();
         bike.zo = bike.getZ();
         rider.stopRiding();
         h.assertTrue(!RiderKnockdown.bailPending(rider), "At 2 m/s he steps off");
         h.assertTrue(rider.startRiding(bike, true), "On the bike again");
         bike.xo = bike.getX() - 0.5;
         rider.stopRiding();
         h.assertTrue(RiderKnockdown.bailPending(rider), "At 10 m/s he goes down");
         h.assertTrue(rider.startRiding(bike, true), "On the bike again");
         bike.xo = bike.getX() - 10.0;
         rider.stopRiding();
         h.assertTrue(RiderKnockdown.bailPending(rider), "(the earlier one still waits for the tick)");
      } finally {
         if (bike != null) {
            bike.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-dormant"
   )
   public static void emptyVehicleFarFromPlayersSleeps(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      FakePlayer rider = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ivf-dormant"));
      rider.moveTo(p.getX() + 2.5, p.getY() + 1, p.getZ() + 0.5);
      VehicleWorld.DORMANCY_FOR_TESTS = true;
      HumveeEntity car = HumveeEntity.spawn(
         h.getLevel(),
         p.getX() + 0.5,
         p.getY() + HumveeVariant.M1167.rootGround() + 0.1,
         p.getZ() + 0.5,
         0.0F,
         HumveeVariant.M1167,
         HumveeLivery.GREEN
      );
      h.assertTrue(car != null, "The car is there");
      h.runAtTickTime(6L, () -> {
         try {
            VehicleWorld world = VehicleWorld.get(h.getLevel());
            h.assertTrue(world.dormantForTests(car), "Nobody near: it sleeps");
            h.assertTrue(rider.startRiding(car, true), "A rider gets in");
         } catch (RuntimeException var4) {
            VehicleWorld.DORMANCY_FOR_TESTS = null;
            car.discard();
            throw var4;
         }
      });
      h.runAtTickTime(10L, () -> {
         try {
            h.assertTrue(!VehicleWorld.get(h.getLevel()).dormantForTests(car), "With a rider it is awake");
            rider.stopRiding();
            VehicleWorld.DORMANCY_FOR_TESTS = false;
         } catch (RuntimeException var4) {
            VehicleWorld.DORMANCY_FOR_TESTS = null;
            car.discard();
            throw var4;
         }
      });
      h.runAtTickTime(14L, () -> {
         try {
            h.assertTrue(!VehicleWorld.get(h.getLevel()).dormantForTests(car), "Dormancy off: released");
         } finally {
            VehicleWorld.DORMANCY_FOR_TESTS = null;
            car.discard();
         }
      });
      h.runAtTickTime(24L, h::succeed);
   }
}
