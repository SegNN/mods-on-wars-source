package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class PlayerVehicleGameTests {
   private PlayerVehicleGameTests() {
   }

   private static BlockPos track(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            for (int y = 0; y <= 7; y++) {
               h.getLevel().setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }

            h.getLevel().setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      return p;
   }

   private static HumveeEntity car(GameTestHelper h, BlockPos p, HumveeVariant variant) {
      HumveeEntity e = HumveeEntity.spawn(
         h.getLevel(), p.getX(), p.getY() + 0.036283750000000003 + 0.04, p.getZ(), 0.0F, variant, HumveeLivery.GREEN
      );
      h.assertTrue(e != null, "Humvee spawn on clear track");
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-contact"
   )
   public static void savedLoosePartsKeepTheirWorldPoseAndSleepAcrossLoadAndRemoval(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity original = car(h, p, HumveeVariant.M1167_M2);
      HumveeEntity restored = null;

      try {
         for (HumveeDamage.Part part : List.of(HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.HATCH1, HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)) {
            original.damagePart(part, 10000.0, h.getLevel().damageSources().generic());
         }

         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         PhysicsWorld world = manager.physics();
         HashMap<String, BodyState> expected = new HashMap<>();
         int index = 0;

         for (BodyHandle body : original.rig().debrisBodies()) {
            BodyState state = world.state(body);
            Vec3 position = new Vec3(p.getX() + 4, p.getY() + 1, p.getZ() - 2 + index++);
            BodyState pose = new BodyState(
               position, state.rotation(), position.add(state.rotation().rotate(world.definition(body).mass().center())), Vec3.ZERO, Vec3.ZERO, false
            );
            world.restoreLoosePose(body, pose);
            expected.put(body.id().substring(original.physicsId().length()), world.state(body));
         }

         CompoundTag before = original.saveWithoutId(new CompoundTag());
         original.remove(RemovalReason.UNLOADED_TO_CHUNK);
         CompoundTag saved = original.saveWithoutId(new CompoundTag());
         h.assertTrue(before.getCompound("IvfDebris").equals(saved.getCompound("IvfDebris")), "Removal must not replace debris with stale loaded data");
         saved.putUUID("UUID", UUID.randomUUID());
         restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), h.getLevel());
         restored.load(saved);
         h.getLevel().addFreshEntity(restored);
         manager = VehicleWorld.get(h.getLevel());
         HumveeRig rig = manager.ensure(restored).rig();
         world = manager.physics();
         h.assertTrue(rig.debrisBodies().size() == 4, "Wheel, door, gun and turret remain detached");

         for (BodyHandle body : rig.debrisBodies()) {
            BodyState a = expected.get(body.id().substring(restored.physicsId().length()));
            BodyState b = world.state(body);
            h.assertTrue(a.position().subtract(b.position()).length() < 1.0E-7, "Loaded debris must stay at its saved world location");
            h.assertTrue(!b.active() && world.sleeping(body), "Resting debris must not wake and fall again");
         }

         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            restored.writeSpawnData(buffer);
            h.assertTrue(buffer.readVarInt() == restored.variant().ordinal() && buffer.readVarInt() == restored.livery().ordinal(), "Appearance header");
            VehicleNetwork.State spawn = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               buffer.readableBytes() == 0 && spawn.broken() == restored.damageState().brokenMask(), "First spawn payload must contain damaged topology"
            );

            for (BodyHandle body : rig.debrisBodies()) {
               h.assertTrue(
                  spawn.bodies().get(body.id()).position().subtract(world.state(body).position()).length() < 1.0E-7,
                  "First spawn payload must contain saved debris positions"
               );
            }
         } finally {
            buffer.release();
         }

         h.succeed();
      } finally {
         original.discard();
         if (restored != null) {
            restored.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-contact"
   )
   public static void playerWalksAcrossActualHumveeRoofWithoutSticking(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity vehicle = car(h, p, HumveeVariant.M1167);
      Player player = h.makeMockPlayer();

      try {
         player.setPos(p.getX() + 0.65, p.getY() + 4, p.getZ() + 0.6);
         player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -5.0, 0.0));
         h.assertTrue(player.onGround(), "Player must land on actual Humvee geometry");
         double z = player.getZ();

         for (int i = 0; i < 30; i++) {
            double previous = player.getZ();
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, -0.04));
            h.assertTrue(previous - player.getZ() > 0.035, "Player sticks at roof seam, step " + i);
         }

         h.assertTrue(z - player.getZ() > 1.15, "Walk across real roof");
         h.succeed();
      } finally {
         player.discard();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-contact"
   )
   public static void openingDoorPushesStandingPlayerBeforePoseClearance(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity vehicle = car(h, p, HumveeVariant.M1167);
      Player player = h.makeMockPlayer();

      try {
         player.setPos(p.getX() + 1.8, p.getY() + 0.001, p.getZ() + 0.55);
         h.getLevel().addFreshEntity(player);
         player.setNoGravity(true);
         VehicleWorld manager = VehicleWorld.get(h.getLevel());

         for (int i = 0; i < 15; i++) {
            manager.tick();
         }

         net.minecraft.world.phys.Vec3 start = player.position();
         vehicle.rig().setDoor("hatch1", true);

         for (int i = 0; i < 35; i++) {
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
            manager.tick();
            player.tick();
            h.assertTrue(player.getPose() != Pose.SWIMMING, "Door made player crawl at tick " + i);
         }

         h.assertTrue(player.position().subtract(start).horizontalDistance() > 0.1, "Opening panel must actually displace player");
         h.assertTrue(h.getLevel().noCollision(player, player.getBoundingBox()), "Standing player must be clear of door");
         h.succeed();
      } finally {
         player.discard();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-contact"
   )
   public static void standingPlayerLoadsTheRealSuspension(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity vehicle = car(h, p, HumveeVariant.M1167);
      Player player = h.makeMockPlayer();

      try {
         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         HumveeRig rig = vehicle.rig();

         for (int i = 0; i < 100; i++) {
            manager.tick();
         }

         double before = rig.car().wheels().stream().mapToDouble(rig.car()::travel).average().orElseThrow();
         player.setPos(p.getX() + 0.65, p.getY() + 4, p.getZ());
         player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -5.0, 0.0));
         h.assertTrue(player.onGround(), "Land on roof");

         for (int i = 0; i < 100; i++) {
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
            manager.tick();
         }

         double loaded = rig.car().wheels().stream().mapToDouble(rig.car()::travel).average().orElseThrow();
         h.assertTrue(loaded - before > 2.0E-4, "Player weight must compress suspension, delta=" + (loaded - before));
         h.succeed();
      } finally {
         player.discard();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-contact"
   )
   public static void walkingIntoLooseWheelTransfersMomentum(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity vehicle = car(h, p, HumveeVariant.M1167);
      Player player = h.makeMockPlayer();

      try {
         vehicle.damagePart(HumveeDamage.Part.LEFT_FRONT, 10000.0, h.getLevel().damageSources().generic());
         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         PhysicsWorld world = manager.physics();
         BodyHandle wheel = vehicle.rig().debrisBodies().get(0);
         Vec3 position = new Vec3(p.getX() + 4, p.getY() + 0.52734375 + 0.001, p.getZ());
         world.restoreLoosePose(wheel, new BodyState(position, Quat.IDENTITY, position, Vec3.ZERO, Vec3.ZERO, true));
         player.setPos(position.x(), p.getY() + 0.001, position.z() - 0.52734375 - 0.4);

         for (int i = 0; i < 35; i++) {
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.1));
            manager.tick();
         }

         h.assertTrue(world.state(wheel).position().z() - position.z() > 0.25, "Blocked movement must push the loose tire");
         h.succeed();
      } finally {
         player.discard();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-contact"
   )
   public static void playerCanSlowlyPushUnbrakedHumveeThroughActualHullContact(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity vehicle = car(h, p, HumveeVariant.M1167);
      Player player = h.makeMockPlayer();
      Player driver = h.makeMockPlayer();

      try {
         VehicleWorld manager = VehicleWorld.get(h.getLevel());

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         h.assertTrue(vehicle.mount(driver, 0), "Driver can release handbrake");
         vehicle.control(driver, new VehicleNetwork.Controls(vehicle.getId(), 0L, 0.0F, 0.0F, 0.0F, false, false, false));
         double z = manager.root(vehicle).position().z();
         player.setPos(p.getX(), p.getY() + 0.001, vehicle.getBoundingBox().minZ - 0.4);

         for (int i = 0; i < 100; i++) {
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.15));
            manager.tick();
         }

         double distance = manager.root(vehicle).position().z() - z;
         h.assertTrue(distance > 0.025, "Player must impart hull momentum; distance=" + distance);
         h.succeed();
      } finally {
         player.discard();
         driver.stopRiding();
         driver.discard();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-player-contact"
   )
   public static void savedSeatOfAbsentPlayerIsFreedAfterLoad(GameTestHelper h) {
      BlockPos p = track(h);
      HumveeEntity original = car(h, p, HumveeVariant.M1167);
      CompoundTag ghost = new CompoundTag();
      ghost.putUUID("Passenger", UUID.randomUUID());
      ghost.putInt("Seat", 0);
      ListTag crew = new ListTag();
      crew.add(ghost);
      CompoundTag saved = original.saveWithoutId(new CompoundTag());
      saved.put("IvfSeats", crew);
      saved.putUUID("UUID", UUID.randomUUID());
      original.discard();
      HumveeEntity restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), h.getLevel());
      restored.load(saved);
      h.assertTrue(restored.seatMap().size() == 1, "The ghost seat is read back");
      h.getLevel().addFreshEntity(restored);
      Bmp2Entity source = Bmp2Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY() + 12, p.getZ() + 0.5, 0.0F);
      h.assertTrue(source != null, "BMP-2 spawn");
      CompoundTag tracked = source.saveWithoutId(new CompoundTag());
      source.discard();
      tracked.putUUID("UUID", UUID.randomUUID());
      CompoundTag seat = new CompoundTag();
      seat.putUUID("uuid", UUID.randomUUID());
      seat.putInt("seat", 0);
      ListTag seats = new ListTag();
      seats.add(seat);
      tracked.put("Seats", seats);
      Bmp2Entity bmp = (Bmp2Entity)VehicleRegistry.tracked(TrackedSpec.BMP2).create(h.getLevel());
      bmp.load(tracked);
      h.assertTrue(bmp.seatMap().size() == 1, "The tracked ghost seat is read back");
      h.getLevel().addFreshEntity(bmp);
      bmp.assembly().owner().physics().freeze(bmp.assembly().bodies());
      h.runAfterDelay(
         3L,
         () -> {
            Player driver = h.makeMockPlayer();

            try {
               h.assertTrue(
                  restored.seatMap().isEmpty() && bmp.seatMap().isEmpty(), "Seats of absent players are freed: " + restored.seatMap() + " " + bmp.seatMap()
               );
               h.assertTrue(restored.mount(driver, 0) && restored.seat(driver) == 0, "The freed driver seat can be taken");
               h.succeed();
            } finally {
               driver.stopRiding();
               driver.discard();
               restored.discard();
               bmp.discard();
            }
         }
      );
   }
}
