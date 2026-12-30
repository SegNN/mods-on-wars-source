package ivf.forge.aircraft.mi8.client;

import ivf.aircraft.mi8.Mi8Points;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.particle.WreckSmokeDefinitions;
import ivf.physics.body.BodyState;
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
public final class Mi8DamageEffects {
   private Mi8DamageEffects() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !mc.isPaused()) {
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            long tick = mc.level.getGameTime();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Mi8Entity e && !e.isRemoved() && !(e.distanceToSqr(camera) > 490000.0)) {
                  int flags = e.damageFlags();
                  if ((flags & 3145728) != 0) {
                     BodyState root = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
                     if (root != null) {
                        int interval = e.distanceToSqr(camera) > 40000.0 ? 8 : 3;
                        if ((tick + e.getId()) % interval == 0L) {
                           for (int i = 0; i < 2; i++) {
                              if ((flags & 1 << 20 + i) != 0) {
                                 ivf.physics.math.Vec3 at = root.worldPoint(i == 0 ? Mi8Points.EXHAUST_LEFT : Mi8Points.EXHAUST_RIGHT);
                                 VehicleParticleClient.wreck(at, root.pointVelocity(at), 0.5, VehicleParticleClient.WreckFire.FIRE);
                                 VehicleParticleClient.wreckSmoke(at, WreckSmokeDefinitions.Puff.ENGINE, 1);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
