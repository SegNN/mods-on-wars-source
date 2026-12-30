package ivf.forge.test;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeVariant;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Round66GameTests {
   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-r66-place"
   )
   public static void btr80PutDownFromItsItemStandsOnTheGround(GameTestHelper h) {
      Player player = h.makeMockPlayer();
      BlockPos floor = h.absolutePos(new BlockPos(6, 1, 6));
      int ground = VehicleTestTerrain.surface(h.getLevel(), floor.getX(), floor.getZ());
      BlockPos below = new BlockPos(floor.getX(), ground - 1, floor.getZ());

      for (int dx = -5; dx <= 5; dx++) {
         for (int dz = -7; dz <= 7; dz++) {
            h.getLevel().setBlock(below.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), 2);

            for (int dy = 1; dy <= 6; dy++) {
               h.getLevel().setBlock(below.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      ItemStack stack = new ItemStack(VehicleRegistry.vehicleItem(HumveeVariant.BTR80UP));
      player.setItemInHand(InteractionHand.MAIN_HAND, stack);
      BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(below).add(0.0, 0.5, 0.0), Direction.UP, below, false);
      stack.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
      List<HumveeEntity> found = h.getLevel().getEntitiesOfClass(HumveeEntity.class, new AABB(below).inflate(6.0), e -> e.variant() == HumveeVariant.BTR80UP);
      h.assertTrue(!found.isEmpty(), "The BTR-80 was put down");
      HumveeEntity btr = found.get(0);
      h.runAtTickTime(
         3L,
         () -> {
            double over = VehicleWorld.get(h.getLevel()).root(btr).position().y() - ground;
            h.assertTrue(
               over > HumveeVariant.BTR80UP.rootGround() - 0.35, "At once on its wheels: hull origin " + String.format("%.2f", over) + " m over the ground"
            );
         }
      );
      h.runAtTickTime(
         80L,
         () -> {
            try {
               double root = VehicleWorld.get(h.getLevel()).root(btr).position().y();
               double over = root - ground;
               h.assertTrue(
                  !btr.isRemoved() && Math.abs(over - HumveeVariant.BTR80UP.rootGround()) < 0.35,
                  "Hull origin "
                     + String.format("%.2f", over)
                     + " m over the ground, its ride height "
                     + String.format("%.2f", HumveeVariant.BTR80UP.rootGround())
               );
               h.succeed();
            } finally {
               btr.discard();
            }
         }
      );
   }
}
