package ivf.forge.test;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.airframe.Su25Part;
import ivf.forge.aircraft.Su25Assembly;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.math.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Su25ImpactGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-su25");

   private Su25ImpactGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-left-wing-impact"
   )
   public static void leftWingBreaksAgainstStoneAt900Kmh(GameTestHelper h) {
      strike(h, Su25Part.WING_LEFT);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-right-wing-impact"
   )
   public static void rightWingBreaksAgainstStoneAt900Kmh(GameTestHelper h) {
      strike(h, Su25Part.WING_RIGHT);
   }

   private static void strike(GameTestHelper h, Su25Part wing) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 24);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Su25Entity aircraft = null;

            try {
               int side = wing == Su25Part.WING_LEFT ? 1 : -1;

               for (int y = 0; y <= 7; y++) {
                  h.getLevel().setBlockAndUpdate(p.offset(side * 7, y, 20), Blocks.STONE.defaultBlockState());
               }

               aircraft = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY() + 2, p.getZ() + 12, 0.0F);
               h.assertTrue(aircraft != null, "Su-25 spawned before the stone pillar");
               Su25Assembly assembly = aircraft.assembly();
               Su25Airframe a = assembly.aircraft().airframe();
               VehicleWorld manager = VehicleWorld.get(h.getLevel());
               assembly.launchLevel(new Vec3(0.0, 0.0, 62.5));
               int ticks = 0;

               while (!a.broken(wing) && ticks < 10) {
                  manager.tick();
                  ticks++;
                  h.assertTrue(!manager.physics().frozen(assembly.fuselage()), "impact stays inside loaded chunks");
               }

               LOG.info(
                  "SU25 {} stone strike at 900 km/h: broken {}, damage {}, after {} ticks",
                  new Object[]{wing, a.broken(wing), a.integrity(wing).damage(), ticks}
               );
               h.assertTrue(a.broken(wing), "the contacted wing breaks against real stone blocks at 900 km/h");
               h.assertTrue(!a.broken(side == 1 ? Su25Part.WING_RIGHT : Su25Part.WING_LEFT), "the opposite wing is outside the obstacle");
               h.succeed();
            } finally {
               if (aircraft != null) {
                  aircraft.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }
}
