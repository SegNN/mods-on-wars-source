package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.ForgeBlockCollisionSource;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WinterGround;
import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class ClimbCourseGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-climb");
   private static final int FACE = 12;
   private static final int WIDTH = 24;
   private static final int BACK = 40;
   private static final int AHEAD = 60;
   private static final boolean TABLE = Boolean.getBoolean("ivf.climbTable");
   private static ServerLevel level;
   private static BlockPos origin;
   private static final List<ChunkPos> FORCED = new ArrayList<>();
   static VehicleMode MODE = VehicleMode.ARCADE;
   static ObjIntConsumer<Entity> EACH_TICK;
   static List<String> WALL_PROBE;

   private ClimbCourseGameTests() {
   }

   private static List<String> fleet(boolean wheeledToo) {
      ArrayList<String> list = new ArrayList<>(
         List.of("bradley:m2a3", "bradley:m2a3_brat", "bmp2:bmp2", "t72:t72a", "abrams:m1a2", "cv90:cv9035", "leclerc:leclerc")
      );
      if (TABLE) {
         for (TrackedSpec spec : TrackedSpec.all()) {
            if (!list.contains(spec.modelId())) {
               list.add(spec.modelId());
            }
         }
      }

      if (wheeledToo) {
         list.addAll(List.of("humvee:m1167", "m939:m939", "ural4320:ural4320", "btr80:btr80up"));
      }

      if (wheeledToo && TABLE) {
         list.addAll(
            List.of(
               "humvee:m1114",
               "maxxpro:maxxpro",
               "brdm2:brdm2",
               "tigr:gaz_tiger_m1",
               "toyota:toyota",
               "scout:scout",
               "merc230:merc230",
               "fordmustang69:fordmustang69",
               "quad:quad",
               "pitbike:pitbike"
            )
         );
      }

      return list;
   }

   private static BlockPos build(GameTestHelper h, ClimbCourseGameTests.Obstacle obstacle) {
      release();
      BlockPos p = h.absolutePos(new BlockPos(6, 291, 6));
      ServerLevel world = h.getLevel();

      for (int cx = p.getX() - 24 - 8 >> 4; cx <= p.getX() + 24 + 8 >> 4; cx++) {
         for (int cz = p.getZ() - 40 - 8 >> 4; cz <= p.getZ() + 60 + 8 >> 4; cz++) {
            ChunkPos chunk = new ChunkPos(cx, cz);
            if (!world.getForcedChunks().contains(chunk.toLong())) {
               world.setChunkForced(cx, cz, true);
               FORCED.add(chunk);
            }

            world.getChunk(cx, cz);
         }
      }

      level = world;
      origin = p;
      ForgeBlockCollisionSource.SOFT_SNOW = obstacle != ClimbCourseGameTests.Obstacle.CURB;
      BlockState stairs = Blocks.STONE_STAIRS.defaultBlockState();

      for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH}) {
         BlockState s = (BlockState)Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d);
         if (Shapes.joinIsNotEmpty(s.getCollisionShape(world, p), Shapes.box(0.4, 0.6, 0.8, 0.6, 0.9, 1.0), BooleanOp.AND)) {
            stairs = s;
         }
      }

      BlockState stone = Blocks.STONE.defaultBlockState();
      BlockState air = Blocks.AIR.defaultBlockState();
      BlockState slab = (BlockState)Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
      BlockState curb = (BlockState)Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3);

      for (int x = -24; x <= 24; x++) {
         for (int z = -40; z <= 60; z++) {
            world.setBlock(p.offset(x, -1, z), stone, 2);

            for (int y = 0; y <= 4; y++) {
               BlockState s = air;
               if (z >= 12) {
                  s = switch (obstacle) {
                     case CURB -> y == 0 ? curb : air;
                     case SLAB -> y == 0 ? slab : air;
                     case SLAB_BLOCK -> y == 0 ? (z == 12 ? slab : stone) : air;
                     case STAIRS -> y == 0 ? (z == 12 ? stairs : stone) : air;
                     case STEP1 -> y == 0 ? stone : air;
                     case STEP2 -> y <= 1 ? stone : air;
                     case FLIGHT2 -> y < Math.min(4, 1 + (z - 12) / 2) ? stone : air;
                     case CUBE, HALF -> air;
                     case SNOW -> y == 0 ? snow(p.getX() + x, p.getZ() + z) : air;
                  };
               }

               world.setBlock(p.offset(x, y, z), s, 2);
            }
         }
      }

      VehicleTestTerrain.readyChunks(world);
      AABB area = new AABB(
         p.getX() - 24 - 8, p.getY() - 4, p.getZ() - 40 - 30, p.getX() + 24 + 8, p.getY() + 12, p.getZ() + 60 + 8
      );

      for (Entity e : world.getEntitiesOfClass(Entity.class, area, ex -> !(ex instanceof Player))) {
         e.discard();
      }

      return p;
   }

   private static void side(ServerLevel world, BlockPos p, ClimbCourseGameTests.Obstacle obstacle, int cell, boolean lay) {
      BlockState block = lay ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
      if (obstacle == ClimbCourseGameTests.Obstacle.CUBE) {
         world.setBlock(p.offset(cell, 0, 12), block, 2);
      } else {
         for (int x = cell; x <= 24; x++) {
            for (int z = 12; z <= 60; z++) {
               world.setBlock(p.offset(x, 0, z), block, 2);
            }
         }
      }
   }

   private static void release() {
      if (level != null) {
         for (int x = -24; x <= 24; x++) {
            for (int z = -40; z <= 60; z++) {
               for (int y = -1; y <= 4; y++) {
                  level.setBlock(origin.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }

         for (ChunkPos chunk : FORCED) {
            level.setChunkForced(chunk.x, chunk.z, false);
         }
      }

      FORCED.clear();
      level = null;
      origin = null;
      ForgeBlockCollisionSource.SOFT_SNOW = !Boolean.getBoolean("ivf.snowSolid");
   }

   private static ServerPlayer fake(GameTestHelper h, String name) {
      return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
   }

   private static ClimbCourseGameTests.Handle handle(Entity e) {
      if (e instanceof Bmp2Entity b) {
         final Bmp2Rig rig = b.rig();
         final TrackedSpec spec = b.spec();
         return new ClimbCourseGameTests.Handle() {
            @Override
            public List<BodyHandle> bodies() {
               return rig.bodies();
            }

            @Override
            public BodyHandle hull() {
               return rig.hull();
            }

            @Override
            public List<BodyHandle> supports() {
               return rig.rollers().stream().map(r -> r.body()).toList();
            }

            @Override
            public double radius(int i) {
               return spec.contactRadius(rig.rollers().get(i).index());
            }

            @Override
            public double speed() {
               return rig.speed();
            }

            @Override
            public float hullHealth() {
               return b.hullHealth();
            }
         };
      } else {
         final HumveeEntity v = (HumveeEntity)e;
         final HumveeRig rig = v.rig();
         return new ClimbCourseGameTests.Handle() {
            @Override
            public List<BodyHandle> bodies() {
               return rig.bodies();
            }

            @Override
            public BodyHandle hull() {
               return rig.car().chassis();
            }

            @Override
            public List<BodyHandle> supports() {
               return rig.car().wheels().stream().map(w -> w.body()).toList();
            }

            @Override
            public double radius(int i) {
               return rig.car().wheels().get(i).definition().radius();
            }

            @Override
            public double speed() {
               return rig.speed();
            }

            @Override
            public float hullHealth() {
               return v.hullHealth();
            }
         };
      }
   }

   private static Entity spawn(ServerLevel world, String id, double x, double y, double z, float yaw) {
      Entity e = IvfFleetApi.spawn(world, id, null, null, x, y, z, yaw, null);
      if (e == null) {
         throw new GameTestAssertException(id + ": no room to spawn at " + x + " " + y + " " + z);
      } else {
         return e;
      }
   }

   static ClimbCourseGameTests.Result drive(
      GameTestHelper h, BlockPos p, ClimbCourseGameTests.Obstacle obstacle, String id, double gap, boolean reverse, double yaw
   ) {
      ServerLevel world = h.getLevel();
      VehicleSettingsService.apply(world.getServer(), MODE, "climb course");
      float heading = (float)((reverse ? 180 : 0) - yaw);
      double x = p.getX() + 0.5;
      double y = p.getY();
      double z0 = p.getZ() - 25;
      Entity probe = spawn(world, id, x, y, z0, heading);

      double lead;
      double left;
      try {
         PhysicsWorld physics = VehicleWorld.get(world).physics();
         ClimbCourseGameTests.Handle hd = handle(probe);
         lead = -1.0E9;

         for (BodyHandle b : hd.leading()) {
            lead = Math.max(lead, ShapeProjection.range(physics.definition(b), physics.state(b), Vec3.Z).maximum());
         }

         left = -1.0E9;
         double hullX = physics.state(hd.hull()).position().x();

         for (BodyHandle b : hd.supports()) {
            left = Math.max(left, physics.state(b).position().x() - hullX);
         }
      } finally {
         probe.discard();
      }

      int var77 = (int)Math.floor(0.5 + left);
      if (obstacle.sided()) {
         side(world, p, obstacle, var77, true);
      }

      double start = z0 + (p.getZ() + 12 - gap) - lead;
      Entity e = spawn(world, id, x, y, start, heading);
      ServerPlayer driver = fake(h, WALL_PROBE != null ? "ivf-climb-" + WALL_PROBE.size() : "ivf-climb");
      VehicleWorld manager = VehicleWorld.get(world);
      PhysicsWorld physics = manager.physics();
      String run = obstacle.label + (gap > 5.0 ? " speed" : " still") + (reverse ? " REV" : "") + (yaw != 0.0 ? " " + (int)yaw + "deg" : "");

      ClimbCourseGameTests.Result var93;
      try {
         if (e instanceof Bmp2Entity b) {
            b.fuelTank().set(b.fuelTank().capacity());
            h.assertTrue(b.mount(driver, 0), id + ": the driver gets in");
         } else {
            HumveeEntity v = (HumveeEntity)e;
            v.fuelTank().set(v.fuelTank().capacity());
            h.assertTrue(v.mount(driver, 0), id + ": the driver gets in");
         }

         ClimbCourseGameTests.Handle hd = handle(e);
         long[] seq = new long[]{1L};
         Consumer<Integer> send = mode -> {
            if (e instanceof Bmp2Entity b) {
               b.control(
                  driver,
                  new TrackedNetwork.Controls(
                     b.getId(), (long)(seq[0]++), mode == 0 ? 0.0F : (reverse ? -1.0F : 1.0F), 0.0F, mode == 0, false, false, 0.0F, 0.0F, false
                  )
               );
            } else {
               ((HumveeEntity)e)
                  .control(
                     driver,
                     new VehicleNetwork.Controls(
                        e.getId(), (long)(seq[0]++), mode == 1 ? 1.0F : 0.0F, mode == 0 ? 1.0F : 0.0F, 0.0F, mode == 0, false, mode == 2
                     )
                  );
            }
         };

         for (int i = 0; i < 60; i++) {
            send.accept(0);
            manager.tick();
         }

         if (reverse && e instanceof HumveeEntity) {
            send.accept(2);
            manager.tick();
         }

         float hull0 = hd.hullHealth();
         boolean ejected = false;
         double y0 = physics.state(hd.hull()).position().y();
         double faceZ = p.getZ() + 12;
         double faceTick = -1.0;
         double climbTime = Double.NaN;
         double faceSpeed = 0.0;
         double pitchMax = 0.0;
         double rollMax = 0.0;
         double vyMax = 0.0;
         double maxRise = -1.0E9;
         int done = -1;
         int held = 0;
         boolean flipped = false;
         int budget = gap > 5.0 ? 900 : 600;

         for (int i = 0; i < budget; i++) {
            send.accept(1);
            manager.tick();
            if (EACH_TICK != null) {
               EACH_TICK.accept(e, i);
            }

            if (driver.getVehicle() != e) {
               ejected = true;
               break;
            }

            if (e instanceof HumveeEntity v && manager.held(v)) {
               held++;
            }

            BodyState s = physics.state(hd.hull());
            Vec3 f = s.rotation().rotate(Vec3.Z);
            Vec3 side = s.rotation().rotate(Vec3.X);
            pitchMax = Math.max(pitchMax, Math.abs(Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, f.y()))))));
            rollMax = Math.max(rollMax, Math.abs(Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, side.y()))))));
            vyMax = Math.max(vyMax, s.linearVelocity().y());
            maxRise = Math.max(maxRise, s.position().y() - y0);
            if (s.rotation().rotate(Vec3.Y).y() < 0.2) {
               flipped = true;
               break;
            }

            if (done >= 0) {
               if (i > done + 30) {
                  break;
               }
            } else {
               double leadNow = -1.0E9;
               double trail = 1.0E9;
               List<BodyHandle> supports = hd.supports();

               for (int k = 0; k < supports.size(); k++) {
                  Vec3 c = physics.state(supports.get(k)).position();
                  double r = hd.radius(k);
                  leadNow = Math.max(leadNow, c.z() + r);
                  trail = Math.min(trail, c.z() - r);
               }

               if (faceTick < 0.0) {
                  double var91 = Math.max(leadNow, ShapeProjection.range(physics.definition(hd.hull()), s, Vec3.Z).maximum());
                  if (var91 >= faceZ - 0.05) {
                     faceTick = i;
                     faceSpeed = Math.abs(hd.speed());
                  }
               }

               if (obstacle.climbable() && trail > faceZ + obstacle.goal && s.position().y() - y0 > obstacle.top - 0.3) {
                  done = i;
                  climbTime = faceTick < 0.0 ? Double.NaN : (i - faceTick) / 20.0;
               }

               if (faceTick >= 0.0 && i - faceTick > 500.0) {
                  break;
               }
            }
         }

         double finalRise = physics.state(hd.hull()).position().y() - y0;
         boolean up = done >= 0 || !obstacle.climbable() && finalRise > obstacle.top - 0.6;
         if (WALL_PROBE != null) {
            String inside = embedded(world, physics, hd);
            double zBefore = physics.state(hd.hull()).position().z();
            double backed = Double.NaN;
            if (!ejected && !flipped) {
               for (int i = 0; i < 10; i++) {
                  send.accept(0);
                  manager.tick();
               }

               send.accept(2);
               manager.tick();

               for (int i = 0; i < 80; i++) {
                  send.accept(1);
                  manager.tick();
               }

               backed = zBefore - physics.state(hd.hull()).position().z();
            }

            for (int i = 0; i < 40; i++) {
               manager.tick();
            }

            if (inside.isEmpty()) {
               inside = embedded(world, physics, hd);
            }

            WALL_PROBE.add(
               String.format(
                     Locale.ROOT,
                     "%s %s: %s inside=%s backed=%.2f m",
                     id,
                     run,
                     ejected ? "crashed" : (flipped ? "flipped" : "ridden"),
                     inside.isEmpty() ? "none" : inside,
                     backed
                  )
                  + (!inside.isEmpty() || !ejected && !flipped && !reverse && !(backed > 0.5) ? " BAD" : "")
            );
         }

         ClimbCourseGameTests.Result r = new ClimbCourseGameTests.Result(
            id,
            run,
            obstacle.climbable(),
            up,
            flipped,
            climbTime,
            faceSpeed,
            pitchMax,
            rollMax,
            vyMax,
            maxRise - Math.max(0.0, finalRise),
            finalRise,
            hull0 - hd.hullHealth(),
            ejected,
            held
         );
         LOG.info("CLIMB {}", r);
         var93 = r;
      } finally {
         driver.stopRiding();
         e.discard();
         if (obstacle.sided()) {
            side(world, p, obstacle, var77, false);
         }
      }

      return var93;
   }

   private static String embedded(ServerLevel world, PhysicsWorld physics, ClimbCourseGameTests.Handle hd) {
      StringBuilder out = new StringBuilder();

      for (BodyHandle b : hd.bodies()) {
         Vec3 c = physics.state(b).worldPoint(physics.definition(b).mass().center());
         BlockPos pos = BlockPos.containing(c.x(), c.y(), c.z());
         VoxelShape shape = world.getBlockState(pos).getCollisionShape(world, pos);
         if (!shape.isEmpty()) {
            for (AABB box : shape.toAabbs()) {
               if (box.move(pos).contains(c.x(), c.y(), c.z())) {
                  out.append(out.length() == 0 ? "" : " ").append(b.id()).append('@').append(pos.toShortString());
                  break;
               }
            }
         }
      }

      return out.toString();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 12000,
      batch = "ivf-climb-light-10"
   )
   public static void bikeIntoAWallStaysOutOfTheBlocks(GameTestHelper h) {
      BlockPos p = build(h, ClimbCourseGameTests.Obstacle.STEP2);
      VehicleTestTerrain.whenReady(h, level, List.copyOf(FORCED), p.getY(), () -> {
         WALL_PROBE = new ArrayList<>();

         try {
            for (double[] run : new double[][]{{15.0, 0.0}, {15.0, 30.0}, {8.0, 60.0}, {0.5, 0.0}}) {
               drive(h, p, ClimbCourseGameTests.Obstacle.STEP2, "pitbike:pitbike", run[0], false, run[1]);
            }

            for (double[] run : new double[][]{{15.0, 0.0}, {15.0, 30.0}}) {
               drive(h, p, ClimbCourseGameTests.Obstacle.STEP1, "pitbike:pitbike", run[0], false, run[1]);
            }

            LOG.info("WALL PROBE\n{}", String.join("\n", WALL_PROBE));
            List<String> bad = WALL_PROBE.stream().filter(x -> x.endsWith("BAD")).toList();
            h.assertTrue(bad.isEmpty(), "pit bike at a wall: " + bad);
            h.succeed();
         } finally {
            WALL_PROBE = null;
            release();
         }
      });
   }

   private static void light(GameTestHelper h, ClimbCourseGameTests.Obstacle obstacle, double gap) {
      light(h, obstacle, gap, 0.0);
   }

   private static void light(GameTestHelper h, ClimbCourseGameTests.Obstacle obstacle, double gap, double yaw) {
      BlockPos p = build(h, obstacle);
      VehicleTestTerrain.whenReady(h, level, List.copyOf(FORCED), p.getY(), () -> {
         try {
            ArrayList<String> bad = new ArrayList<>();

            for (String id : List.of("quad:quad", "pitbike:pitbike")) {
               ClimbCourseGameTests.Result r = drive(h, p, obstacle, id, gap, false, yaw);
               if (!r.ok()) {
                  bad.add(r.toString());
               }
            }

            h.assertTrue(bad.isEmpty(), "climb course (light): " + bad);
            h.succeed();
         } finally {
            release();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-light-1"
   )
   public static void lightABlockFromAStandstill(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.STEP1, 0.5);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-light-2"
   )
   public static void lightABlockAtSpeed(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.STEP1, 15.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-light-3"
   )
   public static void lightASlabAtSpeed(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.SLAB, 15.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-light-4"
   )
   public static void lightASlabThenABlock(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.SLAB_BLOCK, 0.5);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-climb-light-5"
   )
   public static void lightABlockAtFullSpeed(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.STEP1, 38.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-climb-light-6"
   )
   public static void lightABlockAtThirtyDegreesAtSpeed(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.STEP1, 15.0, 30.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-climb-light-8"
   )
   public static void lightACurbAtFullSpeed(GameTestHelper h) {
      light(h, ClimbCourseGameTests.Obstacle.CURB, 38.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-climb-light-9"
   )
   public static void lightASlabAcrossTheGearChange(GameTestHelper h) {
      BlockPos p = build(h, ClimbCourseGameTests.Obstacle.SLAB);
      VehicleTestTerrain.whenReady(h, level, List.copyOf(FORCED), p.getY(), () -> {
         try {
            ArrayList<String> bad = new ArrayList<>();

            for (double gap = 15.6; gap <= 17.21; gap += 0.4) {
               ClimbCourseGameTests.Result r = drive(h, p, ClimbCourseGameTests.Obstacle.SLAB, "pitbike:pitbike", gap, false, 0.0);
               if (!r.ok()) {
                  bad.add(String.format("%.1f m: ", gap) + r);
               }
            }

            h.assertTrue(bad.isEmpty(), "slab across the gear change: " + bad);
            h.succeed();
         } finally {
            release();
         }
      });
   }

   private static void course(GameTestHelper h, ClimbCourseGameTests.Obstacle obstacle, boolean wheeledToo, double gap, boolean reverse, double yaw) {
      BlockPos p = build(h, obstacle);
      VehicleTestTerrain.whenReady(h, level, List.copyOf(FORCED), p.getY(), () -> {
         try {
            ArrayList<String> bad = new ArrayList<>();

            for (String id : fleet(wheeledToo)) {
               if (!reverse || !id.startsWith("pitbike")) {
                  ClimbCourseGameTests.Result r = drive(h, p, obstacle, id, gap, reverse, yaw);
                  if (!r.ok()) {
                     bad.add(r.toString());
                  }
               }
            }

            h.assertTrue(bad.isEmpty(), "climb course: " + bad);
            h.succeed();
         } finally {
            release();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-1"
   )
   public static void aBlockFromAStandstill(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP1, true, 0.5, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-2"
   )
   public static void aBlockAtSpeed(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP1, true, 15.0, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-3"
   )
   public static void aBlockBackingUp(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP1, true, 0.5, true, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-4"
   )
   public static void aBlockBackingUpAtSpeed(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP1, true, 15.0, true, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-5"
   )
   public static void aBlockAtThirtyDegrees(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP1, true, 0.5, false, 30.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-6"
   )
   public static void aBlockAtThirtyDegreesAtSpeed(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP1, true, 15.0, false, 30.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-7"
   )
   public static void aStairBlockThenABlock(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STAIRS, true, 0.5, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-8"
   )
   public static void aSlabThenABlock(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.SLAB_BLOCK, true, 0.5, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-9"
   )
   public static void aSlabAtSpeed(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.SLAB, true, 15.0, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-10"
   )
   public static void aCurbAtSpeed(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.CURB, true, 15.0, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-11"
   )
   public static void aTwoBlockWallStaysAWall(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.STEP2, true, 15.0, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-12"
   )
   public static void aCubeUnderOneSide(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.CUBE, true, 0.5, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-13"
   )
   public static void aStepUnderOneSideAtSpeed(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.HALF, true, 15.0, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-climb-14"
   )
   public static void aFlightOfStepsTwoDeep(GameTestHelper h) {
      course(h, ClimbCourseGameTests.Obstacle.FLIGHT2, true, 0.5, false, 0.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-climb-15"
   )
   public static void tracksClimbInTheRealisticMode(GameTestHelper h) {
      BlockPos p = build(h, ClimbCourseGameTests.Obstacle.FLIGHT2);
      VehicleTestTerrain.whenReady(h, level, List.copyOf(FORCED), p.getY(), () -> {
         try {
            MODE = VehicleMode.REALISTIC;
            ArrayList<String> bad = new ArrayList<>();

            for (String id : fleet(false)) {
               for (boolean reverse : new boolean[]{false, true}) {
                  ClimbCourseGameTests.Result r = drive(h, p, ClimbCourseGameTests.Obstacle.FLIGHT2, id, 0.5, reverse, 0.0);
                  if (!r.ok()) {
                     bad.add(r.toString());
                  }
               }
            }

            h.assertTrue(bad.isEmpty(), "realistic mode, tracked: " + bad);
            h.succeed();
         } finally {
            MODE = VehicleMode.ARCADE;
            release();
         }
      });
   }

   private static BlockState snow(int x, int z) {
      double wave = 0.5 + 0.5 * Math.sin(x * 0.7) * Math.cos(z * 0.45);
      int jitter = Math.floorMod(x * 734287 + z * 912931, 3) - 1;
      return (BlockState)Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, Math.max(3, Math.min(8, 3 + (int)Math.round(5.0 * wave) + jitter)));
   }

   private static void snowField(ServerLevel world, BlockPos p) {
      for (int x = -24; x <= 24; x++) {
         for (int z = 12; z <= 60; z++) {
            world.setBlock(p.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
         }
      }

      for (int x = -24; x <= 24; x++) {
         for (int z = 12; z <= 60; z++) {
            BlockState s = z == 21
               ? Blocks.SNOW.defaultBlockState()
               : (z >= 22 && z <= 24 ? (BlockState)Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 8) : snow(p.getX() + x, p.getZ() + z));
            world.setBlock(p.offset(x, 0, z), s, 2);
         }
      }
   }

   private static int ruts(ServerLevel world, BlockPos p) {
      int n = 0;

      for (int x = -24; x <= 24; x++) {
         for (int z = 12; z <= 60; z++) {
            BlockState s = world.getBlockState(p.offset(x, 0, z));
            if (s.is(Blocks.SNOW) && (Integer)s.getValue(SnowLayerBlock.LAYERS) == 1 || s.isAir()) {
               n++;
            }
         }
      }

      return n;
   }

   private static ObjIntConsumer<Entity> winter() {
      HashMap<Entity, WinterGround.Footprint> footprints = new HashMap<>();
      return (e, i) -> {
         if (WinterGround.due(e, i)) {
            if (e instanceof Bmp2Entity b) {
               WinterGround.tick(
                  b,
                  footprints.computeIfAbsent(e, WinterGround::footprint),
                  b.hullPose(),
                  b.assembly().owner().physics().state(b.rig().barrel()),
                  b.spec().mass(),
                  i
               );
            } else if (e instanceof HumveeEntity v) {
               WinterGround.tick(
                  v, footprints.computeIfAbsent(e, WinterGround::footprint), VehicleWorld.get(v.level()).root(v), null, v.variant().curbMass(), i
               );
            }
         }
      };
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-climb-16"
   )
   public static void aSnowFieldIsDrivenThroughAndRutted(GameTestHelper h) {
      BlockPos p = build(h, ClimbCourseGameTests.Obstacle.SNOW);
      VehicleTestTerrain.whenReady(
         h,
         level,
         List.copyOf(FORCED),
         p.getY(),
         () -> {
            ServerLevel world = level;

            try {
               ArrayList<String> bad = new ArrayList<>();

               for (VehicleMode mode : List.of(VehicleMode.ARCADE, VehicleMode.REALISTIC)) {
                  MODE = mode;
                  ForgeBlockCollisionSource.SOFT_SNOW = false;

                  for (String id : fleet(true)) {
                     snowField(world, p);
                     LOG.info("SNOW SOLID {} {}", mode.id(), drive(h, p, ClimbCourseGameTests.Obstacle.SNOW, id, 0.5, false, 0.0));
                  }

                  ForgeBlockCollisionSource.SOFT_SNOW = true;
                  WinterGround.peakPerTick = 0;
                  EACH_TICK = winter();

                  for (String id : fleet(true)) {
                     snowField(world, p);
                     long before = WinterGround.snowPressed;
                     long shavedBefore = WinterGround.snowShaved;
                     ClimbCourseGameTests.Result r = drive(h, p, ClimbCourseGameTests.Obstacle.SNOW, id, 0.5, false, 0.0);
                     int ruts = ruts(world, p);
                     LOG.info(
                        "SNOW {} {} pressed={} shaved={} rut columns={}",
                        new Object[]{mode.id(), r, WinterGround.snowPressed - before, WinterGround.snowShaved - shavedBefore, ruts}
                     );
                     if (!r.ok() || !(r.climbTime() <= 25.0)) {
                        bad.add(mode.id() + " " + r);
                     }

                     if (ruts < 20) {
                        bad.add(mode.id() + " " + id + ": only " + ruts + " columns pressed to one layer");
                     }
                  }

                  EACH_TICK = null;
               }

               LOG.info("SNOW peak {} blocks in a tick (limit {})", WinterGround.peakPerTick, 128);
               if (WinterGround.peakPerTick > 128) {
                  bad.add("a tick changed " + WinterGround.peakPerTick + " blocks");
               }

               h.assertTrue(bad.isEmpty(), "snow field: " + bad);
               h.succeed();
            } finally {
               EACH_TICK = null;
               MODE = VehicleMode.ARCADE;
               release();
            }
         }
      );
   }

   private interface Handle {
      List<BodyHandle> bodies();

      BodyHandle hull();

      List<BodyHandle> supports();

      double radius(int var1);

      double speed();

      float hullHealth();

      default List<BodyHandle> leading() {
         ArrayList<BodyHandle> list = new ArrayList<>(this.supports());
         list.add(this.hull());
         return list;
      }
   }

   static enum Obstacle {
      CURB("curb", 0.25, 0.2),
      SLAB("slab", 0.5, 0.2),
      SLAB_BLOCK("slab+block", 1.0, 0.2),
      STAIRS("stairs+block", 1.0, 0.2),
      STEP1("block", 1.0, 0.2),
      STEP2("2 blocks", 2.0, 0.2),
      FLIGHT2("steps 1/2 x4", 4.0, 6.2),
      CUBE("cube under one side", 0.0, 1.2),
      HALF("half-width block", 0.5, 0.2),
      SNOW("snow 3-8 layers", 0.0, 20.0);

      final String label;
      final double top;
      final double goal;

      private Obstacle(String label, double top, double goal) {
         this.label = label;
         this.top = top;
         this.goal = goal;
      }

      boolean climbable() {
         return this != STEP2;
      }

      boolean sided() {
         return this == CUBE || this == HALF;
      }
   }

   record Result(
      String vehicle,
      String run,
      boolean climbable,
      boolean up,
      boolean flipped,
      double climbTime,
      double faceSpeed,
      double pitchMax,
      double rollMax,
      double vyMax,
      double overshoot,
      double finalRise,
      float hullLost,
      boolean ejected,
      double heldTicks
   ) {
      boolean ok() {
         if (this.flipped || this.hullLost > 0.0F || this.ejected) {
            return false;
         } else if (!this.climbable) {
            return !this.up && this.overshoot < 0.45 && this.vyMax < 2.5;
         } else {
            return this.run.startsWith(ClimbCourseGameTests.Obstacle.HALF.label)
               ? this.overshoot + Math.max(0.0, this.finalRise) < ClimbCourseGameTests.Obstacle.HALF.top + 0.45 && this.vyMax < 4.5 && this.rollMax < 45.0
               : this.up
                  && this.overshoot < (this.run.startsWith(ClimbCourseGameTests.Obstacle.CUBE.label) ? 1.05 : 0.45)
                  && this.vyMax < 4.5
                  && this.rollMax < 35.0;
         }
      }

      @Override
      public String toString() {
         return String.format(
            Locale.ROOT,
            "%-20s %-24s %-4s %s t=%5.1fs v=%4.1f pitch=%3.0f roll=%3.0f vy=%4.1f over=%5.2f rise=%5.2f hull-%.0f%s held=%.0f",
            this.vehicle,
            this.run,
            this.ok() ? "OK" : "BAD",
            this.up ? "UP   " : (this.flipped ? "FLIP " : "STUCK"),
            this.climbTime,
            this.faceSpeed,
            this.pitchMax,
            this.rollMax,
            this.vyMax,
            this.overshoot,
            this.finalRise,
            this.hullLost,
            this.ejected ? " EJECTED" : "",
            this.heldTicks
         );
      }
   }
}
