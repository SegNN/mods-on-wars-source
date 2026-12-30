package ivf.forge.test;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class TerrainClimbGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-terrain");
   private static ServerLevel courseLevel;
   private static BlockPos courseOrigin;
   private static int courseLength;
   private static int courseWidth = 9;
   private static final List<ChunkPos> FORCED = new ArrayList<>();

   private TerrainClimbGameTests() {
   }

   private static void release() {
      if (courseLevel != null) {
         for (int x = -courseWidth; x <= courseWidth; x++) {
            for (int z = -12; z <= courseLength; z++) {
               for (int y = -1; y <= 24; y++) {
                  courseLevel.setBlockAndUpdate(courseOrigin.offset(x, y, z), Blocks.AIR.defaultBlockState());
               }
            }
         }

         for (ChunkPos chunk : FORCED) {
            courseLevel.setChunkForced(chunk.x, chunk.z, false);
         }
      }

      FORCED.clear();
      courseLevel = null;
      courseOrigin = null;
   }

   private static BlockPos clear(GameTestHelper h, int length) {
      return clear(h, length, 9);
   }

   private static BlockPos clear(GameTestHelper h, int length, int width) {
      release();
      courseWidth = width;
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6));
      ServerLevel level = h.getLevel();

      for (int cx = p.getX() - courseWidth >> 4; cx <= p.getX() + courseWidth >> 4; cx++) {
         for (int cz = p.getZ() - 12 >> 4; cz <= p.getZ() + length + 8 >> 4; cz++) {
            ChunkPos chunk = new ChunkPos(cx, cz);
            if (!level.getForcedChunks().contains(chunk.toLong())) {
               level.setChunkForced(cx, cz, true);
               FORCED.add(chunk);
            }

            level.getChunk(cx, cz);
         }
      }

      courseLevel = level;
      courseOrigin = p;
      courseLength = length;

      for (int x = -courseWidth; x <= courseWidth; x++) {
         for (int z = -12; z <= length; z++) {
            for (int y = 0; y <= 24; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
         }
      }

      for (int x = -courseWidth; x <= courseWidth; x++) {
         for (int z = -12; z <= length; z++) {
            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      VehicleTestTerrain.readyChunks(level);
      return p;
   }

   private static void columns(GameTestHelper h, BlockPos p, int[] heights, int halfWidth) {
      ServerLevel level = h.getLevel();

      for (int i = 0; i < heights.length; i++) {
         for (int x = -halfWidth; x <= halfWidth; x++) {
            for (int y = 0; y < heights[i]; y++) {
               level.setBlockAndUpdate(p.offset(x, y, 12 + i), Blocks.STONE.defaultBlockState());
            }
         }
      }
   }

   private static int[] flight(int steps, int depth, int rise, int tail) {
      ArrayList<Integer> list = new ArrayList<>();

      for (int s = 1; s <= steps; s++) {
         for (int d = 0; d < depth; d++) {
            list.add(s * rise);
         }
      }

      for (int d = 0; d < tail; d++) {
         list.add(steps * rise);
      }

      return list.stream().mapToInt(Integer::intValue).toArray();
   }

   private static TerrainClimbGameTests.Result drive(
      GameTestHelper h, String name, BlockPos p, double yawDegrees, double startZ, double goalZ, double goalY, int maxTicks, float steeringBias
   ) {
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.readyChunks(level);
      VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "game test");
      double yawRad = Math.toRadians(yawDegrees);
      HumveeEntity entity = HumveeEntity.spawn(
         level, p.getX() + 0.5 + Math.tan(yawRad) * Math.abs(startZ), p.getY() + 0.4, p.getZ() + startZ, (float)yawDegrees
      );
      if (entity == null) {
         throw new GameTestAssertException(name + ": no room to spawn");
      } else {
         TerrainClimbGameTests.Result var42;
         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            Player driver = h.makeMockPlayer();
            if (!entity.mount(driver, 0)) {
               throw new GameTestAssertException(name + ": the driver cannot mount");
            }

            long sequence = 1L;
            int climbTicks = 0;
            int ticks = 0;
            double slowest = Double.MAX_VALUE;
            double sum = 0.0;
            double pitchMax = 0.0;
            double z = 0.0;
            double y = 0.0;
            boolean reached = false;

            for (int i = 0; i < maxTicks; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), sequence++, 1.0F, 0.0F, steeringBias, false, false, false));
               manager.tick();
               ticks++;
               if (!manager.contains(entity)) {
                  throw new GameTestAssertException(
                     name + ": untracked at " + entity.position() + " relative to " + p + " forced=" + level.getForcedChunks().contains(entity.chunkPosition().toLong())
                  );
               }

               BodyState root = manager.physics().state(rig.car().chassis());
               z = root.position().z() - p.getZ();
               y = root.position().y() - p.getY();
               if (rig.car().ledgeClimbing()) {
                  climbTicks++;
               }

               double v = Math.abs(rig.speed());
               sum += v;
               if (i > 60) {
                  slowest = Math.min(slowest, v);
               }

               pitchMax = Math.max(pitchMax, Math.abs(Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, root.rotation().rotate(Vec3.Z).y()))))));
               if (z >= goalZ && y >= goalY - 0.35) {
                  reached = true;
                  break;
               }

               if (manager.held(entity)) {
                  break;
               }
            }

            if (!reached) {
               LOG.info("TERRAIN stuck origin={} position={} aid={}", new Object[]{p, manager.root(entity).position(), rig.car().ledgeDebug()});
            }

            var42 = new TerrainClimbGameTests.Result(
               name,
               reached,
               z,
               y,
               goalZ,
               goalY,
               slowest == Double.MAX_VALUE ? 0.0 : slowest,
               sum / Math.max(1, ticks),
               ticks,
               climbTicks,
               pitchMax,
               manager.held(entity)
            );
         } finally {
            entity.discard();
            release();
         }

         return var42;
      }
   }

   private static void later(GameTestHelper h, Supplier<TerrainClimbGameTests.Result> run) {
      VehicleTestTerrain.whenReady(h, courseLevel, List.copyOf(FORCED), courseOrigin.getY(), () -> expect(h, run.get()));
   }

   private static void expect(GameTestHelper h, TerrainClimbGameTests.Result r) {
      LOG.info("TERRAIN {}", r);
      h.assertTrue(r.reached(), r.toString());
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-1"
   )
   public static void flightOfSteps2Deep(GameTestHelper h) {
      BlockPos p = clear(h, 60);
      int[] heights = flight(8, 2, 1, 8);
      columns(h, p, heights, 9);
      later(h, () -> drive(h, "steps 1 up / 2 deep x8", p, 0.0, -6.5, 12 + heights.length - 4, 8.0, 1400, 0.0F));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-2"
   )
   public static void flightOfSteps3Deep(GameTestHelper h) {
      BlockPos p = clear(h, 60);
      int[] heights = flight(6, 3, 1, 8);
      columns(h, p, heights, 9);
      later(h, () -> drive(h, "steps 1 up / 3 deep x6", p, 0.0, -6.5, 12 + heights.length - 4, 6.0, 1400, 0.0F));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-3"
   )
   public static void flightOfSteps1Deep(GameTestHelper h) {
      BlockPos p = clear(h, 60);
      int[] heights = flight(6, 1, 1, 10);
      columns(h, p, heights, 9);
      VehicleTestTerrain.whenReady(h, courseLevel, List.copyOf(FORCED), p.getY(), () -> {
         TerrainClimbGameTests.Result r = drive(h, "steps 1 up / 1 deep x6 (45 degrees)", p, 0.0, -6.5, 12 + heights.length - 4, 6.0, 400, 0.0F);
         LOG.info("TERRAIN {}", r);
         h.assertTrue(!r.reached() && r.y() < 0.5, "A 100% staircase must not become an elevator: " + r);
         h.succeed();
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-4"
   )
   public static void slabRamp(GameTestHelper h) {
      BlockPos p = clear(h, 60);
      ServerLevel level = h.getLevel();

      for (int i = 0; i < 8; i++) {
         for (int x = -courseWidth; x <= courseWidth; x++) {
            int height = i + 1;

            for (int y = 0; y < height / 2; y++) {
               level.setBlockAndUpdate(p.offset(x, y, 12 + i), Blocks.STONE.defaultBlockState());
            }

            if (height % 2 == 1) {
               level.setBlockAndUpdate(p.offset(x, height / 2, 12 + i), (BlockState)Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
         }
      }

      for (int i = 8; i < 20; i++) {
         for (int x = -courseWidth; x <= courseWidth; x++) {
            for (int y = 0; y < 4; y++) {
               level.setBlockAndUpdate(p.offset(x, y, 12 + i), Blocks.STONE.defaultBlockState());
            }
         }
      }

      later(h, () -> drive(h, "slab ramp 0.5 per metre", p, 0.0, -6.5, 26.0, 4.0, 1200, 0.0F));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-5"
   )
   public static void stairBlockRamp(GameTestHelper h) {
      BlockPos p = clear(h, 60);
      ServerLevel level = h.getLevel();
      Direction facing = Direction.NORTH;

      for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH}) {
         BlockState s = (BlockState)Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d);
         if (Shapes.joinIsNotEmpty(s.getCollisionShape(level, p), Shapes.box(0.4, 0.6, 0.8, 0.6, 0.9, 1.0), BooleanOp.AND)) {
            facing = d;
         }
      }

      for (int i = 0; i < 6; i++) {
         for (int x = -courseWidth; x <= courseWidth; x++) {
            for (int y = 0; y < i; y++) {
               level.setBlockAndUpdate(p.offset(x, y, 12 + i), Blocks.STONE.defaultBlockState());
            }

            level.setBlockAndUpdate(p.offset(x, i, 12 + i), (BlockState)Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing));
         }
      }

      for (int i = 6; i < 20; i++) {
         for (int x = -courseWidth; x <= courseWidth; x++) {
            for (int y = 0; y < 6; y++) {
               level.setBlockAndUpdate(p.offset(x, y, 12 + i), Blocks.STONE.defaultBlockState());
            }
         }
      }

      h.runAfterDelay(5L, () -> {
         TerrainClimbGameTests.Result r = drive(h, "stair blocks 45 degrees x6", p, 0.0, -6.5, 26.0, 6.0, 1200, 0.0F);
         LOG.info("TERRAIN {}", r);
         h.assertTrue(r.pitchMax() < 80.0, "the assist never turns the vehicle over: " + r);
         h.succeed();
      });
   }

   private static int[] roughHill(long seed, int length, int top) {
      Random rnd = new Random(seed);
      int[] out = new int[length];
      int height = 0;
      int i = 0;

      while (i < length) {
         int run = 2 + rnd.nextInt(3);
         boolean up = height < top && rnd.nextInt(10) < 7;
         if (up) {
            height++;
         }

         for (int k = 0; k < run && i < length; k++) {
            out[i++] = height;
         }
      }

      for (int k = Math.max(0, length - 8); k < length; k++) {
         out[k] = Math.max(out[k], top);
      }

      return out;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-6"
   )
   public static void roughHillA(GameTestHelper h) {
      BlockPos p = clear(h, 80);
      int[] heights = roughHill(11L, 48, 7);
      columns(h, p, heights, 9);
      later(h, () -> drive(h, "rough hill A (seed 11, top 7)", p, 0.0, -6.5, 56.0, 7.0, 1600, 0.0F));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-7"
   )
   public static void roughHillB(GameTestHelper h) {
      BlockPos p = clear(h, 80);
      int[] heights = roughHill(5L, 48, 9);
      columns(h, p, heights, 9);
      later(h, () -> drive(h, "rough hill B (seed 5, top 9)", p, 0.0, -6.5, 56.0, 9.0, 1600, 0.0F));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-8"
   )
   public static void diagonalApproachToSteps(GameTestHelper h) {
      BlockPos p = clear(h, 60, 32);
      int[] heights = flight(5, 2, 1, 10);
      columns(h, p, heights, 32);
      later(h, () -> drive(h, "steps taken at 30 degrees", p, -30.0, -8.0, 12 + heights.length - 6, 5.0, 1400, 0.0F));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-terrain-9"
   )
   public static void twoBlockWallIsNotClimbed(GameTestHelper h) {
      BlockPos p = clear(h, 40);
      ServerLevel level = h.getLevel();

      for (int x = -courseWidth; x <= courseWidth; x++) {
         for (int z = 12; z <= 24; z++) {
            for (int y = 0; y < 2; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), Blocks.STONE.defaultBlockState());
            }
         }
      }

      h.runAfterDelay(5L, () -> {
         TerrainClimbGameTests.Result r = drive(h, "two block wall", p, 0.0, -6.5, 22.0, 2.0, 500, 0.0F);
         LOG.info("TERRAIN {}", r);
         h.assertTrue(!r.reached(), "a two block wall stays a wall: " + r);
         h.succeed();
      });
   }

   record Result(
      String name,
      boolean reached,
      double z,
      double y,
      double goalZ,
      double goalY,
      double slowest,
      double averageSpeed,
      int ticks,
      int climbTicks,
      double pitchMax,
      boolean held
   ) {
      @Override
      public String toString() {
         return String.format(
            "%s: %s z=%.1f/%.1f y=%.2f/%.2f slowest=%.1f avg=%.1f ticks=%d climbing=%d pitchMax=%.0f held=%s",
            this.name,
            this.reached ? "REACHED" : "STUCK",
            this.z,
            this.goalZ,
            this.y,
            this.goalY,
            this.slowest,
            this.averageSpeed,
            this.ticks,
            this.climbTicks,
            this.pitchMax,
            this.held
         );
      }
   }
}
