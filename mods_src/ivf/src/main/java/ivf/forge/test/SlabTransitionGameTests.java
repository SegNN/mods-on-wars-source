package ivf.forge.test;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class SlabTransitionGameTests {
   private SlabTransitionGameTests() {
   }

   private static void drive(GameTestHelper h, HumveeVariant variant, int steps) {
      BlockPos p = VehicleTestTerrain.track(h, 80, 0, false, 5);
      ServerLevel level = h.getLevel();

      for (int z = 40; z <= 80; z++) {
         int halves = Math.min(steps, z - 39);

         for (int x = -5; x <= 5; x++) {
            for (int y = 0; y < halves / 2; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), Blocks.STONE.defaultBlockState());
            }

            if (halves % 2 != 0) {
               level.setBlockAndUpdate(p.offset(x, halves / 2, z), Blocks.STONE_SLAB.defaultBlockState());
            }
         }
      }

      VehicleTestTerrain.whenReady(
         h,
         () -> {
            VehicleSettingsService.apply(level.getServer(), VehicleMode.ARCADE, "slab speed regression");
            HumveeEntity entity = HumveeEntity.spawn(
               level, p.getX() + 0.5, p.getY() + variant.rootGround() + 0.1, p.getZ() - 8, 0.0F, variant, HumveeLivery.GREEN
            );
            h.assertTrue(entity != null, "Spawn vehicle");

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = entity.rig();
               Player driver = h.makeMockPlayer();
               h.assertTrue(entity.mount(driver, 0), "Mount driver");
               rig.engine().start();
               double entry = 0.0;
               double minimum = Double.MAX_VALUE;
               double progress = 0.0;
               double height = 0.0;
               boolean climbed = false;
               boolean finished = false;

               for (int tick = 0; tick < 500; tick++) {
                  entity.control(driver, new VehicleNetwork.Controls(entity.getId(), tick + 1, 1.0F, 0.0F, 0.0F, false, false, false));
                  manager.tick();
                  h.assertTrue(!manager.held(entity), "All terrain stays loaded");
                  BodyState state = manager.physics().state(rig.car().chassis());
                  progress = state.position().z() - p.getZ();
                  height = state.position().y() - p.getY();
                  if (!climbed && rig.car().ledgeClimbing()) {
                     climbed = true;
                     entry = state.linearVelocity().z();
                  }

                  if (climbed && progress < 40 + steps + 4) {
                     minimum = Math.min(minimum, state.linearVelocity().z());
                  }

                  h.assertTrue(state.rotation().rotate(Vec3.Y).y() > 0.5, "Vehicle stays upright");
                  if (progress > 40 + steps + 8 && !rig.car().ledgeClimbing()) {
                     finished = true;
                     break;
                  }
               }

               String result = String.format(
                  Locale.ROOT, "%s steps=%d entry=%.2f minimum=%.2f z=%.2f y=%.2f %s", variant, steps, entry, minimum, progress, height, rig.car().ledgeDebug()
               );
               System.out.println("REAL SLAB " + result);
               h.assertTrue(climbed && finished, "Drive onto the plateau: " + result);
               h.assertTrue(entry > 6.0, "Actually approach at road speed: " + result);
               h.assertTrue(minimum > entry * 0.7, "No forced crawl on slabs: " + result);
               h.assertTrue(height > steps * 0.5 + variant.rootGround() - 0.35, "Supported by the real blocks: " + result);
               h.assertTrue(!manager.physics().ghostingWalls(rig.car().chassis()), "Collision exceptions end");
               h.succeed();
            } finally {
               entity.discard();
               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-slab-speed-humvee"
   )
   public static void humvee(GameTestHelper h) {
      drive(h, HumveeVariant.M1167, 2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-slab-speed-toyota"
   )
   public static void toyota(GameTestHelper h) {
      drive(h, HumveeVariant.TOYOTA, 2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-slab-speed-m939"
   )
   public static void m939(GameTestHelper h) {
      drive(h, HumveeVariant.M939, 2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-slab-speed-bike"
   )
   public static void pitBike(GameTestHelper h) {
      drive(h, HumveeVariant.PITBIKE, 2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-slab-speed-flight"
   )
   public static void flight(GameTestHelper h) {
      drive(h, HumveeVariant.M1167, 8);
   }
}
