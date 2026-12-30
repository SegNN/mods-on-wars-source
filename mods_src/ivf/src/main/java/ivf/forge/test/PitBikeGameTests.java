package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.ForgeBlockCollisionSource;
import ivf.forge.ForgeCollisionScene;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.math.Quat;
import ivf.physics.world.PhysicsWorld;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class PitBikeGameTests {
   private PitBikeGameTests() {
   }

   private static HumveeEntity bike(GameTestHelper h, BlockPos p, double dz, HumveeLivery livery) {
      return bike(h, p, 0.0, dz, livery);
   }

   private static HumveeEntity bike(GameTestHelper h, BlockPos p, double dx, double dz, HumveeLivery livery) {
      HumveeEntity e = HumveeEntity.spawn(
         h.getLevel(),
         p.getX() + 0.5 + dx,
         p.getY() + HumveeVariant.PITBIKE.rootGround() + 0.1,
         p.getZ() + dz,
         0.0F,
         HumveeVariant.PITBIKE,
         livery
      );
      h.assertTrue(e != null, "The pit bike must spawn on a clear floor");
      return e;
   }

   private static double leanDegrees(HumveeEntity e) {
      return Math.toDegrees(e.rig().bike().lean());
   }

   private static void ride(HumveeEntity e, Player rider, long[] sequence, int ticks, float throttle, float brake, float steering) {
      VehicleWorld manager = VehicleWorld.get(e.level());

      for (int i = 0; i < ticks; i++) {
         e.control(rider, new VehicleNetwork.Controls(e.getId(), ++sequence[0], throttle, brake, steering, false, false, false));
         manager.tick();
      }
   }

   private static float hold(HumveeEntity e, double speed) {
      return (float)Math.max(0.0, Math.min(1.0, (speed - e.rig().speed()) * 0.8));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-pitbike-af"
   )
   public static void pitbikeRidesLeansBrakesParksOnItsStandCrashesIntoAWallAndLosesAWheel(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, new BlockPos(26, 231, 69), 130, 0, false);
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int y = 0; y <= 3; y++) {
            level.setBlockAndUpdate(p.offset(x, y, 100), Blocks.STONE.defaultBlockState());
         }
      }

      VehicleTestTerrain.whenReady(
         h,
         () -> chain(
            h,
            List.of(
               () -> registeredBoardedSavedAndSent(h, p, level),
               () -> ridesAndParks(h, p, level),
               () -> hitsAWall(h, p, level),
               () -> losesAWheel(h, p, level),
               () -> aPlayerStandsFlushAgainstTheBike(h, p, level)
            )
         )
      );
   }

   private static void chain(GameTestHelper h, List<Runnable> scenes) {
      chain(h, scenes, 5, new Throwable[1]);
   }

   private static void chain(GameTestHelper h, List<Runnable> scenes, int total, Throwable[] first) {
      int index = total - scenes.size();

      try {
         scenes.get(0).run();
      } catch (Error | RuntimeException var7) {
         LoggerFactory.getLogger(PitBikeGameTests.class).error("pit bike scene {} failed: {}", index, var7.getMessage());
         if (first[0] == null) {
            first[0] = var7;
         }
      }

      if (scenes.size() == 1) {
         VehicleTestTerrain.release();
         if (first[0] instanceof RuntimeException r) {
            throw r;
         } else if (first[0] instanceof Error e) {
            throw e;
         } else {
            h.succeed();
         }
      } else {
         h.runAfterDelay(10L, () -> chain(h, scenes.subList(1, scenes.size()), total, first));
      }
   }

   private static void registeredBoardedSavedAndSent(GameTestHelper h, BlockPos p, ServerLevel level) {
      ResourceLocation item = ForgeRegistries.ITEMS.getKey(VehicleRegistry.vehicleItem(HumveeVariant.PITBIKE, HumveeLivery.GREEN));
      h.assertTrue(item != null && item.toString().equals("ivf:pitbike"), "The item is ivf:pitbike: " + item);
      h.assertTrue(
         HumveeVariant.PITBIKE
            .liveries()
            .equals(List.of(HumveeLivery.GREEN, HumveeLivery.BLACK, HumveeLivery.CAMO, HumveeLivery.SAND, HumveeLivery.DIGITAL, HumveeLivery.SNOW)),
         "Six paints, green first: " + HumveeVariant.PITBIKE.liveries()
      );
      HumveeEntity entity = bike(h, p, -5.5, 40.0, HumveeLivery.BLACK);
      HumveeEntity restored = null;

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         h.assertTrue(entity.variant() == HumveeVariant.PITBIKE && entity.livery() == HumveeLivery.BLACK, "Variant and paint: " + entity.livery());
         h.assertTrue(
            rig.car().wheels().size() == 2 && rig.bike() != null && rig.doors().size() == 1,
            "Two wheels, the rider's balance, the side stand: " + rig.car().wheels().size()
         );
         Player rider = h.makeMockPlayer();
         Player other = h.makeMockPlayer();

         for (int i = 0; i < 30; i++) {
            manager.tick();
         }

         h.assertTrue(entity.mount(rider, 0), "The rider gets on the front saddle place");
         h.assertTrue(!entity.mount(other, 0) && !entity.mount(other, 2), "The rider's place is taken and there is no third place");
         h.assertTrue(entity.getControllingPassenger() == rider && entity.seat(rider) == 0, "The rider controls it");
         entity.control(other, new VehicleNetwork.Controls(entity.getId(), 1L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 0.0, "Input of a stranger is rejected");
         long[] seq = new long[]{10L};
         ride(entity, rider, seq, 60, 1.0F, 0.0F, 0.0F);
         h.assertTrue(rig.speed() > 3.0 && rig.engine().running(), "The bike moves: " + rig.speed());
         VehicleAudioNetwork.Cue cue = VehicleAudioNetwork.engineCue(entity, level, true);
         h.assertTrue(
            cue.kind() == VehicleAcoustics.Kind.BIKE_ENGINE
               && cue.running()
               && entity.getUUID().equals(cue.engine())
               && cue.rpm() > 1600.0
               && Math.abs(cue.rpm() - rig.output().rpm()) < 1.0,
            "The engine cue of a bike: " + cue
         );
         h.assertTrue(
            VehicleAcoustics.Kind.START.forBike() == VehicleAcoustics.Kind.BIKE_START
               && VehicleAcoustics.Kind.STOP.forBike() == VehicleAcoustics.Kind.BIKE_STOP
               && VehicleAcoustics.Kind.M2.forBike() == VehicleAcoustics.Kind.M2,
            "Start and stop have the bike's own sounds"
         );
         FriendlyByteBuf wire = new FriendlyByteBuf(Unpooled.buffer());

         try {
            VehicleAudioNetwork.encode(cue, wire);
            h.assertTrue(cue.equals(VehicleAudioNetwork.decode(wire)) && wire.readableBytes() == 0, "The bike engine cue round-trips on the wire");
         } finally {
            wire.release();
         }

         ride(entity, rider, seq, 120, 0.0F, 1.0F, 0.0F);
         Vec3 dismount = entity.getDismountLocationForPassenger(rider);
         h.assertTrue(
            dismount != null && Double.isFinite(dismount.x) && dismount.subtract(entity.position()).length() > 0.8,
            "The rider steps off beside the bike: " + dismount
         );
         rider.stopRiding();
         h.assertTrue(rig.input().parking() && rig.input().throttle() == 0.0, "Dismount releases the throttle and parks");

         for (int i = 0; i < 600 && (!(rig.speed() < 0.1) || !manager.physics().sleeping(rig.car().chassis())); i++) {
            manager.tick();
         }

         h.assertTrue(
            manager.physics().sleeping(rig.car().chassis()) && rig.open("stand"),
            "A bike the rider left parks on its stand and sleeps: v=" + rig.speed() + " lean " + leanDegrees(entity)
         );
         CompoundTag saved = entity.saveWithoutId(new CompoundTag());
         h.assertTrue(
            saved.getString("IvfVariant").equals("pitbike") && saved.getString("IvfLivery").equals("black"),
            "Variant and paint are saved: " + saved.getString("IvfVariant") + " " + saved.getString("IvfLivery")
         );
         entity.remove(RemovalReason.UNLOADED_TO_CHUNK);
         saved.putUUID("UUID", UUID.randomUUID());
         restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         restored.load(saved);
         level.addFreshEntity(restored);
         manager = VehicleWorld.get(level);
         HumveeRig loaded = manager.ensure(restored).rig();
         h.assertTrue(restored.variant() == HumveeVariant.PITBIKE && restored.livery() == HumveeLivery.BLACK, "Appearance");

         for (int i = 0; i < 400 && !manager.physics().sleeping(loaded.car().chassis()); i++) {
            manager.tick();
         }

         h.assertTrue(
            manager.physics().sleeping(loaded.car().chassis()) && loaded.open("stand") && leanDegrees(restored) < -0.5 && !loaded.bike().fallen(),
            "The loaded bike stands on its stand again: lean "
               + leanDegrees(restored)
               + " sleeping "
               + manager.physics().sleeping(loaded.car().chassis())
               + " open "
               + loaded.open("stand")
               + " fallen "
               + loaded.bike().fallen()
               + " "
               + loaded.bike().describe()
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            restored.writeSpawnData(buffer);
            h.assertTrue(buffer.readVarInt() == HumveeVariant.PITBIKE.ordinal() && buffer.readVarInt() == HumveeLivery.BLACK.ordinal(), "Appearance header");
            VehicleNetwork.State spawn = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               buffer.readableBytes() == 0 && spawn.variant() == HumveeVariant.PITBIKE && spawn.bodies().size() == loaded.bodies().size(),
               "Every body is in the spawn payload: " + spawn.bodies().size() + "/" + loaded.bodies().size()
            );
         } finally {
            buffer.release();
         }

         UUID var72 = UUID.randomUUID();

         try (
            PhysicsWorld world = new PhysicsWorld();
            HumveeRig fresh = new HumveeRig(
               world,
               "humvee/" + var72,
               new ivf.physics.math.Vec3(2.9999999E7, 70.0, -2.9999999E7),
               Quat.axisAngle(new ivf.physics.math.Vec3(1.0, 2.0, 3.0), 0.4),
               HumveeRig.InternalContacts.DISABLED,
               HumveeRig.PanelsMode.ARTICULATED,
               HumveeVariant.PITBIKE
            );
         ) {
            VehicleNetwork.State packet = new VehicleNetwork.State(
               42,
               var72,
               120L,
               world.snapshot().bodies(),
               Map.of(var72, 0),
               true,
               9000.0F,
               3,
               false,
               false,
               14.0F,
               0,
               false,
               HumveeVariant.PITBIKE,
               HumveeLivery.GREEN,
               1.0F,
               0.0F,
               0,
               0
            );
            FriendlyByteBuf out = new FriendlyByteBuf(Unpooled.buffer());

            try {
               VehicleNetwork.encodeState(packet, out);
               int bytes = out.readableBytes();
               h.assertTrue(bytes < 700, "The state packet stays small: " + bytes);
               VehicleNetwork.State decoded = VehicleNetwork.decodeState(out);
               h.assertTrue(
                  decoded.variant() == HumveeVariant.PITBIKE && decoded.rpm() == 9000.0F && decoded.bodies().size() == fresh.bodies().size(),
                  "Header and bodies"
               );

               for (Entry<String, BodyState> entry : packet.bodies().entrySet()) {
                  h.assertTrue(
                     entry.getValue().position().subtract(decoded.bodies().get(entry.getKey()).position()).length() < 1.0E-5,
                     "Pose precision at the world border"
                  );
               }
            } finally {
               out.release();
            }
         }
      } finally {
         entity.discard();
         if (restored != null) {
            restored.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-pitbike-passenger"
   )
   public static void pitbikePassengerBoardsWithoutADriverChangesSeatsAndKeepsItsSeatThroughSaveAndNetwork(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 20, 0, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            HumveeEntity entity = bike(h, p, 0.0, HumveeLivery.GREEN);
            HumveeEntity restored = null;

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = entity.rig();

               for (int i = 0; i < 30; i++) {
                  manager.tick();
               }

               Player passenger = h.makeMockPlayer();
               Player driver = h.makeMockPlayer();
               Player extra = h.makeMockPlayer();
               h.assertTrue(entity.mount(passenger, 1), "The passenger may board the rear saddle with the front saddle empty");
               h.assertTrue(
                  entity.seat(passenger) == 1 && entity.getControllingPassenger() == null, "A lone passenger remains at the rear and never becomes the driver automatically"
               );
               entity.control(passenger, new VehicleNetwork.Controls(entity.getId(), 100L, 1.0F, 0.0F, 1.0F, false, true, true));
               h.assertTrue(rig.input().throttle() == 0.0 && rig.input().parking(), "A rear passenger cannot start, accelerate or release the parked bike");
               h.assertTrue(
                  entity.cycleSeat(passenger) && entity.seat(passenger) == 0 && entity.getControllingPassenger() == passenger,
                  "The seat-change request can move a lone passenger to the driver's free place"
               );
               h.assertTrue(
                  entity.cycleSeat(passenger) && entity.seat(passenger) == 1 && entity.getControllingPassenger() == null && rig.input().parking(),
                  "Changing back to the rear releases the controls"
               );
               h.assertTrue(entity.mount(driver, 0) && entity.getPassengers().size() == 2, "Both saddle places can be occupied");
               h.assertTrue(!entity.mount(extra, 0) && !entity.mount(extra, 1) && !entity.mount(extra, 2), "The full bike rejects a third rider");
               h.assertTrue(!entity.cycleSeat(passenger) && !entity.cycleSeat(driver), "Seat changes never overwrite an occupied place");
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 1L, 0.7F, 0.0F, 0.0F, false, false, false));
               entity.control(passenger, new VehicleNetwork.Controls(entity.getId(), 999L, 1.0F, 1.0F, 1.0F, true, true, true));
               h.assertTrue(
                  Math.abs(rig.input().throttle() - 0.7) < 1.0E-6 && rig.input().brake() == 0.0 && !rig.input().parking(),
                  "Only seat zero supplies vehicle input"
               );
               passenger.stopRiding();
               h.assertTrue(
                  entity.getControllingPassenger() == driver && Math.abs(rig.input().throttle() - 0.7) < 1.0E-6,
                  "A passenger getting off must not release the driver's throttle"
               );
               h.assertTrue(entity.mount(passenger, 1), "The passenger can return to the rear place");
               driver.stopRiding();
               h.assertTrue(
                  entity.seat(passenger) == 1 && entity.getControllingPassenger() == null && rig.input().parking() && rig.input().throttle() == 0.0,
                  "When the driver leaves, the passenger stays at the rear and the bike parks"
               );
               h.assertTrue(entity.mount(driver, 0), "The driver can return without moving the passenger");
               Map<UUID, Integer> crew = entity.seatMap();
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

               try {
                  entity.writeSpawnData(buffer);
                  h.assertTrue(
                     buffer.readVarInt() == HumveeVariant.PITBIKE.ordinal() && buffer.readVarInt() == HumveeLivery.GREEN.ordinal(), "Spawn appearance header"
                  );
                  VehicleNetwork.State state = VehicleNetwork.decodeState(buffer);
                  h.assertTrue(
                     buffer.readableBytes() == 0 && state.seats().equals(crew) && state.seats().get(passenger.getUUID()) == 1,
                     "Both assignments, including rear seat one, reach a newly observing client"
                  );
                  VehicleNetwork.encodeState(state, buffer);
                  h.assertTrue(
                     VehicleNetwork.decodeState(buffer).seats().equals(crew) && buffer.readableBytes() == 0,
                     "The live state codec also preserves the two riders"
                  );
               } finally {
                  buffer.release();
               }

               CompoundTag var22 = entity.saveWithoutId(new CompoundTag());
               h.assertTrue(var22.getList("IvfSeats", 10).size() == 2, "Both seat assignments are saved");
               entity.remove(RemovalReason.UNLOADED_TO_CHUNK);
               var22.putUUID("UUID", UUID.randomUUID());
               restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
               restored.load(var22);
               level.addFreshEntity(restored);
               h.assertTrue(
                  restored.variant() == HumveeVariant.PITBIKE && restored.seatMap().equals(crew),
                  "Save/load preserves the passenger at the rear instead of reassigning it to the front"
               );
               h.succeed();
            } finally {
               VehicleTestTerrain.release();
               entity.discard();
               if (restored != null) {
                  restored.discard();
               }
            }
         }
      );
   }

   private static void ridesAndParks(GameTestHelper h, BlockPos p, ServerLevel level) {
      HumveeEntity entity = bike(h, p, -10.0, HumveeLivery.GREEN);

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         Player rider = h.makeMockPlayer();
         long[] seq = new long[]{0L};
         h.assertTrue(entity.mount(rider, 0), "Rider");
         ride(entity, rider, seq, 40, 0.0F, 0.0F, 0.0F);
         h.assertTrue(
            !rig.open("stand") && Math.abs(leanDegrees(entity)) < 1.5,
            "Held upright by its rider, the stand up: " + leanDegrees(entity) + " " + rig.open("stand")
         );
         double startZ = entity.getZ();
         double peak = 0.0;
         double maxLean = 0.0;

         for (int i = 0; i < 100; i++) {
            ride(entity, rider, seq, 1, 1.0F, 0.0F, 0.0F);
            peak = Math.max(peak, rig.speed());
            maxLean = Math.max(maxLean, Math.abs(leanDegrees(entity)));
         }

         h.assertTrue(!manager.held(entity), "Terrain was available all the way");
         h.assertTrue(entity.getZ() - startZ > 18.0 && peak > 9.0, "It rode: " + (entity.getZ() - startZ) + " m, peak " + peak + " m/s");
         h.assertTrue(
            Math.abs(entity.getX() - (p.getX() + 0.5)) < 0.6 && maxLean < 4.0,
            "Straight and upright: x offset " + (entity.getX() - (p.getX() + 0.5)) + ", lean " + maxLean
         );

         for (int i = 0; i < 60; i++) {
            ride(entity, rider, seq, 1, hold(entity, 7.0), (float)Math.max(0.0, Math.min(1.0, (rig.speed() - 8.0) * 0.5)), 0.0F);
         }

         double headingBefore = Math.atan2(
            -manager.root(entity).rotation().rotate(ivf.physics.math.Vec3.Z).x(), manager.root(entity).rotation().rotate(ivf.physics.math.Vec3.Z).z()
         );
         double leftLean = 0.0;
         double rightLean = 0.0;

         for (int i = 0; i < 14; i++) {
            ride(entity, rider, seq, 1, hold(entity, 7.0), 0.0F, 1.0F);
            leftLean = Math.min(leftLean, leanDegrees(entity));
         }

         double headingMid = Math.atan2(
            -manager.root(entity).rotation().rotate(ivf.physics.math.Vec3.Z).x(), manager.root(entity).rotation().rotate(ivf.physics.math.Vec3.Z).z()
         );
         double turned = Math.abs(Math.toDegrees(Math.atan2(Math.sin(headingMid - headingBefore), Math.cos(headingMid - headingBefore))));

         for (int i = 0; i < 80; i++) {
            ivf.physics.math.Vec3 f = manager.root(entity).rotation().rotate(ivf.physics.math.Vec3.Z);
            double heading = Math.atan2(-f.x(), f.z());
            if (Math.abs(Math.toDegrees(Math.atan2(Math.sin(heading - headingBefore), Math.cos(heading - headingBefore)))) < 3.0 && i > 5) {
               break;
            }

            ride(entity, rider, seq, 1, hold(entity, 7.0), 0.0F, -1.0F);
            rightLean = Math.max(rightLean, leanDegrees(entity));
         }

         h.assertTrue(
            leftLean < -10.0 && leftLean > -46.0, "It leans into a left turn (negative: to the rider's left): " + leftLean + " crash " + rig.bike().lastCrash()
         );
         h.assertTrue(
            rightLean > 5.0 && rightLean < 46.0,
            "and into a right one: "
               + rightLean
               + " crash "
               + rig.bike().lastCrash()
               + " "
               + rig.bike().describe()
               + " x "
               + (entity.getX() - (p.getX() + 0.5))
         );
         h.assertTrue(turned > 12.0, "and turns: " + turned + " deg in 0.7 s");
         ride(entity, rider, seq, 40, hold(entity, 7.0), 0.0F, 0.0F);
         h.assertTrue(
            Math.abs(entity.getX() - (p.getX() + 0.5)) < 6.5,
            "Still on the road after the S-bend: x offset " + (entity.getX() - (p.getX() + 0.5))
         );
         h.assertTrue(!rig.bike().fallen() && entity.getPassengers().contains(rider), "The rider stays on through a full-input S-bend: " + rig.bike().describe());
         ride(entity, rider, seq, 10, 0.0F, 0.0F, 0.0F);
         ride(entity, rider, seq, 120, 0.0F, 1.0F, 0.0F);
         h.assertTrue(
            rig.speed() < 0.3 && !rig.bike().fallen(),
            "The brakes stop it without a fall: "
               + rig.speed()
               + " "
               + rig.bike().lastCrash()
               + " "
               + rig.bike().describe()
               + " position="
               + manager.root(entity).position()
               + " road="
               + p
         );
         rider.stopRiding();

         for (int i = 0; i < 400 && !manager.physics().sleeping(rig.car().chassis()); i++) {
            manager.tick();
         }

         double standLean = leanDegrees(entity);
         HumveeRig.Door stand = rig.doors().get(0);
         h.assertTrue(
            manager.physics().sleeping(rig.car().chassis()) && rig.open("stand"),
            "The parked bike stands on its side stand and sleeps: v="
               + rig.speed()
               + " sleeping "
               + manager.physics().sleeping(rig.car().chassis())
               + " stand "
               + rig.open("stand")
               + " lean "
               + standLean
               + " fallen "
               + rig.bike().fallen()
               + " "
               + rig.bike().describe()
               + " standAngle="
               + manager.physics().hingeAngle(stand.hinge().id())
               + " target="
               + stand.spec().angle()
               + " welded="
               + manager.physics().welded(stand.body())
               + " maxPartV="
               + rig.car()
                  .bodies()
                  .stream()
                  .filter(b -> !manager.physics().welded(b))
                  .mapToDouble(b -> manager.physics().state(b).linearVelocity().length())
                  .max()
                  .orElse(0.0)
               + " maxPartW="
               + rig.car()
                  .bodies()
                  .stream()
                  .filter(b -> !manager.physics().welded(b))
                  .mapToDouble(b -> manager.physics().state(b).angularVelocity().length())
                  .max()
                  .orElse(0.0)
         );
         h.assertTrue(standLean < -0.2 && standLean > -12.0, "leaning left on the stand: " + standLean);
      } finally {
         entity.discard();
      }
   }

   private static void hitsAWall(GameTestHelper h, BlockPos p, ServerLevel level) {
      HumveeEntity entity = bike(h, p, 55.0, HumveeLivery.GREEN);

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         Player rider = h.makeMockPlayer();
         long[] seq = new long[]{0L};
         h.assertTrue(entity.mount(rider, 0), "Rider");
         ride(entity, rider, seq, 30, 0.0F, 0.0F, 0.0F);
         boolean thrown = false;
         double peak = 0.0;

         for (int i = 0; i < 200 && !thrown; i++) {
            ride(entity, rider, seq, 1, 1.0F, 0.0F, 0.0F);
            peak = Math.max(peak, rig.speed());
            thrown = entity.getPassengers().isEmpty();
         }

         h.assertTrue(thrown, "The rider is thrown off at the wall (peak speed " + peak + " m/s)");
         h.assertTrue(rig.bike().fallen() && !rig.engine().running(), "The bike is down and the engine stalls");

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         Player late = h.makeMockPlayer();
         h.assertTrue(!entity.mount(late, 0) && entity.getPassengers().isEmpty(), "Nobody gets on a fallen bike");
         h.assertTrue(
            level.getBlockState(p.offset(0, 1, 100)).is(Blocks.STONE) && level.getBlockState(p.offset(0, 0, 100)).is(Blocks.STONE),
            "The wall stands: a crashing bike breaks no block"
         );
      } finally {
         entity.discard();
      }
   }

   private static void aPlayerStandsFlushAgainstTheBike(GameTestHelper h, BlockPos p, ServerLevel level) {
      HumveeEntity entity = bike(h, p, -4.0, 85.0, HumveeLivery.GREEN);
      Player player = h.makeMockPlayer();

      try {
         VehicleWorld manager = VehicleWorld.get(level);

         for (int i = 0; i < 200; i++) {
            manager.tick();
         }

         h.assertTrue(entity.rig().open("stand"), "parked on its stand: " + entity.rig().bike().describe());
         Villager other = (Villager)EntityType.VILLAGER.create(level);
         double touch = Double.NaN;
         double laid = Double.NaN;

         for (double x = entity.getX() + 1.2; x > entity.getX() - 0.2 && Double.isNaN(laid); x -= 0.004) {
            AABB box = player.getDimensions(Pose.STANDING).makeBoundingBox(x, p.getY() + 0.001, entity.getZ()).deflate(1.0E-7);
            if (Double.isNaN(touch) && ForgeCollisionScene.hasCollision(level, other, box)) {
               touch = x;
            }

            if (ForgeCollisionScene.hasCollision(level, player, box)) {
               laid = x;
            }
         }

         h.assertTrue(
            !Double.isNaN(touch) && !Double.isNaN(laid) && touch - laid > 0.06,
            "The pose check tolerates a sideways overlap: contact at x " + touch + ", blocked for a player at x " + laid + " (tolerance 0.12)"
         );
         player.setPos(entity.getX() + 1.5, p.getY() + 0.001, entity.getZ());
         level.addFreshEntity(player);
         player.setNoGravity(true);
         double closest = Double.MAX_VALUE;
         int lying = 0;

         for (int i = 0; i < 90; i++) {
            player.move(MoverType.SELF, new Vec3(-0.05, -0.08, 0.0));
            manager.tick();
            player.tick();
            if (player.getPose() == Pose.SWIMMING) {
               lying++;
            }

            closest = Math.min(closest, player.getX() - entity.getX());
         }

         h.assertTrue(closest < 0.95, "He came up against the bike (the closest the centres came: " + closest + " m)");
         h.assertTrue(
            lying == 0,
            "He never lay down against the bike: "
               + lying
               + " ticks swimming at x "
               + player.getX()
               + " ("
               + player.getPose()
               + ") bike "
               + entity.rig().bike().describe()
         );
      } finally {
         player.discard();
         entity.discard();
      }
   }

   private static void losesAWheel(GameTestHelper h, BlockPos p, ServerLevel level) {
      HumveeEntity entity = bike(h, p, -8.0, HumveeLivery.GREEN);

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         Player rider = h.makeMockPlayer();
         long[] seq = new long[]{0L};
         h.assertTrue(entity.mount(rider, 0), "Rider");
         ride(entity, rider, seq, 30, 0.0F, 0.0F, 0.0F);
         ride(entity, rider, seq, 60, 1.0F, 0.0F, 0.0F);
         h.assertTrue(
            rig.speed() > 5.0,
            "Riding: "
               + rig.speed()
               + " "
               + rig.bike().describe()
               + " "
               + rig.bike().lastCrash()
               + " position="
               + manager.root(entity).position()
               + " road="
               + p
               + " held="
               + manager.held(entity)
         );
         Player shooter = h.makeMockPlayer();
         DamageSource source = level.damageSources().mobProjectile(shooter, shooter);
         entity.damagePart(HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.LEFT_FRONT.failureJoules + 10.0, source);

         for (int i = 0; i < 60 && !entity.getPassengers().isEmpty(); i++) {
            manager.tick();
         }

         h.assertTrue(entity.getPassengers().isEmpty() && rig.bike().fallen(), "With the front wheel gone the rider is thrown and the bike falls");
         h.assertTrue(rig.debrisBodies().size() == 1, "The wheel is a loose body: " + rig.debrisBodies().size());

         for (int i = 0; i < 40; i++) {
            manager.tick();
         }

         h.assertTrue(!entity.isRemoved(), "The server is fine");
      } finally {
         entity.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-pitbike-in"
   )
   public static void pitbikeRidesOntoAOneBlockStepOfRealBlocksInArcadeMode(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 1, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
         HumveeEntity entity = bike(h, p, -9.0, HumveeLivery.GREEN);

         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            Player rider = h.makeMockPlayer();
            long[] seq = new long[]{0L};
            h.assertTrue(entity.mount(rider, 0), "Rider");
            ride(entity, rider, seq, 30, 0.0F, 0.0F, 0.0F);
            boolean climbed = false;
            double top = Double.NaN;
            double z = 0.0;

            for (int i = 0; i < 400; i++) {
               ride(entity, rider, seq, 1, hold(entity, 5.0), 0.0F, 0.0F);
               climbed |= rig.car().ledgeClimbing();
               BodyState root = manager.physics().state(rig.car().chassis());
               z = root.position().z() - p.getZ();
               if (z > 20.0 && Double.isNaN(top)) {
                  top = root.position().y() - p.getY();
               }

               if (z > 20.0 && !rig.car().ledgeClimbing()) {
                  break;
               }
            }

            h.assertTrue(!manager.held(entity), "The bike had terrain all the way");
            h.assertTrue(climbed && !rig.bike().fallen(), "The climb assist carried the bike over the block, and the rider stayed on");
            h.assertTrue(!Double.isNaN(top) && top > 0.9 && top < 1.4, "The bike rides on top of the one-block step: " + top + " at z=" + z);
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
      timeoutTicks = 400,
      batch = "ivf-pitbike-moss"
   )
   public static void pitbikeRidesOverMossAndFarmlandAsOverGrass(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 60, 0, false, 28);
      ServerLevel level = h.getLevel();

      for (int x = -28; x <= 28; x++) {
         for (int z = -16; z <= 60; z++) {
            int kind = Math.floorMod(x + z, 8) / 2;
            level.setBlockAndUpdate(p.offset(x, -1, z), (kind == 1 ? Blocks.FARMLAND : (kind == 2 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK)).defaultBlockState());
            if (kind == 3 || kind == 2 && Math.floorMod(z, 4) < 2) {
               level.setBlockAndUpdate(p.offset(x, 0, z), Blocks.MOSS_CARPET.defaultBlockState());
            }
         }
      }

      VehicleTestTerrain.whenReady(
         h,
         () -> {
            VehicleMode mode = VehicleSettingsService.mode(level.getServer());
            VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
            CollisionContext empty = CollisionContext.empty();
            h.assertTrue(ForgeBlockCollisionSource.vehicleShape(Blocks.MOSS_CARPET.defaultBlockState(), level, p, empty).isEmpty(), "Moss carpet does not lift a tyre");
            h.assertTrue(
               ForgeBlockCollisionSource.vehicleShape(Blocks.FARMLAND.defaultBlockState(), level, p, empty).equals(Shapes.block()),
               "Farmland bears a tyre as a full block of dirt"
            );
            h.assertTrue(
               Math.abs(ForgeBlockCollisionSource.vehicleShape(Blocks.WHITE_CARPET.defaultBlockState(), level, p, empty).max(Axis.Y) - 0.0625) < 1.0E-9,
               "Other carpets keep their own shape"
            );
            ForgeBlockCollisionSource source = new ForgeBlockCollisionSource(level, empty);
            BlockPos farmland = p.offset(0, -1, 2);
            h.assertTrue(level.getBlockState(farmland).is(Blocks.FARMLAND), "The field has farmland: " + level.getBlockState(farmland));
            List<CollisionBox> boxes = source.read(new BlockColliderCache.Cell(farmland.getX(), farmland.getY(), farmland.getZ())).orElseThrow();
            h.assertTrue(
               boxes.size() == 1 && Math.abs(boxes.get(0).maximum().y() - 1.0) < 1.0E-9, "The terrain bridge reads farmland as level with the grass: " + boxes
            );
            HumveeEntity entity = bike(h, p, -12.0, HumveeLivery.GREEN);

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = entity.rig();
               Player rider = h.makeMockPlayer();
               long[] seq = new long[]{0L};
               h.assertTrue(entity.mount(rider, 0), "Rider");
               ride(entity, rider, seq, 30, 0.0F, 0.0F, 0.0F);
               String[] where = new String[]{""};
               double jump = 0.0;
               double straightLean = 0.0;
               float[] keys = new float[]{0.0F, 1.0F, -1.0F, 1.0F, -1.0F, 0.0F};
               int[] ticks = new int[]{50, 14, 24, 24, 14, 30};

               for (int part = 0; part < keys.length; part++) {
                  for (int i = 0; i < ticks[part]; i++) {
                     ride(entity, rider, seq, 1, hold(entity, 7.0), 0.0F, keys[part]);
                     if (keys[part] == 0.0F && i > 20) {
                        double vy = Math.abs(manager.physics().state(rig.car().chassis()).linearVelocity().y());
                        if (vy > jump) {
                           where[0] = String.format(
                              Locale.ROOT,
                              "part %d tick %d at x=%.2f z=%.2f lean=%.1f %s",
                              part,
                              i,
                              entity.getX() - p.getX(),
                              entity.getZ() - p.getZ(),
                              leanDegrees(entity),
                              rig.bike().describe()
                           );
                        }

                        jump = Math.max(jump, vy);
                        straightLean = Math.max(straightLean, Math.abs(leanDegrees(entity)));
                     }

                     h.assertTrue(
                        !rig.bike().fallen() && entity.getControllingPassenger() == rider,
                        "The rider stays on across moss and farmland: " + rig.bike().lastCrash() + " " + rig.bike().describe()
                     );
                  }
               }

               h.assertTrue(!manager.held(entity), "The bike had terrain all the way");
               h.assertTrue(entity.getZ() - p.getZ() > 20.0, "It rode across the field: z=" + (entity.getZ() - p.getZ()));
               h.assertTrue(jump < 0.3, "The frame never jumps at a patch's edge: vertical speed up to " + jump + " m/s, " + where[0]);
               h.assertTrue(straightLean < 6.0, "Upright when the keys are let go: " + straightLean);
               h.succeed();
            } finally {
               VehicleTestTerrain.release();
               entity.discard();
               VehicleSettingsService.apply(level.getServer(), mode, "game test");
            }
         }
      );
   }
}
