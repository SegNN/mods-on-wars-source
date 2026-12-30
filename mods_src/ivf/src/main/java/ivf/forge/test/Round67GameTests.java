package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.HumveeRig;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Round67GameTests {
   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-r67-seat"
   )
   public static void seatDriverLeavesEveryDoorShut(GameTestHelper h) {
      BlockPos at = h.absolutePos(new BlockPos(6, 1, 6));
      int ground = VehicleTestTerrain.surface(h.getLevel(), at.getX(), at.getZ());
      Entity e = IvfFleetApi.spawn(h.getLevel(), "humvee:m1167", null, null, at.getX() + 0.5, ground + 1.2, at.getZ() + 0.5, 0.0F, null);
      h.assertTrue(e instanceof HumveeEntity, "spawned");
      HumveeEntity v = (HumveeEntity)e;
      FakePlayer driver = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ivf-r67-driver"));
      h.runAtTickTime(5L, () -> {
         try {
            String door = v.variant().seatPanel(0);
            h.assertTrue(door != null, "the Humvee's driver has a door");
            v.rig().setDoor(door, true);
            h.assertTrue(IvfFleetApi.seatDriver(v, driver) && v.seat(driver) == 0, "seatDriver puts him at the wheel");
            boolean anyOpen = false;

            for (HumveeRig.Door d : v.rig().doors()) {
               if (!d.spec().mesh().equals("stand") && v.rig().open(d.spec().mesh())) {
                  anyOpen = true;
               }
            }

            h.assertTrue(!anyOpen, "every door is shut after seatDriver");
            h.succeed();
         } finally {
            driver.stopRiding();
            v.discard();
         }
      });
   }
}
