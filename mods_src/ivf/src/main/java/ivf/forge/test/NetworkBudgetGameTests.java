package ivf.forge.test;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.NetStats;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class NetworkBudgetGameTests {
   private NetworkBudgetGameTests() {
   }

   private static long[] totals(String channel) {
      for (NetStats.Line l : NetStats.report()) {
         if (l.channel().equals(channel)) {
            return new long[]{l.totalBytes(), l.totalPackets()};
         }
      }

      return new long[]{0L, 0L};
   }

   private static String phase(String name, Runnable run) {
      long[] a = totals("tier.full");
      long[] c = totals("tier.pose");
      run.run();
      long[] b = totals("tier.full");
      long[] d = totals("tier.pose");
      long packets = b[1] - a[1];
      return String.format(
         Locale.ROOT,
         "%s: %d packets; near %.0f B/packet, far %.0f B/packet",
         name,
         packets,
         packets == 0L ? 0.0 : (double)(b[0] - a[0]) / packets,
         packets == 0L ? 0.0 : (double)(d[0] - c[0]) / packets
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-netbudget"
   )
   public static void vehicleStateBytesPerTick(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false);
      ServerLevel level = h.getLevel();
      StringBuilder report = new StringBuilder();
      VehicleWorld.MEASURE = true;

      try {
         for (HumveeVariant variant : new HumveeVariant[]{
            HumveeVariant.M1167, HumveeVariant.M939, HumveeVariant.TOYOTA, HumveeVariant.TIGR_M1, HumveeVariant.MAXXPRO
         }) {
            HumveeEntity entity = HumveeEntity.spawn(level, p.getX() + 0.5, p.getY() + 1.6, p.getZ() + 0.5, 0.0F, variant, HumveeLivery.GREEN);
            h.assertTrue(entity != null, "Spawn " + variant.id());

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               report.append("\n  ").append(variant.id()).append(" bodies=").append(entity.rig().bodies().size()).append('\n');
               report.append("    ").append(phase("settling, no driver (60 ticks)", () -> {
                  for (int i = 0; i < 60; i++) {
                     manager.tick();
                  }
               })).append('\n');
               report.append("    ").append(phase("standing, no driver (100 ticks)", () -> {
                  for (int i = 0; i < 100; i++) {
                     manager.tick();
                  }
               })).append('\n');
               Player driver = h.makeMockPlayer();
               if (entity.mount(driver, 0)) {
                  long[] sequence = new long[]{1L};
                  report.append("    ").append(phase("driven, full throttle (100 ticks)", () -> {
                     for (int i = 0; i < 100; i++) {
                        entity.control(driver, new VehicleNetwork.Controls(entity.getId(), (long)(sequence[0]++), 1.0F, 0.0F, 0.0F, false, false, false));
                        manager.tick();
                     }
                  })).append('\n');
                  report.append("    ").append(phase("driven, steering (60 ticks)", () -> {
                     for (int i = 0; i < 60; i++) {
                        entity.control(driver, new VehicleNetwork.Controls(entity.getId(), (long)(sequence[0]++), 0.6F, 0.0F, 0.8F, false, false, false));
                        manager.tick();
                     }
                  })).append('\n');
                  driver.stopRiding();
                  report.append("    ").append(phase("driver left, rolling out (100 ticks)", () -> {
                     for (int i = 0; i < 100; i++) {
                        manager.tick();
                     }
                  })).append('\n');
                  report.append("    ").append(phase("standing again (100 ticks)", () -> {
                     for (int i = 0; i < 100; i++) {
                        manager.tick();
                     }
                  })).append('\n');
               }
            } finally {
               entity.discard();
            }
         }
      } finally {
         VehicleWorld.MEASURE = false;
      }

      System.out.println("NETBUDGET" + report);
      h.succeed();
   }
}
