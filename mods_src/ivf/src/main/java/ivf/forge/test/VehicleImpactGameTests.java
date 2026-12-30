package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleImpacts;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.humvee.HumveeVariant;
import ivf.humvee.ImpactFx;
import ivf.physics.tracks.TrackedSpec;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class VehicleImpactGameTests {
   private VehicleImpactGameTests() {
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant variant, int x) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      int y = base.getY() + 12;

      for (int dx = -4; dx <= 28; dx += 4) {
         for (int dz = -4; dz <= 16; dz += 4) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + dx, base.getZ() + dz) + 8);
         }
      }

      HumveeEntity vehicle = HumveeEntity.spawn(h.getLevel(), base.getX() + x, y, base.getZ() + 6, 0.0F, variant, variant.liveries().get(0));
      h.assertTrue(vehicle != null, "Spawn " + variant);
      return vehicle;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-impact-wire"
   )
   public static void impactPacketsAreSmallAndRoundTrip(GameTestHelper h) {
      VehicleNetwork.Impact impact = new VehicleNetwork.Impact(
         61, 200, ImpactFx.packPosition(-1234.5), ImpactFx.packPosition(70.25), ImpactFx.packPosition(99999.9), 77
      );
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
      VehicleNetwork.encodeImpact(impact, buffer);
      h.assertTrue(buffer.readableBytes() == folded(), "The knock is " + buffer.readableBytes() + " bytes, not the 15 it is meant to be");
      h.assertTrue(VehicleNetwork.decodeImpact(buffer).equals(impact), "The knock arrives as it left");
      VehicleNetwork.ImpactReport report = new VehicleNetwork.ImpactReport(4242, 2, 17, 1.5F, -0.25F, 3.0F, 200);
      FriendlyByteBuf back = new FriendlyByteBuf(Unpooled.buffer());
      VehicleNetwork.encodeReport(report, back);
      h.assertTrue(VehicleNetwork.decodeReport(back).equals(report), "The report arrives as it left");
      boolean refused = false;

      try {
         new VehicleNetwork.Impact(3, 0, 0, 0, 0, 0);
      } catch (IllegalArgumentException var8) {
         refused = true;
      }

      h.assertTrue(refused, "A kind that does not exist is refused");
      refused = false;

      try {
         new VehicleNetwork.ImpactReport(1, 0, 0, Float.NaN, 0.0F, 0.0F, 0);
      } catch (IllegalArgumentException var7) {
         refused = true;
      }

      h.assertTrue(refused, "A report with a point that is not a number is refused");
      h.succeed();
   }

   private static int folded() {
      return 15;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-impact-fall"
   )
   public static void aFallingVehicleIsToldToThePlayersOnce(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1167, 6);
      vehicle.tickCount = 200;
      long before = VehicleImpacts.told;
      Bmp2Entity[] tank = new Bmp2Entity[1];
      long[] tankFrom = new long[1];
      h.succeedWhen(() -> {
         if (tank[0] == null) {
            h.assertTrue(VehicleImpacts.told > before, "The landing of a vehicle that fell from 8 m is told");
            h.assertTrue(VehicleImpacts.told - before <= 3L, "...a few times at most (a bounce), not every tick: " + (VehicleImpacts.told - before));
            double x = vehicle.getX();
            double y = vehicle.getY() + 8.0;
            double z = vehicle.getZ();
            vehicle.discard();
            tank[0] = Bmp2Entity.spawn(h.getLevel(), x, y, z, 0.0F, TrackedSpec.T72A);
            h.assertTrue(tank[0] != null, "Spawn a T-72");
            tank[0].tickCount = 200;
            tankFrom[0] = VehicleImpacts.told;
         }

         h.assertTrue(VehicleImpacts.told > tankFrom[0], "The landing of a tank that fell from 8 m is told");
         h.assertTrue(VehicleImpacts.told - tankFrom[0] <= 3L, "...a few times at most: " + (VehicleImpacts.told - tankFrom[0]));
         tank[0].discard();
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-impact-forged"
   )
   public static void aReportFromWhoDoesNotDriveIsIgnored(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1167, 6);

      try {
         FakePlayer stranger = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes("impact-stranger".getBytes()), "impact-stranger"));
         long before = VehicleImpacts.told;
         VehicleImpacts.report(stranger, new VehicleNetwork.ImpactReport(vehicle.getId(), 0, 255, 0.0F, 1.0F, 2.0F, 0));
         h.assertTrue(VehicleImpacts.told == before, "Not his vehicle: nobody is told");
         h.succeed();
      } finally {
         vehicle.discard();
      }
   }
}
