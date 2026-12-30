package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleInteraction;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSnapshotLayout;
import ivf.humvee.HumveeVariant;
import ivf.humvee.M939Spec;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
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
public final class M939GameTests {
   private M939GameTests() {
   }

   private static BlockPos track(GameTestHelper h, int length, int step, boolean singleBlock) {
      return VehicleTestTerrain.track(h, length, step, singleBlock);
   }

   private static HumveeEntity truck(GameTestHelper h, BlockPos p, double dz) {
      HumveeEntity e = HumveeEntity.spawn(
         h.getLevel(), p.getX() + 0.5, p.getY() + M939Spec.ROOT_GROUND + 0.1, p.getZ() + dz, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN
      );
      h.assertTrue(e != null, "The truck must spawn on a clear floor");
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-m939"
   )
   public static void m939IsRegisteredSpawnsMountsTheCabSeatsAndOnlyTheDriverControlsIt(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      ResourceLocation item = ForgeRegistries.ITEMS.getKey(VehicleRegistry.vehicleItem(HumveeVariant.M939, HumveeLivery.GREEN));
      h.assertTrue(item != null && item.toString().equals("ivf:m939"), "The item is ivf:m939: " + item);
      h.assertTrue(HumveeVariant.M939.liveries().size() == 4, "Round 186: the four paints of the owner's model");
      HumveeEntity entity = truck(h, p, 0.0);

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         h.assertTrue(entity.variant() == HumveeVariant.M939 && rig.variant() == HumveeVariant.M939, "Variant");
         h.assertTrue(rig.car().wheels().size() == 6 && rig.bodies().size() == 13, "Six wheels, 13 bodies: " + rig.bodies().size());
         double mass = rig.bodies().stream().mapToDouble(b -> manager.physics().definition(b).mass().mass()).sum();
         h.assertTrue(Math.abs(mass - 9500.0) < 1.0E-6, "All physical bodies must sum to the curb mass: " + mass);
         Player driver = h.makeMockPlayer();
         Player right = h.makeMockPlayer();
         Player middle = h.makeMockPlayer();
         Player fourth = h.makeMockPlayer();
         Player stranger = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), "The driver gets in");
         h.assertTrue(rig.open("door_left"), "Mounting opens the driver's door");
         h.assertTrue(!entity.mount(stranger, 0), "The driver's seat is taken");
         h.assertTrue(entity.mount(right, 1) && rig.open("door_right"), "The right-hand passenger gets in through the right door");
         h.assertTrue(entity.mount(middle, 2), "The middle seat");
         h.assertTrue(
            !entity.mount(fourth, -1) && !entity.mount(fourth, HumveeVariant.M939.seats().size()) && !entity.mount(fourth, 2),
            "There is no seat -1 or one past the last, and the middle one is taken"
         );
         h.assertTrue(
            entity.seat(driver) == 0 && entity.seat(right) == 1 && entity.seat(middle) == 2 && entity.getControllingPassenger() == driver, "Seats and controlling passenger"
         );
         entity.control(right, new VehicleNetwork.Controls(entity.getId(), 0L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 0.0, "A passenger's input is rejected");
         entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 1L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 1.0 && rig.engine().running(), "Driver input and engine start");

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         h.assertTrue(manager.physics().state(rig.car().chassis()).linearVelocity().z() > 0.2 || rig.speed() > 0.2, "The truck moves: " + rig.speed());
         h.assertTrue(Math.abs(manager.physics().hingeAngle(rig.doors().get(0).hinge().id())) > 0.15, "The open door moves as a hinged body");
         ArrayList<Vec3> seatPoints = new ArrayList<>();

         for (int s = 0; s < 3; s++) {
            seatPoints.add(manager.root(entity).worldPoint(entity.seatAnchor(s)));
         }

         h.assertTrue(
            seatPoints.get(0).x() > seatPoints.get(2).x() && seatPoints.get(2).x() > seatPoints.get(1).x()
               || seatPoints.get(0).x() < seatPoints.get(2).x() && seatPoints.get(2).x() < seatPoints.get(1).x(),
            "Driver and right passenger on opposite sides"
         );

         for (Player rider : List.of(driver, right, middle)) {
            net.minecraft.world.phys.Vec3 dismount = entity.getDismountLocationForPassenger(rider);
            h.assertTrue(
               dismount != null && Double.isFinite(dismount.x) && Math.abs(dismount.x - entity.getX()) > 1.3,
               "The occupant steps out beside the truck: " + dismount
            );
         }

         driver.stopRiding();
         h.assertTrue(rig.input().parking() && rig.input().throttle() == 0.0, "Dismount releases propulsion and parks");
         right.stopRiding();
         middle.stopRiding();
         h.assertTrue(entity.getPassengers().isEmpty(), "Everyone is out");
         h.succeed();
      } finally {
         VehicleTestTerrain.release();
         entity.discard();
      }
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
      batch = "ivf-m939seatsnineteenriderswhositwheretheirs"
   )
   public static void m939SeatsNineteenRidersWhoSitWhereTheirSeatIsStepOutBesideTheTruckAndTheFullTruckDrives(GameTestHelper h) {
      BlockPos p = track(h, 80, 0, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            HumveeEntity entity = truck(h, p, -9.0);

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = entity.rig();
               ArrayList<Player> riders = new ArrayList<>();
               int seatCount = HumveeVariant.M939.seats().size();
               h.assertTrue(seatCount == 27, "3 cab seats, 9 + 9 bench places and 6 places to stand in the aisle");

               for (int i = 0; i < seatCount; i++) {
                  Player rider = h.makeMockPlayer();
                  riders.add(rider);
                  h.assertTrue(entity.mount(rider, i), "Seat " + i + " takes its rider");
               }

               h.assertTrue(
                  entity.getPassengers().size() == seatCount && entity.seatMap().size() == seatCount && new HashSet<>(entity.seatMap().values()).size() == seatCount,
                  "A full truck: every rider in a different seat"
               );

               for (int i = 0; i < seatCount; i++) {
                  h.assertTrue(
                     IvfFleetApi.forbidsHandheldWeapon((Entity)riders.get(i)) == i < M939Spec.CAB_SEAT_COUNT,
                     "Seat " + i + ": a weapon in the hands is " + (i < M939Spec.CAB_SEAT_COUNT ? "forbidden" : "allowed")
                  );
               }

               h.assertTrue(!IvfFleetApi.forbidsHandheldWeapon(h.makeMockPlayer()), "A player who rides nothing is not forbidden");
               Player extra = h.makeMockPlayer();

               for (int s = -1; s <= seatCount; s++) {
                  h.assertTrue(!entity.mount(extra, s), "There is no free seat " + s);
               }

               h.assertTrue(entity.getControllingPassenger() == riders.get(0), "Only seat 0 drives");
               double startZ = entity.getZ();
               double speed = 0.0;

               for (int i = 0; i < 170; i++) {
                  entity.control(riders.get(0), new VehicleNetwork.Controls(entity.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
                  manager.tick();
                  speed = Math.max(speed, rig.speed());
               }

               h.assertTrue(!manager.held(entity), "Terrain was available all the way");
               h.assertTrue(
                  entity.getZ() - startZ > 25.0 && speed > 6.0, "The full truck drives: " + (entity.getZ() - startZ) + " m, peak " + speed + " m/s"
               );
               h.assertTrue(manager.physics().state(rig.car().chassis()).rotation().rotate(Vec3.Y).y() > 0.99, "Upright");
               BodyState root = manager.root(entity);

               for (int i = 0; i < seatCount; i++) {
                  Player rider = riders.get(i);
                  Vec3 expected = root.worldPoint(entity.seatAnchor(i).add(HumveeVariant.M939.riderOffset(i)));
                  double error = Math.sqrt(
                     Math.pow(rider.getX() - expected.x(), 2.0)
                        + Math.pow(rider.getY() - expected.y(), 2.0)
                        + Math.pow(rider.getZ() - expected.z(), 2.0)
                  );
                  h.assertTrue(error < 0.06, "Rider " + i + " is held at his seat (hip 0.75 m above his feet): off by " + error);
               }

               for (int i = 0; i < seatCount; i++) {
                  net.minecraft.world.phys.Vec3 dismount = entity.getDismountLocationForPassenger((LivingEntity)riders.get(i));
                  double side = HumveeVariant.M939.dismountSide(i);
                  h.assertTrue(
                     dismount != null && Double.isFinite(dismount.x) && (dismount.x - entity.getX()) * side > 1.5,
                     "Rider " + i + " steps out beside the truck, on his own side, not into the body: " + dismount
                  );
                  AABB feet = AABB.ofSize(dismount.add(0.0, 0.9, 0.0), 0.6, 1.8, 0.6);
                  h.assertTrue(level.noCollision((Entity)riders.get(i), feet), "Rider " + i + " lands in free space");
               }

               for (Player rider : riders) {
                  rider.stopRiding();
               }

               h.assertTrue(entity.getPassengers().isEmpty() && entity.seatMap().isEmpty(), "Everyone is out");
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
      timeoutTicks = 100,
      batch = "ivf-m939"
   )
   public static void m939BenchPlacesAreEnteredByClickingThemOrTheBedsHullAndTheCabHullTakesNobody(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = truck(h, p, 0.0);

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         Player above = h.makeMockPlayer();
         Player side = h.makeMockPlayer();
         Player cab = h.makeMockPlayer();
         Player behind = h.makeMockPlayer();
         Vec3 seat = entity.seatAnchor(6);
         aim(entity, manager, above, seat.add(new Vec3(0.0, 0.3, 0.0)), seat.add(new Vec3(0.0, 3.0, 0.0)));
         HumveePicker.Hit target = VehicleInteraction.target(entity, above, true);
         h.assertTrue(target != null && target.kind() == HumveePicker.Kind.SEAT && target.seat() == 6, "The ray down into place 6 hits its click box: " + target);
         entity.interact(above, InteractionHand.MAIN_HAND);
         h.assertTrue(entity.seat(above) == 6, "Clicking the place seats the player there: " + entity.seat(above));
         aim(entity, manager, side, new Vec3(1.2, 2.0, -1.5), new Vec3(3.5, 2.2, -1.5));
         entity.interact(side, InteractionHand.MAIN_HAND);
         int taken = entity.seat(side);
         Vec3 anchor = taken < 0 ? null : entity.seatAnchor(taken);
         h.assertTrue(
            taken >= 3 && taken <= 10 && taken != 6 && Math.abs(anchor.z() + 1.5) < 0.6,
            "A click on the bed's left wall takes the nearest free place on that side: seat " + taken
         );
         Player other = h.makeMockPlayer();
         aim(entity, manager, other, new Vec3(-1.2, 2.0, -3.0), new Vec3(-3.5, 2.2, -3.0));
         entity.interact(other, InteractionHand.MAIN_HAND);
         int right = entity.seat(other);
         h.assertTrue(
            right >= 11 && right <= 18 && Math.abs(entity.seatAnchor(right).z() + 3.0) < 0.6, "...and on the right wall the right bench: seat " + right
         );
         aim(entity, manager, cab, new Vec3(1.3, 2.0, 1.5), new Vec3(3.5, 2.2, 1.5));
         entity.interact(cab, InteractionHand.MAIN_HAND);
         h.assertTrue(entity.seat(cab) < 0 && entity.rig().open("door_left"), "A click on the cab's left door opens it and takes nobody");
         Player passenger = h.makeMockPlayer();
         aim(entity, manager, passenger, new Vec3(-1.3, 2.0, 1.5), new Vec3(-3.5, 2.2, 1.5));
         entity.interact(passenger, InteractionHand.MAIN_HAND);
         h.assertTrue(entity.seat(passenger) < 0 && entity.rig().open("door_right"), "A click on the cab's right door opens it and takes nobody");

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         Vec3 rightSeat = entity.seatAnchor(1).add(new Vec3(0.0, 0.4, 0.0));
         aim(entity, manager, passenger, rightSeat, new Vec3(-3.5, rightSeat.y() + 0.1, rightSeat.z()));
         entity.interact(passenger, InteractionHand.MAIN_HAND);
         h.assertTrue(
            entity.seat(passenger) == 1, "A click on the seat through the open right door sits the right-hand passenger: seat " + entity.seat(passenger)
         );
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
      batch = "ivf-m939"
   )
   public static void m939CargoOnTheBedTakesTheStandingPlacesAwayAndGivesThemBackWhenItIsGone(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = truck(h, p, 0.0);

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         double[] bed = IvfFleetApi.cargoBed(entity);
         h.assertTrue(
            bed != null && bed.length == 4 && bed[1] > bed[2] && bed[3] > 0.3 && bed[0] > 0.3,
            "The truck has a cargo bed (floor, front z, rear z, half width): " + Arrays.toString(bed)
         );
         Vec3 middle = new Vec3(0.0, bed[0], (bed[1] + bed[2]) / 2.0);
         net.minecraft.world.phys.Vec3 world = IvfFleetApi.worldPoint(entity, middle.x(), middle.y(), middle.z());
         Vec3 expected = manager.root(entity).worldPoint(middle);
         h.assertTrue(
            world != null
               && Math.abs(world.x - expected.x()) < 1.0E-6
               && Math.abs(world.y - expected.y()) < 1.0E-6
               && Math.abs(world.z - expected.z()) < 1.0E-6,
            "worldPoint is the root's world point: " + world
         );
         float yaw = IvfFleetApi.headingYaw(entity);
         h.assertTrue(!Float.isNaN(yaw) && Math.abs(yaw) < 2.0F, "The truck was spawned facing +z: yaw " + yaw);
         h.assertTrue(IvfFleetApi.speed(entity) < 0.3, "Standing: " + IvfFleetApi.speed(entity));
         int standing = M939Spec.FIRST_STANDING_SEAT;
         Player rider = h.makeMockPlayer();
         Player onBench = h.makeMockPlayer();
         Player late = h.makeMockPlayer();
         h.assertTrue(entity.mount(rider, standing) && entity.seat(rider) == standing, "Without cargo the aisle is a place to stand in");
         IvfFleetApi.setCargo(entity, 4);
         h.assertTrue(entity.cargo() == 4 && entity.seat(rider) < 0 && !entity.getPassengers().contains(rider), "Loading cargo lets the rider in the aisle go");

         for (int s = standing; s < HumveeVariant.M939.seats().size(); s++) {
            h.assertTrue(entity.seatBlocked(s) && !entity.mount(late, s), "The standing place " + s + " is taken away by the cargo");
         }

         h.assertTrue(!entity.seatBlocked(3) && entity.mount(onBench, 3), "A bench place is not touched by the cargo");
         Vec3 seat = entity.seatAnchor(standing);
         Player peeker = h.makeMockPlayer();
         aim(entity, manager, peeker, seat.add(new Vec3(0.0, 0.3, 0.0)), seat.add(new Vec3(0.0, 3.0, 0.0)));
         HumveePicker.Hit target = VehicleInteraction.target(entity, peeker, true);
         h.assertTrue(
            target == null || target.kind() != HumveePicker.Kind.SEAT || target.seat() != standing,
            "With cargo on board a click on the aisle takes nobody: " + target
         );
         IvfFleetApi.setCargo(entity, 0);
         h.assertTrue(entity.cargo() == 0 && !entity.seatBlocked(standing) && entity.mount(late, standing), "Unloading gives the standing places back");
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
      batch = "ivf-m939"
   )
   public static void toyotaBedTakesCratesAndGivesTheStandingPlacesAwayAndBack(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + 0.06 + 0.1, p.getZ(), 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
      );
      h.assertTrue(entity != null, "The pickup must spawn on a clear floor");

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         double[] bed = IvfFleetApi.cargoBed(entity);
         h.assertTrue(
            bed != null && bed.length == 4 && bed[1] > bed[2] && bed[1] - bed[2] > 1.0 && bed[3] > 0.3 && Math.abs(bed[0] - 0.864) < 1.0E-9,
            "The pickup has a cargo bed (floor, front z, rear z, half width): " + Arrays.toString(bed)
         );
         int standing = 2;
         Player rider = h.makeMockPlayer();
         Player cab = h.makeMockPlayer();
         Player late = h.makeMockPlayer();
         h.assertTrue(entity.mount(rider, standing) && entity.seat(rider) == standing, "Without cargo the bed is a place to stand in");
         IvfFleetApi.setCargo(entity, 4);
         h.assertTrue(entity.cargo() == 4 && entity.seat(rider) < 0 && !entity.getPassengers().contains(rider), "Loading cargo lets the rider in the bed go");

         for (int s = standing; s < HumveeVariant.TOYOTA.seats().size(); s++) {
            h.assertTrue(entity.seatBlocked(s) && !entity.mount(late, s), "The standing place " + s + " is taken away by the cargo");
         }

         h.assertTrue(!entity.seatBlocked(1) && entity.mount(cab, 1), "A cab seat is not touched by the cargo");
         IvfFleetApi.setCargo(entity, 0);
         h.assertTrue(entity.cargo() == 0 && !entity.seatBlocked(standing) && entity.mount(late, standing), "Unloading gives the standing places back");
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
      batch = "ivf-m939drivesstraightonrealblocksstopsandfa"
   )
   public static void m939DrivesStraightOnRealBlocksStopsAndFallsAsleep(GameTestHelper h) {
      BlockPos p = track(h, 60, 0, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         HumveeEntity entity = truck(h, p, -10.0);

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

            for (int i = 0; i < 150; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 100 + i, 1.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
               peak = Math.max(peak, rig.speed());
            }

            h.assertTrue(!manager.held(entity), "Terrain was available all the way");
            h.assertTrue(entity.getZ() - startZ > 30.0 && peak > 8.0, "It drove: " + (entity.getZ() - startZ) + " m, peak " + peak + " m/s");
            h.assertTrue(Math.abs(entity.getX() - (p.getX() + 0.5)) < 0.3, "Straight: x offset " + (entity.getX() - (p.getX() + 0.5)));
            BodyState root = manager.physics().state(rig.car().chassis());
            h.assertTrue(root.rotation().rotate(Vec3.Y).y() > 0.99, "Upright");
            h.assertTrue(entity.getBoundingBox().getZsize() > 6.5 && entity.getBoundingBox().getYsize() > 2.2, "Entity box covers the real hull: " + entity.getBoundingBox());
            driver.stopRiding();

            for (int i = 0; i < 170; i++) {
               manager.tick();
            }

            h.assertTrue(rig.speed() < 0.2, "The departure brake stops it: " + rig.speed());

            for (int i = 0; i < 80 && !manager.physics().sleeping(rig.car().chassis()); i++) {
               manager.tick();
            }

            h.assertTrue(manager.physics().sleeping(rig.car().chassis()), "The parked truck sleeps");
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
      batch = "ivf-m939drivesontoaoneblockstepofrealblocksi"
   )
   public static void m939DrivesOntoAOneBlockStepOfRealBlocksInArcadeMode(GameTestHelper h) {
      BlockPos p = track(h, 40, 1, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
         HumveeEntity entity = truck(h, p, -9.0);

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
            h.assertTrue(rig.climbAssist() && climbed, "The climb assist carried the truck over the block");
            h.assertTrue(!Double.isNaN(top) && top > 0.95 && top < 1.25, "The truck stands on the one-block step: " + top + " at z=" + z);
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
      batch = "ivf-m939stopsataoneblockstepinrealisticmode"
   )
   public static void m939CrawlsUpAOneBlockStepInRealisticMode(GameTestHelper h) {
      BlockPos p = track(h, 40, 1, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         VehicleSettingsService.apply(level.getServer(), VehicleMode.REALISTIC, "game test");
         HumveeEntity entity = truck(h, p, -9.0);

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
            h.assertTrue(z > 10.5 && height > 0.7, "The truck is up on the block: z=" + z + ", height " + height);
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
      batch = "ivf-m939drivesoverasingleblockbetweenitswhee"
   )
   public static void m939DrivesOverASingleBlockBetweenItsWheels(GameTestHelper h) {
      BlockPos p = track(h, 40, 0, true);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
            HumveeEntity entity = truck(h, p, -9.0);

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
               h.assertTrue(maximumHeight > 0.8 && z > 21.0, "The truck rises and drives over: height=" + maximumHeight + ", z=" + z);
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
      batch = "ivf-m939"
   )
   public static void m939SaveAndLoadKeepVariantDamageOpenDoorAndLooseParts(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity original = truck(h, p, 0.0);
      HumveeEntity restored = null;

      try {
         DamageSource source = level.damageSources().generic();
         original.damagePart(HumveeDamage.Part.LEFT_MID, 300.0, source);
         original.damagePart(HumveeDamage.Part.RIGHT_REAR, HumveeDamage.Part.RIGHT_REAR.failureJoules + 10.0, source);
         original.damagePart(HumveeDamage.Part.DOOR_RIGHT, HumveeDamage.Part.DOOR_RIGHT.failureJoules + 10.0, source);
         original.rig().setDoor("door_left", true);
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         h.assertTrue(original.rig().debrisBodies().size() == 2, "A wheel and a door are loose: " + original.rig().debrisBodies().size());
         CompoundTag saved = original.saveWithoutId(new CompoundTag());
         h.assertTrue(saved.getString("IvfVariant").equals("m939"), "The variant is saved by its id: " + saved.getString("IvfVariant"));
         h.assertTrue(saved.getList("IvfRotation", 6).size() == 4 && !saved.getList("IvfOpenPanels", 8).isEmpty(), "Rotation and open panels are saved");
         original.remove(RemovalReason.UNLOADED_TO_CHUNK);
         h.assertTrue(!manager.contains(original), "Unload-style removal detaches the vehicle");
         saved.putUUID("UUID", UUID.randomUUID());
         restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         restored.load(saved);
         level.addFreshEntity(restored);
         manager = VehicleWorld.get(level);
         HumveeRig rig = manager.ensure(restored).rig();
         h.assertTrue(restored.variant() == HumveeVariant.M939 && restored.livery() == HumveeLivery.GREEN, "Appearance");
         h.assertTrue(
            restored.damageState().broken(HumveeDamage.Part.RIGHT_REAR)
               && restored.damageState().broken(HumveeDamage.Part.DOOR_RIGHT)
               && !restored.damageState().broken(HumveeDamage.Part.LEFT_MID),
            "Damage state"
         );
         h.assertTrue((restored.damageState().puncturedMask() & HumveeDamage.Part.LEFT_MID.bit()) != 0, "The punctured middle wheel stays punctured");
         h.assertTrue(rig.debrisBodies().size() == 2, "The wheel and the door are still loose after loading");
         h.assertTrue(rig.open("door_left"), "The open door is still open");

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         h.assertTrue(
            !manager.held(restored) && manager.physics().state(rig.car().chassis()).rotation().rotate(Vec3.Y).y() > 0.99,
            "The loaded truck stands on the floor"
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            restored.writeSpawnData(buffer);
            h.assertTrue(buffer.readVarInt() == HumveeVariant.M939.ordinal() && buffer.readVarInt() == HumveeLivery.GREEN.ordinal(), "Appearance header");
            VehicleNetwork.State spawn = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               buffer.readableBytes() == 0
                  && spawn.variant() == HumveeVariant.M939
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
      batch = "ivf-m939"
   )
   public static void m939PacketsRoundTripWithSixWheelsFiveGearsAndAPuncturedMiddleWheel(GameTestHelper h) {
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
            HumveeVariant.M939
         );
      ) {
         h.assertTrue(rig.bodies().size() == 13 && HumveeSnapshotLayout.parts(HumveeVariant.M939).size() == 13, "Stable indexed body inventory: 13");
         int punctured = HumveeDamage.Part.LEFT_MID.bit() | HumveeDamage.Part.RIGHT_FRONT.bit();
         VehicleNetwork.State packet = new VehicleNetwork.State(
            42,
            uuid,
            120L,
            world.snapshot().bodies(),
            Map.of(uuid, 0),
            true,
            2100.0F,
            5,
            false,
            false,
            22.0F,
            2,
            false,
            HumveeVariant.M939,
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
            h.assertTrue(bytes < 1500, "Indexed packet stays small: " + bytes);
            VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               decoded.variant() == HumveeVariant.M939 && decoded.gear() == 5 && decoded.punctured() == punctured && decoded.doors() == 2, "Header fields"
            );

            for (Entry<String, BodyState> entry : packet.bodies().entrySet()) {
               BodyState a = entry.getValue();
               BodyState b = decoded.bodies().get(entry.getKey());
               h.assertTrue(a.position().subtract(b.position()).length() < 1.0E-5, "Relative pose precision at the world border");
               h.assertTrue(a.centerOfMass().subtract(b.centerOfMass()).length() < 1.0E-5, "Material-derived COM precision");
            }

            LoggerFactory.getLogger(M939GameTests.class).info("IVF indexed M939 state bytes={}", bytes);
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
               6,
               false,
               false,
               0.0F,
               0,
               false,
               HumveeVariant.M939,
               HumveeLivery.GREEN,
               0.0F,
               0.0F,
               0,
               0
            );
         } catch (IllegalArgumentException var25) {
            var29 = true;
         }

         h.assertTrue(var29, "A sixth gear does not exist");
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
               HumveeVariant.M939,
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
      batch = "ivf-m939"
   )
   public static void m939HitsExplosionsAndDestructionNeverThrowAndReleaseEverything(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = truck(h, p, 0.0);
      HumveeEntity keeper = HumveeEntity.spawn(level, p.getX() + 9, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN);
      h.assertTrue(keeper != null, "Second truck");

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

         h.assertTrue(!entity.isRemoved(), "A few hits do not destroy the truck");

         for (HumveeDamage.Part part : List.of(
            HumveeDamage.Part.LEFT_FRONT,
            HumveeDamage.Part.RIGHT_FRONT,
            HumveeDamage.Part.LEFT_MID,
            HumveeDamage.Part.RIGHT_MID,
            HumveeDamage.Part.LEFT_REAR,
            HumveeDamage.Part.RIGHT_REAR,
            HumveeDamage.Part.DOOR_LEFT,
            HumveeDamage.Part.DOOR_RIGHT
         )) {
            entity.damagePart(part, part.failureJoules + 1.0, projectile);
         }

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         h.assertTrue(!entity.isRemoved() && rig.debrisBodies().size() == 8, "Wheels and doors are loose bodies: " + rig.debrisBodies().size());
         Player driver = h.makeMockPlayer();
         entity.mount(driver, 0);
         entity.applyWeaponDamage(1000.0F, level.damageSources().generic());
         h.assertTrue(entity.isRemoved(), "The hull reserve is gone: the truck is destroyed");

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
      batch = "ivf-m939"
   )
   public static void m939IsPackedIntoItsItemWithTheWrenchAndSpawnsAgainFromIt(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity entity = truck(h, p, 0.0);
      HumveeEntity again = null;

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         entity.damagePart(HumveeDamage.Part.RIGHT_MID, 300.0, level.damageSources().generic());
         Player player = h.makeMockPlayer();
         ItemStack wrench = new ItemStack((ItemLike)VehicleRegistry.WRENCH.get());
         player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
         player.setShiftKeyDown(true);
         Vec3 target = manager.root(entity).worldPoint(new Vec3(2.2, 1.7, 0.3));
         player.setPos(target.x() + 1.8, target.y() - 1.62, target.z());
         player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(target.x(), target.y(), target.z()));
         Player driver = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), "A driver takes the wheel");
         h.assertTrue(
            !entity.hurt(level.damageSources().playerAttack(player), 1.0F) && !entity.isRemoved() && driver.getVehicle() == entity,
            "The wrench does not pack the truck with its driver in it"
         );
         driver.stopRiding();
         driver.discard();
         boolean packed = entity.hurt(level.damageSources().playerAttack(player), 1.0F);
         h.assertTrue(packed && entity.isRemoved(), "Sneak + punch with the wrench packs the truck");
         ItemStack stack = ItemStack.EMPTY;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(VehicleRegistry.vehicleItem(HumveeVariant.M939, HumveeLivery.GREEN))) {
               stack = s;
            }
         }

         h.assertTrue(!stack.isEmpty(), "The ivf:m939 item is in the inventory");
         h.assertTrue(stack.getTag() != null && stack.getTag().contains("IvfStoredDamage"), "The damage travels in the item");
         h.assertTrue(stack.getHoverName().getString().length() > 0, "The item has a name");
         again = HumveeEntity.spawn(level, p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN);
         h.assertTrue(again != null, "It spawns again");
         again.restoreStoredEquipment(stack);
         h.assertTrue((again.damageState().puncturedMask() & HumveeDamage.Part.RIGHT_MID.bit()) != 0, "...with its puncture");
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
   public static void m939ChunkUnloadAndClientRemovalFreeItsSixWheels(GameTestHelper h) {
      BlockPos p = track(h, 16, 0, false);
      ServerLevel level = h.getLevel();
      HumveeEntity keeper = truck(h, p, -5.0);
      HumveeEntity leaving = HumveeEntity.spawn(
         level, p.getX() + 9, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN
      );
      h.assertTrue(leaving != null, "Second truck");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         manager.tick();
         List<BodyHandle> handles = leaving.rig().bodies();
         long before = manager.physics().stepIndex();
         leaving.setRemoved(RemovalReason.UNLOADED_TO_CHUNK);
         h.assertTrue(!manager.contains(leaving), "Unload-style removal detaches the truck");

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

         h.assertTrue(manager.physics().stepIndex() == before + 18L, "The remaining truck keeps stepping 6 times per tick");
         HumveeEntity third = HumveeEntity.spawn(
            level, p.getX() + 9, p.getY() + 0.2, p.getZ() + 0.5, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN
         );
         h.assertTrue(third != null, "A reloaded truck is accepted");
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
