package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeRig;
import ivf.physics.backend.JoltRuntime;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.render.scene.RenderAssembly;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class HumveeGameTests {
   private HumveeGameTests() {
   }

   static String foreignVehicles(ServerLevel level, VehicleWorld manager, HumveeEntity keeper) {
      TreeMap<String, Integer> counts = new TreeMap<>();

      for (String id : manager.physics().snapshot().bodies().keySet()) {
         if (id.startsWith("humvee/")) {
            int cut = id.indexOf(47, 7);
            counts.merge(cut < 0 ? id.substring(7) : id.substring(7, cut), 1, Integer::sum);
         }
      }

      counts.remove(keeper.getUUID().toString());
      StringBuilder text = new StringBuilder();

      for (Entry<String, Integer> item : counts.entrySet()) {
         Entity e = level.getEntity(UUID.fromString(item.getKey()));
         text.append("; ").append(item.getKey()).append(" (").append(item.getValue()).append(" bodies) ");
         if (e instanceof HumveeEntity v) {
            text.append(
               String.format(
                  Locale.ROOT,
                  "%s at %.1f %.1f %.1f, %d ticks old%s",
                  v.variant(),
                  v.getX(),
                  v.getY(),
                  v.getZ(),
                  v.tickCount,
                  v.isRemoved() ? ", removed " + v.getRemovalReason() : ""
               )
            );
         } else {
            text.append(e == null ? "without its entity" : "of " + e);
         }
      }

      return text.toString();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-assembly-isolation"
   )
   public static void assemblyFramesStayIsolatedAndClientRemovalFreesTrackedBodies(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      ServerLevel level = h.getLevel();
      HumveeEntity keeper = HumveeEntity.spawn(level, p.getX(), p.getY(), p.getZ(), 0.0F);
      h.assertTrue(keeper != null, "Keeper spawn");
      VehicleWorld manager = VehicleWorld.get(level);

      try {
         for (int i = 0; i < 20; i++) {
            HumveeEntity vehicle = HumveeEntity.spawn(level, p.getX() + 7, p.getY(), p.getZ(), 0.0F);
            h.assertTrue(vehicle != null, "Repeated tracked spawn " + i);
            List<BodyHandle> handles = vehicle.rig().bodies();
            manager.tick();
            RenderAssembly.Frame own = manager.rendered(keeper, 0.4);
            RenderAssembly.Frame other = manager.rendered(vehicle, 0.4);
            h.assertTrue(own.snapshot().bodies().size() == keeper.rig().bodies().size(), "Frame must contain only its own assembly");
            h.assertTrue(
               Collections.disjoint(own.snapshot().bodies().keySet(), other.snapshot().bodies().keySet()), "No foreign vehicle may enter the hull blend"
            );
            h.assertTrue(own == manager.rendered(keeper, 0.4), "Model, camera and seat must reuse the same frame");
            h.assertTrue(manager.rendered(keeper, 0.6) != own, "Changing partial tick must refresh presentation");
            vehicle.setRemoved(RemovalReason.DISCARDED);
            vehicle.onClientRemoval();
            vehicle.onClientRemoval();

            for (BodyHandle handle : handles) {
               boolean rejected = false;

               try {
                  manager.physics().definition(handle);
               } catch (IllegalArgumentException var17) {
                  rejected = true;
               }

               h.assertTrue(rejected, "Removed generation must be released " + i);
            }

            long dynamic = manager.physics().snapshot().bodies().keySet().stream().filter(id -> id.startsWith("humvee/")).count();
            h.assertTrue(
               dynamic == keeper.rig().bodies().size(),
               "No leaked vehicle bodies after removal " + i + ": " + dynamic + foreignVehicles(level, manager, keeper)
            );
         }

         h.succeed();
      } finally {
         keeper.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-lifecycle"
   )
   public static void unloadedVehicleIsDetachedAndOtherVehiclesKeepStepping(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      ServerLevel level = h.getLevel();
      HumveeEntity keeper = HumveeEntity.spawn(level, p.getX(), p.getY(), p.getZ(), 0.0F);
      HumveeEntity leaving = HumveeEntity.spawn(level, p.getX() + 15, p.getY(), p.getZ(), 0.0F);
      h.assertTrue(keeper != null && leaving != null, "Spawn");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         manager.tick();
         List<BodyHandle> leavingBodies = leaving.rig().bodies();
         long before = manager.physics().stepIndex();
         leaving.setRemoved(RemovalReason.UNLOADED_TO_CHUNK);
         h.assertTrue(!manager.contains(leaving), "Unload-style removal must detach the vehicle");

         for (BodyHandle handle : leavingBodies) {
            boolean rejected = false;

            try {
               manager.physics().definition(handle);
            } catch (IllegalArgumentException var16) {
               rejected = true;
            }

            h.assertTrue(rejected, "Unloaded vehicle's native bodies must be released");
         }

         for (int i = 0; i < 3; i++) {
            manager.tick();
         }

         h.assertTrue(manager.physics().stepIndex() == before + 18L, "Remaining vehicles must keep stepping 6 times per tick");
         HumveeEntity returning = HumveeEntity.spawn(level, p.getX() + 15, p.getY(), p.getZ(), 0.0F);
         h.assertTrue(returning != null, "A reloaded vehicle must be accepted");
         returning.discard();
         h.succeed();
      } finally {
         keeper.discard();
         if (!leaving.isRemoved()) {
            leaving.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-leaving"
   )
   public static void vehicleCarriedIntoUntrackedChunkLeavesAfterThePublication(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 311, 6));
      ServerLevel level = h.getLevel();
      int east = (p.getX() >> 4) + 1 << 4;
      ChunkPos hidden = new ChunkPos(east >> 4, p.getZ() + 8 >> 4);
      List<ChunkPos> chunks = List.of(hidden, new ChunkPos(hidden.x - 1, hidden.z), new ChunkPos(p.getX() - 4 >> 4, p.getZ() >> 4));
      VehicleTestTerrain.whenReady(
         h,
         level,
         chunks,
         p.getY(),
         () -> {
            HumveeEntity leaving = HumveeEntity.spawn(level, east - 0.6, p.getY(), p.getZ() + 8, 0.0F);
            HumveeEntity keeper = HumveeEntity.spawn(level, p.getX() - 4, p.getY(), p.getZ(), 0.0F);
            PersistentEntitySectionManager<?> sections = null;

            try {
               h.assertTrue(leaving != null && keeper != null, "Spawn");

               for (Field field : ServerLevel.class.getDeclaredFields()) {
                  if (field.getType() == PersistentEntitySectionManager.class) {
                     field.setAccessible(true);
                     sections = (PersistentEntitySectionManager<?>)field.get(level);
                  }
               }

               h.assertTrue(
                  sections != null && keeper.chunkPosition().x != hidden.x,
                  "The entity sections are found, the keeper is not in the chunk that is hidden"
               );
               VehicleWorld manager = VehicleWorld.get(level);
               manager.tick();
               sections.updateChunkStatus(hidden, Visibility.HIDDEN);
               VehicleWorld.HOLD_SHORT_OF_UNTICKED = false;
               BodyHandle chassis = leaving.rig().car().chassis();
               PhysicsWorld physics = manager.physics();
               physics.addImpulse(chassis, new Vec3(physics.definition(chassis).mass().mass() * 25.0, 0.0, 0.0), physics.state(chassis).centerOfMass());
               long before = physics.stepIndex();

               int ticks;
               for (ticks = 0; manager.contains(leaving) && ticks < 10; ticks++) {
                  manager.tick();
               }

               h.assertTrue(VehicleWorld.find(level) == manager && !manager.physics().faulted(), "The world did not fault");
               h.assertTrue(
                  !manager.contains(leaving) && manager.contains(keeper),
                  "The vehicle that left is detached, the keeper stays (after " + ticks + " ticks, at x " + leaving.getX() + " of the border " + east + ")"
               );
               h.assertTrue(manager.physics().stepIndex() == before + 6L * ticks, "Every tick stepped the same world");
               manager.tick();
               h.assertTrue(manager.physics().stepIndex() == before + 6L * (ticks + 1), "And it steps on");
               h.succeed();
            } catch (ReflectiveOperationException var17) {
               throw new GameTestAssertException("The entity sections: " + var17);
            } finally {
               VehicleWorld.HOLD_SHORT_OF_UNTICKED = true;
               if (sections != null) {
                  sections.updateChunkStatus(hidden, Visibility.TICKING);
               }

               if (keeper != null) {
                  keeper.discard();
               }

               if (leaving != null) {
                  leaving.discard();
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-held-short"
   )
   public static void vehicleHeldShortOfAnUntrackedChunkGoesOnWhenItTracks(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 311, 6));
      ServerLevel level = h.getLevel();
      int east = (p.getX() >> 4) + 1 << 4;
      ChunkPos hidden = new ChunkPos(east >> 4, p.getZ() + 8 >> 4);
      List<ChunkPos> chunks = List.of(hidden, new ChunkPos(hidden.x - 1, hidden.z));
      VehicleTestTerrain.whenReady(
         h,
         level,
         chunks,
         p.getY(),
         () -> {
            HumveeEntity going = HumveeEntity.spawn(level, east - 9, p.getY(), p.getZ() + 8, 0.0F);
            PersistentEntitySectionManager<?> sections = null;

            try {
               h.assertTrue(going != null, "Spawn");

               for (Field field : ServerLevel.class.getDeclaredFields()) {
                  if (field.getType() == PersistentEntitySectionManager.class) {
                     field.setAccessible(true);
                     sections = (PersistentEntitySectionManager<?>)field.get(level);
                  }
               }

               h.assertTrue(sections != null, "The entity sections are found");
               VehicleWorld manager = VehicleWorld.get(level);
               PhysicsWorld physics = manager.physics();
               BodyHandle chassis = going.rig().car().chassis();
               manager.tick();
               physics.addImpulse(chassis, new Vec3(physics.definition(chassis).mass().mass() * 25.0, 0.0, 0.0), physics.state(chassis).centerOfMass());
               manager.tick();
               double speed = physics.heldVelocity(chassis).x();
               h.assertTrue(speed > 20.0, "It runs east at about 25 m/s: " + speed);
               sections.updateChunkStatus(hidden, Visibility.HIDDEN);

               for (int i = 0; i < 10; i++) {
                  manager.tick();
               }

               double heldAt = going.getX();
               h.assertTrue(
                  manager.contains(going) && physics.frozen(chassis) && !physics.faulted(),
                  "Held, in the world: " + manager.contains(going) + " frozen " + physics.frozen(chassis)
               );
               h.assertTrue(heldAt < east - 1, "Short of the chunk: x " + heldAt + " of the border " + east);
               h.assertTrue(physics.heldVelocity(chassis).x() > 20.0, "Its velocity kept aside: " + physics.heldVelocity(chassis).x());
               sections.updateChunkStatus(hidden, Visibility.TICKING);

               for (int i = 0; i < 10; i++) {
                  manager.tick();
               }

               h.assertTrue(manager.contains(going) && !physics.frozen(chassis), "Let go when the chunk tracks its entities");
               h.assertTrue(going.getX() > east + 3, "And on into it at its speed: x " + going.getX() + " of the border " + east);
               h.succeed();
            } catch (ReflectiveOperationException var18) {
               throw new GameTestAssertException("The entity sections: " + var18);
            } finally {
               if (sections != null) {
                  sections.updateChunkStatus(hidden, Visibility.TICKING);
               }

               if (going != null) {
                  going.discard();
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-lifecycle"
   )
   public static void vehicleWithoutLoadedTerrainIsHeldWhileOthersStillStep(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      ServerLevel level = h.getLevel();
      HumveeEntity keeper = HumveeEntity.spawn(level, p.getX(), p.getY(), p.getZ(), 0.0F);
      HumveeEntity far = HumveeEntity.spawn(level, p.getX() + 60000, p.getY(), p.getZ() + 60000, 0.0F);
      h.assertTrue(keeper != null, "Spawn");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         if (far != null) {
            long before = manager.physics().stepIndex();
            double y = keeper.getY();

            for (int i = 0; i < 4; i++) {
               manager.tick();
            }

            h.assertTrue(manager.held(far), "A vehicle over unloaded chunks must be held in place");
            h.assertTrue(!manager.held(keeper), "A vehicle over loaded chunks must not be held");
            h.assertTrue(manager.physics().stepIndex() == before + 24L, "Physics must keep stepping for everyone else");
            h.assertTrue(keeper.getY() < y - 1.0E-6, "The loaded vehicle must still fall under gravity: " + keeper.getY() + " vs " + y);
            h.succeed();
            return;
         }

         h.succeed();
      } finally {
         keeper.discard();
         if (far != null) {
            far.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-fault"
   )
   public static void physicsFaultRebuildsTheWorldInsteadOfCrashingTheTick(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      HumveeEntity vehicle = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 37.0F);
      h.assertTrue(vehicle != null, "Spawn");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         manager.tick();
         manager.tick();
         float yawBefore = vehicle.getYRot();
         BodyHandle chassis = vehicle.rig().car().chassis();
         manager.physics().addImpulse(chassis, new Vec3(0.0, 0.0, 1.0E9), manager.physics().state(chassis).centerOfMass());

         for (int i = 0; i < 4 && VehicleWorld.find(level) == manager; i++) {
            manager.tick();
         }

         h.assertTrue(VehicleWorld.find(level) != manager, "A faulted world must be detected and discarded");
         VehicleWorld fresh = VehicleWorld.get(level);
         fresh.ensure(vehicle);
         fresh.tick();
         h.assertTrue(fresh.contains(vehicle), "The vehicle must be rebuilt in a new world");
         h.assertTrue(
            Math.abs(Mth.wrapDegrees(vehicle.getYRot() - yawBefore)) < 2.0F, "Orientation must survive the rebuild: " + yawBefore + " -> " + vehicle.getYRot()
         );
         h.succeed();
      } finally {
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void indexedHumveePacketKeepsMillimetreAccuracyAtWorldBorder(GameTestHelper h) {
      UUID uuid = UUID.randomUUID();
      Quat q = Quat.axisAngle(new Vec3(1.0, 2.0, 3.0), 0.7);

      try (
         PhysicsWorld world = new PhysicsWorld();
         HumveeRig rig = new HumveeRig(world, "humvee/" + uuid, new Vec3(2.9999999E7, 70.0, -2.9999999E7), q);
      ) {
         h.assertTrue(rig.bodies().size() == 16, "Stable indexed body inventory");
         VehicleNetwork.State packet = new VehicleNetwork.State(42, uuid, 120L, world.snapshot().bodies(), Map.of(), true, 750.0F, 1, false, true, 0.0F, 0);
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            VehicleNetwork.encodeState(packet, buffer);
            int bytes = buffer.readableBytes();
            h.assertTrue(bytes < 950, "Indexed packet must fit under 950 bytes, got " + bytes);
            VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);

            for (Entry<String, BodyState> entry : packet.bodies().entrySet()) {
               BodyState a = entry.getValue();
               BodyState b = decoded.bodies().get(entry.getKey());
               h.assertTrue(a.position().subtract(b.position()).length() < 1.0E-5, "Relative pose precision at world border");
               h.assertTrue(a.centerOfMass().subtract(b.centerOfMass()).length() < 1.0E-5, "Material-derived COM precision");
            }

            int indexOffset = 85;
            buffer.setByte(indexOffset, 0);
            buffer.readerIndex(0);
            boolean rejected = false;

            try {
               VehicleNetwork.decodeState(buffer);
            } catch (IllegalArgumentException var22) {
               rejected = true;
            }

            h.assertTrue(rejected, "Root/duplicate body indices must be rejected");
            LoggerFactory.getLogger(HumveeGameTests.class).info("IVF indexed Humvee state bytes={}", bytes);
            h.succeed();
         } finally {
            buffer.release();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void humveePacketsPreserveReverseFullPoseAndRejectInvalidControls(GameTestHelper h) {
      UUID id = UUID.randomUUID();
      Quat q = Quat.axisAngle(Vec3.Z, 0.8);
      BodyState state = new BodyState(new Vec3(3.0, 4.0, 5.0), q, new Vec3(3.4, 4.0, 5.0), new Vec3(1.0, 2.0, 3.0), new Vec3(0.1, 0.2, 0.3), true);
      VehicleNetwork.State packet = new VehicleNetwork.State(
         42, id, 120L, Map.of("test/chassis", state), Map.of(id, 0), true, 750.0F, -1, true, true, -2.0F, 3, true
      );
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

      try {
         VehicleNetwork.encodeState(packet, buffer);
         h.assertTrue(packet.equals(VehicleNetwork.decodeState(buffer)), "Snapshot must preserve all components, quaternion, reverse and seats");
      } finally {
         buffer.release();
      }

      boolean invalid = false;

      try {
         new VehicleNetwork.Controls(42, 0L, Float.NaN, 0.0F, 0.0F, false, false, false);
      } catch (IllegalArgumentException var10) {
         invalid = true;
      }

      h.assertTrue(invalid, "Non-finite controls must be rejected before physics");
      h.succeed();
   }

   private static BlockPos oneBlockStepTrack(GameTestHelper h) {
      return oneBlockStepTrack(h, false);
   }

   private static BlockPos oneBlockStepTrack(GameTestHelper h, boolean singleBlock) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int z = -12; z <= 24; z++) {
            for (int y = 0; y <= 6; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
         }
      }

      for (int x = -7; x <= 7; x++) {
         for (int z = -12; z <= 24; z++) {
            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      if (singleBlock) {
         level.setBlockAndUpdate(p.offset(0, 0, 12), Blocks.STONE.defaultBlockState());
      } else {
         for (int x = -7; x <= 7; x++) {
            for (int z = 12; z <= 24; z++) {
               level.setBlockAndUpdate(p.offset(x, 0, z), Blocks.STONE.defaultBlockState());
            }
         }
      }

      return p;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-ledge"
   )
   public static void humveeDrivesOntoAOneBlockStepOfRealBlocksInArcadeMode(GameTestHelper h) {
      BlockPos p = oneBlockStepTrack(h);
      ServerLevel level = h.getLevel();
      VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
      HumveeEntity entity = HumveeEntity.spawn(level, p.getX() + 0.5, p.getY() + 0.4, p.getZ() - 6.5, 0.0F);
      h.assertTrue(entity != null, "Spawn on clear terrain");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         Player driver = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), "Player must enter the driver seat");
         long sequence = 1L;
         boolean climbed = false;
         double top = Double.NaN;
         double z = 0.0;
         double slowest = Double.MAX_VALUE;

         for (int i = 0; i < 400; i++) {
            entity.control(driver, new VehicleNetwork.Controls(entity.getId(), sequence++, 1.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
            climbed |= rig.car().ledgeClimbing();
            BodyState root = manager.physics().state(rig.car().chassis());
            z = root.position().z() - p.getZ();
            if (climbed && z < 16.0) {
               slowest = Math.min(slowest, rig.speed());
            }

            if (z > 16.0 && Double.isNaN(top)) {
               top = root.position().y() - p.getY();
            }

            if (z > 16.0 && !rig.car().ledgeClimbing()) {
               break;
            }
         }

         h.assertTrue(!manager.held(entity), "The vehicle must have terrain all the way: it was held");
         h.assertTrue(rig.climbAssist(), "Arcade mode switches the climb on");
         h.assertTrue(climbed, "The climb assist must have carried the vehicle over the block");
         h.assertTrue(
            !Double.isNaN(top) && top > 0.95 && top < 1.25, "The Humvee must stand on top of the one-block step, height above the floor: " + top + " at z=" + z
         );
         h.assertTrue(slowest > 4.0, "It does not stop at the block: slowest " + slowest + " m/s");
         h.assertTrue(!rig.car().ledgeClimbing() && !manager.physics().ghostingWalls(rig.car().chassis()), "Nothing stays ghosted after the climb");
         h.assertTrue(level.getBlockState(p.offset(0, 0, 12)).is(Blocks.STONE), "The step must be untouched");
         h.succeed();
      } finally {
         if (entity != null) {
            entity.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-ledge"
   )
   public static void arcadeHumveeDrivesOverASingleBlockBetweenItsWheels(GameTestHelper h) {
      BlockPos p = oneBlockStepTrack(h, true);
      ServerLevel level = h.getLevel();
      VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
      HumveeEntity entity = HumveeEntity.spawn(level, p.getX() + 0.5, p.getY() + 0.4, p.getZ() - 6.5, 0.0F);
      h.assertTrue(entity != null, "Spawn on clear terrain");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         Player driver = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), "Driver mounts");
         double maximumHeight = 0.0;
         double z = 0.0;
         boolean climbed = false;

         for (int i = 0; i < 400; i++) {
            entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
            BodyState root = manager.physics().state(rig.car().chassis());
            maximumHeight = Math.max(maximumHeight, root.position().y() - p.getY());
            z = root.position().z() - p.getZ();
            climbed |= rig.car().ledgeClimbing();
            if (z > 20.0 && !rig.car().ledgeClimbing()) {
               break;
            }
         }

         h.assertTrue(rig.climbAssist() && climbed, "Arcade detects the single cube ahead of the bumper");
         h.assertTrue(maximumHeight > 0.8 && z > 19.0, "Truck rises and drives over: height=" + maximumHeight + ", z=" + z);
         h.assertTrue(!manager.held(entity), "Terrain remained available");
         h.assertTrue(!rig.car().ledgeClimbing() && !manager.physics().ghostingWalls(rig.car().chassis()), "Collision exceptions end after passing the block");
         h.assertTrue(level.getBlockState(p.offset(0, 0, 12)).is(Blocks.STONE), "The obstacle remains a real stone block");
         h.succeed();
      } finally {
         entity.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-ledge"
   )
   public static void humveeCrawlsUpAOneBlockStepInRealisticMode(GameTestHelper h) {
      BlockPos p = oneBlockStepTrack(h);
      ServerLevel level = h.getLevel();
      VehicleSettingsService.apply(level.getServer(), VehicleMode.REALISTIC, "game test");
      HumveeEntity entity = HumveeEntity.spawn(level, p.getX() + 0.5, p.getY() + 0.4, p.getZ() - 6.5, 0.0F);
      h.assertTrue(entity != null, "Spawn on clear terrain");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         Player driver = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), "Player must enter the driver seat");
         long sequence = 1L;
         double z = 0.0;
         double height = 0.0;
         boolean climbed = false;

         for (int i = 0; i < 400; i++) {
            entity.control(driver, new VehicleNetwork.Controls(entity.getId(), sequence++, 1.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
            climbed |= rig.car().ledgeClimbing();
            BodyState root = manager.physics().state(rig.car().chassis());
            z = root.position().z() - p.getZ();
            height = root.position().y() - p.getY();
         }

         h.assertTrue(rig.climbAssist() && rig.climbGentle() && climbed, "Realistic mode carries it with the gentle climb");
         h.assertTrue(z > 12.0 && height > 0.7, "The truck is up on the block: z=" + z + ", height " + height);
         h.succeed();
      } finally {
         VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
         if (entity != null) {
            entity.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100
   )
   public static void vehicleModeIsSavedAppliedAndOnlyAnOperatorChangesIt(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      MinecraftServer server = level.getServer();
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      VehicleMode original = VehicleSettingsService.mode(server);
      HumveeEntity entity = HumveeEntity.spawn(level, p.getX(), p.getY(), p.getZ(), 0.0F);
      h.assertTrue(entity != null, "Spawn");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = entity.rig();
         VehicleSettingsService.apply(server, VehicleMode.REALISTIC, "game test");
         CompoundTag tag = IvfSettings.get(server).save(new CompoundTag());
         h.assertTrue(IvfSettings.load(tag).mode() == VehicleMode.REALISTIC, "Realistic is saved");
         VehicleSettingsService.apply(server, VehicleMode.ARCADE, "game test");
         h.assertTrue(IvfSettings.load(IvfSettings.get(server).save(new CompoundTag())).mode() == VehicleMode.ARCADE, "Arcade is saved");
         h.assertTrue(IvfSettings.load(new CompoundTag()).mode() == VehicleMode.DEFAULT, "A world without the file gets the default");
         CompoundTag damaged = new CompoundTag();
         damaged.putString("VehicleMode", "warp");
         h.assertTrue(IvfSettings.load(damaged).mode() == VehicleMode.DEFAULT, "An unknown mode in the file is not a failure");
         manager.tick();
         h.assertTrue(rig.climbAssist(), "Arcade: the climb is on");
         VehicleSettingsService.apply(server, VehicleMode.REALISTIC, "game test");
         manager.tick();
         h.assertTrue(!rig.climbAssist(), "Realistic: the climb is off for a vehicle that was already there");
         VehicleSettingsService.apply(server, VehicleMode.ARCADE, "game test");
         manager.tick();
         h.assertTrue(rig.climbAssist(), "...and on again");
         FakePlayer player = FakePlayerFactory.getMinecraft(level);
         h.assertTrue(!VehicleSettingsService.canChange(player), "A fake player is not an operator");
         h.assertTrue(!VehicleSettingsService.change(player, VehicleMode.REALISTIC), "The change is refused");
         h.assertTrue(VehicleSettingsService.mode(server) == VehicleMode.ARCADE, "...and nothing changed");
         h.assertTrue(VehicleMode.parse("Realistic").orElseThrow() == VehicleMode.REALISTIC && VehicleMode.parse("warp").isEmpty(), "The command words");
         boolean rejected = false;

         try {
            new VehicleNetwork.SetMode(7);
         } catch (IllegalArgumentException var16) {
            rejected = true;
         }

         h.assertTrue(rejected, "A mode that does not exist is not a packet");
         h.succeed();
      } finally {
         VehicleSettingsService.apply(server, original, "game test");
         entity.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100
   )
   public static void humveeRegistrySeatsAuthoritativeControlsDoorsAndSave(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      HumveeEntity entity = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 0.0F);
      h.assertTrue(entity != null, "Registered item/entity must spawn on clear terrain");

      try {
         HumveeRig rig = entity.rig();
         VehicleWorld manager = VehicleWorld.get(level);
         String expectedNative = System.getProperty("ivf.expectedCollisionCandidate");
         if (expectedNative != null) {
            h.assertTrue(
               JoltRuntime.collisionCandidateLoaded() == Boolean.parseBoolean(expectedNative),
               "Forge must load the native implementation selected by this build"
            );
         }

         LoggerFactory.getLogger(HumveeGameTests.class)
            .info("IVF native source={} candidate={}", JoltRuntime.loadedSource(), JoltRuntime.collisionCandidateLoaded());
         double mass = rig.bodies().stream().mapToDouble(b -> manager.physics().definition(b).mass().mass()).sum();
         h.assertTrue(Math.abs(mass - 5103.0) < 1.0E-6, "All physical bodies must sum to 5103 kg");
         Player driver = h.makeMockPlayer();
         Player stranger = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), "Player must enter physical driver seat");
         entity.control(stranger, new VehicleNetwork.Controls(entity.getId(), 0L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 0.0, "Non-driver input must be rejected");
         entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 1L, 1.0F, 0.0F, 0.0F, false, false, false));
         h.assertTrue(rig.input().throttle() == 1.0 && rig.engine().running(), "Driver input and engine start");
         entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 0L, 0.0F, 1.0F, 0.0F, true, false, false));
         h.assertTrue(rig.input().throttle() == 1.0, "Old sequence must be rejected");
         driver.stopRiding();
         h.assertTrue(rig.input().parking() && rig.input().throttle() == 0.0, "Dismount must release propulsion and park");
         rig.setDoor("hatch1", true);

         for (int i = 0; i < 25; i++) {
            manager.tick();
         }

         h.assertTrue(Math.abs(manager.physics().hingeAngle(rig.doors().get(0).hinge().id())) > 0.15, "Source door must move as physical hinged body");
         CompoundTag saved = new CompoundTag();
         entity.saveWithoutId(saved);
         h.assertTrue(
            saved.getList("IvfRotation", 6).size() == 4 && !saved.getList("IvfOpenPanels", 8).isEmpty(),
            "Save must keep full roll/pitch quaternion and open panels"
         );
         h.assertTrue(!level.getBlockState(p.below()).isAir(), "Vehicle must not destroy blocks");
         h.succeed();
      } finally {
         if (entity != null) {
            entity.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200
   )
   public static void aDoorKnockedPartShutIsSavedWhereItWas(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      HumveeEntity entity = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 0.0F);
      HumveeEntity restored = null;
      h.assertTrue(entity != null, "spawned");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         PhysicsWorld world = manager.physics();
         HumveeRig rig = entity.rig();
         HumveeRig.Door door = rig.doors().stream().filter(d -> d.spec().mesh().equals("hatch1")).findFirst().orElseThrow();
         rig.setDoor("hatch1", true);

         for (int i = 0; i < 40; i++) {
            manager.tick();
         }

         BodyState hull = world.state(door.hinge().bodyA());
         BodyState panel = world.state(door.body());
         Vec3 opening = hull.rotation().rotate(door.spec().axis()).cross(panel.centerOfMass().subtract(hull.worldPoint(door.hinge().anchorA()))).normalized();
         world.addImpulse(door.body(), opening.multiply(-Math.signum(door.spec().angle()) * 150.0), panel.centerOfMass());

         for (int i = 0; i < 60; i++) {
            manager.tick();
         }

         double knocked = world.hingeAngle(door.hinge().id());
         h.assertTrue(
            rig.open("hatch1") && Math.abs(knocked) < Math.abs(door.spec().angle()) - 0.2 && Math.abs(knocked) > 0.2, "knocked part-way shut: " + knocked
         );
         CompoundTag saved = entity.saveWithoutId(new CompoundTag());
         saved.putUUID("UUID", UUID.randomUUID());
         h.assertTrue(saved.getCompound("IvfPanelHolds").contains("hatch1"), "its angle is saved: " + saved.getCompound("IvfPanelHolds"));
         entity.remove(RemovalReason.UNLOADED_TO_CHUNK);
         restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         restored.load(saved);
         level.addFreshEntity(restored);
         HumveeRig loaded = VehicleWorld.get(level).ensure(restored).rig();
         HumveeRig.Door again = loaded.doors().stream().filter(d -> d.spec().mesh().equals("hatch1")).findFirst().orElseThrow();

         for (int i = 0; i < 60; i++) {
            VehicleWorld.get(level).tick();
         }

         double angle = VehicleWorld.get(level).physics().hingeAngle(again.hinge().id());
         h.assertTrue(loaded.open("hatch1") && Math.abs(angle - knocked) < 0.05, "loaded where it was knocked: " + angle + " saved " + knocked);
         h.succeed();
      } finally {
         if (entity != null) {
            entity.discard();
         }

         if (restored != null) {
            restored.discard();
         }
      }
   }
}
