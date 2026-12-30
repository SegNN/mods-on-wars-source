package ivf.forge.client.particle;

import ivf.physics.math.Quat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ParticleCollisionAcceptance {
   private ParticleCollisionAcceptance() {
   }

   public static void verify(ClientLevel level, double floor) throws Exception {
      Random random = new Random(1167L);
      int checks = 0;

      for (int i = 0; i < 1200; i++) {
         double x = i % 3 == 0 ? 15.9 : random.nextDouble() * 25.0 - 10.0;
         double z = random.nextDouble() * 30.0;
         double y = floor + (i % 4 == 0 ? 32.0 : (i % 4 == 1 ? 0.05 : (i % 4 == 2 ? 15.9 : 1.5)));
         double width = 0.05 + random.nextDouble() * 0.8;
         AABB box = new AABB(x - width, y - width, z - width, x + width, y + width, z + width);
         Vec3 motion = new Vec3(random.nextDouble() * 2.0 - 1.0, random.nextDouble() * 4.0 - 2.0, random.nextDouble() * 2.0 - 1.0);
         Vec3 original = Entity.collideBoundingBox(null, motion, box, level, List.of());
         Vec3 optimized = ParticleCollisionSpace.collide(level, motion, box);
         if (!original.equals(optimized)) {
            throw new IllegalStateException("Particle air shortcut changed collision: " + box + " " + original + " != " + optimized);
         }

         ivf.physics.math.Vec3 direction = new ivf.physics.math.Vec3(motion.x, motion.y, motion.z);
         double yaw = Math.atan2(direction.x(), direction.z());
         double pitch = -Math.atan2(direction.y(), Math.hypot(direction.x(), direction.z()));
         Quat oldFacing = Quat.axisAngle(ivf.physics.math.Vec3.Y, yaw).multiply(Quat.axisAngle(ivf.physics.math.Vec3.X, pitch));
         if (!oldFacing.equals(SourceParticleDefinitions.facing(direction))) {
            throw new IllegalStateException("Particle facing changed exact quaternion");
         }

         checks++;
      }

      BlockPos origin = new BlockPos(15, (int)floor + 20, 15);
      LinkedHashMap<BlockPos, BlockState> saved = new LinkedHashMap<>();

      for (BlockPos p : BlockPos.betweenClosed(origin.offset(-3, -3, -3), origin.offset(6, 4, 6))) {
         saved.put(p.immutable(), level.getBlockState(p));
      }

      try {
         for (BlockPos p : saved.keySet()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
         }

         List<BlockState> fixtures = List.of(
            Blocks.STONE.defaultBlockState(),
            Blocks.OAK_SLAB.defaultBlockState(),
            (BlockState)Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP),
            Blocks.OAK_STAIRS.defaultBlockState(),
            Blocks.OAK_FENCE.defaultBlockState(),
            Blocks.COBBLESTONE_WALL.defaultBlockState(),
            (BlockState)Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 7),
            Blocks.MOVING_PISTON.defaultBlockState()
         );

         for (int cycle = 0; cycle < fixtures.size(); cycle++) {
            level.setBlock(origin, fixtures.get(cycle), 3);
            level.setBlock(origin.east(), fixtures.get((cycle + 3) % fixtures.size()), 3);

            for (int i = 0; i < 600; i++) {
               double xx = origin.getX() + random.nextDouble() * 4.0 - 1.5;
               double yx = origin.getY() + random.nextDouble() * 4.0 - 1.5;
               double zx = origin.getZ() + random.nextDouble() * 4.0 - 1.5;
               double widthx = i % 11 == 0 ? 3.0 : 0.02 + random.nextDouble() * 0.8;
               AABB boxx = new AABB(xx - widthx, yx - widthx, zx - widthx, xx + widthx, yx + widthx, zx + widthx);
               Vec3 motionx = new Vec3(random.nextDouble() * 4.0 - 2.0, random.nextDouble() * 4.0 - 2.0, random.nextDouble() * 4.0 - 2.0);
               if (i % 3 == 0) {
                  motionx = motionx.multiply(1.0, 12.5, 1.0);
               }

               compare(level, boxx, motionx);
               checks++;
            }

            for (double edge : new double[]{0.0, 1.0E-8, -1.0E-8, 1.0E-7, -1.0E-7}) {
               compare(level, new AABB(14.9 + edge, origin.getY() + 0.3, 15.2, 15.0 + edge, origin.getY() + 0.7, 15.8), new Vec3(0.6, 0.0, 0.0));
               checks++;
            }
         }
      } finally {
         saved.forEach((p, state) -> level.setBlock(p, state, 3));
      }

      Files.writeString(
         Path.of(System.getProperty("ivf.performanceReport")).resolve("particle-collision-check.txt"),
         "PASS: "
            + checks
            + " exact vanilla collision comparisons: ground/air, section/chunk borders, slabs/stairs/fences/walls/snow/moving pistons, same-tick block replacement, large swept boxes, epsilon edges; 1200 exact particle-facing comparisons.\n"
      );
   }

   private static void compare(ClientLevel level, AABB box, Vec3 motion) {
      Vec3 reference = Entity.collideBoundingBox(null, motion, box, level, List.of());
      Vec3 actual = ParticleCollisionSpace.collide(level, motion, box);
      if (!reference.equals(actual)) {
         throw new IllegalStateException("Cached block shapes changed vanilla collision: " + box + " " + motion + " " + reference + " != " + actual);
      }
   }
}
