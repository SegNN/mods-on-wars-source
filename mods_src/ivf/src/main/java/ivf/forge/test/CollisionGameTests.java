package ivf.forge.test;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeBlockCollisionSource;
import ivf.forge.ForgeCollisionScene;
import ivf.forge.ForgeGeometry;
import ivf.forge.ForgeTerrainBridge;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.RigidPart;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.bridge.GroupedBlockColliderCache;
import ivf.physics.bridge.PhysicsTickClock;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class CollisionGameTests {
   private CollisionGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void cachedTerrainObservesChunkWritesAndNeighbourDependentShapes(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));

      for (int tileHeight : new int[]{1, 4}) {
         level.setBlockAndUpdate(p.east(), Blocks.AIR.defaultBlockState());
         level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());

         try (
            PhysicsWorld w = new PhysicsWorld();
            GroupedBlockColliderCache cache = new GroupedBlockColliderCache(w, "revision-test", 100, tileHeight);
         ) {
            ForgeBlockCollisionSource source = new ForgeBlockCollisionSource(level, CollisionContext.empty());
            BlockColliderCache.Cell cell = new BlockColliderCache.Cell(p.getX(), p.getY(), p.getZ());
            cache.synchronize(List.of(cell), source);
            List<BodyHandle> handles = cache.bodies();
            cache.synchronize(List.of(cell), source);
            h.assertTrue(handles.equals(cache.bodies()), "Unchanged native handles must be reused");
            Vec3 center = cell.origin().add(new Vec3(0.5, 0.5, 0.5));
            h.assertTrue(!w.castBox(center, new Vec3(0.1, 0.1, 0.1), Vec3.ZERO, cache.bodies()).isEmpty(), "Original stone collider");
            level.getChunkAt(p).setBlockState(p, Blocks.AIR.defaultBlockState(), false);
            cache.synchronize(List.of(cell), source);
            h.assertTrue(w.castBox(center, new Vec3(0.1, 0.1, 0.1), Vec3.ZERO, cache.bodies()).isEmpty(), "Direct chunk write must invalidate cached collision");
            level.setBlockAndUpdate(p, Blocks.OAK_FENCE.defaultBlockState());
            cache.synchronize(List.of(cell), source);
            level.setBlockAndUpdate(p.east(), Blocks.STONE.defaultBlockState());
            cache.synchronize(List.of(cell), source);
            Vec3 arm = cell.origin().add(new Vec3(0.94, 0.7, 0.5));
            h.assertTrue(!w.castBox(arm, new Vec3(0.02, 0.02, 0.02), Vec3.ZERO, cache.bodies()).isEmpty(), "Neighbour update must rebuild the fence arm");
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void volumeTerrainPreservesTunnelAndObservesUpperSliceWrites(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      BlockPos base = new BlockPos(Math.floorDiv(p.getX(), 4) * 4, Math.floorDiv(p.getY(), 4) * 4, Math.floorDiv(p.getZ(), 4) * 4);

      for (int y = 0; y < 4; y++) {
         for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
               level.setBlockAndUpdate(base.offset(x, y, z), x == 1 && z == 1 ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
         }
      }

      try (
         PhysicsWorld w = new PhysicsWorld();
         GroupedBlockColliderCache cache = new GroupedBlockColliderCache(w, "volume-test", 100, 4);
      ) {
         ForgeBlockCollisionSource source = new ForgeBlockCollisionSource(level, CollisionContext.empty());
         BlockColliderCache.Cell cell = new BlockColliderCache.Cell(base.getX() + 1, base.getY(), base.getZ() + 1);
         cache.synchronize(List.of(cell), source);
         h.assertTrue(cache.bodyCount() == 1, "Four layers must share one native tile");

         for (int y = 0; y < 4; y++) {
            Vec3 center = cell.origin().add(new Vec3(0.5, y + 0.5, 0.5));
            h.assertTrue(w.castBox(center, new Vec3(0.1, 0.1, 0.1), Vec3.ZERO, cache.bodies()).isEmpty(), "Vertical tunnel must remain empty");
         }

         BlockPos edited = base.offset(0, 3, 0);
         Vec3 center = new Vec3(edited.getX() + 0.5, edited.getY() + 0.5, edited.getZ() + 0.5);
         h.assertTrue(!w.castBox(center, new Vec3(0.1, 0.1, 0.1), Vec3.ZERO, cache.bodies()).isEmpty(), "Upper slice must be solid before removal");
         List<BodyHandle> handles = cache.bodies();
         cache.synchronize(List.of(new BlockColliderCache.Cell(cell.x(), cell.y() + 3, cell.z())), source);
         h.assertTrue(handles.equals(cache.bodies()), "Moving the query within the volume must preserve native bodies");
         level.getChunkAt(edited).setBlockState(edited, Blocks.AIR.defaultBlockState(), false);
         cache.synchronize(List.of(cell), source);
         h.assertTrue(
            w.castBox(center, new Vec3(0.1, 0.1, 0.1), Vec3.ZERO, cache.bodies()).isEmpty(), "Direct write in an upper slice must invalidate the volume"
         );
         h.succeed();
      }
   }

   private static BodyDefinition roof(Vec3 position, Vec3 velocity, Vec3 omega) {
      return BodyDefinition.assembled(
         "test/roof",
         List.of(new RigidPart("plate", new ShapeSpec.Box(new Vec3(2.0, 0.1, 3.0)), 1000.0, Vec3.ZERO, Quat.IDENTITY)),
         position,
         Quat.IDENTITY,
         velocity,
         omega,
         0.8,
         0.0
      );
   }

   private static Vec3 origin(GameTestHelper helper) {
      BlockPos p = helper.absolutePos(new BlockPos(6, 3, 6));
      return new Vec3(p.getX(), p.getY(), p.getZ());
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-standing"
   )
   public static void playerLandsWalksAndStandsWithoutJitter(GameTestHelper helper) {
      try (PhysicsWorld world = new PhysicsWorld(WorldConfig.defaults().withGravity(Vec3.ZERO))) {
         Vec3 p = origin(helper);
         BodyHandle hull = world.addBody(roof(p, Vec3.ZERO, Vec3.ZERO));
         ArmorStand proxy = new ArmorStand(helper.getLevel(), p.x(), p.y(), p.z());
         ForgeAssemblyBinding binding = new ForgeAssemblyBinding(world, proxy, hull, List.of(hull));
         helper.assertTrue(proxy.isNoGravity() && Math.abs(proxy.getBoundingBox().minX - (p.x() - 2.0)) < 0.001, "Entity must map actual model bounds automatically");

         try (ForgeCollisionScene scene = ForgeCollisionScene.register(helper.getLevel(), world, List.of())) {
            scene.bind(binding);
            helper.assertTrue(helper.getLevel().noCollision(proxy, proxy.getBoundingBox()), "Vehicle proxy must not collide with its own native assembly");
            helper.assertTrue(scene.frame().current().step() == 0L, "Scene initialized on current physics frame");
            Player player = helper.makeMockPlayer();
            player.setPos(p.x(), p.y() + 2.0, p.z());
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -3.0, 0.0));
            helper.assertTrue(Math.abs(player.getY() - (p.y() + 0.101)) < 0.002, "Player must land on roof geometry");
            helper.assertTrue(player.onGround(), "Vanilla movement must recognize IVF support");
            helper.assertTrue(!helper.getLevel().noCollision(player, player.getBoundingBox().move(0.0, -0.1, 0.0)), "Vanilla crouch clearance must see roof");
            double y = player.getY();

            for (int i = 0; i < 100; i++) {
               player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
            }

            helper.assertTrue(Math.abs(player.getY() - y) < 1.0E-4, "Roof standing must not oscillate");
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.5, -0.08, 0.0));
            helper.assertTrue(Math.abs(player.getX() - (p.x() + 0.5)) < 0.001 && Math.abs(player.getY() - y) < 0.001, "Walking must remain on roof");
            helper.succeed();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-carry"
   )
   public static void playerFollowsMovingRotatingBodyExactlyOncePerFrame(GameTestHelper helper) {
      try (PhysicsWorld world = new PhysicsWorld(WorldConfig.defaults().withGravity(Vec3.ZERO))) {
         Vec3 p = origin(helper);
         BodyHandle hull = world.addBody(roof(p, new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.6, 0.0)));
         PhysicsTickClock clock = new PhysicsTickClock(world);
         ArmorStand proxy = new ArmorStand(helper.getLevel(), p.x(), p.y(), p.z());
         ForgeAssemblyBinding binding = new ForgeAssemblyBinding(world, proxy, hull, List.of(hull));

         try (ForgeCollisionScene scene = ForgeCollisionScene.register(helper.getLevel(), world, List.of(hull))) {
            scene.bind(binding);
            Player player = helper.makeMockPlayer();
            player.setPos(p.x() + 1.0, p.y() + 0.101, p.z() + 0.5);
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
            Vec3 anchor = ForgeGeometry.physics(player.getBoundingBox()).feet().subtract(p);

            for (int tick = 0; tick < 20; tick++) {
               PhysicsTickClock.Frame frame = clock.tick(i -> {});
               binding.synchronize(frame);
               scene.publish(frame);
               player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
               Vec3 expected = world.state(hull).worldPoint(anchor);
               helper.assertTrue(
                  ForgeGeometry.physics(player.getBoundingBox()).feet().subtract(expected).length() < 0.003, "Character must follow translation and rotation"
               );
               Vec3 before = ForgeGeometry.physics(player.getBoundingBox()).feet();
               player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
               helper.assertTrue(ForgeGeometry.physics(player.getBoundingBox()).feet().subtract(before).length() < 1.0E-4, "Do not carry twice in one frame");
            }

            helper.succeed();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void terrainPreparationMapsLiveVoxelWorldAndCachesIt(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      Vec3 p = origin(helper);
      BlockPos pos = new BlockPos((int)p.x(), (int)p.y() - 2, (int)p.z());
      level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());

      try (
         PhysicsWorld world = new PhysicsWorld(WorldConfig.defaults().withGravity(Vec3.ZERO));
         ForgeTerrainBridge terrain = new ForgeTerrainBridge(level, world, CollisionContext.empty(), 7000);
      ) {
         BodyHandle hull = world.addBody(roof(p, Vec3.ZERO, Vec3.ZERO));
         terrain.prepareTick(List.of(hull), 20.0);
         helper.assertTrue(terrain.terrainBodyCount() > 0, "Prepared swept region must import nearby blocks");
         long revision = world.snapshot().topologyRevision();
         terrain.prepareTick(List.of(hull), 20.0);
         helper.assertTrue(world.snapshot().topologyRevision() == revision, "Unchanged blocks must retain native bodies");
         helper.succeed();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-player-model-gap"
   )
   public static void playerPassesEmptyModelGapButHitsItsParts(GameTestHelper helper) {
      try (PhysicsWorld world = new PhysicsWorld(WorldConfig.defaults().withGravity(Vec3.ZERO))) {
         Vec3 p = origin(helper);
         List<RigidPart> parts = List.of(
            new RigidPart("left", new ShapeSpec.Box(new Vec3(0.2, 2.0, 0.5)), 500.0, new Vec3(-1.0, 0.0, 0.0), Quat.IDENTITY),
            new RigidPart("right", new ShapeSpec.Box(new Vec3(0.2, 2.0, 0.5)), 500.0, new Vec3(1.0, 0.0, 0.0), Quat.IDENTITY)
         );
         BodyHandle hull = world.addBody(BodyDefinition.assembled("arch", parts, p, Quat.IDENTITY, Vec3.ZERO, Vec3.ZERO, 0.8, 0.0));

         try (ForgeCollisionScene scene = ForgeCollisionScene.register(helper.getLevel(), world, List.of(hull))) {
            helper.assertTrue(scene.frame().current().bodies().containsKey("arch"), "Assembly registered");
            Player player = helper.makeMockPlayer();
            player.setPos(p.x(), p.y(), p.z() - 2.0);
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, 0.0, 4.0));
            helper.assertTrue(Math.abs(player.getZ() - (p.z() + 2.0)) < 0.001, "Model gap must remain empty");
            player.setPos(p.x() + 1.0, p.y(), p.z() - 2.0);
            player.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0.0, 0.0, 4.0));
            helper.assertTrue(player.getZ() < p.z() - 0.79, "Real model part must block fast player movement");
            helper.succeed();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void voxelSlabStairsAndFastHullCollision(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos block = helper.absolutePos(new BlockPos(6, 3, 6));
      BlockColliderCache.Cell cell = new BlockColliderCache.Cell(block.getX(), block.getY(), block.getZ());
      ForgeBlockCollisionSource source = new ForgeBlockCollisionSource(level, CollisionContext.empty());
      level.setBlockAndUpdate(block, Blocks.OAK_SLAB.defaultBlockState());
      List<CollisionBox> slab = source.read(cell).orElseThrow();
      helper.assertTrue(slab.size() == 1 && Math.abs(slab.get(0).maximum().y() - 0.5) < 1.0E-8, "Slab must preserve half height");
      level.setBlockAndUpdate(block, Blocks.OAK_STAIRS.defaultBlockState());
      double volume = source.read(cell).orElseThrow().stream().mapToDouble(b -> {
         Vec3 size = b.halfExtents().multiply(2.0);
         return size.x() * size.y() * size.z();
      }).sum();
      helper.assertTrue(Math.abs(volume - 0.75) < 1.0E-8, "Stairs must preserve stepped collision shape");
      level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());

      try (
         PhysicsWorld world = new PhysicsWorld(WorldConfig.defaults().withGravity(Vec3.ZERO));
         BlockColliderCache cache = new BlockColliderCache(world, "test/terrain", 16);
      ) {
         cache.synchronize(List.of(cell), source);
         Vec3 origin = cell.origin();
         BodyHandle hull = world.addBody(
            BodyDefinition.assembled(
               "test/hull",
               List.of(new RigidPart("armor", new ShapeSpec.Box(new Vec3(0.5, 0.25, 0.4)), 1000.0, Vec3.ZERO, Quat.IDENTITY)),
               origin.add(new Vec3(-3.0, 0.5, 0.5)),
               Quat.IDENTITY,
               new Vec3(50.0, 0.0, 0.0),
               Vec3.ZERO,
               0.8,
               0.0
            )
         );
         world.step(30);
         helper.assertTrue(world.state(hull).position().x() < origin.x() - 0.499, "Hull must hit the actual Minecraft block");
         helper.assertTrue(level.getBlockState(block).is(Blocks.STONE), "Vehicle contact must preserve block");
         level.setBlockAndUpdate(block, Blocks.AIR.defaultBlockState());
         cache.synchronize(List.of(cell), source);
         helper.assertTrue(cache.bodyCount() == 0, "Block removal must update native collision terrain");
         helper.succeed();
      }
   }
}
