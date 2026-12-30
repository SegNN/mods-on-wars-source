package ivf.forge.aircraft.frame.client;

import ivf.forge.aircraft.Su25Debris;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.particle.WreckSmokeDefinitions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class WreckPieceEffects {
   private static final double FAR = 260.0;
   private static final int FLAMES = 400;
   private static final int SMOKE = 1000;

   private WreckPieceEffects() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !mc.isPaused()) {
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Su25Debris e && e.tickCount <= 1000 && e.soot() >= 2 && e.kind().broken()) {
                  double distance = Math.sqrt(e.distanceToSqr(camera));
                  if (!(distance > 260.0)) {
                     int n = distance < 90.0 ? 1 : 2;
                     int phase = e.tickCount + e.getId();
                     double dx = e.getX() - e.xOld;
                     double dy = e.getY() - e.yOld;
                     double dz = e.getZ() - e.zOld;
                     boolean flying = dx * dx + dy * dy + dz * dz > 0.06;
                     ivf.physics.math.Vec3 at = new ivf.physics.math.Vec3(e.getX(), e.getY(), e.getZ());

                     boolean fuel = switch (e.kind()) {
                        case SU25_ENGINE_LEFT, SU25_ENGINE_RIGHT, F16_NOZZLE, MI8_TANK_LEFT, MI8_TANK_RIGHT -> true;
                        default -> false;
                     };
                     if (fuel && e.tickCount < 400 && phase % 2 == 0) {
                        VehicleParticleClient.wreck(at, new ivf.physics.math.Vec3(dx * 20.0, dy * 20.0, dz * 20.0), 0.5, VehicleParticleClient.WreckFire.FIRE);
                     }

                     if (flying) {
                        if (phase % (2 * n) == 0) {
                           VehicleParticleClient.wreckSmoke(at, WreckSmokeDefinitions.Puff.TRAIL, 1);
                        }
                     } else if (phase % ((fuel ? 8 : 22) * n) == 0) {
                        VehicleParticleClient.wreckSmoke(
                           at, fuel && e.tickCount < 400 ? WreckSmokeDefinitions.Puff.ENGINE : WreckSmokeDefinitions.Puff.SMOULDER_2, 1
                        );
                     }
                  }
               }
            }
         }
      }
   }
}
