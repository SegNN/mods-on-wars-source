package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSnapshotLayout;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class ToyotaGameTests {
   private ToyotaGameTests() {
   }

   private static BlockPos track(GameTestHelper h, int length, int step, boolean singleBlock) {
      return VehicleTestTerrain.track(h, length, step, singleBlock);
   }

   private static HumveeEntity pickup(GameTestHelper h, BlockPos p, double dz) {
      HumveeEntity e = HumveeEntity.spawn(
         h.getLevel(), p.getX() + 0.5, p.getY() + 0.06 + 0.1, p.getZ() + dz, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
      );
      h.assertTrue(e != null, "The pickup must spawn on a clear floor");
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-toyota"
   )
   public static void toyotaIsRegisteredSpawnsMountsSixSeatsAndOnlyTheDriverControlsIt(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      ResourceLocation item = ForgeRegistries.ITEMS.getKey(VehicleRegistry.vehicleItem(HumveeVariant.TOYOTA, HumveeLivery.GREEN));
      h.assertTrue(item != null && item.toString().equals("ivf:toyota"), "The item is ivf:toyota: " + item);
      h.assertTrue(HumveeVariant.TOYOTA.liveries().size() == 7, "The seven paints of round 217, one item");
      HumveeEntity entity = pickup(h, p, 0.0);

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         h.assertTrue(entity.variant() == HumveeVariant.TOYOTA && rig.variant() == HumveeVariant.TOYOTA, "Variant");
         h.assertTrue(
            rig.car().wheels().size() == 4 && rig.bodies().size() == 11 && rig.doors().size() == 2,
            "Four wheels, 11 bodies (two cab doors): " + rig.bodies().size()
         );
         double mass = rig.bodies().stream().mapToDouble(b -> manager.physics().definition(b).mass().mass()).sum();
         h.assertTrue(Math.abs(mass - 2100.0) < 1.0E-6, "All physical bodies must sum to the curb mass: " + mass);
         Player driver = h.makeMockPlayer();
         Player passenger = h.makeMockPlayer();
         Player bed = h.makeMockPlayer();
         Player fourth = h.makeMockPlayer();
         Player stranger = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0) && rig.open("door_left"), "The driver gets in through the left door");
         h.assertTrue(!entity.mount(stranger, 0), "The seat of the driver is taken");
         h.assertTrue(entity.mount(passenger, 1) && rig.open("door_right"), "The passenger gets in through the right door");
         h.assertTrue(entity.mount(bed, 2), "A third stands in the bed");
         Player standing3 = h.makeMockPlayer();
         Player standing4 = h.makeMockPlayer();
         Player standing5 = h.makeMockPlayer();
         h.assertTrue(entity.mount(standing3, 3) && entity.mount(standing4, 4) && entity.mount(standing5, 5), "Three more stand in the bed");
         h.assertTrue(!entity.mount(fourth, 6) && !entity.mount(fourth, -1) && !entity.mount(fourth, 4), "There is no seat 6, and the standing places are taken");
         h.assertTrue(
            entity.seat(driver) == 0 && entity.seat(passenger) == 1 && entity.seat(bed) == 2 && entity.getControllingPassenger() == driver, "Seats and controlling passenger"
         );
         entity.control(passenger, new VehicleNetwork.Controls(entity.getId(), 0L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 0.0, "Input of a passenger is rejected");
         entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 1L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 1.0 && rig.engine().running(), "Driver input and engine start");

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         h.assertTrue(rig.speed() > 0.5, "The pickup moves: " + rig.speed());
         ArrayList<Vec3> anchors = new ArrayList<>();

         for (int s = 0; s < 3; s++) {
            anchors.add(manager.root(entity).worldPoint(entity.seatAnchor(s)));
         }

         h.assertTrue(anchors.get(2).subtract(anchors.get(0)).length() > 1.8, "The bed places are well behind the cab seats");

         for (Player rider : List.of(driver, passenger, bed, standing3, standing4, standing5)) {
            net.minecraft.world.phys.Vec3 dismount = entity.getDismountLocationForPassenger(rider);
            h.assertTrue(
               dismount != null && Double.isFinite(dismount.x) && dismount.subtract(entity.position()).length() > 1.5,
               "The occupant steps out beside the pickup: " + dismount
            );
         }

         driver.stopRiding();
         h.assertTrue(rig.input().parking() && rig.input().throttle() == 0.0, "Dismount releases propulsion and parks");
         passenger.stopRiding();
         bed.stopRiding();
         standing3.stopRiding();
         standing4.stopRiding();
         standing5.stopRiding();
         h.assertTrue(entity.getPassengers().isEmpty(), "Everyone is out");
         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         entity.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-toyota"
   )
   public static void toyotaIsEnteredByClickingItsBodyAndTheNearestFreeSeatTakesThePlayer(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = pickup(h, p, 0.0);

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         Player left = h.makeMockPlayer();
         Player right = h.makeMockPlayer();
         Player behind = h.makeMockPlayer();
         Player late = h.makeMockPlayer();
         aim(entity, manager, left, new Vec3(1.1, 1.4, 0.4), new Vec3(2.6, 1.9, 0.4));
         h.assertTrue(
            entity.interact(left, InteractionHand.MAIN_HAND).consumesAction() && entity.rig().open("door_left") && entity.seat(left) < 0,
            "A click on the left door opens it and seats nobody"
         );

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         Vec3 driverSeat = entity.seatAnchor(0).add(new Vec3(0.0, 0.4, 0.0));
         aim(entity, manager, left, driverSeat, new Vec3(2.6, driverSeat.y() + 0.1, driverSeat.z()));
         h.assertTrue(
            entity.interact(left, InteractionHand.MAIN_HAND).consumesAction() && entity.seat(left) == 0,
            "A click on the seat through the open door sits the player at the wheel: seat " + entity.seat(left)
         );
         aim(entity, manager, right, new Vec3(-1.1, 1.4, 0.4), new Vec3(-2.6, 1.9, 0.4));
         h.assertTrue(
            entity.interact(right, InteractionHand.MAIN_HAND).consumesAction() && entity.rig().open("door_right") && entity.seat(right) < 0,
            "A click on the right door opens it and seats nobody"
         );

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         Vec3 passengerSeat = entity.seatAnchor(1).add(new Vec3(0.0, 0.4, 0.0));
         aim(entity, manager, right, passengerSeat, new Vec3(-2.6, passengerSeat.y() + 0.1, passengerSeat.z()));
         h.assertTrue(
            entity.interact(right, InteractionHand.MAIN_HAND).consumesAction() && entity.seat(right) == 1,
            "A click on the seat through the open right door sits the player on the passenger seat: seat " + entity.seat(right)
         );
         aim(entity, manager, behind, new Vec3(0.1, 0.86, -1.7), new Vec3(0.1, 2.6, -4.4));
         h.assertTrue(
            entity.interact(behind, InteractionHand.MAIN_HAND).consumesAction() && entity.seat(behind) >= 2,
            "A click into the bed: a standing place, seat " + entity.seat(behind)
         );
         h.assertTrue(
            IvfFleetApi.forbidsHandheldWeapon(left) && IvfFleetApi.forbidsHandheldWeapon(right) && !IvfFleetApi.forbidsHandheldWeapon(behind),
            "The cab's seats keep the weapon out of the hands, the bed's places do not"
         );
         ArrayList<Player> more = new ArrayList<>();

         for (int i = 0; i < 3; i++) {
            Player player = h.makeMockPlayer();
            more.add(player);
            aim(entity, manager, player, new Vec3(0.0, 0.86, -2.0), new Vec3(0.0, 2.6, -4.4));
            entity.interact(player, InteractionHand.MAIN_HAND);
         }

         h.assertTrue(
            more.stream().allMatch(playerx -> entity.seat(playerx) >= 2) && entity.getPassengers().size() == 6,
            "Three more clicks fill the bed's four places: " + entity.getPassengers().size()
         );
         aim(entity, manager, late, driverSeat, new Vec3(2.6, driverSeat.y() + 0.1, driverSeat.z()));
         entity.interact(late, InteractionHand.MAIN_HAND);
         h.assertTrue(entity.seat(late) < 0 && entity.getPassengers().size() == 6, "Every seat is taken: nobody else gets in");
         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         entity.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-toyotabedplacesarestoodinonthefloorrider"
   )
   public static void toyotaBedPlacesAreStoodInOnTheFloorRidersAreNotPushedAndStepOutBesideTheBed(GameTestHelper h) {
      BlockPos p = track(h, 40, 0, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            HumveeEntity entity = pickup(h, p, -9.0);

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = entity.rig();
               Player driver = h.makeMockPlayer();
               h.assertTrue(entity.mount(driver, 0), "Driver");
               ArrayList<Player> standing = new ArrayList<>();

               for (int s = 2; s < 6; s++) {
                  Player rider = h.makeMockPlayer();
                  standing.add(rider);
                  h.assertTrue(entity.mount(rider, s), "Place " + s);
               }

               HumveeEntity.renderingRider = null;
               h.assertTrue(entity.shouldRiderSit(), "Nobody named: the default is sitting");
               HumveeEntity.renderingRider = driver;
               h.assertTrue(entity.shouldRiderSit(), "The driver sits");

               for (Player rider : standing) {
                  HumveeEntity.renderingRider = rider;
                  h.assertTrue(!entity.shouldRiderSit(), "A rider in the bed stands");
               }

               HumveeEntity.renderingRider = null;
               double startZ = entity.getZ();
               double peak = 0.0;

               for (int i = 0; i < 110; i++) {
                  entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
                  manager.tick();
                  peak = Math.max(peak, rig.speed());
               }

               h.assertTrue(
                  entity.getZ() - startZ > 25.0 && peak > 8.0, "The loaded pickup drives: " + (entity.getZ() - startZ) + " m, peak " + peak + " m/s"
               );
               BodyState root = manager.root(entity);

               for (int i = 0; i < 4; i++) {
                  Player rider = standing.get(i);
                  Vec3 feet = root.worldPoint(entity.seatAnchor(2 + i));
                  double error = Math.sqrt(
                     Math.pow(rider.getX() - feet.x(), 2.0) + Math.pow(rider.getY() - feet.y(), 2.0) + Math.pow(rider.getZ() - feet.z(), 2.0)
                  );
                  h.assertTrue(
                     error < 0.06, "Rider " + (2 + i) + " keeps his feet on the bed's floor while the pickup drives (not pushed, not sunk): off by " + error
                  );
                  h.assertTrue(rider.getY() - root.position().y() > 0.364, "His feet are above the chassis origin by the bed's height");
               }

               for (int i = 0; i < 4; i++) {
                  net.minecraft.world.phys.Vec3 dismount = entity.getDismountLocationForPassenger((LivingEntity)standing.get(i));
                  double side = HumveeVariant.TOYOTA.dismountSide(2 + i);
                  h.assertTrue(
                     dismount != null && (dismount.x - entity.getX()) * side > 1.4,
                     "Place " + (2 + i) + " steps out over his own side of the bed: " + dismount
                  );
                  h.assertTrue(level.noCollision((Entity)standing.get(i), AABB.ofSize(dismount.add(0.0, 0.9, 0.0), 0.6, 1.8, 0.6)), "...into free space");
               }

               for (Player rider : standing) {
                  rider.stopRiding();
               }

               driver.stopRiding();
               h.assertTrue(entity.getPassengers().isEmpty(), "Everyone is out");
               h.succeed();
            } finally {
               HumveeEntity.renderingRider = null;
               VehicleTestTerrain.release();
               entity.discard();
            }
         }
      );
   }

   private static void aim(HumveeEntity entity, VehicleWorld manager, Player player, Vec3 target, Vec3 from) {
      BodyState root = manager.root(entity);
      Vec3 t = root.worldPoint(target);
      Vec3 f = root.worldPoint(from);
      player.setPos(f.x(), f.y() - player.getEyeHeight(), f.z());
      player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(t.x(), t.y(), t.z()));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-toyotadrivesstraightonrealblocksstopsand"
   )
   public static void toyotaDrivesStraightOnRealBlocksStopsAndFallsAsleep(GameTestHelper h) {
      BlockPos p = track(h, 120, 0, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         HumveeEntity entity = pickup(h, p, -10.0);

         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            Player driver = h.makeMockPlayer();
            h.assertTrue(entity.mount(driver, 0), "Driver");

            for (int i = 0; i < 40; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 0.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
            }

            double startZ = entity.getZ();
            double peak = 0.0;

            for (int i = 0; i < 90; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 100 + i, 1.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
               peak = Math.max(peak, rig.speed());
            }

            h.assertTrue(!manager.held(entity), "Terrain was available all the way");
            h.assertTrue(entity.getZ() - startZ > 30.0 && peak > 8.0, "It drove: " + (entity.getZ() - startZ) + " m, peak " + peak + " m/s");
            h.assertTrue(Math.abs(entity.getX() - (p.getX() + 0.5)) < 0.3, "Straight: x offset " + (entity.getX() - (p.getX() + 0.5)));
            BodyState root = manager.physics().state(rig.car().chassis());
            h.assertTrue(root.rotation().rotate(Vec3.Y).y() > 0.99, "Upright");
            h.assertTrue(entity.getBoundingBox().getZsize() > 6.0 && entity.getBoundingBox().getYsize() > 1.9, "Entity box covers the real hull: " + entity.getBoundingBox());
            driver.stopRiding();

            for (int i = 0; i < 170; i++) {
               manager.tick();
            }

            h.assertTrue(rig.speed() < 0.2, "The departure brake stops it: " + rig.speed());

            for (int i = 0; i < 80 && !manager.physics().sleeping(rig.car().chassis()); i++) {
               manager.tick();
            }

            h.assertTrue(manager.physics().sleeping(rig.car().chassis()), "The parked pickup sleeps");
            h.succeed();
         } finally {
            VehicleTestTerrain.release();
            entity.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-toyotadrivesontoaoneblockstepofrealblock"
   )
   public static void toyotaDrivesOntoAOneBlockStepOfRealBlocksInArcadeMode(GameTestHelper h) {
      BlockPos p = track(h, 40, 1, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
         HumveeEntity entity = pickup(h, p, -9.0);

         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            Player driver = h.makeMockPlayer();
            h.assertTrue(entity.mount(driver, 0), "Driver");
            boolean climbed = false;
            double top = Double.NaN;
            double z = 0.0;
            double slowest = Double.MAX_VALUE;

            for (int i = 0; i < 500; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
               climbed |= rig.car().ledgeClimbing();
               BodyState root = manager.physics().state(rig.car().chassis());
               z = root.position().z() - p.getZ();
               if (climbed && z < 18.0) {
                  slowest = Math.min(slowest, rig.speed());
               }

               if (z > 20.0 && Double.isNaN(top)) {
                  top = root.position().y() - p.getY();
               }

               if (z > 20.0 && !rig.car().ledgeClimbing()) {
                  break;
               }
            }

            h.assertTrue(!manager.held(entity), "The vehicle had terrain all the way");
            h.assertTrue(rig.climbAssist() && climbed, "The climb assist carried the pickup over the block");
            h.assertTrue(!Double.isNaN(top) && top > 0.95 && top < 1.25, "The pickup stands on the one-block step: " + top + " at z=" + z);
            h.assertTrue(slowest > 3.0, "It does not stop at the block: slowest " + slowest + " m/s");
            h.assertTrue(!rig.car().ledgeClimbing() && !manager.physics().ghostingWalls(rig.car().chassis()), "Nothing stays ghosted after the climb");
            h.succeed();
         } finally {
            VehicleTestTerrain.release();
            entity.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-toyotastopsataoneblockstepinrealisticmod"
   )
   public static void toyotaCrawlsUpAOneBlockStepInRealisticMode(GameTestHelper h) {
      BlockPos p = track(h, 40, 1, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         VehicleSettingsService.apply(level.getServer(), VehicleMode.REALISTIC, "game test");
         HumveeEntity entity = pickup(h, p, -9.0);

         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            Player driver = h.makeMockPlayer();
            h.assertTrue(entity.mount(driver, 0), "Driver");
            double z = 0.0;
            double height = 0.0;
            boolean climbed = false;

            for (int i = 0; i < 400; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
               climbed |= rig.car().ledgeClimbing();
               BodyState root = manager.physics().state(rig.car().chassis());
               z = root.position().z() - p.getZ();
               height = root.position().y() - p.getY();
            }

            h.assertTrue(rig.climbAssist() && rig.climbGentle() && climbed, "Realistic mode carries it with the gentle climb");
            h.assertTrue(z > 10.5 && height > 0.7, "The pickup is up on the block: z=" + z + ", height " + height);
            h.succeed();
         } finally {
            VehicleTestTerrain.release();
            VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
            entity.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-toyotadrivesoverasingleblockbetweenitswh"
   )
   public static void toyotaDrivesOverASingleBlockBetweenItsWheels(GameTestHelper h) {
      BlockPos p = track(h, 40, 0, true);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
            HumveeEntity entity = pickup(h, p, -9.0);

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = entity.rig();
               Player driver = h.makeMockPlayer();
               h.assertTrue(entity.mount(driver, 0), "Driver");
               double maximumHeight = 0.0;
               double z = 0.0;
               boolean climbed = false;

               for (int i = 0; i < 500; i++) {
                  entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
                  manager.tick();
                  BodyState root = manager.physics().state(rig.car().chassis());
                  maximumHeight = Math.max(maximumHeight, root.position().y() - p.getY());
                  z = root.position().z() - p.getZ();
                  climbed |= rig.car().ledgeClimbing();
                  if (z > 22.0 && !rig.car().ledgeClimbing()) {
                     break;
                  }
               }

               h.assertTrue(climbed, "Arcade detects the cube ahead of the bumper");
               h.assertTrue(maximumHeight > 0.8 && z > 21.0, "The pickup rises and drives over: height=" + maximumHeight + ", z=" + z);
               h.assertTrue(
                  !rig.car().ledgeClimbing() && !manager.physics().ghostingWalls(rig.car().chassis()), "Collision exceptions end after passing the block"
               );
               h.assertTrue(level.getBlockState(p.offset(0, 0, 12)).is(Blocks.STONE), "The obstacle remains a real stone block");
               h.succeed();
            } finally {
               VehicleTestTerrain.release();
               entity.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-toyota"
   )
   public static void toyotaSaveAndLoadKeepVariantDamageSeatsAndLooseParts(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity original = pickup(h, p, 0.0);
      HumveeEntity restored = null;

      try {
         DamageSource source = level.damageSources().generic();
         original.damagePart(HumveeDamage.Part.LEFT_REAR, 300.0, source);
         original.damagePart(HumveeDamage.Part.RIGHT_FRONT, HumveeDamage.Part.RIGHT_FRONT.failureJoules + 10.0, source);
         Player rider = h.makeMockPlayer();
         h.assertTrue(original.mount(rider, 2), "A bed passenger");
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         h.assertTrue(original.rig().debrisBodies().size() == 1, "A wheel is loose: " + original.rig().debrisBodies().size());
         CompoundTag saved = original.saveWithoutId(new CompoundTag());
         h.assertTrue(saved.getString("IvfVariant").equals("toyota"), "The variant is saved by its id: " + saved.getString("IvfVariant"));
         h.assertTrue(saved.getList("IvfRotation", 6).size() == 4 && saved.getList("IvfSeats", 10).size() == 1, "Rotation and the seated rider are saved");
         original.remove(RemovalReason.UNLOADED_TO_CHUNK);
         h.assertTrue(!manager.contains(original), "Unload-style removal detaches the vehicle");
         saved.putUUID("UUID", UUID.randomUUID());
         restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         restored.load(saved);
         level.addFreshEntity(restored);
         manager = VehicleWorld.get(level);
         HumveeRig rig = manager.ensure(restored).rig();
         h.assertTrue(restored.variant() == HumveeVariant.TOYOTA && restored.livery() == HumveeLivery.GREEN, "Appearance");
         h.assertTrue(
            restored.damageState().broken(HumveeDamage.Part.RIGHT_FRONT) && !restored.damageState().broken(HumveeDamage.Part.LEFT_REAR), "Damage state"
         );
         h.assertTrue((restored.damageState().puncturedMask() & HumveeDamage.Part.LEFT_REAR.bit()) != 0, "The punctured wheel stays punctured");
         h.assertTrue(rig.debrisBodies().size() == 1, "The wheel is still loose after loading");
         h.assertTrue(restored.seatMap().containsValue(2), "The bed seat assignment survives the save");

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         h.assertTrue(
            !manager.held(restored) && manager.physics().state(rig.car().chassis()).rotation().rotate(Vec3.Y).y() > 0.99,
            "The loaded pickup stands on the floor"
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            restored.writeSpawnData(buffer);
            h.assertTrue(buffer.readVarInt() == HumveeVariant.TOYOTA.ordinal() && buffer.readVarInt() == HumveeLivery.GREEN.ordinal(), "Appearance header");
            VehicleNetwork.State spawn = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               buffer.readableBytes() == 0
                  && spawn.variant() == HumveeVariant.TOYOTA
                  && spawn.broken() == restored.damageState().brokenMask()
                  && spawn.punctured() == restored.damageState().puncturedMask(),
               "Damaged topology in the spawn payload"
            );
            h.assertTrue(spawn.bodies().size() == rig.bodies().size(), "Every body is in the payload");
         } finally {
            buffer.release();
         }

         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         original.discard();
         if (restored != null) {
            restored.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-toyota"
   )
   public static void toyotaPacketsRoundTripWithFourWheelsSixGearsAndAPuncturedWheel(GameTestHelper h) {
      UUID uuid = UUID.randomUUID();
      Quat q = Quat.axisAngle(new Vec3(1.0, 2.0, 3.0), 0.7);

      try (
         PhysicsWorld world = new PhysicsWorld();
         HumveeRig rig = new HumveeRig(
            world,
            "humvee/" + uuid,
            new Vec3(2.9999999E7, 70.0, -2.9999999E7),
            q,
            HumveeRig.InternalContacts.DISABLED,
            HumveeRig.PanelsMode.ARTICULATED,
            HumveeVariant.TOYOTA
         );
      ) {
         h.assertTrue(rig.bodies().size() == 11 && HumveeSnapshotLayout.parts(HumveeVariant.TOYOTA).size() == 11, "Stable indexed body inventory: 11");
         int punctured = HumveeDamage.Part.LEFT_REAR.bit() | HumveeDamage.Part.RIGHT_FRONT.bit();
         VehicleNetwork.State packet = new VehicleNetwork.State(
            42,
            uuid,
            120L,
            world.snapshot().bodies(),
            Map.of(uuid, 0),
            true,
            2100.0F,
            6,
            false,
            false,
            22.0F,
            0,
            false,
            HumveeVariant.TOYOTA,
            HumveeLivery.GREEN,
            1.0F,
            0.0F,
            HumveeDamage.Part.RIGHT_REAR.bit(),
            punctured
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            VehicleNetwork.encodeState(packet, buffer);
            int bytes = buffer.readableBytes();
            h.assertTrue(bytes < 1000, "Indexed packet stays small: " + bytes);
            VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               decoded.variant() == HumveeVariant.TOYOTA && decoded.gear() == 6 && decoded.punctured() == punctured && decoded.doors() == 0, "Header fields"
            );

            for (Entry<String, BodyState> entry : packet.bodies().entrySet()) {
               BodyState a = entry.getValue();
               BodyState b = decoded.bodies().get(entry.getKey());
               h.assertTrue(a.position().subtract(b.position()).length() < 1.0E-5, "Relative pose precision at the world border");
               h.assertTrue(a.centerOfMass().subtract(b.centerOfMass()).length() < 1.0E-5, "Material-derived COM precision");
            }

            LoggerFactory.getLogger(ToyotaGameTests.class).info("IVF indexed Toyota state bytes={}", bytes);
         } finally {
            buffer.release();
         }

         boolean var29 = false;

         try {
            new VehicleNetwork.State(
               42,
               uuid,
               120L,
               world.snapshot().bodies(),
               Map.of(),
               true,
               2100.0F,
               7,
               false,
               false,
               0.0F,
               0,
               false,
               HumveeVariant.TOYOTA,
               HumveeLivery.GREEN,
               0.0F,
               0.0F,
               0,
               0
            );
         } catch (IllegalArgumentException var25) {
            var29 = true;
         }

         h.assertTrue(var29, "A seventh gear does not exist");
         var29 = false;

         try {
            new VehicleNetwork.State(
               42,
               uuid,
               120L,
               world.snapshot().bodies(),
               Map.of(),
               true,
               750.0F,
               1,
               false,
               false,
               0.0F,
               0,
               false,
               HumveeVariant.TOYOTA,
               HumveeLivery.GREEN,
               0.0F,
               0.0F,
               0,
               HumveeDamage.Part.HATCH1.bit()
            );
         } catch (IllegalArgumentException var24) {
            var29 = true;
         }

         h.assertTrue(var29, "Only wheels can be punctured");
         h.succeed();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-toyota"
   )
   public static void toyotaHitsExplosionsAndDestructionNeverThrowAndReleaseEverything(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = pickup(h, p, 0.0);
      HumveeEntity keeper = HumveeEntity.spawn(
         level, p.getX() + 9, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
      );
      h.assertTrue(keeper != null, "Second pickup");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         List<BodyHandle> bodies = List.copyOf(rig.bodies());

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         Player shooter = h.makeMockPlayer();
         DamageSource projectile = level.damageSources().mobProjectile(shooter, shooter);

         for (int i = 0; i < 6; i++) {
            entity.hurt(projectile, 6.0F);
         }

         entity.hurt(level.damageSources().generic(), 8.0F);
         entity.hurt(level.damageSources().explosion(null, null), 10.0F);
         entity.hurt(level.damageSources().arrow(new Arrow(level, shooter), shooter), 12.0F);

         for (int i = 0; i < 10; i++) {
            manager.tick();
         }

         BallisticDamage.blast(entity, manager.root(entity).worldPoint(new Vec3(2.5, 1.2, 0.0)), 9000.0, level.damageSources().generic());

         for (int i = 0; i < 10; i++) {
            manager.tick();
         }

         h.assertTrue(!entity.isRemoved(), "A few hits do not destroy the pickup");

         for (HumveeDamage.Part part : List.of(
            HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.RIGHT_FRONT, HumveeDamage.Part.LEFT_REAR, HumveeDamage.Part.RIGHT_REAR
         )) {
            entity.damagePart(part, part.failureJoules + 1.0, projectile);
         }

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         h.assertTrue(
            !entity.isRemoved() && rig.debrisBodies().size() >= 4 && rig.debrisBodies().size() <= 6,
            "The wheels (and, hit by that much, the doors) are loose bodies: " + rig.debrisBodies().size()
         );
         Player driver = h.makeMockPlayer();
         entity.mount(driver, 0);
         entity.applyWeaponDamage(1000.0F, level.damageSources().generic());
         h.assertTrue(entity.isRemoved(), "The hull reserve is gone: the pickup is destroyed");

         for (BodyHandle handle : bodies) {
            boolean rejected = false;

            try {
               manager.physics().definition(handle);
            } catch (IllegalArgumentException var18) {
               rejected = true;
            }

            h.assertTrue(rejected, "Native bodies are released after destruction");
         }

         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         if (!entity.isRemoved()) {
            entity.discard();
         }

         keeper.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-toyota"
   )
   public static void toyotaIsPackedIntoItsItemWithTheWrenchAndSpawnsAgainFromIt(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = pickup(h, p, 0.0);
      HumveeEntity again = null;

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         entity.damagePart(HumveeDamage.Part.RIGHT_REAR, 300.0, level.damageSources().generic());
         Player player = h.makeMockPlayer();
         ItemStack wrench = new ItemStack((ItemLike)VehicleRegistry.WRENCH.get());
         player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
         player.setShiftKeyDown(true);
         Vec3 target = manager.root(entity).worldPoint(new Vec3(1.15, 1.4, 0.3));
         player.setPos(target.x() + 1.8, target.y() - player.getEyeHeight(), target.z());
         player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(target.x(), target.y(), target.z()));
         boolean packed = entity.hurt(level.damageSources().playerAttack(player), 1.0F);
         h.assertTrue(packed && entity.isRemoved(), "Sneak + punch with the wrench packs the pickup");
         ItemStack stack = ItemStack.EMPTY;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(VehicleRegistry.vehicleItem(HumveeVariant.TOYOTA, HumveeLivery.GREEN))) {
               stack = s;
            }
         }

         h.assertTrue(!stack.isEmpty(), "The ivf:toyota item is in the inventory");
         h.assertTrue(stack.getTag() != null && stack.getTag().contains("IvfStoredDamage"), "The damage travels in the item");
         h.assertTrue(stack.getHoverName().getString().length() > 0, "The item has a name");
         again = HumveeEntity.spawn(level, p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN);
         h.assertTrue(again != null, "It spawns again");
         again.restoreStoredEquipment(stack);
         h.assertTrue((again.damageState().puncturedMask() & HumveeDamage.Part.RIGHT_REAR.bit()) != 0, "...with its puncture");
         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         if (!entity.isRemoved()) {
            entity.discard();
         }

         if (again != null) {
            again.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-lifecycle"
   )
   public static void toyotaChunkUnloadAndClientRemovalFreeItsFourWheels(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity keeper = pickup(h, p, -5.0);
      HumveeEntity leaving = HumveeEntity.spawn(
         level, p.getX() + 9, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
      );
      h.assertTrue(leaving != null, "Second pickup");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         manager.tick();
         List<BodyHandle> handles = leaving.rig().bodies();
         long before = manager.physics().stepIndex();
         leaving.setRemoved(RemovalReason.UNLOADED_TO_CHUNK);
         h.assertTrue(!manager.contains(leaving), "Unload-style removal detaches the pickup");

         for (BodyHandle handle : handles) {
            boolean rejected = false;

            try {
               manager.physics().definition(handle);
            } catch (IllegalArgumentException var20) {
               rejected = true;
            }

            h.assertTrue(rejected, "Native bodies are released");
         }

         for (int i = 0; i < 3; i++) {
            manager.tick();
         }

         h.assertTrue(manager.physics().stepIndex() == before + 18L, "The remaining pickup keeps stepping 6 times per tick");
         HumveeEntity third = HumveeEntity.spawn(
            level, p.getX() + 9, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
         );
         h.assertTrue(third != null, "A reloaded pickup is accepted");
         List<BodyHandle> thirdBodies = third.rig().bodies();
         third.setRemoved(RemovalReason.DISCARDED);
         third.onClientRemoval();
         third.onClientRemoval();

         for (BodyHandle handle : thirdBodies) {
            boolean rejected = false;

            try {
               manager.physics().definition(handle);
            } catch (IllegalArgumentException var19) {
               rejected = true;
            }

            h.assertTrue(rejected, "Client removal frees the bodies");
         }

         long dynamic = manager.physics().snapshot().bodies().keySet().stream().filter(id -> id.startsWith("humvee/")).count();
         h.assertTrue(dynamic == keeper.rig().bodies().size(), "No leaked bodies: " + dynamic + HumveeGameTests.foreignVehicles(level, manager, keeper));
         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         keeper.discard();
         if (!leaving.isRemoved()) {
            leaving.discard();
         }
      }
   }
}
