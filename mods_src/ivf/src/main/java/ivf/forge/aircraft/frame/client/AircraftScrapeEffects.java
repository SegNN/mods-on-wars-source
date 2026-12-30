package ivf.forge.aircraft.frame.client;

import ivf.forge.aircraft.frame.AircraftNetwork;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

public final class AircraftScrapeEffects {
   public static long packets;
   public static long particles;

   private AircraftScrapeEffects() {
   }

   public static void receive(AircraftNetwork.Scrape e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !mc.isPaused() && !(mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(e.point().x(), e.point().y(), e.point().z()) > 25600.0)) {
         BlockPos block = BlockPos.containing(e.point().x() - e.normal().x() * 0.2, e.point().y() - e.normal().y() * 0.2, e.point().z() - e.normal().z() * 0.2);
         BlockState state = mc.level.getBlockState(block);
         if (state.getFluidState().isEmpty()) {
            boolean soft = state.is(BlockTags.DIRT)
               || state.is(BlockTags.SAND)
               || state.is(BlockTags.SNOW)
               || state.is(BlockTags.LEAVES)
               || state.is(BlockTags.WOOL);
            Vec3 tangent = e.velocity().subtract(e.normal().multiply(e.velocity().dot(e.normal())));
            Vec3 push = tangent.multiply(0.012).add(e.normal().multiply(0.025));
            double scale = Math.max(0.35, Math.min(1.2, (double)(e.speed() / 12.0F)));
            packets++;
            particles = particles
               + VehicleParticleClient.weaponFx(
                  "ivf_aircraft_scrape",
                  e.point(),
                  Quat.IDENTITY,
                  push,
                  scale,
                  e.normal(),
                  block,
                  Map.of("ivf_hard_contact", soft ? 0.0 : 1.0, "ivf_scrape_speed", (double)e.speed()),
                  0,
                  false
               );
         }
      }
   }
}
